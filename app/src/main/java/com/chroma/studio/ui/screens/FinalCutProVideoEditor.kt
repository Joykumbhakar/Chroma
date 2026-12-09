@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
package com.chroma.studio.ui.screens
import com.chroma.studio.ui.components.IosDropdownMenu
import com.chroma.studio.ui.components.IosDropdownMenuDivider
import com.chroma.studio.ui.components.IosDropdownMenuItem
import com.chroma.studio.ui.components.LiquidGlassProgressBar
import com.chroma.studio.ui.components.studioBevel
import com.chroma.studio.ui.components.editorChromeFadeOnScrub
import com.chroma.studio.ui.components.focusSliderContainer
import com.chroma.studio.ui.components.DeviceMusicTrimmerModal
import com.chroma.studio.ui.components.formatAudioTime
import com.chroma.studio.ui.components.OscellionWebLogo
import com.chroma.studio.ui.components.OscellionNotificationBadge
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ColorMatrixColorFilter
import android.graphics.ImageDecoder
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaMetadataRetriever
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.os.Build
import android.util.LruCache
import coil.compose.AsyncImage
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import android.view.Gravity
import android.view.TextureView
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.core.graphics.PathParser
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import android.provider.OpenableColumns
import com.chroma.studio.ui.components.TransitionEasing
import com.chroma.studio.ui.components.VideoTransitionEffect
import com.chroma.studio.ui.components.VideoTransitionRenderer
import com.chroma.studio.ui.components.AppleVideoTransitionStudio
import com.chroma.studio.ui.components.DemoIncomingVideoClip
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Constraints
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.ui.AspectRatioFrameLayout
import com.chroma.studio.ui.components.AppleBeveledTransitionButton
import com.chroma.studio.ui.components.FcpAudioWaveformVisualizer
import com.chroma.studio.ui.components.FcpStereoVuMeter
import com.chroma.studio.ui.components.FcpStudioSfxSoundboard
import com.chroma.studio.ui.components.FcpErgonomicSpeedSelector
import com.chroma.studio.ui.components.FcpTextTimelineRangeCard
import com.chroma.studio.ui.components.FcpQuickStickerStrip
import com.chroma.studio.ui.components.AppleSlider
import com.chroma.studio.ui.components.AppleVideosIcon
import com.chroma.studio.ui.components.InlineColorPicker
import com.chroma.studio.ui.components.LiquidGlassKnob
import com.chroma.studio.ui.components.PrimaryGradientButton
import com.chroma.studio.ui.components.SmallSwitch
import com.chroma.studio.ui.components.ToastManager
import com.chroma.studio.ui.components.glossyBorder
import com.chroma.studio.ui.theme.LocalOscellionColors
import androidx.compose.foundation.BorderStroke
import com.chroma.studio.chat.sound.SoundManager
import com.chroma.studio.data.DraftPostRepository
import com.chroma.studio.model.CreatorPostDraft
import androidx.compose.ui.graphics.toArgb
import com.composables.icons.lucide.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.os.SystemClock
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import com.chroma.studio.utils.ExportHelper
import com.chroma.studio.utils.FcpTimelineExporter
import kotlin.math.*
// ============================================================================
// DATA MODELS
// ============================================================================
private data class FcpDeletePrompt(
    val title: String,
    val message: String,
    val confirmText: String = "Delete",
    val onConfirm: () -> Unit
)
enum class FcpWorkspaceTab(val label: String, val icon: ImageVector) {
    TIMELINE("Timeline", Lucide.Film),
    CANVAS("Canvas", Lucide.LayoutGrid),
    COLOR("Color", Lucide.Palette),
    AUDIO("Audio", Lucide.Volume2),
    EFFECTS("Effects", Lucide.Zap),
    TITLES("Text", Lucide.Type)
}
enum class FcpLutPreset(val label: String, val colors: List<Color>) {
    NONE("Rec.709", listOf(Color(0xFF64748B), Color(0xFF94A3B8))),
    TEAL_ORANGE("Teal/Orange", listOf(Color(0xFF0D9488), Color(0xFFF97316))),
    CYBER("Vivid Cinema", listOf(Color(0xFF3B82F6), Color(0xFFEC4899))),
    NOIR("Film Noir", listOf(Color(0xFF1E293B), Color(0xFFF8FAFC))),
    WARM_GOLD("Golden Hour", listOf(Color(0xFFD97706), Color(0xFFFBBF24))),
    COOL_NORDIC("Nordic Cool", listOf(Color(0xFF0284C7), Color(0xFF38BDF8))),
    VINTAGE_FADE("Vintage Film", listOf(Color(0xFF78350F), Color(0xFFFDE68A))),
    EMERALD("Emerald Mood", listOf(Color(0xFF065F46), Color(0xFF10B981)))
}
enum class FcpAspectRatio(val ratio: Float, val label: String) {
    VERTICAL_9_16(9f / 16f, "9:16 Vertical"),
    SQUARE_1_1(1f, "1:1 Square"),
    WIDESCREEN_16_9(16f / 9f, "16:9 Widescreen"),
    CINEMATIC_21_9(21f / 9f, "21:9 UltraWide")
}
// ── Canvas Background & Fill Models (Blur / Solid Color / Custom Image) ──
enum class FcpCanvasBgType(val label: String) {
    BLUR("Blur"),
    COLOR("Color"),
    IMAGE("Image")
}
data class FcpStudioBackdrop(
    val id: String,
    val name: String,
    val brush: Brush,
    val previewColor: Color
)
val AllFcpStudioBackdrops = listOf(
    FcpStudioBackdrop(
        id = "obsidian",
        name = "Obsidian",
        brush = Brush.radialGradient(listOf(Color(0xFF2E2E38), Color(0xFF14141A), Color(0xFF000000))),
        previewColor = Color(0xFF1A1A22)
    ),
    FcpStudioBackdrop(
        id = "cyber",
        name = "Cyber",
        brush = Brush.verticalGradient(listOf(Color(0xFF3B0764), Color(0xFF1E1B4B), Color(0xFF09090B))),
        previewColor = Color(0xFF3B0764)
    ),
    FcpStudioBackdrop(
        id = "sunset",
        name = "Sunset",
        brush = Brush.verticalGradient(listOf(Color(0xFF7C2D12), Color(0xFF4C0519), Color(0xFF0A0A0A))),
        previewColor = Color(0xFF831843)
    ),
    FcpStudioBackdrop(
        id = "ocean",
        name = "Abyss",
        brush = Brush.verticalGradient(listOf(Color(0xFF083344), Color(0xFF022C22), Color(0xFF020617))),
        previewColor = Color(0xFF083344)
    ),
    FcpStudioBackdrop(
        id = "velvet",
        name = "Velvet",
        brush = Brush.verticalGradient(listOf(Color(0xFF4A044E), Color(0xFF18181B), Color(0xFF000000))),
        previewColor = Color(0xFF4A044E)
    ),
    FcpStudioBackdrop(
        id = "slate",
        name = "Studio Slate",
        brush = Brush.verticalGradient(listOf(Color(0xFF334155), Color(0xFF1E293B), Color(0xFF0F172A))),
        previewColor = Color(0xFF334155)
    )
)
data class FcpCanvasBackground(
    val type: FcpCanvasBgType = FcpCanvasBgType.BLUR,
    val blurRadius: Float = 35f,
    val solidColor: Color = Color.Black,
    val customImageUri: Uri? = null,
    val studioBackdropId: String = "obsidian",
    val backdropDim: Float = 0.0f
)
// ── Typography & Ready-Made Title Models ──────────────────────────────────
data class FcpFontItem(
    val name: String,
    val fileName: String,
    val category: String,
    val sampleText: String = "ChromaStudio 2026"
)
val AllFcpFonts = listOf(
    FcpFontItem("The Signature", "Thesignature.ttf", "Luxury Cursive", "Signature Elegance"),
    FcpFontItem("Mayonice", "Mayonice.ttf", "Playful Script", "Golden Moments"),
    FcpFontItem("Rainy Days", "rainydays.ttf", "Handwritten", "Memories & Stories"),
    FcpFontItem("Outfit Bold", "Outfit-Bold.ttf", "Modern Geometric", "HEADLINE DESIGN"),
    FcpFontItem("Wotham Heavy", "Wotham.ttf", "Ultra Bold Block", "BOLD IMPACT"),
    FcpFontItem("High Summit", "High Summit.ttf", "Tall Display", "ELEVATE HIGHER"),
    FcpFontItem("South Town", "SouthTown.otf", "Retro Vintage", "RETRO VIBES"),
    FcpFontItem("Comfortaa", "Comfortaa-Bold.ttf", "Rounded Sans", "Smooth Curves"),
    FcpFontItem("Quicksand", "Quicksand-Bold.ttf", "Sleek Headline", "Minimal & Sleek"),
    FcpFontItem("Malvides", "Malvides.otf", "Fashion Serif", "High Editorial"),
    FcpFontItem("Istok Clean", "Istok-Regular.ttf", "Editorial Clean", "Clean & Legible"),
    FcpFontItem("Nunito Sans", "Nunito-Bold.ttf", "Friendly Sans", "Modern Rounded")
)
private val fcpFontFamilyCache = mutableMapOf<String, FontFamily>()
fun getFcpFontFamily(context: Context, assetFileName: String): FontFamily {
    return fcpFontFamilyCache.getOrPut(assetFileName) {
        if (assetFileName.isBlank()) return@getOrPut FontFamily.Default
        val candidates = listOf(
            assetFileName,
            assetFileName.replace(" ", ""),
            assetFileName.replace(".otf", ".ttf"),
            assetFileName.replace(".ttf", ".otf"),
            assetFileName.replace(" ", "").replace(".otf", ".ttf"),
            assetFileName.replace(" ", "").replace(".ttf", ".otf")
        ).distinct()
        var family: FontFamily? = null
        for (candidate in candidates) {
            try {
                val tf = Typeface.createFromAsset(context.assets, "fonts/$candidate")
                family = FontFamily(tf)
                break
            } catch (_: Exception) {}
        }
        family ?: com.chroma.studio.ui.theme.StoryFonts.getFontFamily(context, assetFileName)
    }
}
enum class TextInAnimation(val label: String, val description: String) {
    NONE("None", "No entrance animation"),
    FADE_IN("Fade In", "Smooth opacity fade"),
    SLIDE_UP("Slide Up", "Slides up smoothly from bottom"),
    SLIDE_RIGHT("Slide Right", "Slides in from left side"),
    ZOOM_IN("Zoom In", "Scales up smoothly from center"),
    TYPEWRITER("Typewriter", "Types out character by character"),
    BOUNCE_IN("Bounce In", "Playful springy pop entrance"),
    FLIP_IN("Flip In", "3D vertical tilt flip entrance"),
    GLITCH_IN("Glitch", "Digital displacement flash")
}
enum class TextOutAnimation(val label: String, val description: String) {
    NONE("None", "No exit animation"),
    FADE_OUT("Fade Out", "Smooth opacity fade out"),
    SLIDE_DOWN("Slide Down", "Slides down to bottom"),
    SLIDE_LEFT("Slide Left", "Slides out to left side"),
    ZOOM_OUT("Zoom Out", "Shrinks into center"),
    BLUR_OUT("Dissolve Out", "Expands and dissolves away"),
    FLIP_OUT("Flip Out", "3D vertical tilt flip away")
}
enum class TextComboAnimation(val label: String, val description: String) {
    NONE("None", "Static display"),
    PULSE("Pulse", "Continuous breathing scale"),
    WAVE_FLOAT("Wave Float", "Smooth floating vertical wave"),
    NEON_FLICKER("Neon Flicker", "Cyberpunk electrical flicker"),
    SHAKE("Shake", "Handheld camera vibration"),
    SWING("Pendulum", "Gentle rotational swing"),
    HEARTBEAT("Heartbeat", "Double beat pop pulse")
}
enum class FcpTitlePresetType(
    val title: String,
    val subtitle: String,
    val category: String
) {
    SCRIPT_HEADLINE("Script & Headline", "Warm signature script over giant bold title", "Editorial"),
    GOLD_3D("3D Golden Bevel", "Extruded 3D metallic gold with cursive crossover", "3D Titles"),
    MODERN_FOLD("Modern Folded", "Bold geometric all-caps with folded shadow", "Cinematic"),
    DESIGN_CONTRAST("Design Contrast", "Bold headline with delicate cursive script", "Editorial"),
    BOXED_FRAME("Simplicity Frame", "Clean rectangular border enclosing block text", "Minimal"),
    ABSTRACT_BADGE("Abstract Badge", "High-contrast solid badge with black cutout", "Modern"),
    CYBER_NEON("Cyber Neon", "Vibrant glow with cyan & magenta glass frame", "VFX"),
    MINIMAL_CLEAN("Minimal Cinematic", "Understated elegant lower-third title", "Clean"),
    RETRO_VHS("Retro 80s VHS", "Vivid synthwave neon with glitch scanlines", "Retro"),
    LUXURY_SERIF("Luxury Editorial", "Sophisticated high-fashion magazine title", "Luxury"),
    KINETIC_PUNCH("Kinetic Impact", "High-energy bold social hook for Flashes", "Social"),
    SUBTITLE_CARD("Modern Subtitle", "Clean translucent glass pill for captions", "Captions")
}

/**
 * Canonical base design font size (in sp) for each title preset so resizing treats
 * the entire preset composition like a single fixed-layout image rather than reflowing text.
 */
fun canonicalPresetFontSp(preset: FcpTitlePresetType): Float = when (preset) {
    FcpTitlePresetType.SCRIPT_HEADLINE -> 28f
    FcpTitlePresetType.GOLD_3D -> 26f
    FcpTitlePresetType.MODERN_FOLD -> 24f
    FcpTitlePresetType.DESIGN_CONTRAST -> 26f
    FcpTitlePresetType.BOXED_FRAME -> 24f
    FcpTitlePresetType.ABSTRACT_BADGE -> 24f
    FcpTitlePresetType.CYBER_NEON -> 26f
    FcpTitlePresetType.MINIMAL_CLEAN -> 22f
    FcpTitlePresetType.RETRO_VHS -> 26f
    FcpTitlePresetType.LUXURY_SERIF -> 25f
    FcpTitlePresetType.KINETIC_PUNCH -> 28f
    FcpTitlePresetType.SUBTITLE_CARD -> 18f
}

fun computePresetGraphicScale(fontSizeSp: Float, preset: FcpTitlePresetType): Float {
    val base = canonicalPresetFontSp(preset).coerceAtLeast(1f)
    return (fontSizeSp / base).coerceIn(0.25f, 5.0f)
}
data class FcpTextLayer(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Title Layer",
    val presetType: FcpTitlePresetType = FcpTitlePresetType.SCRIPT_HEADLINE,
    val primaryText: String = "SCRIPT FONTS",
    val scriptText: String = "Script &",
    val subtitleText: String = "EVERYTHING YOU NEED TO KNOW",
    val badgeText: String = "AESTHETIC",
    val primaryFontAsset: String = "Outfit-Bold.ttf",
    val scriptFontAsset: String = "Thesignature.ttf",
    val fontSizeSp: Float = 28f,
    val textColor: Color = Color.White,
    val secondaryTextColor: Color = Color(0xFF60A5FA),
    val isGradientText: Boolean = false,
    val accentColor: Color = Color(0xFFFFB800),
    val isVisible: Boolean = true,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val opacity: Float = 1.0f,
    val rotationDeg: Float = 0f,
    val letterSpacingSp: Float = 1.0f,
    val hasDropShadow: Boolean = true,
    val hasBackgroundPill: Boolean = false,
    val strokeWidthDp: Float = 0f,
    val strokeColor: Color = Color.Black,
    val backgroundPillColor: Color = Color(0xA6000000),
    val textAlignMode: String = "Center",
    val blendMode: String = "Normal",
    val isExpanded: Boolean = true,
    // Animations
    val inAnimation: TextInAnimation = TextInAnimation.FADE_IN,
    val outAnimation: TextOutAnimation = TextOutAnimation.NONE,
    val comboAnimation: TextComboAnimation = TextComboAnimation.NONE,
    val animationDurationSec: Float = 0.6f,
    val timelineStartSec: Float = 0f,
    val timelineEndSec: Float = 0f
)
fun createFcpTextLayer(preset: FcpTitlePresetType, layerIndex: Int): FcpTextLayer {
    val id = UUID.randomUUID().toString()
    val name = "Layer ${layerIndex + 1}"
    val offsetY = (layerIndex * 25f).coerceAtMost(100f)
    return when (preset) {
        FcpTitlePresetType.SCRIPT_HEADLINE -> FcpTextLayer(
            id = id,
            name = name,
            presetType = preset,
            primaryText = "SCRIPT FONTS",
            scriptText = "Script &",
            subtitleText = "EVERYTHING YOU NEED TO KNOW",
            badgeText = "AESTHETIC",
            primaryFontAsset = "Outfit-Bold.ttf",
            scriptFontAsset = "Thesignature.ttf",
            fontSizeSp = 28f,
            accentColor = Color(0xFFFFB800),
            isVisible = true,
            offsetY = offsetY
        )
        FcpTitlePresetType.GOLD_3D -> FcpTextLayer(
            id = id,
            name = name,
            presetType = preset,
            primaryText = "3D GOLD",
            scriptText = "Signature",
            subtitleText = "PREMIUM CINEMATIC EDIT",
            badgeText = "AESTHETIC",
            primaryFontAsset = "Wotham.ttf",
            scriptFontAsset = "Thesignature.ttf",
            fontSizeSp = 26f,
            accentColor = Color(0xFFFFD700),
            isVisible = true,
            offsetY = offsetY
        )
        FcpTitlePresetType.MODERN_FOLD -> FcpTextLayer(
            id = id,
            name = name,
            presetType = preset,
            primaryText = "MODERN FOLD",
            scriptText = "",
            subtitleText = "CREATE WITH PASSION",
            badgeText = "",
            primaryFontAsset = "Wotham.ttf",
            fontSizeSp = 24f,
            accentColor = Color(0xFF00E5FF),
            isVisible = true,
            offsetY = offsetY
        )
        FcpTitlePresetType.DESIGN_CONTRAST -> FcpTextLayer(
            id = id,
            name = name,
            presetType = preset,
            primaryText = "DESIGN CONTRAST",
            scriptText = "Aesthetic",
            subtitleText = "INSPIRING CREATIVE MINDS",
            badgeText = "EDITORIAL",
            primaryFontAsset = "Comfortaa-Bold.ttf",
            scriptFontAsset = "Thesignature.ttf",
            fontSizeSp = 26f,
            accentColor = Color(0xFF10B981),
            isVisible = true,
            offsetY = offsetY
        )
        FcpTitlePresetType.BOXED_FRAME -> FcpTextLayer(
            id = id,
            name = name,
            presetType = preset,
            primaryText = "FRAMEWORK",
            scriptText = "",
            subtitleText = "STRUCTURE & CLARITY",
            badgeText = "V1.0",
            primaryFontAsset = "Outfit-Bold.ttf",
            fontSizeSp = 24f,
            accentColor = Color.White,
            isVisible = true,
            offsetY = offsetY
        )
        FcpTitlePresetType.ABSTRACT_BADGE -> FcpTextLayer(
            id = id,
            name = name,
            presetType = preset,
            primaryText = "ABSTRACT BADGE",
            scriptText = "",
            subtitleText = "MODERN GEOMETRIC LOOK",
            badgeText = "BADGE",
            primaryFontAsset = "Wotham.ttf",
            fontSizeSp = 24f,
            accentColor = Color(0xFFF97316),
            isVisible = true,
            offsetY = offsetY
        )
        FcpTitlePresetType.CYBER_NEON -> FcpTextLayer(
            id = id,
            name = name,
            presetType = preset,
            primaryText = "CYBER NEON",
            scriptText = "Futuristic",
            subtitleText = "TOKYO NIGHT DRIFT",
            badgeText = "LIVE",
            primaryFontAsset = "Outfit-Bold.ttf",
            scriptFontAsset = "Thesignature.ttf",
            fontSizeSp = 26f,
            accentColor = Color(0xFFEC4899),
            isVisible = true,
            offsetY = offsetY
        )
        FcpTitlePresetType.MINIMAL_CLEAN -> FcpTextLayer(
            id = id,
            name = name,
            presetType = preset,
            primaryText = "MINIMALIST",
            scriptText = "",
            subtitleText = "LESS IS MORE",
            badgeText = "",
            primaryFontAsset = "Comfortaa-Bold.ttf",
            fontSizeSp = 22f,
            accentColor = Color.White,
            isVisible = true,
            offsetY = offsetY
        )
        FcpTitlePresetType.RETRO_VHS -> FcpTextLayer(
            id = id,
            name = name,
            presetType = preset,
            primaryText = "SYNTHWAVE '84",
            scriptText = "Retro Live",
            subtitleText = "NEON NIGHTS & CHROME",
            badgeText = "REC ●",
            primaryFontAsset = "Wotham.ttf",
            scriptFontAsset = "Thesignature.ttf",
            fontSizeSp = 26f,
            textColor = Color(0xFFFF007F),
            secondaryTextColor = Color(0xFF00F0FF),
            isGradientText = true,
            accentColor = Color(0xFF00F0FF),
            inAnimation = TextInAnimation.GLITCH_IN,
            comboAnimation = TextComboAnimation.NEON_FLICKER,
            isVisible = true,
            offsetY = offsetY
        )
        FcpTitlePresetType.LUXURY_SERIF -> FcpTextLayer(
            id = id,
            name = name,
            presetType = preset,
            primaryText = "VOGUE NOIR",
            scriptText = "Collection",
            subtitleText = "AUTUMN / WINTER EDITION",
            badgeText = "HAUTE",
            primaryFontAsset = "Comfortaa-Bold.ttf",
            scriptFontAsset = "Thesignature.ttf",
            fontSizeSp = 25f,
            textColor = Color(0xFFFDE68A),
            accentColor = Color(0xFFD4AF37),
            letterSpacingSp = 3.5f,
            inAnimation = TextInAnimation.FADE_IN,
            comboAnimation = TextComboAnimation.PULSE,
            isVisible = true,
            offsetY = offsetY
        )
        FcpTitlePresetType.KINETIC_PUNCH -> FcpTextLayer(
            id = id,
            name = name,
            presetType = preset,
            primaryText = "DON'T MISS THIS",
            scriptText = "Wait for it...",
            subtitleText = "WATCH TILL THE VERY END",
            badgeText = "VIRAL",
            primaryFontAsset = "Outfit-Bold.ttf",
            scriptFontAsset = "Thesignature.ttf",
            fontSizeSp = 28f,
            textColor = Color.Black,
            accentColor = Color(0xFFFFEB3B),
            hasBackgroundPill = true,
            inAnimation = TextInAnimation.BOUNCE_IN,
            comboAnimation = TextComboAnimation.HEARTBEAT,
            isVisible = true,
            offsetY = offsetY
        )
        FcpTitlePresetType.SUBTITLE_CARD -> FcpTextLayer(
            id = id,
            name = name,
            presetType = preset,
            primaryText = "Here is what happens next in the scene...",
            scriptText = "",
            subtitleText = "",
            badgeText = "",
            primaryFontAsset = "Istok-Regular.ttf",
            fontSizeSp = 18f,
            textColor = Color.White,
            accentColor = Color(0xFF38BDF8),
            hasBackgroundPill = true,
            inAnimation = TextInAnimation.SLIDE_UP,
            outAnimation = TextOutAnimation.FADE_OUT,
            isVisible = true,
            offsetY = offsetY + 60f
        )
    }
}
enum class FcpTransitionType(
    val label: String,
    val icon: ImageVector,
    val description: String,
    val effect: VideoTransitionEffect? = null
) {
    NONE("Cut", Lucide.X, "Direct instant cut with no transition effect", null),
    CROSS_DISSOLVE("Dissolve", Lucide.Layers, "Soft atmospheric dissolve bridging outgoing and incoming video", VideoTransitionEffect.CROSS_DISSOLVE),
    DIP_TO_BLACK("Dip Black", Lucide.Moon, "Fades down to pure black at cut, then reveals incoming video", VideoTransitionEffect.DIP_TO_BLACK),
    DIP_TO_WHITE("Dip White", Lucide.Sun, "Dynamic cinematic white flash transition between scenes", VideoTransitionEffect.DIP_TO_WHITE),
    FILM_BLOOM("Light Bloom", Lucide.Sparkles, "Warm golden film flash and bloom over cut", VideoTransitionEffect.FILM_BLOOM_FADE),
    PUSH_LEFT("Push Left", Lucide.ArrowLeft, "Dynamic push slide transition sliding left into next video", VideoTransitionEffect.PUSH_LEFT),
    PUSH_RIGHT("Push Right", Lucide.ArrowRight, "Dynamic push slide transition sliding right into next video", VideoTransitionEffect.PUSH_RIGHT),
    PUSH_UP("Push Up", Lucide.ArrowUp, "Dynamic push slide transition sliding upward into next video", VideoTransitionEffect.PUSH_UP),
    PUSH_DOWN("Push Down", Lucide.ArrowDown, "Dynamic push slide transition sliding downward into next video", VideoTransitionEffect.PUSH_DOWN),
    COVER_SLIDE("Cover Slide", Lucide.Layers, "Incoming video slides directly over outgoing scene", VideoTransitionEffect.COVER_SLIDE_LEFT),
    PARALLAX("Parallax", Lucide.SlidersHorizontal, "Multi-plane parallax reveal with depth separation", VideoTransitionEffect.REVEAL_PARALLAX),
    WIPE_HORIZONTAL("Linear Wipe", Lucide.ArrowRight, "Crisp horizontal wipe curtain revealing incoming video", VideoTransitionEffect.WIPE_HORIZONTAL),
    WIPE_DIAGONAL("Diagonal Wipe", Lucide.Maximize2, "45-degree diagonal geometric wipe across the frame", VideoTransitionEffect.WIPE_DIAGONAL),
    CLOCK_SWEEP("Clock Sweep", Lucide.Clock, "Radial clockhand rotation wipe unveiling next scene", VideoTransitionEffect.CLOCK_RADIAL_WIPE),
    BARN_DOORS("Barn Doors", Lucide.Split, "Center outward vertical split barn door reveal", VideoTransitionEffect.BARN_DOORS_SPLIT),
    VENETIAN_BLINDS("Blinds", Lucide.Menu, "Mechanical horizontal venetian slats reveal incoming video", VideoTransitionEffect.VENETIAN_BLINDS),
    CIRCLE_IRIS("Circle Iris", Lucide.Circle, "Circular camera aperture expanding from the center", VideoTransitionEffect.CIRCLE_IRIS_OPEN),
    PINHOLE_SNAP("Pinhole", Lucide.Eye, "Aperture contracts to a center pinhole then snaps open", VideoTransitionEffect.CIRCLE_PINHOLE_CLOSE),
    DIAMOND_IRIS("Diamond Iris", Lucide.Square, "Geometric diamond aperture opening across screen", VideoTransitionEffect.DIAMOND_SHUTTER),
    QUAD_SHUTTER("Quad Split", Lucide.Split, "Four-corner geometric quadrant shutter separation", VideoTransitionEffect.CORNER_QUAD_SPLIT),
    ZOOM_IN("Zoom Punch", Lucide.Maximize2, "High-energy camera crash zoom punch into the cut", VideoTransitionEffect.CROSS_ZOOM_IN),
    ZOOM_OUT("Pull Zoom", Lucide.ZoomOut, "Cinematic reverse pull zoom transition", VideoTransitionEffect.CROSS_ZOOM_OUT),
    WHIP_SPIN("Whip Spin", Lucide.RotateCw, "High-speed rotational whip blur across scenes", VideoTransitionEffect.WHIP_SPIN_ROTATE),
    CUBE_3D("3D Cube", Lucide.Box, "3D perspective cube rotation spinning to next angle", VideoTransitionEffect.CUBE_ROTATE_3D),
    PAGE_FLIP_3D("Page Flip", Lucide.BookOpen, "3D perspective card page turning to next video", VideoTransitionEffect.FLIP_CARD_3D),
    GLITCH("Glitch Slice", Lucide.Zap, "Digital RGB chromatic aberration glitch slice cut", VideoTransitionEffect.GLITCH_SLICE_SHIFT),
    // Legacy aliases:
    CROSSFADE("Crossfade", Lucide.Layers, "Soft atmospheric dissolve bridging outgoing and incoming video", VideoTransitionEffect.CROSS_DISSOLVE),
    WIPE_RIGHT("Wipe Right", Lucide.ArrowRight, "Horizontal wipe curtain revealing incoming video left-to-right", VideoTransitionEffect.WIPE_HORIZONTAL),
    WIPE_LEFT("Wipe Left", Lucide.ArrowLeft, "Horizontal wipe curtain revealing incoming video right-to-left", VideoTransitionEffect.COVER_SLIDE_LEFT),
    SLIDE_LEFT("Slide", Lucide.Move, "Dynamic push slide transition sliding into next video", VideoTransitionEffect.PUSH_LEFT);
    companion object {
        fun fromEffect(effect: VideoTransitionEffect?): FcpTransitionType {
            if (effect == null) return NONE
            return entries.firstOrNull { it.effect == effect } ?: CROSS_DISSOLVE
        }
    }
}
enum class FcpVisualEffect(
    val label: String,
    val icon: ImageVector,
    val description: String
) {
    NONE("None", Lucide.X, "Clean unaltered visual look"),
    GLITCH("Glitch", Lucide.Zap, "Digital RGB chromatic aberration & scanlines"),
    VHS_RETRO("VHS 90s", Lucide.Tv, "Retro CRT scanlines & tracking tape noise"),
    FILM_GRAIN("Film Grain", Lucide.Sparkles, "Organic 35mm analog cinema film grain"),
    CINEMA_BLOOM("Dreamy Bloom", Lucide.Sun, "Soft luminous highlight diffusion glow"),
    PRISM_SPLIT("Prism RGB", Lucide.Layers, "Chromatic lens dispersion & edge fringes"),
    VIGNETTE_MOOD("Vignette", Lucide.Circle, "Dramatic cinematic peripheral dark falloff"),
    NOIR_CONTRAST("Noir Mono", Lucide.Moon, "High-contrast atmospheric monochrome"),
    ANAMORPHIC_FLARE("Anamorphic", Lucide.Maximize2, "Horizontal cinematic blue streak flare"),
    CYBER_SCANLINE("Cyber Scan", Lucide.Terminal, "Sci-fi holographic matrix scanlines & teal grid")
}
enum class FcpClipAnimation(
    val label: String,
    val icon: ImageVector,
    val description: String,
    val badgeLabel: String
) {
    NONE("None", Lucide.X, "Clean unaltered camera framing", "NONE"),
    SHAKE("Shake", Lucide.Activity, "High-energy camera shake with dynamic jitter", "SHAKE"),
    BEAT_PULSE("Pulse", Lucide.Flame, "Rhythmic beat pulse and scale punch", "PULSE"),
    ZOOM_IN("Zoom In", Lucide.ZoomIn, "Slow dramatic dolly zoom into subject", "ZOOM IN"),
    ZOOM_OUT("Zoom Out", Lucide.ZoomOut, "Expansive cinematic pull-back revealing context", "ZOOM OUT"),
    CAMERA_JITTER("Handheld", Lucide.Camera, "Natural organic handheld drift and motion", "HANDHELD"),
    PAN_LEFT("Pan Left", Lucide.ArrowLeft, "Continuous cinematic slide to the left", "PAN L"),
    PAN_RIGHT("Pan Right", Lucide.ArrowRight, "Continuous cinematic slide to the right", "PAN R"),
    FLASH_STROBE("Strobe", Lucide.Sparkles, "High-impact rhythmic luminance strobe flash", "STROBE"),
    WOBBLE("Wobble", Lucide.RotateCw, "Subtle rotational tilt and sway", "WOBBLE"),
    SWAY_DRIFT("Sway Drift", Lucide.Wind, "Gentle floating pendulum sway and breathe", "DRIFT")
}
data class FcpAnimationTransforms(
    val scale: Float = 1.0f,
    val panX: Float = 0f,
    val panY: Float = 0f,
    val rotationZ: Float = 0f,
    val flashAlpha: Float = 0f
)
fun calculateAnimationTransforms(
    animation: FcpClipAnimation,
    intensity: Float,
    timeSec: Float,
    progress: Float
): FcpAnimationTransforms {
    val normInt = intensity.coerceIn(0.1f, 1.0f)
    return when (animation) {
        FcpClipAnimation.NONE -> FcpAnimationTransforms()
        FcpClipAnimation.SHAKE -> {
            val s = 1.0f + (0.09f * normInt)
            val px = (sin(timeSec * 38f) * 16f + cos(timeSec * 55f) * 8f) * normInt
            val py = (cos(timeSec * 45f) * 14f + sin(timeSec * 33f) * 7f) * normInt
            val rot = (sin(timeSec * 29f) * 1.8f) * normInt
            FcpAnimationTransforms(scale = s, panX = px, panY = py, rotationZ = rot)
        }
        FcpClipAnimation.BEAT_PULSE -> {
            val period = 0.6f
            val phase = (timeSec % period) / period
            val decay = (1f - phase).pow(2.5f)
            val s = 1.0f + (0.12f * decay * normInt)
            FcpAnimationTransforms(scale = s)
        }
        FcpClipAnimation.ZOOM_IN -> {
            val s = 1.0f + (0.24f * progress * normInt)
            FcpAnimationTransforms(scale = s)
        }
        FcpClipAnimation.ZOOM_OUT -> {
            val s = 1.0f + (0.24f * (1f - progress) * normInt)
            FcpAnimationTransforms(scale = s)
        }
        FcpClipAnimation.CAMERA_JITTER -> {
            val s = 1.0f + (0.05f * normInt)
            val px = (sin(timeSec * 3.4f) * 9f + cos(timeSec * 5.1f) * 5f) * normInt
            val py = (cos(timeSec * 4.2f) * 8f + sin(timeSec * 2.8f) * 4f) * normInt
            val rot = (sin(timeSec * 2.2f) * 0.8f) * normInt
            FcpAnimationTransforms(scale = s, panX = px, panY = py, rotationZ = rot)
        }
        FcpClipAnimation.PAN_LEFT -> {
            val s = 1.15f
            val px = (40f * (0.5f - progress)) * normInt
            FcpAnimationTransforms(scale = s, panX = px)
        }
        FcpClipAnimation.PAN_RIGHT -> {
            val s = 1.15f
            val px = (40f * (progress - 0.5f)) * normInt
            FcpAnimationTransforms(scale = s, panX = px)
        }
        FcpClipAnimation.FLASH_STROBE -> {
            val period = 0.4f
            val phase = (timeSec % period) / period
            val decay = (1f - phase).pow(3f)
            val flashAlpha = 0.35f * decay * normInt
            val s = 1.0f + (0.04f * decay * normInt)
            FcpAnimationTransforms(scale = s, flashAlpha = flashAlpha)
        }
        FcpClipAnimation.WOBBLE -> {
            val rot = (sin(timeSec * 4.5f) * 3.2f) * normInt
            val s = 1.05f
            FcpAnimationTransforms(scale = s, rotationZ = rot)
        }
        FcpClipAnimation.SWAY_DRIFT -> {
            val rot = (sin(timeSec * 1.8f) * 1.6f) * normInt
            val px = (cos(timeSec * 1.4f) * 6f) * normInt
            val py = (sin(timeSec * 2.1f) * 4f) * normInt
            val s = 1.04f + (0.02f * sin(timeSec * 2.5f) * normInt)
            FcpAnimationTransforms(scale = s, panX = px, panY = py, rotationZ = rot)
        }
    }
}
enum class FcpColorFocusSection { ADJUSTMENTS, FILTERS }

enum class KeyframeEasing(val label: String, val shortLabel: String) {
    EASE_IN_OUT("Ease In-Out", "Smooth"),
    LINEAR("Linear", "Linear"),
    EASE_IN("Ease In", "Ease In"),
    EASE_OUT("Ease Out", "Ease Out"),
    SPRING("Spring", "Bounce")
}

enum class KeyframeMotionPreset(val label: String) {
    ZOOM_IN("Zoom In"),
    ZOOM_OUT("Zoom Out"),
    PAN_SWEEP("Pan Sweep"),
    POP_IN("Pop In")
}

internal const val FCP_KEYFRAME_SNAP_SEC = 0.10f

data class FcpKeyframe(
    val timeOffsetSec: Float,
    val scale: Float = 1f,
    val panX: Float = 0f,
    val panY: Float = 0f,
    val rotationAngle: Float = 0f,
    val easing: KeyframeEasing = KeyframeEasing.EASE_IN_OUT
)

internal fun evaluateKeyframeEasing(easing: KeyframeEasing, rawT: Float): Float {
    val t = rawT.coerceIn(0f, 1f)
    return when (easing) {
        KeyframeEasing.LINEAR -> t
        KeyframeEasing.EASE_IN -> t * t * t
        KeyframeEasing.EASE_OUT -> {
            val inv = 1f - t
            1f - inv * inv * inv
        }
        KeyframeEasing.EASE_IN_OUT -> t * t * (3f - 2f * t)
        KeyframeEasing.SPRING -> {
            val inv = t - 1f
            1f + 2.70158f * inv * inv * inv + 1.70158f * inv * inv
        }
    }
}

internal fun lerpAngleDegrees(startDeg: Float, endDeg: Float, t: Float): Float {
    val delta = (((endDeg - startDeg) % 360f) + 540f) % 360f - 180f
    return startDeg + delta * t
}

data class FcpClip(
    val id: String = UUID.randomUUID().toString(),
    val uri: Uri,
    val name: String,
    val durationSec: Float = 15f,
    val trimStartSec: Float = 0f,
    val trimEndSec: Float = 15f,
    val speed: Float = 1f,
    val brightness: Float = 0f,    // -50..50 (default 0)
    val exposure: Float = 0f,      // -50..50 (default 0)
    val highlights: Float = 0f,    // -50..50 (default 0)
    val shadows: Float = 0f,       // -50..50 (default 0)
    val contrast: Float = 100f,    // 50..150 (default 100)
    val saturation: Float = 100f,  // 0..200 (default 100)
    val temperature: Float = 0f,   // -50..50 (default 0)
    val tint: Float = 0f,          // -50..50 (default 0)
    val lut: FcpLutPreset = FcpLutPreset.NONE,
    val effect: FcpVisualEffect = FcpVisualEffect.NONE,
    val effectIntensity: Float = 0.8f,
    val animationEffect: FcpClipAnimation = FcpClipAnimation.NONE,
    val animationIntensity: Float = 0.8f,
    val roleColor: Color = Color(0xFF0A84FF),
    val scale: Float = 1f,
    val panX: Float = 0f,
    val panY: Float = 0f,
    val isMirrored: Boolean = false,
    val rotationAngle: Float = 0f,
    val isDurationLoaded: Boolean = false,
    val transitionToNext: FcpTransitionType = FcpTransitionType.NONE,
    val transitionDurationSec: Float = 0.8f,
    val transitionEasing: TransitionEasing = TransitionEasing.APPLE_SMOOTH,
    val vignette: Float = 0f,
    val sharpen: Float = 0f,
    val keyframes: List<FcpKeyframe> = emptyList()
) {
    val sourceTrimmedDurationSec: Float get() = (trimEndSec - trimStartSec).coerceAtLeast(0.25f)
    val trimmedDurationSec: Float get() = (sourceTrimmedDurationSec / speed.coerceAtLeast(0.1f)).coerceAtLeast(0.2f)
}

internal fun evaluateClipTransformAt(clip: FcpClip?, clipElapsedSec: Float): FcpKeyframe {
    if (clip == null) return FcpKeyframe(0f, 1f, 0f, 0f, 0f)
    val kfs = clip.keyframes
    if (kfs.isEmpty()) {
        return FcpKeyframe(
            timeOffsetSec = clipElapsedSec,
            scale = clip.scale,
            panX = clip.panX,
            panY = clip.panY,
            rotationAngle = clip.rotationAngle
        )
    }
    val sorted = if (kfs.size <= 1) kfs else kfs.sortedBy { it.timeOffsetSec }
    if (sorted.size == 1 || clipElapsedSec <= sorted.first().timeOffsetSec) return sorted.first()
    if (clipElapsedSec >= sorted.last().timeOffsetSec) return sorted.last()
    val idxAfter = sorted.indexOfFirst { it.timeOffsetSec >= clipElapsedSec }.coerceAtLeast(1)
    val a = sorted[idxAfter - 1]
    val b = sorted[idxAfter]
    val span = (b.timeOffsetSec - a.timeOffsetSec).coerceAtLeast(0.001f)
    val rawT = ((clipElapsedSec - a.timeOffsetSec) / span).coerceIn(0f, 1f)
    val t = evaluateKeyframeEasing(a.easing, rawT)
    return FcpKeyframe(
        timeOffsetSec = clipElapsedSec,
        scale = a.scale + (b.scale - a.scale) * t,
        panX = a.panX + (b.panX - a.panX) * t,
        panY = a.panY + (b.panY - a.panY) * t,
        rotationAngle = lerpAngleDegrees(a.rotationAngle, b.rotationAngle, t),
        easing = a.easing
    )
}

internal fun applyTransformToClipAtPlayhead(
    clip: FcpClip,
    clipElapsedSec: Float,
    newScale: Float,
    newPanX: Float,
    newPanY: Float,
    newRotation: Float
): FcpClip {
    if (clip.keyframes.isEmpty()) {
        return clip.copy(
            scale = newScale,
            panX = newPanX,
            panY = newPanY,
            rotationAngle = newRotation
        )
    }
    val existingIdx = clip.keyframes.indexOfFirst { abs(it.timeOffsetSec - clipElapsedSec) < FCP_KEYFRAME_SNAP_SEC }
    val preservedEasing = if (existingIdx >= 0) clip.keyframes[existingIdx].easing else KeyframeEasing.EASE_IN_OUT
    val updatedKf = FcpKeyframe(
        timeOffsetSec = if (existingIdx >= 0) clip.keyframes[existingIdx].timeOffsetSec else clipElapsedSec.coerceIn(0f, clip.trimmedDurationSec),
        scale = newScale,
        panX = newPanX,
        panY = newPanY,
        rotationAngle = newRotation,
        easing = preservedEasing
    )
    val nextKfs = clip.keyframes.toMutableList().apply {
        if (existingIdx >= 0) set(existingIdx, updatedKf) else add(updatedKf)
    }.sortedBy { it.timeOffsetSec }
    return clip.copy(keyframes = nextKfs)
}

internal fun toggleClipKeyframeAt(clip: FcpClip, clipElapsedSec: Float): Pair<FcpClip, Boolean> {
    val existingIdx = clip.keyframes.indexOfFirst { abs(it.timeOffsetSec - clipElapsedSec) < FCP_KEYFRAME_SNAP_SEC }
    return if (existingIdx >= 0) {
        val nextKfs = clip.keyframes.toMutableList().apply { removeAt(existingIdx) }
        clip.copy(keyframes = nextKfs) to false
    } else {
        val evaluated = evaluateClipTransformAt(clip, clipElapsedSec)
        val newKf = FcpKeyframe(
            timeOffsetSec = clipElapsedSec.coerceIn(0f, clip.trimmedDurationSec),
            scale = evaluated.scale,
            panX = evaluated.panX,
            panY = evaluated.panY,
            rotationAngle = evaluated.rotationAngle,
            easing = evaluated.easing
        )
        val nextKfs = (clip.keyframes + newKf).sortedBy { it.timeOffsetSec }
        clip.copy(keyframes = nextKfs) to true
    }
}

internal fun updateClipKeyframeEasingAt(clip: FcpClip, clipElapsedSec: Float, easing: KeyframeEasing): FcpClip {
    if (clip.keyframes.isEmpty()) return clip
    val sorted = clip.keyframes.sortedBy { it.timeOffsetSec }
    val targetIdx = sorted.indexOfFirst { abs(it.timeOffsetSec - clipElapsedSec) < FCP_KEYFRAME_SNAP_SEC }
        .takeIf { it >= 0 }
        ?: sorted.indexOfLast { it.timeOffsetSec <= clipElapsedSec }
            .takeIf { it >= 0 }
        ?: 0
    val nextKfs = sorted.mapIndexed { idx, kf ->
        if (idx == targetIdx) kf.copy(easing = easing) else kf
    }
    return clip.copy(keyframes = nextKfs)
}

internal fun applyKeyframePresetToClip(clip: FcpClip, preset: KeyframeMotionPreset): FcpClip {
    val dur = clip.trimmedDurationSec.coerceAtLeast(0.4f)
    val presetKfs = when (preset) {
        KeyframeMotionPreset.ZOOM_IN -> listOf(
            FcpKeyframe(0f, scale = 1.0f, panX = 0f, panY = 0f, rotationAngle = 0f, easing = KeyframeEasing.EASE_OUT),
            FcpKeyframe(dur, scale = 1.32f, panX = 0f, panY = 0f, rotationAngle = 0f, easing = KeyframeEasing.EASE_OUT)
        )
        KeyframeMotionPreset.ZOOM_OUT -> listOf(
            FcpKeyframe(0f, scale = 1.32f, panX = 0f, panY = 0f, rotationAngle = 0f, easing = KeyframeEasing.EASE_IN_OUT),
            FcpKeyframe(dur, scale = 1.0f, panX = 0f, panY = 0f, rotationAngle = 0f, easing = KeyframeEasing.EASE_IN_OUT)
        )
        KeyframeMotionPreset.PAN_SWEEP -> listOf(
            FcpKeyframe(0f, scale = 1.18f, panX = -48f, panY = 0f, rotationAngle = 0f, easing = KeyframeEasing.EASE_IN_OUT),
            FcpKeyframe(dur, scale = 1.18f, panX = 48f, panY = 0f, rotationAngle = 0f, easing = KeyframeEasing.EASE_IN_OUT)
        )
        KeyframeMotionPreset.POP_IN -> listOf(
            FcpKeyframe(0f, scale = 0.84f, panX = 0f, panY = 0f, rotationAngle = -2f, easing = KeyframeEasing.SPRING),
            FcpKeyframe((dur * 0.45f).coerceIn(0.25f, dur), scale = 1.0f, panX = 0f, panY = 0f, rotationAngle = 0f, easing = KeyframeEasing.EASE_OUT)
        )
    }
    return clip.copy(keyframes = presetKfs)
}

internal fun splitClipKeyframes(
    clip: FcpClip,
    splitClipElapsed: Float
): Pair<List<FcpKeyframe>, List<FcpKeyframe>> {
    if (clip.keyframes.isEmpty()) return emptyList<FcpKeyframe>() to emptyList()
    val sorted = clip.keyframes.sortedBy { it.timeOffsetSec }
    val mid = evaluateClipTransformAt(clip, splitClipElapsed)
    val rawFirst = sorted.filter { it.timeOffsetSec <= splitClipElapsed + 0.04f }
        .map { it.copy(timeOffsetSec = it.timeOffsetSec.coerceIn(0f, splitClipElapsed)) }
    val rawSecond = sorted.filter { it.timeOffsetSec >= splitClipElapsed - 0.04f }
        .map { it.copy(timeOffsetSec = (it.timeOffsetSec - splitClipElapsed).coerceAtLeast(0f)) }

    val hasKeyframesBefore = sorted.any { it.timeOffsetSec < splitClipElapsed - 0.04f }
    val hasKeyframesAfter = sorted.any { it.timeOffsetSec > splitClipElapsed + 0.04f }

    val firstOut = if (hasKeyframesAfter && rawFirst.none { abs(it.timeOffsetSec - splitClipElapsed) < 0.04f }) {
        (rawFirst + mid.copy(timeOffsetSec = splitClipElapsed)).sortedBy { it.timeOffsetSec }
    } else {
        rawFirst
    }
    val secondOut = if (hasKeyframesBefore && rawSecond.none { it.timeOffsetSec < 0.04f }) {
        (listOf(mid.copy(timeOffsetSec = 0f)) + rawSecond).sortedBy { it.timeOffsetSec }
    } else {
        rawSecond
    }
    return firstOut to secondOut
}

@Composable
internal fun Modifier.timelineTrimDragGesture(
    vararg keys: Any?,
    onStart: () -> Unit,
    onDragDeltaPx: (Float) -> Unit,
    onEnd: () -> Unit = {}
): Modifier {
    val latestOnStart by rememberUpdatedState(onStart)
    val latestOnDrag by rememberUpdatedState(onDragDeltaPx)
    val latestOnEnd by rememberUpdatedState(onEnd)
    var layoutCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    return this
        .onGloballyPositioned { coords -> layoutCoords = coords }
        .pointerInput(*keys) {
            fun toWindowX(localPos: Offset): Float =
                layoutCoords?.takeIf { it.isAttached }?.localToWindow(localPos)?.x ?: localPos.x

            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                if (down.isConsumed) return@awaitEachGesture
                val touchSlop = viewConfiguration.touchSlop
                val startWindowX = toWindowX(down.position)
                var lastWindowX = startWindowX
                var gestureStarted = false
                try {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.count { it.pressed } >= 2) break
                        val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                        if (change == null || !change.pressed || change.isConsumed) break
                        val currentWindowX = toWindowX(change.position)
                        if (!gestureStarted) {
                            val totalDx = currentWindowX - startWindowX
                            if (kotlin.math.abs(totalDx) > touchSlop) {
                                gestureStarted = true
                                latestOnStart()
                                change.consume()
                                if (kotlin.math.abs(totalDx) < 350f) {
                                    latestOnDrag(totalDx)
                                }
                                lastWindowX = currentWindowX
                            }
                        } else {
                            val dx = currentWindowX - lastWindowX
                            lastWindowX = currentWindowX
                            change.consume()
                            if (kotlin.math.abs(dx) > 0.1f && kotlin.math.abs(dx) < 350f) {
                                latestOnDrag(dx)
                            }
                        }
                    }
                } finally {
                    if (gestureStarted) {
                        latestOnEnd()
                    }
                }
            }
        }
}
data class FcpTimelineClipSpan(
    val clip: FcpClip,
    val timelineStartSec: Float,
    val timelineEndSec: Float
) {
    val durationSec: Float get() = (timelineEndSec - timelineStartSec).coerceAtLeast(0.1f)
}
private fun buildTimelineSpans(clips: List<FcpClip>): List<FcpTimelineClipSpan> {
    var accum = 0f
    return clips.map { clip ->
        val start = accum
        val dur = clip.trimmedDurationSec
        accum += dur
        FcpTimelineClipSpan(clip, start, accum)
    }
}
data class FcpCustomAudio(
    val uri: Uri,
    val name: String,
    val durationSec: Float = 0f,
    val volume: Float = 1.0f,
    val isExtractedFromVideo: Boolean = false,
    val muteOriginalVideo: Boolean = true,
    val loopAudio: Boolean = true,
    val trimStartSec: Float = 0f,
    val trimEndSec: Float = 0f,
    val fadeInSec: Float = 0f,
    val fadeOutSec: Float = 0f,
    val autoDucking: Boolean = false,
    val duckingAmountDb: Float = -12f,
    val musicTrackId: String? = null,
    val musicTitle: String? = null,
    val musicArtist: String? = null,
    val musicAlbum: String? = null,
    val musicCoverUrl: String? = null,
    val musicAudioUrl: String? = null,
    val musicStartSec: Int = 0,
    val musicDurationSec: Int = 15,
    val musicShowLyrics: Boolean = false,
    val mixedInExport: Boolean = false
) {
    fun toAttachedMusicSelection(): com.chroma.studio.data.AttachedMusicSelection? {
        val id = musicTrackId?.takeIf { it.isNotBlank() } ?: return null
        return com.chroma.studio.data.AttachedMusicSelection(
            trackId = id,
            title = musicTitle ?: name,
            artist = musicArtist.orEmpty(),
            album = musicAlbum.orEmpty(),
            coverUrl = musicCoverUrl.orEmpty(),
            audioUrl = musicAudioUrl ?: uri.toString(),
            startSec = musicStartSec,
            durationSec = musicDurationSec.coerceAtLeast(5),
            totalTrackSec = durationSec.toInt().coerceAtLeast(musicDurationSec.coerceAtLeast(15)),
            showLyricsSticker = musicShowLyrics,
            mixedInVideo = mixedInExport
        )
    }
    /** Effective trim-out point inside the source file (0 / invalid => whole file). */
    val effectiveTrimEndSec: Float
        get() = if (trimEndSec > trimStartSec + 0.1f) trimEndSec
        else if (durationSec > trimStartSec + 0.1f) durationSec
        else trimStartSec + 1f
    /** Length of the audio segment that actually plays (after trimming). */
    val trimmedLengthSec: Float
        get() = (effectiveTrimEndSec - trimStartSec).coerceAtLeast(0.1f)
    /** False when neither a trim-out point nor the file duration is known (duration probe failed). */
    val hasKnownBounds: Boolean
        get() = trimEndSec > trimStartSec + 0.1f || durationSec > trimStartSec + 0.1f
}
/**
 * Position inside the source audio file (ms) that should be audible when the timeline is at [timelineSec].
 * Honors the trim in/out points: a looping soundtrack wraps around the trimmed segment,
 * a non-looping one holds at the trim-out point.
 */
private fun FcpCustomAudio.sourcePositionMsAt(timelineSec: Float): Long {
    val segmentMs = (trimmedLengthSec * 1000f).toLong().coerceAtLeast(100L)
    val timelineMs = (timelineSec * 1000f).toLong().coerceAtLeast(0L)
    if (!hasKnownBounds) return (trimStartSec * 1000f).toLong() + timelineMs // unknown length: play straight through
    val relativeMs = if (loopAudio) timelineMs % segmentMs else timelineMs.coerceAtMost(segmentMs)
    return (trimStartSec * 1000f).toLong() + relativeMs
}
/** True when a non-looping soundtrack has already played through its whole trimmed segment. */
private fun FcpCustomAudio.isFinishedAt(timelineSec: Float): Boolean =
    hasKnownBounds && !loopAudio && (timelineSec * 1000f) >= (trimmedLengthSec * 1000f)
/**
 * Last-resort gallery saver used when ExportHelper.saveVideoToGallery fails or returns null.
 * API 29+: scoped-storage MediaStore insert (IS_PENDING) into Movies/ChromaStudio — no permission needed.
 * API <29: copies into the public Movies dir (needs WRITE_EXTERNAL_STORAGE) and registers it with MediaStore.
 */
private fun saveVideoViaMediaStoreFallback(context: Context, source: File, title: String): Uri? {
    return try {
        if (!source.exists() || source.length() == 0L) return null
        val resolver = context.contentResolver
        val displayName = "$title.mp4"
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            val values = android.content.ContentValues().apply {
                put(android.provider.MediaStore.Video.Media.DISPLAY_NAME, displayName)
                put(android.provider.MediaStore.Video.Media.TITLE, title)
                put(android.provider.MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(android.provider.MediaStore.Video.Media.RELATIVE_PATH, "Movies/ChromaStudio")
                put(android.provider.MediaStore.Video.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: run {
                    values.put(android.provider.MediaStore.Video.Media.RELATIVE_PATH, "DCIM/ChromaStudio")
                    resolver.insert(android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                } ?: return null
            try {
                resolver.openOutputStream(uri)?.use { out -> source.inputStream().use { it.copyTo(out) } }
                    ?: run { resolver.delete(uri, null, null); return null }
                val done = android.content.ContentValues().apply {
                    put(android.provider.MediaStore.Video.Media.IS_PENDING, 0)
                }
                resolver.update(uri, done, null, null)
                uri
            } catch (t: Throwable) {
                try { resolver.delete(uri, null, null) } catch (_: Throwable) {}
                throw t
            }
        } else {
            @Suppress("DEPRECATION")
            val dir = File(android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_MOVIES), "ChromaStudio")
            if (!dir.exists() && !dir.mkdirs()) return null
            val dest = File(dir, displayName)
            source.copyTo(dest, overwrite = true)
            val values = android.content.ContentValues().apply {
                put(android.provider.MediaStore.Video.Media.DISPLAY_NAME, displayName)
                put(android.provider.MediaStore.Video.Media.TITLE, title)
                put(android.provider.MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                @Suppress("DEPRECATION")
                put(android.provider.MediaStore.Video.Media.DATA, dest.absolutePath)
            }
            var scannedUri: Uri? = null
            android.media.MediaScannerConnection.scanFile(
                context,
                arrayOf(dest.absolutePath),
                arrayOf("video/mp4")
            ) { _, u -> scannedUri = u }
            scannedUri ?: resolver.insert(android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: Uri.fromFile(dest)
        }
    } catch (t: Throwable) {
        android.util.Log.e("FinalCutProVideoEditor", "MediaStore fallback save failed", t)
        null
    }
}
/** Minimum length a soundtrack trim may shrink to. */
internal const val FCP_MIN_AUDIO_TRIM_SEC = 0.5f
/** Timeline zoom limits (dp per second). */
internal const val FCP_MIN_PPS = 6f
internal const val FCP_MAX_PPS = 320f
data class FcpEditorSnapshot(
    val clips: List<FcpClip>,
    val textLayers: List<FcpTextLayer>,
    val customAudio: FcpCustomAudio?
)
internal fun decodeScaledTimelineImageThumbnail(
    context: Context,
    uri: Uri,
    maxDimPx: Int = 180
): Bitmap? {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        try {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val w = info.size.width.coerceAtLeast(1)
                val h = info.size.height.coerceAtLeast(1)
                val maxSide = maxOf(w, h)
                if (maxSide > maxDimPx) {
                    val scale = maxDimPx.toFloat() / maxSide.toFloat()
                    decoder.setTargetSize(
                        (w * scale).roundToInt().coerceAtLeast(1),
                        (h * scale).roundToInt().coerceAtLeast(1)
                    )
                }
            }
        } catch (_: Throwable) {}
    }
    return try {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val srcW = boundsOpts.outWidth
        val srcH = boundsOpts.outHeight
        if (srcW <= 0 || srcH <= 0) return null
        var inSample = 1
        while ((srcW / (inSample * 2)) >= maxDimPx || (srcH / (inSample * 2)) >= maxDimPx) {
            inSample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = inSample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
        }
    } catch (_: Throwable) {
        null
    }
}

private val fcpPhotoMimeCache = java.util.concurrent.ConcurrentHashMap<Uri, Boolean>()
fun isClipPhoto(context: Context, clip: FcpClip): Boolean =
    fcpPhotoMimeCache.getOrPut(clip.uri) {
        FcpTimelineExporter.isImageClip(context, clip)
    }
private fun queryMediaFileName(context: Context, uri: Uri): String {
    var name: String? = null
    if (uri.scheme == "content") {
        try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIdx != -1) {
                        name = cursor.getString(nameIdx)
                    }
                }
            }
        } catch (_: Throwable) {}
    }
    if (name.isNullOrBlank()) {
        name = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':') ?: "Audio Track"
    }
    return name
}
private fun extractVideoDurationSec(context: Context, uri: Uri): Float? {
    val retriever = MediaMetadataRetriever()
    return try {
        try {
            retriever.setDataSource(context, uri)
        } catch (_: Throwable) {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                retriever.setDataSource(pfd.fileDescriptor)
            }
        }
        val durStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
        val durMs = durStr?.toLongOrNull()
        if (durMs != null && durMs > 0L) {
            (durMs / 1000f).coerceAtLeast(0.25f)
        } else null
    } catch (_: Throwable) {
        null
    } finally {
        try { retriever.release() } catch (_: Throwable) {}
    }
}
/**
 * Builds a dynamic hardware ColorMatrix combining exposure, contrast, saturation,
 * temperature (cool/warm), tint (green/magenta), and LUT look in real time.
 */
private fun buildFcpColorMatrix(
    exposure: Float,
    contrast: Float,
    saturation: Float,
    temperature: Float,
    tint: Float,
    lut: FcpLutPreset = FcpLutPreset.NONE,
    brightness: Float = 0f,
    highlights: Float = 0f,
    shadows: Float = 0f
): android.graphics.ColorMatrix {
    val result = android.graphics.ColorMatrix()
    // 1. Saturation (0..200%, 100% = 1.0)
    val satFactor = (saturation / 100f).coerceIn(0f, 3f)
    if (abs(satFactor - 1f) > 0.01f) {
        result.postConcat(android.graphics.ColorMatrix().apply { setSaturation(satFactor) })
    }
    // 2. Exposure, Brightness, Highlights, Shadows & Contrast (Aligned with FFmpeg eq + colorbalance)
    val contFactor = (contrast / 100f).coerceIn(0.3f, 2.2f)
    val highNorm = (highlights / 50f).coerceIn(-1f, 1f)
    val shadNorm = (shadows / 50f).coerceIn(-1f, 1f)
    val totalScale = (contFactor * (1f + highNorm * 0.14f - shadNorm * 0.10f)).coerceIn(0.3f, 2.5f)
    val offset = (1f - totalScale) * 128f +
        com.chroma.studio.utils.FcpStudioAudioSynth.exposureOffset255(exposure + brightness) +
        highNorm * 14f +
        shadNorm * 24f
    if (abs(totalScale - 1f) > 0.01f || abs(offset) > 0.5f) {
        result.postConcat(
            android.graphics.ColorMatrix(
                floatArrayOf(
                    totalScale, 0f, 0f, 0f, offset,
                    0f, totalScale, 0f, 0f, offset,
                    0f, 0f, totalScale, 0f, offset,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }
    // 3. Temperature & Tint (White Balance)
    val tempNorm = (temperature / 50f).coerceIn(-1f, 1f)
    val tintNorm = (tint / 50f).coerceIn(-1f, 1f)
    if (abs(tempNorm) > 0.01f || abs(tintNorm) > 0.01f) {
        val rOffset = tempNorm * 28f + tintNorm * 18f
        val gOffset = -tintNorm * 28f
        val bOffset = -tempNorm * 28f + tintNorm * 18f
        result.postConcat(
            android.graphics.ColorMatrix(
                floatArrayOf(
                    1f, 0f, 0f, 0f, rOffset,
                    0f, 1f, 0f, 0f, gOffset,
                    0f, 0f, 1f, 0f, bOffset,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }
    // 4. LUT Matrix Transformations
    when (lut) {
        FcpLutPreset.TEAL_ORANGE -> {
            result.postConcat(
                android.graphics.ColorMatrix(
                    floatArrayOf(
                        1.18f, 0f, 0f, 0f, 16f,
                        0f, 1.02f, 0f, 0f, -2f,
                        0f, 0f, 0.88f, 0f, -12f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        FcpLutPreset.CYBER -> {
            result.postConcat(
                android.graphics.ColorMatrix(
                    floatArrayOf(
                        1.22f, 0f, 0f, 0f, 12f,
                        0f, 0.92f, 0f, 0f, -8f,
                        0f, 0f, 1.28f, 0f, 20f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        FcpLutPreset.NOIR -> {
            val bw = android.graphics.ColorMatrix().apply { setSaturation(0f) }
            val contrastBw = android.graphics.ColorMatrix(
                floatArrayOf(
                    1.35f, 0f, 0f, 0f, -30f,
                    0f, 1.35f, 0f, 0f, -30f,
                    0f, 0f, 1.35f, 0f, -30f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            bw.postConcat(contrastBw)
            result.postConcat(bw)
        }
        FcpLutPreset.WARM_GOLD -> {
            result.postConcat(
                android.graphics.ColorMatrix(
                    floatArrayOf(
                        1.15f, 0f, 0f, 0f, 22f,
                        0f, 1.05f, 0f, 0f, 10f,
                        0f, 0f, 0.82f, 0f, -16f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        FcpLutPreset.COOL_NORDIC -> {
            result.postConcat(
                android.graphics.ColorMatrix(
                    floatArrayOf(
                        0.90f, 0f, 0f, 0f, -8f,
                        0f, 1.02f, 0f, 0f, 4f,
                        0f, 0f, 1.22f, 0f, 24f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        FcpLutPreset.VINTAGE_FADE -> {
            val sat = android.graphics.ColorMatrix().apply { setSaturation(0.78f) }
            val vintage = android.graphics.ColorMatrix(
                floatArrayOf(
                    1.08f, 0f, 0f, 0f, 18f,
                    0f, 0.98f, 0f, 0f, 8f,
                    0f, 0f, 0.85f, 0f, 2f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            sat.postConcat(vintage)
            result.postConcat(sat)
        }
        FcpLutPreset.EMERALD -> {
            result.postConcat(
                android.graphics.ColorMatrix(
                    floatArrayOf(
                        0.88f, 0f, 0f, 0f, -10f,
                        0f, 1.18f, 0f, 0f, 14f,
                        0f, 0f, 0.95f, 0f, -4f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        FcpLutPreset.NONE -> {}
    }
    return result
}
private enum class VideoDrawerLevel(val heightDp: Dp) {
    COLLAPSED(62.dp),
    MID(280.dp),
    FULL(500.dp)
}
// ============================================================================
// MAIN SCREEN — CHROMA STUDIO WORKSPACE FOR VIDEO
// ============================================================================
@Composable
fun FinalCutProVideoEditorScreen(
    initialUri: Uri? = null,
    initialUris: List<Uri> = emptyList(),
    draftId: String? = null,
    initialTemplateHandoff: com.chroma.studio.data.PendingVideoTemplateHandoff? = null,
    initialRemixConfig: com.chroma.studio.model.FlashRemixConfig? = null,
    remixedFromAuthorUsername: String? = null,
    onDone: (startMs: Long, endMs: Long, clips: List<Uri>) -> Unit,
    onMusicAttached: (com.chroma.studio.data.AttachedMusicSelection?) -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val colors = LocalOscellionColors.current
    // Suppress Dynamic Island HUD overlay while in the Video Editor screen and clear caches on exit
    DisposableEffect(Unit) {
        com.chroma.studio.ui.components.DynamicIslandManager.isSuppressed = true
        onDispose {
            com.chroma.studio.ui.components.DynamicIslandManager.isSuppressed = false
            FcpThumbnailMemoryCache.clear()
        }
    }
    var pixelsPerSec by remember { mutableFloatStateOf(45f) } // dp per second in storyline (zoomable 15f..120f)
    // ── Clip & History State ──────────────────────────────────────────────
    var clips by remember { mutableStateOf<List<FcpClip>>(emptyList()) }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var undoStack by remember { mutableStateOf<List<FcpEditorSnapshot>>(emptyList()) }
    var redoStack by remember { mutableStateOf<List<FcpEditorSnapshot>>(emptyList()) }
    // ── Playback State ────────────────────────────────────────────────────
    var isPlaying by remember { mutableStateOf(false) }
    var currentTimeSec by remember { mutableFloatStateOf(0f) }
    var isUserScrubbing by remember { mutableStateOf(false) }
    var isAutoReplay by remember { mutableStateOf(true) }
    // ── UI / Workspace State ──────────────────────────────────────────────
    var activeTab by remember { mutableStateOf(FcpWorkspaceTab.TIMELINE) }
    var isTemplateRestrictedMode by remember(draftId, initialTemplateHandoff) {
        mutableStateOf(initialTemplateHandoff?.isTemplateRestricted == true)
    }
    var activeRestrictedTemplateHandoff by remember(draftId, initialTemplateHandoff) {
        mutableStateOf(initialTemplateHandoff?.takeIf { it.isTemplateRestricted })
    }
    var replacingSlotClipId by remember { mutableStateOf<String?>(null) }
    var hasRecordedTemplateUseOnExport by remember(draftId) { mutableStateOf(false) }
    var aspectRatio by remember { mutableStateOf(FcpAspectRatio.VERTICAL_9_16) }
    var drawerLevel by remember { mutableStateOf(VideoDrawerLevel.MID) }
    var capCutDockMode by remember(draftId, initialTemplateHandoff) {
        mutableStateOf(
            if (initialTemplateHandoff?.isTemplateRestricted == true) CapCutDockMode.CLIP_EDIT
            else CapCutDockMode.ROOT
        )
    }
    var capCutQuickTool by remember { mutableStateOf(CapCutQuickTool.NONE) }
    var isFullscreenPreview by remember { mutableStateOf(false) }
    var selectedExportRes by remember { mutableStateOf("1080p") }
    var selectedExportFps by remember { mutableStateOf("30 FPS") }
    var isComparingOriginal by remember { mutableStateOf(false) }
    var colorFocusSection by remember { mutableStateOf(FcpColorFocusSection.ADJUSTMENTS) }
    var showSnapCenterV by remember { mutableStateOf(false) }
    var showSnapCenterH by remember { mutableStateOf(false) }
    var showSafeGrid by remember { mutableStateOf(false) }
    var activeRemixConfig by remember(draftId, initialRemixConfig) {
        mutableStateOf(initialRemixConfig ?: com.chroma.studio.data.FlashRemixHandoffStore.peek())
    }
    var showRemixAudioMixer by remember { mutableStateOf(false) }
    var showToolFinder by remember { mutableStateOf(false) }
    LaunchedEffect(showSnapCenterV, showSnapCenterH) {
        if (showSnapCenterV || showSnapCenterH) {
            delay(750L)
            showSnapCenterV = false
            showSnapCenterH = false
        }
    }
    // ── Canvas Background & Blank Gap Fill State ──────────────────────────
    var canvasBackground by remember { mutableStateOf(FcpCanvasBackground()) }
    var blurBackgroundBitmap by remember { mutableStateOf<Bitmap?>(null) }
    // ── Export & Transitions State ────────────────────────────────────────
    var editingTransitionClipId by remember { mutableStateOf<String?>(null) }
    var showExportSheet by remember { mutableStateOf(false) }
    var showCreateTemplateDialog by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    var exportProgress by remember { mutableFloatStateOf(0f) }
    var exportStageText by remember { mutableStateOf("Rendering frames...") }
    var exportJob by remember { mutableStateOf<Job?>(null) }
    var lastAudioSyncUptimeMs by remember { mutableLongStateOf(0L) }
    // ── Dialog & Quick Overlay States ─────────────────────────────────────
    var showExitConfirmationDialog by remember { mutableStateOf(false) }
    var pendingFcpDeleteConfirmation by remember { mutableStateOf<FcpDeletePrompt?>(null) }
    var showDurationWarningDialog by remember { mutableStateOf(false) }
    var showAnimationQuickSheet by remember { mutableStateOf(false) }
    var animationEditingClipId by remember { mutableStateOf<String?>(null) }
    var hasShownOneMinuteWarning by remember { mutableStateOf(false) }
    var flashOverlayIcon by remember { mutableStateOf<FlatPlaybackIconType?>(null) }
    var flashOverlayVisible by remember { mutableStateOf(false) }
    BackHandler(enabled = true) {
        when {
            isExporting -> ToastManager.showToast("Export in progress — tap Cancel to stop")
            showDurationWarningDialog -> showDurationWarningDialog = false
            showExportSheet -> showExportSheet = false
            showExitConfirmationDialog -> showExitConfirmationDialog = false
            editingTransitionClipId != null -> editingTransitionClipId = null
            showAnimationQuickSheet -> {
                showAnimationQuickSheet = false
                animationEditingClipId = null
            }
            showToolFinder -> showToolFinder = false
            isFullscreenPreview -> isFullscreenPreview = false
            activeTab != FcpWorkspaceTab.TIMELINE -> {
                activeTab = FcpWorkspaceTab.TIMELINE
            }
            capCutQuickTool != CapCutQuickTool.NONE -> capCutQuickTool = CapCutQuickTool.NONE
            capCutDockMode != CapCutDockMode.ROOT -> capCutDockMode = CapCutDockMode.ROOT
            clips.isNotEmpty() -> showExitConfirmationDialog = true
            else -> onBack()
        }
    }
    fun triggerOverlayFlash(playing: Boolean) {
        flashOverlayIcon = if (playing) FlatPlaybackIconType.PLAY else FlatPlaybackIconType.PAUSE
        flashOverlayVisible = true
    }
    LaunchedEffect(flashOverlayVisible) {
        if (flashOverlayVisible) {
            delay(320)
            flashOverlayVisible = false
        }
    }
    val bgImagePicker = com.chroma.studio.ui.components.rememberOscellionMediaPicker(
        title = "Canvas Background",
        mediaFilter = com.chroma.studio.ui.components.GalleryMediaTypeFilter.PHOTOS,
        showAlbumsTab = true
    ) { uri ->
        canvasBackground = canvasBackground.copy(
            type = FcpCanvasBgType.IMAGE,
            customImageUri = uri
        )
        ToastManager.showToast("Background image applied")
    }
    // ── Custom Soundtrack & Video Audio Extraction State ──────────────────
    var customAudio by remember {
        mutableStateOf<FcpCustomAudio?>(
            if (initialRemixConfig?.mode?.isVisualComposite == true) {
                null
            } else {
                com.chroma.studio.data.PendingMusicHandoff.peek()
                    ?.takeIf { it.audioUrl.isNotBlank() && !it.mixedInVideo }
                    ?.let { pending ->
                    FcpCustomAudio(
                        uri = Uri.parse(pending.audioUrl),
                        name = "${pending.title} · ${pending.artist}",
                        durationSec = pending.totalTrackSec.toFloat().coerceAtLeast(pending.durationSec.toFloat()),
                        volume = 1f,
                        isExtractedFromVideo = false,
                        muteOriginalVideo = true,
                        loopAudio = true,
                        trimStartSec = pending.startSec.toFloat(),
                        trimEndSec = (pending.startSec + pending.durationSec).toFloat(),
                        musicTrackId = pending.trackId,
                        musicTitle = pending.title,
                        musicArtist = pending.artist,
                        musicAlbum = pending.album,
                        musicCoverUrl = pending.coverUrl,
                        musicAudioUrl = pending.audioUrl,
                        musicStartSec = pending.startSec,
                        musicDurationSec = pending.durationSec,
                        musicShowLyrics = pending.showLyricsSticker
                    )
                }
            }
        )
    }
    LaunchedEffect(customAudio) {
        onMusicAttached(customAudio?.toAttachedMusicSelection())
    }
    var showDeviceMusicModal by remember { mutableStateOf(false) }
    var showLocalDeviceMusicPicker by remember { mutableStateOf(false) }
    // ── Custom Soundtrack & Video Audio Extraction Pickers ───────────────
    val audioFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Throwable) {}
            val fileName = queryMediaFileName(context, uri)
            val dur = extractVideoDurationSec(context, uri) ?: 0f
            customAudio = FcpCustomAudio(
                uri = uri,
                name = fileName,
                durationSec = dur,
                volume = 1f,
                isExtractedFromVideo = false,
                muteOriginalVideo = true,
                trimStartSec = 0f,
                trimEndSec = dur
            )
            ToastManager.showToast("Audio added: $fileName")
        }
    }
    val videoExtractPicker = com.chroma.studio.ui.components.rememberOscellionMediaPicker(
        title = "Extract Audio from Video",
        mediaFilter = com.chroma.studio.ui.components.GalleryMediaTypeFilter.VIDEOS,
        showAlbumsTab = true
    ) { uri ->
        val fileName = queryMediaFileName(context, uri)
        val dur = extractVideoDurationSec(context, uri) ?: 0f
        customAudio = FcpCustomAudio(
            uri = uri,
            name = "Extracted: $fileName",
            durationSec = dur,
            volume = 1f,
            isExtractedFromVideo = true,
            muteOriginalVideo = true,
            trimStartSec = 0f,
            trimEndSec = dur
        )
        ToastManager.showToast("Audio extracted from video: $fileName")
    }
    // ── Overlay & Filter State ────────────────────────────────────────────
    var textLayers by remember {
        mutableStateOf(emptyList<FcpTextLayer>())
    }
    var selectedTextLayerId by remember { mutableStateOf("") }
    var aiMaskEnabled by remember { mutableStateOf(false) }
    var bokehAperture by remember { mutableFloatStateOf(2.8f) }
    var dialogueGainDb by remember { mutableFloatStateOf(0f) }
    var voiceIsolation by remember { mutableStateOf(false) }
    val timelineSpans = remember(clips) {
        buildTimelineSpans(clips)
    }
    val totalDurationSec = remember(timelineSpans) {
        timelineSpans.lastOrNull()?.timelineEndSec?.coerceAtLeast(1f) ?: 1f
    }
    val isVisualRemixActive = remember(activeRemixConfig, clips) {
        activeRemixConfig?.shouldRenderVisualComposite(clips.map { it.uri.toString() }) == true
    }
    val remixPrependSec = remember(activeRemixConfig, isVisualRemixActive) {
        if (isVisualRemixActive) com.chroma.studio.utils.FcpRemixFilterGraphBuilder.computeSequentialPrependSec(activeRemixConfig) else 0f
    }
    val effectiveTotalDurationSec = remember(totalDurationSec, remixPrependSec) {
        totalDurationSec + remixPrependSec
    }
    val isOverOneMinute = effectiveTotalDurationSec > 60f
    LaunchedEffect(effectiveTotalDurationSec) {
        if (effectiveTotalDurationSec > 60f && !hasShownOneMinuteWarning) {
            showDurationWarningDialog = true
            hasShownOneMinuteWarning = true
        }
    }
    val selectedClip = remember(clips, selectedId) {
        clips.find { it.id == selectedId } ?: clips.firstOrNull()
    }
    var activeClipPreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(selectedClip?.uri) {
        val cur = selectedClip
        if (cur == null) {
            activeClipPreviewBitmap = null
            return@LaunchedEffect
        }
        val uri = cur.uri
        val isPhoto = isClipPhoto(context, cur)
        val key = if (isPhoto) "${uri}_photo_thumb" else "${uri}_0"
        val cached = FcpThumbnailMemoryCache.get(key)
        if (cached != null) {
            activeClipPreviewBitmap = cached
        } else {
            activeClipPreviewBitmap = null
            withContext(Dispatchers.IO) {
                var resolvedBmp: Bitmap? = null
                try {
                    val bmp = if (isPhoto) {
                        decodeScaledTimelineImageThumbnail(context, uri, 360)
                    } else {
                        val retriever = MediaMetadataRetriever()
                        try {
                            try {
                                retriever.setDataSource(context, uri)
                            } catch (_: Throwable) {
                                context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                                    retriever.setDataSource(pfd.fileDescriptor)
                                }
                            }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                                retriever.getScaledFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 360, 640)
                            } else {
                                retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                            }
                        } finally {
                            try { retriever.release() } catch (_: Throwable) {}
                        }
                    }
                    if (bmp != null) {
                        FcpThumbnailMemoryCache.put(key, bmp)
                        resolvedBmp = bmp
                    }
                } catch (_: Throwable) {}
                withContext(Dispatchers.Main) {
                    activeClipPreviewBitmap = resolvedBmp
                }
            }
        }
    }
    fun saveProjectDraft(): Boolean {
        return try {
            val active = selectedClip ?: clips.firstOrNull()
            val startMs = ((active?.trimStartSec ?: 0f) * 1000f).toLong()
            val endMs = ((active?.trimEndSec ?: (active?.durationSec ?: 15f)) * 1000f).toLong()
            val draftRepo = DraftPostRepository(context)
            val draft = CreatorPostDraft(
                id = draftId ?: java.util.UUID.randomUUID().toString(),
                mode = "flash",
                title = textLayers.firstOrNull()?.primaryText ?: "Draft Video Project",
                description = "Saved ${clips.size} clips with ${textLayers.size} text layers" + (if (customAudio != null) " and soundtrack '${customAudio?.name}'" else ""),
                aspectRatio = aspectRatio.label,
                videoUri = clips.firstOrNull()?.uri?.toString(),
                flashTrimStartMs = startMs,
                flashTrimEndMs = endMs
            )
            draftRepo.saveDraft(draft)
            SoundManager.playTap(context)
            ToastManager.showToast("Project saved to Drafts")
            true
        } catch (_: Throwable) {
            ToastManager.showToast("Failed to save draft")
            false
        }
    }
    // ── Background Video Duration Extraction (Asynchronous) ──────────────
    var probedClipIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    LaunchedEffect(clips) {
        val unprobed = clips.filter { !it.isDurationLoaded && it.id !in probedClipIds }
        if (unprobed.isNotEmpty()) {
            val probedMap = withContext(Dispatchers.IO) {
                unprobed.associate { clip ->
                    clip.id to extractVideoDurationSec(context, clip.uri)
                }
            }
            probedClipIds = probedClipIds + unprobed.map { it.id }
            clips = clips.map { clip ->
                if (!clip.isDurationLoaded && probedMap.containsKey(clip.id)) {
                    val realDur = probedMap[clip.id]
                    if (realDur != null && realDur > 0f) {
                        clip.copy(
                            durationSec = realDur,
                            trimStartSec = clip.trimStartSec.coerceIn(0f, (realDur - 0.25f).coerceAtLeast(0f)),
                            trimEndSec = if (clip.trimEndSec >= clip.durationSec - 0.1f) realDur else clip.trimEndSec.coerceAtMost(realDur),
                            isDurationLoaded = true
                        )
                    } else clip
                } else clip
            }
        }
    }
    // ── ExoPlayer Engine (Smooth Realtime LoadControl) ───────────────────
    val exoPlayer = remember {
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 2000,
                /* maxBufferMs = */ 6000,
                /* bufferForPlaybackMs = */ 250,
                /* bufferForPlaybackAfterRebufferMs = */ 500
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()
        ExoPlayer.Builder(context)
            .setLoadControl(loadControl)
            .setSeekParameters(SeekParameters.EXACT)
            .build().apply {
                playWhenReady = false
                repeatMode = Player.REPEAT_MODE_OFF
                addListener(object : Player.Listener {
                    override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                        android.util.Log.e("FinalCutProVideoEditor", "ExoPlayer playback error: ${error.errorCodeName} - ${error.message}", error)
                        // Only stop timeline playback if the active clip is actually a video clip
                        val activeClipNow = clips.find { it.id == selectedId }
                        if (activeClipNow == null || !isClipPhoto(context, activeClipNow)) {
                            isPlaying = false
                        }
                    }
                })
            }
    }
    DisposableEffect(Unit) {
        onDispose { exoPlayer.release() }
    }
    // ── Secondary Low-Latency ExoPlayer Engine (Dedicated to Custom Soundtrack) ──
    val customAudioPlayer = remember {
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 2000,
                /* maxBufferMs = */ 10000,
                /* bufferForPlaybackMs = */ 80,
                /* bufferForPlaybackAfterRebufferMs = */ 200
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()
        ExoPlayer.Builder(context)
            .setLoadControl(loadControl)
            .build().apply {
                playWhenReady = false
                repeatMode = Player.REPEAT_MODE_ONE
                addListener(object : Player.Listener {
                    override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                        android.util.Log.e("FinalCutProVideoEditor", "customAudioPlayer playback error: ${error.errorCodeName} - ${error.message}", error)
                    }
                })
            }
    }
    DisposableEffect(Unit) {
        onDispose { customAudioPlayer.release() }
    }
    LaunchedEffect(customAudio?.loopAudio) {
        customAudioPlayer.repeatMode = if (customAudio?.loopAudio != false) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    }
    // Synchronize customAudioPlayer media source and volume with customAudio state
    // (keyed on the source only — trim edits are handled by the lightweight seek effect below)
    LaunchedEffect(customAudio?.uri) {
        val audio = customAudio
        if (audio != null) {
            customAudioPlayer.setMediaItem(MediaItem.fromUri(audio.uri))
            customAudioPlayer.repeatMode = if (audio.loopAudio) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            customAudioPlayer.prepare()
            customAudioPlayer.seekTo(audio.sourcePositionMsAt(currentTimeSec))
            customAudioPlayer.volume = audio.volume.coerceIn(0f, 1f)
            customAudioPlayer.playWhenReady = isPlaying
            if (isPlaying && !customAudioPlayer.isPlaying) {
                customAudioPlayer.play()
            }
        } else {
            customAudioPlayer.stop()
            customAudioPlayer.clearMediaItems()
        }
    }
    // Re-align soundtrack after the in-point moves (debounced so dragging a trim handle stays smooth)
    LaunchedEffect(customAudio?.trimStartSec) {
        val audio = customAudio ?: return@LaunchedEffect
        delay(90L)
        if (customAudioPlayer.mediaItemCount > 0) {
            customAudioPlayer.seekTo(audio.sourcePositionMsAt(currentTimeSec))
        }
    }
    // ── Dedicated Soundtrack Previewer (independent from the timeline clock) ──────────
    val audioPreviewPlayer = remember {
        ExoPlayer.Builder(context)
            .setLoadControl(com.chroma.studio.utils.DevicePerformanceManager.createOptimizedLoadControl(context, forEditor = true))
            .build().apply {
            playWhenReady = false
            repeatMode = Player.REPEAT_MODE_OFF
            addListener(object : Player.Listener {
                override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                    android.util.Log.e("FinalCutProVideoEditor", "audioPreviewPlayer error: ${error.errorCodeName} - ${error.message}", error)
                }
            })
        }
    }
    DisposableEffect(Unit) {
        onDispose { audioPreviewPlayer.release() }
    }
    // Pause all editor players cleanly when the app is backgrounded or screen locks
    val editorLifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    DisposableEffect(editorLifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_PAUSE) {
                isPlaying = false
                try { exoPlayer.playWhenReady = false; if (exoPlayer.isPlaying) exoPlayer.pause() } catch (_: Throwable) {}
                try { customAudioPlayer.playWhenReady = false; if (customAudioPlayer.isPlaying) customAudioPlayer.pause() } catch (_: Throwable) {}
                try { audioPreviewPlayer.playWhenReady = false; if (audioPreviewPlayer.isPlaying) audioPreviewPlayer.pause() } catch (_: Throwable) {}
            }
        }
        editorLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { editorLifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var isAudioPreviewing by remember { mutableStateOf(false) }
    // Preview playhead, in seconds relative to the trimmed segment start (0..trimmedLengthSec)
    var audioPreviewPosSec by remember { mutableFloatStateOf(0f) }
    fun stopAudioPreview(resetToStart: Boolean = false) {
        isAudioPreviewing = false
        try { if (audioPreviewPlayer.isPlaying) audioPreviewPlayer.pause() } catch (_: Throwable) {}
        if (resetToStart) audioPreviewPosSec = 0f
    }
    fun startAudioPreview(fromRelSec: Float? = null) {
        val a = customAudio ?: return
        if (isExporting) return
        // Pause the timeline so two soundtracks never play together
        if (isPlaying) {
            isPlaying = false
            try { exoPlayer.pause() } catch (_: Throwable) {}
            try { if (customAudioPlayer.isPlaying) customAudioPlayer.pause() } catch (_: Throwable) {}
        }
        if (audioPreviewPlayer.mediaItemCount == 0) {
            audioPreviewPlayer.setMediaItem(MediaItem.fromUri(a.uri))
        }
        if (audioPreviewPlayer.playbackState == Player.STATE_IDLE || audioPreviewPlayer.playbackState == Player.STATE_ENDED) {
            audioPreviewPlayer.prepare()
        }
        val rel = (fromRelSec ?: audioPreviewPosSec).let { if (it >= a.trimmedLengthSec - 0.08f) 0f else it.coerceAtLeast(0f) }
        audioPreviewPlayer.volume = a.volume.coerceIn(0f, 1f)
        audioPreviewPlayer.seekTo(((a.trimStartSec + rel) * 1000f).toLong())
        audioPreviewPlayer.playWhenReady = true
        audioPreviewPlayer.play()
        audioPreviewPosSec = rel
        isAudioPreviewing = true
    }
    fun seekAudioPreview(relSec: Float) {
        val a = customAudio ?: return
        val rel = relSec.coerceIn(0f, a.trimmedLengthSec)
        audioPreviewPosSec = rel
        if (audioPreviewPlayer.mediaItemCount > 0) {
            audioPreviewPlayer.seekTo(((a.trimStartSec + rel) * 1000f).toLong())
        }
    }
    LaunchedEffect(customAudio?.uri) {
        isAudioPreviewing = false
        audioPreviewPosSec = 0f
        try { audioPreviewPlayer.stop() } catch (_: Throwable) {}
        audioPreviewPlayer.clearMediaItems()
        customAudio?.let { a ->
            audioPreviewPlayer.setMediaItem(MediaItem.fromUri(a.uri))
            audioPreviewPlayer.prepare()
        }
    }
    LaunchedEffect(customAudio?.volume) {
        audioPreviewPlayer.volume = (customAudio?.volume ?: 1f).coerceIn(0f, 1f)
    }
    // Position ticker + automatic stop at the trim-out point
    LaunchedEffect(isAudioPreviewing) {
        if (!isAudioPreviewing) return@LaunchedEffect
        while (isActive && isAudioPreviewing) {
            val a = customAudio
            if (a == null) {
                stopAudioPreview(resetToStart = true)
                break
            }
            val rel = audioPreviewPlayer.currentPosition / 1000f - a.trimStartSec
            if (rel >= a.trimmedLengthSec - 0.03f || audioPreviewPlayer.playbackState == Player.STATE_ENDED) {
                stopAudioPreview()
                audioPreviewPosSec = a.trimmedLengthSec
                break
            }
            audioPreviewPosSec = rel.coerceIn(0f, a.trimmedLengthSec)
            delay(40L)
        }
    }
    // Starting timeline playback or leaving the Audio tab silences the previewer
    LaunchedEffect(isPlaying) {
        if (isPlaying && isAudioPreviewing) stopAudioPreview()
    }
    LaunchedEffect(activeTab) {
        if (activeTab != FcpWorkspaceTab.AUDIO && isAudioPreviewing) stopAudioPreview()
    }
    // Hardware LoudnessEnhancer for positive dialogue gain and voice isolation
    var loudnessEnhancer by remember { mutableStateOf<LoudnessEnhancer?>(null) }
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                if (audioSessionId != 0) {
                    try {
                        loudnessEnhancer?.release()
                        loudnessEnhancer = LoudnessEnhancer(audioSessionId).apply {
                            enabled = true
                        }
                    } catch (_: Throwable) {}
                }
            }
        }
        exoPlayer.addListener(listener)
        val initialSession = exoPlayer.audioSessionId
        if (initialSession != 0) {
            try {
                loudnessEnhancer = LoudnessEnhancer(initialSession).apply {
                    enabled = true
                }
            } catch (_: Throwable) {}
        }
        onDispose {
            exoPlayer.removeListener(listener)
            try { loudnessEnhancer?.release() } catch (_: Throwable) {}
        }
    }
    // Declared here (before export helpers) so export can invalidate the preview-player cache.
    var loadedClipId by remember { mutableStateOf<String?>(null) }
    var loadedClipUri by remember { mutableStateOf<Uri?>(null) }
    var previewViewportSize by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    /** Frees hardware decoders held by the preview players so the exporter's encoder/decoders can start. */
    fun releasePreviewForExport() {
        try { exoPlayer.pause(); exoPlayer.stop(); exoPlayer.clearMediaItems() } catch (_: Throwable) {}
        try { customAudioPlayer.pause(); customAudioPlayer.stop(); customAudioPlayer.clearMediaItems() } catch (_: Throwable) {}
        try { audioPreviewPlayer.pause(); audioPreviewPlayer.stop(); audioPreviewPlayer.clearMediaItems() } catch (_: Throwable) {}
        isAudioPreviewing = false
        loadedClipId = null
        loadedClipUri = null
    }
    /** Re-arms the preview after export finishes/cancels; clips reload lazily via ensureClipLoadedInPlayer. */
    fun restorePreviewAfterExport() {
        loadedClipId = null
        loadedClipUri = null
        customAudio?.let { a ->
            try {
                customAudioPlayer.setMediaItem(MediaItem.fromUri(a.uri))
                customAudioPlayer.repeatMode = if (a.loopAudio) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
                customAudioPlayer.prepare()
                customAudioPlayer.volume = a.volume.coerceIn(0f, 1f)
                audioPreviewPlayer.setMediaItem(MediaItem.fromUri(a.uri))
                audioPreviewPlayer.prepare()
            } catch (_: Throwable) {}
        }
    }
    fun cancelExport() {
        exportJob?.cancel()
        exportJob = null
        FcpTimelineExporter.cancelExport()
        isExporting = false
        exportProgress = 0f
        exportStageText = ""
        showExportSheet = false
        restorePreviewAfterExport()
        ToastManager.showToast("Export cancelled")
    }
    fun performExport(
        res: String,
        fps: String,
        saveToGallery: Boolean,
        shareExternal: Boolean = false,
        alsoPostToStudio: Boolean = false
    ) {
        if (isExporting) return // ignore double taps while a render is running
        if (clips.isEmpty()) {
            ToastManager.showToast("No video clips to export")
            showExportSheet = false
            return
        }
        val needsStudioUpload = (!saveToGallery && !shareExternal) || alsoPostToStudio
        // Validate 60-second Studio upload limit BEFORE rendering so users never wait for a discarded render
        val effectiveExportDurationSec = totalDurationSec +
            if (activeRemixConfig?.shouldRenderVisualComposite(clips.map { it.uri.toString() }) == true) {
                com.chroma.studio.utils.FcpRemixFilterGraphBuilder.computeSequentialPrependSec(activeRemixConfig)
            } else 0f
        if (needsStudioUpload && effectiveExportDurationSec > 60f) {
            showExportSheet = false
            showDurationWarningDialog = true
            ToastManager.showToast("Videos shared to Studio must be 60 seconds or less")
            return
        }
        isPlaying = false
        releasePreviewForExport()
        exportJob?.cancel()
        exportJob = scope.launch {
            try {
                isExporting = true
                exportProgress = 0.05f
                exportStageText = "Preparing timeline & ${clips.size} clip(s)..."
                delay(120L)
                // Snapshot state so edits can't mutate inputs mid-render; run off the main thread.
                val clipsSnapshot = clips.toList()
                val audioSnapshot = customAudio
                val textSnapshot = textLayers.toList()
                val remixSnapshot = activeRemixConfig
                val exportedFile = withContext(Dispatchers.Default) {
                    FcpTimelineExporter.exportTimeline(
                        context = context,
                        clips = clipsSnapshot,
                        customAudio = audioSnapshot,
                        textLayers = textSnapshot,
                        canvasBackground = canvasBackground,
                        aspectRatio = aspectRatio,
                        res = res,
                        fps = fps,
                        previewWidthPx = previewViewportSize.width,
                        previewHeightPx = previewViewportSize.height,
                        dialogueGainDb = dialogueGainDb,
                        voiceIsolation = voiceIsolation,
                        aiMaskEnabled = aiMaskEnabled,
                        bokehAperture = bokehAperture,
                        remixConfig = remixSnapshot,
                        onProgress = { p, stage ->
                            scope.launch(Dispatchers.Main) {
                                exportProgress = p
                                exportStageText = stage
                            }
                        }
                    )
                }
                if (exportedFile == null || !exportedFile.exists() || exportedFile.length() == 0L) {
                    ToastManager.showToast("Export failed: unable to process timeline")
                    isExporting = false
                    showExportSheet = false
                    restorePreviewAfterExport()
                    return@launch
                }
                exportProgress = 0.88f
                val totalTimelineDurationMs = (effectiveExportDurationSec * 1000f).toLong().coerceAtLeast(1000L)
                if (saveToGallery || shareExternal) {
                    exportStageText = if (shareExternal) "Preparing video for sharing..." else "Saving to Gallery (DCIM/ChromaStudio)..."
                    val galleryTitle = "ChromaStudio_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}"
                    val savedUri = withContext(Dispatchers.IO) {
                        val primary = try { ExportHelper.saveVideoToGallery(context, exportedFile, galleryTitle) } catch (t: Throwable) {
                            android.util.Log.w("FinalCutProVideoEditor", "ExportHelper save failed, using fallback", t); null
                        }
                        primary ?: saveVideoViaMediaStoreFallback(context, exportedFile, galleryTitle)
                    }

                    // For external sharing, resolve FileProvider URI directly from exportedFile (or fallback to savedUri)
                    val shareableUri = if (shareExternal) {
                        try {
                            if (exportedFile.exists() && exportedFile.length() > 0L) {
                                androidx.core.content.FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.provider",
                                    exportedFile
                                )
                            } else savedUri
                        } catch (t: Throwable) {
                            android.util.Log.w("FinalCutProVideoEditor", "FileProvider share URI generation failed", t)
                            savedUri
                        }
                    } else null

                    // Only delete the rendered file once it is safely in the gallery AND NOT being shared or posted to Studio
                    if (savedUri != null && !shareExternal && !alsoPostToStudio) {
                        try { exportedFile.delete() } catch (_: Throwable) {}
                    } else if (savedUri == null) {
                        android.util.Log.e("FinalCutProVideoEditor", "Gallery save failed; rendered file kept at ${exportedFile.absolutePath}")
                    }

                    if (!alsoPostToStudio) {
                        restorePreviewAfterExport()
                        exportProgress = 1.0f
                        delay(150L)
                        SoundManager.playSend(context)
                        isExporting = false
                        showExportSheet = false

                        if (shareExternal) {
                            val targetUri = shareableUri ?: savedUri
                            if (targetUri != null) {
                                ExportHelper.shareVideo(context, targetUri, "Share Video")
                                ToastManager.showToast("Video ready to share! 🚀")
                            } else {
                                ToastManager.showToast("Failed to prepare video for sharing")
                            }
                        } else if (savedUri != null) {
                            val restrictedTplId = activeRestrictedTemplateHandoff?.templateRecord?.id
                            if (isTemplateRestrictedMode && !restrictedTplId.isNullOrBlank() && !hasRecordedTemplateUseOnExport) {
                                hasRecordedTemplateUseOnExport = true
                                launch(Dispatchers.IO) {
                                    com.chroma.studio.data.VideoTemplateRepository.getInstance().incrementUseCount(restrictedTplId)
                                }
                            }
                            ToastManager.showToast(
                                message = "Video saved to Gallery!",
                                actionLabel = "View",
                                durationMs = 5000L,
                                onAction = {
                                    try {
                                        val viewIntent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                                            setDataAndType(savedUri, "video/mp4")
                                            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        context.startActivity(viewIntent)
                                    } catch (e: Throwable) {
                                        android.util.Log.w("FinalCutProVideoEditor", "Could not open saved video intent", e)
                                    }
                                }
                            )
                        } else {
                            ToastManager.showToast("Failed to save video to Gallery")
                        }
                        return@launch
                    }
                }
                if (needsStudioUpload) {
                    if (effectiveExportDurationSec > 60f) {
                        try { exportedFile.delete() } catch (_: Throwable) {}
                        isExporting = false
                        showExportSheet = false
                        restorePreviewAfterExport()
                        showDurationWarningDialog = true
                        ToastManager.showToast("Videos shared to Studio must be 60 seconds or less")
                        return@launch
                    }
                    exportStageText = "Sending to Studio..."
                    exportProgress = 0.95f
                    try {
                        val draftRepo = DraftPostRepository(context)
                        val existingDraft = draftId?.let { draftRepo.getDraftById(it) }
                        val resolvedTitle = existingDraft?.title?.takeIf { it.isNotBlank() }
                            ?: textLayers.firstOrNull()?.primaryText?.takeIf { it.isNotBlank() }
                            ?: ""
                        val draft = if (existingDraft != null) {
                            existingDraft.copy(
                                mode = "flash",
                                title = resolvedTitle,
                                aspectRatio = aspectRatio.label,
                                videoUri = Uri.fromFile(exportedFile).toString(),
                                flashTrimStartMs = 0L,
                                flashTrimEndMs = totalTimelineDurationMs,
                                remixedFromPostId = remixSnapshot?.sourcePostId ?: existingDraft.remixedFromPostId,
                                remixedFromAuthorId = remixSnapshot?.sourceAuthorId ?: existingDraft.remixedFromAuthorId,
                                remixedFromAuthorUsername = remixSnapshot?.sourceAuthorUsername ?: remixedFromAuthorUsername ?: existingDraft.remixedFromAuthorUsername,
                                remixedFromVideoUrl = remixSnapshot?.sourceVideoUrl ?: existingDraft.remixedFromVideoUrl,
                                remixMode = remixSnapshot?.mode?.key ?: existingDraft.remixMode,
                                stitchTrimStartMs = remixSnapshot?.stitchTrimStartMs ?: existingDraft.stitchTrimStartMs,
                                stitchTrimEndMs = remixSnapshot?.stitchTrimEndMs ?: existingDraft.stitchTrimEndMs,
                                musicTrackId = customAudio?.musicTrackId ?: existingDraft.musicTrackId,
                                musicTitle = customAudio?.musicTitle ?: customAudio?.name ?: existingDraft.musicTitle,
                                musicArtist = customAudio?.musicArtist ?: existingDraft.musicArtist,
                                musicCoverUrl = customAudio?.musicCoverUrl ?: existingDraft.musicCoverUrl,
                                musicAudioUrl = customAudio?.musicAudioUrl ?: existingDraft.musicAudioUrl,
                                musicStartSec = customAudio?.musicStartSec ?: existingDraft.musicStartSec,
                                musicDurationSec = customAudio?.musicDurationSec ?: existingDraft.musicDurationSec,
                                musicShowLyrics = customAudio?.musicShowLyrics ?: existingDraft.musicShowLyrics
                            )
                        } else {
                            CreatorPostDraft(
                                id = draftId ?: java.util.UUID.randomUUID().toString(),
                                mode = "flash",
                                title = resolvedTitle,
                                description = "",
                                aspectRatio = aspectRatio.label,
                                videoUri = Uri.fromFile(exportedFile).toString(),
                                flashTrimStartMs = 0L,
                                flashTrimEndMs = totalTimelineDurationMs,
                                remixedFromPostId = remixSnapshot?.sourcePostId,
                                remixedFromAuthorId = remixSnapshot?.sourceAuthorId,
                                remixedFromAuthorUsername = remixSnapshot?.sourceAuthorUsername ?: remixedFromAuthorUsername,
                                remixedFromVideoUrl = remixSnapshot?.sourceVideoUrl,
                                remixMode = remixSnapshot?.mode?.key,
                                stitchTrimStartMs = remixSnapshot?.stitchTrimStartMs ?: 0L,
                                stitchTrimEndMs = remixSnapshot?.stitchTrimEndMs ?: 0L,
                                musicTrackId = customAudio?.musicTrackId,
                                musicTitle = customAudio?.musicTitle ?: customAudio?.name,
                                musicArtist = customAudio?.musicArtist,
                                musicCoverUrl = customAudio?.musicCoverUrl,
                                musicAudioUrl = customAudio?.musicAudioUrl,
                                musicStartSec = customAudio?.musicStartSec ?: 0,
                                musicDurationSec = customAudio?.musicDurationSec ?: 15,
                                musicShowLyrics = customAudio?.musicShowLyrics ?: false
                            )
                        }
                        draftRepo.saveDraft(draft)
                    } catch (_: Throwable) {}
                    if (remixSnapshot != null) {
                        val updatedSnapshot = if (remixSnapshot.shouldRenderVisualComposite(clipsSnapshot.map { it.uri.toString() })) {
                            remixSnapshot.copy(alreadyBakedVideoUri = Uri.fromFile(exportedFile).toString())
                        } else {
                            remixSnapshot
                        }
                        com.chroma.studio.data.FlashRemixHandoffStore.set(updatedSnapshot)
                    }
                    exportProgress = 1.0f
                    delay(150L)
                    SoundManager.playSend(context)
                    val bakedAudio = customAudio?.copy(mixedInExport = true)
                    if (bakedAudio != null) {
                        customAudio = bakedAudio
                        bakedAudio.toAttachedMusicSelection()?.let {
                            com.chroma.studio.data.PendingMusicHandoff.set(it)
                        }
                        onMusicAttached(bakedAudio.toAttachedMusicSelection())
                    }
                    if (isTemplateRestrictedMode) {
                        val restrictedTplId = activeRestrictedTemplateHandoff?.templateRecord?.id
                        if (!restrictedTplId.isNullOrBlank() && !hasRecordedTemplateUseOnExport) {
                            hasRecordedTemplateUseOnExport = true
                            launch(Dispatchers.IO) {
                                com.chroma.studio.data.VideoTemplateRepository.getInstance().incrementUseCount(restrictedTplId)
                            }
                        }
                    } else {
                        runCatching {
                            val recipeTitle = textLayers.firstOrNull()?.primaryText?.takeIf { it.isNotBlank() }.orEmpty()
                            val recipeDoc = buildTemplateDocumentFromFcp(
                                title = recipeTitle,
                                description = "",
                                tags = listOf("flash"),
                                clips = clips,
                                slotDrafts = buildEditableSlotDrafts(context, clips),
                                textLayers = textLayers,
                                customAudio = customAudio,
                                aspectRatio = aspectRatio,
                                canvasBackground = canvasBackground,
                                dialogueGainDb = dialogueGainDb,
                                voiceIsolation = voiceIsolation,
                                aiMaskEnabled = aiMaskEnabled,
                                bokehAperture = bokehAperture
                            )
                            com.chroma.studio.data.PendingEditedTemplateRecipeStore.set(recipeDoc)
                        }
                    }
                    isExporting = false
                    showExportSheet = false
                    restorePreviewAfterExport()
                    ToastManager.showToast(
                        if (alsoPostToStudio) "Saved to Gallery! Opening Post as Flash..."
                        else "Export completed! Sending to Studio..."
                    )
                    onDone(0L, totalTimelineDurationMs, listOf(Uri.fromFile(exportedFile)))
                }
            } catch (e: CancellationException) {
                isExporting = false
                exportProgress = 0f
                showExportSheet = false
                restorePreviewAfterExport()
            } catch (e: Throwable) {
                android.util.Log.e("FinalCutProVideoEditor", "Export crashed", e)
                isExporting = false
                exportProgress = 0f
                showExportSheet = false
                restorePreviewAfterExport()
                ToastManager.showToast("Export error: ${e.localizedMessage ?: "Unknown error"}")
            }
        }
    }
    fun isClipPhoto(clip: FcpClip): Boolean = isClipPhoto(context, clip)
    fun getActiveSpanAt(timeSec: Float): FcpTimelineClipSpan? {
        if (timelineSpans.isEmpty()) return null
        return timelineSpans.find { timeSec >= it.timelineStartSec && timeSec < it.timelineEndSec }
            ?: timelineSpans.lastOrNull()
    }
    fun getMediaTimeForGlobal(span: FcpTimelineClipSpan, globalSec: Float): Float {
        val timelineOffset = (globalSec - span.timelineStartSec).coerceIn(0f, span.durationSec)
        val mediaOffset = timelineOffset * span.clip.speed.coerceAtLeast(0.1f)
        return (span.clip.trimStartSec + mediaOffset).coerceIn(span.clip.trimStartSec, span.clip.trimEndSec)
    }
    fun getGlobalTimeForMedia(span: FcpTimelineClipSpan, mediaSec: Float): Float {
        val mediaOffset = (mediaSec - span.clip.trimStartSec).coerceAtLeast(0f)
        val timelineOffset = mediaOffset / span.clip.speed.coerceAtLeast(0.1f)
        return (span.timelineStartSec + timelineOffset).coerceIn(0f, totalDurationSec)
    }
    var lastPlayerSeekMs by remember { mutableLongStateOf(0L) }
    var isClipSwitching by remember { mutableStateOf(false) }
    var clipSwitchStartUptimeMs by remember { mutableLongStateOf(0L) }
    fun ensureClipLoadedInPlayer(
        clip: FcpClip,
        targetMediaSec: Float,
        shouldPlay: Boolean,
        seamlessTransition: Boolean = false,
        forceExactSeek: Boolean = true
    ) {
        if (isExporting) return
        // Photo clips are rendered via Compose AsyncImage and driven by the display clock —
        // NEVER feed an image URI into ExoPlayer (doing so throws PlaybackException & stops playback!).
        if (isClipPhoto(clip)) {
            isClipSwitching = false
            loadedClipId = clip.id
            loadedClipUri = null
            try {
                exoPlayer.playWhenReady = false
                if (exoPlayer.isPlaying) exoPlayer.pause()
            } catch (_: Throwable) {}
            return
        }
        val mediaMs = (targetMediaSec * 1000f).toLong().coerceAtLeast(0L)
        val isDifferentClip = loadedClipId != clip.id
        val isDifferentUri = loadedClipUri != clip.uri || exoPlayer.mediaItemCount == 0
        if ((isDifferentClip || isDifferentUri) && shouldPlay) {
            isClipSwitching = true
            clipSwitchStartUptimeMs = SystemClock.uptimeMillis()
        } else if (!shouldPlay) {
            isClipSwitching = false
        }
        loadedClipId = clip.id
        loadedClipUri = clip.uri
        if (isDifferentUri) {
            lastPlayerSeekMs = mediaMs
            exoPlayer.setSeekParameters(if (seamlessTransition) SeekParameters.CLOSEST_SYNC else SeekParameters.EXACT)
            exoPlayer.setMediaItem(MediaItem.fromUri(clip.uri), mediaMs)
            exoPlayer.prepare()
            exoPlayer.setPlaybackSpeed(clip.speed.coerceAtLeast(0.1f))
        } else {
            // Same media URI (e.g. split clip or reused media)
            if (exoPlayer.playbackState == Player.STATE_IDLE || exoPlayer.playbackState == Player.STATE_ENDED) {
                exoPlayer.prepare()
            }
            val safeSpeed = clip.speed.coerceAtLeast(0.1f)
            if (abs(exoPlayer.playbackParameters.speed - safeSpeed) > 0.01f) {
                exoPlayer.setPlaybackSpeed(safeSpeed)
            }
            val currentPosMs = exoPlayer.currentPosition
            val shouldSeek = isDifferentClip || if (seamlessTransition) {
                abs(currentPosMs - mediaMs) > 60L
            } else if (!forceExactSeek) {
                abs(lastPlayerSeekMs - mediaMs) >= 24L
            } else {
                abs(currentPosMs - mediaMs) > 35L
            }
            if (shouldSeek) {
                lastPlayerSeekMs = mediaMs
                exoPlayer.setSeekParameters(if (seamlessTransition) SeekParameters.CLOSEST_SYNC else SeekParameters.EXACT)
                exoPlayer.seekTo(mediaMs)
            }
        }
        exoPlayer.playWhenReady = shouldPlay
        if (shouldPlay) {
            if (!exoPlayer.isPlaying) exoPlayer.play()
        } else {
            if (exoPlayer.isPlaying) exoPlayer.pause()
        }
    }
    val scrubChannel = remember { Channel<Float>(Channel.CONFLATED) }
    var lastSnapPoint by remember { mutableFloatStateOf(-1f) }
    fun onScrubStart() {
        if (isExporting) return
        isUserScrubbing = true
        if (isPlaying) {
            isPlaying = false
            if (exoPlayer.isPlaying) exoPlayer.pause()
            if (customAudioPlayer.isPlaying) customAudioPlayer.pause()
        }
        exoPlayer.setSeekParameters(SeekParameters.CLOSEST_SYNC)
    }
    fun onScrubSec(newSec: Float) {
        if (isExporting) return
        // Magnetic cut boundary snapping (±0.06s)
        val snapThreshold = 0.06f
        var snappedSec = newSec
        var snappedTo = -1f
        if (timelineSpans.isNotEmpty()) {
            val candidatePoints = ArrayList<Float>(timelineSpans.size * 2 + 2)
            candidatePoints.add(0f)
            candidatePoints.add(totalDurationSec)
            for (s in timelineSpans) {
                candidatePoints.add(s.timelineStartSec)
                candidatePoints.add(s.timelineEndSec)
            }
            var minDiff = Float.MAX_VALUE
            var bestPoint = -1f
            for (pt in candidatePoints) {
                val diff = kotlin.math.abs(pt - newSec)
                if (diff < minDiff) {
                    minDiff = diff
                    bestPoint = pt
                }
            }
            if (minDiff <= snapThreshold) {
                snappedSec = bestPoint
                snappedTo = bestPoint
            }
        }
        if (snappedTo >= 0f && lastSnapPoint != snappedTo) {
            lastSnapPoint = snappedTo
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        } else if (snappedTo < 0f) {
            lastSnapPoint = -1f
        }
        val clamped = snappedSec.coerceIn(0f, totalDurationSec)
        currentTimeSec = clamped
        scrubChannel.trySend(clamped)
    }
    fun onScrubEnd(finalSec: Float) {
        if (isExporting) return
        lastSnapPoint = -1f
        isClipSwitching = false
        val clamped = finalSec.coerceIn(0f, totalDurationSec)
        currentTimeSec = clamped
        if (customAudio != null) {
            customAudio?.let { customAudioPlayer.seekTo(it.sourcePositionMsAt(clamped)) }
        }
        exoPlayer.setSeekParameters(SeekParameters.EXACT)
        val span = getActiveSpanAt(clamped)
        if (span != null) {
            val targetMediaSec = getMediaTimeForGlobal(span, clamped)
            if (selectedId != span.clip.id) {
                selectedId = span.clip.id
            }
            ensureClipLoadedInPlayer(
                clip = span.clip,
                targetMediaSec = targetMediaSec,
                shouldPlay = false,
                forceExactSeek = true
            )
        }
        isUserScrubbing = false
    }
    // High performance debounced frame seek loop (smooth 60/120 FPS display pacing without seek storms across cuts)
    LaunchedEffect(exoPlayer, totalDurationSec, clips) {
        var lastScrubUri: Uri? = null
        var lastCutCrossMs = 0L
        for (targetGlobalSec in scrubChannel) {
            if (isExporting) continue
            val clamped = targetGlobalSec.coerceIn(0f, totalDurationSec)
            val span = getActiveSpanAt(clamped) ?: continue
            val targetMediaSec = getMediaTimeForGlobal(span, clamped)
            if (selectedId != span.clip.id) {
                selectedId = span.clip.id
            }
            val now = SystemClock.uptimeMillis()
            val isCutCross = lastScrubUri != null && lastScrubUri != span.clip.uri
            if (isCutCross) {
                // Debounce rapid cut-boundary crossing while scrubbing to eliminate seek storms & decoder thrashing
                if (now - lastCutCrossMs < 75L) {
                    continue
                }
                lastCutCrossMs = now
            }
            lastScrubUri = span.clip.uri
            ensureClipLoadedInPlayer(
                clip = span.clip,
                targetMediaSec = targetMediaSec,
                shouldPlay = false,
                forceExactSeek = false
            )
            withFrameNanos { /* VSYNC display tick pacing */ }
        }
    }
    fun seekToGlobalTime(targetGlobalSec: Float, autoPlay: Boolean? = null) {
        if (isExporting) return
        val clamped = targetGlobalSec.coerceIn(0f, totalDurationSec)
        currentTimeSec = clamped
        isClipSwitching = false
        if (customAudio != null) {
            if (customAudioPlayer.playbackState == Player.STATE_ENDED || customAudioPlayer.playbackState == Player.STATE_IDLE) {
                customAudioPlayer.prepare()
            }
            customAudio?.let { customAudioPlayer.seekTo(it.sourcePositionMsAt(clamped)) }
        }
        val span = getActiveSpanAt(clamped) ?: return
        val targetMediaSec = getMediaTimeForGlobal(span, clamped)
        if (selectedId != span.clip.id) {
            selectedId = span.clip.id
        }
        val shouldPlay = autoPlay ?: isPlaying
        if (autoPlay != null) {
            isPlaying = autoPlay
        }
        if (customAudio != null) {
            customAudioPlayer.playWhenReady = shouldPlay
            if (shouldPlay) {
                if (!customAudioPlayer.isPlaying) customAudioPlayer.play()
            } else {
                if (customAudioPlayer.isPlaying) customAudioPlayer.pause()
            }
        }
        exoPlayer.setSeekParameters(SeekParameters.EXACT)
        ensureClipLoadedInPlayer(
            clip = span.clip,
            targetMediaSec = targetMediaSec,
            shouldPlay = shouldPlay,
            forceExactSeek = true
        )
    }
    fun togglePlayback(): Boolean {
        if (isExporting) return isPlaying
        val isAtEnd = totalDurationSec > 0f && currentTimeSec >= totalDurationSec - 0.08f
        if (isAtEnd) {
            seekToGlobalTime(0f, autoPlay = true)
            return true
        }
        val nextPlay = !isPlaying
        if (nextPlay) {
            val span = getActiveSpanAt(currentTimeSec)
            if (span != null) {
                if (selectedId != span.clip.id) selectedId = span.clip.id
                isPlaying = true
                val targetMediaSec = getMediaTimeForGlobal(span, currentTimeSec)
                ensureClipLoadedInPlayer(
                    clip = span.clip,
                    targetMediaSec = targetMediaSec,
                    shouldPlay = true,
                    forceExactSeek = false
                )
            } else {
                isPlaying = false
            }
        } else {
            isPlaying = false
            isClipSwitching = false
            try {
                exoPlayer.playWhenReady = false
                if (exoPlayer.isPlaying) exoPlayer.pause()
            } catch (_: Throwable) {}
            try {
                customAudioPlayer.playWhenReady = false
                if (customAudioPlayer.isPlaying) customAudioPlayer.pause()
            } catch (_: Throwable) {}
        }
        return isPlaying
    }
    // Load initial or selected clip into ExoPlayer (only when stopped/paused and not scrubbing)
    LaunchedEffect(selectedId, clips.firstOrNull()?.id) {
        if (isPlaying || isUserScrubbing) return@LaunchedEffect
        val clip = clips.find { it.id == selectedId } ?: clips.firstOrNull()
        if (clip != null) {
            val span = timelineSpans.find { it.clip.id == clip.id }
            val mediaSec = if (span != null) getMediaTimeForGlobal(span, currentTimeSec) else clip.trimStartSec
            ensureClipLoadedInPlayer(
                clip = clip,
                targetMediaSec = mediaSec,
                shouldPlay = false,
                forceExactSeek = true
            )
        }
    }
    // Track playback duration once media is ready
    val latestSelectedClip by rememberUpdatedState(selectedClip)
    val latestClipsForListener by rememberUpdatedState(clips)
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    isClipSwitching = false
                    val durMs = exoPlayer.duration
                    val curSelected = latestSelectedClip
                    if (durMs > 0 && curSelected != null) {
                        val durSec = durMs / 1000f
                        if (abs(curSelected.durationSec - durSec) > 0.5f && curSelected.durationSec == 15f) {
                            clips = latestClipsForListener.map {
                                if (it.id == curSelected.id) it.copy(durationSec = durSec, trimEndSec = durSec, isDurationLoaded = true) else it
                            }
                        }
                    }
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose { exoPlayer.removeListener(listener) }
    }
    LaunchedEffect(isPlaying) {
        if (customAudio != null) {
            if (isPlaying) {
                if (customAudioPlayer.playbackState == Player.STATE_ENDED || customAudioPlayer.playbackState == Player.STATE_IDLE) {
                    customAudioPlayer.prepare()
                }
                val soundtrack = customAudio
                val targetMs = soundtrack?.sourcePositionMsAt(currentTimeSec) ?: 0L
                if (abs(customAudioPlayer.currentPosition - targetMs) > 120L) {
                    customAudioPlayer.seekTo(targetMs)
                    lastAudioSyncUptimeMs = SystemClock.uptimeMillis()
                }
                if (soundtrack?.isFinishedAt(currentTimeSec) == true) {
                    customAudioPlayer.playWhenReady = false
                    if (customAudioPlayer.isPlaying) customAudioPlayer.pause()
                } else {
                    customAudioPlayer.playWhenReady = true
                    if (!customAudioPlayer.isPlaying) customAudioPlayer.play()
                }
            } else {
                customAudioPlayer.playWhenReady = false
                if (customAudioPlayer.isPlaying) customAudioPlayer.pause()
            }
        }
    }
    // High precision master playback clock & timeline sync (Lockstep hardware clock, buttery smooth playback)
    val latestTimelineSpans by rememberUpdatedState(timelineSpans)
    val latestTotalDurationSec by rememberUpdatedState(totalDurationSec)
    val latestIsAutoReplay by rememberUpdatedState(isAutoReplay)
    val latestCustomAudio by rememberUpdatedState(customAudio)
    val latestSeekToGlobalTime by rememberUpdatedState<(Float, Boolean?) -> Unit>({ t, autoPlay ->
        seekToGlobalTime(t, autoPlay)
    })
    val latestEnsureClipLoaded by rememberUpdatedState<(FcpClip, Float, Boolean, Boolean, Boolean) -> Unit>({ c, sec, play, seamless, exact ->
        ensureClipLoadedInPlayer(c, sec, play, seamless, exact)
    })
    LaunchedEffect(isPlaying, isUserScrubbing) {
        if (!isPlaying || isUserScrubbing) return@LaunchedEffect
        var lastFrameNanos = 0L
        while (isActive && isPlaying && !isUserScrubbing) {
            withFrameNanos { frameTimeNanos ->
                if (lastFrameNanos == 0L) {
                    lastFrameNanos = frameTimeNanos
                    return@withFrameNanos
                }
                val dtNanos = frameTimeNanos - lastFrameNanos
                lastFrameNanos = frameTimeNanos
                val dtSec = (dtNanos / 1_000_000_000f).coerceIn(0f, 0.05f)
                val spansNow = latestTimelineSpans
                val totalDurNow = latestTotalDurationSec
                val curSpan = spansNow.find { currentTimeSec >= it.timelineStartSec && currentTimeSec < it.timelineEndSec }
                    ?: spansNow.lastOrNull()
                if (curSpan == null) return@withFrameNanos
                val clip = curSpan.clip
                val isPhoto = isClipPhoto(clip)
                val curSpanIdx = spansNow.indexOfFirst { it.clip.id == clip.id }

                fun advanceToNextOrEnd() {
                    val nextSpan = spansNow.getOrNull(curSpanIdx + 1)
                    if (nextSpan != null) {
                        val nextClip = nextSpan.clip
                        selectedId = nextClip.id
                        currentTimeSec = nextSpan.timelineStartSec
                        latestEnsureClipLoaded(nextClip, nextClip.trimStartSec, true, true, true)
                    } else if (latestIsAutoReplay) {
                        latestSeekToGlobalTime(0f, true)
                    } else {
                        currentTimeSec = totalDurNow
                        isPlaying = false
                        isClipSwitching = false
                        try { exoPlayer.playWhenReady = false; exoPlayer.pause() } catch (_: Throwable) {}
                        try { customAudioPlayer.playWhenReady = false; if (customAudioPlayer.isPlaying) customAudioPlayer.pause() } catch (_: Throwable) {}
                    }
                }

                if (isPhoto) {
                    // Photo clip playback: timeline duration already accounts for clip.speed, so 1s wall clock = 1s timeline
                    isClipSwitching = false
                    if (exoPlayer.isPlaying) {
                        try { exoPlayer.playWhenReady = false; exoPlayer.pause() } catch (_: Throwable) {}
                    }
                    val nextTime = currentTimeSec + dtSec
                    if (nextTime >= curSpan.timelineEndSec) {
                        advanceToNextOrEnd()
                    } else {
                        currentTimeSec = nextTime
                    }
                } else {
                    // Video clip playback: ExoPlayer's hardware decoder/audio clock is the master ground truth
                    val speed = clip.speed.coerceAtLeast(0.1f)
                    val playerState = exoPlayer.playbackState
                    val isPlayerPlaying = exoPlayer.isPlaying
                    if (loadedClipId != clip.id || loadedClipUri != clip.uri || exoPlayer.mediaItemCount == 0) {
                        // Ensure the current video clip is actually loaded in ExoPlayer (e.g., after returning from photo or idle)
                        val timelineOffset = (currentTimeSec - curSpan.timelineStartSec).coerceIn(0f, curSpan.durationSec)
                        val targetMediaSec = (clip.trimStartSec + timelineOffset * speed).coerceIn(clip.trimStartSec, clip.trimEndSec)
                        latestEnsureClipLoaded(clip, targetMediaSec, true, true, true)
                        return@withFrameNanos
                    }
                    if (isClipSwitching) {
                        // Wait cleanly for ExoPlayer to prime the switched clip without running the playhead ahead & snapping back
                        val switchElapsedMs = SystemClock.uptimeMillis() - clipSwitchStartUptimeMs
                        if (playerState == Player.STATE_READY) {
                            if (exoPlayer.playWhenReady && !isPlayerPlaying) {
                                exoPlayer.play()
                            }
                            if (isPlayerPlaying || switchElapsedMs > 180L) {
                                isClipSwitching = false
                            }
                        } else if (playerState == Player.STATE_ENDED || switchElapsedMs > 2500L) {
                            isClipSwitching = false
                            advanceToNextOrEnd()
                        } else if (playerState == Player.STATE_IDLE) {
                            exoPlayer.prepare()
                            exoPlayer.playWhenReady = true
                        }
                        return@withFrameNanos
                    }
                    val playerPosSec = exoPlayer.currentPosition / 1000f
                    val boundaryThreshold = (0.04f * speed).coerceIn(0.02f, 0.08f)
                    if (playerState == Player.STATE_READY && isPlayerPlaying) {
                        val mediaOffset = (playerPosSec - clip.trimStartSec).coerceAtLeast(0f)
                        val currentGlobalSec = (curSpan.timelineStartSec + (mediaOffset / speed)).coerceIn(0f, totalDurNow)
                        val isAtBoundary = (playerPosSec >= clip.trimEndSec - boundaryThreshold && playerPosSec >= clip.trimStartSec - 0.1f) ||
                                (currentGlobalSec >= curSpan.timelineEndSec - boundaryThreshold)
                        if (isAtBoundary) {
                            advanceToNextOrEnd()
                        } else {
                            // Hardware Clock Smooth Pacing (1s real time = 1s timeline time)
                            val steppedTime = currentTimeSec + dtSec
                            val drift = currentGlobalSec - steppedTime
                            val convergedTime = if (abs(drift) > 0.25f) {
                                currentGlobalSec
                            } else {
                                steppedTime + (drift * 0.22f)
                            }
                            currentTimeSec = convergedTime.coerceIn(curSpan.timelineStartSec, curSpan.timelineEndSec)
                        }
                    } else if (playerState == Player.STATE_ENDED) {
                        advanceToNextOrEnd()
                    } else if (playerState == Player.STATE_READY && exoPlayer.playWhenReady && !isPlayerPlaying) {
                        exoPlayer.play()
                    }
                }
                // Master soundtrack synchronization & dynamic tempo smoothing (Rock-solid, glitch-free audio)
                val soundtrack = latestCustomAudio
                if (soundtrack != null && isPlaying) {
                    val audioState = customAudioPlayer.playbackState
                    val nowUptime = SystemClock.uptimeMillis()
                    val audioPosMs = customAudioPlayer.currentPosition
                    val targetMs = soundtrack.sourcePositionMsAt(currentTimeSec)
                    val trimEndMs = if (soundtrack.hasKnownBounds) (soundtrack.effectiveTrimEndSec * 1000f).toLong() else Long.MAX_VALUE
                    val segmentMs = (soundtrack.trimmedLengthSec * 1000f).toLong().coerceAtLeast(100L)
                    // Signed drift (> 0: audio trailing, < 0: audio leading). When looping, measure it around
                    // the loop so the wrap point never looks like a multi-second error.
                    var signedDriftMs = targetMs - audioPosMs
                    if (soundtrack.loopAudio && soundtrack.hasKnownBounds) {
                        if (signedDriftMs > segmentMs / 2) signedDriftMs -= segmentMs
                        else if (signedDriftMs < -segmentMs / 2) signedDriftMs += segmentMs
                    }
                    val driftMs = abs(signedDriftMs)
                    if (soundtrack.isFinishedAt(currentTimeSec)) {
                        // Non-looping soundtrack finished its trimmed segment: stay silent until the timeline restarts
                        if (customAudioPlayer.isPlaying) customAudioPlayer.pause()
                    } else if (audioState == Player.STATE_ENDED || audioPosMs >= trimEndMs) {
                        // Ran past the trim-out point (or the file): jump straight back to where the timeline expects it
                        customAudioPlayer.seekTo(targetMs)
                        customAudioPlayer.setPlaybackSpeed(1.0f)
                        if (!customAudioPlayer.isPlaying) customAudioPlayer.play()
                        lastAudioSyncUptimeMs = nowUptime
                    } else if (audioState == Player.STATE_READY) {
                        if (customAudioPlayer.playWhenReady && !customAudioPlayer.isPlaying) {
                            customAudioPlayer.play()
                        }
                        if (driftMs > 500L) {
                            // Hard drift (> 500ms): seek only when drift exceeds threshold, throttled to 1.5s
                            if (nowUptime - lastAudioSyncUptimeMs > 1500L) {
                                lastAudioSyncUptimeMs = nowUptime
                                customAudioPlayer.setPlaybackSpeed(1.0f)
                                customAudioPlayer.seekTo(targetMs.coerceAtLeast(0L))
                            }
                        } else if (driftMs in 35L..500L) {
                            // Sub-second acoustic drift (35-500ms): apply dynamic playback speed micro-adjustments (0.96x - 1.04x)
                            // for imperceptible, glitch-free acoustic convergence without hard seeks
                            val targetSpeed = if (signedDriftMs > 0) {
                                (1.0f + (signedDriftMs.toFloat() / 500f) * 0.04f).coerceIn(1.01f, 1.04f)
                            } else {
                                (1.0f - (driftMs.toFloat() / 500f) * 0.04f).coerceIn(0.96f, 0.99f)
                            }
                            if (abs(customAudioPlayer.playbackParameters.speed - targetSpeed) > 0.005f) {
                                customAudioPlayer.setPlaybackSpeed(targetSpeed)
                            }
                        } else {
                            // Audio is in lock-step (< 35ms drift): restore standard 1.0x playback speed
                            if (customAudioPlayer.playbackParameters.speed != 1.0f) {
                                customAudioPlayer.setPlaybackSpeed(1.0f)
                            }
                        }
                    }
                }
            }
        }
    }
    // Set playback speed when clip speed changes
    LaunchedEffect(selectedClip?.speed) {
        selectedClip?.let {
            exoPlayer.setPlaybackSpeed(it.speed.coerceAtLeast(0.1f))
        }
    }
    // Audio Gain, Voice Isolation & Custom Audio Volume/Muting mapping
    LaunchedEffect(
        dialogueGainDb,
        voiceIsolation,
        customAudio?.muteOriginalVideo,
        customAudio?.volume,
        activeRemixConfig?.creatorMicVolume
    ) {
        val audio = customAudio
        val hasVisualRemix = isVisualRemixActive
        val remixMicScale = activeRemixConfig?.creatorMicVolume?.coerceIn(0f, 1f) ?: 1f
        val isMuted = (audio?.muteOriginalVideo == true && !hasVisualRemix) ||
            dialogueGainDb <= -55f ||
            remixMicScale <= 0.01f
        if (isMuted) {
            exoPlayer.volume = 0f
            try { loudnessEnhancer?.setTargetGain(0) } catch (_: Throwable) {}
        } else if (dialogueGainDb < 0f) {
            val volume = ((10f.pow(dialogueGainDb / 20f)) * remixMicScale).coerceIn(0f, 1f)
            exoPlayer.volume = volume
            try { loudnessEnhancer?.setTargetGain(0) } catch (_: Throwable) {}
        } else {
            exoPlayer.volume = remixMicScale
            val boostMb = (dialogueGainDb * 100f).toInt() + (if (voiceIsolation) 300 else 0)
            try {
                loudnessEnhancer?.apply {
                    setTargetGain(boostMb.coerceIn(0, 2000))
                    enabled = true
                }
            } catch (_: Throwable) {}
        }
        if (audio != null) {
            customAudioPlayer.volume = audio.volume.coerceIn(0f, 1f)
        }
    }
    // Dynamic background blur extraction from current video frame (updates on clip change even while playing)
    val quantizedTimeSec by remember {
        derivedStateOf {
            (currentTimeSec / 1.5f).toInt() * 1.5f
        }
    }
    var lastBlurClipKey by remember { mutableStateOf("") }
    LaunchedEffect(selectedClip?.uri, quantizedTimeSec, canvasBackground.type, activeTab, isPlaying) {
        if (canvasBackground.type != FcpCanvasBgType.BLUR && activeTab != FcpWorkspaceTab.CANVAS) return@LaunchedEffect
        val curClip = selectedClip ?: return@LaunchedEffect
        val curBlurKey = "${curClip.id}|${curClip.uri}"
        // While actively playing the SAME clip, do not churn MediaMetadataRetriever to avoid disk I/O contention
        if (isPlaying && blurBackgroundBitmap != null && lastBlurClipKey == curBlurKey) return@LaunchedEffect
        lastBlurClipKey = curBlurKey
        withContext(Dispatchers.IO) {
            val isPhoto = isClipPhoto(curClip)
            if (isPhoto) {
                try {
                    val photoKey = "blur_photo_${curClip.uri}"
                    val cachedPhoto = FcpThumbnailMemoryCache.get(photoKey)
                    val bmp = cachedPhoto ?: com.chroma.studio.utils.DevicePerformanceManager.decodeSampledBitmap(
                        context = context,
                        uri = curClip.uri,
                        reqWidth = 240,
                        reqHeight = 240,
                        preferRgb565 = true
                    )?.also { FcpThumbnailMemoryCache.put(photoKey, it) }
                    if (bmp != null) {
                        withContext(Dispatchers.Main) {
                            blurBackgroundBitmap = bmp
                        }
                    }
                } catch (_: Throwable) {}
                return@withContext
            }
            val timeUs = (quantizedTimeSec * 1_000_000L).toLong()
            val key = "blur_bg_${curClip.uri}_${timeUs / 1_500_000L}"
            val cached = FcpThumbnailMemoryCache.get(key)
            if (cached != null) {
                withContext(Dispatchers.Main) {
                    blurBackgroundBitmap = cached
                }
            } else {
                var retriever: MediaMetadataRetriever? = null
                try {
                    retriever = MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(context, curClip.uri)
                    } catch (_: Throwable) {
                        context.contentResolver.openFileDescriptor(curClip.uri, "r")?.use { pfd ->
                            retriever.setDataSource(pfd.fileDescriptor)
                        }
                    }
                    val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                        retriever.getScaledFrameAtTime(
                            timeUs,
                            MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                            240,
                            240
                        )
                    } else {
                        retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    }
                    if (bmp != null) {
                        FcpThumbnailMemoryCache.put(key, bmp)
                        withContext(Dispatchers.Main) {
                            blurBackgroundBitmap = bmp
                        }
                    }
                } catch (_: Throwable) {
                } finally {
                    try { retriever?.release() } catch (_: Throwable) {}
                }
            }
        }
    }
    // Undo / Redo helpers (Unified Timeline, Text Layers & Soundtrack Engine)
    fun saveStateForUndo() {
        val snapshot = FcpEditorSnapshot(
            clips = clips,
            textLayers = textLayers,
            customAudio = customAudio
        )
        undoStack = (undoStack + listOf(snapshot)).takeLast(25)
        redoStack = emptyList()
    }
    fun trimTimelineToOneMinute() {
        if (clips.isEmpty()) return
        saveStateForUndo()
        var accumulatedSec = 0f
        val newClips = mutableListOf<FcpClip>()
        for (clip in clips) {
            val clipDur = clip.trimmedDurationSec
            if (accumulatedSec + clipDur <= 60f) {
                newClips.add(clip)
                accumulatedSec += clipDur
            } else if (accumulatedSec < 60f) {
                val remainingSec = (60f - accumulatedSec) * clip.speed
                val newTrimEnd = clip.trimStartSec + remainingSec
                newClips.add(clip.copy(trimEndSec = newTrimEnd))
                accumulatedSec = 60f
                break
            } else {
                break
            }
        }
        if (newClips.isNotEmpty()) {
            clips = newClips
            selectedId = newClips.first().id
            currentTimeSec = 0f
            try { exoPlayer.seekTo(0L) } catch (_: Throwable) {}
        }
    }
    fun undo() {
        if (undoStack.isNotEmpty()) {
            val previous = undoStack.last()
            undoStack = undoStack.dropLast(1)
            val current = FcpEditorSnapshot(
                clips = clips,
                textLayers = textLayers,
                customAudio = customAudio
            )
            redoStack = (redoStack + listOf(current)).takeLast(25)
            clips = previous.clips
            textLayers = previous.textLayers
            customAudio = previous.customAudio
            if (clips.none { it.id == selectedId }) {
                selectedId = clips.firstOrNull()?.id
            }
            if (textLayers.none { it.id == selectedTextLayerId }) {
                selectedTextLayerId = textLayers.firstOrNull()?.id ?: ""
            }
            ToastManager.showToast("Action undone")
        }
    }
    fun redo() {
        if (redoStack.isNotEmpty()) {
            val next = redoStack.last()
            redoStack = redoStack.dropLast(1)
            val current = FcpEditorSnapshot(
                clips = clips,
                textLayers = textLayers,
                customAudio = customAudio
            )
            undoStack = (undoStack + listOf(current)).takeLast(25)
            clips = next.clips
            textLayers = next.textLayers
            customAudio = next.customAudio
            if (clips.none { it.id == selectedId }) {
                selectedId = clips.firstOrNull()?.id
            }
            if (textLayers.none { it.id == selectedTextLayerId }) {
                selectedTextLayerId = textLayers.firstOrNull()?.id ?: ""
            }
            ToastManager.showToast("Action redone")
        }
    }
    // Multi-media visual picker for importing videos and photos to extend the timeline
    fun appendMediaClips(uris: List<Uri>) {
        if (uris.isEmpty()) return
        saveStateForUndo()
        scope.launch {
            val newClips = withContext(Dispatchers.IO) {
                uris.mapIndexed { idx, uri ->
                    val fileName = uri.lastPathSegment?.takeLast(14) ?: "Clip_${clips.size + idx + 1}"
                    val realDur = extractVideoDurationSec(context, uri)
                    val isPhoto = try {
                        val type = context.contentResolver.getType(uri)
                        type?.startsWith("image/") == true
                    } catch (_: Exception) { false }
                    val dur = realDur ?: if (isPhoto) 4f else 15f
                    FcpClip(
                        uri = uri,
                        name = fileName,
                        durationSec = dur,
                        trimStartSec = 0f,
                        trimEndSec = dur,
                        isDurationLoaded = realDur != null || isPhoto
                    )
                }
            }
            clips = clips + newClips
            newClips.firstOrNull()?.id?.let { selectedId = it }
            ToastManager.showToast("${newClips.size} media file(s) added to extend video")
            SoundManager.playReaction()
        }
    }

    val fallbackContentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        if (uris.isNotEmpty()) {
            appendMediaClips(uris)
        }
    }

    val multiVisualMediaPicker = com.chroma.studio.ui.components.rememberOscellionMultiMediaPicker(
        title = "Import Clips & Photos",
        mediaFilter = com.chroma.studio.ui.components.GalleryMediaTypeFilter.ALL,
        maxSelection = 20,
        showAlbumsTab = true,
        submitLabel = "Add Clips"
    ) { uris, _ ->
        appendMediaClips(uris)
    }

    val launchMediaPicker = {
        multiVisualMediaPicker.launch()
    }

    val replaceSlotMediaPicker = com.chroma.studio.ui.components.rememberOscellionMediaPicker(
        title = "Replace Clip Slot",
        mediaFilter = com.chroma.studio.ui.components.GalleryMediaTypeFilter.ALL,
        showAlbumsTab = true
    ) { pickedUri ->
        val targetClipId = replacingSlotClipId ?: selectedId
        replacingSlotClipId = null
        val targetIdx = clips.indexOfFirst { it.id == targetClipId }
        val handoff = activeRestrictedTemplateHandoff
        val targetSlot = if (targetIdx >= 0) handoff?.document?.slots?.getOrNull(targetIdx) else null
        if (targetClipId == null || targetIdx < 0 || targetSlot == null) return@rememberOscellionMediaPicker
        scope.launch {
            val probed = withContext(Dispatchers.IO) {
                val mime = runCatching { context.contentResolver.getType(pickedUri) }.getOrNull().orEmpty().lowercase()
                val rawName = pickedUri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':') ?: "Clip"
                val isPhoto = mime.startsWith("image/") ||
                    rawName.endsWith(".jpg", true) ||
                    rawName.endsWith(".jpeg", true) ||
                    rawName.endsWith(".png", true) ||
                    rawName.endsWith(".webp", true)
                val dur = if (isPhoto) null else extractVideoDurationSec(context, pickedUri)
                Triple(!isPhoto, dur, rawName)
            }
            val validation = com.chroma.studio.data.VideoTemplateEngine.validateSlotMedia(
                slot = targetSlot,
                isVideo = probed.first,
                sourceDurationSec = probed.second,
                desiredTrimStartSec = 0f
            )
            if (!validation.isValid) {
                ToastManager.showToast(validation.errorMessage ?: "Selected media does not match slot")
                return@launch
            }
            val selection = com.chroma.studio.model.VideoTemplateSlotSelection(
                slotIndex = targetSlot.slotIndex,
                uriString = pickedUri.toString(),
                displayName = probed.third,
                isVideo = probed.first,
                sourceDurationSec = probed.second,
                trimStartSec = validation.trimStartSec,
                trimEndSec = validation.trimEndSec
            )
            saveStateForUndo()
            val replacement = buildReplacementClipForSlot(targetSlot, selection, existingClipId = targetClipId)
            clips = clips.map { cur -> if (cur.id == targetClipId) replacement else cur }
            ToastManager.showToast("Replaced ${targetSlot.label}")
        }
    }

    val videoPicker = fallbackContentPicker
    // Initialize with template handoff, initialUri, initialUris, or draftId if provided
    LaunchedEffect(initialUri, initialUris, draftId, initialTemplateHandoff) {
        if (clips.isEmpty()) {
            val storeTemplate = com.chroma.studio.data.VideoTemplateHandoffStore.consume()
            val pendingTemplate = initialTemplateHandoff ?: storeTemplate
            if (pendingTemplate != null) {
                val hydratedClips = buildFcpClipsFromTemplate(pendingTemplate)
                if (hydratedClips.isNotEmpty()) {
                    isTemplateRestrictedMode = pendingTemplate.isTemplateRestricted
                    if (pendingTemplate.isTemplateRestricted) {
                        activeRestrictedTemplateHandoff = pendingTemplate
                        com.chroma.studio.data.ActiveRestrictedTemplateSessionStore.set(pendingTemplate)
                        com.chroma.studio.data.PendingUsedTemplateAttributionStore.set(
                            com.chroma.studio.model.TemplateAttributionRef(
                                templateId = pendingTemplate.templateRecord.id,
                                templateTitle = pendingTemplate.templateRecord.title,
                                creatorId = pendingTemplate.templateRecord.creatorId,
                                creatorUsername = pendingTemplate.templateRecord.authorUsername
                            )
                        )
                        capCutDockMode = CapCutDockMode.CLIP_EDIT
                    } else {
                        activeRestrictedTemplateHandoff = null
                        com.chroma.studio.data.ActiveRestrictedTemplateSessionStore.clear()
                        com.chroma.studio.data.PendingUsedTemplateAttributionStore.consume()
                    }
                    clips = hydratedClips
                    selectedId = hydratedClips.first().id
                    textLayers = buildFcpTextLayersFromTemplate(pendingTemplate.document)
                    selectedTextLayerId = textLayers.firstOrNull()?.id.orEmpty()
                    aspectRatio = enumValueOrDefault(
                        pendingTemplate.document.aspectRatioName,
                        FcpAspectRatio.VERTICAL_9_16
                    )
                    canvasBackground = buildFcpCanvasBackgroundFromTemplate(pendingTemplate.document)
                    dialogueGainDb = pendingTemplate.document.dialogueGainDb
                    voiceIsolation = pendingTemplate.document.voiceIsolation
                    aiMaskEnabled = pendingTemplate.document.aiMaskEnabled
                    bokehAperture = pendingTemplate.document.bokehAperture
                    buildFcpCustomAudioFromTemplate(pendingTemplate.document)?.let { tplAudio ->
                        customAudio = tplAudio
                    }
                    ToastManager.showToast("Loaded template: ${pendingTemplate.templateRecord.title}")
                    return@LaunchedEffect
                }
            } else {
                activeRestrictedTemplateHandoff = null
                com.chroma.studio.data.ActiveRestrictedTemplateSessionStore.clear()
                com.chroma.studio.data.PendingUsedTemplateAttributionStore.consume()
            }

            val draft = draftId?.let { DraftPostRepository(context).getDraftById(it) }
            val draftVideoUri = draft?.videoUri?.let { Uri.parse(it) }
            val toLoad = when {
                initialUris.isNotEmpty() -> initialUris
                initialUri != null -> listOf(initialUri)
                draftVideoUri != null -> listOf(draftVideoUri)
                else -> emptyList()
            }
            if (toLoad.isNotEmpty()) {
                val loadedClips = withContext(Dispatchers.IO) {
                    toLoad.mapIndexed { idx, uri ->
                        val fileName = uri.lastPathSegment?.takeLast(14) ?: "Clip_${idx + 1}"
                        val realDur = extractVideoDurationSec(context, uri)
                        val isPhoto = try {
                            val type = context.contentResolver.getType(uri)
                            type?.startsWith("image/") == true
                        } catch (_: Exception) { false }
                        val dur = realDur ?: if (isPhoto) 4f else 15f
                        val tStart = if (draft != null && idx == 0) (draft.flashTrimStartMs / 1000f).coerceIn(0f, (dur - 0.25f).coerceAtLeast(0f)) else 0f
                        val tEnd = if (draft != null && idx == 0) (draft.flashTrimEndMs / 1000f).coerceIn(tStart + 0.25f, dur) else dur
                        FcpClip(
                            uri = uri,
                            name = fileName,
                            durationSec = dur,
                            trimStartSec = tStart,
                            trimEndSec = tEnd,
                            isDurationLoaded = realDur != null || isPhoto
                        )
                    }
                }
                clips = loadedClips
                selectedId = loadedClips.firstOrNull()?.id
                if (draft != null) {
                    draft.title.takeIf { it.isNotBlank() }?.let { title ->
                        if (textLayers.isEmpty()) {
                            textLayers = listOf(
                                FcpTextLayer(
                                    primaryText = title,
                                    fontSizeSp = 24f,
                                    textColor = Color.White
                                )
                            )
                        }
                    }
                    FcpAspectRatio.entries.firstOrNull { it.label.contains(draft.aspectRatio, ignoreCase = true) }?.let {
                        aspectRatio = it
                    }
                }
            }
        }
    }
    // ── CapCut Studio UI & Shared Timeline Engine ─────────────────────────
    com.chroma.studio.ui.components.OverrideSystemBars(
        lightStatusBars = false,
        lightNavigationBars = false,
        layer = com.chroma.studio.ui.components.SystemBarLayer.SCREEN
    )
    CompositionLocalProvider(LocalOscellionColors provides CapCutStudioPalette) {
    val colors = LocalOscellionColors.current
    val isOriginalAudioMuted = customAudio?.muteOriginalVideo ?: (dialogueGainDb <= -55f)
    val toggleMuteOriginalClip: () -> Unit = {
        saveStateForUndo()
        val existingAudio = customAudio
        if (existingAudio != null) {
            val nextMute = !existingAudio.muteOriginalVideo
            customAudio = existingAudio.copy(muteOriginalVideo = nextMute)
            ToastManager.showToast(if (nextMute) "Clip audio muted" else "Clip audio unmuted")
        } else {
            val nextMute = dialogueGainDb > -55f
            dialogueGainDb = if (nextMute) -60f else 0f
            ToastManager.showToast(if (nextMute) "Clip audio muted" else "Clip audio unmuted")
        }
    }
    val performSplitClip: () -> Unit = {
        if (isPlaying) {
            isPlaying = false
            try { exoPlayer.pause() } catch (_: Throwable) {}
            try { if (customAudioPlayer.isPlaying) customAudioPlayer.pause() } catch (_: Throwable) {}
        }
        val threshold = 0.08f
        val activeSpan = if (selectedId != null) {
            timelineSpans.find { it.clip.id == selectedId && currentTimeSec >= it.timelineStartSec + threshold && currentTimeSec <= it.timelineEndSec - threshold }
        } else null
        val span = activeSpan ?: timelineSpans.find { currentTimeSec >= it.timelineStartSec + threshold && currentTimeSec <= it.timelineEndSec - threshold }
        if (span != null) {
            saveStateForUndo()
            val active = span.clip
            val splitMediaSec = getMediaTimeForGlobal(span, currentTimeSec)
            val splitClipElapsed = ((splitMediaSec - active.trimStartSec) / active.speed.coerceAtLeast(0.1f)).coerceAtLeast(0.05f)
            val (firstKfs, secondKfs) = splitClipKeyframes(active, splitClipElapsed)
            val firstHalf = active.copy(
                trimEndSec = splitMediaSec,
                transitionToNext = FcpTransitionType.NONE,
                keyframes = firstKfs
            )
            val secondHalf = active.copy(
                id = UUID.randomUUID().toString(),
                name = "${active.name}_b",
                trimStartSec = splitMediaSec,
                transitionToNext = active.transitionToNext,
                transitionDurationSec = active.transitionDurationSec,
                transitionEasing = active.transitionEasing,
                keyframes = secondKfs
            )
            val idx = clips.indexOfFirst { it.id == active.id }
            if (idx >= 0) {
                clips = clips.toMutableList().apply {
                    set(idx, firstHalf)
                    add(idx + 1, secondHalf)
                }
                selectedId = secondHalf.id
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                ToastManager.showToast("Clip split at ${formatTimecode(currentTimeSec)}")
            }
        } else {
            ToastManager.showToast("Position playhead inside a clip to split")
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CapCutColors.StageBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            val topScrubbingState = com.chroma.studio.ui.components.LocalSliderScrubbingState.current
            val topChromeAlpha by animateFloatAsState(
                targetValue = if (topScrubbingState.isScrubbing) 0f else 1f,
                animationSpec = tween(180),
                label = "topChromeAlpha"
            )
            androidx.compose.animation.AnimatedVisibility(
                visible = !isFullscreenPreview,
                enter = fadeIn(tween(150)) + expandVertically(tween(180)),
                exit = fadeOut(tween(120)) + shrinkVertically(tween(160))
            ) {
                Column(modifier = Modifier.graphicsLayer { alpha = topChromeAlpha }) {
                    CapCutTopBar(
                        context = context,
                        clipsCount = clips.size,
                        aspectRatio = aspectRatio,
                        selectedRes = selectedExportRes,
                        selectedFps = selectedExportFps,
                        totalDurationSec = effectiveTotalDurationSec,
                        isOverOneMinute = isOverOneMinute,
                        remixedFromAuthorUsername = if (isVisualRemixActive) null else remixedFromAuthorUsername,
                        isTemplateRestricted = isTemplateRestrictedMode,
                        onSelectAspect = { mode ->
                            aspectRatio = mode
                            ToastManager.showToast(mode.label)
                        },
                        onSelectExportConfig = { res, fps ->
                            selectedExportRes = res
                            selectedExportFps = fps
                        },
                        onDurationWarningClick = {
                            showDurationWarningDialog = true
                        },
                        onOpenToolFinder = {
                            SoundManager.playTap(context)
                            showToolFinder = !showToolFinder
                        },
                        onBackClick = {
                            SoundManager.playTap(context)
                            if (clips.isNotEmpty()) {
                                showExitConfirmationDialog = true
                            } else {
                                com.chroma.studio.data.ActiveRestrictedTemplateSessionStore.clear()
                                com.chroma.studio.data.PendingUsedTemplateAttributionStore.consume()
                                onBack()
                            }
                        },
                        onExportClick = {
                            SoundManager.playTap(context)
                            if (effectiveTotalDurationSec > 60f) {
                                showDurationWarningDialog = true
                            } else {
                                showExportSheet = true
                            }
                        }
                    )
                    activeRemixConfig?.takeIf { isVisualRemixActive }?.let { rmxCfg ->
                        FcpRemixToolbarBanner(
                            remixConfig = rmxCfg,
                            onUpdateConfig = { updated ->
                                activeRemixConfig = updated
                                com.chroma.studio.data.FlashRemixHandoffStore.set(updated)
                            },
                            onOpenAudioMixer = { showRemixAudioMixer = true }
                        )
                    }
                }
            }
            // ══════════════════════════════════════════════════════════════════
            // 3. CANVAS / VIDEO PREVIEW CARD (Matching CanvasPreview)
            // ══════════════════════════════════════════════════════════════════
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (isFullscreenPreview) 0.dp else 12.dp,
                        vertical = if (isFullscreenPreview) 0.dp else 8.dp
                    ),
                contentAlignment = Alignment.Center
            ) {
                val targetRatio = aspectRatio.ratio.coerceAtLeast(0.25f)
                val containerRatio = if (maxHeight > 0.dp) maxWidth / maxHeight else targetRatio
                val fittedWidth = if (containerRatio > targetRatio) maxHeight * targetRatio else maxWidth
                val fittedHeight = if (containerRatio > targetRatio) maxHeight else maxWidth / targetRatio
                val previewShape = RoundedCornerShape(if (isFullscreenPreview) 0.dp else 14.dp)
                val activePlayingSpan = remember(currentTimeSec, timelineSpans) {
                    timelineSpans.firstOrNull { currentTimeSec >= it.timelineStartSec && currentTimeSec < it.timelineEndSec }
                }
                val activeClip = activePlayingSpan?.clip ?: selectedClip ?: clips.firstOrNull()
                val activeClipSpan = activePlayingSpan ?: timelineSpans.firstOrNull { it.clip.id == activeClip?.id }
                val activeClipElapsed = if (activeClipSpan != null) {
                    (currentTimeSec - activeClipSpan.timelineStartSec).coerceIn(0f, activeClipSpan.durationSec)
                } else 0f
                val activeEvalTransform = remember(activeClip, activeClipElapsed) {
                    evaluateClipTransformAt(activeClip, activeClipElapsed)
                }
                val activeScale = activeEvalTransform.scale
                val activePanX = activeEvalTransform.panX
                val activePanY = activeEvalTransform.panY
                val activeRotation = activeEvalTransform.rotationAngle
                val hasCustomTransform = abs(activeScale - 1f) > 0.01f ||
                    abs(activePanX) > 0.5f ||
                    abs(activePanY) > 0.5f ||
                    abs(((activeRotation + 180f) % 360f + 360f) % 360f - 180f) > 0.5f
                var activeTextureView by remember { mutableStateOf<TextureView?>(null) }
                var lastTapTimestamp by remember { mutableLongStateOf(0L) }
                var pendingTapJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
                var showZoomCropSlider by remember { mutableStateOf(false) }
                var isZoomSliderInteracting by remember { mutableStateOf(false) }
                var zoomSliderHideJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
                val currentKeepZoomSliderAlive by rememberUpdatedState {
                    showZoomCropSlider = true
                    zoomSliderHideJob?.cancel()
                    if (!isZoomSliderInteracting) {
                        zoomSliderHideJob = scope.launch {
                            delay(2500L)
                            showZoomCropSlider = false
                        }
                    }
                }
                val sliderEndPadding by animateDpAsState(
                    targetValue = if (hasCustomTransform) 86.dp else 20.dp,
                    animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow),
                    label = "zoomSliderEndPadding"
                )
                val currentClips by rememberUpdatedState(clips)
                val currentTimelineSpans by rememberUpdatedState(timelineSpans)
                val currentTimeLatest by rememberUpdatedState(currentTimeSec)
                val currentSelectedId by rememberUpdatedState(selectedId)
                val currentIsPlaying by rememberUpdatedState(isPlaying)
                val currentTotalDuration by rememberUpdatedState(totalDurationSec)
                val currentTogglePlayback by rememberUpdatedState<() -> Boolean>({ togglePlayback() })
                Box(
                    modifier = Modifier
                        .size(fittedWidth.coerceAtLeast(1.dp), fittedHeight.coerceAtLeast(1.dp))
                        .onSizeChanged { previewViewportSize = it }
                        .clip(previewShape)
                        .background(Color.Black)
                        .border(
                            width = if (isFullscreenPreview) 0.dp else 0.75.dp,
                            color = if (isFullscreenPreview) Color.Transparent else CapCutColors.HairlineStrong,
                            shape = previewShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    val supportsRenderEffect = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    val activeColorMatrix = remember(
                        activeClip?.brightness,
                        activeClip?.exposure,
                        activeClip?.highlights,
                        activeClip?.shadows,
                        activeClip?.contrast,
                        activeClip?.saturation,
                        activeClip?.temperature,
                        activeClip?.tint,
                        activeClip?.lut
                    ) {
                        buildFcpColorMatrix(
                            exposure = activeClip?.exposure ?: 0f,
                            contrast = activeClip?.contrast ?: 100f,
                            saturation = activeClip?.saturation ?: 100f,
                            temperature = activeClip?.temperature ?: 0f,
                            tint = activeClip?.tint ?: 0f,
                            lut = activeClip?.lut ?: FcpLutPreset.NONE,
                            brightness = activeClip?.brightness ?: 0f,
                            highlights = activeClip?.highlights ?: 0f,
                            shadows = activeClip?.shadows ?: 0f
                        )
                    }
                    val activeRenderEffect = remember(activeColorMatrix, activeClip?.lut, supportsRenderEffect) {
                        if (!supportsRenderEffect) null
                        else {
                            val hasCustomColor = (activeClip?.brightness ?: 0f) != 0f ||
                                (activeClip?.exposure ?: 0f) != 0f ||
                                (activeClip?.highlights ?: 0f) != 0f ||
                                (activeClip?.shadows ?: 0f) != 0f ||
                                (activeClip?.contrast ?: 100f) != 100f ||
                                (activeClip?.saturation ?: 100f) != 100f ||
                                (activeClip?.temperature ?: 0f) != 0f ||
                                (activeClip?.tint ?: 0f) != 0f ||
                                (activeClip?.lut ?: FcpLutPreset.NONE) != FcpLutPreset.NONE
                            if (hasCustomColor) {
                                RenderEffect
                                    .createColorFilterEffect(ColorMatrixColorFilter(activeColorMatrix))
                                    .asComposeRenderEffect()
                            } else null
                        }
                    }
                    // Canvas Background Fill Layer (Blur, Solid Color, or Custom Image/Backdrop)
                    CanvasBackgroundLayer(
                        background = canvasBackground,
                        blurBitmap = blurBackgroundBitmap,
                        supportsRenderEffect = supportsRenderEffect
                    )
                    // ExoPlayer Video Surface with dynamic Color Matrix filter
                    var aspectRatioLayoutRef by remember { mutableStateOf<AspectRatioFrameLayout?>(null) }
                    DisposableEffect(exoPlayer) {
                        val videoSizeListener = object : Player.Listener {
                            override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) {
                                if (videoSize.height > 0 && videoSize.width > 0) {
                                    val ratio = (videoSize.width * videoSize.pixelWidthHeightRatio) / videoSize.height
                                    aspectRatioLayoutRef?.setAspectRatio(ratio)
                                }
                            }
                        }
                        exoPlayer.addListener(videoSizeListener)
                        onDispose {
                            exoPlayer.removeListener(videoSizeListener)
                        }
                    }
                    val activeSpanForAnim = activePlayingSpan ?: timelineSpans.firstOrNull { it.clip.id == activeClip?.id }
                    val clipElapsedSec = if (activeSpanForAnim != null) (currentTimeSec - activeSpanForAnim.timelineStartSec).coerceAtLeast(0f) else 0f
                    val clipFrac = if (activeSpanForAnim != null && activeSpanForAnim.durationSec > 0f) {
                        (clipElapsedSec / activeSpanForAnim.durationSec).coerceIn(0f, 1f)
                    } else 0f
                    val evaluatedKeyframe = remember(activeClip, clipElapsedSec) {
                        evaluateClipTransformAt(activeClip, clipElapsedSec)
                    }
                    val kfScale = evaluatedKeyframe.scale
                    val kfPanX = evaluatedKeyframe.panX
                    val kfPanY = evaluatedKeyframe.panY
                    val kfRot = evaluatedKeyframe.rotationAngle
                    val animTransforms = calculateAnimationTransforms(
                        animation = activeClip?.animationEffect ?: FcpClipAnimation.NONE,
                        intensity = activeClip?.animationIntensity ?: 0.8f,
                        timeSec = clipElapsedSec,
                        progress = clipFrac
                    )
                    val isCurrentClipPhoto = remember(activeClip?.uri) {
                        activeClip?.let { isClipPhoto(it) } ?: false
                    }
                    val creatorStageContent: @Composable (Modifier) -> Unit = { stageModifier ->
                        Box(modifier = stageModifier) {
                            AndroidView(
                                factory = { ctx ->
                                    val aspectRatioLayout = AspectRatioFrameLayout(ctx).apply {
                                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                        setBackgroundColor(android.graphics.Color.TRANSPARENT)
                                        isClickable = false
                                        isFocusable = false
                                        val vs = exoPlayer.videoSize
                                        if (vs.width > 0 && vs.height > 0) {
                                            setAspectRatio((vs.width * vs.pixelWidthHeightRatio) / vs.height)
                                        }
                                    }
                                    aspectRatioLayoutRef = aspectRatioLayout
                                    val textureView = TextureView(ctx).apply {
                                        isOpaque = true
                                        isClickable = false
                                        isFocusable = false
                                    }
                                    activeTextureView = textureView
                                    val layoutParams = FrameLayout.LayoutParams(
                                        FrameLayout.LayoutParams.MATCH_PARENT,
                                        FrameLayout.LayoutParams.MATCH_PARENT
                                    ).apply { gravity = Gravity.CENTER }
                                    aspectRatioLayout.addView(textureView, layoutParams)
                                    exoPlayer.setVideoTextureView(textureView)
                                    aspectRatioLayout
                                },
                                onRelease = { layout ->
                                    val tv = (layout.getChildAt(0) as? TextureView) ?: activeTextureView
                                    aspectRatioLayoutRef = null
                                    activeTextureView = null
                                    try { exoPlayer.clearVideoTextureView(tv) } catch (_: Throwable) {}
                                },
                                update = { _ -> },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        alpha = if (isCurrentClipPhoto) 0f else 1f
                                        val baseScaleX = if (activeClip?.isMirrored == true) -kfScale else kfScale
                                        scaleX = baseScaleX * animTransforms.scale
                                        scaleY = kfScale * animTransforms.scale
                                        translationX = kfPanX + animTransforms.panX
                                        translationY = kfPanY + animTransforms.panY
                                        rotationZ = kfRot + animTransforms.rotationZ
                                        if (supportsRenderEffect) {
                                            renderEffect = if (isComparingOriginal) null else activeRenderEffect
                                        }
                                    }
                            )
                            // Photo Overlay for Image Clips
                            if (isCurrentClipPhoto && activeClip != null) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(activeClip.uri)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = "Photo Clip",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            val baseScaleX = if (activeClip.isMirrored) -kfScale else kfScale
                                            scaleX = baseScaleX * animTransforms.scale
                                            scaleY = kfScale * animTransforms.scale
                                            translationX = kfPanX + animTransforms.panX
                                            translationY = kfPanY + animTransforms.panY
                                            rotationZ = kfRot + animTransforms.rotationZ
                                            if (supportsRenderEffect) {
                                                renderEffect = if (isComparingOriginal) null else activeRenderEffect
                                            }
                                        },
                                    contentScale = ContentScale.Fit
                                )
                            }
                        }
                    }
                    val visualRemix = activeRemixConfig?.takeIf { isVisualRemixActive }
                    if (visualRemix != null) {
                        FcpRemixPreviewStage(
                            remixConfig = visualRemix,
                            isPlaying = isPlaying,
                            creatorCurrentTimeSec = currentTimeSec,
                            creatorDurationSec = totalDurationSec,
                            onUpdateConfig = { updated ->
                                activeRemixConfig = updated
                                com.chroma.studio.data.FlashRemixHandoffStore.set(updated)
                            },
                            creatorPrimaryUri = clips.firstOrNull()?.uri,
                            creatorContent = creatorStageContent
                        )
                    } else {
                        creatorStageContent(Modifier.fillMaxSize())
                    }
                    if (showRemixAudioMixer && activeRemixConfig != null) {
                        FcpRemixAudioMixerDialog(
                            remixConfig = activeRemixConfig!!,
                            onUpdateConfig = { updated ->
                                activeRemixConfig = updated
                                com.chroma.studio.data.FlashRemixHandoffStore.set(updated)
                            },
                            onDismiss = { showRemixAudioMixer = false }
                        )
                    }
                    // Live Visual Effects Layer (isolated time provider avoids full-preview recomposition when idle)
                    FcpVisualEffectsOverlay(
                        effect = if (isComparingOriginal) FcpVisualEffect.NONE else (activeClip?.effect ?: FcpVisualEffect.NONE),
                        intensity = activeClip?.effectIntensity ?: 0.8f,
                        currentTimeSecProvider = { currentTimeSec },
                        modifier = Modifier.fillMaxSize().zIndex(15f)
                    )
                    // Live Flash Strobe Scrim
                    if (animTransforms.flashAlpha > 0.01f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(16f)
                                .background(Color.White.copy(alpha = animTransforms.flashAlpha))
                        )
                    }
                    // Live Transition Visual Overlay Layer (Renders seamlessly across video boundary cut)
                    FcpActiveTransitionOverlay(
                        currentTimeSecProvider = { currentTimeSec },
                        timelineSpans = timelineSpans,
                        activeTextureViewProvider = { activeTextureView }
                    )
                    // ══════════════════════════════════════════════════════════
                    // UNIFIED TOUCH GESTURE OVERLAY (Zoom, Pan/Crop & Playback Tap)
                    // ══════════════════════════════════════════════════════════
                    if (clips.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(22f)
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        var pan = Offset.Zero
                                        var pastTouchSlop = false
                                        val touchSlop = viewConfiguration.touchSlop
                                        var isMultiTouch = false
                                        var gestureConsumed = false
                                        var undoSaved = false
                                        var event: PointerEvent
                                        do {
                                            event = awaitPointerEvent()
                                            val canceled = event.changes.any { it.isConsumed }
                                            if (canceled) break
                                            val pointerCount = event.changes.count { it.pressed }
                                            if (pointerCount >= 2) {
                                                isMultiTouch = true
                                                pastTouchSlop = true
                                                currentKeepZoomSliderAlive()
                                            }
                                            val zoomChange = event.calculateZoom()
                                            val panChange = event.calculatePan()
                                            val rotationChange = event.calculateRotation()
                                            if (pointerCount >= 2) {
                                                currentKeepZoomSliderAlive()
                                                val active = currentClips.firstOrNull { it.id == currentSelectedId } ?: currentClips.firstOrNull()
                                                if (active != null) {
                                                    if (!undoSaved) {
                                                        saveStateForUndo()
                                                        undoSaved = true
                                                    }
                                                    val activeSpan = currentTimelineSpans.firstOrNull { it.clip.id == active.id }
                                                    val elapsed = if (activeSpan != null) (currentTimeLatest - activeSpan.timelineStartSec).coerceIn(0f, activeSpan.durationSec) else 0f
                                                    val curT = evaluateClipTransformAt(active, elapsed)
                                                    val newScale = (curT.scale * zoomChange).coerceIn(0.5f, 5.0f)
                                                    val maxPanX = kotlin.math.max(100f, (newScale - 0.7f).coerceAtLeast(0f) * 600f)
                                                    val maxPanY = kotlin.math.max(100f, (newScale - 0.7f).coerceAtLeast(0f) * 800f)
                                                    val newPanX = (curT.panX + panChange.x).coerceIn(-maxPanX, maxPanX)
                                                    val newPanY = (curT.panY + panChange.y).coerceIn(-maxPanY, maxPanY)
                                                    val rawRot = curT.rotationAngle + (if (isTemplateRestrictedMode) 0f else rotationChange)
                                                    val snappedRot = if (isTemplateRestrictedMode) {
                                                        curT.rotationAngle
                                                    } else if (abs(rawRot % 90f) < 1.2f) {
                                                        (rawRot / 90f).roundToInt() * 90f
                                                    } else rawRot
                                                    clips = currentClips.map {
                                                        if (it.id == active.id) {
                                                            applyTransformToClipAtPlayhead(it, elapsed, newScale, newPanX, newPanY, snappedRot)
                                                        } else it
                                                    }
                                                    gestureConsumed = true
                                                }
                                                event.changes.forEach {
                                                    if (it.positionChange() != Offset.Zero) {
                                                        it.consume()
                                                    }
                                                }
                                            } else if (pointerCount == 1) {
                                                val active = currentClips.firstOrNull { it.id == currentSelectedId } ?: currentClips.firstOrNull()
                                                val activeSpan = active?.let { a -> currentTimelineSpans.firstOrNull { it.clip.id == a.id } }
                                                val elapsed = if (activeSpan != null) (currentTimeLatest - activeSpan.timelineStartSec).coerceIn(0f, activeSpan.durationSec) else 0f
                                                val curT = evaluateClipTransformAt(active, elapsed)
                                                val isTransformable = (isTemplateRestrictedMode && capCutQuickTool == CapCutQuickTool.TRANSFORM) ||
                                                    curT.scale > 1.04f || abs(curT.panX) > 1f || abs(curT.panY) > 1f || abs(curT.rotationAngle % 360f) > 0.5f
                                                pan += panChange
                                                if (!pastTouchSlop) {
                                                    if (pan.getDistance() > touchSlop) {
                                                        pastTouchSlop = true
                                                    }
                                                }
                                                if (pastTouchSlop && isTransformable && active != null) {
                                                    currentKeepZoomSliderAlive()
                                                    if (!undoSaved) {
                                                        saveStateForUndo()
                                                        undoSaved = true
                                                    }
                                                    val maxPanX = kotlin.math.max(100f, (curT.scale - 0.7f).coerceAtLeast(0f) * 600f)
                                                    val maxPanY = kotlin.math.max(100f, (curT.scale - 0.7f).coerceAtLeast(0f) * 800f)
                                                    val newPanX = (curT.panX + panChange.x).coerceIn(-maxPanX, maxPanX)
                                                    val newPanY = (curT.panY + panChange.y).coerceIn(-maxPanY, maxPanY)
                                                    clips = currentClips.map {
                                                        if (it.id == active.id) {
                                                            applyTransformToClipAtPlayhead(it, elapsed, curT.scale, newPanX, newPanY, curT.rotationAngle)
                                                        } else it
                                                    }
                                                    gestureConsumed = true
                                                    event.changes.forEach {
                                                        if (it.positionChange() != Offset.Zero) {
                                                            it.consume()
                                                        }
                                                    }
                                                }
                                            }
                                        } while (event.changes.any { it.pressed })
                                        if (isMultiTouch) {
                                            currentKeepZoomSliderAlive()
                                        }
                                        // Tap handling when not dragging or pinching
                                        if (!pastTouchSlop && !isMultiTouch && !gestureConsumed) {
                                            val now = System.currentTimeMillis()
                                            if (now - lastTapTimestamp < 300L) {
                                                // Double tap: toggle 1.0x Fit vs 1.35x Fill/Crop
                                                pendingTapJob?.cancel()
                                                pendingTapJob = null
                                                lastTapTimestamp = 0L
                                                val active = currentClips.firstOrNull { it.id == currentSelectedId } ?: currentClips.firstOrNull()
                                                if (active != null) {
                                                    saveStateForUndo()
                                                    val activeSpan = currentTimelineSpans.firstOrNull { it.clip.id == active.id }
                                                    val elapsed = if (activeSpan != null) (currentTimeLatest - activeSpan.timelineStartSec).coerceIn(0f, activeSpan.durationSec) else 0f
                                                    val curT = evaluateClipTransformAt(active, elapsed)
                                                    val nextScale = if (curT.scale > 1.15f) 1.0f else 1.35f
                                                    val nextPanX = if (nextScale == 1.0f) 0f else curT.panX
                                                    val nextPanY = if (nextScale == 1.0f) 0f else curT.panY
                                                    clips = currentClips.map { c ->
                                                        if (c.id == active.id) applyTransformToClipAtPlayhead(c, elapsed, nextScale, nextPanX, nextPanY, curT.rotationAngle) else c
                                                    }
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    ToastManager.showToast(if (nextScale == 1.0f) "Zoom: 1.0x (Fit)" else "Zoom: 1.35x (Fill)")
                                                }
                                            } else {
                                                // Single tap: toggle Play / Pause after short debounce
                                                lastTapTimestamp = now
                                                pendingTapJob?.cancel()
                                                pendingTapJob = scope.launch {
                                                    if (isExporting) return@launch
                                                    kotlinx.coroutines.delay(260L)
                                                    if (isExporting) return@launch
                                                    val nowPlaying = currentTogglePlayback()
                                                    triggerOverlayFlash(nowPlaying)
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                }
                                            }
                                        }
                                    }
                                }
                        )
                    }
                    // Aurora Subject Mask Depth Vignette Simulation (aligned with export radial depth falloff)
                    if (aiMaskEnabled) {
                        val blurRadius = (320f + (bokehAperture - 1.4f) * 120f).coerceIn(220f, 900f)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.52f)),
                                        radius = blurRadius
                                    )
                                )
                        )
                    }
                    // Live Cinematic Vignette Shading
                    if ((activeClip?.vignette ?: 0f) > 0.01f) {
                        val vigAlpha = ((activeClip?.vignette ?: 0f) / 100f * 0.85f).coerceIn(0f, 0.85f)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(20f)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = vigAlpha)),
                                        radius = 650f
                                    )
                                )
                        )
                    }
                    // Optional Pro Rule-of-Thirds & Title-Safe Grid Overlay
                    if (showSafeGrid) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(24f)
                        ) {
                            val w = size.width
                            val h = size.height
                            val lineCol = Color.White.copy(alpha = 0.28f)
                            val safeCol = Color(0xFF00CAE0).copy(alpha = 0.24f)
                            drawLine(lineCol, Offset(w / 3f, 0f), Offset(w / 3f, h), strokeWidth = 1f)
                            drawLine(lineCol, Offset(w * 2f / 3f, 0f), Offset(w * 2f / 3f, h), strokeWidth = 1f)
                            drawLine(lineCol, Offset(0f, h / 3f), Offset(w, h / 3f), strokeWidth = 1f)
                            drawLine(lineCol, Offset(0f, h * 2f / 3f), Offset(w, h * 2f / 3f), strokeWidth = 1f)
                            val padX = w * 0.08f
                            val padY = h * 0.08f
                            drawRect(
                                color = safeCol,
                                topLeft = Offset(padX, padY),
                                size = androidx.compose.ui.geometry.Size(w - 2f * padX, h - 2f * padY),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f)
                            )
                        }
                    }
                    // Magnetic Center Snap Guide Hairlines when aligning text layers
                    if (showSnapCenterV) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .width(1.2.dp)
                                .fillMaxHeight()
                                .background(CapCutColors.CyanAccent.copy(alpha = 0.85f))
                                .zIndex(28f)
                        )
                    }
                    if (showSnapCenterH) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .fillMaxWidth()
                                .height(1.2.dp)
                                .background(CapCutColors.CyanAccent.copy(alpha = 0.85f))
                                .zIndex(28f)
                        )
                    }
                    // Safe Grid toggle pill visible in Text / Canvas workspaces
                    if (activeTab == FcpWorkspaceTab.TITLES || activeTab == FcpWorkspaceTab.CANVAS) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                                .zIndex(46f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (showSafeGrid) CapCutColors.CyanAccent else Color.Black.copy(alpha = 0.56f))
                                .border(0.6.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(8.dp))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showSafeGrid = !showSafeGrid
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Lucide.LayoutGrid,
                                    contentDescription = "Toggle safe grid",
                                    tint = if (showSafeGrid) CapCutColors.OnCyanDark else Color.White,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "Grid",
                                    color = if (showSafeGrid) CapCutColors.OnCyanDark else Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    // Live Multi-Layer Text / Title Overlays (with Timeline In/Out Range & Magnetic Center Snap)
                    textLayers.forEach { layer ->
                        val isWithinTimeline = layer.isVisible &&
                            (layer.timelineEndSec <= 0f || (currentTimeSec >= layer.timelineStartSec && currentTimeSec <= layer.timelineEndSec))
                        if (isWithinTimeline && (layer.primaryText.isNotBlank() || layer.scriptText.isNotBlank())) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .offset(x = layer.offsetX.dp, y = layer.offsetY.dp)
                                    .wrapContentSize(unbounded = true)
                                    .zIndex(30f)
                            ) {
                                FcpTextLayerOverlay(
                                    layer = layer,
                                    isSelected = !isTemplateRestrictedMode && layer.id == selectedTextLayerId && !isPlaying && activeTab == FcpWorkspaceTab.TITLES,
                                    currentTimeSecProvider = { currentTimeSec },
                                    isPlaying = isPlaying,
                                    interactive = !isTemplateRestrictedMode,
                                    onSelect = {
                                        if (!isTemplateRestrictedMode) {
                                            selectedTextLayerId = layer.id
                                            activeTab = FcpWorkspaceTab.TITLES
                                            textLayers = textLayers.map {
                                                if (it.id == layer.id) it.copy(isExpanded = true) else it
                                            }
                                        }
                                    },
                                    onTransform = { dxDp, dyDp, zoomChange, rotationDelta ->
                                        textLayers = textLayers.map {
                                            if (it.id == layer.id) {
                                                val newSize = (it.fontSizeSp * zoomChange).coerceIn(8f, 120f)
                                                val newRot = it.rotationDeg + rotationDelta
                                                val snappedRot = if (abs(newRot % 90f) < 4f) {
                                                    round(newRot / 90f) * 90f
                                                } else if (abs(newRot) < 4f) 0f else newRot
                                                val rawX = it.offsetX + dxDp
                                                val rawY = it.offsetY + dyDp
                                                val isMoving = abs(dxDp) > 0.05f || abs(dyDp) > 0.05f
                                                val snapV = isMoving && abs(rawX) < 5f
                                                val snapH = isMoving && abs(rawY) < 5f
                                                if ((snapV && !showSnapCenterV) || (snapH && !showSnapCenterH)) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                showSnapCenterV = snapV || abs(rawX) < 1.2f && isMoving
                                                showSnapCenterH = snapH || abs(rawY) < 1.2f && isMoving
                                                it.copy(
                                                    offsetX = if (snapV) 0f else rawX,
                                                    offsetY = if (snapH) 0f else rawY,
                                                    fontSizeSp = newSize,
                                                    rotationDeg = snappedRot
                                                )
                                            } else it
                                        }
                                    },
                                    onDuplicate = {
                                        saveStateForUndo()
                                        val dup = layer.copy(
                                            id = UUID.randomUUID().toString(),
                                            name = "${layer.name} Copy",
                                            offsetY = layer.offsetY + 20f
                                        )
                                        val idx = textLayers.indexOfFirst { it.id == layer.id }
                                        val mutable = textLayers.toMutableList()
                                        mutable.add(idx + 1, dup)
                                        textLayers = mutable
                                        selectedTextLayerId = dup.id
                                        ToastManager.showToast("Title duplicated")
                                    },
                                    onDelete = {
                                        val targetId = layer.id
                                        pendingFcpDeleteConfirmation = FcpDeletePrompt(
                                            title = "Delete Title?",
                                            message = "Remove this title overlay from your video project?"
                                        ) {
                                            saveStateForUndo()
                                            val remaining = textLayers.filter { it.id != targetId }
                                            textLayers = remaining
                                            selectedTextLayerId = remaining.firstOrNull()?.id ?: ""
                                            ToastManager.showToast("Title removed")
                                        }
                                    }
                                )
                            }
                        }
                    }
                    // Quick center flash overlay indicator (Matches HTML overlay-icon)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = flashOverlayVisible,
                        enter = fadeIn(tween(100)) + scaleIn(tween(140), initialScale = 0.72f),
                        exit = fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 1.12f),
                        modifier = Modifier.align(Alignment.Center).zIndex(50f)
                    ) {
                        flashOverlayIcon?.let { iconType ->
                            FlatPlaybackIcon(
                                type = iconType,
                                modifier = Modifier.size(72.dp),
                                tint = Color.White.copy(alpha = 0.90f)
                            )
                        }
                    }
                    // Minimalist Zoom Slider Bar (No background, clean thin blue line, bevel edge knob with spring effect)
                    val zoomSliderFade by animateFloatAsState(
                        targetValue = if (topScrubbingState.isScrubbing && topScrubbingState.activeId != "PreviewZoom") 0f else 1f,
                        animationSpec = tween(180),
                        label = "fcpZoomSliderFade"
                    )
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showZoomCropSlider && clips.isNotEmpty(),
                        enter = fadeIn(tween(200)),
                        exit = fadeOut(tween(350)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .graphicsLayer { alpha = zoomSliderFade }
                            .padding(start = 20.dp, end = sliderEndPadding, bottom = 12.dp)
                            .zIndex(45f)
                    ) {
                        FcpPreviewZoomSlider(
                            // Uses AppleSlider tactile design
                            value = activeScale.coerceIn(0.5f, 4.0f),
                            onValueChange = { newScale ->
                                currentKeepZoomSliderAlive()
                                val active = activeClip ?: return@FcpPreviewZoomSlider
                                val maxPanX = kotlin.math.max(100f, (newScale - 0.7f).coerceAtLeast(0f) * 600f)
                                val maxPanY = kotlin.math.max(100f, (newScale - 0.7f).coerceAtLeast(0f) * 800f)
                                val newPanX = if (newScale <= 1.02f) 0f else activePanX.coerceIn(-maxPanX, maxPanX)
                                val newPanY = if (newScale <= 1.02f) 0f else activePanY.coerceIn(-maxPanY, maxPanY)
                                clips = clips.map {
                                    if (it.id == active.id) {
                                        applyTransformToClipAtPlayhead(it, activeClipElapsed, newScale, newPanX, newPanY, activeRotation)
                                    } else it
                                }
                            },
                            onValueChangeFinished = {
                                saveStateForUndo()
                                currentKeepZoomSliderAlive()
                            },
                            onInteractingChange = { interacting ->
                                isZoomSliderInteracting = interacting
                                if (interacting) {
                                    showZoomCropSlider = true
                                    zoomSliderHideJob?.cancel()
                                } else {
                                    currentKeepZoomSliderAlive()
                                }
                            },
                            valueRange = 0.5f..4.0f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(26.dp)
                        )
                    }
                    // Live Transform Badge (Bottom-Start) when zoomed/tilted or actively adjusting
                    androidx.compose.animation.AnimatedVisibility(
                        visible = hasCustomTransform && clips.isNotEmpty() && !showZoomCropSlider,
                        enter = fadeIn(tween(160)),
                        exit = fadeOut(tween(200)),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .editorChromeFadeOnScrub()
                            .padding(start = 12.dp, bottom = 10.dp)
                            .zIndex(46f)
                    ) {
                        val normDeg = ((((activeRotation + 180f) % 360f) + 360f) % 360f - 180f).roundToInt()
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.Black.copy(alpha = 0.62f))
                                .border(0.6.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(10.dp))
                                .clickable { currentKeepZoomSliderAlive() }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (normDeg != 0) "${"%.2f".format(activeScale)}x • ${normDeg}°" else "${"%.2f".format(activeScale)}x",
                                color = CapCutColors.CyanAccent,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    // Reset Transform Button anchored to the bottom-right corner of the preview screen
                    androidx.compose.animation.AnimatedVisibility(
                        visible = hasCustomTransform && clips.isNotEmpty(),
                        enter = fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.85f),
                        exit = fadeOut(tween(220)) + scaleOut(tween(220), targetScale = 0.85f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .editorChromeFadeOnScrub()
                            .padding(end = 12.dp, bottom = 10.dp)
                            .zIndex(46f)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.Black.copy(alpha = 0.65f))
                                .border(0.6.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(12.dp))
                                .clickable {
                                    val active = activeClip ?: return@clickable
                                    saveStateForUndo()
                                    val preservedRot = if (isTemplateRestrictedMode) activeRotation else 0f
                                    clips = clips.map {
                                        if (it.id == active.id) applyTransformToClipAtPlayhead(it, activeClipElapsed, 1f, 0f, 0f, preservedRot) else it
                                    }
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    ToastManager.showToast("Transform reset")
                                }
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Lucide.RotateCcw,
                                    contentDescription = "Reset Zoom",
                                    tint = Color.White.copy(alpha = 0.90f),
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "Reset",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    // Press-and-Hold Compare Original Toggle (when clip has any color grade, LUT, or visual effect)
                    val hasAnyGradeOrEffect = activeClip != null && (
                        activeClip.lut != FcpLutPreset.NONE ||
                            activeClip.effect != FcpVisualEffect.NONE ||
                            abs(activeClip.brightness) > 0.05f ||
                            abs(activeClip.exposure) > 0.05f ||
                            abs(activeClip.highlights) > 0.05f ||
                            abs(activeClip.shadows) > 0.05f ||
                            abs(activeClip.contrast - 100f) > 0.05f ||
                            abs(activeClip.saturation - 100f) > 0.05f ||
                            abs(activeClip.temperature) > 0.05f ||
                            abs(activeClip.tint) > 0.05f
                        )
                    if (hasAnyGradeOrEffect) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .editorChromeFadeOnScrub()
                                .padding(top = 10.dp, end = 10.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isComparingOriginal) CapCutColors.CyanAccent else Color.Black.copy(alpha = 0.62f))
                                .border(0.6.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        isComparingOriginal = true
                                        try {
                                            do {
                                                val ev = awaitPointerEvent()
                                            } while (ev.changes.any { it.pressed })
                                        } finally {
                                            isComparingOriginal = false
                                        }
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .zIndex(47f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isComparingOriginal) Lucide.EyeOff else Lucide.Eye,
                                    contentDescription = "Hold to compare original",
                                    tint = if (isComparingOriginal) CapCutColors.OnCyanDark else Color.White,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = if (isComparingOriginal) "ORIGINAL" else "Compare",
                                    color = if (isComparingOriginal) CapCutColors.OnCyanDark else Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    // Empty state indicator if no clips loaded (Apple Video Graphics)
                    if (clips.isEmpty()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AppleVideosIcon(modifier = Modifier.size(72.dp))
                            Text(
                                text = "Select or import a video",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                            PrimaryGradientButton(
                                onClick = { launchMediaPicker() },
                                height = 36.dp
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Lucide.Plus, contentDescription = "Import Media", tint = Color.White, modifier = Modifier.size(15.dp))
                                    Text("Import Media (Videos & Photos)", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
            // ══════════════════════════════════════════════════════════════════
            // 4. CAPCUT PLAYER CONTROL + MULTI-TRACK WORKSPACE + CONTEXTUAL DOCK
            // ══════════════════════════════════════════════════════════════════
            val sharedTimelineState = FcpTimelineState(
                clips = clips,
                timelineSpans = timelineSpans,
                selectedId = selectedId,
                totalDurationSec = totalDurationSec,
                pixelsPerSec = pixelsPerSec,
                isPlaying = isPlaying,
                isUserScrubbing = isUserScrubbing,
                isAutoReplay = isAutoReplay,
                activeTransitionClipId = editingTransitionClipId,
                customAudio = customAudio
            )
            val sharedTimelineActions = FcpTimelineActions(
                onZoomChange = { pixelsPerSec = it.coerceIn(FCP_MIN_PPS, FCP_MAX_PPS) },
                onAudioTrimChange = { s, e ->
                    customAudio?.let { a ->
                        val maxDur = if (a.durationSec > FCP_MIN_AUDIO_TRIM_SEC) a.durationSec else maxOf(totalDurationSec, a.effectiveTrimEndSec, 60f)
                        val ns = s.coerceIn(0f, (maxDur - FCP_MIN_AUDIO_TRIM_SEC).coerceAtLeast(0f))
                        val ne = e.coerceIn(ns + FCP_MIN_AUDIO_TRIM_SEC, maxDur)
                        customAudio = a.copy(trimStartSec = ns, trimEndSec = ne)
                    }
                },
                onAudioTrimCommit = { saveStateForUndo() },
                onTrimAudioToPlayhead = {
                    val a = customAudio
                    if (a != null) {
                        val maxDur = if (a.durationSec > FCP_MIN_AUDIO_TRIM_SEC) a.durationSec else maxOf(totalDurationSec, a.effectiveTrimEndSec, 60f)
                        val targetEnd = (a.trimStartSec + currentTimeSec).coerceIn(a.trimStartSec + FCP_MIN_AUDIO_TRIM_SEC, maxDur)
                        saveStateForUndo()
                        customAudio = a.copy(trimEndSec = targetEnd)
                        SoundManager.playTap(context)
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        ToastManager.showToast("Music trimmed to ${capCutShortTime(targetEnd - a.trimStartSec)}")
                    }
                },
                onAutoReplayToggle = {
                    isAutoReplay = !isAutoReplay
                    SoundManager.playTap(context)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    ToastManager.showToast(if (isAutoReplay) "Auto Replay: ON" else "Auto Replay: OFF")
                },
                onPlayToggle = {
                    if (!isExporting) {
                        SoundManager.playTap(context)
                        togglePlayback()
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                },
                onSelectClip = { clipId ->
                    selectedId = clipId
                    capCutDockMode = CapCutDockMode.CLIP_EDIT
                    val span = timelineSpans.find { it.clip.id == clipId }
                    if (span != null) {
                        seekToGlobalTime(span.timelineStartSec)
                    }
                },
                onDoubleTapClip = { clipId ->
                    selectedId = clipId
                    val span = timelineSpans.find { it.clip.id == clipId }
                    if (span != null) {
                        seekToGlobalTime(span.timelineStartSec)
                    }
                    if (isTemplateRestrictedMode) {
                        activeTab = FcpWorkspaceTab.TIMELINE
                        capCutQuickTool = CapCutQuickTool.TRANSFORM
                        SoundManager.playTap(context)
                        ToastManager.showToast("Zoom & Crop active clip")
                    } else {
                        activeTab = FcpWorkspaceTab.EFFECTS
                        animationEditingClipId = clipId
                        showAnimationQuickSheet = true
                        SoundManager.playTap(context)
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        ToastManager.showToast("Clip Motion: Choose Shake or Animation")
                    }
                },
                onTrimStart = {
                    onScrubStart()
                    saveStateForUndo()
                },
                onTrimLeft = { clipId, deltaSec ->
                    var durDeltaSec = 0f
                    clips = clips.map { c ->
                        if (c.id == clipId) {
                            val adj = TimelineTrimEngine.applyLeftTrim(
                                clip = c,
                                deltaTimelineSec = deltaSec,
                                isPhoto = isClipPhoto(c)
                            )
                            durDeltaSec = adj.timelineDurationDeltaSec
                            c.copy(
                                trimStartSec = adj.trimStartSec,
                                trimEndSec = adj.trimEndSec,
                                durationSec = adj.durationSec,
                                keyframes = adj.keyframes
                            )
                        } else c
                    }
                    val clipIdx = clips.indexOfFirst { it.id == clipId }
                    val prevSec = if (clipIdx > 0) {
                        clips.take(clipIdx).sumOf { it.trimmedDurationSec.toDouble() }.toFloat()
                    } else 0f
                    onScrubSec(prevSec)
                    durDeltaSec
                },
                onTrimRight = { clipId, deltaSec ->
                    clips = clips.map { c ->
                        if (c.id == clipId) {
                            val adj = TimelineTrimEngine.applyRightTrim(
                                clip = c,
                                deltaTimelineSec = deltaSec,
                                isPhoto = isClipPhoto(c)
                            )
                            c.copy(
                                trimStartSec = adj.trimStartSec,
                                trimEndSec = adj.trimEndSec,
                                durationSec = adj.durationSec,
                                keyframes = adj.keyframes
                            )
                        } else c
                    }
                    val clipIdx = clips.indexOfFirst { it.id == clipId }
                    val prevSec = if (clipIdx > 0) {
                        clips.take(clipIdx).sumOf { it.trimmedDurationSec.toDouble() }.toFloat()
                    } else 0f
                    val curDur = clips.find { it.id == clipId }?.trimmedDurationSec ?: 0f
                    onScrubSec((prevSec + curDur - 0.05f).coerceAtLeast(0f))
                },
                onSlipClip = { clipId, deltaSec ->
                    clips = clips.map { c ->
                        if (c.id == clipId) {
                            val isPhoto = isClipPhoto(c)
                            val (nextStart, nextEnd) = TimelineTrimEngine.applyClipSlip(
                                clip = c,
                                deltaMediaSec = deltaSec,
                                isPhoto = isPhoto
                            )
                            c.copy(trimStartSec = nextStart, trimEndSec = nextEnd)
                        } else c
                    }
                    val clipIdx = clips.indexOfFirst { it.id == clipId }
                    val prevSec = if (clipIdx > 0) {
                        clips.take(clipIdx).sumOf { it.trimmedDurationSec.toDouble() }.toFloat()
                    } else 0f
                    onScrubSec(prevSec)
                },
                onReorderClips = { fromIdx, toIdx ->
                    if (fromIdx in clips.indices && toIdx in clips.indices && fromIdx != toIdx) {
                        saveStateForUndo()
                        val mutable = clips.toMutableList()
                        val item = mutable.removeAt(fromIdx)
                        mutable.add(toIdx, item)
                        clips = mutable
                        selectedId = item.id
                        ToastManager.showToast("Clip reordered")
                    }
                },
                onScrubStart = { onScrubStart() },
                onScrubSec = { sec -> onScrubSec(sec) },
                onScrubEnd = { sec -> onScrubEnd(sec) },
                onSplitClip = performSplitClip,
                onDuplicateClip = {
                    val active = selectedClip
                    if (active != null) {
                        saveStateForUndo()
                        val duplicated = active.copy(id = UUID.randomUUID().toString(), name = "${active.name}_copy")
                        val idx = clips.indexOfFirst { it.id == active.id }
                        clips = clips.toMutableList().apply { add(idx + 1, duplicated) }
                        selectedId = duplicated.id
                        ToastManager.showToast("Clip duplicated")
                    }
                },
                onDeleteClip = {
                    if (clips.size > 1) {
                        val targetClipId = selectedId
                        pendingFcpDeleteConfirmation = FcpDeletePrompt(
                            title = "Delete Clip?",
                            message = "Remove the selected clip from the timeline?"
                        ) {
                            if (clips.size > 1) {
                                saveStateForUndo()
                                val deleteIdx = clips.indexOfFirst { it.id == targetClipId }
                                val remaining = clips.filter { it.id != targetClipId }
                                clips = remaining
                                val nextIdx = if (deleteIdx in remaining.indices) deleteIdx else (remaining.size - 1).coerceAtLeast(0)
                                selectedId = remaining.getOrNull(nextIdx)?.id ?: ""
                                val span = timelineSpans.find { it.clip.id == selectedId }
                                if (span != null) {
                                    seekToGlobalTime(span.timelineStartSec)
                                }
                                ToastManager.showToast("Clip removed")
                            }
                        }
                    } else {
                        ToastManager.showToast("Cannot delete the only clip")
                    }
                },
                onAddClip = { launchMediaPicker() },
                onStepFrame = { forward ->
                    val stepSec = 1f / 30f
                    val nextSec = (currentTimeSec + (if (forward) stepSec else -stepSec)).coerceIn(0f, totalDurationSec)
                    seekToGlobalTime(nextSec)
                    SoundManager.playScrub(context, force = true)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                },
                onEditTransition = { clipId ->
                    SoundManager.playTap(context)
                    val span = timelineSpans.find { it.clip.id == clipId }
                    if (span != null) {
                        seekToGlobalTime(span.timelineEndSec, autoPlay = false)
                    }
                    editingTransitionClipId = clipId
                },
                onOpenAudioTab = {
                    capCutQuickTool = CapCutQuickTool.NONE
                    activeTab = FcpWorkspaceTab.AUDIO
                }
            )

            val screenHeightDp = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp
            val workspaceZoneHeight by animateDpAsState(
                targetValue = when {
                    activeTab != FcpWorkspaceTab.TIMELINE -> (screenHeightDp * 0.44f).coerceIn(270.dp, 380.dp)
                    capCutQuickTool != CapCutQuickTool.NONE -> (screenHeightDp * 0.22f).coerceIn(160.dp, 190.dp)
                    else -> (screenHeightDp * 0.27f).coerceIn(184.dp, 224.dp)
                },
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
                label = "capCutWorkspaceHeight"
            )
            val drawerScrubbingState = com.chroma.studio.ui.components.LocalSliderScrubbingState.current
            val drawerChromeAlpha by animateFloatAsState(
                targetValue = if (drawerScrubbingState.isScrubbing) 0f else 1f,
                animationSpec = tween(180),
                label = "drawerChromeAlpha"
            )

            if (isFullscreenPreview) {
                CapCutFullscreenTransportBar(
                    currentTimeSecProvider = { currentTimeSec },
                    totalDurationSec = totalDurationSec,
                    isPlaying = isPlaying,
                    onPlayToggle = sharedTimelineActions.onPlayToggle,
                    onScrubStart = sharedTimelineActions.onScrubStart,
                    onScrubSec = sharedTimelineActions.onScrubSec,
                    onScrubEnd = sharedTimelineActions.onScrubEnd,
                    onExitFullscreen = { isFullscreenPreview = false },
                    modifier = Modifier.navigationBarsPadding()
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CapCutColors.DockBg)
                        .navigationBarsPadding()
                ) {
                    val activeSpanForKf = timelineSpans.firstOrNull { currentTimeSec >= it.timelineStartSec && currentTimeSec <= it.timelineEndSec + 0.001f }
                        ?: timelineSpans.firstOrNull { it.clip.id == selectedId }
                        ?: timelineSpans.firstOrNull()
                    val activeClipForKf = activeSpanForKf?.clip ?: selectedClip
                    val activeClipElapsedForKf = if (activeSpanForKf != null) {
                        (currentTimeSec - activeSpanForKf.timelineStartSec).coerceIn(0f, activeSpanForKf.durationSec)
                    } else 0f
                    val hasKeyframeAtPlayhead = activeClipForKf?.keyframes?.any {
                        abs(it.timeOffsetSec - activeClipElapsedForKf) < FCP_KEYFRAME_SNAP_SEC
                    } == true
                    val prevKeyframe = activeClipForKf?.keyframes
                        ?.filter { it.timeOffsetSec < activeClipElapsedForKf - FCP_KEYFRAME_SNAP_SEC }
                        ?.maxByOrNull { it.timeOffsetSec }
                    val nextKeyframe = activeClipForKf?.keyframes
                        ?.filter { it.timeOffsetSec > activeClipElapsedForKf + FCP_KEYFRAME_SNAP_SEC }
                        ?.minByOrNull { it.timeOffsetSec }

                    // 4a. CapCut Player Control Bar (00:02 / 00:15, Center Play, Keyframe Stepper/Undo/Redo/Fullscreen)
                    Box(modifier = Modifier.graphicsLayer { alpha = drawerChromeAlpha }) {
                        CapCutPlayerControlBar(
                            currentTimeSecProvider = { currentTimeSec },
                            totalDurationSec = totalDurationSec,
                            isPlaying = isPlaying,
                            isAutoReplay = isAutoReplay,
                            undoEmpty = undoStack.isEmpty(),
                            redoEmpty = redoStack.isEmpty(),
                            isFullscreen = isFullscreenPreview,
                            canAddKeyframe = activeClipForKf != null,
                            hasKeyframeAtPlayhead = hasKeyframeAtPlayhead,
                            keyframeCount = activeClipForKf?.keyframes?.size ?: 0,
                            hasPrevKeyframe = prevKeyframe != null,
                            hasNextKeyframe = nextKeyframe != null,
                            onPrevKeyframe = {
                                val span = activeSpanForKf ?: return@CapCutPlayerControlBar
                                val kf = prevKeyframe ?: return@CapCutPlayerControlBar
                                seekToGlobalTime((span.timelineStartSec + kf.timeOffsetSec).coerceIn(0f, totalDurationSec), autoPlay = false)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            onNextKeyframe = {
                                val span = activeSpanForKf ?: return@CapCutPlayerControlBar
                                val kf = nextKeyframe ?: return@CapCutPlayerControlBar
                                seekToGlobalTime((span.timelineStartSec + kf.timeOffsetSec).coerceIn(0f, totalDurationSec), autoPlay = false)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            onStepFrame = sharedTimelineActions.onStepFrame,
                            onPlayToggle = sharedTimelineActions.onPlayToggle,
                            onAutoReplayToggle = sharedTimelineActions.onAutoReplayToggle,
                            onToggleKeyframe = {
                                val target = activeClipForKf ?: return@CapCutPlayerControlBar
                                saveStateForUndo()
                                val (updatedClip, added) = toggleClipKeyframeAt(target, activeClipElapsedForKf)
                                clips = clips.map { if (it.id == target.id) updatedClip else it }
                                SoundManager.playTap(context)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                ToastManager.showToast(if (added) "Keyframe added at ${capCutShortTime(activeClipElapsedForKf)}" else "Keyframe removed")
                            },
                            onUndo = {
                                SoundManager.playTap(context)
                                undo()
                            },
                            onRedo = {
                                SoundManager.playTap(context)
                                redo()
                            },
                            onToggleFullscreen = {
                                SoundManager.playTap(context)
                                isFullscreenPreview = !isFullscreenPreview
                            }
                        )
                    }

                    // 4b. Multi-Track Timeline OR Expanded Studio Tool Panel
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(workspaceZoneHeight)
                            .background(CapCutColors.DockBg)
                    ) {
                        if (activeTab == FcpWorkspaceTab.TIMELINE) {
                            CapCutMultiTrackTimeline(
                                state = sharedTimelineState,
                                actions = sharedTimelineActions,
                                textLayers = textLayers,
                                selectedTextLayerId = selectedTextLayerId,
                                selectedClip = selectedClip,
                                isClipEditMode = capCutDockMode == CapCutDockMode.CLIP_EDIT,
                                isTemplateRestricted = isTemplateRestrictedMode,
                                isOriginalMuted = isOriginalAudioMuted,
                                coverBitmap = activeClipPreviewBitmap ?: blurBackgroundBitmap ?: selectedClip?.let { FcpThumbnailMemoryCache.get("${it.uri}_0") },
                                currentTimeSecProvider = { currentTimeSec },
                                onToggleMuteOriginal = toggleMuteOriginalClip,
                                onOpenCoverOrCanvas = {
                                    capCutQuickTool = CapCutQuickTool.NONE
                                    activeTab = FcpWorkspaceTab.CANVAS
                                },
                                onExtractAudio = {
                                    videoExtractPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                },
                                onOpenTextTab = { layerId ->
                                    if (layerId != null) selectedTextLayerId = layerId
                                    capCutQuickTool = CapCutQuickTool.NONE
                                    activeTab = FcpWorkspaceTab.TITLES
                                },
                                onTextTrimStart = { saveStateForUndo() },
                                onUpdateTextLayer = { updatedLayer ->
                                    selectedTextLayerId = updatedLayer.id
                                    textLayers = textLayers.map { if (it.id == updatedLayer.id) updatedLayer else it }
                                },
                                onOpenEffectsTab = {
                                    capCutQuickTool = CapCutQuickTool.NONE
                                    activeTab = FcpWorkspaceTab.EFFECTS
                                },
                                onOpenColorTab = {
                                    capCutQuickTool = CapCutQuickTool.NONE
                                    colorFocusSection = FcpColorFocusSection.FILTERS
                                    activeTab = FcpWorkspaceTab.COLOR
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Box(modifier = Modifier.graphicsLayer { alpha = drawerChromeAlpha }) {
                                    CapCutToolPanelHeader(
                                        activeTab = activeTab,
                                        isTemplateRestricted = isTemplateRestrictedMode,
                                        onSwitchTab = { activeTab = it },
                                        onCloseToTimeline = { activeTab = FcpWorkspaceTab.TIMELINE }
                                    )
                                }
                                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                                    when (activeTab) {
                                        FcpWorkspaceTab.TIMELINE -> Unit
                            FcpWorkspaceTab.CANVAS -> {
                                CanvasTabContent(
                                    background = canvasBackground,
                                    onBackgroundChange = { canvasBackground = it },
                                    aspectRatio = aspectRatio,
                                    onSelectAspect = { mode ->
                                        aspectRatio = mode
                                        ToastManager.showToast(mode.label)
                                    },
                                    onPickImage = { bgImagePicker.launch("image/*") },
                                    blurBitmap = activeClipPreviewBitmap ?: blurBackgroundBitmap ?: selectedClip?.let { FcpThumbnailMemoryCache.get("${it.uri}_0") },
                                    isDarkMode = colors.isDark,
                                    selectedClip = selectedClip,
                                    onToggleMirror = {
                                        selectedClip?.let { cur ->
                                            saveStateForUndo()
                                            clips = clips.map { if (it.id == cur.id) it.copy(isMirrored = !it.isMirrored) else it }
                                            ToastManager.showToast(if (!cur.isMirrored) "Horizontal Mirror: ON" else "Mirror: OFF")
                                        }
                                    },
                                    onRotate90 = {
                                        selectedClip?.let { cur ->
                                            saveStateForUndo()
                                            val nextAngle = ((cur.rotationAngle + 90f) % 360f)
                                            clips = clips.map { if (it.id == cur.id) it.copy(rotationAngle = nextAngle) else it }
                                            ToastManager.showToast("Rotated to ${nextAngle.toInt()}°")
                                        }
                                    },
                                    onResetTransform = {
                                        selectedClip?.let { cur ->
                                            saveStateForUndo()
                                            clips = clips.map { if (it.id == cur.id) it.copy(scale = 1f, panX = 0f, panY = 0f, isMirrored = false, rotationAngle = 0f) else it }
                                            ToastManager.showToast("Transform reset")
                                        }
                                    }
                                )
                            }
                            FcpWorkspaceTab.COLOR -> {
                                val selectedSlotIdx = selectedClip?.let { sel -> clips.indexOfFirst { it.id == sel.id } } ?: -1
                                val defaultSlotSpec = if (isTemplateRestrictedMode && selectedSlotIdx >= 0) {
                                    activeRestrictedTemplateHandoff?.document?.slots?.getOrNull(selectedSlotIdx)
                                } else null
                                ColorTabContent(
                                    selectedClip = selectedClip,
                                    previewBitmap = activeClipPreviewBitmap ?: blurBackgroundBitmap ?: selectedClip?.let { FcpThumbnailMemoryCache.get("${it.uri}_0") },
                                    focusSection = colorFocusSection,
                                    allowFiltersTab = !isTemplateRestrictedMode,
                                    defaultSlotSpec = defaultSlotSpec,
                                    onUpdateClip = { updated ->
                                        clips = clips.map { if (it.id == updated.id) updated else it }
                                    },
                                    onCommitClipChange = {
                                        saveStateForUndo()
                                    },
                                    onApplyToAllClips = {
                                        selectedClip?.let { current ->
                                            saveStateForUndo()
                                            clips = clips.map {
                                                it.copy(
                                                    brightness = current.brightness,
                                                    exposure = current.exposure,
                                                    highlights = current.highlights,
                                                    shadows = current.shadows,
                                                    contrast = current.contrast,
                                                    saturation = current.saturation,
                                                    temperature = current.temperature,
                                                    tint = current.tint,
                                                    lut = if (isTemplateRestrictedMode) it.lut else current.lut,
                                                    vignette = current.vignette,
                                                    sharpen = current.sharpen
                                                )
                                            }
                                            ToastManager.showToast("Color grade synced to all ${clips.size} clips")
                                        }
                                    }
                                )
                            }
                            FcpWorkspaceTab.AUDIO -> {
                                AudioTabContent(
                                    gainDb = dialogueGainDb,
                                    onGainChange = { dialogueGainDb = it },
                                    voiceIsolation = voiceIsolation,
                                    onVoiceIsolationChange = { voiceIsolation = it },
                                    customAudio = customAudio,
                                    onAddAudioFile = {
                                        showDeviceMusicModal = true
                                    },
                                    onPickDeviceAudio = {
                                        showLocalDeviceMusicPicker = true
                                    },
                                    onExtractAudioFromVideo = {
                                        videoExtractPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                    },
                                    onAudioVolumeChange = { newVol ->
                                        customAudio = customAudio?.copy(volume = newVol)
                                    },
                                    onFadeInChange = { newFadeIn ->
                                        customAudio = customAudio?.copy(fadeInSec = newFadeIn)
                                    },
                                    onFadeOutChange = { newFadeOut ->
                                        customAudio = customAudio?.copy(fadeOutSec = newFadeOut)
                                    },
                                    onMuteOriginalVideoChange = { mute ->
                                        customAudio = customAudio?.copy(muteOriginalVideo = mute)
                                        ToastManager.showToast(if (mute) "Original audio muted (replaced)" else "Original audio unmuted (mixed)")
                                    },
                                    onLoopAudioChange = { loop ->
                                        customAudio = customAudio?.copy(loopAudio = loop)
                                    },
                                    onRemoveCustomAudio = {
                                        pendingFcpDeleteConfirmation = FcpDeletePrompt(
                                            title = "Remove Soundtrack?",
                                            message = "Remove the custom soundtrack from this video project?",
                                            confirmText = "Remove"
                                        ) {
                                            saveStateForUndo()
                                            customAudio = null
                                            ToastManager.showToast("Custom audio removed")
                                        }
                                    },
                                    onSelectCustomAudio = { newAudio ->
                                        saveStateForUndo()
                                        customAudio = newAudio
                                    },
                                    isPlaying = isPlaying,
                                    currentTimeSecProvider = { currentTimeSec },
                                    isAudioPreviewing = isAudioPreviewing,
                                    audioPreviewPosSec = audioPreviewPosSec,
                                    onToggleAudioPreview = {
                                        if (isAudioPreviewing) stopAudioPreview() else startAudioPreview()
                                    },
                                    onSeekAudioPreview = { rel -> seekAudioPreview(rel) },
                                    onAudioTrimChange = { st, en ->
                                        customAudio?.let { a ->
                                            val maxDur = if (a.durationSec > FCP_MIN_AUDIO_TRIM_SEC) a.durationSec else maxOf(totalDurationSec, a.effectiveTrimEndSec, 60f)
                                            val ns = st.coerceIn(0f, (maxDur - FCP_MIN_AUDIO_TRIM_SEC).coerceAtLeast(0f))
                                            val ne = en.coerceIn(ns + FCP_MIN_AUDIO_TRIM_SEC, maxDur)
                                            customAudio = a.copy(trimStartSec = ns, trimEndSec = ne)
                                            // keep previewer inside the new window
                                            if (audioPreviewPosSec > ne - ns) audioPreviewPosSec = ne - ns
                                        }
                                    },
                                    onAudioTrimStart = { saveStateForUndo() },
                                    onAutoDuckingChange = { duck ->
                                        customAudio = customAudio?.copy(autoDucking = duck)
                                        ToastManager.showToast(if (duck) "Auto-Ducking: BGM will duck during speech" else "Auto-Ducking turned off")
                                    }
                                )
                            }
                            FcpWorkspaceTab.EFFECTS -> {
                                EffectsTabContent(
                                    selectedAnimation = selectedClip?.animationEffect ?: FcpClipAnimation.NONE,
                                    onSelectAnimation = { newAnim ->
                                        selectedClip?.let { cur ->
                                            saveStateForUndo()
                                            clips = clips.map { if (it.id == cur.id) it.copy(animationEffect = newAnim) else it }
                                        }
                                    },
                                    animationIntensity = selectedClip?.animationIntensity ?: 0.8f,
                                    onAnimationIntensityChange = { newInt ->
                                        selectedClip?.let { cur ->
                                            clips = clips.map { if (it.id == cur.id) it.copy(animationIntensity = newInt) else it }
                                        }
                                    },
                                    selectedEffect = selectedClip?.effect ?: FcpVisualEffect.NONE,
                                    onSelectEffect = { newEff ->
                                        selectedClip?.let { cur ->
                                            saveStateForUndo()
                                            clips = clips.map { if (it.id == cur.id) it.copy(effect = newEff) else it }
                                        }
                                    },
                                    effectIntensity = selectedClip?.effectIntensity ?: 0.8f,
                                    onIntensityChange = { newInt ->
                                        selectedClip?.let { cur ->
                                            clips = clips.map { if (it.id == cur.id) it.copy(effectIntensity = newInt) else it }
                                        }
                                    },
                                    aiMaskEnabled = aiMaskEnabled,
                                    onAiMaskToggle = { aiMaskEnabled = it },
                                    bokehAperture = bokehAperture,
                                    onBokehChange = { bokehAperture = it },
                                    speed = selectedClip?.speed ?: 1f,
                                    onSpeedChange = { newSpeed ->
                                        selectedClip?.let { cur ->
                                            saveStateForUndo()
                                            clips = clips.map { if (it.id == cur.id) it.copy(speed = newSpeed) else it }
                                        }
                                    },
                                    previewBitmap = activeClipPreviewBitmap ?: blurBackgroundBitmap ?: selectedClip?.let { FcpThumbnailMemoryCache.get("${it.uri}_0") }
                                )
                            }
                            FcpWorkspaceTab.TITLES -> {
                                TitlesTabContent(
                                    textLayers = textLayers,
                                    selectedLayerId = selectedTextLayerId,
                                    totalDurationSec = totalDurationSec,
                                    onSelectLayer = { selectedTextLayerId = it },
                                    onUpdateLayer = { updated ->
                                        textLayers = textLayers.map { if (it.id == updated.id) updated else it }
                                    },
                                    onAddLayer = { presetChoice ->
                                        saveStateForUndo()
                                        val chosenPreset = presetChoice ?: FcpTitlePresetType.SCRIPT_HEADLINE
                                        val newLayer = createFcpTextLayer(chosenPreset, textLayers.size)
                                        textLayers = textLayers + newLayer
                                        selectedTextLayerId = newLayer.id
                                        ToastManager.showToast("Title layer added")
                                    },
                                    onDeleteLayer = { idToDelete ->
                                        pendingFcpDeleteConfirmation = FcpDeletePrompt(
                                            title = "Delete Title Layer?",
                                            message = "Remove this title layer from your video project?"
                                        ) {
                                            saveStateForUndo()
                                            val remaining = textLayers.filter { it.id != idToDelete }
                                            textLayers = remaining
                                            selectedTextLayerId = remaining.firstOrNull()?.id ?: ""
                                            ToastManager.showToast("Title layer deleted")
                                        }
                                    },
                                    onDuplicateLayer = { idToDuplicate ->
                                        val src = textLayers.find { it.id == idToDuplicate }
                                        if (src != null) {
                                            saveStateForUndo()
                                            val dup = src.copy(
                                                id = UUID.randomUUID().toString(),
                                                name = "${src.name} Copy",
                                                offsetY = src.offsetY + 20f,
                                                isExpanded = true
                                            )
                                            val idx = textLayers.indexOfFirst { it.id == src.id }
                                            val mutable = textLayers.toMutableList()
                                            mutable.add(idx + 1, dup)
                                            textLayers = mutable
                                            selectedTextLayerId = dup.id
                                            ToastManager.showToast("Title layer duplicated")
                                        }
                                    },
                                    onMoveLayer = { fromIdx, toIdx ->
                                        if (fromIdx in textLayers.indices && toIdx in textLayers.indices && fromIdx != toIdx) {
                                            saveStateForUndo()
                                            val mutable = textLayers.toMutableList()
                                            val item = mutable.removeAt(fromIdx)
                                            mutable.add(toIdx, item)
                                            textLayers = mutable
                                            selectedTextLayerId = item.id
                                            ToastManager.showToast("Layer reordered")
                                        }
                                    },
                                    onAddCustomLayer = { customLayer ->
                                        saveStateForUndo()
                                        textLayers = textLayers + customLayer
                                        selectedTextLayerId = customLayer.id
                                    }
                                )
                            }
                                    }
                                }
                            }
                        }
                    }

                    // 4c. CapCut Inline Quick-Adjust Bar (Speed / Volume / Transform / AI Cutout)
                    val quickTransformSpan = timelineSpans.firstOrNull { currentTimeSec >= it.timelineStartSec && currentTimeSec <= it.timelineEndSec + 0.001f }
                        ?: timelineSpans.firstOrNull { it.clip.id == selectedClip?.id }
                    val quickTransformTarget = quickTransformSpan?.clip ?: selectedClip
                    val quickTransformElapsed = if (quickTransformSpan != null && quickTransformTarget?.id == quickTransformSpan.clip.id) {
                        (currentTimeSec - quickTransformSpan.timelineStartSec).coerceIn(0f, quickTransformSpan.durationSec)
                    } else 0f
                    val quickTransformEval = evaluateClipTransformAt(quickTransformTarget, quickTransformElapsed)
                    val quickKfs = quickTransformTarget?.keyframes?.sortedBy { it.timeOffsetSec }.orEmpty()
                    val quickSegStart = quickKfs.lastOrNull { it.timeOffsetSec <= quickTransformElapsed }
                    val quickSegEnd = quickKfs.firstOrNull { it.timeOffsetSec > quickTransformElapsed }
                    val quickSegProgress = if (quickSegStart != null && quickSegEnd != null && quickSegEnd.timeOffsetSec > quickSegStart.timeOffsetSec) {
                        ((quickTransformElapsed - quickSegStart.timeOffsetSec) / (quickSegEnd.timeOffsetSec - quickSegStart.timeOffsetSec)).coerceIn(0f, 1f)
                    } else null
                    val quickKfUiState = CapCutKeyframeUiState(
                        clipDurationSec = quickTransformTarget?.trimmedDurationSec ?: 0f,
                        clipElapsedSec = quickTransformElapsed,
                        keyframes = quickKfs,
                        evaluatedTransform = quickTransformEval,
                        hasKeyframeAtPlayhead = quickKfs.any { abs(it.timeOffsetSec - quickTransformElapsed) < FCP_KEYFRAME_SNAP_SEC },
                        hasPrevKeyframe = quickKfs.any { it.timeOffsetSec < quickTransformElapsed - FCP_KEYFRAME_SNAP_SEC },
                        hasNextKeyframe = quickKfs.any { it.timeOffsetSec > quickTransformElapsed + FCP_KEYFRAME_SNAP_SEC },
                        activeSegmentProgress = quickSegProgress,
                        activeEasing = quickSegStart?.easing ?: quickTransformEval.easing,
                        onPrevKeyframe = {
                            val span = quickTransformSpan ?: return@CapCutKeyframeUiState
                            val kf = quickKfs.filter { it.timeOffsetSec < quickTransformElapsed - FCP_KEYFRAME_SNAP_SEC }.maxByOrNull { it.timeOffsetSec } ?: return@CapCutKeyframeUiState
                            seekToGlobalTime((span.timelineStartSec + kf.timeOffsetSec).coerceIn(0f, totalDurationSec), autoPlay = false)
                        },
                        onNextKeyframe = {
                            val span = quickTransformSpan ?: return@CapCutKeyframeUiState
                            val kf = quickKfs.filter { it.timeOffsetSec > quickTransformElapsed + FCP_KEYFRAME_SNAP_SEC }.minByOrNull { it.timeOffsetSec } ?: return@CapCutKeyframeUiState
                            seekToGlobalTime((span.timelineStartSec + kf.timeOffsetSec).coerceIn(0f, totalDurationSec), autoPlay = false)
                        },
                        onToggleKeyframe = {
                            val cur = quickTransformTarget ?: return@CapCutKeyframeUiState
                            saveStateForUndo()
                            val (updatedClip, added) = toggleClipKeyframeAt(cur, quickTransformElapsed)
                            clips = clips.map { if (it.id == cur.id) updatedClip else it }
                            ToastManager.showToast(if (added) "Keyframe added at ${capCutShortTime(quickTransformElapsed)}" else "Keyframe removed")
                        },
                        onSelectEasing = { newEasing ->
                            val cur = quickTransformTarget ?: return@CapCutKeyframeUiState
                            saveStateForUndo()
                            val updatedClip = updateClipKeyframeEasingAt(cur, quickTransformElapsed, newEasing)
                            clips = clips.map { if (it.id == cur.id) updatedClip else it }
                            ToastManager.showToast("Curve: ${newEasing.label}")
                        },
                        onApplyPreset = { preset ->
                            val cur = quickTransformTarget ?: return@CapCutKeyframeUiState
                            saveStateForUndo()
                            val updatedClip = applyKeyframePresetToClip(cur, preset)
                            clips = clips.map { if (it.id == cur.id) updatedClip else it }
                            ToastManager.showToast("${preset.label} keyframes applied")
                        },
                        onClearAllKeyframes = {
                            val cur = quickTransformTarget ?: return@CapCutKeyframeUiState
                            saveStateForUndo()
                            clips = clips.map { if (it.id == cur.id) it.copy(keyframes = emptyList()) else it }
                            ToastManager.showToast("All keyframes cleared")
                        }
                    )
                    CapCutQuickAdjustBar(
                        quickTool = capCutQuickTool,
                        selectedClip = selectedClip,
                        activeScale = quickTransformEval.scale,
                        activeRotation = quickTransformEval.rotationAngle,
                        keyframeState = quickKfUiState,
                        dialogueGainDb = dialogueGainDb,
                        customAudio = customAudio,
                        isOriginalMuted = isOriginalAudioMuted,
                        aiMaskEnabled = aiMaskEnabled,
                        bokehAperture = bokehAperture,
                        isTemplateRestricted = isTemplateRestrictedMode,
                        onSpeedChange = { newSpeed ->
                            selectedClip?.let { cur ->
                                clips = clips.map { if (it.id == cur.id) it.copy(speed = newSpeed) else it }
                            }
                        },
                        onTransformScaleChange = { newScale ->
                            quickTransformTarget?.let { cur ->
                                val maxPanX = kotlin.math.max(100f, (newScale - 0.7f).coerceAtLeast(0f) * 600f)
                                val maxPanY = kotlin.math.max(100f, (newScale - 0.7f).coerceAtLeast(0f) * 800f)
                                val clampedPanX = if (newScale <= 1.02f) 0f else quickTransformEval.panX.coerceIn(-maxPanX, maxPanX)
                                val clampedPanY = if (newScale <= 1.02f) 0f else quickTransformEval.panY.coerceIn(-maxPanY, maxPanY)
                                clips = clips.map {
                                    if (it.id == cur.id) applyTransformToClipAtPlayhead(it, quickTransformElapsed, newScale, clampedPanX, clampedPanY, quickTransformEval.rotationAngle) else it
                                }
                            }
                        },
                        onTransformRotationChange = { newRot ->
                            quickTransformTarget?.let { cur ->
                                clips = clips.map {
                                    if (it.id == cur.id) applyTransformToClipAtPlayhead(it, quickTransformElapsed, quickTransformEval.scale, quickTransformEval.panX, quickTransformEval.panY, newRot) else it
                                }
                            }
                        },
                        onTransformPreset = { presetScale, presetRot ->
                            quickTransformTarget?.let { cur ->
                                saveStateForUndo()
                                val nextPanX = if (presetScale <= 1.02f && presetRot == 0f) 0f else quickTransformEval.panX
                                val nextPanY = if (presetScale <= 1.02f && presetRot == 0f) 0f else quickTransformEval.panY
                                clips = clips.map {
                                    if (it.id == cur.id) applyTransformToClipAtPlayhead(it, quickTransformElapsed, presetScale, nextPanX, nextPanY, presetRot) else it
                                }
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        onOpenKeyframeStudio = { capCutQuickTool = CapCutQuickTool.KEYFRAME },
                        onDialogueGainChange = { dialogueGainDb = it },
                        onAudioVolumeChange = { newVol ->
                            customAudio = customAudio?.copy(volume = newVol)
                        },
                        onToggleMuteOriginal = toggleMuteOriginalClip,
                        onAiMaskToggle = { aiMaskEnabled = it },
                        onBokehChange = { bokehAperture = it },
                        onOpenFullAudioStudio = {
                            capCutQuickTool = CapCutQuickTool.NONE
                            activeTab = FcpWorkspaceTab.AUDIO
                        },
                        onOpenFullEffectsStudio = {
                            capCutQuickTool = CapCutQuickTool.NONE
                            activeTab = FcpWorkspaceTab.EFFECTS
                        },
                        onSlipToStartSec = { nextStartSec ->
                            selectedClip?.let { cur ->
                                if (!isClipPhoto(context, cur)) {
                                    val (ns, ne) = TimelineTrimEngine.applyClipSlip(
                                        clip = cur,
                                        deltaMediaSec = nextStartSec - cur.trimStartSec,
                                        isPhoto = false
                                    )
                                    clips = clips.map {
                                        if (it.id == cur.id) it.copy(trimStartSec = ns, trimEndSec = ne) else it
                                    }
                                    val span = timelineSpans.find { it.clip.id == cur.id }
                                    if (span != null) {
                                        seekToGlobalTime(span.timelineStartSec, autoPlay = false)
                                    }
                                }
                            }
                        },
                        onDone = { capCutQuickTool = CapCutQuickTool.NONE }
                    )

                    // 4d. CapCut Contextual Bottom Dock (shown only in timeline mode to avoid double toolbars)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = activeTab == FcpWorkspaceTab.TIMELINE && capCutQuickTool == CapCutQuickTool.NONE,
                        enter = fadeIn(tween(150)) + expandVertically(tween(180)),
                        exit = fadeOut(tween(120)) + shrinkVertically(tween(160))
                    ) {
                        Box(modifier = Modifier.graphicsLayer { alpha = drawerChromeAlpha }) {
                            CapCutContextualBottomDock(
                            dockMode = capCutDockMode,
                            activeQuickTool = capCutQuickTool,
                            hasMultipleClips = clips.size > 1,
                            isMirrored = selectedClip?.isMirrored == true,
                            isTemplateRestricted = isTemplateRestrictedMode,
                            onBackToRoot = {
                                capCutQuickTool = CapCutQuickTool.NONE
                                capCutDockMode = CapCutDockMode.ROOT
                            },
                            onEnterEditDock = {
                                if (selectedId == null && clips.isNotEmpty()) {
                                    selectedId = clips.first().id
                                }
                                activeTab = FcpWorkspaceTab.TIMELINE
                                capCutDockMode = CapCutDockMode.CLIP_EDIT
                            },
                            onOpenTab = { tab ->
                                capCutQuickTool = CapCutQuickTool.NONE
                                if (tab == FcpWorkspaceTab.COLOR) {
                                    colorFocusSection = FcpColorFocusSection.ADJUSTMENTS
                                }
                                activeTab = tab
                            },
                            onOpenColorFilters = {
                                capCutQuickTool = CapCutQuickTool.NONE
                                colorFocusSection = FcpColorFocusSection.FILTERS
                                activeTab = FcpWorkspaceTab.COLOR
                            },
                            onOpenColorAdjust = {
                                capCutQuickTool = CapCutQuickTool.NONE
                                colorFocusSection = FcpColorFocusSection.ADJUSTMENTS
                                activeTab = FcpWorkspaceTab.COLOR
                            },
                            onAddOverlayOrMedia = { launchMediaPicker() },
                            onSplitClip = sharedTimelineActions.onSplitClip,
                            onFreezeFrame = {
                                val freezeSpan = timelineSpans.firstOrNull {
                                    currentTimeSec >= it.timelineStartSec && currentTimeSec <= it.timelineEndSec
                                } ?: timelineSpans.firstOrNull { it.clip.id == selectedId }
                                if (freezeSpan != null) {
                                    val srcClip = freezeSpan.clip
                                    val mediaSec = getMediaTimeForGlobal(freezeSpan, currentTimeSec)
                                    scope.launch {
                                        val freezeUri: Uri? = withContext(Dispatchers.IO) {
                                            if (isClipPhoto(context, srcClip)) {
                                                srcClip.uri
                                            } else {
                                                val mmr = MediaMetadataRetriever()
                                                var capturedBmp: Bitmap? = null
                                                try {
                                                    try {
                                                        mmr.setDataSource(context, srcClip.uri)
                                                    } catch (_: Throwable) {
                                                        context.contentResolver.openFileDescriptor(srcClip.uri, "r")?.use { pfd ->
                                                            mmr.setDataSource(pfd.fileDescriptor)
                                                        }
                                                    }
                                                    val frameUs = (mediaSec * 1_000_000L).toLong().coerceAtLeast(0L)
                                                    val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                                                        mmr.getScaledFrameAtTime(frameUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 1440, 1440)
                                                            ?: mmr.getScaledFrameAtTime(frameUs, MediaMetadataRetriever.OPTION_CLOSEST, 1440, 1440)
                                                    } else {
                                                        mmr.getFrameAtTime(frameUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                                                            ?: mmr.getFrameAtTime(frameUs)
                                                    }
                                                    capturedBmp = bmp
                                                    if (bmp != null) {
                                                        val dir = File(context.cacheDir, "freeze_frames").apply { mkdirs() }
                                                        val file = File(dir, "freeze_${UUID.randomUUID()}.png")
                                                        file.outputStream().use { out ->
                                                            bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
                                                        }
                                                        Uri.fromFile(file)
                                                    } else null
                                                } catch (_: Throwable) {
                                                    null
                                                } finally {
                                                    try { capturedBmp?.recycle() } catch (_: Throwable) {}
                                                    try { mmr.release() } catch (_: Throwable) {}
                                                }
                                            }
                                        }
                                        if (freezeUri != null) {
                                            saveStateForUndo()
                                            val freezeClip = FcpClip(
                                                uri = freezeUri,
                                                name = "Freeze",
                                                durationSec = 3.0f,
                                                trimStartSec = 0f,
                                                trimEndSec = 3.0f,
                                                brightness = srcClip.brightness,
                                                exposure = srcClip.exposure,
                                                highlights = srcClip.highlights,
                                                shadows = srcClip.shadows,
                                                contrast = srcClip.contrast,
                                                saturation = srcClip.saturation,
                                                temperature = srcClip.temperature,
                                                tint = srcClip.tint,
                                                lut = srcClip.lut,
                                                isMirrored = srcClip.isMirrored,
                                                rotationAngle = srcClip.rotationAngle,
                                                scale = srcClip.scale,
                                                panX = srcClip.panX,
                                                panY = srcClip.panY,
                                                isDurationLoaded = true
                                            )
                                            val idx = clips.indexOfFirst { it.id == srcClip.id }
                                            if (idx >= 0) {
                                                val canSplit = (currentTimeSec >= freezeSpan.timelineStartSec + 0.1f) &&
                                                    (currentTimeSec <= freezeSpan.timelineEndSec - 0.1f)
                                                val mutable = clips.toMutableList()
                                                if (canSplit) {
                                                    val splitElapsed = ((mediaSec - srcClip.trimStartSec) / srcClip.speed.coerceAtLeast(0.1f)).coerceIn(0f, srcClip.trimmedDurationSec)
                                                    val (firstKfs, secondKfs) = splitClipKeyframes(srcClip, splitElapsed)
                                                    val firstHalf = srcClip.copy(trimEndSec = mediaSec, transitionToNext = FcpTransitionType.NONE, keyframes = firstKfs)
                                                    val secondHalf = srcClip.copy(id = UUID.randomUUID().toString(), name = "${srcClip.name}_b", trimStartSec = mediaSec, keyframes = secondKfs)
                                                    mutable[idx] = firstHalf
                                                    mutable.add(idx + 1, freezeClip)
                                                    mutable.add(idx + 2, secondHalf)
                                                } else {
                                                    mutable.add(idx + 1, freezeClip)
                                                }
                                                clips = mutable
                                                selectedId = freezeClip.id
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                ToastManager.showToast("Freeze frame inserted (3.0s)")
                                            }
                                        } else {
                                            ToastManager.showToast("Unable to capture freeze frame")
                                        }
                                    }
                                }
                            },
                            onSelectQuickTool = { tool ->
                                activeTab = FcpWorkspaceTab.TIMELINE
                                val opening = capCutQuickTool != tool
                                if (opening && (tool == CapCutQuickTool.SPEED || tool == CapCutQuickTool.VOLUME || tool == CapCutQuickTool.TRANSFORM)) {
                                    saveStateForUndo()
                                }
                                capCutQuickTool = if (opening) tool else CapCutQuickTool.NONE
                            },
                            onOpenClipAnimation = {
                                val target = selectedClip ?: clips.firstOrNull()
                                if (target != null) {
                                    animationEditingClipId = target.id
                                    showAnimationQuickSheet = true
                                }
                            },
                            onOpenTransition = {
                                val idx = clips.indexOfFirst { it.id == selectedClip?.id }
                                val targetClip = if (idx in 0 until clips.size - 1) clips[idx] else clips.firstOrNull()
                                if (targetClip != null && clips.size > 1) {
                                    val span = timelineSpans.find { it.clip.id == targetClip.id }
                                    if (span != null) seekToGlobalTime(span.timelineEndSec, autoPlay = false)
                                    editingTransitionClipId = targetClip.id
                                }
                            },
                            onToggleMirror = {
                                selectedClip?.let { cur ->
                                    saveStateForUndo()
                                    clips = clips.map { if (it.id == cur.id) it.copy(isMirrored = !it.isMirrored) else it }
                                    ToastManager.showToast(if (!cur.isMirrored) "Horizontal Mirror: ON" else "Mirror: OFF")
                                }
                            },
                            onRotate90 = {
                                selectedClip?.let { cur ->
                                    saveStateForUndo()
                                    val rotSpan = timelineSpans.firstOrNull { it.clip.id == cur.id }
                                    val elapsed = if (rotSpan != null) (currentTimeSec - rotSpan.timelineStartSec).coerceIn(0f, rotSpan.durationSec) else 0f
                                    val curT = evaluateClipTransformAt(cur, elapsed)
                                    val nextAngle = ((curT.rotationAngle + 90f) % 360f)
                                    clips = clips.map {
                                        if (it.id == cur.id) applyTransformToClipAtPlayhead(it, elapsed, curT.scale, curT.panX, curT.panY, nextAngle) else it
                                    }
                                    ToastManager.showToast("Rotated to ${nextAngle.toInt()}°")
                                }
                            },
                            onDuplicateClip = sharedTimelineActions.onDuplicateClip,
                            onDeleteClip = sharedTimelineActions.onDeleteClip,
                            onReplaceSelectedClip = {
                                val curClip = selectedClip ?: clips.firstOrNull()
                                if (curClip != null) {
                                    replacingSlotClipId = curClip.id
                                    replaceSlotMediaPicker.launch()
                                }
                            }
                        )
                        }
                    }
                }
            }
        }
        if (!isFullscreenPreview && showToolFinder) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.35f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showToolFinder = false }
                    .zIndex(119f)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 52.dp)
                    .zIndex(120f)
            ) {
                CapCutQuickToolFinderBar(
                    visible = showToolFinder,
                    hasMultipleClips = clips.size > 1,
                    showSafeGrid = showSafeGrid,
                    onDismiss = { showToolFinder = false },
                    onSelectAction = { actionId ->
                        when (actionId) {
                            "split" -> performSplitClip()
                            "speed" -> {
                                activeTab = FcpWorkspaceTab.TIMELINE
                                capCutDockMode = CapCutDockMode.CLIP_EDIT
                                capCutQuickTool = CapCutQuickTool.SPEED
                            }
                            "freeze" -> {
                                activeTab = FcpWorkspaceTab.TIMELINE
                                capCutDockMode = CapCutDockMode.CLIP_EDIT
                                ToastManager.showToast("Tap Freeze in Edit bar")
                            }
                            "transition" -> {
                                val idx = clips.indexOfFirst { it.id == selectedClip?.id }
                                val targetClip = if (idx in 0 until clips.size - 1) clips[idx] else clips.firstOrNull()
                                if (targetClip != null && clips.size > 1) {
                                    val span = timelineSpans.find { it.clip.id == targetClip.id }
                                    if (span != null) seekToGlobalTime(span.timelineEndSec, autoPlay = false)
                                    editingTransitionClipId = targetClip.id
                                }
                            }
                            "filters" -> {
                                capCutQuickTool = CapCutQuickTool.NONE
                                colorFocusSection = FcpColorFocusSection.FILTERS
                                activeTab = FcpWorkspaceTab.COLOR
                            }
                            "adjust" -> {
                                capCutQuickTool = CapCutQuickTool.NONE
                                colorFocusSection = FcpColorFocusSection.ADJUSTMENTS
                                activeTab = FcpWorkspaceTab.COLOR
                            }
                            "effects" -> {
                                capCutQuickTool = CapCutQuickTool.NONE
                                activeTab = FcpWorkspaceTab.EFFECTS
                            }
                            "motion" -> {
                                val target = selectedClip ?: clips.firstOrNull()
                                if (target != null) {
                                    animationEditingClipId = target.id
                                    showAnimationQuickSheet = true
                                }
                            }
                            "cutout" -> {
                                activeTab = FcpWorkspaceTab.TIMELINE
                                capCutDockMode = CapCutDockMode.CLIP_EDIT
                                capCutQuickTool = CapCutQuickTool.AI_CUTOUT
                            }
                            "add_text", "text_presets" -> {
                                capCutQuickTool = CapCutQuickTool.NONE
                                activeTab = FcpWorkspaceTab.TITLES
                            }
                            "safe_grid" -> {
                                showSafeGrid = !showSafeGrid
                                ToastManager.showToast(if (showSafeGrid) "Safe Grid: ON" else "Safe Grid: OFF")
                            }
                            "canvas" -> {
                                capCutQuickTool = CapCutQuickTool.NONE
                                activeTab = FcpWorkspaceTab.CANVAS
                            }
                            "music" -> {
                                capCutQuickTool = CapCutQuickTool.NONE
                                activeTab = FcpWorkspaceTab.AUDIO
                            }
                            "extract_audio" -> {
                                videoExtractPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                            }
                            "export" -> {
                                if (totalDurationSec > 60f) {
                                    showDurationWarningDialog = true
                                } else {
                                    showExportSheet = true
                                }
                            }
                        }
                    }
                )
            }
        }
        FcpEditorDialogs(
            state = FcpDialogState(
                showAnimationQuickSheet = showAnimationQuickSheet,
                animationEditingClipId = animationEditingClipId,
                selectedClip = selectedClip,
                clips = clips,
                editingTransitionClipId = editingTransitionClipId,
                showExportSheet = showExportSheet,
                initialExportRes = selectedExportRes,
                initialExportFps = selectedExportFps,
                totalDurationSec = totalDurationSec,
                aspectRatio = aspectRatio,
                customAudio = customAudio,
                isExporting = isExporting,
                exportProgress = exportProgress,
                exportStageText = exportStageText,
                showDurationWarningDialog = showDurationWarningDialog,
                showExitConfirmationDialog = showExitConfirmationDialog,
                textLayerCount = textLayers.size,
                previewBitmap = activeClipPreviewBitmap ?: blurBackgroundBitmap ?: selectedClip?.let { FcpThumbnailMemoryCache.get("${it.uri}_0") },
                isTemplateRestricted = isTemplateRestrictedMode
            ),
            onDismissAnimation = {
                showAnimationQuickSheet = false
                animationEditingClipId = null
            },
            onApplyAnimation = { newAnim, newInt ->
                val targetClip = clips.firstOrNull { it.id == animationEditingClipId } ?: selectedClip
                if (targetClip != null) {
                    saveStateForUndo()
                    clips = clips.map {
                        if (it.id == targetClip.id) it.copy(animationEffect = newAnim, animationIntensity = newInt) else it
                    }
                }
            },
            onDismissTransition = { editingTransitionClipId = null },
            onApplyTransition = { newType, newDur, newEasing ->
                val clipIndex = clips.indexOfFirst { it.id == editingTransitionClipId }
                val clip = clips.getOrNull(clipIndex)
                if (clip != null) {
                    saveStateForUndo()
                    val updatedClips = clips.map {
                        if (it.id == clip.id) it.copy(
                            transitionToNext = newType,
                            transitionDurationSec = newDur,
                            transitionEasing = newEasing
                        ) else it
                    }
                    clips = updatedClips
                    editingTransitionClipId = null
                    ToastManager.showToast("Transition set: ${newType.label}")
                    if (newType != FcpTransitionType.NONE) {
                        val updatedSpans = buildTimelineSpans(updatedClips)
                        val spanA = updatedSpans.find { it.clip.id == clip.id }
                        if (spanA != null) {
                            val cutSec = spanA.timelineEndSec
                            val previewStartSec = (cutSec - (newDur * 0.65f)).coerceAtLeast(spanA.timelineStartSec)
                            seekToGlobalTime(previewStartSec, autoPlay = true)
                        }
                    }
                }
            },
            onSaveToGallery = { res, fps -> performExport(res, fps, saveToGallery = true, shareExternal = false) },
            onShareVideo = { res, fps -> performExport(res, fps, saveToGallery = false, shareExternal = true) },
            onExportToStudio = { res, fps -> performExport(res, fps, saveToGallery = false, shareExternal = false) },
            onSaveAndPostAsFlash = { res, fps -> performExport(res, fps, saveToGallery = true, shareExternal = false, alsoPostToStudio = true) },
            onSaveDraftOnly = {
                saveProjectDraft()
                showExportSheet = false
            },
            onCreateTemplate = {
                showExportSheet = false
                showCreateTemplateDialog = true
            },
            onCancelExport = { cancelExport() },
            onDismissExport = {
                // Back/scrim must never kill a running render; only the explicit Cancel button does.
                if (!isExporting) showExportSheet = false
                else ToastManager.showToast("Export in progress — tap Cancel to stop")
            },
            onAutoTrimTo1Min = {
                trimTimelineToOneMinute()
                showDurationWarningDialog = false
                ToastManager.showToast("Timeline trimmed to 1 minute ✂️")
            },
            onExportFullToGalleryFromWarning = {
                showDurationWarningDialog = false
                showExportSheet = true
            },
            onDismissDurationWarning = { showDurationWarningDialog = false },
            onSaveDraftAndExit = {
                saveProjectDraft()
                showExitConfirmationDialog = false
                onBack()
            },
            onDiscardAndExit = {
                showExitConfirmationDialog = false
                if (isTemplateRestrictedMode) {
                    com.chroma.studio.data.ActiveRestrictedTemplateSessionStore.clear()
                    com.chroma.studio.data.PendingUsedTemplateAttributionStore.consume()
                }
                onBack()
            },
            onDismissExitConfirmation = { showExitConfirmationDialog = false }
        )
    }
    pendingFcpDeleteConfirmation?.let { prompt ->
        com.chroma.studio.ui.components.IosAlertDialog(
            title = prompt.title,
            message = prompt.message,
            confirmText = prompt.confirmText,
            isDestructive = true,
            onConfirm = {
                pendingFcpDeleteConfirmation = null
                prompt.onConfirm()
            },
            dismissText = "Cancel",
            onDismiss = { pendingFcpDeleteConfirmation = null }
        )
    }
    }
    if (showDeviceMusicModal) {
        com.chroma.studio.ui.components.StoryMusicPickerModal(
            isOpen = true,
            initialTrackId = customAudio?.musicTrackId,
            headerTitle = "Add Soundtrack",
            onDismiss = { showDeviceMusicModal = false },
            onClipConfirmed = { selection ->
                saveStateForUndo()
                customAudio = FcpCustomAudio(
                    uri = Uri.parse(com.chroma.studio.data.normalizeMusicStreamUrl(selection.audioUrl)),
                    name = "${selection.title} · ${selection.artist}",
                    durationSec = selection.totalTrackSec.toFloat().coerceAtLeast(selection.durationSec.toFloat()),
                    volume = 1f,
                    isExtractedFromVideo = false,
                    muteOriginalVideo = true,
                    loopAudio = true,
                    trimStartSec = selection.startSec.toFloat(),
                    trimEndSec = (selection.startSec + selection.durationSec).toFloat(),
                    musicTrackId = selection.trackId,
                    musicTitle = selection.title,
                    musicArtist = selection.artist,
                    musicAlbum = selection.album,
                    musicCoverUrl = selection.coverUrl,
                    musicAudioUrl = com.chroma.studio.data.normalizeMusicStreamUrl(selection.audioUrl),
                    musicStartSec = selection.startSec,
                    musicDurationSec = selection.durationSec,
                    musicShowLyrics = selection.showLyricsSticker,
                    mixedInExport = false
                )
                com.chroma.studio.data.PendingMusicHandoff.set(selection)
                showDeviceMusicModal = false
                ToastManager.showToast("Applied ${selection.title} · ${selection.artist}")
            }
        )
    }
    if (showLocalDeviceMusicPicker) {
        DeviceMusicTrimmerModal(
            videoDurationSec = totalDurationSec.coerceAtLeast(15f),
            onAudioSelected = { uri, name, dur, start, end ->
                saveStateForUndo()
                customAudio = FcpCustomAudio(
                    uri = uri,
                    name = name,
                    durationSec = dur.coerceAtLeast(1f),
                    volume = 1f,
                    isExtractedFromVideo = false,
                    muteOriginalVideo = true,
                    loopAudio = true,
                    trimStartSec = start,
                    trimEndSec = end.coerceAtLeast(start + 1f)
                )
                showLocalDeviceMusicPicker = false
                ToastManager.showToast("Applied device audio: $name")
            },
            onDismiss = { showLocalDeviceMusicPicker = false }
        )
    }
    if (showCreateTemplateDialog) {
        CreateVideoTemplateDialog(
            clips = clips,
            textLayers = textLayers,
            customAudio = customAudio,
            aspectRatio = aspectRatio,
            canvasBackground = canvasBackground,
            dialogueGainDb = dialogueGainDb,
            voiceIsolation = voiceIsolation,
            aiMaskEnabled = aiMaskEnabled,
            bokehAperture = bokehAperture,
            previewBitmap = activeClipPreviewBitmap ?: blurBackgroundBitmap ?: selectedClip?.let { FcpThumbnailMemoryCache.get("${it.uri}_0") },
            onDismiss = { showCreateTemplateDialog = false },
            onPublished = { showCreateTemplateDialog = false }
        )
    }
}
// ============================================================================
// CHROMA STUDIO WORKSPACE TAB SWITCHER (UiverseTabs Style)
// ============================================================================
@Composable
private fun VideoWorkspaceTabs(
    activeTab: FcpWorkspaceTab,
    onTabSelected: (FcpWorkspaceTab) -> Unit,
    isDarkMode: Boolean
) {
    val colors = LocalOscellionColors.current
    val haptic = LocalHapticFeedback.current
    val allTabs = FcpWorkspaceTab.entries
    val activeIndex = allTabs.indexOf(activeTab).coerceAtLeast(0)
    val containerColor = colors.inputBg
    val indicatorColor = colors.cardSurface
    val activeIconTint = colors.primary
    val inactiveIconTint = colors.textMuted
    val tabWidthDp = 48.dp
    val totalWidthDp = tabWidthDp * allTabs.size + 6.dp
    val indicatorOffsetAnim = remember { Animatable(activeIndex * 48f) }
    LaunchedEffect(activeIndex) {
        indicatorOffsetAnim.animateTo(
            targetValue = activeIndex * 48f,
            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
        )
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .size(width = totalWidthDp, height = 38.dp)
                .clip(RoundedCornerShape(50))
                .border(0.5.dp, colors.glassBorder, RoundedCornerShape(50))
                .background(containerColor)
                .padding(3.dp)
        ) {
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffsetAnim.value.dp)
                    .width(tabWidthDp)
                    .fillMaxHeight()
                    .shadow(if (isDarkMode) 0.dp else 1.dp, RoundedCornerShape(50))
                    .clip(RoundedCornerShape(50))
                    .border(0.5.dp, colors.glassBorder, RoundedCornerShape(50))
                    .background(indicatorColor)
            )
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                allTabs.forEach { tab ->
                    val selected = tab == activeTab
                    Box(
                        modifier = Modifier
                            .width(tabWidthDp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .clickable(
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() }
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTabSelected(tab)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (selected) activeIconTint else inactiveIconTint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
// ============================================================================
// TIMELINE THUMBNAIL ENGINE & FILMSTRIP PREVIEWS
// ============================================================================
object FcpThumbnailMemoryCache {
    private val maxMemoryKb = (Runtime.getRuntime().maxMemory() / 1024).toInt()
    private val cacheSizeKb = (maxMemoryKb / 12).coerceIn(8192, 32768)
    private val cache = object : LruCache<String, Bitmap>(cacheSizeKb) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }
    fun get(key: String): Bitmap? = cache.get(key)
    fun put(key: String, bitmap: Bitmap) { cache.put(key, bitmap) }
    fun clear() { cache.evictAll() }
}
@Composable
internal fun FcpClipFilmstrip(
    clip: FcpClip,
    clipWidthDp: Dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = LocalOscellionColors.current
    val tileWidthDp = 38.dp
    val tileCount = (clipWidthDp / tileWidthDp).toInt().coerceIn(2, 44)
    val actualTileWidthDp = clipWidthDp / tileCount
    val isPhoto = remember(clip.id, clip.uri) { isClipPhoto(context, clip) }
    // Keep loaded tiles across zoom & continuous trim drags so thumbnails never flash blank
    val tileBitmaps = remember(clip.id, clip.uri) {
        mutableStateMapOf<Int, Bitmap>()
    }
    LaunchedEffect(clip.uri, isPhoto, clip.trimStartSec, clip.trimEndSec, tileCount) {
        if (isPhoto) {
            val photoKey = "${clip.uri}_photo_thumb"
            val cached = FcpThumbnailMemoryCache.get(photoKey)
            if (cached != null) {
                tileBitmaps[0] = cached
                return@LaunchedEffect
            }
            val decoded = withContext(Dispatchers.IO) {
                decodeScaledTimelineImageThumbnail(context, clip.uri, 180)
            }
            if (decoded != null) {
                FcpThumbnailMemoryCache.put(photoKey, decoded)
                tileBitmaps[0] = decoded
            }
            return@LaunchedEffect
        }

        // Seed synchronously from memory cache before waiting or touching MediaMetadataRetriever
        var allCached = true
        for (i in 0 until tileCount) {
            val fraction = (i + 0.5f) / tileCount
            val sec = clip.trimStartSec + fraction * (clip.trimEndSec - clip.trimStartSec)
            val timeUs = (sec * 1_000_000L).toLong()
            val key = "${clip.uri}_${timeUs / 500_000L}"
            val cached = FcpThumbnailMemoryCache.get(key)
            if (cached != null) {
                tileBitmaps[i] = cached
            } else {
                allCached = false
            }
        }
        if (allCached) return@LaunchedEffect
        // Debounce decoder creation slightly while actively dragging trim or zooming
        delay(60L)
        withContext(Dispatchers.IO) {
            var retriever: MediaMetadataRetriever? = null
            try {
                var opened = false
                for (i in 0 until tileCount) {
                    val fraction = (i + 0.5f) / tileCount
                    val sec = clip.trimStartSec + fraction * (clip.trimEndSec - clip.trimStartSec)
                    val timeUs = (sec * 1_000_000L).toLong()
                    val key = "${clip.uri}_${timeUs / 500_000L}"
                    val cached = FcpThumbnailMemoryCache.get(key)
                    if (cached != null) {
                        withContext(Dispatchers.Main) {
                            tileBitmaps[i] = cached
                        }
                    } else {
                        if (!opened) {
                            retriever = MediaMetadataRetriever()
                            try {
                                retriever.setDataSource(context, clip.uri)
                            } catch (_: Throwable) {
                                context.contentResolver.openFileDescriptor(clip.uri, "r")?.use { pfd ->
                                    retriever.setDataSource(pfd.fileDescriptor)
                                }
                            }
                            opened = true
                        }
                        val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                            retriever?.getScaledFrameAtTime(
                                timeUs,
                                MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                                110,
                                130
                            )
                        } else {
                            retriever?.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        }
                        if (bmp != null) {
                            FcpThumbnailMemoryCache.put(key, bmp)
                            withContext(Dispatchers.Main) {
                                tileBitmaps[i] = bmp
                            }
                        }
                        kotlinx.coroutines.yield()
                    }
                }
            } catch (_: Throwable) {
                // Ignore missing file or extraction failure
            } finally {
                try { retriever?.release() } catch (_: Throwable) {}
            }
        }
    }
    Row(
        modifier = modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val fallbackBmp = tileBitmaps[0] ?: tileBitmaps.values.firstOrNull()
        for (i in 0 until tileCount) {
            val bmp = if (isPhoto) tileBitmaps[0] else (tileBitmaps[i] ?: fallbackBmp)
            Box(
                modifier = Modifier
                    .width(actualTileWidthDp)
                    .fillMaxHeight()
                    .background(if (colors.isDark) Color(0xFF1E293B) else Color(0xFFCBD5E1)),
                contentAlignment = Alignment.Center
            ) {
                if (bmp != null) {
                    val imgBmp = remember(bmp) { bmp.asImageBitmap() }
                    Image(
                        bitmap = imgBmp,
                        contentDescription = if (isPhoto) "Photo thumbnail" else "Clip thumbnail",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = if (isPhoto) Lucide.Image else Lucide.Film,
                        contentDescription = if (isPhoto) "Photo placeholder" else "Video placeholder",
                        tint = if (colors.isDark) Color.White.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.14f),
                        modifier = Modifier.size(15.dp)
                    )
                }
                // Frame divider line between filmstrip frames
                if (i < tileCount - 1) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(Color.Black.copy(alpha = 0.35f))
                    )
                }
            }
        }
    }
}
// ============================================================================
// TIMELINE TAB CONTENT (Storyline, Handles, Transport, Jog Wheel)
// ============================================================================
@Composable
private fun FcpTimecodeIndicator(
    currentTimeSecProvider: () -> Float,
    totalDurationSec: Float,
    isUserScrubbing: Boolean
) {
    val colors = LocalOscellionColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(colors.primary.copy(alpha = if (isUserScrubbing) 0.22f else 0.1f))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(
                text = formatTimecode(currentTimeSecProvider()),
                color = colors.primary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }
        Text(
            text = "/ ${formatTimecode(totalDurationSec)}",
            color = colors.textMuted,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace
        )
    }
}
// ============================================================================
// TIMELINE TAB STATE & ACTIONS (Modularized to keep Dalvik registers < 255)
// ============================================================================
data class FcpTimelineState(
    val clips: List<FcpClip>,
    val timelineSpans: List<FcpTimelineClipSpan>,
    val selectedId: String?,
    val totalDurationSec: Float,
    val pixelsPerSec: Float,
    val isPlaying: Boolean,
    val isUserScrubbing: Boolean = false,
    val isAutoReplay: Boolean = true,
    val activeTransitionClipId: String? = null,
    val customAudio: FcpCustomAudio? = null
)
data class FcpTimelineActions(
    val onZoomChange: (Float) -> Unit = {},
    val onAutoReplayToggle: () -> Unit = {},
    val onPlayToggle: () -> Unit = {},
    val onSelectClip: (String) -> Unit = {},
    val onDoubleTapClip: (String) -> Unit = {},
    val onTrimLeft: (String, Float) -> Float = { _, _ -> 0f },
    val onTrimRight: (String, Float) -> Unit = { _, _ -> },
    val onSlipClip: (String, Float) -> Unit = { _, _ -> },
    val onTrimStart: () -> Unit = {},
    val onReorderClips: (Int, Int) -> Unit = { _, _ -> },
    val onScrubStart: () -> Unit = {},
    val onScrubSec: (Float) -> Unit = {},
    val onScrubEnd: (Float) -> Unit = {},
    val onSplitClip: () -> Unit = {},
    val onDuplicateClip: () -> Unit = {},
    val onDeleteClip: () -> Unit = {},
    val onAddClip: () -> Unit = {},
    val onStepFrame: (Boolean) -> Unit = {},
    val onEditTransition: (String) -> Unit = {},
    val onOpenAudioTab: () -> Unit = {},
    val onZoomToFit: () -> Unit = {},
    val onAudioTrimChange: (startSec: Float, endSec: Float) -> Unit = { _, _ -> },
    val onAudioTrimCommit: () -> Unit = {},
    val onTrimAudioToPlayhead: () -> Unit = {}
)
@Composable
private fun TimelineTopBar(
    state: FcpTimelineState,
    actions: FcpTimelineActions,
    currentTimeSecProvider: () -> Float
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TimelineMiniButton(
                icon = if (state.isPlaying) Lucide.Pause else Lucide.Play,
                contentDesc = if (state.isPlaying) "Pause" else "Play",
                enabled = state.clips.isNotEmpty(),
                onClick = actions.onPlayToggle
            )
            FcpTimecodeIndicator(
                currentTimeSecProvider = currentTimeSecProvider,
                totalDurationSec = state.totalDurationSec,
                isUserScrubbing = state.isUserScrubbing
            )
        }
        Spacer(Modifier.width(8.dp))
        // Transport Action Buttons & Zoom Controls (scrolls smoothly on compact widths)
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.End)
        ) {
            TimelineMiniButton(Lucide.ZoomOut, "Zoom Out", onClick = { actions.onZoomChange((state.pixelsPerSec * 0.8f).coerceIn(FCP_MIN_PPS, FCP_MAX_PPS)) })
            TimelineMiniButton(Lucide.ZoomIn, "Zoom In", onClick = { actions.onZoomChange((state.pixelsPerSec * 1.25f).coerceIn(FCP_MIN_PPS, FCP_MAX_PPS)) })
            TimelineMiniButton(Lucide.Maximize, "Fit", onClick = actions.onZoomToFit)
            TimelineMiniButton(Lucide.SkipBack, "Prev Frame", enabled = state.clips.isNotEmpty(), onClick = { actions.onStepFrame(false) })
            TimelineMiniButton(Lucide.Scissors, "Split", enabled = state.clips.isNotEmpty(), onClick = actions.onSplitClip)
            TimelineMiniButton(Lucide.Copy, "Duplicate", enabled = state.selectedId != null, onClick = actions.onDuplicateClip)
            TimelineMiniButton(Lucide.Trash2, "Delete", isDanger = true, enabled = state.clips.size > 1, onClick = actions.onDeleteClip)
            TimelineMiniButton(Lucide.Plus, "Add Media", onClick = actions.onAddClip)
            TimelineMiniButton(Lucide.Music, "Audio", onClick = actions.onOpenAudioTab)
            TimelineMiniButton(Lucide.SkipForward, "Next Frame", enabled = state.clips.isNotEmpty(), onClick = { actions.onStepFrame(true) })
        }
    }
}
@Composable
private fun TimelineRulerLane(
    totalDurationSec: Float,
    pixelsPerSec: Float,
    timelineStartPaddingDp: Dp,
    onScrubStart: () -> Unit,
    onScrubSec: (Float) -> Unit,
    onScrubEnd: (Float) -> Unit
) {
    val colors = LocalOscellionColors.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current.density
    // Adaptive labelling: pick the smallest "nice" step that keeps labels >= ~56dp apart at any zoom level
    val majorIntervalSec = remember(pixelsPerSec) {
        listOf(1, 2, 5, 10, 15, 30, 60, 120, 300, 600).firstOrNull { it * pixelsPerSec >= 56f } ?: 600
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(22.dp)
            .pointerInput(totalDurationSec, pixelsPerSec, density) {
                var dragSec = 0f
                detectDragGestures(
                    onDragStart = { offset ->
                        onScrubStart()
                        val startPx = timelineStartPaddingDp.toPx()
                        dragSec = ((offset.x - startPx) / (pixelsPerSec * density)).coerceIn(0f, totalDurationSec)
                        onScrubSec(dragSec)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val deltaSec = dragAmount.x / (pixelsPerSec * density)
                        dragSec = (dragSec + deltaSec).coerceIn(0f, totalDurationSec)
                        onScrubSec(dragSec)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                    onDragEnd = {
                        onScrubEnd(dragSec)
                    },
                    onDragCancel = {
                        onScrubEnd(dragSec)
                    }
                )
            }
            .pointerInput(totalDurationSec, pixelsPerSec, density) {
                detectTapGestures { offset ->
                    val startPx = timelineStartPaddingDp.toPx()
                    val tappedSec = ((offset.x - startPx) / (pixelsPerSec * density)).coerceIn(0f, totalDurationSec)
                    onScrubStart()
                    onScrubSec(tappedSec)
                    onScrubEnd(tappedSec)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            }
    ) {
        Canvas(
            modifier = Modifier.fillMaxSize()
        ) {
            val startPx = timelineStartPaddingDp.toPx()
            val pxPerSec = pixelsPerSec * density
            val totalSecs = totalDurationSec.toInt()
            for (sec in 0..totalSecs) {
                val x = startPx + (sec * pxPerSec)
                val isMajor = sec % majorIntervalSec == 0
                val isMedium = !isMajor && (sec % (majorIntervalSec / 2).coerceAtLeast(1) == 0)
                drawLine(
                    color = when {
                        isMajor -> colors.textMuted.copy(alpha = 0.75f)
                        isMedium -> colors.textMuted.copy(alpha = 0.45f)
                        else -> colors.glassBorder.copy(alpha = 0.35f)
                    },
                    start = Offset(x, 0f),
                    end = Offset(x, if (isMajor) 11.dp.toPx() else if (isMedium) 7.dp.toPx() else 4.dp.toPx()),
                    strokeWidth = if (isMajor) 1.5.dp.toPx() else 1.dp.toPx()
                )
            }
            // Video End Boundary Line on ruler
            val endX = startPx + (totalDurationSec * pxPerSec)
            drawLine(
                color = Color(0xFFEF4444).copy(alpha = 0.85f),
                start = Offset(endX, 0f),
                end = Offset(endX, 18.dp.toPx()),
                strokeWidth = 2.dp.toPx()
            )
        }
        // Native timecode numbers on major intervals
        val totalSecs = totalDurationSec.toInt()
        for (sec in majorIntervalSec..totalSecs step majorIntervalSec) {
            val secOffsetDp = timelineStartPaddingDp + (sec * pixelsPerSec).dp
            Text(
                text = formatTimecode(sec.toFloat()),
                color = colors.textMuted.copy(alpha = 0.65f),
                fontSize = 8.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.offset(x = secOffsetDp + 2.dp, y = 2.dp)
            )
        }
    }
}
@Composable
internal fun TimelineClipCard(
    span: FcpTimelineClipSpan,
    isSelected: Boolean,
    isClipDragging: Boolean,
    dragCumulativeOffsetPx: Float,
    pixelsPerSec: Float,
    totalDurationSec: Float,
    onDragStart: (String) -> Unit,
    onDragMove: (String, Float) -> Unit,
    onDragEnd: () -> Unit,
    onSelectClip: (String) -> Unit,
    onDoubleTapClip: (String) -> Unit = {},
    onScrubStart: () -> Unit,
    onScrubSec: (Float) -> Unit,
    onScrubEnd: (Float) -> Unit,
    onTrimStart: () -> Unit,
    onTrimLeft: (String, Float) -> Float,
    onTrimRight: (String, Float) -> Unit,
    currentTimeSecProvider: () -> Float,
    capCutStyle: Boolean = false,
    canEditClipStructure: Boolean = true,
    onTrimActiveChange: (Boolean) -> Unit = {},
    onTrimScrollShiftPx: (Float) -> Unit = {}
) {
    val colors = LocalOscellionColors.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current.density
    val latestPps by rememberUpdatedState(pixelsPerSec)
    val latestOnTrimLeft by rememberUpdatedState(onTrimLeft)
    val latestOnTrimRight by rememberUpdatedState(onTrimRight)
    val latestOnScrubStart by rememberUpdatedState(onScrubStart)
    val latestOnScrubEnd by rememberUpdatedState(onScrubEnd)
    val latestOnTrimStart by rememberUpdatedState(onTrimStart)
    val latestOnTrimActiveChange by rememberUpdatedState(onTrimActiveChange)
    val latestOnTrimScrollShiftPx by rememberUpdatedState(onTrimScrollShiftPx)
    val latestCurrentTimeProvider by rememberUpdatedState(currentTimeSecProvider)
    val latestOnDragStart by rememberUpdatedState(onDragStart)
    val latestOnDragMove by rememberUpdatedState(onDragMove)
    val latestOnDragEnd by rememberUpdatedState(onDragEnd)
    val latestOnSelectClip by rememberUpdatedState(onSelectClip)
    val latestOnScrubSec by rememberUpdatedState(onScrubSec)
    val latestOnDoubleTapClip by rememberUpdatedState(onDoubleTapClip)
    val latestTotalDurationSec by rememberUpdatedState(totalDurationSec)
    val clip = span.clip
    var activeTrimSide by remember(clip.id) { mutableStateOf<String?>(null) }
    var lastHapticHalfSec by remember(clip.id) { mutableIntStateOf(-1) }
    val clipWidthDp = (span.durationSec * pixelsPerSec).dp
    val clipBg = if (capCutStyle) {
        if (isSelected) Color(0xFF1F2329) else Color(0xFF1C1C1C)
    } else if (isSelected) {
        if (colors.isDark) Color(0xFF1D4ED8) else Color(0xFF2563EB)
    } else {
        if (colors.isDark) Color(0xFF1E293B) else Color(0xFFE2E8F0)
    }
    val clipBorderColor = when {
        activeTrimSide != null -> Color(0xFF00CAE0)
        capCutStyle && isClipDragging -> Color(0xFF00CAE0)
        capCutStyle && isSelected -> Color.White
        capCutStyle -> Color.White.copy(alpha = 0.16f)
        isClipDragging -> Color(0xFF38BDF8)
        isSelected -> Color(0xFF60A5FA)
        else -> colors.glassBorder
    }
    val textColor = if (isSelected) Color.White else colors.textMain
    val subTextColor = if (isSelected) Color.White.copy(alpha = 0.8f) else colors.textMuted
    val dragOffsetX = if (isClipDragging) dragCumulativeOffsetPx else 0f
    val handleWidth = if (capCutStyle) {
        if (clipWidthDp < 28.dp) 13.dp else 16.dp
    } else {
        if (clipWidthDp < 36.dp) 10.dp else 14.dp
    }
    val touchHandleWidth = 38.dp
    Box(
        modifier = Modifier
            .width(clipWidthDp)
            .fillMaxHeight()
            .offset { IntOffset(dragOffsetX.roundToInt(), 0) }
            .scale(if (isClipDragging) 1.05f else 1f)
            .zIndex(if (isClipDragging || activeTrimSide != null) 100f else if (isSelected) 45f else 1f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .shadow(
                    elevation = if (isClipDragging) 16.dp else if (isSelected) 2.dp else 0.dp,
                    shape = RoundedCornerShape(6.dp),
                    spotColor = Color(0xFF60A5FA)
                )
                .clip(RoundedCornerShape(6.dp))
                .background(clipBg)
                .border(
                    width = if (isClipDragging || activeTrimSide != null) 2.dp else if (isSelected) 1.5.dp else 0.5.dp,
                    color = clipBorderColor,
                    shape = RoundedCornerShape(6.dp)
                )
                .then(
                    if (!canEditClipStructure) Modifier
                    else Modifier.pointerInput(clip.id) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                latestOnDragStart(clip.id)
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                latestOnDragMove(clip.id, dragAmount.x)
                            },
                            onDragEnd = {
                                latestOnDragEnd()
                            },
                            onDragCancel = {
                                latestOnDragEnd()
                            }
                        )
                    }
                )
                .pointerInput(clip.id, span.timelineStartSec, span.durationSec, pixelsPerSec, density, totalDurationSec) {
                    detectTapGestures(
                        onTap = { offset ->
                            latestOnSelectClip(clip.id)
                            val tappedSec = (span.timelineStartSec + (offset.x / (pixelsPerSec * density))).coerceIn(0f, latestTotalDurationSec)
                            latestOnScrubStart()
                            latestOnScrubSec(tappedSec)
                            latestOnScrubEnd(tappedSec)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                        onDoubleTap = { offset ->
                            latestOnSelectClip(clip.id)
                            val tappedSec = (span.timelineStartSec + (offset.x / (pixelsPerSec * density))).coerceIn(0f, latestTotalDurationSec)
                            latestOnScrubStart()
                            latestOnScrubSec(tappedSec)
                            latestOnScrubEnd(tappedSec)
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            latestOnDoubleTapClip(clip.id)
                        }
                    )
                }
        ) {
        // 1. Live Video Preview Thumbnails Filmstrip
        FcpClipFilmstrip(
            clip = clip,
            clipWidthDp = clipWidthDp,
            modifier = Modifier.fillMaxSize()
        )
        // 2. Subtle Scrim (keeps CapCut filmstrip bright & vivid like the real app)
        if (!capCutStyle) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = if (isSelected) {
                                listOf(
                                    Color.Black.copy(alpha = 0.52f),
                                    Color.Black.copy(alpha = 0.08f),
                                    Color.Black.copy(alpha = 0.62f)
                                )
                            } else {
                                listOf(
                                    Color.Black.copy(alpha = 0.65f),
                                    Color.Black.copy(alpha = 0.35f),
                                    Color.Black.copy(alpha = 0.75f)
                                )
                            }
                        )
                    )
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.28f)
                            )
                        )
                    )
            )
        }
        // Floating DRAGGING badge when actively dragged
        if (isClipDragging) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-14).dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF0A84FF))
                    .border(0.5.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                    .zIndex(150f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Lucide.Move,
                        contentDescription = "Move clip",
                        tint = Color.White,
                        modifier = Modifier.size(9.dp)
                    )
                    Text(
                        text = "DRAGGING",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
        // Clip Information (clean CapCut overlay vs full legacy badge bar)
        if (capCutStyle) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = if (isSelected) (handleWidth + 4.dp) else 5.dp,
                        end = if (isSelected) (handleWidth + 4.dp) else 5.dp,
                        top = 3.dp,
                        bottom = 3.dp
                    )
            ) {
                // Bottom-left compact duration pill (clean without noisy filename or V1 badge)
                Row(
                    modifier = Modifier.align(Alignment.BottomStart),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${String.format("%.1f", clip.trimmedDurationSec)}s",
                        fontSize = 8.5.sp,
                        color = Color.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color.Black.copy(alpha = 0.58f))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                    if (clip.animationEffect != FcpClipAnimation.NONE) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0xFFE11D48).copy(alpha = 0.9f))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = clip.animationEffect.badgeLabel,
                                fontSize = 7.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                    if (clip.speed != 1f) {
                        Text(
                            text = "${clip.speed}x",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFDE047),
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color.Black.copy(alpha = 0.58f))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = if (isSelected) (handleWidth + 6.dp) else 8.dp,
                        end = if (isSelected) (handleWidth + 6.dp) else 8.dp,
                        top = 4.dp,
                        bottom = 4.dp
                    ),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (isSelected) Color.White.copy(alpha = 0.22f) else colors.primary.copy(alpha = 0.15f))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "V1",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else colors.primary
                            )
                        }
                        Text(
                            text = clip.name,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Lucide.GripVertical,
                        contentDescription = "Hold to drag",
                        tint = if (isSelected) Color.White.copy(alpha = 0.8f) else colors.textMuted.copy(alpha = 0.5f),
                        modifier = Modifier.size(11.dp)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${String.format("%.1f", clip.trimmedDurationSec)}s",
                            fontSize = 9.sp,
                            color = subTextColor,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Medium
                        )
                        if (clip.animationEffect != FcpClipAnimation.NONE) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(Color(0xFFE11D48).copy(alpha = 0.9f))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = clip.animationEffect.icon,
                                        contentDescription = "Clip animation effect",
                                        tint = Color.White,
                                        modifier = Modifier.size(7.5.dp)
                                    )
                                    Text(
                                        text = clip.animationEffect.badgeLabel,
                                        fontSize = 7.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                    if (clip.speed != 1f) {
                        Text(
                            text = "${clip.speed}x",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) Color(0xFFFDE047) else colors.primary
                        )
                    }
                }
            }
        }
        // Interactive Keyframe Diamond Indicators & Span Connector along bottom edge of clip card
        if (clip.keyframes.isNotEmpty() && !isClipDragging) {
            val dur = clip.trimmedDurationSec.coerceAtLeast(0.1f)
            val sortedKfs = clip.keyframes.sortedBy { it.timeOffsetSec }
            val accentColor = if (capCutStyle) Color(0xFF00CAE0) else colors.primary
            if (sortedKfs.size >= 2) {
                val startFrac = (sortedKfs.first().timeOffsetSec / dur).coerceIn(0.03f, 0.97f)
                val endFrac = (sortedKfs.last().timeOffsetSec / dur).coerceIn(0.03f, 0.97f)
                val startXDp = clipWidthDp * startFrac
                val spanWidthDp = (clipWidthDp * (endFrac - startFrac)).coerceAtLeast(0.dp)
                if (spanWidthDp > 2.dp) {
                    Box(
                        modifier = Modifier
                            .offset(x = startXDp, y = 42.dp)
                            .width(spanWidthDp)
                            .height(2.dp)
                            .clip(RoundedCornerShape(9999.dp))
                            .background(accentColor.copy(alpha = 0.65f))
                            .zIndex(21f)
                    )
                }
            }
            val curGlobalSec = latestCurrentTimeProvider()
            val curClipElapsed = curGlobalSec - span.timelineStartSec
            val isPlayheadInsideSpan = curGlobalSec in (span.timelineStartSec - 0.05f)..(span.timelineEndSec + 0.05f)
            sortedKfs.forEach { kf ->
                val frac = (kf.timeOffsetSec / dur).coerceIn(0.03f, 0.97f)
                val isAtPlayhead = isSelected && isPlayheadInsideSpan && abs(kf.timeOffsetSec - curClipElapsed) < FCP_KEYFRAME_SNAP_SEC
                val diamondSize = if (isAtPlayhead) 10.dp else 8.dp
                val centerXDp = clipWidthDp * frac
                Box(
                    modifier = Modifier
                        .offset(x = centerXDp - 10.dp, y = 33.dp)
                        .size(20.dp)
                        .zIndex(if (isAtPlayhead) 24f else 22f)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectClip(clip.id)
                            onScrubSec((span.timelineStartSec + kf.timeOffsetSec).coerceIn(0f, totalDurationSec))
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(diamondSize)
                            .rotate(45f)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (isAtPlayhead) Color(0xFFFFD60A) else accentColor)
                            .border(if (isAtPlayhead) 1.1.dp else 0.75.dp, Color.White, RoundedCornerShape(2.dp))
                    )
                }
            }
        }
        }
        // Floating Protruding Left Trim Bracket (outside clipped filmstrip so touch zone stays wide even on tiny clips)
        if (canEditClipStructure && isSelected && !isClipDragging) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = -(touchHandleWidth * 0.45f))
                    .width(touchHandleWidth)
                    .fillMaxHeight()
                    .zIndex(65f)
                    .timelineTrimDragGesture(
                        clip.id,
                        "left",
                        onStart = {
                            activeTrimSide = "LEFT"
                            latestOnTrimActiveChange(true)
                            lastHapticHalfSec = (span.durationSec * 2f).roundToInt()
                            latestOnScrubStart()
                            latestOnTrimStart()
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                        onDragDeltaPx = { dragX ->
                            val ppsPx = (latestPps * density).coerceAtLeast(1f)
                            val deltaSec = dragX / ppsPx
                            val durDeltaSec = latestOnTrimLeft(clip.id, deltaSec)
                            if (durDeltaSec != 0f) {
                                latestOnTrimScrollShiftPx(durDeltaSec * ppsPx)
                            }
                            val curHalf = (clip.trimmedDurationSec * 2f).roundToInt()
                            if (curHalf != lastHapticHalfSec) {
                                lastHapticHalfSec = curHalf
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        onEnd = {
                            activeTrimSide = null
                            latestOnTrimActiveChange(false)
                            latestOnScrubEnd(latestCurrentTimeProvider())
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(handleWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(topStart = if (capCutStyle) 7.dp else 5.dp, bottomStart = if (capCutStyle) 7.dp else 5.dp))
                        .background(
                            when {
                                activeTrimSide == "LEFT" -> Color(0xFF00CAE0)
                                capCutStyle -> Color.White
                                else -> Color(0xFFF59E0B)
                            }
                        )
                        .border(
                            0.6.dp,
                            Color.Black.copy(alpha = 0.25f),
                            RoundedCornerShape(topStart = if (capCutStyle) 7.dp else 5.dp, bottomStart = if (capCutStyle) 7.dp else 5.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (capCutStyle) {
                        Box(Modifier.width(2.5.dp).height(18.dp).clip(RoundedCornerShape(1.2.dp)).background(Color(0xFF141414)))
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                            Box(Modifier.width(1.dp).height(14.dp).background(Color.Black.copy(alpha = 0.6f)))
                            Box(Modifier.width(1.dp).height(14.dp).background(Color.Black.copy(alpha = 0.6f)))
                        }
                    }
                }
            }

            // Floating Protruding Right Trim Bracket
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = touchHandleWidth * 0.45f)
                    .width(touchHandleWidth)
                    .fillMaxHeight()
                    .zIndex(65f)
                    .timelineTrimDragGesture(
                        clip.id,
                        "right",
                        onStart = {
                            activeTrimSide = "RIGHT"
                            latestOnTrimActiveChange(true)
                            lastHapticHalfSec = (span.durationSec * 2f).roundToInt()
                            latestOnScrubStart()
                            latestOnTrimStart()
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                        onDragDeltaPx = { dragX ->
                            val deltaSec = dragX / (latestPps * density)
                            latestOnTrimRight(clip.id, deltaSec)
                            val curHalf = (clip.trimmedDurationSec * 2f).roundToInt()
                            if (curHalf != lastHapticHalfSec) {
                                lastHapticHalfSec = curHalf
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        onEnd = {
                            activeTrimSide = null
                            latestOnTrimActiveChange(false)
                            latestOnScrubEnd(latestCurrentTimeProvider())
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(handleWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(topEnd = if (capCutStyle) 7.dp else 5.dp, bottomEnd = if (capCutStyle) 7.dp else 5.dp))
                        .background(
                            when {
                                activeTrimSide == "RIGHT" -> Color(0xFF00CAE0)
                                capCutStyle -> Color.White
                                else -> Color(0xFFF59E0B)
                            }
                        )
                        .border(
                            0.6.dp,
                            Color.Black.copy(alpha = 0.25f),
                            RoundedCornerShape(topEnd = if (capCutStyle) 7.dp else 5.dp, bottomEnd = if (capCutStyle) 7.dp else 5.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (capCutStyle) {
                        Box(Modifier.width(2.5.dp).height(18.dp).clip(RoundedCornerShape(1.2.dp)).background(Color(0xFF141414)))
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                            Box(Modifier.width(1.dp).height(14.dp).background(Color.Black.copy(alpha = 0.6f)))
                            Box(Modifier.width(1.dp).height(14.dp).background(Color.Black.copy(alpha = 0.6f)))
                        }
                    }
                }
            }
        }
        // Floating Live Duration & Edge Pill when actively expanding/trimming either edge
        if (activeTrimSide != null && !isClipDragging) {
            val edgeLabel = if (activeTrimSide == "LEFT") "◀ ${"%.1f".format(span.durationSec)}s" else "${"%.1f".format(span.durationSec)}s ▶"
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-20).dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF00CAE0))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
                    .zIndex(150f)
            ) {
                Text(
                    text = edgeLabel,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF090C14),
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}
@Composable
internal fun TimelineTransitionBadges(
    timelineSpans: List<FcpTimelineClipSpan>,
    activeTransitionClipId: String?,
    pixelsPerSec: Float,
    timelineStartPaddingDp: Dp,
    onEditTransition: (String) -> Unit,
    topYOffsetDp: Dp = 31.dp,
    selectedClipId: String? = null
) {
    val colors = LocalOscellionColors.current
    if (timelineSpans.size <= 1) return
    for (i in 0 until timelineSpans.size - 1) {
        val span = timelineSpans[i]
        val nextSpan = timelineSpans[i + 1]
        val clip = span.clip
        val trans = clip.transitionToNext
        val hasTrans = trans != FcpTransitionType.NONE
        val touchesSelectedClip = selectedClipId != null && (clip.id == selectedClipId || nextSpan.clip.id == selectedClipId)
        if (touchesSelectedClip && !hasTrans) continue
        val isTransitionActive = hasTrans || activeTransitionClipId == clip.id
        val cutX = timelineStartPaddingDp + (span.timelineEndSec * pixelsPerSec).dp
        // Apple-style machined bevel transition add button
        val seamButtonSize = 26.dp
        val outerHalfSize = 15.dp
        Box(
            modifier = Modifier
                .offset(x = cutX - outerHalfSize, y = topYOffsetDp)
                .zIndex(if (touchesSelectedClip) 20f else 35f)
        ) {
            AppleBeveledTransitionButton(
                isActive = isTransitionActive,
                onClick = { onEditTransition(clip.id) },
                buttonSize = seamButtonSize,
                activeRotationDegrees = if (hasTrans) 0f else 90f,
                customIcon = if (hasTrans) trans.icon else null
            )
        }
        if (hasTrans) {
            Box(
                modifier = Modifier
                    .offset(x = cutX - 22.dp, y = 62.dp)
                    .width(44.dp)
                    .zIndex(36f),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = Color.Black.copy(alpha = 0.78f),
                    border = BorderStroke(0.5.dp, if (colors.isDark) Color.White.copy(alpha = 0.2f) else Color(0xFFCBD5E1))
                ) {
                    Text(
                        text = "${"%.1f".format(clip.transitionDurationSec)}s",
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}
@Composable
internal fun TimelineAudioTrackLane(
    customAudio: FcpCustomAudio,
    totalDurationSec: Float,
    pixelsPerSec: Float,
    timelineStartPaddingDp: Dp,
    onOpenAudioTab: () -> Unit,
    onTrimChange: (Float, Float) -> Unit = { _, _ -> },
    onTrimStart: () -> Unit = {},
    onTrimEnd: () -> Unit = {},
    onCutAtPlayhead: (() -> Unit)? = null,
    currentTimeSec: Float = 0f,
    offsetYDp: Dp = 78.dp,
    waveformPeaks: FloatArray? = null
) {
    val density = LocalDensity.current.density
    val haptic = LocalHapticFeedback.current
    val latestAudio by rememberUpdatedState(customAudio)
    val latestPps by rememberUpdatedState(pixelsPerSec)
    val latestOnTrimChange by rememberUpdatedState(onTrimChange)
    val latestOnTrimStart by rememberUpdatedState(onTrimStart)
    val latestOnTrimEnd by rememberUpdatedState(onTrimEnd)
    var activeAudioTrimSide by remember(customAudio.uri) { mutableStateOf<String?>(null) }
    var lastAudioHalfSec by remember(customAudio.uri) { mutableIntStateOf(-1) }
    // Lane shows only the trimmed segment; it always starts at timeline 0 (soundtrack in-point = trimStart)
    val audioTrackWidthDp = (customAudio.trimmedLengthSec * pixelsPerSec).dp.coerceAtLeast(36.dp)
    val colors = LocalOscellionColors.current
    val trackAccent = colors.primary
    val handleVisualWidth = 9.dp
    Row(
        modifier = Modifier
            .offset(x = timelineStartPaddingDp, y = offsetYDp)
            .zIndex(if (activeAudioTrimSide != null) 90f else 10f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .width(audioTrackWidthDp)
                .height(26.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (colors.isDark) colors.primary.copy(alpha = 0.22f) else colors.primary.copy(alpha = 0.14f))
                    .border(
                        width = if (activeAudioTrimSide != null) 1.5.dp else 1.dp,
                        color = if (activeAudioTrimSide != null) Color(0xFF00CAE0) else trackAccent.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(6.dp)
                    )
                    .clickable { onOpenAudioTab() }
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                // Real decoded PCM waveform peaks (falls back smoothly to synthetic wave if remote/unavailable)
                val fallbackFactors = remember {
                    FloatArray(120) { i ->
                        ((Math.sin(i * 0.45) * 0.45 + Math.cos(i * 0.22) * 0.35 + 0.8).toFloat()).coerceIn(0.2f, 1.0f)
                    }
                }
                val activePeaks = waveformPeaks?.takeIf { it.isNotEmpty() } ?: fallbackFactors
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val barWidth = 2.dp.toPx()
                    val barGap = 2.dp.toPx()
                    val totalBarStep = barWidth + barGap
                    val count = (size.width / totalBarStep).toInt().coerceAtLeast(1)
                    val centerY = size.height / 2f
                    val maxBarHeight = size.height * 0.76f
                    val factorCount = activePeaks.size
                    val totalDur = customAudio.durationSec.coerceAtLeast(0.5f)
                    val startFrac = (customAudio.trimStartSec / totalDur).coerceIn(0f, 1f)
                    val endFrac = (customAudio.effectiveTrimEndSec / totalDur).coerceIn(startFrac, 1f)
                    for (i in 0 until count) {
                        val factor = if (waveformPeaks != null && waveformPeaks.isNotEmpty()) {
                            val sampleFrac = startFrac + ((i.toFloat() / count) * (endFrac - startFrac))
                            activePeaks[(sampleFrac * (factorCount - 1)).toInt().coerceIn(0, factorCount - 1)]
                        } else {
                            val trimShift = ((customAudio.trimStartSec * pixelsPerSec * density) / totalBarStep).toInt()
                            activePeaks[(i + trimShift) % factorCount]
                        }
                        val barH = (maxBarHeight * factor).coerceAtLeast(2.dp.toPx())
                        val x = i * totalBarStep + barGap
                        drawRoundRect(
                            color = trackAccent.copy(alpha = 0.44f),
                            topLeft = Offset(x, centerY - barH / 2f),
                            size = Size(barWidth, barH),
                            cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Icon(
                            imageVector = if (customAudio.isExtractedFromVideo) Lucide.Film else Lucide.Music,
                            contentDescription = "Audio track",
                            tint = Color(0xFF60A5FA),
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = customAudio.name,
                            fontSize = 9.sp,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (customAudio.muteOriginalVideo) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(Color.Black.copy(alpha = 0.45f))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "Muted Video",
                                    fontSize = 7.5.sp,
                                    color = Color(0xFF93C5FD),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            text = "${(customAudio.volume * 100f).toInt()}%",
                            fontSize = 8.sp,
                            color = Color.White.copy(alpha = 0.85f),
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            // ── Full-height Unclipped Trim Handles (24.dp touch target, immediate drag capture) ──
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(24.dp)
                    .fillMaxHeight()
                    .zIndex(25f)
                    .timelineTrimDragGesture(
                        customAudio.uri,
                        "audio_left",
                        onStart = {
                            activeAudioTrimSide = "LEFT"
                            lastAudioHalfSec = (latestAudio.trimmedLengthSec * 2f).roundToInt()
                            latestOnTrimStart()
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        },
                        onDragDeltaPx = { dragX ->
                            val dSec = dragX / (latestPps * density)
                            val a = latestAudio
                            latestOnTrimChange(a.trimStartSec + dSec, a.effectiveTrimEndSec)
                            val curHalf = (latestAudio.trimmedLengthSec * 2f).roundToInt()
                            if (curHalf != lastAudioHalfSec) {
                                lastAudioHalfSec = curHalf
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        onEnd = {
                            activeAudioTrimSide = null
                            latestOnTrimEnd()
                        }
                    ),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .width(handleVisualWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp))
                        .background(if (activeAudioTrimSide == "LEFT") Color.White else trackAccent),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .width(1.5.dp)
                            .height(10.dp)
                            .background(if (activeAudioTrimSide == "LEFT") Color(0xFF090C14) else Color.White, RoundedCornerShape(1.dp))
                    )
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(24.dp)
                    .fillMaxHeight()
                    .zIndex(25f)
                    .timelineTrimDragGesture(
                        customAudio.uri,
                        "audio_right",
                        onStart = {
                            activeAudioTrimSide = "RIGHT"
                            lastAudioHalfSec = (latestAudio.trimmedLengthSec * 2f).roundToInt()
                            latestOnTrimStart()
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        },
                        onDragDeltaPx = { dragX ->
                            val dSec = dragX / (latestPps * density)
                            val a = latestAudio
                            latestOnTrimChange(a.trimStartSec, a.effectiveTrimEndSec + dSec)
                            val curHalf = (latestAudio.trimmedLengthSec * 2f).roundToInt()
                            if (curHalf != lastAudioHalfSec) {
                                lastAudioHalfSec = curHalf
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        onEnd = {
                            activeAudioTrimSide = null
                            latestOnTrimEnd()
                        }
                    ),
                contentAlignment = Alignment.CenterEnd
            ) {
                Box(
                    modifier = Modifier
                        .width(handleVisualWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(topEnd = 6.dp, bottomEnd = 6.dp))
                        .background(if (activeAudioTrimSide == "RIGHT") Color.White else trackAccent),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .width(1.5.dp)
                            .height(10.dp)
                            .background(if (activeAudioTrimSide == "RIGHT") Color(0xFF090C14) else Color.White, RoundedCornerShape(1.dp))
                    )
                }
            }

            // Floating Live Audio Trim Readout Pill while dragging Left or Right edge
            if (activeAudioTrimSide != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = (-17).dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF00CAE0))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                        .zIndex(120f)
                ) {
                    Text(
                        text = "${"%.1f".format(customAudio.trimStartSec)}s–${"%.1f".format(customAudio.effectiveTrimEndSec)}s (${"%.1f".format(customAudio.trimmedLengthSec)}s)",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF090C14),
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        // Quick 1-Tap Cut/Trim Audio at Playhead button right beside trailing edge
        if (onCutAtPlayhead != null && currentTimeSec > 0.45f && kotlin.math.abs(customAudio.trimmedLengthSec - currentTimeSec) > 0.25f) {
            Row(
                modifier = Modifier
                    .height(24.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF272727))
                    .clickable { onCutAtPlayhead() }
                    .padding(horizontal = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Lucide.Scissors,
                    contentDescription = "Cut music at playhead",
                    tint = Color(0xFF00CAE0),
                    modifier = Modifier.size(10.dp)
                )
                Text(
                    text = "Cut",
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
@Composable
private fun TimelinePlayheadNeedle(
    currentTimeSecProvider: () -> Float,
    totalDurationSec: Float,
    pixelsPerSec: Float,
    timelineStartPaddingDp: Dp,
    isUserScrubbing: Boolean,
    onScrubStart: () -> Unit,
    onScrubSec: (Float) -> Unit,
    onScrubEnd: (Float) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current.density
    val touchWidth = 48.dp
    val touchWidthPx = touchWidth.value * density
    val startPaddingPx = timelineStartPaddingDp.value * density
    Box(
        modifier = Modifier
            .offset {
                val playheadPx = startPaddingPx + (currentTimeSecProvider() * pixelsPerSec * density)
                IntOffset((playheadPx - (touchWidthPx / 2f)).roundToInt(), 0)
            }
            .width(touchWidth)
            .fillMaxHeight()
            .zIndex(50f)
            .pointerInput(totalDurationSec, pixelsPerSec, density) {
                var dragSec = 0f
                detectDragGestures(
                    onDragStart = {
                        onScrubStart()
                        dragSec = currentTimeSecProvider()
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val deltaSec = dragAmount.x / (pixelsPerSec * density)
                        dragSec = (dragSec + deltaSec).coerceIn(0f, totalDurationSec)
                        onScrubSec(dragSec)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                    onDragEnd = {
                        onScrubEnd(dragSec)
                    },
                    onDragCancel = {
                        onScrubEnd(dragSec)
                    }
                )
            },
        contentAlignment = Alignment.TopCenter
    ) {
        val pinScale by animateFloatAsState(
            targetValue = if (isUserScrubbing) 1.25f else 1f,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "playheadPinScale"
        )
        // Top Marker Pin Handle
        Box(
            modifier = Modifier
                .scale(pinScale)
                .width(16.dp)
                .height(12.dp)
                .clip(RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp))
                .background(Color(0xFFEF4444))
                .shadow(
                    elevation = if (isUserScrubbing) 8.dp else 4.dp,
                    shape = RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp),
                    spotColor = Color(0xFFEF4444)
                )
        )
        // Razor-sharp 2.5dp playhead line extending all the way down
        Box(
            modifier = Modifier
                .width(if (isUserScrubbing) 3.dp else 2.5.dp)
                .fillMaxHeight()
                .background(Color(0xFFEF4444))
        )
    }
}
@Composable
private fun TimelineJogWheel(
    totalDurationSec: Float,
    currentTimeSecProvider: () -> Float,
    onScrubStart: () -> Unit,
    onScrubSec: (Float) -> Unit,
    onScrubEnd: (Float) -> Unit
) {
    val colors = LocalOscellionColors.current
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    var isJogActive by remember { mutableStateOf(false) }
    var jogScrollOffsetPx by remember { mutableFloatStateOf(0f) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(
                if (isJogActive) colors.primary.copy(alpha = 0.08f) else colors.glassBg.copy(alpha = if (colors.isDark) 0.7f else 0.9f)
            )
            .border(
                width = if (isJogActive) 1.dp else 0.5.dp,
                color = if (isJogActive) colors.primary.copy(alpha = 0.7f) else colors.glassBorder,
                shape = RoundedCornerShape(17.dp)
            )
            .pointerInput(totalDurationSec) {
                var jogTime = 0f
                var lastHapticFrame = 0
                val tickSpacingPx = 8.dp.toPx()
                detectDragGestures(
                    onDragStart = {
                        isJogActive = true
                        onScrubStart()
                        jogTime = currentTimeSecProvider()
                        lastHapticFrame = (jogTime * 30f).roundToInt()
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        jogScrollOffsetPx += dragAmount.x
                        // Left swipe moves timeline forward naturally
                        val frameStep = (-dragAmount.x / tickSpacingPx) * (1f / 30f)
                        jogTime = (jogTime + frameStep).coerceIn(0f, totalDurationSec)
                        onScrubSec(jogTime)
                        val curFrame = (jogTime * 30f).roundToInt()
                        if (curFrame != lastHapticFrame) {
                            lastHapticFrame = curFrame
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            SoundManager.playScrub(context, force = true)
                        }
                    },
                    onDragEnd = {
                        isJogActive = false
                        onScrubEnd(jogTime)
                    },
                    onDragCancel = {
                        isJogActive = false
                        onScrubEnd(jogTime)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp)
        ) {
            val cx = size.width / 2f
            val tickSpacing = 8.dp.toPx()
            val offset = jogScrollOffsetPx % tickSpacing
            val totalTicks = (size.width / tickSpacing).toInt() + 4
            val halfTicks = totalTicks / 2
            val currentBaseFrame = (jogScrollOffsetPx / tickSpacing).roundToInt()
            for (i in -halfTicks..halfTicks) {
                val x = cx + (i * tickSpacing) + offset
                if (x < 0f || x > size.width) continue
                val dist = abs(x - cx)
                val maxDist = size.width / 2f
                val normDist = (dist / maxDist).coerceIn(0f, 1f)
                val alpha = cos(normDist * (Math.PI.toFloat() / 2f)).coerceIn(0f, 1f)
                val frameIndex = currentBaseFrame - i
                val isMajor = frameIndex % 10 == 0
                val isMedium = frameIndex % 5 == 0
                val tickHeight = when {
                    isMajor -> size.height * 0.62f
                    isMedium -> size.height * 0.42f
                    else -> size.height * 0.25f
                }
                val yTop = (size.height - tickHeight) / 2f
                val strokeW = if (isMajor) 1.75.dp.toPx() else 1.dp.toPx()
                val color = when {
                    isMajor -> colors.primary.copy(alpha = alpha * 0.9f)
                    isMedium -> colors.textMuted.copy(alpha = alpha * 0.7f)
                    else -> colors.textMuted.copy(alpha = alpha * 0.32f)
                }
                drawLine(
                    color = color,
                    start = Offset(x, yTop),
                    end = Offset(x, yTop + tickHeight),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
            }
            // Center Optical Needle Indicator
            drawLine(
                color = Color(0xFFEF4444),
                start = Offset(cx, 4.dp.toPx()),
                end = Offset(cx, size.height - 4.dp.toPx()),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        // Interactive Center HUD label only while actively scrubbing
        if (isJogActive) {
            val currentFrame = (currentTimeSecProvider() * 30f).roundToInt()
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.cardSurface.copy(alpha = 0.92f))
                    .border(0.5.dp, colors.primary.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "FRAME $currentFrame",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.primary,
                    letterSpacing = 0.4.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}
@Composable
private fun TimelineTabContent(
    state: FcpTimelineState,
    actions: FcpTimelineActions,
    currentTimeSecProvider: () -> Float
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val density = LocalDensity.current.density
    val haptic = LocalHapticFeedback.current
    val currentClips by rememberUpdatedState(state.clips)
    val currentSpans by rememberUpdatedState(state.timelineSpans)
    var draggingClipId by remember { mutableStateOf<String?>(null) }
    var dragCumulativeOffsetPx by remember { mutableFloatStateOf(0f) }
    var isAutoScrolling by remember { mutableStateOf(false) }
    val timelineScrollState = rememberScrollState()
    val timelineStartPaddingDp = 16.dp
    val timelineEndPaddingDp = 16.dp
    val totalContentWidthDp = (state.totalDurationSec * state.pixelsPerSec).dp + timelineStartPaddingDp + timelineEndPaddingDp
    var viewportWidthPx by remember { mutableIntStateOf(0) }
    // Pinch-zoom plumbing: latest values for the long-lived gesture coroutine + deferred scroll anchor
    val ppsLatest by rememberUpdatedState(state.pixelsPerSec)
    val actionsLatest by rememberUpdatedState(actions)
    var pendingScrollPx by remember { mutableIntStateOf(-1) }
    LaunchedEffect(state.pixelsPerSec) {
        // Wait one frame so the content width reflects the new zoom, otherwise scrollTo gets clamped
        if (pendingScrollPx >= 0) {
            val target = pendingScrollPx
            pendingScrollPx = -1
            withFrameNanos { }
            timelineScrollState.scrollTo(target)
        }
    }
    // Auto-scroll to follow playhead smoothly during playback and guarantee it never gets lost
    LaunchedEffect(state.isPlaying) {
        if (!state.isPlaying) return@LaunchedEffect
        snapshotFlow { currentTimeSecProvider() }
            .collect { time ->
                if (viewportWidthPx > 0 && !isAutoScrolling && !timelineScrollState.isScrollInProgress) {
                    val playheadPx = (timelineStartPaddingDp.value * density) + (time * state.pixelsPerSec * density)
                    val scrollOffset = timelineScrollState.value
                    val rightThreshold = scrollOffset + viewportWidthPx - (70 * density)
                    val leftThreshold = scrollOffset + (30 * density)
                    if (time <= 0.05f && scrollOffset > 10) {
                        isAutoScrolling = true
                        try {
                            timelineScrollState.animateScrollTo(0, animationSpec = tween(durationMillis = 220, easing = LinearOutSlowInEasing))
                        } finally {
                            isAutoScrolling = false
                        }
                    } else if (playheadPx > rightThreshold) {
                        val targetScroll = (playheadPx - viewportWidthPx * 0.35f).coerceAtLeast(0f).toInt()
                        isAutoScrolling = true
                        try {
                            timelineScrollState.animateScrollTo(targetScroll, animationSpec = tween(durationMillis = 350, easing = LinearOutSlowInEasing))
                        } finally {
                            isAutoScrolling = false
                        }
                    } else if (playheadPx < leftThreshold && scrollOffset > 10) {
                        val targetScroll = (playheadPx - 30 * density).coerceAtLeast(0f).toInt()
                        isAutoScrolling = true
                        try {
                            timelineScrollState.animateScrollTo(targetScroll, animationSpec = tween(durationMillis = 250, easing = LinearOutSlowInEasing))
                        } finally {
                            isAutoScrolling = false
                        }
                    }
                }
            }
    }
    LaunchedEffect(state.isPlaying, state.isUserScrubbing, state.totalDurationSec) {
        if (state.isPlaying || state.isUserScrubbing || viewportWidthPx <= 0) return@LaunchedEffect
        val curTime = currentTimeSecProvider()
        val playheadPx = (timelineStartPaddingDp.value * density) + (curTime * state.pixelsPerSec * density)
        val isAtEnd = state.totalDurationSec > 0f && curTime >= state.totalDurationSec - 0.08f
        if (isAtEnd) {
            val targetScroll = (playheadPx - viewportWidthPx + timelineEndPaddingDp.value * density + 16 * density).coerceAtLeast(0f).toInt()
            timelineScrollState.animateScrollTo(targetScroll)
        } else if (curTime <= 0.05f) {
            timelineScrollState.animateScrollTo(0)
        } else if (playheadPx < timelineScrollState.value || playheadPx > timelineScrollState.value + viewportWidthPx) {
            val targetScroll = (playheadPx - viewportWidthPx * 0.35f).coerceAtLeast(0f).toInt()
            timelineScrollState.scrollTo(targetScroll)
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // ── Top Row: Timecode + Zoom + Transport Actions ─────────────────────
        TimelineTopBar(
            state = state,
            actions = actions.copy(onZoomToFit = {
                // Fit the whole project into the visible viewport
                if (viewportWidthPx > 0 && state.totalDurationSec > 0.1f) {
                    val usableDp = viewportWidthPx / density - 32f
                    pendingScrollPx = 0
                    actions.onZoomChange((usableDp / state.totalDurationSec).coerceIn(FCP_MIN_PPS, FCP_MAX_PPS))
                }
            }),
            currentTimeSecProvider = currentTimeSecProvider
        )
        // ── Middle: Flat Style Unified Timeline (Synchronized ruler & clips) ───
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (state.customAudio != null) 112.dp else 86.dp)
                .onSizeChanged { viewportWidthPx = it.width }
                // Two-finger pinch zoom (observed on the Initial pass so clip drags/scroll never fight it).
                // Single-finger input is untouched; once a second finger lands we consume so scroll/drag pause.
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
                                        val centroidX = event.calculateCentroid(useCurrent = true).x
                                        val startPx = 16f * density
                                        // timeline second currently under the fingers; keep it there after zoom
                                        val anchorSec = ((timelineScrollState.value + centroidX - startPx) / (oldPps * density)).coerceAtLeast(0f)
                                        pendingScrollPx = (anchorSec * newPps * density + startPx - centroidX).toInt().coerceAtLeast(0)
                                        actionsLatest.onZoomChange(newPps)
                                    }
                                }
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            } else if (pinching) {
                                // one finger left after pinch: swallow the rest so the clip row doesn't jump-scroll
                                event.changes.forEach { it.consume() }
                            }
                        } while (event.changes.any { it.pressed })
                    }
                }
                .horizontalScroll(timelineScrollState)
        ) {
            Box(
                modifier = Modifier
                    .width(totalContentWidthDp)
                    .fillMaxHeight()
            ) {
                // 1. Time Ruler (Draggable & Tappable to scrub playhead anywhere)
                TimelineRulerLane(
                    totalDurationSec = state.totalDurationSec,
                    pixelsPerSec = state.pixelsPerSec,
                    timelineStartPaddingDp = timelineStartPaddingDp,
                    onScrubStart = actions.onScrubStart,
                    onScrubSec = actions.onScrubSec,
                    onScrubEnd = actions.onScrubEnd
                )
                // Video End Boundary Vertical Guide extending through clips
                Box(
                    modifier = Modifier
                        .offset(x = timelineStartPaddingDp + (state.totalDurationSec * state.pixelsPerSec).dp, y = 18.dp)
                        .width(1.5.dp)
                        .height(if (state.customAudio != null) 84.dp else 56.dp)
                        .background(Color(0xFFEF4444).copy(alpha = 0.4f))
                )
                // 2. Video Clips Track Lane
                Row(
                    modifier = Modifier
                        .offset(x = timelineStartPaddingDp, y = 18.dp)
                        .height(56.dp),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    state.timelineSpans.forEach { span ->
                        val clip = span.clip
                        key(clip.id) {
                            TimelineClipCard(
                                span = span,
                                isSelected = clip.id == state.selectedId,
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
                                        // Swap Right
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
                                        // Swap Left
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
                                currentTimeSecProvider = currentTimeSecProvider
                            )
                        }
                    }

                    // ══════════════════════════════════════════════════════════════════
                    // Quick Append Media Tile at End of Timeline (Extend Video)
                    // ══════════════════════════════════════════════════════════════════
                    val timelineColors = LocalOscellionColors.current
                    Box(
                        modifier = Modifier
                            .padding(start = 10.dp, end = 40.dp)
                            .size(width = 58.dp, height = 54.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(timelineColors.inputBg, RoundedCornerShape(10.dp))
                            .border(0.75.dp, timelineColors.cardBorder, RoundedCornerShape(10.dp))
                            .clickable {
                                SoundManager.playTap(context)
                                actions.onAddClip()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Lucide.Plus,
                                contentDescription = "Add Media",
                                tint = timelineColors.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Add",
                                color = timelineColors.textMain,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                // 2a. Interactive Transition Badges Centered on Cut Boundaries
                TimelineTransitionBadges(
                    timelineSpans = state.timelineSpans,
                    activeTransitionClipId = state.activeTransitionClipId,
                    pixelsPerSec = state.pixelsPerSec,
                    timelineStartPaddingDp = timelineStartPaddingDp,
                    onEditTransition = actions.onEditTransition,
                    selectedClipId = state.selectedId
                )
                // 2b. Custom Soundtrack Lane (Positioned directly under Video Clips Track)
                if (state.customAudio != null) {
                    TimelineAudioTrackLane(
                        customAudio = state.customAudio,
                        totalDurationSec = state.totalDurationSec,
                        pixelsPerSec = state.pixelsPerSec,
                        timelineStartPaddingDp = timelineStartPaddingDp,
                        onOpenAudioTab = actions.onOpenAudioTab,
                        onTrimChange = actions.onAudioTrimChange,
                        onTrimStart = actions.onAudioTrimCommit
                    )
                }
                // 3. Apple-Style Draggable Playhead Marker & Needle
                TimelinePlayheadNeedle(
                    currentTimeSecProvider = currentTimeSecProvider,
                    totalDurationSec = state.totalDurationSec,
                    pixelsPerSec = state.pixelsPerSec,
                    timelineStartPaddingDp = timelineStartPaddingDp,
                    isUserScrubbing = state.isUserScrubbing,
                    onScrubStart = actions.onScrubStart,
                    onScrubSec = actions.onScrubSec,
                    onScrubEnd = actions.onScrubEnd
                )
            }
        }
        // ── Bottom: Tactile Rotary Jog Wheel for buttery smooth frame scrubbing ─────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TimelineJogWheel(
                totalDurationSec = state.totalDurationSec,
                currentTimeSecProvider = currentTimeSecProvider,
                onScrubStart = actions.onScrubStart,
                onScrubSec = actions.onScrubSec,
                onScrubEnd = actions.onScrubEnd
            )
        }
    }
}
// ============================================================================
// COLOR TAB CONTENT (Exposure, Contrast, Saturation, Temperature, Tint, LUTs)
// ============================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FcpColorSliderRow(
    // Backed by AppleSlider component
    title: String,
    icon: ImageVector,
    value: Float,
    defaultValue: Float = 0f,
    valueRange: ClosedFloatingPointRange<Float>,
    isBipolar: Boolean = false,
    formatValue: (Float) -> String,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (() -> Unit)? = null,
    gradientColors: List<Color>? = null
) {
    val colors = LocalOscellionColors.current
    val haptic = LocalHapticFeedback.current
    val sliderKey = remember { java.util.UUID.randomUUID().toString() }
    val isModified = abs(value - defaultValue) > 0.05f
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .focusSliderContainer(
                sliderId = sliderKey,
                isDark = colors.isDark,
                cornerRadius = 14.dp,
                horizontalPadding = 8.dp,
                verticalPadding = 5.dp
            ),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Label + Value + Reset
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (isModified) colors.primary else colors.textMuted,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = title,
                    fontSize = 12.sp,
                    color = colors.textMain,
                    fontWeight = FontWeight.Medium
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isModified) {
                    Box(
                        modifier = Modifier
                            .editorChromeFadeOnScrub()
                            .size(20.dp)
                            .clip(CircleShape)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onValueChange(defaultValue)
                                onValueChangeFinished?.invoke()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Lucide.RotateCcw,
                            contentDescription = "Reset $title",
                            tint = colors.textMuted,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            if (isModified) colors.primary.copy(alpha = 0.12f)
                            else if (colors.isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9)
                        )
                        .clickable(
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() }
                        ) {
                            if (isModified) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onValueChange(defaultValue)
                                onValueChangeFinished?.invoke()
                            }
                        }
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = formatValue(value),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isModified) colors.primary else colors.textMuted,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
        // Tactile Precision Slider via AppleSlider
        val gradColors = gradientColors ?: listOf(colors.primary, Color(0xFF38BDF8))
        AppleSlider(
            value = value,
            sliderId = sliderKey,
            onValueChange = { newVal ->
                val span = valueRange.endInclusive - valueRange.start
                val snapZone = span * 0.035f
                val finalVal = if (abs(newVal - defaultValue) < snapZone) {
                    if (value != defaultValue) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    defaultValue
                } else newVal
                onValueChange(finalVal)
            },
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
            gradientColors = gradColors,
            trackHeight = 6.dp,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
// ============================================================================
// MINIMALIST ZOOM SLIDER (No background, clean thin blue line, ChromaStudio bevel knob)
// ============================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FcpPreviewZoomSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (() -> Unit)? = null,
    onInteractingChange: ((Boolean) -> Unit)? = null,
    valueRange: ClosedFloatingPointRange<Float> = 0.5f..4.0f,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    AppleSlider(
        value = value,
        sliderId = "PreviewZoom",
        onValueChange = { newVal ->
            val finalVal = if (abs(newVal - 1.0f) < 0.04f) {
                if (abs(value - 1.0f) >= 0.04f) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                1.0f
            } else newVal
            onValueChange(finalVal)
        },
        onValueChangeFinished = onValueChangeFinished,
        onInteractingChange = onInteractingChange,
        valueRange = valueRange,
        gradientColors = listOf(Color(0xFF2997FF), Color(0xFF0071E3)),
        trackHeight = 4.dp,
        modifier = modifier
    )
}

@Composable
internal fun ColorTabContent(
    selectedClip: FcpClip?,
    previewBitmap: Bitmap? = null,
    onUpdateClip: (FcpClip) -> Unit,
    onCommitClipChange: () -> Unit = {},
    onApplyToAllClips: () -> Unit = {},
    focusSection: FcpColorFocusSection = FcpColorFocusSection.ADJUSTMENTS,
    allowFiltersTab: Boolean = true,
    defaultSlotSpec: com.chroma.studio.model.VideoTemplateSlotSpec? = null
) {
    val colors = LocalOscellionColors.current
    val haptic = LocalHapticFeedback.current
    var activeColorSubTab by remember(focusSection, allowFiltersTab) {
        mutableStateOf(if (allowFiltersTab) focusSection else FcpColorFocusSection.ADJUSTMENTS)
    }
    if (selectedClip == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Select a clip to grade color", color = colors.textMuted, fontSize = 12.sp)
        }
        return
    }
    val isAnyModified = abs(selectedClip.brightness) > 0.05f ||
            abs(selectedClip.exposure) > 0.05f ||
            abs(selectedClip.highlights) > 0.05f ||
            abs(selectedClip.shadows) > 0.05f ||
            abs(selectedClip.contrast - 100f) > 0.05f ||
            abs(selectedClip.saturation - 100f) > 0.05f ||
            abs(selectedClip.temperature) > 0.05f ||
            abs(selectedClip.tint) > 0.05f ||
            selectedClip.vignette > 0.05f ||
            selectedClip.sharpen > 0.05f
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Segmented Filters / Adjust Header + Reset & Apply All
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (allowFiltersTab) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(colors.inputBg)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        listOf(
                            FcpColorFocusSection.FILTERS to "Filters",
                            FcpColorFocusSection.ADJUSTMENTS to "Adjust"
                        ).forEach { (sec, label) ->
                            val active = activeColorSubTab == sec
                            Box(
                                modifier = Modifier
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (active) colors.cardSurfaceElevated else Color.Transparent)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        activeColorSubTab = sec
                                    }
                                    .padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) colors.textMain else colors.textMuted
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Basic Adjustments",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textMain
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isAnyModified || (allowFiltersTab && selectedClip.lut != FcpLutPreset.NONE)) {
                        Box(
                            modifier = Modifier
                                .height(28.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(colors.inputBg)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val def = defaultSlotSpec
                                    onUpdateClip(
                                        selectedClip.copy(
                                            brightness = def?.brightness ?: 0f,
                                            exposure = def?.exposure ?: 0f,
                                            highlights = def?.highlights ?: 0f,
                                            shadows = def?.shadows ?: 0f,
                                            contrast = def?.contrast ?: 100f,
                                            saturation = def?.saturation ?: 100f,
                                            temperature = def?.temperature ?: selectedClip.temperature.takeIf { !allowFiltersTab } ?: 0f,
                                            tint = def?.tint ?: selectedClip.tint.takeIf { !allowFiltersTab } ?: 0f,
                                            vignette = def?.vignette ?: selectedClip.vignette.takeIf { !allowFiltersTab } ?: 0f,
                                            sharpen = def?.sharpen ?: selectedClip.sharpen.takeIf { !allowFiltersTab } ?: 0f,
                                            lut = if (allowFiltersTab) FcpLutPreset.NONE else selectedClip.lut
                                        )
                                    )
                                    onCommitClipChange()
                                }
                                .padding(horizontal = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Reset", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textMuted)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .height(28.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(colors.primary)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onApplyToAllClips()
                            }
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Lucide.CheckCheck, contentDescription = "Apply to all clips", tint = colors.onPrimary, modifier = Modifier.size(12.dp))
                            Text("Apply All", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.onPrimary)
                        }
                    }
                }
            }
        }

        if (allowFiltersTab && activeColorSubTab == FcpColorFocusSection.FILTERS) {
            item {
                val allLuts = FcpLutPreset.entries.toList()
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    allLuts.chunked(3).forEach { rowLuts ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowLuts.forEach { preset ->
                                val isSelected = selectedClip.lut == preset
                                val presetMatrix = remember(preset) {
                                    val gm = buildFcpColorMatrix(0f, 100f, 100f, 0f, 0f, preset)
                                    androidx.compose.ui.graphics.ColorMatrix(gm.array)
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(66.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .border(
                                            width = if (isSelected) 2.dp else 0.75.dp,
                                            color = if (isSelected) colors.primary else colors.glassBorder,
                                            shape = RoundedCornerShape(9.dp)
                                        )
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onUpdateClip(selectedClip.copy(lut = preset))
                                            onCommitClipChange()
                                            ToastManager.showToast("Filter: ${preset.label}")
                                        }
                                ) {
                                    if (previewBitmap != null) {
                                        Image(
                                            bitmap = previewBitmap.asImageBitmap(),
                                            contentDescription = preset.label,
                                            contentScale = ContentScale.Crop,
                                            colorFilter = androidx.compose.ui.graphics.ColorFilter.colorMatrix(presetMatrix),
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else if (selectedClip.uri != Uri.EMPTY) {
                                        coil.compose.AsyncImage(
                                            model = selectedClip.uri,
                                            contentDescription = preset.label,
                                            contentScale = ContentScale.Crop,
                                            colorFilter = androidx.compose.ui.graphics.ColorFilter.colorMatrix(presetMatrix),
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Brush.linearGradient(preset.colors))
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(Color.Transparent, Color(0xCC000000))
                                                )
                                            )
                                    )
                                    Text(
                                        text = preset.label,
                                        color = if (isSelected) colors.primary else Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(horizontal = 6.dp, vertical = 5.dp)
                                    )
                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(4.dp)
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(colors.primary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Lucide.Check, contentDescription = "Selected", tint = colors.onPrimary, modifier = Modifier.size(10.dp))
                                        }
                                    }
                                }
                            }
                            repeat(3 - rowLuts.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        } else {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Brightness (Balanced Luminance Lift)
                    FcpColorSliderRow(
                        title = "Brightness",
                        icon = Lucide.Sun,
                        value = selectedClip.brightness,
                        defaultValue = 0f,
                        valueRange = -50f..50f,
                        isBipolar = true,
                        formatValue = { v ->
                            val iv = v.toInt()
                            if (iv > 0) "+$iv%" else if (iv < 0) "$iv%" else "0%"
                        },
                        onValueChange = { onUpdateClip(selectedClip.copy(brightness = it)) },
                        onValueChangeFinished = onCommitClipChange,
                        gradientColors = listOf(Color(0xFF64748B), Color(0xFFE2E8F0), Color(0xFFFFFFFF))
                    )
                    // Highlights (Upper Tonal Detail & Recovery)
                    FcpColorSliderRow(
                        title = "Highlights",
                        icon = Lucide.Sparkles,
                        value = selectedClip.highlights,
                        defaultValue = 0f,
                        valueRange = -50f..50f,
                        isBipolar = true,
                        formatValue = { v ->
                            val iv = v.toInt()
                            if (iv > 0) "+$iv%" else if (iv < 0) "$iv%" else "0%"
                        },
                        onValueChange = { onUpdateClip(selectedClip.copy(highlights = it)) },
                        onValueChangeFinished = onCommitClipChange,
                        gradientColors = listOf(Color(0xFF475569), Color(0xFFFDE68A), Color(0xFFFFFFFF))
                    )
                    // Shadows (Dark Detail Recovery)
                    FcpColorSliderRow(
                        title = "Shadows",
                        icon = Lucide.Contrast,
                        value = selectedClip.shadows,
                        defaultValue = 0f,
                        valueRange = -50f..50f,
                        isBipolar = true,
                        formatValue = { v ->
                            val iv = v.toInt()
                            if (iv > 0) "+$iv%" else if (iv < 0) "$iv%" else "0%"
                        },
                        onValueChange = { onUpdateClip(selectedClip.copy(shadows = it)) },
                        onValueChangeFinished = onCommitClipChange,
                        gradientColors = listOf(Color(0xFF090D16), Color(0xFF334155), Color(0xFF94A3B8))
                    )
                    // Exposure (Sunlight Lux Multi-stop Gradient)
                    FcpColorSliderRow(
                        title = "Exposure",
                        icon = Lucide.Sun,
                        value = selectedClip.exposure,
                        defaultValue = 0f,
                        valueRange = -50f..50f,
                        isBipolar = true,
                        formatValue = { v ->
                            val iv = v.toInt()
                            if (iv > 0) "+$iv%" else if (iv < 0) "$iv%" else "0%"
                        },
                        onValueChange = { onUpdateClip(selectedClip.copy(exposure = it)) },
                        onValueChangeFinished = onCommitClipChange,
                        gradientColors = listOf(Color(0xFFD97706), Color(0xFFF59E0B), Color(0xFFFEF08A))
                    )
                    // Contrast (Deep Indigo / Violet Multi-stop Gradient)
                    FcpColorSliderRow(
                        title = "Contrast",
                        icon = Lucide.Contrast,
                        value = selectedClip.contrast,
                        defaultValue = 100f,
                        valueRange = 50f..150f,
                        isBipolar = false,
                        formatValue = { "${it.toInt()}%" },
                        onValueChange = { onUpdateClip(selectedClip.copy(contrast = it)) },
                        onValueChangeFinished = onCommitClipChange,
                        gradientColors = listOf(Color(0xFF4338CA), Color(0xFF6366F1), Color(0xFFA5B4FC))
                    )
                    // Saturation (Chromatic Spectrum Multi-stop Gradient)
                    FcpColorSliderRow(
                        title = "Saturation",
                        icon = Lucide.Droplet,
                        value = selectedClip.saturation,
                        defaultValue = 100f,
                        valueRange = 0f..200f,
                        isBipolar = false,
                        formatValue = { "${it.toInt()}%" },
                        onValueChange = { onUpdateClip(selectedClip.copy(saturation = it)) },
                        onValueChangeFinished = onCommitClipChange,
                        gradientColors = listOf(Color(0xFF64748B), Color(0xFF06B6D4), Color(0xFF10B981), Color(0xFFF59E0B), Color(0xFFF43F5E))
                    )
                    if (allowFiltersTab) {
                        // Temperature (Bipolar Arctic Blue to Sunset Amber)
                        FcpColorSliderRow(
                            title = "Temperature",
                            icon = Lucide.SlidersHorizontal,
                            value = selectedClip.temperature,
                            defaultValue = 0f,
                            valueRange = -50f..50f,
                            isBipolar = true,
                            formatValue = { v ->
                                val iv = v.toInt()
                                if (iv > 0) "+$iv Warm" else if (iv < 0) "$iv Cool" else "0 (Neutral)"
                            },
                            onValueChange = { onUpdateClip(selectedClip.copy(temperature = it)) },
                            onValueChangeFinished = onCommitClipChange,
                            gradientColors = listOf(Color(0xFF0284C7), Color(0xFF38BDF8), Color(0xFFF8FAFC), Color(0xFFF59E0B), Color(0xFFEA580C))
                        )
                        // Tint (Bipolar Mint Emerald to Vivid Magenta)
                        FcpColorSliderRow(
                            title = "Tint",
                            icon = Lucide.Sparkles,
                            value = selectedClip.tint,
                            defaultValue = 0f,
                            valueRange = -50f..50f,
                            isBipolar = true,
                            formatValue = { v ->
                                val iv = v.toInt()
                                if (iv > 0) "+$iv Magenta" else if (iv < 0) "$iv Green" else "0 (Neutral)"
                            },
                            onValueChange = { onUpdateClip(selectedClip.copy(tint = it)) },
                            onValueChangeFinished = onCommitClipChange,
                            gradientColors = listOf(Color(0xFF059669), Color(0xFF34D399), Color(0xFFF8FAFC), Color(0xFFE879F9), Color(0xFFC026D3))
                        )
                        // Vignette (Dark Cinema Rim)
                        FcpColorSliderRow(
                            title = "Vignette",
                            icon = Lucide.CircleDot,
                            value = selectedClip.vignette,
                            defaultValue = 0f,
                            valueRange = 0f..100f,
                            isBipolar = false,
                            formatValue = { "${it.toInt()}%" },
                            onValueChange = { onUpdateClip(selectedClip.copy(vignette = it)) },
                            onValueChangeFinished = onCommitClipChange,
                            gradientColors = listOf(Color(0xFF475569), Color(0xFF1E293B), Color(0xFF0F172A))
                        )
                        // Sharpen / Detail (Unsharp Edge Clarity)
                        FcpColorSliderRow(
                            title = "Sharpen / Clarity",
                            icon = Lucide.Sparkles,
                            value = selectedClip.sharpen,
                            defaultValue = 0f,
                            valueRange = 0f..100f,
                            isBipolar = false,
                            formatValue = { "${it.toInt()}%" },
                            onValueChange = { onUpdateClip(selectedClip.copy(sharpen = it)) },
                            onValueChangeFinished = onCommitClipChange,
                            gradientColors = listOf(Color(0xFF0284C7), Color(0xFF38BDF8), Color(0xFF93C5FD))
                        )
                    }
                }
            }
        }
    }
}
// ============================================================================
// AUDIO TAB CONTENT (Dialogue Gain, Voice Isolation, Waveform)
// ============================================================================
/** Soundtrack trim bar (drag handles) + play/pause previewer with live scrub. */
@Composable
private fun AudioTrimControlBlock(
    audio: FcpCustomAudio,
    isPreviewing: Boolean,
    previewPosSec: Float,
    onTogglePreview: () -> Unit,
    onSeekPreview: (Float) -> Unit,
    onTrimChange: (Float, Float) -> Unit,
    onTrimStart: () -> Unit
) {
    val colors = LocalOscellionColors.current
    val haptic = LocalHapticFeedback.current
    val total = audio.durationSec.coerceAtLeast(1f)
    val latest by rememberUpdatedState(audio)
    val seekCb by rememberUpdatedState(onSeekPreview)
    val trimCb by rememberUpdatedState(onTrimChange)
    val waveform = remember {
        FloatArray(160) { i -> ((Math.sin(i * 0.37) * 0.4 + Math.cos(i * 0.19) * 0.3 + 0.75).toFloat()).coerceIn(0.18f, 1f) }
    }
    val accent = colors.primary
    val inactiveBarColor = colors.textMuted.copy(alpha = 0.24f)
    val playheadColor = colors.textMain
    val isTrimmed = audio.trimStartSec > 0.05f || (audio.durationSec - audio.effectiveTrimEndSec) > 0.05f

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.inputBg)
                .border(0.5.dp, colors.cardBorder, RoundedCornerShape(10.dp))
                .pointerInput(total) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val grab = 24.dp.toPx()
                        val a0 = latest
                        val sx = a0.trimStartSec / total * w
                        val ex = a0.effectiveTrimEndSec / total * w
                        val mode = when {
                            abs(down.position.x - sx) <= grab && abs(down.position.x - sx) <= abs(down.position.x - ex) -> 1
                            abs(down.position.x - ex) <= grab -> 2
                            else -> 0
                        }
                        if (mode != 0) { onTrimStart(); haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                        fun apply(x: Float) {
                            val sec = (x / w * total).coerceIn(0f, total)
                            val a = latest
                            when (mode) {
                                1 -> trimCb(sec, a.effectiveTrimEndSec)
                                2 -> trimCb(a.trimStartSec, sec)
                                else -> seekCb((sec - a.trimStartSec).coerceIn(0f, a.trimmedLengthSec))
                            }
                        }
                        apply(down.position.x)
                        down.consume()
                        do {
                            val ev = awaitPointerEvent()
                            val c = ev.changes.firstOrNull() ?: break
                            if (c.pressed) { apply(c.position.x); c.consume() }
                        } while (ev.changes.any { it.pressed })
                    }
                }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val step = 3.dp.toPx()
                val n = (size.width / step).toInt()
                val sx = audio.trimStartSec / total * size.width
                val ex = audio.effectiveTrimEndSec / total * size.width
                for (i in 0 until n) {
                    val x = i * step + step / 2f
                    val h = size.height * 0.68f * waveform[(i * waveform.size / n.coerceAtLeast(1)).coerceIn(0, waveform.size - 1)]
                    drawLine(
                        color = if (x in sx..ex) accent.copy(alpha = 0.88f) else inactiveBarColor,
                        start = Offset(x, (size.height - h) / 2f),
                        end = Offset(x, (size.height + h) / 2f),
                        strokeWidth = 1.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                drawRect(accent.copy(alpha = 0.08f), Offset(sx, 0f), Size((ex - sx).coerceAtLeast(0f), size.height))
                drawRoundRect(accent, Offset(sx - 2.dp.toPx(), 4.dp.toPx()), Size(4.dp.toPx(), size.height - 8.dp.toPx()), CornerRadius(2.dp.toPx()))
                drawRoundRect(accent, Offset(ex - 2.dp.toPx(), 4.dp.toPx()), Size(4.dp.toPx(), size.height - 8.dp.toPx()), CornerRadius(2.dp.toPx()))
                val px = (audio.trimStartSec + previewPosSec) / total * size.width
                drawLine(playheadColor, Offset(px, 0f), Offset(px, size.height), strokeWidth = 1.75.dp.toPx())
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(accent)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTogglePreview()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPreviewing) Lucide.Pause else Lucide.Play,
                        contentDescription = if (isPreviewing) "Pause Preview" else "Preview Audio",
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = "${formatTimecode(previewPosSec)} / ${formatTimecode(audio.trimmedLengthSec)}",
                    fontSize = 11.sp,
                    color = colors.textMain,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "${formatTimecode(audio.trimStartSec)} – ${formatTimecode(audio.effectiveTrimEndSec)}",
                    fontSize = 10.sp,
                    color = colors.textMuted,
                    fontFamily = FontFamily.Monospace
                )
                if (isTrimmed) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.inputBg)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTrimStart()
                                onTrimChange(0f, audio.durationSec)
                            }
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text("Reset", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = accent)
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioGroupedToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalOscellionColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = colors.textMain
            )
            Text(
                text = subtitle,
                fontSize = 10.5.sp,
                color = colors.textMuted
            )
        }
        SmallSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
internal fun AudioTabContent(
    gainDb: Float,
    onGainChange: (Float) -> Unit,
    voiceIsolation: Boolean,
    onVoiceIsolationChange: (Boolean) -> Unit,
    customAudio: FcpCustomAudio? = null,
    onAddAudioFile: () -> Unit = {},
    onPickDeviceAudio: () -> Unit = {},
    onExtractAudioFromVideo: () -> Unit = {},
    onAudioVolumeChange: (Float) -> Unit = {},
    onFadeInChange: (Float) -> Unit = {},
    onFadeOutChange: (Float) -> Unit = {},
    onMuteOriginalVideoChange: (Boolean) -> Unit = {},
    onLoopAudioChange: (Boolean) -> Unit = {},
    onRemoveCustomAudio: () -> Unit = {},
    isPlaying: Boolean = false,
    currentTimeSecProvider: () -> Float = { 0f },
    isAudioPreviewing: Boolean = false,
    audioPreviewPosSec: Float = 0f,
    onToggleAudioPreview: () -> Unit = {},
    onSeekAudioPreview: (Float) -> Unit = {},
    onAudioTrimChange: (Float, Float) -> Unit = { _, _ -> },
    onAudioTrimStart: () -> Unit = {},
    onAutoDuckingChange: (Boolean) -> Unit = {},
    onSelectCustomAudio: (FcpCustomAudio) -> Unit = {}
) {
    val colors = LocalOscellionColors.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // ── 1. COMPACT OUTPUT LEVEL MONITOR ─────────────────────────────
        item {
            val activeLevel = if (customAudio != null && customAudio.muteOriginalVideo) {
                customAudio.volume
            } else {
                val dialogueNorm = (1f + (gainDb / 20f)).coerceIn(0.15f, 1.4f)
                if (customAudio != null) maxOf(dialogueNorm, customAudio.volume) else dialogueNorm
            }
            WorkspaceSectionCard(
                title = "Output Levels",
                icon = Lucide.Activity,
                modifier = Modifier.editorChromeFadeOnScrub(),
                trailingContent = {
                    val live = isPlaying || isAudioPreviewing
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (live) colors.primary.copy(alpha = 0.14f) else colors.inputBg)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (live) "Live" else "Idle",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (live) colors.primary else colors.textMuted
                        )
                    }
                }
            ) {
                FcpStereoVuMeter(
                    isPlaying = isPlaying || isAudioPreviewing,
                    volumeNormalized = activeLevel
                )
            }
        }

        // ── 2. SOUNDTRACK & TRIM CONSOLE ────────────────────────────────
        item {
            WorkspaceSectionCard(
                title = "Soundtrack",
                icon = Lucide.Music,
                trailingContent = if (customAudio != null) {
                    {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.inputBg)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onAddAudioFile()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "Replace",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.primary
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEF4444).copy(alpha = 0.12f))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onRemoveCustomAudio()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Lucide.Trash2,
                                    contentDescription = "Remove soundtrack",
                                    tint = Color(0xFFEF4444),
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                } else null
            ) {
                if (customAudio == null) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.inputBg)
                                    .border(0.5.dp, colors.cardBorder, RoundedCornerShape(12.dp))
                                    .clickable { onAddAudioFile() }
                                    .padding(horizontal = 10.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colors.primary.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Lucide.Music, contentDescription = "Music Library", tint = colors.primary, modifier = Modifier.size(15.dp))
                                }
                                Column {
                                    Text("Music Library", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.textMain)
                                    Text("Trending catalog", fontSize = 10.sp, color = colors.textMuted)
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.inputBg)
                                    .border(0.5.dp, colors.cardBorder, RoundedCornerShape(12.dp))
                                    .clickable { onPickDeviceAudio() }
                                    .padding(horizontal = 10.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFF10B981).copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Lucide.Headphones, contentDescription = "Device Audio", tint = Color(0xFF10B981), modifier = Modifier.size(15.dp))
                                }
                                Column {
                                    Text("Device Audio", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.textMain)
                                    Text("MP3, M4A, WAV", fontSize = 10.sp, color = colors.textMuted)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.inputBg)
                                .border(0.5.dp, colors.cardBorder, RoundedCornerShape(12.dp))
                                .clickable { onExtractAudioFromVideo() }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.primary.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Lucide.Film, contentDescription = "Extract Audio", tint = colors.primary, modifier = Modifier.size(15.dp))
                            }
                            Column {
                                Text("Extract Audio from Video", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.textMain)
                                Text("Import soundtrack directly from a gallery clip", fontSize = 10.sp, color = colors.textMuted)
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Track Title & Source Tag (clean borderless row inside card)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .editorChromeFadeOnScrub(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.primary.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (customAudio.isExtractedFromVideo) Lucide.Film else Lucide.Music,
                                    contentDescription = "Audio track",
                                    tint = colors.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = customAudio.name,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textMain,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (customAudio.isExtractedFromVideo) "Extracted audio" else "Custom track",
                                    fontSize = 10.5.sp,
                                    color = colors.textMuted
                                )
                            }
                            if (customAudio.durationSec > 0f) {
                                Text(
                                    text = formatTimecode(customAudio.durationSec),
                                    fontSize = 10.5.sp,
                                    color = colors.textMuted,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }

                        // Integrated Waveform Trim & Preview Console
                        Box(modifier = Modifier.editorChromeFadeOnScrub()) {
                            AudioTrimControlBlock(
                                audio = customAudio,
                                isPreviewing = isAudioPreviewing,
                                previewPosSec = audioPreviewPosSec,
                                onTogglePreview = onToggleAudioPreview,
                                onSeekPreview = onSeekAudioPreview,
                                onTrimChange = onAudioTrimChange,
                                onTrimStart = onAudioTrimStart
                            )
                        }

                        HorizontalDivider(thickness = 0.5.dp, color = colors.cardBorder.copy(alpha = 0.65f))

                        // Full-Width Level & Fades
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            FcpColorSliderRow(
                                title = "Level",
                                icon = Lucide.Volume2,
                                value = customAudio.volume * 100f,
                                defaultValue = 100f,
                                valueRange = 0f..150f,
                                isBipolar = false,
                                formatValue = { v -> "${v.toInt()}%" },
                                onValueChange = { onAudioVolumeChange(it / 100f) },
                                gradientColors = listOf(colors.primary, colors.primary)
                            )
                            FcpColorSliderRow(
                                title = "Fade In",
                                icon = Lucide.TrendingUp,
                                value = customAudio.fadeInSec,
                                defaultValue = 0f,
                                valueRange = 0.0f..5.0f,
                                isBipolar = false,
                                formatValue = { String.format("%.1fs", it) },
                                onValueChange = onFadeInChange,
                                gradientColors = listOf(colors.primary, colors.primary)
                            )
                            FcpColorSliderRow(
                                title = "Fade Out",
                                icon = Lucide.TrendingDown,
                                value = customAudio.fadeOutSec,
                                defaultValue = 0f,
                                valueRange = 0.0f..5.0f,
                                isBipolar = false,
                                formatValue = { String.format("%.1fs", it) },
                                onValueChange = onFadeOutChange,
                                gradientColors = listOf(colors.primary, colors.primary)
                            )
                        }

                        HorizontalDivider(thickness = 0.5.dp, color = colors.cardBorder.copy(alpha = 0.65f))

                        // Inset Grouped Switches (no nested bordered boxes)
                        Column(
                            modifier = Modifier.editorChromeFadeOnScrub(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AudioGroupedToggleRow(
                                title = "Mute Original Audio",
                                subtitle = "Replace video sound with this track",
                                checked = customAudio.muteOriginalVideo,
                                onCheckedChange = onMuteOriginalVideoChange
                            )
                            HorizontalDivider(thickness = 0.5.dp, color = colors.cardBorder.copy(alpha = 0.45f))
                            AudioGroupedToggleRow(
                                title = "Loop Track",
                                subtitle = "Repeat across full timeline",
                                checked = customAudio.loopAudio,
                                onCheckedChange = onLoopAudioChange
                            )
                            HorizontalDivider(thickness = 0.5.dp, color = colors.cardBorder.copy(alpha = 0.45f))
                            AudioGroupedToggleRow(
                                title = "Auto Ducking",
                                subtitle = "Lower music -12 dB during speech",
                                checked = customAudio.autoDucking,
                                onCheckedChange = onAutoDuckingChange
                            )
                        }
                    }
                }
            }
        }

        // ── 3. ORIGINAL VIDEO AUDIO ─────────────────────────────────────
        item {
            val origMuted = customAudio?.muteOriginalVideo == true
            WorkspaceSectionCard(
                title = "Original Audio",
                icon = Lucide.Volume2,
                trailingContent = if (origMuted) {
                    {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xFFF59E0B).copy(alpha = 0.14f))
                                .clickable { onMuteOriginalVideoChange(false) }
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Muted · Tap to Mix",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFD97706)
                            )
                        }
                    }
                } else null
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FcpColorSliderRow(
                        title = "Dialogue Gain",
                        icon = Lucide.Volume2,
                        value = gainDb,
                        defaultValue = 0f,
                        valueRange = -20f..20f,
                        isBipolar = true,
                        formatValue = { v ->
                            val iv = v.toInt()
                            if (iv > 0) "+$iv dB" else if (iv < 0) "$iv dB" else "0 dB"
                        },
                        onValueChange = onGainChange,
                        gradientColors = listOf(colors.primary, colors.primary)
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = colors.cardBorder.copy(alpha = 0.55f))
                    Box(modifier = Modifier.editorChromeFadeOnScrub()) {
                        AudioGroupedToggleRow(
                            title = "Voice Isolation",
                            subtitle = "Reduce background noise",
                            checked = voiceIsolation,
                            onCheckedChange = {
                                onVoiceIsolationChange(it)
                                ToastManager.showToast(if (it) "Voice Isolation turned on" else "Voice Isolation turned off")
                            }
                        )
                    }
                }
            }
        }

        // ── 4. STUDIO SOUND EFFECTS (SFX) PADS ──────────────────────────
        item {
            Box(modifier = Modifier.editorChromeFadeOnScrub()) {
                FcpStudioSfxSoundboard(
                    onPreviewSfx = { sfx ->
                        val ok = com.chroma.studio.utils.FcpStudioAudioSynth.previewSfx(context, sfx)
                        if (!ok) {
                            try { SoundManager.playPop() } catch (_: Throwable) {}
                        }
                        ToastManager.showToast("Previewing: ${sfx.title}")
                    },
                    onInsertSfx = { sfx ->
                        val wavFile = com.chroma.studio.utils.FcpStudioAudioSynth.getOrCreateSfxWav(context, sfx)
                        if (wavFile != null && wavFile.exists()) {
                            val durSec = com.chroma.studio.utils.FcpStudioAudioSynth.parseSfxDurationSec(sfx.durationText)
                            val sfxTrack = FcpCustomAudio(
                                uri = Uri.fromFile(wavFile),
                                name = "SFX: ${sfx.title}",
                                durationSec = durSec,
                                volume = 1.0f,
                                isExtractedFromVideo = false,
                                muteOriginalVideo = false,
                                loopAudio = false,
                                trimStartSec = 0f,
                                trimEndSec = durSec
                            )
                            onSelectCustomAudio(sfxTrack)
                            com.chroma.studio.utils.FcpStudioAudioSynth.previewSfx(context, sfx)
                            ToastManager.showToast("${sfx.title} attached to audio mix")
                        } else {
                            ToastManager.showToast("Unable to synthesize SFX")
                        }
                    }
                )
            }
        }
    }
}
// ============================================================================
// EFFECTS TAB CONTENT (Visual Effects Library, Aurora Subject Mask, Speed)
// ============================================================================
@Composable
private fun FcpEffectThumbnailCard(
    effect: FcpVisualEffect,
    isSelected: Boolean,
    previewBitmap: Bitmap?,
    onClick: () -> Unit
) {
    val colors = LocalOscellionColors.current
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) colors.primary else colors.glassBorder,
        animationSpec = tween(150),
        label = "effectCardBorder"
    )
    Column(
        modifier = Modifier
            .width(88.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (isSelected) colors.primary.copy(alpha = 0.16f) else colors.glassBg)
            .border(if (isSelected) 2.dp else 1.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // 16:9 Thumbnail Viewport with actual video frame & visual effect simulation
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(topStart = 9.dp, topEnd = 9.dp))
                .background(colors.inputBg),
            contentAlignment = Alignment.Center
        ) {
            if (previewBitmap != null) {
                val colorFilter = remember(effect) {
                    when (effect) {
                        FcpVisualEffect.NOIR_CONTRAST -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
                        FcpVisualEffect.VHS_RETRO -> ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
                            0.9f, 0.1f, 0.1f, 0f, 10f,
                            0.1f, 0.95f, 0.1f, 0f, 15f,
                            0.1f, 0.1f, 0.75f, 0f, -5f,
                            0f, 0f, 0f, 1f, 0f
                        )))
                        FcpVisualEffect.FILM_GRAIN -> ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
                            1.05f, 0f, 0f, 0f, 12f,
                            0f, 1.0f, 0f, 0f, 8f,
                            0f, 0f, 0.92f, 0f, -6f,
                            0f, 0f, 0f, 1f, 0f
                        )))
                        else -> null
                    }
                }
                Image(
                    bitmap = previewBitmap.asImageBitmap(),
                    contentDescription = effect.label,
                    contentScale = ContentScale.Crop,
                    colorFilter = colorFilter,
                    modifier = Modifier.fillMaxSize()
                )
                // Overlay simulation matching FcpVisualEffectsOverlay
                when (effect) {
                    FcpVisualEffect.GLITCH -> {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            // Digital scanlines
                            for (y in 0 until h.toInt() step 6) {
                                drawLine(
                                    color = Color.Cyan.copy(alpha = 0.35f),
                                    start = Offset(0f, y.toFloat()),
                                    end = Offset(w, y.toFloat()),
                                    strokeWidth = 1.5f
                                )
                            }
                            // Chromatic slice bar
                            drawRect(
                                color = Color.Magenta.copy(alpha = 0.4f),
                                topLeft = Offset(0f, h * 0.35f),
                                size = Size(w, h * 0.15f)
                            )
                        }
                    }
                    FcpVisualEffect.CYBER_SCANLINE -> {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            for (y in 0 until h.toInt() step 5) {
                                drawLine(
                                    color = Color(0xFF00FFCC).copy(alpha = 0.40f),
                                    start = Offset(0f, y.toFloat()),
                                    end = Offset(w, y.toFloat()),
                                    strokeWidth = 1f
                                )
                            }
                            drawRect(
                                color = Color(0xFF0A84FF).copy(alpha = 0.12f),
                                size = Size(w, h)
                            )
                        }
                    }
        FcpVisualEffect.VHS_RETRO -> {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            for (y in 0 until h.toInt() step 5) {
                                drawLine(
                                    color = Color.Black.copy(alpha = 0.45f),
                                    start = Offset(0f, y.toFloat()),
                                    end = Offset(w, y.toFloat()),
                                    strokeWidth = 1f
                                )
                            }
                            drawRect(
                                color = Color.White.copy(alpha = 0.25f),
                                topLeft = Offset(0f, h * 0.7f),
                                size = Size(w, 2.5f)
                            )
                        }
                    }
                    FcpVisualEffect.FILM_GRAIN -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFF805A20).copy(alpha = 0.12f))
                        )
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val pts = 35
                            for (k in 0 until pts) {
                                val x = ((k * 37) % size.width.toInt()).toFloat()
                                val y = ((k * 59) % size.height.toInt()).toFloat()
                                drawCircle(
                                    color = if (k % 2 == 0) Color.White.copy(alpha = 0.3f) else Color.Black.copy(alpha = 0.35f),
                                    radius = 1.2f,
                                    center = Offset(x, y)
                                )
                            }
                        }
                    }
                    FcpVisualEffect.CINEMA_BLOOM -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            Color(0xFFFFF7ED).copy(alpha = 0.55f),
                                            Color(0xFFFDE68A).copy(alpha = 0.25f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                    }
                    FcpVisualEffect.PRISM_SPLIT -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color.Red.copy(alpha = 0.25f),
                                            Color.Transparent,
                                            Color.Cyan.copy(alpha = 0.30f)
                                        )
                                    )
                                )
                        )
                    }
                    FcpVisualEffect.VIGNETTE_MOOD -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.3f),
                                            Color.Black.copy(alpha = 0.75f)
                                        )
                                    )
                                )
                        )
                    }
                    FcpVisualEffect.NOIR_CONTRAST -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Black.copy(alpha = 0.15f),
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.35f)
                                        )
                                    )
                                )
                        )
                    }
                    FcpVisualEffect.ANAMORPHIC_FLARE -> {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val midY = size.height * 0.5f
                            drawLine(
                                brush = Brush.horizontalGradient(
                                    listOf(
                                        Color.Transparent,
                                        Color(0xFF38BDF8).copy(alpha = 0.85f),
                                        Color.White,
                                        Color(0xFF38BDF8).copy(alpha = 0.85f),
                                        Color.Transparent
                                    )
                                ),
                                start = Offset(0f, midY),
                                end = Offset(size.width, midY),
                                strokeWidth = 3f
                            )
                        }
                    }
                    FcpVisualEffect.NONE -> {}
                }
            } else {
                // Fallback stylized video frame with effect simulation
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xFF1E293B),
                                    Color(0xFF0F172A)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = effect.icon,
                        contentDescription = effect.label,
                        tint = if (isSelected) colors.primary else Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            // Bottom subtle scrim
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
                        )
                    )
            )
            // Top-right indicator if selected
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(3.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(colors.primary)
                )
            }
        }
        // Effect Title
        Text(
            text = effect.label,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) colors.primary else colors.textMain,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}
@Composable
internal fun EffectsTabContent(
    selectedAnimation: FcpClipAnimation,
    onSelectAnimation: (FcpClipAnimation) -> Unit,
    animationIntensity: Float,
    onAnimationIntensityChange: (Float) -> Unit,
    selectedEffect: FcpVisualEffect,
    onSelectEffect: (FcpVisualEffect) -> Unit,
    effectIntensity: Float,
    onIntensityChange: (Float) -> Unit,
    aiMaskEnabled: Boolean,
    onAiMaskToggle: (Boolean) -> Unit,
    bokehAperture: Float,
    onBokehChange: (Float) -> Unit,
    speed: Float,
    onSpeedChange: (Float) -> Unit,
    previewBitmap: Bitmap? = null
) {
    val colors = LocalOscellionColors.current
    val haptic = LocalHapticFeedback.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 0. CLIP MOTION EFFECTS (SHAKE, PULSE, ZOOM, JITTER)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FieldLabel("Clip Motion", value = if (selectedAnimation != FcpClipAnimation.NONE) selectedAnimation.label else "None")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .editorChromeFadeOnScrub()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FcpClipAnimation.entries.forEach { anim ->
                        val isSelected = selectedAnimation == anim
                        FcpAnimationThumbnailCard(
                            animation = anim,
                            isSelected = isSelected,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectAnimation(anim)
                            }
                        )
                    }
                }
                if (selectedAnimation != FcpClipAnimation.NONE) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusSliderContainer(
                                sliderId = "FcpAnimIntensity",
                                isDark = colors.isDark,
                                cornerRadius = 14.dp,
                                horizontalPadding = 8.dp,
                                verticalPadding = 5.dp
                            ),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${selectedAnimation.label} Amount",
                                fontSize = 11.5.sp,
                                color = colors.textMuted,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${(animationIntensity * 100).toInt()}%",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = Color(0xFFE11D48)
                            )
                        }
                        AppleSlider(
                            value = animationIntensity,
                            sliderId = "FcpAnimIntensity",
                            onValueChange = onAnimationIntensityChange,
                            valueRange = 0.1f..1.0f,
                            gradientColors = listOf(Color(0xFFE11D48), Color(0xFFFB7185)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(32.dp)
                        )
                    }
                }
            }
        }
        // 1. VISUAL EFFECTS CATALOG
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FieldLabel("Visual Effects", value = if (selectedEffect != FcpVisualEffect.NONE) selectedEffect.label else "None")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .editorChromeFadeOnScrub()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FcpVisualEffect.entries.forEach { eff ->
                        val isSelected = selectedEffect == eff
                        FcpEffectThumbnailCard(
                            effect = eff,
                            isSelected = isSelected,
                            previewBitmap = previewBitmap,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectEffect(eff)
                            }
                        )
                    }
                }
                if (selectedEffect != FcpVisualEffect.NONE) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusSliderContainer(
                                sliderId = "FcpEffectIntensity",
                                isDark = colors.isDark,
                                cornerRadius = 14.dp,
                                horizontalPadding = 8.dp,
                                verticalPadding = 5.dp
                            ),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Effect Amount",
                                fontSize = 11.5.sp,
                                color = colors.textMuted,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${(effectIntensity * 100).toInt()}%",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = colors.primary
                            )
                        }
                        AppleSlider(
                            value = effectIntensity,
                            sliderId = "FcpEffectIntensity",
                            onValueChange = onIntensityChange,
                            valueRange = 0.1f..1.0f,
                            gradientColors = listOf(Color(0xFF00CAE0), Color(0xFF38BDF8)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(32.dp)
                        )
                    }
                }
            }
        }
        // 2. Depth & Bokeh Subject Mask
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.inputBg)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .editorChromeFadeOnScrub(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Smart Subject Isolation", fontSize = 12.sp, color = colors.textMain, fontWeight = FontWeight.SemiBold)
                        Text("Segment foreground subject depth", fontSize = 10.sp, color = colors.textMuted)
                    }
                    SmallSwitch(
                        checked = aiMaskEnabled,
                        onCheckedChange = {
                            onAiMaskToggle(it)
                            ToastManager.showToast(if (it) "Subject Mask active" else "Subject Mask turned off")
                        }
                    )
                }
                if (aiMaskEnabled) {
                    FcpColorSliderRow(
                        title = "Aperture Depth Blur",
                        icon = Lucide.Camera,
                        value = bokehAperture,
                        defaultValue = 2.8f,
                        valueRange = 1.4f..16f,
                        isBipolar = false,
                        formatValue = { "f/${String.format("%.1f", it)}" },
                        onValueChange = onBokehChange,
                        gradientColors = listOf(Color(0xFF00CAE0), Color(0xFF38BDF8), Color(0xFFA855F7))
                    )
                }
            }
        }
        // 3. Ergonomic Speed Ramping & Precision Control
        item {
            FcpErgonomicSpeedSelector(
                currentSpeed = speed,
                onSpeedChange = onSpeedChange
            )
        }
    }
}
// ============================================================================
// TITLES TAB CONTENT & TYPOGRAPHY ENGINE (All 12 Fonts & Pro Presets)
// ============================================================================
@Composable
private fun FcpFontDropdownSelector(
    label: String,
    selectedFontAsset: String,
    onSelectFont: (String) -> Unit
) {
    val context = LocalContext.current
    val colors = LocalOscellionColors.current
    val haptic = LocalHapticFeedback.current
    var showDialog by remember { mutableStateOf(false) }
    val currentFontItem = remember(selectedFontAsset) {
        AllFcpFonts.find { it.fileName.equals(selectedFontAsset, ignoreCase = true) }
            ?: AllFcpFonts.first()
    }
    val currentFontFamily = remember(currentFontItem.fileName) {
        getFcpFontFamily(context, currentFontItem.fileName)
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, fontSize = 11.sp, color = colors.textMuted, fontWeight = FontWeight.Bold)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(colors.bg)
                .border(1.dp, colors.glassBorder, RoundedCornerShape(10.dp))
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    showDialog = true
                }
                .padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(colors.primary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Aa",
                            fontFamily = currentFontFamily,
                            color = colors.primary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column {
                        Text(
                            text = currentFontItem.name,
                            fontFamily = currentFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textMain
                        )
                        Text(
                            text = currentFontItem.category,
                            fontSize = 10.sp,
                            color = colors.textMuted
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Change", fontSize = 11.sp, color = colors.primary, fontWeight = FontWeight.SemiBold)
                    Icon(
                        imageVector = Lucide.ChevronDown,
                        contentDescription = "Select Font",
                        tint = colors.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
    // Modal Dialog showing all 12 fonts rendered in their actual typefaces
    if (showDialog) {
        Dialog(
            onDismissRequest = { showDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            com.chroma.studio.ui.components.ConfigureDialogEdgeToEdge(isDark = colors.isDark)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable { showDialog = false },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .heightIn(max = 520.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (colors.isDark) Color(0xFF1E212B) else Color(0xFFFFFFFF))
                        .border(1.dp, colors.glassBorder, RoundedCornerShape(20.dp))
                        .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {}
                        .padding(18.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Dialog Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Select Typography",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textMain
                                )
                                Text(
                                    text = "All 12 Fonts inside fonts/ folder",
                                    fontSize = 11.sp,
                                    color = colors.textMuted
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showDialog = false },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Lucide.X,
                                    contentDescription = "Close",
                                    tint = colors.textMain,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        // Scrollable List of all 12 fonts
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            items(AllFcpFonts) { fontItem ->
                                val isSelected = fontItem.fileName.equals(selectedFontAsset, ignoreCase = true)
                                val fontFamily = remember(fontItem.fileName) {
                                    getFcpFontFamily(context, fontItem.fileName)
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (isSelected) colors.primary.copy(alpha = 0.15f)
                                            else colors.bg
                                        )
                                        .border(
                                            width = if (isSelected) 1.5.dp else 0.5.dp,
                                            color = if (isSelected) colors.primary else colors.glassBorder,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectFont(fontItem.fileName)
                                            showDialog = false
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = fontItem.name,
                                                fontFamily = fontFamily,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) colors.primary else colors.textMain
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(colors.primary.copy(alpha = 0.10f))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = fontItem.category,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = colors.primary
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = fontItem.sampleText,
                                            fontFamily = fontFamily,
                                            fontSize = 13.sp,
                                            color = colors.textMuted
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Lucide.Check,
                                            contentDescription = "Selected",
                                            tint = colors.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
@Composable
private fun FcpTextLayerOverlay(
    layer: FcpTextLayer,
    isSelected: Boolean,
    currentTimeSecProvider: () -> Float = { 0f },
    isPlaying: Boolean = false,
    interactive: Boolean = true,
    onSelect: () -> Unit,
    onTransform: (dxDp: Float, dyDp: Float, zoomChange: Float, rotationDelta: Float) -> Unit,
    onDuplicate: () -> Unit = {},
    onDelete: () -> Unit = {}
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val primaryFont = remember(layer.primaryFontAsset) {
        getFcpFontFamily(context, layer.primaryFontAsset)
    }
    val scriptFont = remember(layer.scriptFontAsset) {
        getFcpFontFamily(context, layer.scriptFontAsset)
    }
    val colors = LocalOscellionColors.current
    val headlineBrush = remember(layer.isGradientText, layer.textColor, layer.secondaryTextColor) {
        if (layer.isGradientText) {
            Brush.linearGradient(listOf(layer.textColor, layer.secondaryTextColor))
        } else {
            SolidColor(layer.textColor)
        }
    }
    val shadowStyle = remember(layer.hasDropShadow) {
        if (layer.hasDropShadow) {
            androidx.compose.ui.graphics.Shadow(
                color = Color.Black.copy(alpha = 0.85f),
                offset = Offset(2f, 3f),
                blurRadius = 6f
            )
        } else null
    }
    val effectiveOpacity = remember(layer.opacity, layer.blendMode) {
        when (layer.blendMode) {
            "Screen" -> (layer.opacity * 0.9f).coerceIn(0.1f, 1f)
            "Overlay" -> (layer.opacity * 0.95f).coerceIn(0.1f, 1f)
            "Multiply" -> (layer.opacity * 0.85f).coerceIn(0.1f, 1f)
            "Add" -> layer.opacity
            else -> layer.opacity
        }
    }
    val hasActiveAnimation = layer.inAnimation != TextInAnimation.NONE ||
        layer.outAnimation != TextOutAnimation.NONE ||
        layer.comboAnimation != TextComboAnimation.NONE
    // Only allocate an active infinite animation ticker when this layer actually animates
    val previewProgress = if (hasActiveAnimation && !isPlaying) {
        val infiniteTransition = rememberInfiniteTransition(label = "textAnim_${layer.id}")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "textAnimProg_${layer.id}"
        ).value
    } else 0f
    val animDuration = layer.animationDurationSec.coerceIn(0.2f, 2.0f)
    // Typewriter text slicing
    val displayedPrimaryText = if (layer.inAnimation == TextInAnimation.TYPEWRITER) {
        val curT = if (isPlaying) currentTimeSecProvider() else (previewProgress * 3.5f)
        val inP = (curT / animDuration).coerceIn(0f, 1f)
        if (inP < 1f) {
            val len = (layer.primaryText.length * inP).toInt().coerceAtLeast(1)
            layer.primaryText.take(len)
        } else layer.primaryText
    } else {
        layer.primaryText
    }
    val baseDesignFontSp = canonicalPresetFontSp(layer.presetType)
    val graphicScale = computePresetGraphicScale(layer.fontSizeSp, layer.presetType)
    val presetLayer = remember(layer, baseDesignFontSp) {
        layer.copy(fontSizeSp = baseDesignFontSp)
    }
    var overlaySizePx by remember(layer.id) { mutableStateOf(androidx.compose.ui.unit.IntSize(200, 80)) }
    var isCornerResizing by remember(layer.id) { mutableStateOf(false) }
    val latestOnTransform by rememberUpdatedState(onTransform)
    val strokePx = remember(presetLayer.strokeWidthDp, density) {
        with(density) { presetLayer.strokeWidthDp.coerceIn(0f, 10f).dp.toPx() }
    }
    val resolvedTextAlign = when (layer.textAlignMode) {
        "Left" -> TextAlign.Start
        "Right" -> TextAlign.End
        else -> TextAlign.Center
    }

    @Composable
    fun CapCutStrokeFillText(
        text: String,
        fontFamily: FontFamily,
        fontWeight: FontWeight,
        fontSize: androidx.compose.ui.unit.TextUnit,
        letterSpacing: androidx.compose.ui.unit.TextUnit,
        fillStyle: TextStyle,
        textAlign: TextAlign = resolvedTextAlign
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (strokePx > 0.5f) {
                Text(
                    text = text,
                    fontFamily = fontFamily,
                    fontWeight = fontWeight,
                    fontSize = fontSize,
                    letterSpacing = letterSpacing,
                    textAlign = textAlign,
                    softWrap = false,
                    overflow = TextOverflow.Visible,
                    style = TextStyle(
                        color = layer.strokeColor,
                        drawStyle = Stroke(width = strokePx, join = StrokeJoin.Round, cap = StrokeCap.Round)
                    )
                )
            }
            Text(
                text = text,
                fontFamily = fontFamily,
                fontWeight = fontWeight,
                fontSize = fontSize,
                letterSpacing = letterSpacing,
                textAlign = textAlign,
                softWrap = false,
                overflow = TextOverflow.Visible,
                style = fillStyle
            )
        }
    }

    Box(
        modifier = Modifier
            .graphicsLayer {
                val effectiveTime = if (isPlaying) currentTimeSecProvider() else (previewProgress * 3.5f)
                val inProgress = (effectiveTime / animDuration).coerceIn(0f, 1f)
                val outStart = (3.5f - animDuration).coerceAtLeast(animDuration)
                val outProgress = if (effectiveTime >= outStart) {
                    ((effectiveTime - outStart) / animDuration).coerceIn(0f, 1f)
                } else 0f
                var animAlpha = 1.0f
                var animScaleX = 1.0f
                var animScaleY = 1.0f
                var animTransX = 0f
                var animTransY = 0f
                var animRotZ = 0f
                // Entrance Animation
                if (layer.inAnimation != TextInAnimation.NONE && inProgress < 1f) {
                    when (layer.inAnimation) {
                        TextInAnimation.FADE_IN -> {
                            animAlpha *= inProgress
                        }
                        TextInAnimation.SLIDE_UP -> {
                            animAlpha *= inProgress
                            animTransY += (1f - inProgress) * 45f
                        }
                        TextInAnimation.SLIDE_RIGHT -> {
                            animAlpha *= inProgress
                            animTransX -= (1f - inProgress) * 70f
                        }
                        TextInAnimation.ZOOM_IN -> {
                            animAlpha *= inProgress
                            val s = 0.35f + (0.65f * inProgress)
                            animScaleX *= s
                            animScaleY *= s
                        }
                        TextInAnimation.BOUNCE_IN -> {
                            animAlpha *= inProgress
                            val bounce = if (inProgress < 0.65f) {
                                (inProgress / 0.65f) * 1.18f
                            } else {
                                1.18f - ((inProgress - 0.65f) / 0.35f) * 0.18f
                            }
                            animScaleX *= bounce
                            animScaleY *= bounce
                        }
                        TextInAnimation.FLIP_IN -> {
                            animAlpha *= inProgress
                            animRotZ += (1f - inProgress) * 18f
                            animScaleY *= inProgress
                        }
                        TextInAnimation.GLITCH_IN -> {
                            animAlpha *= if (inProgress < 0.3f && ((inProgress * 20).toInt() % 2 == 0)) 0.2f else 1f
                            animTransX += (kotlin.math.sin(inProgress * 25f) * (1f - inProgress) * 14f)
                        }
                        TextInAnimation.NONE, TextInAnimation.TYPEWRITER -> {}
                    }
                }
                // Exit Animation
                if (layer.outAnimation != TextOutAnimation.NONE && outProgress > 0f) {
                    when (layer.outAnimation) {
                        TextOutAnimation.FADE_OUT -> {
                            animAlpha *= (1f - outProgress)
                        }
                        TextOutAnimation.SLIDE_DOWN -> {
                            animAlpha *= (1f - outProgress)
                            animTransY += outProgress * 45f
                        }
                        TextOutAnimation.SLIDE_LEFT -> {
                            animAlpha *= (1f - outProgress)
                            animTransX -= outProgress * 70f
                        }
                        TextOutAnimation.ZOOM_OUT -> {
                            animAlpha *= (1f - outProgress)
                            val s = 1f - (outProgress * 0.5f)
                            animScaleX *= s
                            animScaleY *= s
                        }
                        TextOutAnimation.BLUR_OUT -> {
                            animAlpha *= (1f - outProgress)
                            val s = 1f + (outProgress * 0.22f)
                            animScaleX *= s
                            animScaleY *= s
                        }
                        TextOutAnimation.FLIP_OUT -> {
                            animAlpha *= (1f - outProgress)
                            animScaleY *= (1f - outProgress)
                            animRotZ -= outProgress * 18f
                        }
                        TextOutAnimation.NONE -> {}
                    }
                }
                // Combo Loop Animation
                if (layer.comboAnimation != TextComboAnimation.NONE) {
                    val t = effectiveTime
                    when (layer.comboAnimation) {
                        TextComboAnimation.PULSE -> {
                            val p = 1f + 0.08f * kotlin.math.sin(t * 5f)
                            animScaleX *= p
                            animScaleY *= p
                        }
                        TextComboAnimation.WAVE_FLOAT -> {
                            animTransY += 6f * kotlin.math.sin(t * 4f)
                        }
                        TextComboAnimation.NEON_FLICKER -> {
                            if (((t * 12).toInt() % 11 == 0)) {
                                animAlpha *= 0.55f
                            }
                        }
                        TextComboAnimation.SHAKE -> {
                            animTransX += 2.5f * kotlin.math.sin(t * 30f)
                            animTransY += 2f * kotlin.math.cos(t * 26f)
                        }
                        TextComboAnimation.SWING -> {
                            animRotZ += 3.5f * kotlin.math.sin(t * 3.5f)
                        }
                        TextComboAnimation.HEARTBEAT -> {
                            val beat = kotlin.math.sin(t * 6f).coerceAtLeast(0f)
                            val s = 1f + (beat * beat * 0.14f)
                            animScaleX *= s
                            animScaleY *= s
                        }
                        TextComboAnimation.NONE -> {}
                    }
                }
                alpha = (effectiveOpacity * animAlpha).coerceIn(0f, 1f)
                scaleX = animScaleX
                scaleY = animScaleY
                translationX = animTransX.dp.toPx()
                translationY = animTransY.dp.toPx()
                rotationZ = layer.rotationDeg + animRotZ
            },
        contentAlignment = Alignment.Center
    ) {
        // Inner content box owns tap/pan/pinch gestures and pads 14.dp around the border when selected
        // so corner drag handles remain 100% inside parent hit-test bounds without competing gestures!
        Box(
            modifier = Modifier
                .onSizeChanged { overlaySizePx = it }
                .then(
                    if (isSelected) Modifier.padding(14.dp) else Modifier.padding(4.dp)
                )
                .then(
                    if (!interactive) Modifier
                    else Modifier
                        .pointerInput(layer.id) {
                            detectTapGestures(onTap = { onSelect() })
                        }
                        .pointerInput(layer.id) {
                            detectTransformGestures { _, pan, zoom, rotation ->
                                onSelect()
                                val dxDp = with(density) { pan.x.toDp().value }
                                val dyDp = with(density) { pan.y.toDp().value }
                                latestOnTransform(dxDp, dyDp, zoom, rotation)
                            }
                        }
                )
                .then(
                    if (isSelected) {
                        Modifier
                            .border(
                                width = if (isCornerResizing) 1.6.dp else 1.25.dp,
                                color = if (isCornerResizing) Color(0xFF00E5FF) else Color.White.copy(alpha = 0.92f),
                                shape = RoundedCornerShape(6.dp)
                            )
                            .padding(8.dp)
                    } else Modifier.padding(2.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
        // Measure preset unclipped at fixed canonical design units and scale atomically like an image
        Box(
            modifier = Modifier
                .layout { measurable, _ ->
                    val placeable = measurable.measure(Constraints())
                    val scaledW = kotlin.math.max(1, (placeable.width * graphicScale).roundToInt())
                    val scaledH = kotlin.math.max(1, (placeable.height * graphicScale).roundToInt())
                    layout(scaledW, scaledH) {
                        placeable.placeRelativeWithLayer(
                            x = ((scaledW - placeable.width) / 2f).roundToInt(),
                            y = ((scaledH - placeable.height) / 2f).roundToInt()
                        ) {
                            scaleX = graphicScale
                            scaleY = graphicScale
                        }
                    }
                }
                .then(
                    if (presetLayer.hasBackgroundPill && presetLayer.presetType != FcpTitlePresetType.SUBTITLE_CARD) {
                        Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(presetLayer.backgroundPillColor)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    } else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
        when (presetLayer.presetType) {
            FcpTitlePresetType.SCRIPT_HEADLINE -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(6.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        CapCutStrokeFillText(
                            text = displayedPrimaryText,
                            fontFamily = primaryFont,
                            fontWeight = FontWeight.Black,
                            fontSize = presetLayer.fontSizeSp.sp,
                            letterSpacing = presetLayer.letterSpacingSp.sp,
                            fillStyle = TextStyle(
                                brush = headlineBrush,
                                shadow = shadowStyle
                            )
                        )
                        if (presetLayer.scriptText.isNotBlank()) {
                            Text(
                                text = presetLayer.scriptText,
                                fontFamily = scriptFont,
                                fontSize = (presetLayer.fontSizeSp * 1.05f).sp,
                                color = presetLayer.accentColor,
                                softWrap = false,
                                overflow = TextOverflow.Visible,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .offset(x = (-8).dp, y = (-12).dp)
                                    .rotate(-7f),
                                style = TextStyle(
                                    shadow = shadowStyle ?: androidx.compose.ui.graphics.Shadow(
                                        color = Color.Black.copy(alpha = 0.85f),
                                        offset = Offset(2f, 2f),
                                        blurRadius = 4f
                                    )
                                )
                            )
                        }
                    }
                    if (presetLayer.subtitleText.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = presetLayer.subtitleText,
                            fontFamily = primaryFont,
                            fontSize = (presetLayer.fontSizeSp * 0.32f).coerceAtLeast(9f).sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.85f),
                            letterSpacing = (presetLayer.letterSpacingSp * 2.5f + 1f).sp,
                            textAlign = TextAlign.Center,
                            softWrap = false,
                            overflow = TextOverflow.Visible
                        )
                    }
                }
            }
            FcpTitlePresetType.GOLD_3D -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(6.dp)
                ) {
                    if (presetLayer.badgeText.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.Black.copy(alpha = 0.65f))
                                .padding(horizontal = 10.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = presetLayer.badgeText.uppercase(),
                                fontFamily = primaryFont,
                                fontSize = (presetLayer.fontSizeSp * 0.34f).coerceAtLeast(7f).sp,
                                fontWeight = FontWeight.Bold,
                                color = presetLayer.accentColor,
                                letterSpacing = (presetLayer.letterSpacingSp * 2f).sp,
                                softWrap = false,
                                overflow = TextOverflow.Visible
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                    Box(contentAlignment = Alignment.Center) {
                        val goldGrad = Brush.verticalGradient(
                            listOf(
                                Color(0xFFFFF9C4),
                                presetLayer.accentColor,
                                Color(0xFFF59E0B),
                                Color(0xFFB45309)
                            )
                        )
                        // Under-shadow 1
                        Text(
                            text = presetLayer.primaryText,
                            fontFamily = primaryFont,
                            fontWeight = FontWeight.Black,
                            fontSize = presetLayer.fontSizeSp.sp,
                            color = Color(0xFF261204),
                            letterSpacing = presetLayer.letterSpacingSp.sp,
                            softWrap = false,
                            overflow = TextOverflow.Visible,
                            modifier = Modifier.offset(x = 3.dp, y = 3.dp)
                        )
                        // Under-shadow 2
                        Text(
                            text = presetLayer.primaryText,
                            fontFamily = primaryFont,
                            fontWeight = FontWeight.Black,
                            fontSize = presetLayer.fontSizeSp.sp,
                            color = Color(0xFF78350F),
                            letterSpacing = presetLayer.letterSpacingSp.sp,
                            softWrap = false,
                            overflow = TextOverflow.Visible,
                            modifier = Modifier.offset(x = 1.5.dp, y = 1.5.dp)
                        )
                        // Front Metallic Gold / Gradient text
                        CapCutStrokeFillText(
                            text = presetLayer.primaryText,
                            fontFamily = primaryFont,
                            fontWeight = FontWeight.Black,
                            fontSize = presetLayer.fontSizeSp.sp,
                            letterSpacing = presetLayer.letterSpacingSp.sp,
                            fillStyle = TextStyle(brush = if (presetLayer.isGradientText) headlineBrush else goldGrad, shadow = shadowStyle)
                        )
                        // Signature crossover script
                        if (presetLayer.scriptText.isNotBlank()) {
                            Text(
                                text = presetLayer.scriptText,
                                fontFamily = scriptFont,
                                fontSize = (presetLayer.fontSizeSp * 0.95f).sp,
                                color = Color.White,
                                softWrap = false,
                                overflow = TextOverflow.Visible,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .rotate(-9f)
                                    .offset(y = 2.dp),
                                style = TextStyle(
                                    shadow = shadowStyle ?: androidx.compose.ui.graphics.Shadow(
                                        color = Color.Black.copy(alpha = 0.85f),
                                        offset = Offset(2f, 2f),
                                        blurRadius = 4f
                                    )
                                )
                            )
                        }
                    }
                    if (presetLayer.subtitleText.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = presetLayer.subtitleText,
                            fontFamily = primaryFont,
                            fontSize = (presetLayer.fontSizeSp * 0.3f).coerceAtLeast(9f).sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.9f),
                            letterSpacing = (presetLayer.letterSpacingSp * 2.5f + 1f).sp,
                            textAlign = TextAlign.Center,
                            softWrap = false,
                            overflow = TextOverflow.Visible
                        )
                    }
                }
            }
            FcpTitlePresetType.MODERN_FOLD -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(6.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = presetLayer.primaryText,
                            fontFamily = primaryFont,
                            fontWeight = FontWeight.Black,
                            fontSize = presetLayer.fontSizeSp.sp,
                            color = Color.Black.copy(alpha = 0.6f),
                            letterSpacing = presetLayer.letterSpacingSp.sp,
                            softWrap = false,
                            overflow = TextOverflow.Visible,
                            modifier = Modifier.offset(x = 2.dp, y = 3.dp)
                        )
                        CapCutStrokeFillText(
                            text = presetLayer.primaryText,
                            fontFamily = primaryFont,
                            fontWeight = FontWeight.Black,
                            fontSize = presetLayer.fontSizeSp.sp,
                            letterSpacing = presetLayer.letterSpacingSp.sp,
                            fillStyle = TextStyle(brush = headlineBrush, shadow = shadowStyle)
                        )
                    }
                    if (presetLayer.subtitleText.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = presetLayer.subtitleText,
                            fontFamily = primaryFont,
                            fontSize = (presetLayer.fontSizeSp * 0.32f).coerceAtLeast(9f).sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.8f),
                            letterSpacing = (presetLayer.letterSpacingSp * 2f + 1f).sp,
                            softWrap = false,
                            overflow = TextOverflow.Visible
                        )
                    }
                }
            }
            FcpTitlePresetType.DESIGN_CONTRAST -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(6.dp)
                ) {
                    CapCutStrokeFillText(
                        text = presetLayer.primaryText.uppercase(),
                        fontFamily = primaryFont,
                        fontWeight = FontWeight.Black,
                        fontSize = presetLayer.fontSizeSp.sp,
                        letterSpacing = (presetLayer.letterSpacingSp + 1f).sp,
                        fillStyle = TextStyle(brush = headlineBrush, shadow = shadowStyle)
                    )
                    if (presetLayer.scriptText.isNotBlank()) {
                        Text(
                            text = presetLayer.scriptText,
                            fontFamily = scriptFont,
                            fontSize = (presetLayer.fontSizeSp * 0.75f).sp,
                            color = presetLayer.accentColor,
                            softWrap = false,
                            overflow = TextOverflow.Visible,
                            modifier = Modifier.offset(y = (-4).dp),
                            style = TextStyle(shadow = shadowStyle)
                        )
                    }
                }
            }
            FcpTitlePresetType.BOXED_FRAME -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .border(2.dp, presetLayer.accentColor, RoundedCornerShape(2.dp))
                            .background(Color.Black.copy(alpha = 0.25f))
                            .padding(horizontal = 18.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CapCutStrokeFillText(
                            text = presetLayer.primaryText.uppercase(),
                            fontFamily = primaryFont,
                            fontWeight = FontWeight.Black,
                            fontSize = presetLayer.fontSizeSp.sp,
                            letterSpacing = (presetLayer.letterSpacingSp * 2f).sp,
                            fillStyle = TextStyle(brush = headlineBrush, shadow = shadowStyle)
                        )
                    }
                    if (presetLayer.subtitleText.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(Modifier.width(20.dp).height(1.dp).background(presetLayer.accentColor.copy(alpha = 0.7f)))
                            Text(
                                text = presetLayer.subtitleText.uppercase(),
                                fontFamily = primaryFont,
                                fontSize = (presetLayer.fontSizeSp * 0.32f).coerceAtLeast(8.5f).sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.9f),
                                letterSpacing = (presetLayer.letterSpacingSp * 2f + 1f).sp,
                                softWrap = false,
                                overflow = TextOverflow.Visible
                            )
                            Box(Modifier.width(20.dp).height(1.dp).background(presetLayer.accentColor.copy(alpha = 0.7f)))
                        }
                    }
                }
            }
            FcpTitlePresetType.ABSTRACT_BADGE -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(presetLayer.accentColor)
                            .shadow(6.dp, RoundedCornerShape(8.dp))
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = presetLayer.primaryText.uppercase(),
                            fontFamily = primaryFont,
                            fontWeight = FontWeight.Black,
                            fontSize = presetLayer.fontSizeSp.sp,
                            letterSpacing = presetLayer.letterSpacingSp.sp,
                            softWrap = false,
                            overflow = TextOverflow.Visible,
                            style = TextStyle(brush = headlineBrush)
                        )
                    }
                    if (presetLayer.subtitleText.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = presetLayer.subtitleText.uppercase(),
                            fontFamily = primaryFont,
                            fontSize = (presetLayer.fontSizeSp * 0.32f).coerceAtLeast(8.5f).sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            letterSpacing = (presetLayer.letterSpacingSp * 2f + 1f).sp,
                            softWrap = false,
                            overflow = TextOverflow.Visible,
                            style = TextStyle(shadow = shadowStyle)
                        )
                    }
                }
            }
            FcpTitlePresetType.CYBER_NEON -> {
                val neonBrush = Brush.horizontalGradient(listOf(presetLayer.textColor, presetLayer.accentColor))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0F172A).copy(alpha = 0.85f))
                        .border(1.5.dp, neonBrush, RoundedCornerShape(12.dp))
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = presetLayer.primaryText.uppercase(),
                            fontFamily = primaryFont,
                            fontWeight = FontWeight.Black,
                            fontSize = presetLayer.fontSizeSp.sp,
                            letterSpacing = presetLayer.letterSpacingSp.sp,
                            softWrap = false,
                            overflow = TextOverflow.Visible,
                            style = TextStyle(
                                brush = neonBrush,
                                shadow = androidx.compose.ui.graphics.Shadow(
                                    color = presetLayer.textColor.copy(alpha = 0.8f),
                                    offset = Offset(0f, 0f),
                                    blurRadius = 12f
                                )
                            )
                        )
                        if (presetLayer.subtitleText.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = presetLayer.subtitleText.uppercase(),
                                fontFamily = primaryFont,
                                fontSize = (presetLayer.fontSizeSp * 0.32f).coerceAtLeast(8.5f).sp,
                                color = Color.White.copy(alpha = 0.85f),
                                letterSpacing = (presetLayer.letterSpacingSp * 2f).sp,
                                softWrap = false,
                                overflow = TextOverflow.Visible
                            )
                        }
                    }
                }
            }
            FcpTitlePresetType.MINIMAL_CLEAN -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.5f))
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.5.dp)
                            .height(presetLayer.fontSizeSp.coerceAtLeast(10f).dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(presetLayer.accentColor)
                    )
                    Column {
                        CapCutStrokeFillText(
                            text = displayedPrimaryText,
                            fontFamily = primaryFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = (presetLayer.fontSizeSp * 0.75f).sp,
                            letterSpacing = presetLayer.letterSpacingSp.sp,
                            fillStyle = TextStyle(brush = headlineBrush, shadow = shadowStyle)
                        )
                        if (presetLayer.subtitleText.isNotBlank()) {
                            Text(
                                text = presetLayer.subtitleText,
                                fontFamily = primaryFont,
                                fontSize = (presetLayer.fontSizeSp * 0.35f).coerceAtLeast(9f).sp,
                                color = Color.White.copy(alpha = 0.7f),
                                letterSpacing = (presetLayer.letterSpacingSp * 1.5f).sp,
                                softWrap = false,
                                overflow = TextOverflow.Visible
                            )
                        }
                    }
                }
            }
            FcpTitlePresetType.RETRO_VHS -> {
                val vhsBrush = Brush.horizontalGradient(listOf(presetLayer.textColor, presetLayer.secondaryTextColor))
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(6.dp)
                ) {
                    if (presetLayer.badgeText.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.Black.copy(alpha = 0.7f))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(Color.Red))
                            Text(
                                text = presetLayer.badgeText,
                                color = Color.White,
                                fontSize = (presetLayer.fontSizeSp * 0.34f).coerceAtLeast(7f).sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                softWrap = false,
                                overflow = TextOverflow.Visible
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = displayedPrimaryText.uppercase(),
                            fontFamily = primaryFont,
                            fontWeight = FontWeight.Black,
                            fontSize = presetLayer.fontSizeSp.sp,
                            letterSpacing = (presetLayer.letterSpacingSp * 1.5f).sp,
                            softWrap = false,
                            overflow = TextOverflow.Visible,
                            style = TextStyle(
                                brush = vhsBrush,
                                shadow = androidx.compose.ui.graphics.Shadow(
                                    color = Color(0xFF00F0FF).copy(alpha = 0.8f),
                                    offset = Offset(-2f, 0f),
                                    blurRadius = 8f
                                )
                            )
                        )
                        if (presetLayer.scriptText.isNotBlank()) {
                            Text(
                                text = presetLayer.scriptText,
                                fontFamily = scriptFont,
                                fontSize = (presetLayer.fontSizeSp * 0.85f).sp,
                                color = presetLayer.accentColor,
                                softWrap = false,
                                overflow = TextOverflow.Visible,
                                modifier = Modifier.align(Alignment.TopStart).offset(x = (-6).dp, y = (-10).dp).rotate(-6f)
                            )
                        }
                    }
                    if (presetLayer.subtitleText.isNotBlank()) {
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = presetLayer.subtitleText,
                            fontFamily = primaryFont,
                            fontSize = (presetLayer.fontSizeSp * 0.32f).coerceAtLeast(8.5f).sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.85f),
                            letterSpacing = (presetLayer.letterSpacingSp * 2f).sp,
                            softWrap = false,
                            overflow = TextOverflow.Visible
                        )
                    }
                }
            }
            FcpTitlePresetType.LUXURY_SERIF -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(8.dp)
                ) {
                    if (presetLayer.scriptText.isNotBlank()) {
                        Text(
                            text = presetLayer.scriptText,
                            fontFamily = scriptFont,
                            fontSize = (presetLayer.fontSizeSp * 0.85f).sp,
                            color = presetLayer.accentColor,
                            softWrap = false,
                            overflow = TextOverflow.Visible,
                            modifier = Modifier.offset(y = 4.dp).rotate(-5f)
                        )
                    }
                    CapCutStrokeFillText(
                        text = displayedPrimaryText.uppercase(),
                        fontFamily = primaryFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = presetLayer.fontSizeSp.sp,
                        letterSpacing = (presetLayer.letterSpacingSp * 3.5f + 2f).sp,
                        fillStyle = TextStyle(brush = headlineBrush, shadow = shadowStyle)
                    )
                    if (presetLayer.subtitleText.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(Modifier.width(18.dp).height(0.8.dp).background(presetLayer.accentColor))
                            Text(
                                text = presetLayer.subtitleText.uppercase(),
                                fontFamily = primaryFont,
                                fontSize = (presetLayer.fontSizeSp * 0.28f).coerceAtLeast(8f).sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.85f),
                                letterSpacing = (presetLayer.letterSpacingSp * 2.5f).sp,
                                softWrap = false,
                                overflow = TextOverflow.Visible
                            )
                            Box(Modifier.width(18.dp).height(0.8.dp).background(presetLayer.accentColor))
                        }
                    }
                }
            }
            FcpTitlePresetType.KINETIC_PUNCH -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(presetLayer.accentColor)
                            .shadow(8.dp, RoundedCornerShape(8.dp))
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = displayedPrimaryText.uppercase(),
                            fontFamily = primaryFont,
                            fontWeight = FontWeight.Black,
                            fontSize = presetLayer.fontSizeSp.sp,
                            color = Color.Black,
                            letterSpacing = (presetLayer.letterSpacingSp * 0.8f).sp,
                            softWrap = false,
                            overflow = TextOverflow.Visible
                        )
                    }
                    if (presetLayer.subtitleText.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = presetLayer.subtitleText.uppercase(),
                            fontFamily = primaryFont,
                            fontSize = (presetLayer.fontSizeSp * 0.32f).coerceAtLeast(9f).sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            letterSpacing = 1.sp,
                            softWrap = false,
                            overflow = TextOverflow.Visible,
                            style = TextStyle(shadow = shadowStyle)
                        )
                    }
                }
            }
            FcpTitlePresetType.SUBTITLE_CARD -> {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(presetLayer.backgroundPillColor)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CapCutStrokeFillText(
                        text = displayedPrimaryText,
                        fontFamily = primaryFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = (presetLayer.fontSizeSp * 0.72f).coerceAtLeast(8f).sp,
                        letterSpacing = presetLayer.letterSpacingSp.sp,
                        fillStyle = TextStyle(brush = headlineBrush, shadow = shadowStyle)
                    )
                }
            }
        }
        }
        }
        // ── CapCut Selection Corner Controls + Drag-to-Resize Handles (100% inside outer Box bounds) ──
        if (isSelected) {
            if (isCornerResizing) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 1.dp)
                        .zIndex(3f)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.86f))
                        .border(0.75.dp, Color(0xFF00E5FF), CircleShape)
                        .padding(horizontal = 9.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "${layer.fontSizeSp.toInt()} pt",
                        color = Color(0xFF00E5FF),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Top-Left: Delete [X]
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .zIndex(2f)
                    .size(26.dp)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDelete()
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(21.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(1.dp, Color.Black.copy(alpha = 0.18f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Lucide.X,
                        contentDescription = "Delete Title",
                        tint = Color(0xFF111827),
                        modifier = Modifier.size(11.dp)
                    )
                }
            }

            // Top-Right: Duplicate
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .zIndex(2f)
                    .size(26.dp)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDuplicate()
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(21.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(1.dp, Color.Black.copy(alpha = 0.18f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Lucide.Copy,
                        contentDescription = "Duplicate Title",
                        tint = Color(0xFF111827),
                        modifier = Modifier.size(10.5.dp)
                    )
                }
            }

            // Bottom-Right: CapCut Drag-to-Resize Handle (Drag outward = increase size, inward = decrease size)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .zIndex(2f)
                    .size(30.dp)
                    .pointerInput(layer.id) {
                        detectDragGestures(
                            onDragStart = {
                                onSelect()
                                isCornerResizing = true
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            onDragEnd = { isCornerResizing = false },
                            onDragCancel = { isCornerResizing = false },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val halfW = (overlaySizePx.width / 2f).coerceAtLeast(36f)
                                val halfH = (overlaySizePx.height / 2f).coerceAtLeast(20f)
                                val diag = kotlin.math.hypot(halfW, halfH)
                                val ux = halfW / diag
                                val uy = halfH / diag
                                val radialDelta = dragAmount.x * ux + dragAmount.y * uy
                                val scaleFactor = ((diag + radialDelta) / diag).coerceIn(0.84f, 1.18f)
                                latestOnTransform(0f, 0f, scaleFactor, 0f)
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (isCornerResizing) Color(0xFF00E5FF) else Color.White)
                        .border(1.25.dp, Color(0xFF00E5FF), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Lucide.Maximize2,
                        contentDescription = "Drag to resize text",
                        tint = Color(0xFF0F172A),
                        modifier = Modifier.size(12.dp)
                    )
                }
            }

            // Bottom-Left: Symmetric Drag-to-Resize Handle
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .zIndex(2f)
                    .size(30.dp)
                    .pointerInput(layer.id) {
                        detectDragGestures(
                            onDragStart = {
                                onSelect()
                                isCornerResizing = true
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            onDragEnd = { isCornerResizing = false },
                            onDragCancel = { isCornerResizing = false },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val halfW = (overlaySizePx.width / 2f).coerceAtLeast(36f)
                                val halfH = (overlaySizePx.height / 2f).coerceAtLeast(20f)
                                val diag = kotlin.math.hypot(halfW, halfH)
                                val ux = -halfW / diag
                                val uy = halfH / diag
                                val radialDelta = dragAmount.x * ux + dragAmount.y * uy
                                val scaleFactor = ((diag + radialDelta) / diag).coerceIn(0.84f, 1.18f)
                                latestOnTransform(0f, 0f, scaleFactor, 0f)
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(if (isCornerResizing) Color(0xFF00E5FF) else Color.White)
                        .border(1.5.dp, Color(0xFF00E5FF), CircleShape)
                )
            }
        }
    }
}
// ============================================================================
// CHROMA STUDIO WORKSPACE-PARITY TEXT LAYER MANAGEMENT
// ============================================================================
fun applyFcpTitlePreset(cur: FcpTextLayer, preset: FcpTitlePresetType): FcpTextLayer {
    return when (preset) {
        FcpTitlePresetType.SCRIPT_HEADLINE -> cur.copy(
            presetType = preset,
            primaryText = if (cur.primaryText.isBlank() || cur.primaryText.startsWith("Layer")) "SCRIPT FONTS" else cur.primaryText,
            scriptText = "Script &",
            subtitleText = "EVERYTHING YOU NEED TO KNOW",
            primaryFontAsset = "Outfit-Bold.ttf",
            scriptFontAsset = "Thesignature.ttf",
            textColor = Color.White,
            accentColor = Color(0xFFFFB800)
        )
        FcpTitlePresetType.GOLD_3D -> cur.copy(
            presetType = preset,
            primaryText = if (cur.primaryText.isBlank() || cur.primaryText.startsWith("Layer")) "3D GOLD" else cur.primaryText,
            scriptText = "Signature",
            subtitleText = "PREMIUM CINEMATIC EDIT",
            badgeText = "AESTHETIC",
            primaryFontAsset = "Wotham.ttf",
            scriptFontAsset = "Thesignature.ttf",
            textColor = Color(0xFFFFF9C4),
            accentColor = Color(0xFFFFD700)
        )
        FcpTitlePresetType.MODERN_FOLD -> cur.copy(
            presetType = preset,
            primaryText = if (cur.primaryText.isBlank() || cur.primaryText.startsWith("Layer")) "MODERN ANIMATED" else cur.primaryText,
            scriptText = "",
            subtitleText = "CREATE WITH PASSION",
            primaryFontAsset = "Wotham.ttf",
            textColor = Color.White,
            accentColor = Color(0xFF3B82F6)
        )
        FcpTitlePresetType.DESIGN_CONTRAST -> cur.copy(
            presetType = preset,
            primaryText = if (cur.primaryText.isBlank() || cur.primaryText.startsWith("Layer")) "DESIGN IS" else cur.primaryText,
            scriptText = "thinking made visual",
            subtitleText = "",
            primaryFontAsset = "Outfit-Bold.ttf",
            scriptFontAsset = "Thesignature.ttf",
            textColor = Color.White,
            accentColor = Color(0xFFFFD166)
        )
        FcpTitlePresetType.BOXED_FRAME -> cur.copy(
            presetType = preset,
            primaryText = if (cur.primaryText.isBlank() || cur.primaryText.startsWith("Layer")) "SIMPLICITY" else cur.primaryText,
            scriptText = "",
            subtitleText = "LESS IS MORE",
            primaryFontAsset = "Wotham.ttf",
            textColor = Color.White,
            accentColor = Color.White
        )
        FcpTitlePresetType.ABSTRACT_BADGE -> cur.copy(
            presetType = preset,
            primaryText = if (cur.primaryText.isBlank() || cur.primaryText.startsWith("Layer")) "ABSTRACT" else cur.primaryText,
            scriptText = "",
            subtitleText = "INNOVATION & ART",
            primaryFontAsset = "Wotham.ttf",
            textColor = Color.Black,
            accentColor = Color.White
        )
        FcpTitlePresetType.CYBER_NEON -> cur.copy(
            presetType = preset,
            primaryText = if (cur.primaryText.isBlank() || cur.primaryText.startsWith("Layer")) "CYBER CITY" else cur.primaryText,
            scriptText = "",
            subtitleText = "FUTURE VISION 2026",
            primaryFontAsset = "Outfit-Bold.ttf",
            textColor = Color(0xFF06B6D4),
            accentColor = Color(0xFFF43F5E)
        )
        FcpTitlePresetType.MINIMAL_CLEAN -> cur.copy(
            presetType = preset,
            primaryText = if (cur.primaryText.isBlank() || cur.primaryText.startsWith("Layer")) "CINEMATIC STORY" else cur.primaryText,
            scriptText = "",
            subtitleText = "DIRECTOR'S CUT",
            primaryFontAsset = "Comfortaa-Bold.ttf",
            textColor = Color.White,
            accentColor = Color(0xFF94A3B8)
        )
        FcpTitlePresetType.RETRO_VHS -> cur.copy(
            presetType = preset,
            primaryText = if (cur.primaryText.isBlank() || cur.primaryText.startsWith("Layer")) "SYNTHWAVE '84" else cur.primaryText,
            scriptText = "Retro Live",
            subtitleText = "NEON NIGHTS & CHROME",
            badgeText = "REC ●",
            primaryFontAsset = "Wotham.ttf",
            scriptFontAsset = "Thesignature.ttf",
            textColor = Color(0xFFFF007F),
            secondaryTextColor = Color(0xFF00F0FF),
            isGradientText = true,
            accentColor = Color(0xFF00F0FF),
            inAnimation = TextInAnimation.GLITCH_IN,
            comboAnimation = TextComboAnimation.NEON_FLICKER
        )
        FcpTitlePresetType.LUXURY_SERIF -> cur.copy(
            presetType = preset,
            primaryText = if (cur.primaryText.isBlank() || cur.primaryText.startsWith("Layer")) "VOGUE NOIR" else cur.primaryText,
            scriptText = "Collection",
            subtitleText = "AUTUMN / WINTER EDITION",
            badgeText = "HAUTE",
            primaryFontAsset = "Comfortaa-Bold.ttf",
            scriptFontAsset = "Thesignature.ttf",
            textColor = Color(0xFFFDE68A),
            accentColor = Color(0xFFD4AF37),
            letterSpacingSp = 3.5f,
            inAnimation = TextInAnimation.FADE_IN,
            comboAnimation = TextComboAnimation.PULSE
        )
        FcpTitlePresetType.KINETIC_PUNCH -> cur.copy(
            presetType = preset,
            primaryText = if (cur.primaryText.isBlank() || cur.primaryText.startsWith("Layer")) "DON'T MISS THIS" else cur.primaryText,
            scriptText = "Wait for it...",
            subtitleText = "WATCH TILL THE VERY END",
            badgeText = "VIRAL",
            primaryFontAsset = "Outfit-Bold.ttf",
            scriptFontAsset = "Thesignature.ttf",
            textColor = Color.Black,
            accentColor = Color(0xFFFFEB3B),
            hasBackgroundPill = true,
            inAnimation = TextInAnimation.BOUNCE_IN,
            comboAnimation = TextComboAnimation.HEARTBEAT
        )
        FcpTitlePresetType.SUBTITLE_CARD -> cur.copy(
            presetType = preset,
            primaryText = if (cur.primaryText.isBlank() || cur.primaryText.startsWith("Layer")) "Here is what happens next in the scene..." else cur.primaryText,
            scriptText = "",
            subtitleText = "",
            badgeText = "",
            primaryFontAsset = "Istok-Regular.ttf",
            textColor = Color.White,
            accentColor = Color(0xFF38BDF8),
            hasBackgroundPill = true,
            inAnimation = TextInAnimation.SLIDE_UP,
            outAnimation = TextOutAnimation.FADE_OUT
        )
    }
}
@Composable
private fun FieldLabel(text: String, value: String? = null) {
    val colors = LocalOscellionColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text.uppercase(),
            color = colors.textMuted,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp
        )
        if (value != null) {
            Text(
                text = value,
                color = colors.textMain,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
@Composable
private fun FcpTypeButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalOscellionColors.current
    val shape = RoundedCornerShape(10.dp)
    val bgColor = if (active) colors.primary.copy(alpha = 0.14f) else colors.inputBg
    val contentColor = if (active) colors.primary else colors.textMain
    Column(
        modifier = modifier
            .clip(shape)
            .background(bgColor, shape)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { onClick() }
            .padding(vertical = 9.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = contentColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
@Composable
private fun FcpColorControlRow(
    label: String,
    color: Color,
    onColorChange: (Color) -> Unit
) {
    val colors = LocalOscellionColors.current
    var showPicker by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Main swatch + Monospace Hex row (Matching LayerCard.kt)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(if (showPicker) colors.primary.copy(alpha = 0.1f) else colors.glassBg)
                .border(
                    1.dp,
                    if (showPicker) colors.primary.copy(alpha = 0.5f) else colors.glassBorder,
                    RoundedCornerShape(8.dp)
                )
                .clickable { showPicker = !showPicker }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(1.dp, colors.glassBorder, CircleShape)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = String.format("#%06X", 0xFFFFFF and color.toArgb()),
                    color = colors.textMain,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = label,
                    color = colors.textMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
                Icon(
                    imageVector = Lucide.ChevronDown,
                    contentDescription = "Expand options",
                    tint = colors.textMuted,
                    modifier = Modifier
                        .size(16.dp)
                        .rotate(if (showPicker) 180f else 0f)
                )
            }
        }
        // Quick 1-Tap Color Swatches Palette
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val quickColors = listOf(
                Color(0xFFFFFFFF), // White
                Color(0xFFFFB800), // Amber Gold
                Color(0xFF06B6D4), // Cyan
                Color(0xFFF43F5E), // Coral
                Color(0xFF0A84FF), // Blue
                Color(0xFF10B981), // Emerald
                Color(0xFFF59E0B), // Warm Gold
                Color(0xFF0F172A)  // Dark Slate
            )
            quickColors.forEach { c ->
                val isSelectedColor = (c.toArgb() and 0xFFFFFF) == (color.toArgb() and 0xFFFFFF)
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(c)
                        .border(
                            width = if (isSelectedColor) 2.dp else 1.dp,
                            color = if (isSelectedColor) colors.primary else colors.glassBorder.copy(alpha = 0.8f),
                            shape = CircleShape
                        )
                        .clickable { onColorChange(c) }
                )
            }
        }
        // Inline Color Picker Dropdown (ChromaStudio Native)
        if (showPicker) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.glassBg)
                    .border(1.dp, colors.glassBorder, RoundedCornerShape(12.dp))
                    .padding(8.dp)
            ) {
                InlineColorPicker(
                    initialColor = color,
                    onColorChange = onColorChange
                )
            }
        }
    }
}
@Composable
private fun FcpTitleLayerCard(
    layer: FcpTextLayer,
    index: Int,
    totalLayers: Int,
    totalDurationSec: Float = 30f,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onToggleExpand: () -> Unit,
    onToggleVisibility: () -> Unit,
    onUpdate: (FcpTextLayer) -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onOpenAnimationStudio: () -> Unit = {}
) {
    val colors = LocalOscellionColors.current
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val shape = RoundedCornerShape(10.dp)
    var isRenaming by remember { mutableStateOf(false) }
    var renameText by remember(layer.name) { mutableStateOf(layer.name) }
    val titleScrubState = com.chroma.studio.ui.components.LocalSliderScrubbingState.current
    val titleCardBg by animateColorAsState(
        targetValue = if (titleScrubState.isScrubbing) Color.Transparent else if (isSelected) colors.primary.copy(alpha = 0.08f) else colors.inputBg,
        animationSpec = tween(180),
        label = "titleCardBg"
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = tween(durationMillis = 200))
            .clip(shape)
            .background(titleCardBg, shape)
            .padding(12.dp)
    ) {
        // ── 1. Header Row (Reorder, Visibility, Swatch, Title, Expand, Duplicate, Delete) ──
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .editorChromeFadeOnScrub(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Reorder handles (ChevronUp & ChevronDown)
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(colors.bg)
                    .border(0.5.dp, colors.glassBorder, RoundedCornerShape(6.dp))
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Lucide.ChevronUp,
                    contentDescription = "Move Layer Up",
                    tint = if (index > 0) colors.textMain else colors.textMuted.copy(alpha = 0.25f),
                    modifier = Modifier
                        .size(13.dp)
                        .clickable(enabled = index > 0) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onMoveUp()
                        }
                )
                Icon(
                    imageVector = Lucide.ChevronDown,
                    contentDescription = "Move Layer Down",
                    tint = if (index < totalLayers - 1) colors.textMain else colors.textMuted.copy(alpha = 0.25f),
                    modifier = Modifier
                        .size(13.dp)
                        .clickable(enabled = index < totalLayers - 1) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onMoveDown()
                        }
                )
            }
            Spacer(Modifier.width(8.dp))
            // Visibility toggle (Eye / EyeOff)
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (layer.isVisible) colors.primary.copy(alpha = 0.1f) else colors.bg)
                    .border(0.5.dp, if (layer.isVisible) colors.primary.copy(alpha = 0.3f) else colors.glassBorder, RoundedCornerShape(6.dp))
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleVisibility()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (layer.isVisible) Lucide.Eye else Lucide.EyeOff,
                    contentDescription = "Toggle Visibility",
                    tint = if (layer.isVisible) colors.primary else colors.textMuted.copy(alpha = 0.45f),
                    modifier = Modifier.size(15.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
            // Circular/Rounded Preview Swatch (28.dp)
            val isLightText = (0.299f * layer.textColor.red + 0.587f * layer.textColor.green + 0.114f * layer.textColor.blue) > 0.55f
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(
                        if (layer.isGradientText) {
                            Brush.linearGradient(listOf(layer.textColor, layer.secondaryTextColor))
                        } else {
                            Brush.linearGradient(listOf(layer.textColor, layer.accentColor))
                        }
                    )
                    .border(1.dp, colors.glassBorder, RoundedCornerShape(7.dp))
                    .clickable {
                        onSelect()
                        onToggleExpand()
                    },
                contentAlignment = Alignment.Center
            ) {
                val letter = layer.primaryText.take(1).uppercase().ifBlank { "T" }
                Text(
                    text = letter,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Black,
                    color = if (isLightText) Color.Black else Color.White
                )
            }
            Spacer(Modifier.width(10.dp))
            // Layer Title & Preset Subtitle OR Inline Renaming Field
            if (isRenaming) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BasicTextField(
                        value = renameText,
                        onValueChange = { renameText = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = colors.textMain,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        cursorBrush = SolidColor(colors.primary),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.bg)
                            .border(1.dp, colors.primary, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.primary.copy(alpha = 0.15f))
                            .clickable {
                                if (renameText.isNotBlank()) {
                                    onUpdate(layer.copy(name = renameText.trim()))
                                }
                                isRenaming = false
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Lucide.Check,
                            contentDescription = "Confirm Rename",
                            tint = colors.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.glassBg)
                            .clickable {
                                renameText = layer.name
                                isRenaming = false
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Lucide.X,
                            contentDescription = "Cancel Rename",
                            tint = colors.textMuted,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            onSelect()
                            onToggleExpand()
                        }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = layer.name,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) colors.primary else colors.textMain,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Lucide.Pencil,
                            contentDescription = "Rename Layer",
                            tint = colors.textMuted.copy(alpha = 0.6f),
                            modifier = Modifier
                                .size(11.dp)
                                .clickable {
                                    renameText = layer.name
                                    isRenaming = true
                                }
                        )
                    }
                    Text(
                        text = "${layer.presetType.title} • ${layer.blendMode}",
                        fontSize = 10.sp,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            // Expand / Collapse Chevron button
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(colors.bg)
                    .border(0.5.dp, colors.glassBorder, RoundedCornerShape(6.dp))
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleExpand()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (layer.isExpanded) Lucide.ChevronUp else Lucide.ChevronDown,
                    contentDescription = if (layer.isExpanded) "Collapse Layer" else "Expand Layer",
                    tint = colors.textMuted,
                    modifier = Modifier.size(15.dp)
                )
            }
            Spacer(Modifier.width(6.dp))
            // Duplicate Button
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(colors.bg)
                    .border(0.5.dp, colors.glassBorder, RoundedCornerShape(6.dp))
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDuplicate()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Lucide.Copy,
                    contentDescription = "Duplicate Layer",
                    tint = colors.textMuted,
                    modifier = Modifier.size(13.dp)
                )
            }
            Spacer(Modifier.width(6.dp))
            // Delete Button
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(colors.error.copy(alpha = 0.08f))
                    .border(0.5.dp, colors.error.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDelete()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Lucide.Trash2,
                    contentDescription = "Delete Layer",
                    tint = colors.error,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
        // ── 2. Expanded Detail Controls ──────────────────────────────────────
        if (layer.isExpanded) {
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(
                modifier = Modifier.editorChromeFadeOnScrub(),
                color = colors.glassBorder.copy(alpha = 0.4f),
                thickness = 0.5.dp
            )
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // ── Timeline In/Out Duration Control ──
                FcpTextTimelineRangeCard(
                    layerName = layer.name,
                    timelineStartSec = layer.timelineStartSec,
                    timelineEndSec = layer.timelineEndSec,
                    totalDurationSec = totalDurationSec,
                    onRangeChange = { newSt, newEn ->
                        onUpdate(layer.copy(timelineStartSec = newSt, timelineEndSec = newEn))
                    }
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .editorChromeFadeOnScrub(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                // Live Layer Mini-Preview Banner
                val primaryFont = remember(layer.primaryFontAsset) {
                    getFcpFontFamily(context, layer.primaryFontAsset)
                }
                val scriptFont = remember(layer.scriptFontAsset) {
                    getFcpFontFamily(context, layer.scriptFontAsset)
                }
                val miniBrush = remember(layer.isGradientText, layer.textColor, layer.secondaryTextColor) {
                    if (layer.isGradientText) {
                        Brush.linearGradient(listOf(layer.textColor, layer.secondaryTextColor))
                    } else {
                        SolidColor(layer.textColor)
                    }
                }
                val miniShadow = remember(layer.hasDropShadow) {
                    if (layer.hasDropShadow) {
                        androidx.compose.ui.graphics.Shadow(
                            color = Color.Black.copy(alpha = 0.8f),
                            offset = Offset(2f, 2f),
                            blurRadius = 6f
                        )
                    } else null
                }
                val miniLum = layer.textColor.red * 0.299f + layer.textColor.green * 0.587f + layer.textColor.blue * 0.114f
                val miniPreviewBg = if (colors.isDark) {
                    colors.inputBg
                } else if (miniLum > 0.72f && !layer.hasBackgroundPill) {
                    colors.textMuted.copy(alpha = 0.72f)
                } else {
                    colors.inputBg
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(miniPreviewBg)
                        .border(0.5.dp, colors.cardBorder, RoundedCornerShape(10.dp))
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .then(
                                if (layer.hasBackgroundPill) {
                                    Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.Black.copy(alpha = 0.65f))
                                        .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(14.dp))
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                } else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = layer.primaryText.ifBlank { "TITLE PREVIEW" },
                                    fontFamily = primaryFont,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 22.sp,
                                    style = TextStyle(brush = miniBrush, shadow = miniShadow),
                                    letterSpacing = layer.letterSpacingSp.sp,
                                    textAlign = TextAlign.Center
                                )
                                if (layer.scriptText.isNotBlank()) {
                                    Text(
                                        text = layer.scriptText,
                                        fontFamily = scriptFont,
                                        fontSize = 24.sp,
                                        color = layer.accentColor,
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .offset(x = (-8).dp, y = (-10).dp)
                                            .rotate(-7f),
                                        style = TextStyle(shadow = miniShadow)
                                    )
                                }
                            }
                            if (layer.subtitleText.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = layer.subtitleText,
                                    fontFamily = primaryFont,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White.copy(alpha = 0.85f),
                                    letterSpacing = (layer.letterSpacingSp * 2f).sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
                // Section A: Text Content Inputs
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FieldLabel("Text Content")
                    // Headline Input
                    FcpTextInput(
                        value = layer.primaryText,
                        placeholder = "Enter main title...",
                        onValueChange = { onUpdate(layer.copy(primaryText = it)) }
                    )
                    // Script Accent Input (for presets with script)
                    val usesScript = layer.presetType in listOf(
                        FcpTitlePresetType.SCRIPT_HEADLINE,
                        FcpTitlePresetType.GOLD_3D,
                        FcpTitlePresetType.DESIGN_CONTRAST,
                        FcpTitlePresetType.RETRO_VHS,
                        FcpTitlePresetType.LUXURY_SERIF,
                        FcpTitlePresetType.KINETIC_PUNCH
                    )
                    if (usesScript) {
                        FcpTextInput(
                            value = layer.scriptText,
                            placeholder = "Script accent (e.g. Script &)...",
                            onValueChange = { onUpdate(layer.copy(scriptText = it)) }
                        )
                    }
                    // Subtitle Input
                    if (layer.presetType != FcpTitlePresetType.DESIGN_CONTRAST) {
                        FcpTextInput(
                            value = layer.subtitleText,
                            placeholder = "Subtitle / caption...",
                            onValueChange = { onUpdate(layer.copy(subtitleText = it)) }
                        )
                    }
                    // Badge Input (for 3D gold and retro VHS)
                    if (layer.presetType == FcpTitlePresetType.GOLD_3D || layer.presetType == FcpTitlePresetType.RETRO_VHS) {
                        FcpTextInput(
                            value = layer.badgeText,
                            placeholder = "Badge (e.g. AESTHETIC, REC ●)...",
                            onValueChange = { onUpdate(layer.copy(badgeText = it)) }
                        )
                    }
                }
                // Quick Animation Bar inside the Layer Card
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "ANIMATIONS",
                                color = colors.textMuted,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = "${layer.inAnimation.label} • ${layer.comboAnimation.label}",
                                color = colors.primary,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.primary.copy(alpha = 0.15f))
                                .clickable { onOpenAnimationStudio() }
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "Animation Studio",
                                fontSize = 10.sp,
                                color = colors.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                imageVector = Lucide.ChevronRight,
                                contentDescription = "Next",
                                tint = colors.primary,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // In Chip
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.primary.copy(alpha = 0.12f))
                                .border(0.5.dp, colors.primary.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                                .clickable { onOpenAnimationStudio() }
                                .padding(vertical = 6.dp, horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "In: ${layer.inAnimation.label}",
                                fontSize = 10.sp,
                                color = colors.primary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        // Combo Chip
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (layer.comboAnimation != TextComboAnimation.NONE) colors.primary.copy(alpha = 0.12f) else colors.glassBg)
                                .border(0.5.dp, colors.glassBorder, RoundedCornerShape(8.dp))
                                .clickable { onOpenAnimationStudio() }
                                .padding(vertical = 6.dp, horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Loop: ${layer.comboAnimation.label}",
                                fontSize = 10.sp,
                                color = colors.textMain,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        // Out Chip
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (layer.outAnimation != TextOutAnimation.NONE) colors.primary.copy(alpha = 0.12f) else colors.glassBg)
                                .border(0.5.dp, colors.glassBorder, RoundedCornerShape(8.dp))
                                .clickable { onOpenAnimationStudio() }
                                .padding(vertical = 6.dp, horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Out: ${layer.outAnimation.label}",
                                fontSize = 10.sp,
                                color = colors.textMuted,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                // Section B: Preset Style Engine Grid (12 Handcrafted Presets)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FieldLabel("Preset Engine", value = layer.presetType.category)
                    val allPresets = FcpTitlePresetType.values().toList()
                    val presetChunks = allPresets.chunked(3)
                    presetChunks.forEach { rowPresets ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowPresets.forEach { preset ->
                                val isPresetActive = layer.presetType == preset
                                val icon = when (preset) {
                                    FcpTitlePresetType.SCRIPT_HEADLINE -> Lucide.PenTool
                                    FcpTitlePresetType.GOLD_3D -> Lucide.Sparkles
                                    FcpTitlePresetType.MODERN_FOLD -> Lucide.Film
                                    FcpTitlePresetType.DESIGN_CONTRAST -> Lucide.Type
                                    FcpTitlePresetType.BOXED_FRAME -> Lucide.Square
                                    FcpTitlePresetType.ABSTRACT_BADGE -> Lucide.Layers
                                    FcpTitlePresetType.CYBER_NEON -> Lucide.Zap
                                    FcpTitlePresetType.MINIMAL_CLEAN -> Lucide.SlidersHorizontal
                                    FcpTitlePresetType.RETRO_VHS -> Lucide.Tv
                                    FcpTitlePresetType.LUXURY_SERIF -> Lucide.Sparkle
                                    FcpTitlePresetType.KINETIC_PUNCH -> Lucide.Flame
                                    FcpTitlePresetType.SUBTITLE_CARD -> Lucide.MessageSquare
                                }
                                FcpTypeButton(
                                    label = preset.title,
                                    icon = icon,
                                    active = isPresetActive,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val updated = applyFcpTitlePreset(layer, preset)
                                    onUpdate(updated)
                                }
                            }
                            if (rowPresets.size < 3) {
                                repeat(3 - rowPresets.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
                // Section C: Typography & Font Dropdowns
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FieldLabel("Typography")
                    FcpFontDropdownSelector(
                        label = "Headline Font",
                        selectedFontAsset = layer.primaryFontAsset,
                        onSelectFont = { chosen ->
                            onUpdate(layer.copy(primaryFontAsset = chosen))
                        }
                    )
                    val usesScript = layer.presetType in listOf(
                        FcpTitlePresetType.SCRIPT_HEADLINE,
                        FcpTitlePresetType.GOLD_3D,
                        FcpTitlePresetType.DESIGN_CONTRAST,
                        FcpTitlePresetType.RETRO_VHS,
                        FcpTitlePresetType.LUXURY_SERIF,
                        FcpTitlePresetType.KINETIC_PUNCH
                    )
                    if (usesScript) {
                        FcpFontDropdownSelector(
                            label = "Cursive Script Font",
                            selectedFontAsset = layer.scriptFontAsset,
                            onSelectFont = { chosen ->
                                onUpdate(layer.copy(scriptFontAsset = chosen))
                            }
                        )
                    }
                }
                // Section D: Text Fill Mode & Color Management (Solid vs Linear Gradient)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FieldLabel("Headline Fill Mode", value = if (layer.isGradientText) "Linear Gradient" else "Solid Color")
                    // Fill Mode Toggle Pills
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.glassBg)
                            .border(1.dp, colors.glassBorder, RoundedCornerShape(10.dp))
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (!layer.isGradientText) colors.primary else Color.Transparent)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onUpdate(layer.copy(isGradientText = false))
                                }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Solid Color",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (!layer.isGradientText) colors.onPrimary else colors.textMuted
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (layer.isGradientText) colors.primary else Color.Transparent)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onUpdate(layer.copy(isGradientText = true))
                                }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Linear Gradient",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (layer.isGradientText) colors.onPrimary else colors.textMuted
                            )
                        }
                    }
                    if (!layer.isGradientText) {
                        // Primary Text Color
                        FcpColorControlRow(
                            label = "Headline Color",
                            color = layer.textColor,
                            onColorChange = { onUpdate(layer.copy(textColor = it)) }
                        )
                    } else {
                        // Gradient Start Color
                        FcpColorControlRow(
                            label = "Gradient Start Color",
                            color = layer.textColor,
                            onColorChange = { onUpdate(layer.copy(textColor = it)) }
                        )
                        // Gradient End Color
                        FcpColorControlRow(
                            label = "Gradient End Color",
                            color = layer.secondaryTextColor,
                            onColorChange = { onUpdate(layer.copy(secondaryTextColor = it)) }
                        )
                        // Pro Gradient Presets
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "PRO GRADIENT PRESETS",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textMuted,
                                letterSpacing = 1.sp
                            )
                            val gradientPresets = listOf(
                                "Sunset" to Pair(Color(0xFFFF5E3A), Color(0xFFFF2A68)),
                                "Cyber" to Pair(Color(0xFF00F2FE), Color(0xFF4FACFE)),
                                "Aurora" to Pair(Color(0xFF00FF87), Color(0xFF60EFFF)),
                                "Gold" to Pair(Color(0xFFFFDF00), Color(0xFFD4AF37)),
                                "Royal" to Pair(Color(0xFF8A2387), Color(0xFFE94057)),
                                "Ocean" to Pair(Color(0xFF2E3192), Color(0xFF1BFFFF))
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                gradientPresets.forEach { (name, pair) ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Brush.linearGradient(listOf(pair.first, pair.second)))
                                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onUpdate(
                                                    layer.copy(
                                                        isGradientText = true,
                                                        textColor = pair.first,
                                                        secondaryTextColor = pair.second
                                                    )
                                                )
                                            }
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = name,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                    // Accent / Script Color
                    val usesScript = layer.presetType in listOf(
                        FcpTitlePresetType.SCRIPT_HEADLINE,
                        FcpTitlePresetType.GOLD_3D,
                        FcpTitlePresetType.DESIGN_CONTRAST,
                        FcpTitlePresetType.RETRO_VHS,
                        FcpTitlePresetType.LUXURY_SERIF,
                        FcpTitlePresetType.KINETIC_PUNCH
                    )
                    if (usesScript) {
                        FcpColorControlRow(
                            label = "Accent / Script Color",
                            color = layer.accentColor,
                            onColorChange = { onUpdate(layer.copy(accentColor = it)) }
                        )
                    }
                }
                }
                // Section E: Title Size & Tracking (Letter Spacing)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        Modifier
                            .weight(1f)
                            .focusSliderContainer(
                                sliderId = "TitleSize_${layer.id}",
                                isDark = colors.isDark,
                                cornerRadius = 14.dp,
                                horizontalPadding = 8.dp,
                                verticalPadding = 4.dp
                            )
                    ) {
                        FieldLabel("Title Size", value = "${layer.fontSizeSp.toInt()} pt")
                        AppleSlider(
                            value = layer.fontSizeSp,
                            sliderId = "TitleSize_${layer.id}",
                            onValueChange = { onUpdate(layer.copy(fontSizeSp = it)) },
                            valueRange = 14f..64f
                        )
                    }
                    Column(
                        Modifier
                            .weight(1f)
                            .focusSliderContainer(
                                sliderId = "TitleTrack_${layer.id}",
                                isDark = colors.isDark,
                                cornerRadius = 14.dp,
                                horizontalPadding = 8.dp,
                                verticalPadding = 4.dp
                            )
                    ) {
                        FieldLabel("Tracking", value = "${String.format("%.1f", layer.letterSpacingSp)} sp")
                        AppleSlider(
                            value = layer.letterSpacingSp,
                            sliderId = "TitleTrack_${layer.id}",
                            onValueChange = { onUpdate(layer.copy(letterSpacingSp = it)) },
                            valueRange = 0f..8f
                        )
                    }
                }
                // Section F: Opacity & Rotation
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        Modifier
                            .weight(1f)
                            .focusSliderContainer(
                                sliderId = "TitleOpacity_${layer.id}",
                                isDark = colors.isDark,
                                cornerRadius = 14.dp,
                                horizontalPadding = 8.dp,
                                verticalPadding = 4.dp
                            )
                    ) {
                        FieldLabel("Opacity", value = "${(layer.opacity * 100).toInt()}%")
                        AppleSlider(
                            value = layer.opacity,
                            sliderId = "TitleOpacity_${layer.id}",
                            onValueChange = { onUpdate(layer.copy(opacity = it)) },
                            valueRange = 0.1f..1f
                        )
                    }
                    Column(
                        Modifier
                            .weight(1f)
                            .focusSliderContainer(
                                sliderId = "TitleRot_${layer.id}",
                                isDark = colors.isDark,
                                cornerRadius = 14.dp,
                                horizontalPadding = 8.dp,
                                verticalPadding = 4.dp
                            )
                    ) {
                        FieldLabel("Rotation", value = "${layer.rotationDeg.toInt()}°")
                        AppleSlider(
                            value = layer.rotationDeg,
                            sliderId = "TitleRot_${layer.id}",
                            onValueChange = { onUpdate(layer.copy(rotationDeg = it)) },
                            valueRange = -180f..180f
                        )
                    }
                }
                // Section G: Blend Mode Selection
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .editorChromeFadeOnScrub(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FieldLabel("Blend Mode", value = layer.blendMode)
                    val blendModes = listOf("Normal", "Screen", "Overlay", "Multiply", "Add")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        blendModes.forEach { mode ->
                            ShapePill(
                                label = mode,
                                active = layer.blendMode == mode,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onUpdate(layer.copy(blendMode = mode))
                                }
                            )
                        }
                    }
                }
                // Section H: Vertical Offset (Position Y)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusSliderContainer(
                            sliderId = "TitlePosY_${layer.id}",
                            isDark = colors.isDark,
                            cornerRadius = 14.dp,
                            horizontalPadding = 8.dp,
                            verticalPadding = 4.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FieldLabel("Position Y", value = "${layer.offsetY.toInt()} dp")
                    AppleSlider(
                        value = layer.offsetY,
                        sliderId = "TitlePosY_${layer.id}",
                        onValueChange = { onUpdate(layer.copy(offsetY = it)) },
                        valueRange = -150f..150f
                    )
                }
                // Section I: Effects Toggles (Drop Shadow & Frosted Pill)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .editorChromeFadeOnScrub(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FieldLabel("Effects & Backdrop")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.glassBg)
                            .border(1.dp, colors.glassBorder, RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Drop Shadow", color = colors.textMain, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Text("Cinematic shadow depth", color = colors.textMuted, fontSize = 9.sp)
                        }
                        SmallSwitch(
                            checked = layer.hasDropShadow,
                            onCheckedChange = { onUpdate(layer.copy(hasDropShadow = it)) }
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.glassBg)
                            .border(1.dp, colors.glassBorder, RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Frosted Glass Pill Backdrop", color = colors.textMain, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Text("Translucent glass background pill", color = colors.textMuted, fontSize = 9.sp)
                        }
                        SmallSwitch(
                            checked = layer.hasBackgroundPill,
                            onCheckedChange = { onUpdate(layer.copy(hasBackgroundPill = it)) }
                        )
                    }
                }
                // Section J: Center Alignment & Drag Hint
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.glassBg)
                        .glossyBorder(RoundedCornerShape(8.dp), colors)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onUpdate(layer.copy(offsetX = 0f, offsetY = 0f))
                            ToastManager.showToast("Title centered on video")
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Lucide.Crosshair, contentDescription = "Center on Canvas", tint = colors.primary, modifier = Modifier.size(14.dp))
                        Text("Center on Video Canvas", color = colors.textMain, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Text(
                    text = "Tip: Pinch to resize, twist to rotate, or drag anywhere directly on the video preview above.",
                    fontSize = 10.sp,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
                )
            }
        }
    }
}
// ─────────────────────────────────────────────────────────────────────────────
// TITLES SUB-SECTIONS (Layers, Presets, Animations)
// ─────────────────────────────────────────────────────────────────────────────
enum class TitlesSubSection(val label: String, val icon: ImageVector) {
    STYLE("Style", Lucide.Palette),
    PRESETS("Presets", Lucide.Sparkles),
    FONTS("Fonts", Lucide.Type),
    ANIMATIONS("Animation", Lucide.Film)
}
// ─────────────────────────────────────────────────────────────────────────────
// MINI PRESET VISUAL RENDER (Renders actual styled typography for presets)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun MiniPresetVisualRender(
    preset: FcpTitlePresetType,
    modifier: Modifier = Modifier
) {
    val colors = LocalOscellionColors.current
    val context = LocalContext.current
    val inkMain = colors.textMain
    val inkSub = colors.textMuted
    val scriptWarm = if (colors.isDark) Color(0xFFFFB800) else Color(0xFFD97706)
    val accentCyan = if (colors.isDark) Color(0xFF38BDF8) else colors.primary
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (colors.isDark) colors.inputBg else colors.cardSurfaceElevated)
            .border(0.5.dp, colors.cardBorder, RoundedCornerShape(10.dp))
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        when (preset) {
            FcpTitlePresetType.SCRIPT_HEADLINE -> {
                val primaryFont = remember { getFcpFontFamily(context, "Outfit-Bold.ttf") }
                val scriptFont = remember { getFcpFontFamily(context, "Thesignature.ttf") }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "SCRIPT",
                            fontFamily = primaryFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp,
                            color = inkMain,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "Signature",
                            fontFamily = scriptFont,
                            fontSize = 17.sp,
                            color = scriptWarm,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .offset(x = (-6).dp, y = (-7).dp)
                                .rotate(-8f)
                        )
                    }
                    Text(
                        text = "EDITORIAL STYLE",
                        fontFamily = primaryFont,
                        fontSize = 7.sp,
                        color = inkSub,
                        letterSpacing = 1.5.sp
                    )
                }
            }
            FcpTitlePresetType.GOLD_3D -> {
                val primaryFont = remember { getFcpFontFamily(context, "Outfit-Bold.ttf") }
                val goldBrush = Brush.verticalGradient(
                    listOf(Color(0xFFFDE047), Color(0xFFD97706), Color(0xFF92400E))
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFFF59E0B).copy(alpha = 0.16f))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        Text("3D BEVEL", fontSize = 6.5.sp, color = scriptWarm, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "GOLDEN",
                        fontFamily = primaryFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        style = TextStyle(brush = goldBrush)
                    )
                }
            }
            FcpTitlePresetType.MODERN_FOLD -> {
                val primaryFont = remember { getFcpFontFamily(context, "Wotham.ttf") }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "CINEMATIC",
                        fontFamily = primaryFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 14.sp,
                        color = inkMain,
                        letterSpacing = 2.sp
                    )
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(1.5.dp)
                            .background(accentCyan)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "OFFICIAL TRAILER",
                        fontFamily = primaryFont,
                        fontSize = 6.5.sp,
                        color = inkSub,
                        letterSpacing = 1.5.sp
                    )
                }
            }
            FcpTitlePresetType.DESIGN_CONTRAST -> {
                val primaryFont = remember { getFcpFontFamily(context, "Comfortaa-Bold.ttf") }
                val scriptFont = remember { getFcpFontFamily(context, "Thesignature.ttf") }
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "FASHION",
                        fontFamily = primaryFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        color = inkMain,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Elegance &",
                        fontFamily = scriptFont,
                        fontSize = 16.sp,
                        color = accentCyan,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 6.dp, y = (-5).dp)
                            .rotate(-6f)
                    )
                }
            }
            FcpTitlePresetType.BOXED_FRAME -> {
                val primaryFont = remember { getFcpFontFamily(context, "Istok-Regular.ttf") }
                Box(
                    modifier = Modifier
                        .border(1.dp, inkMain.copy(alpha = 0.75f), RoundedCornerShape(3.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "MINIMAL BOX",
                        fontFamily = primaryFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = inkMain,
                        letterSpacing = 2.sp
                    )
                }
            }
            FcpTitlePresetType.ABSTRACT_BADGE -> {
                val primaryFont = remember { getFcpFontFamily(context, "Nunito-Bold.ttf") }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFFFB800))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "STATEMENT",
                        fontFamily = primaryFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp,
                        color = Color.Black,
                        letterSpacing = 1.sp
                    )
                }
            }
            FcpTitlePresetType.CYBER_NEON -> {
                val primaryFont = remember { getFcpFontFamily(context, "Wotham.ttf") }
                val neonColor = if (colors.isDark) Color(0xFF00F0FF) else colors.primary
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(neonColor.copy(alpha = 0.12f))
                        .border(1.dp, neonColor, RoundedCornerShape(6.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "CYBER NEON",
                        fontFamily = primaryFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp,
                        color = neonColor,
                        letterSpacing = 1.5.sp
                    )
                }
            }
            FcpTitlePresetType.MINIMAL_CLEAN -> {
                val primaryFont = remember { getFcpFontFamily(context, "Comfortaa-Bold.ttf") }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(colors.cardSurface)
                        .border(0.5.dp, colors.cardBorder, RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Box(Modifier.width(2.5.dp).height(18.dp).background(accentCyan))
                    Column {
                        Text(
                            text = "LESS IS MORE",
                            fontFamily = primaryFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            color = inkMain
                        )
                        Text(
                            text = "CINEMATIC CUT",
                            fontFamily = primaryFont,
                            fontSize = 6.sp,
                            color = inkSub,
                            letterSpacing = 1.sp
                        )
                    }
                }
            }
            FcpTitlePresetType.RETRO_VHS -> {
                val primaryFont = remember { getFcpFontFamily(context, "Wotham.ttf") }
                val vhsBrush = Brush.horizontalGradient(listOf(Color(0xFFEC4899), accentCyan))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(2.dp))
                            .background(colors.error.copy(alpha = 0.14f))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Box(Modifier.size(4.dp).clip(CircleShape).background(colors.error))
                        Text("REC ●", fontSize = 6.sp, color = colors.error, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "SYNTHWAVE '84",
                        fontFamily = primaryFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp,
                        style = TextStyle(brush = vhsBrush)
                    )
                }
            }
            FcpTitlePresetType.LUXURY_SERIF -> {
                val primaryFont = remember { getFcpFontFamily(context, "Comfortaa-Bold.ttf") }
                val scriptFont = remember { getFcpFontFamily(context, "Thesignature.ttf") }
                val serifGold = if (colors.isDark) Color(0xFFD4AF37) else Color(0xFFB45309)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Collection",
                        fontFamily = scriptFont,
                        fontSize = 14.sp,
                        color = serifGold,
                        modifier = Modifier.offset(y = 2.dp).rotate(-4f)
                    )
                    Text(
                        text = "VOGUE NOIR",
                        fontFamily = primaryFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = inkMain,
                        letterSpacing = 3.sp
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(Modifier.width(10.dp).height(0.6.dp).background(serifGold))
                        Text("AUTUMN EDITION", fontSize = 5.5.sp, color = inkSub)
                        Box(Modifier.width(10.dp).height(0.6.dp).background(serifGold))
                    }
                }
            }
            FcpTitlePresetType.KINETIC_PUNCH -> {
                val primaryFont = remember { getFcpFontFamily(context, "Outfit-Bold.ttf") }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFFFFEB3B))
                            .padding(horizontal = 10.dp, vertical = 3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "DON'T MISS THIS",
                            fontFamily = primaryFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp,
                            color = Color.Black
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "WATCH TILL END",
                        fontFamily = primaryFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 6.5.sp,
                        color = inkMain
                    )
                }
            }
            FcpTitlePresetType.SUBTITLE_CARD -> {
                val primaryFont = remember { getFcpFontFamily(context, "Istok-Regular.ttf") }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.cardSurface)
                        .border(0.8.dp, colors.cardBorder, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Modern Subtitle Caption",
                        fontFamily = primaryFont,
                        fontSize = 9.sp,
                        color = inkMain,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
// ─────────────────────────────────────────────────────────────────────────────
// PRESET PREVIEW CARD (Visual preview + 1-tap Add / Apply buttons)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun FcpTitlePresetPreviewCard(
    preset: FcpTitlePresetType,
    isSelectedPreset: Boolean,
    onAddAsNew: () -> Unit,
    onApplyToSelected: () -> Unit
) {
    val colors = LocalOscellionColors.current
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.glassBg, shape)
            .border(
                width = if (isSelectedPreset) 1.5.dp else 0.5.dp,
                color = if (isSelectedPreset) colors.primary else colors.glassBorder,
                shape = shape
            )
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Visual Typographic Render
        MiniPresetVisualRender(
            preset = preset,
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
        )
        // Title and Category
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = preset.title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textMain,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = preset.subtitle,
                    fontSize = 9.5.sp,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(colors.primary.copy(alpha = 0.15f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = preset.category,
                    fontSize = 8.5.sp,
                    color = colors.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        // Action Buttons: Add Title & Apply Style
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Add as New Title Button
            PrimaryGradientButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onAddAsNew()
                },
                height = 32.dp,
                modifier = Modifier.weight(1.1f),
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
                Icon(Lucide.Plus, contentDescription = "Add", tint = Color.White, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add Title", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            }
            // Apply Style Button
            Box(
                modifier = Modifier
                    .weight(0.9f)
                    .height(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.glassBg)
                    .border(1.dp, colors.glassBorder, RoundedCornerShape(8.dp))
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onApplyToSelected()
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Apply Style",
                    color = colors.textMain,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
// ─────────────────────────────────────────────────────────────────────────────
// ANIMATION STUDIO COMPONENT (Live looping preview box, duration, In, Combo, Out)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun FcpTextAnimationStudio(
    layer: FcpTextLayer?,
    allLayers: List<FcpTextLayer>,
    onSelectLayer: (String) -> Unit,
    onUpdateLayer: (FcpTextLayer) -> Unit,
    onAddText: () -> Unit
) {
    val colors = LocalOscellionColors.current
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    if (layer == null) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Lucide.Film, contentDescription = "Video file", tint = colors.textMuted, modifier = Modifier.size(36.dp))
            Text("No Text Layer Selected", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.textMain)
            Text("Add or select a text layer to customize its In, Out, and Combo animations.", fontSize = 11.sp, color = colors.textMuted, textAlign = TextAlign.Center)
            PrimaryGradientButton(
                onClick = onAddText,
                height = 36.dp,
                contentPadding = PaddingValues(horizontal = 16.dp)
            ) {
                Icon(Lucide.Plus, contentDescription = "Add", tint = Color.White, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add Text Layer", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Layer Switcher (if multiple text layers exist)
        if (allLayers.size > 1) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .editorChromeFadeOnScrub(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "SELECT LAYER TO ANIMATE",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textMuted,
                    letterSpacing = 1.sp
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    allLayers.forEach { l ->
                        val isCurr = l.id == layer.id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isCurr) colors.primary else colors.glassBg)
                                .border(1.dp, if (isCurr) colors.primary else colors.glassBorder, RoundedCornerShape(8.dp))
                                .clickable { onSelectLayer(l.id) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = l.name,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isCurr) colors.onPrimary else colors.textMain
                            )
                        }
                    }
                }
            }
        }
        // ── 1. Live Looping Animated Preview Box ──────────────────────────────
        val infiniteTransition = rememberInfiniteTransition(label = "studioPreviewTrans_${layer.id}")
        val loopProgress by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "studioLoopProg_${layer.id}"
        )
        val t = loopProgress * 3.5f
        val animDur = layer.animationDurationSec.coerceIn(0.2f, 2.0f)
        val inProg = (t / animDur).coerceIn(0f, 1f)
        val outStart = (3.5f - animDur).coerceAtLeast(animDur)
        val outProg = if (t >= outStart) ((t - outStart) / animDur).coerceIn(0f, 1f) else 0f
        var previewAlpha = 1.0f
        var previewScaleX = 1.0f
        var previewScaleY = 1.0f
        var previewTransX = 0f
        var previewTransY = 0f
        var previewRotZ = 0f
        // Entrance calculation
        if (layer.inAnimation != TextInAnimation.NONE && inProg < 1f) {
            when (layer.inAnimation) {
                TextInAnimation.FADE_IN -> previewAlpha *= inProg
                TextInAnimation.SLIDE_UP -> {
                    previewAlpha *= inProg
                    previewTransY += (1f - inProg) * 35f
                }
                TextInAnimation.SLIDE_RIGHT -> {
                    previewAlpha *= inProg
                    previewTransX -= (1f - inProg) * 50f
                }
                TextInAnimation.ZOOM_IN -> {
                    previewAlpha *= inProg
                    val s = 0.35f + (0.65f * inProg)
                    previewScaleX *= s
                    previewScaleY *= s
                }
                TextInAnimation.BOUNCE_IN -> {
                    previewAlpha *= inProg
                    val b = if (inProg < 0.65f) (inProg / 0.65f) * 1.18f else 1.18f - ((inProg - 0.65f) / 0.35f) * 0.18f
                    previewScaleX *= b
                    previewScaleY *= b
                }
                TextInAnimation.FLIP_IN -> {
                    previewAlpha *= inProg
                    previewRotZ += (1f - inProg) * 18f
                    previewScaleY *= inProg
                }
                TextInAnimation.GLITCH_IN -> {
                    previewAlpha *= if (inProg < 0.3f && ((inProg * 20).toInt() % 2 == 0)) 0.2f else 1f
                    previewTransX += (kotlin.math.sin(inProg * 25f) * (1f - inProg) * 14f)
                }
                TextInAnimation.NONE, TextInAnimation.TYPEWRITER -> {}
            }
        }
        // Exit calculation
        if (layer.outAnimation != TextOutAnimation.NONE && outProg > 0f) {
            when (layer.outAnimation) {
                TextOutAnimation.FADE_OUT -> previewAlpha *= (1f - outProg)
                TextOutAnimation.SLIDE_DOWN -> {
                    previewAlpha *= (1f - outProg)
                    previewTransY += outProg * 35f
                }
                TextOutAnimation.SLIDE_LEFT -> {
                    previewAlpha *= (1f - outProg)
                    previewTransX -= outProg * 50f
                }
                TextOutAnimation.ZOOM_OUT -> {
                    previewAlpha *= (1f - outProg)
                    val s = 1f - (outProg * 0.5f)
                    previewScaleX *= s
                    previewScaleY *= s
                }
                TextOutAnimation.BLUR_OUT -> {
                    previewAlpha *= (1f - outProg)
                    val s = 1f + (outProg * 0.25f)
                    previewScaleX *= s
                    previewScaleY *= s
                }
                TextOutAnimation.FLIP_OUT -> {
                    previewAlpha *= (1f - outProg)
                    previewScaleY *= (1f - outProg)
                    previewRotZ -= outProg * 18f
                }
                TextOutAnimation.NONE -> {}
            }
        }
        // Combo continuous motion
        if (layer.comboAnimation != TextComboAnimation.NONE) {
            when (layer.comboAnimation) {
                TextComboAnimation.PULSE -> {
                    val p = 1f + 0.08f * kotlin.math.sin(t * 5f)
                    previewScaleX *= p
                    previewScaleY *= p
                }
                TextComboAnimation.WAVE_FLOAT -> {
                    previewTransY += 6f * kotlin.math.sin(t * 4f)
                }
                TextComboAnimation.NEON_FLICKER -> {
                    if (((t * 12).toInt() % 11 == 0)) previewAlpha *= 0.55f
                }
                TextComboAnimation.SHAKE -> {
                    previewTransX += 2.5f * kotlin.math.sin(t * 30f)
                    previewTransY += 2f * kotlin.math.cos(t * 26f)
                }
                TextComboAnimation.SWING -> {
                    previewRotZ += 3.5f * kotlin.math.sin(t * 3.5f)
                }
                TextComboAnimation.HEARTBEAT -> {
                    val beat = kotlin.math.sin(t * 6f).coerceAtLeast(0f)
                    val s = 1f + (beat * beat * 0.14f)
                    previewScaleX *= s
                    previewScaleY *= s
                }
                TextComboAnimation.NONE -> {}
            }
        }
        val primaryFont = remember(layer.primaryFontAsset) { getFcpFontFamily(context, layer.primaryFontAsset) }
        val scriptFont = remember(layer.scriptFontAsset) { getFcpFontFamily(context, layer.scriptFontAsset) }
        val previewBrush = remember(layer.isGradientText, layer.textColor, layer.secondaryTextColor) {
            if (layer.isGradientText) Brush.linearGradient(listOf(layer.textColor, layer.secondaryTextColor))
            else SolidColor(layer.textColor)
        }
        val liveDisplayText = if (layer.inAnimation == TextInAnimation.TYPEWRITER && inProg < 1f) {
            val len = (layer.primaryText.length * inProg).toInt().coerceAtLeast(1)
            layer.primaryText.take(len)
        } else layer.primaryText
        val animLum = layer.textColor.red * 0.299f + layer.textColor.green * 0.587f + layer.textColor.blue * 0.114f
        val animStageBg = if (colors.isDark) {
            colors.inputBg
        } else if (animLum > 0.72f && !layer.hasBackgroundPill) {
            colors.textMuted.copy(alpha = 0.78f)
        } else {
            colors.inputBg
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(animStageBg)
                .border(0.75.dp, colors.cardBorder, RoundedCornerShape(14.dp))
                .padding(10.dp)
        ) {
            // Live badge top-left
            Row(
                modifier = Modifier.align(Alignment.TopStart),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF22C55E))
                )
                Text(
                    text = "LIVE ANIMATION LOOP",
                    fontSize = 8.5.sp,
                    color = Color(0xFF22C55E),
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }
            // Central Animated Title
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = previewAlpha.coerceIn(0f, 1f)
                        scaleX = previewScaleX
                        scaleY = previewScaleY
                        translationX = previewTransX.dp.toPx()
                        translationY = previewTransY.dp.toPx()
                        rotationZ = previewRotZ
                    },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = liveDisplayText,
                            fontFamily = primaryFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp,
                            style = TextStyle(brush = previewBrush),
                            letterSpacing = layer.letterSpacingSp.sp,
                            textAlign = TextAlign.Center
                        )
                        if (layer.scriptText.isNotBlank()) {
                            Text(
                                text = layer.scriptText,
                                fontFamily = scriptFont,
                                fontSize = 22.sp,
                                color = layer.accentColor,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .offset(x = (-6).dp, y = (-8).dp)
                                    .rotate(-6f)
                            )
                        }
                    }
                    if (layer.subtitleText.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = layer.subtitleText,
                            fontFamily = primaryFont,
                            fontSize = 8.sp,
                            color = Color.White.copy(alpha = 0.8f),
                            letterSpacing = 1.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            // Bottom Badges
            Row(
                modifier = Modifier.align(Alignment.BottomCenter),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "In: ${layer.inAnimation.label}",
                    fontSize = 8.5.sp,
                    color = colors.primary,
                    fontWeight = FontWeight.Bold
                )
                Text("•", fontSize = 8.5.sp, color = colors.textMuted)
                Text(
                    text = "Loop: ${layer.comboAnimation.label}",
                    fontSize = 8.5.sp,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
                Text("•", fontSize = 8.5.sp, color = colors.textMuted)
                Text(
                    text = "Out: ${layer.outAnimation.label}",
                    fontSize = 8.5.sp,
                    color = colors.textMuted,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        // ── 2. Animation Speed Slider ─────────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .focusSliderContainer(
                    sliderId = "FcpTextAnimSpeed",
                    isDark = colors.isDark,
                    cornerRadius = 14.dp,
                    horizontalPadding = 8.dp,
                    verticalPadding = 4.dp
                ),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FieldLabel("Entrance & Exit Speed", value = "${String.format("%.2f", layer.animationDurationSec)}s")
            AppleSlider(
                value = layer.animationDurationSec,
                sliderId = "FcpTextAnimSpeed",
                onValueChange = { onUpdateLayer(layer.copy(animationDurationSec = it)) },
                valueRange = 0.2f..2.5f
            )
        }
        // ── 3. Entrance Animation (In) ────────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .editorChromeFadeOnScrub(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FieldLabel("Entrance Animation (In)", value = layer.inAnimation.label)
            val inAnims = TextInAnimation.values().toList()
            val chunks = inAnims.chunked(3)
            chunks.forEach { rowAnims ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowAnims.forEach { anim ->
                        val active = layer.inAnimation == anim
                        val icon = when (anim) {
                            TextInAnimation.NONE -> Lucide.Minus
                            TextInAnimation.FADE_IN -> Lucide.Sun
                            TextInAnimation.SLIDE_UP -> Lucide.ArrowUp
                            TextInAnimation.SLIDE_RIGHT -> Lucide.ArrowRight
                            TextInAnimation.ZOOM_IN -> Lucide.ZoomIn
                            TextInAnimation.TYPEWRITER -> Lucide.Pencil
                            TextInAnimation.BOUNCE_IN -> Lucide.ArrowUpRight
                            TextInAnimation.FLIP_IN -> Lucide.RotateCw
                            TextInAnimation.GLITCH_IN -> Lucide.Zap
                        }
                        FcpTypeButton(
                            label = anim.label,
                            icon = icon,
                            active = active,
                            modifier = Modifier.weight(1f)
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onUpdateLayer(layer.copy(inAnimation = anim))
                        }
                    }
                    if (rowAnims.size < 3) {
                        repeat(3 - rowAnims.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        // ── 4. Combo Animation (Continuous Loop) ──────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .editorChromeFadeOnScrub(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FieldLabel("Combo Animation (Loop While Visible)", value = layer.comboAnimation.label)
            val comboAnims = TextComboAnimation.values().toList()
            val chunks = comboAnims.chunked(3)
            chunks.forEach { rowAnims ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowAnims.forEach { anim ->
                        val active = layer.comboAnimation == anim
                        val icon = when (anim) {
                            TextComboAnimation.NONE -> Lucide.Minus
                            TextComboAnimation.PULSE -> Lucide.Activity
                            TextComboAnimation.WAVE_FLOAT -> Lucide.Move
                            TextComboAnimation.NEON_FLICKER -> Lucide.Zap
                            TextComboAnimation.SHAKE -> Lucide.Smartphone
                            TextComboAnimation.SWING -> Lucide.RotateCw
                            TextComboAnimation.HEARTBEAT -> Lucide.Heart
                        }
                        FcpTypeButton(
                            label = anim.label,
                            icon = icon,
                            active = active,
                            modifier = Modifier.weight(1f)
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onUpdateLayer(layer.copy(comboAnimation = anim))
                        }
                    }
                    if (rowAnims.size < 3) {
                        repeat(3 - rowAnims.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        // ── 5. Exit Animation (Out) ───────────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .editorChromeFadeOnScrub(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FieldLabel("Exit Animation (Out)", value = layer.outAnimation.label)
            val outAnims = TextOutAnimation.values().toList()
            val chunks = outAnims.chunked(3)
            chunks.forEach { rowAnims ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    rowAnims.forEach { anim ->
                        val active = layer.outAnimation == anim
                        val icon = when (anim) {
                            TextOutAnimation.NONE -> Lucide.Minus
                            TextOutAnimation.FADE_OUT -> Lucide.EyeOff
                            TextOutAnimation.SLIDE_DOWN -> Lucide.ArrowDown
                            TextOutAnimation.SLIDE_LEFT -> Lucide.ArrowLeft
                            TextOutAnimation.ZOOM_OUT -> Lucide.ZoomOut
                            TextOutAnimation.BLUR_OUT -> Lucide.Cloud
                            TextOutAnimation.FLIP_OUT -> Lucide.RotateCcw
                        }
                        FcpTypeButton(
                            label = anim.label,
                            icon = icon,
                            active = active,
                            modifier = Modifier.weight(1f)
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onUpdateLayer(layer.copy(outAnimation = anim))
                        }
                    }
                    if (rowAnims.size < 3) {
                        repeat(3 - rowAnims.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}
// ─────────────────────────────────────────────────────────────────────────────
// TITLES TAB CONTENT (Segmented Navigation: Layers, Presets, Animations)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
internal fun TitlesTabContent(
    textLayers: List<FcpTextLayer>,
    selectedLayerId: String,
    totalDurationSec: Float = 30f,
    onSelectLayer: (String) -> Unit,
    onUpdateLayer: (FcpTextLayer) -> Unit,
    onAddLayer: (FcpTitlePresetType?) -> Unit,
    onDeleteLayer: (String) -> Unit,
    onDuplicateLayer: (String) -> Unit,
    onMoveLayer: (Int, Int) -> Unit,
    onAddCustomLayer: (FcpTextLayer) -> Unit = {}
) {
    val colors = LocalOscellionColors.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var currentSubSection by remember { mutableStateOf(TitlesSubSection.STYLE) }
    var selectedCategoryFilter by remember { mutableStateOf("All") }
    var selectedStylePill by remember { mutableStateOf("Color") }
    var showColorWheel by remember { mutableStateOf(false) }
    var showTimelineRange by remember { mutableStateOf(false) }
    val activeLayer = textLayers.find { it.id == selectedLayerId } ?: textLayers.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // ── 1. CapCut Header Bar: 4 Style Tabs + Quick Add Text ───────────────
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.inputBg)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    TitlesSubSection.values().forEach { sub ->
                        val isActive = currentSubSection == sub
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isActive) colors.cardSurfaceElevated else Color.Transparent)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    currentSubSection = sub
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = sub.label,
                                fontSize = 11.5.sp,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                color = if (isActive) colors.textMain else colors.textMuted,
                                maxLines = 1
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.primary)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAddLayer(null)
                        }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Lucide.Plus, contentDescription = "Add Text", tint = colors.onPrimary, modifier = Modifier.size(14.dp))
                        Text("Add", color = colors.onPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // ── 2. Active Text Layer Selector Strip (Clean Single Row) ─────────────
        if (textLayers.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    textLayers.forEachIndexed { idx, l ->
                        val isSel = l.id == activeLayer?.id
                        Row(
                            modifier = Modifier
                                .height(30.dp)
                                .clip(CircleShape)
                                .background(if (isSel) colors.primary.copy(alpha = 0.16f) else colors.inputBg)
                                .border(
                                    width = if (isSel) 1.dp else 0.5.dp,
                                    color = if (isSel) colors.primary else colors.glassBorder,
                                    shape = CircleShape
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectLayer(l.id)
                                }
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = l.primaryText.ifBlank { "Text ${idx + 1}" },
                                fontSize = 11.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSel) colors.primary else colors.textMain,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 88.dp)
                            )
                            if (isSel) {
                                Icon(
                                    imageVector = if (l.isVisible) Lucide.Eye else Lucide.EyeOff,
                                    contentDescription = "Toggle Visibility",
                                    tint = if (l.isVisible) colors.primary else colors.textMuted,
                                    modifier = Modifier
                                        .size(13.dp)
                                        .clickable { onUpdateLayer(l.copy(isVisible = !l.isVisible)) }
                                )
                                Icon(
                                    imageVector = Lucide.Copy,
                                    contentDescription = "Duplicate",
                                    tint = colors.textMuted,
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clickable { onDuplicateLayer(l.id) }
                                )
                                Icon(
                                    imageVector = Lucide.Trash2,
                                    contentDescription = "Delete",
                                    tint = colors.error,
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clickable { onDeleteLayer(l.id) }
                                )
                            }
                        }
                    }

                    if (activeLayer != null) {
                        Box(
                            modifier = Modifier
                                .height(30.dp)
                                .clip(CircleShape)
                                .background(if (showTimelineRange) colors.primary.copy(alpha = 0.16f) else colors.inputBg)
                                .clickable { showTimelineRange = !showTimelineRange }
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Range",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (showTimelineRange) colors.primary else colors.textMuted
                            )
                        }
                    }
                }
            }
        }

        if (showTimelineRange && activeLayer != null) {
            item {
                FcpTextTimelineRangeCard(
                    layerName = activeLayer.name,
                    timelineStartSec = activeLayer.timelineStartSec,
                    timelineEndSec = activeLayer.timelineEndSec,
                    totalDurationSec = totalDurationSec,
                    onRangeChange = { newSt, newEn ->
                        onUpdateLayer(activeLayer.copy(timelineStartSec = newSt, timelineEndSec = newEn))
                    }
                )
            }
        }

        // ── 3. Content Routing by CapCut Sub-Section ──────────────────────────
        when (currentSubSection) {
            TitlesSubSection.STYLE -> {
                if (activeLayer == null) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.primary)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onAddLayer(null)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Lucide.Plus, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(15.dp))
                                    Text("Add Text", color = colors.onPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    // Quick CapCut Style Presets Strip directly accessible
                    item {
                        FieldLabel("Tap Preset to Add")
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FcpTitlePresetType.values().forEach { preset ->
                                Column(
                                    modifier = Modifier
                                        .width(104.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.inputBg)
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onAddLayer(preset)
                                        }
                                        .padding(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    MiniPresetVisualRender(
                                        preset = preset,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(54.dp)
                                    )
                                    Text(
                                        text = preset.title,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textMain,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Live Text Inputs (Single clean row/stack, no card wrapper)
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            FcpTextInput(
                                value = activeLayer.primaryText,
                                placeholder = "Enter text...",
                                onValueChange = { onUpdateLayer(activeLayer.copy(primaryText = it)) }
                            )
                            val usesScript = activeLayer.presetType in listOf(
                                FcpTitlePresetType.SCRIPT_HEADLINE,
                                FcpTitlePresetType.GOLD_3D,
                                FcpTitlePresetType.DESIGN_CONTRAST,
                                FcpTitlePresetType.RETRO_VHS,
                                FcpTitlePresetType.LUXURY_SERIF,
                                FcpTitlePresetType.KINETIC_PUNCH
                            )
                            if (usesScript || activeLayer.presetType != FcpTitlePresetType.SUBTITLE_CARD) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (usesScript) {
                                        Box(Modifier.weight(1f)) {
                                            FcpTextInput(
                                                value = activeLayer.scriptText,
                                                placeholder = "Script accent...",
                                                onValueChange = { onUpdateLayer(activeLayer.copy(scriptText = it)) }
                                            )
                                        }
                                    }
                                    if (activeLayer.presetType != FcpTitlePresetType.DESIGN_CONTRAST) {
                                        Box(Modifier.weight(1f)) {
                                            FcpTextInput(
                                                value = activeLayer.subtitleText,
                                                placeholder = "Subtitle...",
                                                onValueChange = { onUpdateLayer(activeLayer.copy(subtitleText = it)) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 1-Tap Horizontal CapCut Presets Strip (Live-apply on active text!)
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FieldLabel("Text Presets", value = activeLayer.presetType.title)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FcpTitlePresetType.values().forEach { preset ->
                                    val isPresetActive = activeLayer.presetType == preset
                                    Column(
                                        modifier = Modifier
                                            .width(98.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isPresetActive) colors.primary.copy(alpha = 0.14f) else colors.inputBg)
                                            .border(
                                                width = if (isPresetActive) 1.25.dp else 0.5.dp,
                                                color = if (isPresetActive) colors.primary else colors.glassBorder,
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onUpdateLayer(applyFcpTitlePreset(activeLayer, preset))
                                            }
                                            .padding(5.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        MiniPresetVisualRender(
                                            preset = preset,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(50.dp)
                                        )
                                        Text(
                                            text = preset.title,
                                            fontSize = 10.sp,
                                            fontWeight = if (isPresetActive) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isPresetActive) colors.primary else colors.textMain,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Quick CapCut "Aa" WordArt Styles Strip + Size (8..120 pt + S/M/L/XL) + Alignment
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // 1-Tap CapCut WordArt "Aa" Style Swatches
                            data class CapCutAaStyle(
                                val label: String,
                                val fill: Color,
                                val stroke: Color,
                                val strokeW: Float,
                                val pill: Boolean,
                                val pillColor: Color,
                                val grad: Color? = null
                            )
                            val aaStyles = remember {
                                listOf(
                                    CapCutAaStyle("Classic", Color.White, Color.Black, 0f, false, Color(0xA6000000)),
                                    CapCutAaStyle("Yellow", Color(0xFFFFD60A), Color.Black, 3f, false, Color(0xA6000000)),
                                    CapCutAaStyle("Outline", Color.White, Color.Black, 3.5f, false, Color(0xA6000000)),
                                    CapCutAaStyle("Neon", Color(0xFF00F0FF), Color(0xFF003B46), 3.5f, false, Color(0xA6000000)),
                                    CapCutAaStyle("Sunset", Color(0xFFFF5E3A), Color.Black, 2f, false, Color(0xA6000000), Color(0xFFFF2A68)),
                                    CapCutAaStyle("Gold", Color(0xFFFFDF00), Color(0xFF5C3A00), 2.5f, false, Color(0xA6000000), Color(0xFFD4AF37)),
                                    CapCutAaStyle("Box", Color.White, Color.Black, 0f, true, Color(0xCC000000)),
                                    CapCutAaStyle("Sticker", Color.Black, Color.White, 3f, true, Color(0xFFE6FF00))
                                )
                            }
                            FieldLabel("Styles", value = "${activeLayer.fontSizeSp.toInt()} pt")
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                aaStyles.forEach { st ->
                                    Box(
                                        modifier = Modifier
                                            .size(width = 46.dp, height = 38.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (st.pill) st.pillColor else CapCutColors.ElevatedBg)
                                            .border(0.6.dp, colors.glassBorder, RoundedCornerShape(8.dp))
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onUpdateLayer(
                                                    activeLayer.copy(
                                                        textColor = st.fill,
                                                        isGradientText = st.grad != null,
                                                        secondaryTextColor = st.grad ?: activeLayer.secondaryTextColor,
                                                        strokeWidthDp = st.strokeW,
                                                        strokeColor = st.stroke,
                                                        hasBackgroundPill = st.pill,
                                                        backgroundPillColor = st.pillColor
                                                    )
                                                )
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (st.strokeW > 0f) {
                                            Text(
                                                text = "Aa",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Black,
                                                style = TextStyle(
                                                    color = st.stroke,
                                                    drawStyle = Stroke(width = 3.5f, join = StrokeJoin.Round)
                                                )
                                            )
                                        }
                                        Text(
                                            text = "Aa",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Black,
                                            style = if (st.grad != null) {
                                                TextStyle(brush = Brush.linearGradient(listOf(st.fill, st.grad)))
                                            } else {
                                                TextStyle(color = st.fill)
                                            }
                                        )
                                    }
                                }
                            }

                            // Quick Size Chips (- / S / M / L / XL / +) + Alignment
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(colors.inputBg)
                                        .clickable {
                                            onUpdateLayer(activeLayer.copy(fontSizeSp = (activeLayer.fontSizeSp - 2f).coerceIn(8f, 120f)))
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("-", color = colors.textMain, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }
                                listOf("S" to 14f, "M" to 24f, "L" to 38f, "XL" to 58f).forEach { (tag, sz) ->
                                    val close = kotlin.math.abs(activeLayer.fontSizeSp - sz) < 2.5f
                                    Box(
                                        modifier = Modifier
                                            .height(28.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(if (close) colors.primary else colors.inputBg)
                                            .clickable { onUpdateLayer(activeLayer.copy(fontSizeSp = sz)) }
                                            .padding(horizontal = 9.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(tag, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = if (close) colors.onPrimary else colors.textMain)
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(colors.inputBg)
                                        .clickable {
                                            onUpdateLayer(activeLayer.copy(fontSizeSp = (activeLayer.fontSizeSp + 2f).coerceIn(8f, 120f)))
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("+", color = colors.textMain, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }
                                Spacer(Modifier.width(4.dp))
                                listOf("Left", "Center", "Right").forEach { al ->
                                    val isAl = activeLayer.textAlignMode == al
                                    Box(
                                        modifier = Modifier
                                            .height(28.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(if (isAl) colors.primary else colors.inputBg)
                                            .clickable { onUpdateLayer(activeLayer.copy(textAlignMode = al)) }
                                            .padding(horizontal = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(al, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = if (isAl) colors.onPrimary else colors.textMuted)
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(
                                    Modifier
                                        .weight(1f)
                                        .focusSliderContainer(
                                            sliderId = "CapCutTextSize_${activeLayer.id}",
                                            isDark = colors.isDark,
                                            cornerRadius = 12.dp,
                                            horizontalPadding = 8.dp,
                                            verticalPadding = 4.dp
                                        )
                                ) {
                                    FieldLabel("Size (Drag Corner)", value = "${activeLayer.fontSizeSp.toInt()} pt")
                                    AppleSlider(
                                        value = activeLayer.fontSizeSp,
                                        sliderId = "CapCutTextSize_${activeLayer.id}",
                                        onValueChange = { onUpdateLayer(activeLayer.copy(fontSizeSp = it)) },
                                        valueRange = 8f..120f
                                    )
                                }
                                Column(
                                    Modifier
                                        .weight(1f)
                                        .focusSliderContainer(
                                            sliderId = "CapCutTextTrack_${activeLayer.id}",
                                            isDark = colors.isDark,
                                            cornerRadius = 12.dp,
                                            horizontalPadding = 8.dp,
                                            verticalPadding = 4.dp
                                        )
                                ) {
                                    FieldLabel("Spacing", value = "${String.format("%.1f", activeLayer.letterSpacingSp)} sp")
                                    AppleSlider(
                                        value = activeLayer.letterSpacingSp,
                                        sliderId = "CapCutTextTrack_${activeLayer.id}",
                                        onValueChange = { onUpdateLayer(activeLayer.copy(letterSpacingSp = it)) },
                                        valueRange = 0f..10f
                                    )
                                }
                            }
                        }
                    }

                    // CapCut Style Sub-Pills: Text | Stroke | Backdrop | Effects
                    item {
                        val styleModes = listOf("Color", "Stroke", "Backdrop", "Effects")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            styleModes.forEach { m ->
                                val isSel = selectedStylePill == m
                                Box(
                                    modifier = Modifier
                                        .height(30.dp)
                                        .clip(CircleShape)
                                        .background(if (isSel) colors.primary else colors.inputBg)
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            selectedStylePill = m
                                        }
                                        .padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = m,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSel) colors.onPrimary else colors.textMain
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .height(30.dp)
                                    .clip(CircleShape)
                                    .background(colors.inputBg)
                                    .clickable {
                                        onUpdateLayer(activeLayer.copy(offsetX = 0f, offsetY = 0f, rotationDeg = 0f))
                                        ToastManager.showToast("Centered on canvas")
                                    }
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Center", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textMuted)
                            }
                        }
                    }

                    // Active Style Sub-Panel
                    item {
                        when (selectedStylePill) {
                            "Color" -> {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    // 1-Tap Color Swatch Strip + Solid/Gradient + Custom Wheel
                                    val swatches = listOf(
                                        Color(0xFFFFFFFF),
                                        Color(0xFF000000),
                                        Color(0xFFFFD60A),
                                        Color(0xFF00E5FF),
                                        Color(0xFFFF3B30),
                                        Color(0xFF0A84FF),
                                        Color(0xFF34C759),
                                        Color(0xFFFF2D55),
                                        Color(0xFFFF9F0A),
                                        Color(0xFFBF5AF2)
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        swatches.forEach { c ->
                                            val isCur = !activeLayer.isGradientText && (c.toArgb() and 0xFFFFFF) == (activeLayer.textColor.toArgb() and 0xFFFFFF)
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(c)
                                                    .border(
                                                        width = if (isCur) 2.dp else 1.dp,
                                                        color = if (isCur) colors.primary else colors.glassBorder,
                                                        shape = CircleShape
                                                    )
                                                    .clickable {
                                                        onUpdateLayer(activeLayer.copy(isGradientText = false, textColor = c))
                                                    }
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .height(28.dp)
                                                .clip(CircleShape)
                                                .background(if (showColorWheel) colors.primary.copy(alpha = 0.16f) else colors.inputBg)
                                                .border(0.75.dp, if (showColorWheel) colors.primary else colors.glassBorder, CircleShape)
                                                .clickable { showColorWheel = !showColorWheel }
                                                .padding(horizontal = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("Wheel", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = colors.textMain)
                                        }
                                    }

                                    if (showColorWheel) {
                                        InlineColorPicker(
                                            initialColor = activeLayer.textColor,
                                            onColorChange = { onUpdateLayer(activeLayer.copy(isGradientText = false, textColor = it)) }
                                        )
                                    }

                                    // Gradient Presets Strip
                                    val gradientPresets = listOf(
                                        "Sunset" to Pair(Color(0xFFFF5E3A), Color(0xFFFF2A68)),
                                        "Cyber" to Pair(Color(0xFF00F2FE), Color(0xFF4FACFE)),
                                        "Aurora" to Pair(Color(0xFF00FF87), Color(0xFF60EFFF)),
                                        "Gold" to Pair(Color(0xFFFFDF00), Color(0xFFD4AF37)),
                                        "Royal" to Pair(Color(0xFF8A2387), Color(0xFFE94057)),
                                        "Ocean" to Pair(Color(0xFF2E3192), Color(0xFF1BFFFF))
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        gradientPresets.forEach { (name, pair) ->
                                            val isGradActive = activeLayer.isGradientText && activeLayer.textColor == pair.first && activeLayer.secondaryTextColor == pair.second
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(Brush.linearGradient(listOf(pair.first, pair.second)))
                                                    .border(if (isGradActive) 2.dp else 0.5.dp, if (isGradActive) Color.White else Color.Transparent, CircleShape)
                                                    .clickable {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        onUpdateLayer(activeLayer.copy(isGradientText = true, textColor = pair.first, secondaryTextColor = pair.second))
                                                    }
                                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Text(name, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                            }
                                        }
                                    }
                                }
                            }
                            "Stroke" -> {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val strokeSwatches = listOf(
                                        Color(0xFF000000),
                                        Color(0xFFFFFFFF),
                                        Color(0xFF00E5FF),
                                        Color(0xFFFFD60A),
                                        Color(0xFFFF3B30),
                                        Color(0xFF0A84FF),
                                        Color(0xFFBF5AF2)
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .height(28.dp)
                                                .clip(CircleShape)
                                                .background(if (activeLayer.strokeWidthDp <= 0.1f) colors.primary.copy(alpha = 0.16f) else colors.inputBg)
                                                .border(0.75.dp, if (activeLayer.strokeWidthDp <= 0.1f) colors.primary else colors.glassBorder, CircleShape)
                                                .clickable { onUpdateLayer(activeLayer.copy(strokeWidthDp = 0f)) }
                                                .padding(horizontal = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("Off", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = colors.textMain)
                                        }
                                        strokeSwatches.forEach { sc ->
                                            val isCur = activeLayer.strokeWidthDp > 0.1f && (sc.toArgb() and 0xFFFFFF) == (activeLayer.strokeColor.toArgb() and 0xFFFFFF)
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(sc)
                                                    .border(if (isCur) 2.dp else 1.dp, if (isCur) colors.primary else colors.glassBorder, CircleShape)
                                                    .clickable {
                                                        val nextW = if (activeLayer.strokeWidthDp <= 0.1f) 3f else activeLayer.strokeWidthDp
                                                        onUpdateLayer(activeLayer.copy(strokeColor = sc, strokeWidthDp = nextW))
                                                    }
                                            )
                                        }
                                    }
                                    Column(
                                        Modifier
                                            .fillMaxWidth()
                                            .focusSliderContainer(
                                                sliderId = "CapCutStrokeW_${activeLayer.id}",
                                                isDark = colors.isDark,
                                                cornerRadius = 12.dp,
                                                horizontalPadding = 8.dp,
                                                verticalPadding = 4.dp
                                            )
                                    ) {
                                        FieldLabel("Stroke Thickness", value = "${String.format("%.1f", activeLayer.strokeWidthDp)} dp")
                                        AppleSlider(
                                            value = activeLayer.strokeWidthDp,
                                            sliderId = "CapCutStrokeW_${activeLayer.id}",
                                            onValueChange = { onUpdateLayer(activeLayer.copy(strokeWidthDp = it)) },
                                            valueRange = 0f..8f
                                        )
                                    }
                                }
                            }
                            "Backdrop" -> {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Pill Backdrop", color = colors.textMain, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        SmallSwitch(
                                            checked = activeLayer.hasBackgroundPill,
                                            onCheckedChange = { onUpdateLayer(activeLayer.copy(hasBackgroundPill = it)) }
                                        )
                                    }
                                    val pillColors = listOf(
                                        Color(0xA6000000),
                                        Color(0xE6FFFFFF),
                                        Color(0xD90A84FF),
                                        Color(0xD9FF3B30),
                                        Color(0xD9FF9F0A),
                                        Color(0xD910B981)
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        pillColors.forEach { pc ->
                                            val isCur = activeLayer.hasBackgroundPill && activeLayer.backgroundPillColor == pc
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(pc)
                                                    .border(if (isCur) 2.dp else 1.dp, if (isCur) colors.primary else colors.glassBorder, CircleShape)
                                                    .clickable {
                                                        onUpdateLayer(activeLayer.copy(hasBackgroundPill = true, backgroundPillColor = pc))
                                                    }
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            FieldLabel("Opacity", value = "${(activeLayer.opacity * 100).toInt()}%")
                                            AppleSlider(
                                                value = activeLayer.opacity,
                                                sliderId = "CapCutOpacity_${activeLayer.id}",
                                                onValueChange = { onUpdateLayer(activeLayer.copy(opacity = it)) },
                                                valueRange = 0.1f..1f
                                            )
                                        }
                                        Column(Modifier.weight(1f)) {
                                            FieldLabel("Rotation", value = "${activeLayer.rotationDeg.toInt()}°")
                                            AppleSlider(
                                                value = activeLayer.rotationDeg,
                                                sliderId = "CapCutRot_${activeLayer.id}",
                                                onValueChange = { onUpdateLayer(activeLayer.copy(rotationDeg = it)) },
                                                valueRange = -180f..180f
                                            )
                                        }
                                    }
                                }
                            }
                            else -> {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Drop Shadow", color = colors.textMain, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        SmallSwitch(
                                            checked = activeLayer.hasDropShadow,
                                            onCheckedChange = { onUpdateLayer(activeLayer.copy(hasDropShadow = it)) }
                                        )
                                    }
                                    FieldLabel("Blend Mode", value = activeLayer.blendMode)
                                    val blendModes = listOf("Normal", "Screen", "Overlay", "Multiply", "Add")
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        blendModes.forEach { mode ->
                                            ShapePill(
                                                label = mode,
                                                active = activeLayer.blendMode == mode,
                                                onClick = { onUpdateLayer(activeLayer.copy(blendMode = mode)) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Quick Sticker / Tag Badges
                    item {
                        FcpQuickStickerStrip(
                            onAddSticker = { sticker ->
                                val staggeredY = -80f + ((textLayers.size % 3) * 32f)
                                val newLayer = FcpTextLayer(
                                    name = sticker.label,
                                    presetType = FcpTitlePresetType.SUBTITLE_CARD,
                                    primaryText = sticker.label,
                                    scriptText = "",
                                    subtitleText = "",
                                    badgeText = "",
                                    fontSizeSp = 16f,
                                    accentColor = sticker.badgeColor,
                                    textColor = Color.White,
                                    secondaryTextColor = sticker.badgeColor,
                                    offsetY = staggeredY,
                                    hasBackgroundPill = true,
                                    backgroundPillColor = sticker.badgeColor.copy(alpha = 0.85f)
                                )
                                onAddCustomLayer(newLayer)
                                ToastManager.showToast("${sticker.label} added")
                            }
                        )
                    }
                }
            }

            TitlesSubSection.PRESETS -> {
                // Category Filter Capsules
                item {
                    val categories = listOf("All", "Editorial", "Cinematic", "3D Titles", "Minimal", "Modern", "Retro", "Luxury", "Social", "Captions", "VFX")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        categories.forEach { cat ->
                            val isSel = selectedCategoryFilter == cat
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (isSel) colors.primary else colors.inputBg)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedCategoryFilter = cat
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = cat,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSel) colors.onPrimary else colors.textMuted
                                )
                            }
                        }
                    }
                }

                // Clean CapCut 3-Column Visual Presets Grid (1-tap Apply / + Add)
                val allPresets = FcpTitlePresetType.values().toList()
                val filteredPresets = if (selectedCategoryFilter == "All") allPresets else allPresets.filter { it.category.equals(selectedCategoryFilter, ignoreCase = true) }
                items(filteredPresets.chunked(3), key = { row -> row.joinToString("_") { it.name } }) { rowPresets ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowPresets.forEach { preset ->
                            val isSel = activeLayer?.presetType == preset
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSel) colors.primary.copy(alpha = 0.12f) else colors.inputBg)
                                    .border(
                                        width = if (isSel) 1.5.dp else 0.5.dp,
                                        color = if (isSel) colors.primary else colors.glassBorder,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (activeLayer != null) {
                                            onUpdateLayer(applyFcpTitlePreset(activeLayer, preset))
                                            ToastManager.showToast("Applied ${preset.title}")
                                        } else {
                                            onAddLayer(preset)
                                        }
                                    }
                                    .padding(6.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Box {
                                        MiniPresetVisualRender(
                                            preset = preset,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(58.dp)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(3.dp)
                                                .size(18.dp)
                                                .clip(CircleShape)
                                                .background(colors.primary)
                                                .clickable {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onAddLayer(preset)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Lucide.Plus, contentDescription = "Add Preset", tint = colors.onPrimary, modifier = Modifier.size(11.dp))
                                        }
                                    }
                                    Text(
                                        text = preset.title,
                                        fontSize = 10.sp,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSel) colors.primary else colors.textMain,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                        repeat(3 - rowPresets.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            TitlesSubSection.FONTS -> {
                if (activeLayer == null) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.primary)
                                .clickable { onAddLayer(null) }
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Add Text to Pick Font", color = colors.onPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    items(AllFcpFonts.chunked(3), key = { row -> row.joinToString("_") { it.fileName } }) { rowFonts ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowFonts.forEach { fontItem ->
                                val isSel = activeLayer.primaryFontAsset == fontItem.fileName
                                val family = remember(fontItem.fileName) { getFcpFontFamily(context, fontItem.fileName) }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSel) colors.primary.copy(alpha = 0.14f) else colors.inputBg)
                                        .border(
                                            width = if (isSel) 1.5.dp else 0.5.dp,
                                            color = if (isSel) colors.primary else colors.glassBorder,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onUpdateLayer(activeLayer.copy(primaryFontAsset = fontItem.fileName))
                                        }
                                        .padding(vertical = 10.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Aa",
                                        fontFamily = family,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSel) colors.primary else colors.textMain
                                    )
                                    Text(
                                        text = fontItem.name,
                                        fontSize = 10.sp,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSel) colors.primary else colors.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            repeat(3 - rowFonts.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            TitlesSubSection.ANIMATIONS -> {
                item {
                    FcpTextAnimationStudio(
                        layer = activeLayer,
                        allLayers = textLayers,
                        onSelectLayer = onSelectLayer,
                        onUpdateLayer = onUpdateLayer,
                        onAddText = { onAddLayer(null) }
                    )
                }
            }
        }
    }
}
@Composable
private fun FcpTextInput(
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit
) {
    val colors = LocalOscellionColors.current
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(colors.bg)
            .border(1.dp, colors.glassBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp),
        textStyle = TextStyle(
            fontSize = 12.5.sp,
            color = colors.textMain,
            fontWeight = FontWeight.Medium
        ),
        singleLine = true,
        cursorBrush = SolidColor(colors.primary),
        decorationBox = { innerTextField ->
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(placeholder, color = colors.textMuted.copy(alpha = 0.5f), fontSize = 12.5.sp)
                }
                innerTextField()
            }
        }
    )
}
// ============================================================================
// REUSABLE WORKSPACE COMPONENTS (Matching ChromaStudio Workspace)
// ============================================================================
@Composable
private fun ShapePill(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalOscellionColors.current
    val shape = remember { RoundedCornerShape(8.dp) }
    Text(
        text = label,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = if (active) colors.onPrimary else colors.textMuted,
        modifier = Modifier
            .clip(shape)
            .background(if (active) colors.primary else colors.glassBg, shape)
            .border(0.5.dp, if (active) colors.primary else colors.glassBorder, shape)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    )
}
@Composable
private fun AspectRatioBoxIcon(
    aspect: FcpAspectRatio,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalOscellionColors.current
    val strokeColor = if (active) colors.onPrimary else colors.textMuted
    val fillColor = if (active) colors.onPrimary.copy(alpha = 0.28f) else Color.Transparent
    Box(
        modifier = modifier.size(24.dp),
        contentAlignment = Alignment.Center
    ) {
        val (w, h) = when (aspect) {
            FcpAspectRatio.VERTICAL_9_16 -> 10.dp to 17.dp
            FcpAspectRatio.SQUARE_1_1 -> 14.dp to 14.dp
            FcpAspectRatio.WIDESCREEN_16_9 -> 17.dp to 10.dp
            FcpAspectRatio.CINEMATIC_21_9 -> 19.dp to 8.dp
        }
        Box(
            modifier = Modifier
                .size(w, h)
                .clip(RoundedCornerShape(2.5.dp))
                .background(fillColor)
                .border(1.5.dp, strokeColor, RoundedCornerShape(2.5.dp))
        )
    }
}
@Composable
private fun AspectRatioPill(
    aspect: FcpAspectRatio,
    active: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalOscellionColors.current
    val shape = remember { RoundedCornerShape(50) }
    val haptic = LocalHapticFeedback.current
    val shortLabel = when (aspect) {
        FcpAspectRatio.VERTICAL_9_16 -> "9:16"
        FcpAspectRatio.SQUARE_1_1 -> "1:1"
        FcpAspectRatio.WIDESCREEN_16_9 -> "16:9"
        FcpAspectRatio.CINEMATIC_21_9 -> "21:9"
    }
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (active) colors.primary else colors.cardSurface, shape)
            .border(0.5.dp, if (active) colors.primary else colors.cardBorder, shape)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            AspectRatioBoxIcon(
                aspect = aspect,
                active = active
            )
            Text(
                text = shortLabel,
                fontSize = 11.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                color = if (active) Color.White else colors.textMain,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
@Composable
private fun FcpVisualEffectsOverlay(
    effect: FcpVisualEffect,
    intensity: Float,
    currentTimeSecProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    if (effect == FcpVisualEffect.NONE || intensity <= 0f) return
    val currentTimeSec = currentTimeSecProvider()
    val clampedIntensity = intensity.coerceIn(0f, 1f)
    val timeSeed = (currentTimeSec * 60f).toInt()
    when (effect) {
        FcpVisualEffect.GLITCH -> {
            Canvas(modifier = modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val random = kotlin.random.Random(timeSeed)
                // 1. Digital RGB scanlines
                val scanlineSpacing = 6.dp.toPx()
                var y = 0f
                while (y < h) {
                    drawLine(
                        color = Color.Black.copy(alpha = 0.16f * clampedIntensity),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.5.dp.toPx()
                    )
                    y += scanlineSpacing
                }
                // 2. Horizontal chromatic glitch bars
                val barCount = (3 * clampedIntensity).toInt() + 1
                for (b in 0 until barCount) {
                    val barY = random.nextFloat() * (h - 20.dp.toPx())
                    val barH = (random.nextFloat() * 18.dp.toPx() + 6.dp.toPx())
                    val offsetX = (random.nextFloat() * 30.dp.toPx() - 15.dp.toPx()) * clampedIntensity
                    // Cyan channel slice
                    drawRect(
                        color = Color(0xFF00F0FF).copy(alpha = 0.28f * clampedIntensity),
                        topLeft = Offset(offsetX, barY),
                        size = Size(w, barH)
                    )
                    // Magenta channel slice
                    drawRect(
                        color = Color(0xFFFF0055).copy(alpha = 0.28f * clampedIntensity),
                        topLeft = Offset(-offsetX * 0.8f, barY + 2.dp.toPx()),
                        size = Size(w, barH)
                    )
                }
            }
        }
        FcpVisualEffect.CYBER_SCANLINE -> {
            Canvas(modifier = modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val spacing = 8.dp.toPx()
                var y = ((currentTimeSec * 50f) % spacing)
                while (y < h) {
                    drawLine(
                        color = Color(0xFF00FFCC).copy(alpha = 0.18f * clampedIntensity),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                    y += spacing
                }
                drawRect(
                    color = Color(0xFF0A84FF).copy(alpha = 0.05f * clampedIntensity),
                    size = size
                )
            }
        }
        FcpVisualEffect.VHS_RETRO -> {
            Canvas(modifier = modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                // CRT scanlines
                var y = 0f
                while (y < h) {
                    drawLine(
                        color = Color.Black.copy(alpha = 0.14f * clampedIntensity),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                    y += 4.dp.toPx()
                }
                // Rolling VHS tracking noise band
                val trackingY = ((currentTimeSec * 140f) % (h + 60.dp.toPx())) - 30.dp.toPx()
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.15f * clampedIntensity),
                            Color(0xFF00FFCC).copy(alpha = 0.12f * clampedIntensity),
                            Color.Transparent
                        ),
                        startY = trackingY - 20.dp.toPx(),
                        endY = trackingY + 30.dp.toPx()
                    ),
                    topLeft = Offset(0f, trackingY - 20.dp.toPx()),
                    size = Size(w, 50.dp.toPx())
                )
            }
        }
        FcpVisualEffect.FILM_GRAIN -> {
            Canvas(modifier = modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val random = kotlin.random.Random(timeSeed)
                // 35mm dynamic grain micro-dots
                val dotCount = (180 * clampedIntensity).toInt()
                for (i in 0 until dotCount) {
                    val dx = random.nextFloat() * w
                    val dy = random.nextFloat() * h
                    val radius = random.nextFloat() * 1.5.dp.toPx() + 0.5.dp.toPx()
                    val isLight = random.nextBoolean()
                    drawCircle(
                        color = if (isLight) Color.White.copy(alpha = 0.18f * clampedIntensity)
                                else Color.Black.copy(alpha = 0.18f * clampedIntensity),
                        radius = radius,
                        center = Offset(dx, dy)
                    )
                }
                // Subtle warm film emulsion wash
                drawRect(
                    color = Color(0xFFFFAA33).copy(alpha = 0.05f * clampedIntensity)
                )
            }
        }
        FcpVisualEffect.CINEMA_BLOOM -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFF6D6).copy(alpha = 0.32f * clampedIntensity),
                                Color(0xFFFFD180).copy(alpha = 0.16f * clampedIntensity),
                                Color.Transparent
                            )
                        )
                    )
            )
        }
        FcpVisualEffect.PRISM_SPLIT -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFFFF0055).copy(alpha = 0.22f * clampedIntensity),
                                Color.Transparent,
                                Color(0xFF00E5FF).copy(alpha = 0.22f * clampedIntensity)
                            )
                        )
                    )
            )
        }
        FcpVisualEffect.VIGNETTE_MOOD -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.35f * clampedIntensity),
                                Color.Black.copy(alpha = 0.85f * clampedIntensity)
                            )
                        )
                    )
            )
        }
        FcpVisualEffect.NOIR_CONTRAST -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.10f * clampedIntensity),
                                Color.Black.copy(alpha = 0.40f * clampedIntensity)
                            )
                        )
                    )
            )
        }
        FcpVisualEffect.ANAMORPHIC_FLARE -> {
            Canvas(modifier = modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val midY = h * 0.45f
                val flareH = 16.dp.toPx()
                // Horizontal blue anamorphic streak
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFF0A84FF).copy(alpha = 0.35f * clampedIntensity),
                            Color(0xFF00F0FF).copy(alpha = 0.65f * clampedIntensity),
                            Color.White.copy(alpha = 0.85f * clampedIntensity),
                            Color(0xFF00F0FF).copy(alpha = 0.65f * clampedIntensity),
                            Color(0xFF0A84FF).copy(alpha = 0.35f * clampedIntensity),
                            Color.Transparent
                        )
                    ),
                    topLeft = Offset(0f, midY - flareH / 2f),
                    size = Size(w, flareH)
                )
            }
        }
        FcpVisualEffect.NONE -> {}
    }
}
private data class FcpActiveTransitionInfo(
    val type: FcpTransitionType,
    val rawProgress: Float,
    val easing: TransitionEasing,
    val spanA: FcpTimelineClipSpan,
    val spanB: FcpTimelineClipSpan,
    val cutSec: Float
)
@Composable
private fun FcpActiveTransitionOverlay(
    currentTimeSecProvider: () -> Float,
    timelineSpans: List<FcpTimelineClipSpan>,
    activeTextureViewProvider: () -> TextureView? = { null }
) {
    val context = LocalContext.current
    val hasTransitions = remember(timelineSpans) {
        timelineSpans.any { it.clip.transitionToNext != FcpTransitionType.NONE }
    }
    if (!hasTransitions) return
    val currentTime = currentTimeSecProvider()
    val activeTransition = remember(currentTime, timelineSpans) {
        var found: FcpActiveTransitionInfo? = null
        for (i in 0 until timelineSpans.size - 1) {
            val spanA = timelineSpans[i]
            val spanB = timelineSpans[i + 1]
            val trans = spanA.clip.transitionToNext
            if (trans != FcpTransitionType.NONE && trans.effect != null) {
                val cutSec = spanA.timelineEndSec
                val dur = spanA.clip.transitionDurationSec.coerceIn(0.2f, 2.5f)
                val halfDur = dur * 0.5f
                val startSec = (cutSec - halfDur).coerceAtLeast(spanA.timelineStartSec)
                val endSec = (cutSec + halfDur).coerceAtMost(spanB.timelineEndSec)
                if (currentTime in startSec..endSec) {
                    val totalWindow = (endSec - startSec).coerceAtLeast(0.05f)
                    val rawProgress = ((currentTime - startSec) / totalWindow).coerceIn(0f, 1f)
                    found = FcpActiveTransitionInfo(
                        type = trans,
                        rawProgress = rawProgress,
                        easing = spanA.clip.transitionEasing,
                        spanA = spanA,
                        spanB = spanB,
                        cutSec = cutSec
                    )
                    break
                }
            }
        }
        found
    }
    if (activeTransition == null) return
    val spanA = activeTransition.spanA
    val spanB = activeTransition.spanB
    val clipA = spanA.clip
    val clipB = spanB.clip
    val cutSec = activeTransition.cutSec
    val effect = activeTransition.type.effect ?: VideoTransitionEffect.CROSS_DISSOLVE
    var liveFrameA by remember(clipA.id, clipB.id, cutSec) { mutableStateOf<Bitmap?>(null) }
    var liveFrameB by remember(clipA.id, clipB.id, cutSec) { mutableStateOf<Bitmap?>(null) }
    var cachedFrameA by remember(clipA.id) { mutableStateOf<Bitmap?>(null) }
    var cachedFrameB by remember(clipB.id) { mutableStateOf<Bitmap?>(null) }
    // Capture live frames post-composition off the render pass (avoids UI-pass GPU readbacks & snapshot mutation in composition)
    LaunchedEffect(currentTime, cutSec, clipA.id, clipB.id) {
        val tv = activeTextureViewProvider()
        if (tv != null && tv.isAvailable && tv.width > 0 && tv.height > 0) {
            try {
                if (currentTime <= cutSec + 0.04f) {
                    val targetW = (tv.width / 2).coerceIn(320, 1080)
                    val targetH = (tv.height / 2).coerceIn(180, 1920)
                    val bmp = tv.getBitmap(targetW, targetH)
                    if (bmp != null) {
                        liveFrameA = bmp
                    }
                } else if (currentTime >= cutSec - 0.04f) {
                    val targetW = (tv.width / 2).coerceIn(320, 1080)
                    val targetH = (tv.height / 2).coerceIn(180, 1920)
                    val bmp = tv.getBitmap(targetW, targetH)
                    if (bmp != null) {
                        liveFrameB = bmp
                    }
                }
            } catch (_: Throwable) {}
        }
    }
    // Preload fallback frames from thumbnail cache or MediaMetadataRetriever
    LaunchedEffect(clipA.id, clipA.uri, clipA.trimEndSec) {
        if (isClipPhoto(context, clipA)) return@LaunchedEffect
        val loadedA = withContext(Dispatchers.IO) {
            val keyA = "trans_out_${clipA.id}_${(clipA.trimEndSec * 10).toLong()}"
            val existing = FcpThumbnailMemoryCache.get(keyA)
                ?: FcpThumbnailMemoryCache.get("${clipA.uri}_${(clipA.trimEndSec * 2).toLong()}")
                ?: FcpThumbnailMemoryCache.get("${clipA.uri}_0")
            if (existing != null) {
                existing
            } else {
                val mmr = MediaMetadataRetriever()
                try {
                    try {
                        mmr.setDataSource(context, clipA.uri)
                    } catch (_: Throwable) {
                        context.contentResolver.openFileDescriptor(clipA.uri, "r")?.use { pfd ->
                            mmr.setDataSource(pfd.fileDescriptor)
                        }
                    }
                    val targetUs = ((clipA.trimEndSec - 0.05f).coerceAtLeast(0f) * 1_000_000L).toLong()
                    val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                        mmr.getScaledFrameAtTime(targetUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 720, 1280)
                    } else {
                        mmr.getFrameAtTime(targetUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    }
                    bmp?.also { FcpThumbnailMemoryCache.put(keyA, it) }
                } catch (_: Throwable) {
                    null
                } finally {
                    try { mmr.release() } catch (_: Throwable) {}
                }
            }
        }
        if (loadedA != null) {
            cachedFrameA = loadedA
        }
    }
    LaunchedEffect(clipB.id, clipB.uri, clipB.trimStartSec) {
        if (isClipPhoto(context, clipB)) return@LaunchedEffect
        val loadedB = withContext(Dispatchers.IO) {
            val keyB = "trans_in_${clipB.id}_${(clipB.trimStartSec * 10).toLong()}"
            val existing = FcpThumbnailMemoryCache.get(keyB)
                ?: FcpThumbnailMemoryCache.get("${clipB.uri}_${(clipB.trimStartSec * 2).toLong()}")
                ?: FcpThumbnailMemoryCache.get("${clipB.uri}_0")
            if (existing != null) {
                existing
            } else {
                val mmr = MediaMetadataRetriever()
                try {
                    try {
                        mmr.setDataSource(context, clipB.uri)
                    } catch (_: Throwable) {
                        context.contentResolver.openFileDescriptor(clipB.uri, "r")?.use { pfd ->
                            mmr.setDataSource(pfd.fileDescriptor)
                        }
                    }
                    val targetUs = (clipB.trimStartSec * 1_000_000L).toLong()
                    val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                        mmr.getScaledFrameAtTime(targetUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 720, 1280)
                    } else {
                        mmr.getFrameAtTime(targetUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    }
                    bmp?.also { FcpThumbnailMemoryCache.put(keyB, it) }
                } catch (_: Throwable) {
                    null
                } finally {
                    try { mmr.release() } catch (_: Throwable) {}
                }
            }
        }
        if (loadedB != null) {
            cachedFrameB = loadedB
        }
    }
    // Render through VideoTransitionRenderer
    VideoTransitionRenderer(
        effect = effect,
        progress = activeTransition.rawProgress,
        easing = activeTransition.easing,
        modifier = Modifier
            .fillMaxSize()
            .zIndex(20f),
        outgoingClip = {
            FcpTransitionClipContent(
                clip = clipA,
                liveBitmap = liveFrameA,
                cachedBitmap = cachedFrameA
            )
        },
        incomingClip = {
            FcpTransitionClipContent(
                clip = clipB,
                liveBitmap = liveFrameB,
                cachedBitmap = cachedFrameB
            )
        }
    )
}
@Composable
private fun FcpTransitionClipContent(
    clip: FcpClip,
    liveBitmap: Bitmap?,
    cachedBitmap: Bitmap?
) {
    val context = LocalContext.current
    val isPhoto = remember(clip.uri) { isClipPhoto(context, clip) }
    val evaluatedTransform = remember(clip) { evaluateClipTransformAt(clip, 0f) }
    val mediaModifier = Modifier
        .fillMaxSize()
        .graphicsLayer {
            val baseScaleX = if (clip.isMirrored) -evaluatedTransform.scale else evaluatedTransform.scale
            scaleX = baseScaleX
            scaleY = evaluatedTransform.scale
            translationX = evaluatedTransform.panX
            translationY = evaluatedTransform.panY
            rotationZ = evaluatedTransform.rotationAngle
        }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentAlignment = Alignment.Center
    ) {
        if (isPhoto) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(clip.uri)
                    .crossfade(false)
                    .build(),
                contentDescription = "Frame preview",
                modifier = mediaModifier,
                contentScale = ContentScale.Fit
            )
        } else {
            val bmp = liveBitmap ?: cachedBitmap ?: FcpThumbnailMemoryCache.get("${clip.uri}_0")
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Video frame",
                    modifier = mediaModifier,
                    contentScale = ContentScale.Fit
                )
            } else {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(clip.uri)
                        .crossfade(false)
                        .build(),
                    contentDescription = "Video preview frame",
                    modifier = mediaModifier,
                    contentScale = ContentScale.Fit
                )
            }
        }
    }
}
@Composable
private fun CanvasBackgroundLayer(
    background: FcpCanvasBackground,
    blurBitmap: Bitmap?,
    supportsRenderEffect: Boolean,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        when (background.type) {
            FcpCanvasBgType.BLUR -> {
                if (blurBitmap != null) {
                    val imgBmp = remember(blurBitmap) { blurBitmap.asImageBitmap() }
                    val blurEffect = remember(background.blurRadius, supportsRenderEffect) {
                        if (supportsRenderEffect) {
                            val safeRadius = background.blurRadius.coerceAtLeast(1f)
                            RenderEffect.createBlurEffect(
                                safeRadius,
                                safeRadius,
                                Shader.TileMode.CLAMP
                            ).asComposeRenderEffect()
                        } else null
                    }
                    Image(
                        bitmap = imgBmp,
                        contentDescription = "Clip thumbnail",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (blurEffect != null) {
                                    Modifier.graphicsLayer {
                                        scaleX = 1.15f
                                        scaleY = 1.15f
                                        renderEffect = blurEffect
                                    }
                                } else {
                                    Modifier
                                }
                            )
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF1E293B), Color(0xFF0F172A))
                                )
                            )
                    )
                }
                // Ambient contrast scrim (only applied if user sets backdropDim > 0f)
                if (background.backdropDim > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = background.backdropDim.coerceIn(0f, 1f)))
                    )
                }
            }
            FcpCanvasBgType.COLOR -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(background.solidColor)
                )
            }
            FcpCanvasBgType.IMAGE -> {
                if (background.customImageUri != null) {
                    val painter = rememberAsyncImagePainter(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(background.customImageUri)
                            .crossfade(true)
                            .build()
                    )
                    Image(
                        painter = painter,
                        contentDescription = "Media preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    val backdrop = AllFcpStudioBackdrops.find { it.id == background.studioBackdropId }
                        ?: AllFcpStudioBackdrops.first()
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(backdrop.brush)
                    )
                }
                // Optional user-controlled dimming overlay
                if (background.backdropDim > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = background.backdropDim))
                    )
                }
            }
        }
    }
}
@Composable
internal fun CanvasTabContent(
    background: FcpCanvasBackground,
    onBackgroundChange: (FcpCanvasBackground) -> Unit,
    aspectRatio: FcpAspectRatio = FcpAspectRatio.VERTICAL_9_16,
    onSelectAspect: (FcpAspectRatio) -> Unit = {},
    onPickImage: () -> Unit,
    blurBitmap: Bitmap?,
    isDarkMode: Boolean,
    selectedClip: FcpClip? = null,
    onToggleMirror: () -> Unit = {},
    onRotate90: () -> Unit = {},
    onResetTransform: () -> Unit = {}
) {
    val colors = LocalOscellionColors.current
    val haptic = LocalHapticFeedback.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Aspect Ratio Strip (compact access inside Canvas inspector)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .editorChromeFadeOnScrub(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "FRAME RATIO",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textMuted,
                letterSpacing = 0.6.sp
            )
            FcpAspectRatioSelector(
                aspectRatio = aspectRatio,
                onSelectAspect = onSelectAspect
            )
        }
        // Section Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .editorChromeFadeOnScrub(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "CANVAS FILL",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.primary,
                    letterSpacing = 0.8.sp
                )
                Text(
                    text = "Fill blank gaps, letterboxes & borders",
                    fontSize = 11.sp,
                    color = colors.textMuted
                )
            }
        }
        // Clip Transform & Orientation Controls (Mirror, 90° Rotate, Reset)
        if (selectedClip != null) {
            WorkspaceSectionCard(
                title = "Transform",
                icon = Lucide.Maximize2,
                modifier = Modifier.editorChromeFadeOnScrub()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Mirror Horizontal Button
                        val isMirrored = selectedClip.isMirrored
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isMirrored) colors.primary.copy(alpha = 0.22f) else colors.glassBg)
                                .border(
                                    width = if (isMirrored) 1.5.dp else 0.5.dp,
                                    color = if (isMirrored) colors.primary else colors.glassBorder,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleMirror()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Lucide.ArrowLeftRight,
                                    contentDescription = "Mirror",
                                    tint = if (isMirrored) colors.primary else colors.textMain,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (isMirrored) "Mirrored" else "Mirror H",
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isMirrored) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isMirrored) colors.primary else colors.textMain
                                )
                            }
                        }
                        // Rotate 90° Button
                        val angle = selectedClip.rotationAngle.toInt()
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (angle != 0) colors.primary.copy(alpha = 0.22f) else colors.glassBg)
                                .border(
                                    width = if (angle != 0) 1.5.dp else 0.5.dp,
                                    color = if (angle != 0) colors.primary else colors.glassBorder,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onRotate90()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Lucide.RotateCw,
                                    contentDescription = "Rotate 90",
                                    tint = if (angle != 0) colors.primary else colors.textMain,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (angle != 0) "Rotate: $angle°" else "Rotate 90°",
                                    fontSize = 11.5.sp,
                                    fontWeight = if (angle != 0) FontWeight.Bold else FontWeight.Medium,
                                    color = if (angle != 0) colors.primary else colors.textMain
                                )
                            }
                        }
                        // Reset Framing Button
                        val hasTransform = selectedClip.isMirrored || selectedClip.rotationAngle != 0f || selectedClip.scale != 1f || selectedClip.panX != 0f || selectedClip.panY != 0f
                        if (hasTransform) {
                            Box(
                                modifier = Modifier
                                    .weight(0.8f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.glassBg)
                                    .border(0.5.dp, colors.glassBorder, RoundedCornerShape(8.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onResetTransform()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Lucide.RotateCcw,
                                        contentDescription = "Reset",
                                        tint = Color(0xFFEF4444),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Reset",
                                        fontSize = 11.sp,
                                        color = Color(0xFFEF4444),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        // 3-Segment Mode Selector (Blur / Solid Color / Custom Image)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .editorChromeFadeOnScrub()
                .height(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.inputBg)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FcpCanvasBgType.entries.forEach { type ->
                val isSelected = background.type == type
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(9.dp))
                        .background(
                            if (isSelected) colors.cardSurface else Color.Transparent
                        )
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onBackgroundChange(background.copy(type = type))
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = type.label,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) colors.primary else colors.textMuted
                    )
                }
            }
        }
        // Mode Content
        when (background.type) {
            FcpCanvasBgType.BLUR -> {
                // Blur Radius Presets - Showing users the pure video frame with that specific amount of blur
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .editorChromeFadeOnScrub(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "BLUR INTENSITY",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textMuted,
                            letterSpacing = 0.5.sp
                        )
                        val activeLabel = when {
                            abs(background.blurRadius - 15f) < 1f -> "Subtle"
                            abs(background.blurRadius - 35f) < 1f -> "Frosted"
                            abs(background.blurRadius - 65f) < 1f -> "Deep"
                            abs(background.blurRadius - 100f) < 1f -> "Ultra"
                            else -> "${background.blurRadius.toInt()}px"
                        }
                        Text(
                            text = activeLabel,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.primary
                        )
                    }
                    val blurPresets = listOf(
                        15f to "Subtle",
                        35f to "Frosted",
                        65f to "Deep",
                        100f to "Ultra"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        blurPresets.forEach { (radius, _) ->
                            val isSelected = abs(background.blurRadius - radius) < 1f
                            val blurEffect = remember(radius) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    android.graphics.RenderEffect.createBlurEffect(
                                        radius,
                                        radius,
                                        android.graphics.Shader.TileMode.CLAMP
                                    ).asComposeRenderEffect()
                                } else null
                            }
                            val previewBmp = remember(blurBitmap, radius) {
                                if (blurBitmap == null) null
                                else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) blurBitmap
                                else {
                                    try {
                                        val factor = (radius / 8f).toInt().coerceIn(2, 16)
                                        val smallW = (blurBitmap.width / factor).coerceAtLeast(1)
                                        val smallH = (blurBitmap.height / factor).coerceAtLeast(1)
                                        val scaledDown = Bitmap.createScaledBitmap(blurBitmap, smallW, smallH, true)
                                        Bitmap.createScaledBitmap(scaledDown, blurBitmap.width, blurBitmap.height, true)
                                    } catch (_: Throwable) {
                                        blurBitmap
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(68.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isDarkMode) Color(0xFF141416) else Color(0xFFE5E7EB))
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) colors.primary else Color.White.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onBackgroundChange(background.copy(blurRadius = radius))
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (previewBmp != null) {
                                    val imgBmp = remember(previewBmp) { previewBmp.asImageBitmap() }
                                    Image(
                                        bitmap = imgBmp,
                                        contentDescription = "Thumbnail preview",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                scaleX = 1.25f
                                                scaleY = 1.25f
                                                if (blurEffect != null) {
                                                    renderEffect = blurEffect
                                                }
                                            }
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(
                                                        Color(0xFF2563EB).copy(alpha = 0.40f),
                                                        Color(0xFF1E293B).copy(alpha = 0.85f)
                                                    )
                                                )
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
                // Ambient Dark Contrast Scrim
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusSliderContainer(
                            sliderId = "FcpCanvasScrim",
                            isDark = colors.isDark,
                            cornerRadius = 14.dp,
                            horizontalPadding = 8.dp,
                            verticalPadding = 5.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "CONTRAST SCRIM",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textMuted,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = "${(background.backdropDim * 100).toInt()}%",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.primary
                        )
                    }
                    AppleSlider(
                        value = background.backdropDim,
                        sliderId = "FcpCanvasScrim",
                        onValueChange = { onBackgroundChange(background.copy(backdropDim = it)) },
                        valueRange = 0f..0.75f
                    )
                }
            }
            FcpCanvasBgType.COLOR -> {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "STUDIO COLOR PALETTE",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textMuted,
                        letterSpacing = 0.5.sp
                    )
                    val colorPalette = listOf(
                        Color(0xFF000000) to "Obsidian Black",
                        Color(0xFFFFFFFF) to "Studio White",
                        Color(0xFF0F172A) to "Apple Midnight",
                        Color(0xFF1E293B) to "Deep Slate",
                        Color(0xFF334155) to "Cool Charcoal",
                        Color(0xFF475569) to "Titanium Gray",
                        Color(0xFF581C87) to "Cyber Violet",
                        Color(0xFF1E1B4B) to "Royal Indigo",
                        Color(0xFF0C4A6E) to "Ocean Deep",
                        Color(0xFF064E3B) to "Emerald Forest",
                        Color(0xFF881337) to "Crimson Noir",
                        Color(0xFF9A3412) to "Sunset Amber",
                        Color(0xFF713F12) to "Warm Gold",
                        Color(0xFF292524) to "Warm Stone"
                    )
                    for (rowChunk in colorPalette.chunked(7)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            rowChunk.forEach { (c, name) ->
                                val isSelected = background.solidColor == c
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(c)
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.dp,
                                            color = if (isSelected) colors.primary else Color.White.copy(alpha = 0.25f),
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onBackgroundChange(background.copy(solidColor = c))
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        val iconTint = if (c == Color.White) Color.Black else Color.White
                                        Icon(
                                            imageVector = Lucide.Check,
                                            contentDescription = "Selected",
                                            tint = iconTint,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            FcpCanvasBgType.IMAGE -> {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .editorChromeFadeOnScrub(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                    // Upload button from device photo gallery
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isDarkMode) Color(0xFF1E1E24) else Color(0xFFF3F4F6))
                            .border(1.dp, colors.primary.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onPickImage()
                            }
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Lucide.Upload,
                                contentDescription = "Upload",
                                tint = colors.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = if (background.customImageUri != null) "Change Photo from Gallery" else "Upload from Gallery",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textMain
                                )
                                Text(
                                    text = "PNG, JPG, or custom photo",
                                    fontSize = 10.sp,
                                    color = colors.textMuted
                                )
                            }
                        }
                        if (background.customImageUri != null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.Red.copy(alpha = 0.15f))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onBackgroundChange(background.copy(customImageUri = null))
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Clear",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFF453A)
                                )
                            }
                        }
                    }
                    // Studio Backdrop Presets
                    Text(
                        text = "STUDIO BACKDROP PRESETS",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textMuted,
                        letterSpacing = 0.5.sp
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AllFcpStudioBackdrops.forEach { preset ->
                            val isSelected = background.customImageUri == null && background.studioBackdropId == preset.id
                            Box(
                                modifier = Modifier
                                    .width(96.dp)
                                    .height(64.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(preset.brush)
                                    .border(
                                        width = if (isSelected) 2.dp else 0.5.dp,
                                        color = if (isSelected) colors.primary else Color.White.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onBackgroundChange(
                                            background.copy(
                                                customImageUri = null,
                                                studioBackdropId = preset.id
                                            )
                                        )
                                    }
                                    .padding(8.dp),
                                contentAlignment = Alignment.BottomStart
                            ) {
                                Text(
                                    text = preset.name,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    style = TextStyle(shadow = Shadow(Color.Black, Offset(0f, 1f), 3f))
                                )
                            }
                        }
                    }
                    }
                    // Backdrop Dimmer Slider
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusSliderContainer(
                                sliderId = "FcpCanvasDimmer",
                                isDark = colors.isDark,
                                cornerRadius = 14.dp,
                                horizontalPadding = 8.dp,
                                verticalPadding = 5.dp
                            ),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "BACKDROP DIMMER",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textMuted,
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = "${(background.backdropDim * 100).toInt()}%",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.primary
                            )
                        }
                        AppleSlider(
                            value = background.backdropDim,
                            sliderId = "FcpCanvasDimmer",
                            onValueChange = { onBackgroundChange(background.copy(backdropDim = it)) },
                            valueRange = 0.0f..0.85f
                        )
                    }
                }
            }
        }
    }
}
@Composable
private fun IconGhostButton(
    icon: ImageVector,
    contentDesc: String,
    disabled: Boolean = false,
    onClick: () -> Unit
) {
    val colors = LocalOscellionColors.current
    Box(
        modifier = Modifier
            .size(36.dp)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                enabled = !disabled
            ) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        val tint = if (disabled) colors.textMuted.copy(alpha = 0.28f) else colors.textMain
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            modifier = Modifier.size(19.dp),
            tint = tint
        )
    }
}
@Composable
private fun TimelineMiniButton(
    icon: ImageVector,
    contentDesc: String,
    isDanger: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val colors = LocalOscellionColors.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val iconTint = when {
        !enabled -> colors.textMuted.copy(alpha = 0.35f)
        isDanger -> if (isPressed) colors.error else colors.error.copy(alpha = 0.85f)
        isPressed -> colors.primary
        else -> colors.textMain.copy(alpha = 0.85f)
    }
    val bgBrush = when {
        !enabled -> SolidColor(Color.Transparent)
        isPressed && isDanger -> SolidColor(colors.error.copy(alpha = 0.22f))
        isPressed -> SolidColor(colors.primary.copy(alpha = 0.22f))
        else -> SolidColor(colors.cardSurfaceElevated)
    }
    Box(
        modifier = Modifier
            .size(30.dp)
            .studioBevel(cornerRadius = 8.dp, borderWidth = 0.8.dp)
            .background(bgBrush, RoundedCornerShape(8.dp))
            .clickable(
                enabled = enabled,
                indication = null,
                interactionSource = interactionSource
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = iconTint,
            modifier = Modifier.size(17.dp)
        )
    }
}
@Composable
private fun WorkspaceSectionCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    collapsible: Boolean = false,
    defaultExpanded: Boolean = true,
    trailingContent: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val colors = LocalOscellionColors.current
    val scrubbingState = com.chroma.studio.ui.components.LocalSliderScrubbingState.current
    var expanded by remember { mutableStateOf(defaultExpanded) }
    val shape = RoundedCornerShape(16.dp)
    val cardBg by animateColorAsState(
        targetValue = if (scrubbingState.isScrubbing) Color.Transparent else colors.cardSurface,
        animationSpec = tween(180),
        label = "workspaceCardBg"
    )
    val cardBorderAlpha by animateFloatAsState(
        targetValue = if (scrubbingState.isScrubbing) 0f else 1f,
        animationSpec = tween(180),
        label = "workspaceCardBorderAlpha"
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        val headerAlpha by animateFloatAsState(if (scrubbingState.isScrubbing) 0f else 1f, tween(180))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { alpha = headerAlpha }
                .then(
                    if (collapsible) Modifier.clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) { expanded = !expanded } else Modifier
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = title, tint = colors.primary, modifier = Modifier.size(16.dp))
            Text(
                text = title,
                color = colors.textMain,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f)
            )
            trailingContent?.invoke()
            if (collapsible) {
                Icon(
                    imageVector = Lucide.ChevronDown,
                    contentDescription = "Expand",
                    tint = colors.textMuted,
                    modifier = Modifier.size(16.dp).rotate(if (expanded) 180f else 0f)
                )
            }
        }
        if (collapsible) {
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut()
            ) {
                Column(Modifier.padding(top = 12.dp)) {
                    content()
                }
            }
        } else {
            Column(Modifier.padding(top = 12.dp)) {
                content()
            }
        }
    }
}
internal fun formatTimecode(sec: Float): String {
    val totalSeconds = sec.coerceAtLeast(0f)
    val minutes = (totalSeconds / 60).toInt()
    val remainingSec = (totalSeconds % 60).toInt()
    val hundredths = ((totalSeconds - totalSeconds.toInt()) * 100).toInt()
    return String.format("%02d:%02d.%02d", minutes, remainingSec, hundredths)
}
// ============================================================================
// CLIP TRANSITION BOTTOM DRAWER & LIVE PREVIEW
// ============================================================================
@Composable
fun FcpTransitionDialog(
    clip: FcpClip,
    nextClip: FcpClip? = null,
    onDismiss: () -> Unit,
    onApplyTransition: (FcpTransitionType, Float, TransitionEasing) -> Unit
) {
    val context = LocalContext.current
    val colors = LocalOscellionColors.current
    val haptic = LocalHapticFeedback.current
    var selectedEffect by remember { mutableStateOf<VideoTransitionEffect?>(clip.transitionToNext.effect) }
    var durationMs by remember { mutableIntStateOf((clip.transitionDurationSec * 1000f).toInt().coerceIn(200, 3000)) }
    var selectedEasing by remember { mutableStateOf(clip.transitionEasing) }
    var cachedBmpA by remember(clip.id) { mutableStateOf<Bitmap?>(null) }
    var cachedBmpB by remember(nextClip?.id) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(clip.id, clip.uri) {
        if (!isClipPhoto(context, clip)) {
            val loadedA = withContext(Dispatchers.IO) {
                val keyA = "trans_out_${clip.id}_${(clip.trimEndSec * 10).toLong()}"
                val existing = FcpThumbnailMemoryCache.get(keyA)
                    ?: FcpThumbnailMemoryCache.get("${clip.uri}_${(clip.trimEndSec * 2).toLong()}")
                    ?: FcpThumbnailMemoryCache.get("${clip.uri}_0")
                if (existing != null) {
                    existing
                } else {
                    val mmr = MediaMetadataRetriever()
                    try {
                        try {
                            mmr.setDataSource(context, clip.uri)
                        } catch (_: Throwable) {
                            context.contentResolver.openFileDescriptor(clip.uri, "r")?.use { pfd ->
                                mmr.setDataSource(pfd.fileDescriptor)
                            }
                        }
                        val targetUs = ((clip.trimEndSec - 0.05f).coerceAtLeast(0f) * 1_000_000L).toLong()
                        val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                            mmr.getScaledFrameAtTime(targetUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 720, 1280)
                        } else {
                            mmr.getFrameAtTime(targetUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        }
                        bmp?.also { FcpThumbnailMemoryCache.put(keyA, it) }
                    } catch (_: Throwable) {
                        null
                    } finally {
                        try { mmr.release() } catch (_: Throwable) {}
                    }
                }
            }
            if (loadedA != null) {
                cachedBmpA = loadedA
            }
        }
    }
    LaunchedEffect(nextClip?.id, nextClip?.uri) {
        val nc = nextClip ?: return@LaunchedEffect
        if (!isClipPhoto(context, nc)) {
            val loadedB = withContext(Dispatchers.IO) {
                val keyB = "trans_in_${nc.id}_${(nc.trimStartSec * 10).toLong()}"
                val existing = FcpThumbnailMemoryCache.get(keyB)
                    ?: FcpThumbnailMemoryCache.get("${nc.uri}_${(nc.trimStartSec * 2).toLong()}")
                    ?: FcpThumbnailMemoryCache.get("${nc.uri}_0")
                if (existing != null) {
                    existing
                } else {
                    val mmr = MediaMetadataRetriever()
                    try {
                        try {
                            mmr.setDataSource(context, nc.uri)
                        } catch (_: Throwable) {
                            context.contentResolver.openFileDescriptor(nc.uri, "r")?.use { pfd ->
                                mmr.setDataSource(pfd.fileDescriptor)
                            }
                        }
                        val targetUs = (nc.trimStartSec * 1_000_000L).toLong()
                        val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                            mmr.getScaledFrameAtTime(targetUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 720, 1280)
                        } else {
                            mmr.getFrameAtTime(targetUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        }
                        bmp?.also { FcpThumbnailMemoryCache.put(keyB, it) }
                    } catch (_: Throwable) {
                        null
                    } finally {
                        try { mmr.release() } catch (_: Throwable) {}
                    }
                }
            }
            if (loadedB != null) {
                cachedBmpB = loadedB
            }
        }
    }
    val slideAnim = remember { Animatable(360f) }
    val alphaAnim = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch {
            slideAnim.animateTo(
                0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            alphaAnim.animateTo(1f, tween(180, easing = LinearOutSlowInEasing))
        }
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        com.chroma.studio.ui.components.ConfigureDialogEdgeToEdge(isDark = colors.isDark)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.65f * alphaAnim.value))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { translationY = slideAnim.value }
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(colors.cardSurface)
                    .border(
                        0.75.dp,
                        colors.cardBorder,
                        RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {}
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 14.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header (Professional, Capsule/Pill free)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Transition",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textMain
                        )
                        Text(
                            text = "Cinematic video transitions",
                            fontSize = 11.5.sp,
                            color = colors.textMuted
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Lucide.X,
                            contentDescription = "Close",
                            tint = colors.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                // Interactive Apple Video Transition Studio Picker Component
                AppleVideoTransitionStudio(
                    selectedEffect = selectedEffect,
                    onSelectEffect = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedEffect = it
                    },
                    durationMs = durationMs,
                    onDurationChange = { durationMs = it },
                    selectedEasing = selectedEasing,
                    onEasingChange = { selectedEasing = it },
                    isDark = colors.isDark,
                    clipAName = clip.name,
                    clipBName = nextClip?.name ?: "Next Scene",
                    customOutgoingClip = {
                        FcpTransitionClipContent(
                            clip = clip,
                            liveBitmap = null,
                            cachedBitmap = cachedBmpA
                        )
                    },
                    customIncomingClip = {
                        if (nextClip != null) {
                            FcpTransitionClipContent(
                                clip = nextClip,
                                liveBitmap = null,
                                cachedBitmap = cachedBmpB
                            )
                        } else {
                            DemoIncomingVideoClip(bitmap = cachedBmpB, letterSize = 56.sp)
                        }
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))
                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.cardBorder)
                    ) {
                        Text("Cancel", color = colors.textMuted, fontSize = 14.sp)
                    }
                    Button(
                        onClick = {
                            val transType = FcpTransitionType.fromEffect(selectedEffect)
                            onApplyTransition(transType, durationMs / 1000f, selectedEasing)
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1.3f)
                            .height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
                    ) {
                        Icon(
                            imageVector = Lucide.Check,
                            contentDescription = "Selected",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Apply Transition", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}
@Composable
fun FcpTransitionPreviewCard(
    transitionType: FcpTransitionType,
    modifier: Modifier = Modifier,
    bitmapA: Bitmap? = null,
    bitmapB: Bitmap? = null
) {
    val colors = LocalOscellionColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "fcpTransitionPreview")
    val rawProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "previewProgress"
    )
    // Hold Scene 1 for 0..0.22, Transition for 0.22..0.78, Hold Scene 2 for 0.78..1.0
    val p = when {
        rawProgress < 0.22f -> 0f
        rawProgress > 0.78f -> 1f
        else -> (rawProgress - 0.22f) / 0.56f
    }
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(124.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black)
            .border(
                1.dp,
                if (colors.isDark) Color(0xFF2C3246) else Color(0xFFE2E8F0),
                RoundedCornerShape(16.dp)
            )
    ) {
        val cardWidthPx = constraints.maxWidth.toFloat()
        val cardWidthDp = maxWidth
        val effect = transitionType.effect
        if (effect != null) {
            VideoTransitionRenderer(
                effect = effect,
                progress = p,
                modifier = Modifier.fillMaxSize(),
                outgoingClip = { FcpPreviewSceneOne(bitmap = bitmapA) },
                incomingClip = { FcpPreviewSceneTwo(bitmap = bitmapB) }
            )
        } else {
            if (p < 0.5f) {
                FcpPreviewSceneOne(bitmap = bitmapA)
            } else {
                FcpPreviewSceneTwo(bitmap = bitmapB)
            }
        }
        // Overlay: Top Left Live Badge (Capsule/Pill free)
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.Black.copy(alpha = 0.65f))
                .padding(horizontal = 7.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "PREVIEW",
                color = Color.White,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
        }
        // Overlay: Top Right Selected Transition Badge
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color.Black.copy(alpha = 0.65f))
                .padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = transitionType.icon,
                contentDescription = "Transition effect",
                tint = Color(0xFF0A84FF),
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = transitionType.label,
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        // Overlay: Bottom Loop Progress Line
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .height(2.5.dp)
                .background(Color.White.copy(alpha = 0.15f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(rawProgress.coerceIn(0f, 1f))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF0A84FF), Color(0xFF64D2FF))
                        )
                    )
            )
        }
    }
}
@Composable
private fun FcpPreviewSceneOne(
    modifier: Modifier = Modifier,
    bitmap: Bitmap? = null
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A)),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Clip 1",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Realistic simulated cinematic film frame (Scene 1)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF9A3412), Color(0xFF1E293B), Color(0xFF0F172A))
                        )
                    )
            )
        }
        // Cinematic frame overlays (grid lines, timecode, scene tag)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val gridCol = Color.White.copy(alpha = 0.12f)
            drawLine(gridCol, Offset(w / 3f, 0f), Offset(w / 3f, h), strokeWidth = 1f)
            drawLine(gridCol, Offset(2f * w / 3f, 0f), Offset(2f * w / 3f, h), strokeWidth = 1f)
            drawLine(gridCol, Offset(0f, h / 3f), Offset(w, h / 3f), strokeWidth = 1f)
            drawLine(gridCol, Offset(0f, 2f * h / 3f), Offset(w, 2f * h / 3f), strokeWidth = 1f)
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(6.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.Black.copy(alpha = 0.65f))
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFEF4444))
            )
            Text(
                text = "CLIP 1 • 00:01:24:18",
                color = Color.White,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
@Composable
private fun FcpPreviewSceneTwo(
    modifier: Modifier = Modifier,
    bitmap: Bitmap? = null
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A)),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Clip 2",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Realistic simulated cinematic film frame (Scene 2)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF0369A1), Color(0xFF065F46), Color(0xFF0F172A))
                        )
                    )
            )
        }
        // Cinematic frame overlays (grid lines, timecode, scene tag)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val gridCol = Color.White.copy(alpha = 0.12f)
            drawLine(gridCol, Offset(w / 3f, 0f), Offset(w / 3f, h), strokeWidth = 1f)
            drawLine(gridCol, Offset(2f * w / 3f, 0f), Offset(2f * w / 3f, h), strokeWidth = 1f)
            drawLine(gridCol, Offset(0f, h / 3f), Offset(w, h / 3f), strokeWidth = 1f)
            drawLine(gridCol, Offset(0f, 2f * h / 3f), Offset(w, 2f * h / 3f), strokeWidth = 1f)
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(6.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.Black.copy(alpha = 0.65f))
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF10B981))
            )
            Text(
                text = "CLIP 2 • 00:01:25:02",
                color = Color.White,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
@Composable
fun FcpExportSheet(
    totalDurationSec: Float,
    clipCount: Int,
    textLayerCount: Int,
    aspectRatio: FcpAspectRatio,
    customAudio: FcpCustomAudio? = null,
    isExporting: Boolean,
    exportProgress: Float,
    exportStageText: String = "Rendering frames...",
    initialRes: String = "1080p",
    initialFps: String = "30 FPS",
    previewBitmap: Bitmap? = null,
    isTemplateRestricted: Boolean = false,
    onSaveToGallery: (String, String) -> Unit,
    onShareVideo: (String, String) -> Unit = { _, _ -> },
    onExportToStudio: (String, String) -> Unit,
    onSaveAndPostAsFlash: (String, String) -> Unit = { _, _ -> },
    onSaveDraftOnly: () -> Unit,
    onCreateTemplate: () -> Unit = {},
    onCancelExport: () -> Unit = {},
    onDismiss: () -> Unit
) {
    var selectedRes by remember(initialRes) { mutableStateOf(initialRes) }
    var selectedFps by remember(initialFps) { mutableStateOf(initialFps) }
    var showCancelConfirmDialog by remember { mutableStateOf(false) }
    val resolutions = listOf("720p", "1080p", "4K")
    val frameRates = listOf("24 FPS", "30 FPS", "60 FPS")

    // Compute exact dimensions & size estimation
    val baseDim = when (selectedRes) {
        "720p" -> 720
        "4K" -> 2160
        else -> 1080
    }
    val (resWidth, resHeight) = when (aspectRatio) {
        FcpAspectRatio.VERTICAL_9_16 -> Pair(baseDim, ((baseDim * 16f) / 9f).toInt())
        FcpAspectRatio.WIDESCREEN_16_9 -> Pair(((baseDim * 16f) / 9f).toInt(), baseDim)
        FcpAspectRatio.SQUARE_1_1 -> Pair(baseDim, baseDim)
        FcpAspectRatio.CINEMATIC_21_9 -> Pair(((baseDim * 21f) / 9f).toInt(), baseDim)
    }
    val resDimensionStr = "$resWidth × $resHeight"
    val fpsFactor = when {
        selectedFps.contains("60") -> 1.35f
        selectedFps.contains("24") -> 0.90f
        else -> 1.0f
    }
    val baseMbps = when (selectedRes) {
        "720p" -> 4.5f
        "4K" -> 28.0f
        else -> 12.0f
    }
    val totalMbps = (baseMbps * fpsFactor) + 0.192f
    val estimatedSizeMb = (totalMbps * totalDurationSec.coerceAtLeast(1f)) / 8f
    val estimatedSizeStr = when {
        estimatedSizeMb < 1f -> "${(estimatedSizeMb * 1024).toInt().coerceAtLeast(150)} KB"
        estimatedSizeMb >= 1000f -> "%.2f GB".format(estimatedSizeMb / 1024f)
        else -> "%.1f MB".format(estimatedSizeMb)
    }
    val durMin = (totalDurationSec / 60).toInt()
    val durSec = (totalDurationSec % 60).toInt()
    val timeFormatted = "%02d:%02d".format(durMin, durSec)

    val animatedProgress by animateFloatAsState(
        targetValue = exportProgress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "exportProgressAnim"
    )
    val progressPct = (animatedProgress * 100f).toInt().coerceIn(0, 100)
    var exportStartUptimeMs by remember(isExporting) { mutableLongStateOf(if (isExporting) android.os.SystemClock.uptimeMillis() else 0L) }
    val etaText = remember(progressPct, totalDurationSec, isExporting) {
        if (!isExporting) ""
        else if (progressPct >= 99) "Finishing"
        else if (progressPct >= 4 && exportStartUptimeMs > 0L) {
            val elapsedSec = ((android.os.SystemClock.uptimeMillis() - exportStartUptimeMs) / 1000f).coerceAtLeast(0.5f)
            val estRemaining = ((elapsedSec / (progressPct / 100f)) - elapsedSec).toInt().coerceIn(1, 300)
            "${estRemaining}s left"
        } else {
            val fallbackRem = max(1, ceil((1f - animatedProgress) * max(totalDurationSec, 6f)).toInt())
            "${fallbackRem}s left"
        }
    }
    val cleanStageText = remember(exportStageText) {
        exportStageText.replace(Regex("\\s*\\(\\d+%\\)"), "").ifBlank { "Encoding video..." }
    }
    val cleanFpsLabel = selectedFps.replace(" FPS", "fps")
    val specSummary = "$selectedRes · $cleanFpsLabel · ~$estimatedSizeStr"

    Dialog(
        onDismissRequest = {
            if (!isExporting) onDismiss() else showCancelConfirmDialog = true
        },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        com.chroma.studio.ui.components.ConfigureDialogEdgeToEdge(isDark = true)
        if (isExporting) {
            BackHandler(enabled = true) {
                showCancelConfirmDialog = true
            }
            // ══════════════════════════════════════════════════════════════════
            // EXPORTING PROGRESS SCREEN (from video_export_screen_jetpack_compose.kt,
            // tailored natively to the dark CapCut Studio interface)
            // ══════════════════════════════════════════════════════════════════
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CapCutColors.StageBg)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // 1. Minimal CapCut Dark Top Bar
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CapCutColors.DockBg)
                            .statusBarsPadding()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(CapCutColors.CardBg)
                                    .clickable { showCancelConfirmDialog = true }
                                    .semantics { contentDescription = "Cancel export" },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Lucide.ArrowLeft,
                                    contentDescription = "Back",
                                    tint = CapCutColors.TextPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = "Exporting Video",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.2).sp,
                                color = CapCutColors.TextPrimary
                            )
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = CapCutColors.Hairline)
                    }

                    // 2. Centered Render-Wipe Canvas + Rolling Odometer Progress
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 22.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CapCutCinemaRenderWipePreview(
                                progress = animatedProgress * 100f,
                                previewBitmap = previewBitmap,
                                aspectRatio = aspectRatio,
                                modifier = Modifier
                                    .width(184.dp)
                                    .heightIn(max = 310.dp)
                                    .aspectRatio(aspectRatio.ratio.coerceIn(9f / 16f, 16f / 9f))
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(1.dp, CapCutColors.HairlineStrong, RoundedCornerShape(14.dp))
                                    .background(Color.Black)
                            )

                            Spacer(Modifier.height(16.dp))

                            Text(
                                text = "ChromaStudio_${selectedRes}_${cleanFpsLabel}.mp4",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = CapCutColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Keep this screen open until export finishes",
                                fontSize = 12.sp,
                                color = CapCutColors.TextMuted,
                                textAlign = TextAlign.Center
                            )
                        }

                        Spacer(Modifier.height(20.dp))

                        // Progress Section (Rolling Odometer + Cyan Bar + Pulsing Status Dot)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                FcpRollingOdometerPercentage(percentage = progressPct)
                                Text(
                                    text = etaText,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = CapCutColors.TextSecondary,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(CapCutColors.CardBg)
                                    .semantics {
                                        contentDescription = "Video export progress bar"
                                        progressBarRangeInfo = ProgressBarRangeInfo(
                                            current = animatedProgress,
                                            range = 0f..1f
                                        )
                                    }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(animatedProgress.coerceIn(0f, 1f))
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(Color(0xFF38BDF8), CapCutColors.CyanAccent)
                                            )
                                        )
                                )
                            }

                            Column(modifier = Modifier.fillMaxWidth()) {
                                HorizontalDivider(thickness = 0.5.dp, color = CapCutColors.Hairline)
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        FcpPulsingStatusDot(
                                            color = CapCutColors.CyanAccent,
                                            isPulsing = true
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = cleanStageText,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = CapCutColors.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = specSummary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = CapCutColors.TextMuted,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                }
                            }
                        }
                    }

                    // 3. Bottom Action Bar (Dark CapCut Cancel Pill)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CapCutColors.DockBg)
                            .navigationBarsPadding()
                    ) {
                        HorizontalDivider(thickness = 0.5.dp, color = CapCutColors.Hairline)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(CapCutColors.DangerRed.copy(alpha = 0.14f))
                                    .border(0.75.dp, CapCutColors.DangerRed.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                    .clickable { showCancelConfirmDialog = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Cancel Export",
                                    color = CapCutColors.DangerRed,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                if (showCancelConfirmDialog) {
                    FcpDarkCancelExportDialog(
                        onDismiss = { showCancelConfirmDialog = false },
                        onConfirmCancel = {
                            showCancelConfirmDialog = false
                            onCancelExport()
                        }
                    )
                }
            }
        } else {
            // ══════════════════════════════════════════════════════════════════
            // REDESIGNED CLEAN CAPCUT DARK EXPORT SHEET (Zero Clutter)
            // ══════════════════════════════════════════════════════════════════
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.68f))
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) { onDismiss() },
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                        .background(CapCutColors.DockBg)
                        .clickable(
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() }
                        ) {}
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Top Drag Handle
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .width(36.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(50))
                                .background(CapCutColors.TextMuted.copy(alpha = 0.35f))
                        )

                        // Header: Clean Title + Single-Line Live Spec + Close
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Export Video",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CapCutColors.TextPrimary
                                )
                                Text(
                                    text = "$resDimensionStr  ·  $timeFormatted  ·  ~$estimatedSizeStr",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = CapCutColors.TextMuted,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(CapCutColors.ElevatedBg)
                                    .clickable { onDismiss() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Lucide.X,
                                    contentDescription = "Close",
                                    tint = CapCutColors.TextSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }

                        // Resolution Selector (3 Clean CapCut Dark Cards)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Resolution",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = CapCutColors.TextSecondary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                resolutions.forEach { res ->
                                    val isSel = res == selectedRes
                                    val subtitle = when (res) {
                                        "720p" -> "Fast"
                                        "4K" -> "Ultra"
                                        else -> "Recommended"
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(58.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isSel) CapCutColors.CyanAccent else CapCutColors.CardBg)
                                            .clickable { selectedRes = res },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = res,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSel) CapCutColors.OnCyanDark else CapCutColors.TextPrimary
                                            )
                                            Text(
                                                text = subtitle,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = if (isSel) CapCutColors.OnCyanDark.copy(alpha = 0.78f) else CapCutColors.TextMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Frame Rate Segmented Control (24 / 30 / 60 fps)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Frame Rate",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = CapCutColors.TextSecondary
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(CapCutColors.CardBg)
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                frameRates.forEach { fps ->
                                    val isSel = fps == selectedFps
                                    val shortFps = fps.replace(" FPS", " fps")
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(34.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSel) CapCutColors.CyanAccent else Color.Transparent)
                                            .clickable { selectedFps = fps },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = shortFps,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSel) CapCutColors.OnCyanDark else CapCutColors.TextSecondary
                                        )
                                    }
                                }
                            }
                        }

                        // Compact Single-Line Audio Note (only when custom soundtrack attached)
                        if (customAudio != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(CapCutColors.CardBg)
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Lucide.Music,
                                    contentDescription = "Audio track",
                                    tint = CapCutColors.CyanAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = customAudio.name,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = CapCutColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Clean CapCut Action Stack
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (isTemplateRestricted) {
                                // Template Export Mode: Save to Gallery & Post as Flash OR Save to Gallery
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(CapCutColors.CyanAccent)
                                        .clickable { onSaveAndPostAsFlash(selectedRes, selectedFps) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (totalDurationSec > 60f) "Save to Gallery & Post as Flash (Max 60s)" else "Save to Gallery & Post as Flash",
                                        color = CapCutColors.OnCyanDark,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(CapCutColors.ElevatedBg)
                                        .clickable { onSaveToGallery(selectedRes, selectedFps) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        Icon(Lucide.Download, contentDescription = null, tint = CapCutColors.CyanAccent, modifier = Modifier.size(15.dp))
                                        Text(
                                            text = "Save to Gallery",
                                            color = CapCutColors.TextPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.5.sp
                                        )
                                    }
                                }
                            } else {
                                // Primary Cyan CTA
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(CapCutColors.CyanAccent)
                                        .clickable { onExportToStudio(selectedRes, selectedFps) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (totalDurationSec > 60f) "Export & Post (Max 60s)" else "Export & Post",
                                        color = CapCutColors.OnCyanDark,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp
                                    )
                                }

                                // Secondary Side-by-Side Tonal Row (Save to Gallery / Share)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(CapCutColors.ElevatedBg)
                                            .clickable { onSaveToGallery(selectedRes, selectedFps) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Lucide.Download, contentDescription = null, tint = CapCutColors.CyanAccent, modifier = Modifier.size(15.dp))
                                            Text("Save to Gallery", color = CapCutColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(CapCutColors.ElevatedBg)
                                            .clickable { onShareVideo(selectedRes, selectedFps) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Lucide.Share2, contentDescription = null, tint = CapCutColors.CyanAccent, modifier = Modifier.size(15.dp))
                                            Text("Share", color = CapCutColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                                        }
                                    }
                                }

                                // Create CapCut-Style Video Template CTA
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(CapCutColors.CyanAccent.copy(alpha = 0.14f))
                                        .border(1.dp, CapCutColors.CyanAccent.copy(alpha = 0.42f), RoundedCornerShape(12.dp))
                                        .clickable { onCreateTemplate() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        Icon(Lucide.Layers, contentDescription = null, tint = CapCutColors.CyanAccent, modifier = Modifier.size(15.dp))
                                        Text("Share as Flash Template (3 Steps)", color = CapCutColors.CyanAccent, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FcpRollingOdometerPercentage(
    percentage: Int,
    modifier: Modifier = Modifier
) {
    val clamped = percentage.coerceIn(0, 100)
    val hundreds = clamped / 100
    val tens = (clamped % 100) / 10
    val ones = clamped % 10

    Row(
        modifier = modifier.semantics {
            contentDescription = "$clamped percent exported"
        },
        verticalAlignment = Alignment.Bottom
    ) {
        FcpOdometerDigitSlot(digit = hundreds, visible = clamped >= 100)
        FcpOdometerDigitSlot(digit = tens, visible = clamped >= 10)
        FcpOdometerDigitSlot(digit = ones, visible = true)
        Text(
            text = "%",
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            color = CapCutColors.TextMuted,
            modifier = Modifier.padding(start = 2.dp, bottom = 5.dp)
        )
    }
}

@Composable
private fun FcpOdometerDigitSlot(
    digit: Int,
    visible: Boolean
) {
    val slotHeight = 48.dp
    val targetWidth: Dp by animateDpAsState(
        targetValue = if (visible) 28.dp else 0.dp,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "fcpOdometerWidth"
    )
    val slotAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 160),
        label = "fcpOdometerAlpha"
    )

    Box(
        modifier = Modifier
            .width(targetWidth)
            .height(slotHeight)
            .alpha(slotAlpha)
            .clipToBounds(),
        contentAlignment = Alignment.Center
    ) {
        if (visible) {
            AnimatedContent(
                targetState = digit,
                transitionSpec = {
                    (slideInVertically(tween(200)) { -it / 2 } + fadeIn(tween(180))) togetherWith
                        (slideOutVertically(tween(180)) { it / 2 } + fadeOut(tween(140)))
                },
                label = "fcpDigitRoll"
            ) { d ->
                Text(
                    text = d.toString(),
                    fontSize = 44.sp,
                    lineHeight = 46.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-1).sp,
                    color = CapCutColors.TextPrimary,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun FcpPulsingStatusDot(
    color: Color,
    isPulsing: Boolean
) {
    val infiniteTransition = rememberInfiniteTransition(label = "fcpExportStatusPulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isPulsing) 0.42f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "fcpDotAlpha"
    )
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isPulsing) 0.85f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "fcpDotScale"
    )
    Box(
        modifier = Modifier
            .size(8.dp)
            .scale(if (isPulsing) pulseScale else 1f)
            .alpha(if (isPulsing) pulseAlpha else 1f)
            .clip(RoundedCornerShape(2.5.dp))
            .background(color)
    )
}

@Composable
private fun CapCutCinemaRenderWipePreview(
    progress: Float,
    previewBitmap: Bitmap?,
    aspectRatio: FcpAspectRatio,
    modifier: Modifier = Modifier
) {
    val imgBmp = remember(previewBitmap) { previewBitmap?.asImageBitmap() }
    val t = (progress / 100f).coerceIn(0f, 1f)
    Box(modifier = modifier) {
        if (imgBmp != null) {
            // Base frame (slightly dimmed unencoded side on right)
            Image(
                bitmap = imgBmp,
                contentDescription = "Export preview",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Left rendered wipe + cyan scanline drawn directly over video frame
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val splitX = w * t
                if (splitX < w) {
                    drawRect(
                        color = Color(0x700A0A0C),
                        topLeft = Offset(splitX, 0f),
                        size = Size(w - splitX, h)
                    )
                }
                if (progress > 0f && progress < 100f) {
                    val glowWidth = 18.dp.toPx()
                    val glowLeft = max(0f, splitX - glowWidth)
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, CapCutColors.CyanAccent.copy(alpha = 0.36f)),
                            startX = glowLeft,
                            endX = splitX
                        ),
                        topLeft = Offset(glowLeft, 0f),
                        size = Size(splitX - glowLeft, h)
                    )
                    val lineWidth = 2.dp.toPx()
                    drawRect(
                        color = Color.White,
                        topLeft = Offset(splitX - lineWidth / 2f, 0f),
                        size = Size(lineWidth, h)
                    )
                }
            }
        } else {
            // Fallback architectural wipe canvas when no frame bitmap is cached
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .semantics { contentDescription = "Live video render preview" }
            ) {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@Canvas
                val splitX = w * t
                drawRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFF1F2329), Color(0xFF0E1015))),
                    size = Size(w, h)
                )
                if (splitX > 0f) {
                    clipRect(left = 0f, top = 0f, right = splitX, bottom = h) {
                        drawRect(
                            brush = Brush.verticalGradient(listOf(Color(0xFF0F2B38), CapCutColors.CyanAccent.copy(alpha = 0.25f), Color(0xFF0A1018))),
                            size = Size(w, h)
                        )
                    }
                }
                if (progress > 0f && progress < 100f) {
                    val lineWidth = 2.dp.toPx()
                    drawRect(
                        color = CapCutColors.CyanAccent,
                        topLeft = Offset(splitX - lineWidth / 2f, 0f),
                        size = Size(lineWidth, h)
                    )
                }
            }
        }
    }
}

@Composable
private fun FcpDarkCancelExportDialog(
    onDismiss: () -> Unit,
    onConfirmCancel: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .width(276.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(CapCutColors.ElevatedBg)
                .border(0.75.dp, CapCutColors.HairlineStrong, RoundedCornerShape(16.dp)),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Cancel Export?",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = CapCutColors.TextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Your current video render progress will be discarded.",
                    fontSize = 12.5.sp,
                    color = CapCutColors.TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
            HorizontalDivider(thickness = 0.5.dp, color = CapCutColors.Hairline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Keep", fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = CapCutColors.CyanAccent)
                }
                VerticalDivider(thickness = 0.5.dp, color = CapCutColors.Hairline, modifier = Modifier.fillMaxHeight())
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(onClick = onConfirmCancel),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Cancel", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = CapCutColors.DangerRed)
                }
            }
        }
    }
}

// ============================================================================
// FLAT WHITE PLAYBACK ICONS & TRANSPORT CONTROLS
// (100% Vector Geometry matching User HTML/CSS Mockup)
// ============================================================================
enum class FlatPlaybackIconType {
    PLAY,
    PAUSE,
    REPLAY,
    RETRY
}
@Composable
fun FlatPlaybackIcon(
    type: FlatPlaybackIconType,
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    val playPathData = "M148.5,0C66.486,0,0,66.486,0,148.5S66.486,297,148.5,297S297,230.514,297,148.5S230.514,0,148.5,0z M202.79,161.734l-78.501,45.322c-2.421,1.398-5.326,2.138-8.083,2.138c-8.752,0-16.039-7.12-16.039-15.872v-90.645c0-8.752,7.287-15.872,16.039-15.872c2.758,0,5.579,0.739,8.001,2.138l78.542,45.322c4.966,2.867,7.951,8.001,7.951,13.734S207.756,158.867,202.79,161.734z"
    val pausePathData = "M148.5,0C66.486,0,0,66.486,0,148.5S66.486,297,148.5,297S297,230.514,297,148.5S230.514,0,148.5,0z M116,92 a14,14 0 0 1 14,14 v85 a14,14 0 0 1 -28,0 v-85 a14,14 0 0 1 14,-14 z M181,92 a14,14 0 0 1 14,14 v85 a14,14 0 0 1 -28,0 v-85 a14,14 0 0 1 14,-14 z"
    val replayMaskPathData = "M86 148.5 A 62.5 62.5 0 1 0 106 102 L 78 128 M78 86 v 42 h 42"
    val retryMaskPathData = "M228 108 A 82 82 0 0 0 86 122 M 84 80 L 84 124 L 128 124 M 69 189 A 82 82 0 0 0 211 175 M 213 217 L 213 173 L 169 173"
    val composePath = remember(type) {
        try {
            when (type) {
                FlatPlaybackIconType.PLAY -> {
                    val p = PathParser.createPathFromPathData(playPathData)
                    p.fillType = android.graphics.Path.FillType.EVEN_ODD
                    p.asComposePath()
                }
                FlatPlaybackIconType.PAUSE -> {
                    val p = PathParser.createPathFromPathData(pausePathData)
                    p.fillType = android.graphics.Path.FillType.EVEN_ODD
                    p.asComposePath()
                }
                FlatPlaybackIconType.REPLAY -> {
                    val p = PathParser.createPathFromPathData(replayMaskPathData)
                    p.asComposePath()
                }
                FlatPlaybackIconType.RETRY -> {
                    val p = PathParser.createPathFromPathData(retryMaskPathData)
                    p.asComposePath()
                }
            }
        } catch (_: Throwable) {
            androidx.compose.ui.graphics.Path()
        }
    }
    Canvas(
        modifier = modifier.graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    ) {
        val scale = size.minDimension / 297f
        val strokeStyle = Stroke(
            width = 26f,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        drawContext.canvas.save()
        drawContext.canvas.scale(scale, scale)
        when (type) {
            FlatPlaybackIconType.PLAY, FlatPlaybackIconType.PAUSE -> {
                drawPath(
                    path = composePath,
                    color = tint
                )
            }
            FlatPlaybackIconType.REPLAY, FlatPlaybackIconType.RETRY -> {
                drawCircle(
                    color = tint,
                    radius = 148.5f,
                    center = Offset(148.5f, 148.5f)
                )
                drawPath(
                    path = composePath,
                    color = Color.Transparent,
                    style = strokeStyle,
                    blendMode = androidx.compose.ui.graphics.BlendMode.Clear
                )
            }
        }
        drawContext.canvas.restore()
    }
}
@Composable
fun PlaybackTransportControlBar(
    isPlaying: Boolean,
    isAutoReplay: Boolean,
    onPlayPauseToggle: () -> Unit,
    onReplay: () -> Unit,
    onAutoReplayToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    // Replay interaction & scale
    val replayInteraction = remember { MutableInteractionSource() }
    val isReplayPressed by replayInteraction.collectIsPressedAsState()
    val replayScale by animateFloatAsState(
        targetValue = if (isReplayPressed) 0.88f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "replayScale"
    )
    // Play / Pause toggle interaction & scale
    val playPauseInteraction = remember { MutableInteractionSource() }
    val isPlayPausePressed by playPauseInteraction.collectIsPressedAsState()
    val playPauseScale by animateFloatAsState(
        targetValue = if (isPlayPausePressed) 0.90f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "playPauseScale"
    )
    // Retry / Auto-replay toggle interaction, scale & spin animation
    val retryInteraction = remember { MutableInteractionSource() }
    val isRetryPressed by retryInteraction.collectIsPressedAsState()
    val retryScale by animateFloatAsState(
        targetValue = if (isRetryPressed) 0.88f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "retryScale"
    )
    var spinDegrees by remember { mutableFloatStateOf(0f) }
    val animatedSpin by animateFloatAsState(
        targetValue = spinDegrees,
        animationSpec = tween(durationMillis = 450, easing = LinearOutSlowInEasing),
        label = "retrySpin"
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(36.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 1. Replay Button
        Box(
            modifier = Modifier
                .size(48.dp)
                .scale(replayScale)
                .clickable(
                    interactionSource = replayInteraction,
                    indication = null
                ) {
                    SoundManager.playTap(context)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onReplay()
                },
            contentAlignment = Alignment.Center
        ) {
            FlatPlaybackIcon(
                type = FlatPlaybackIconType.REPLAY,
                modifier = Modifier.size(44.dp),
                tint = Color.White
            )
        }
        // 2. Unified Play / Pause Toggle Button
        Box(
            modifier = Modifier
                .size(60.dp)
                .scale(playPauseScale)
                .clickable(
                    interactionSource = playPauseInteraction,
                    indication = null
                ) {
                    SoundManager.playTap(context)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onPlayPauseToggle()
                },
            contentAlignment = Alignment.Center
        ) {
            FlatPlaybackIcon(
                type = if (isPlaying) FlatPlaybackIconType.PAUSE else FlatPlaybackIconType.PLAY,
                modifier = Modifier.size(56.dp),
                tint = Color.White
            )
        }
        // 3. Retry / Auto-Playback Toggle Button
        Box(
            modifier = Modifier
                .size(48.dp)
                .scale(retryScale)
                .clickable(
                    interactionSource = retryInteraction,
                    indication = null
                ) {
                    SoundManager.playTap(context)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    spinDegrees -= 360f
                    onAutoReplayToggle()
                },
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                FlatPlaybackIcon(
                    type = FlatPlaybackIconType.RETRY,
                    modifier = Modifier
                        .size(44.dp)
                        .rotate(animatedSpin),
                    tint = if (isAutoReplay) Color.White else Color.White.copy(alpha = 0.40f)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .size(width = 8.dp, height = 3.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (isAutoReplay) Color(0xFF0A84FF) else Color.Transparent)
                )
            }
        }
    }
}
// ============================================================================
// EXIT CONFIRMATION DIALOG (Trash Screen Style)
// ============================================================================
@Composable
fun FcpExitConfirmationDialog(
    onSaveDraftAndExit: () -> Unit,
    onDiscardAndExit: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalOscellionColors.current
    val dialogBg = colors.glassBg
    val titleColor = colors.textMain
    val messageColor = colors.textMuted
    val dividerColor = colors.glassBorder
    val blueColor = Color(0xFF0A84FF)
    val redColor = Color(0xFFFF3B30)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        com.chroma.studio.ui.components.ConfigureDialogEdgeToEdge(isDark = colors.isDark)
        val scaleAnim = remember { Animatable(0.95f) }
        val alphaAnim = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            launch {
                scaleAnim.animateTo(
                    1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
            launch {
                alphaAnim.animateTo(1f, tween(180, easing = LinearOutSlowInEasing))
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.4f * alphaAnim.value))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .width(270.dp)
                    .graphicsLayer {
                        scaleX = scaleAnim.value
                        scaleY = scaleAnim.value
                        alpha = alphaAnim.value
                    }
                    .shadow(24.dp, RoundedCornerShape(14.dp), spotColor = Color.Black.copy(alpha = 0.35f))
                    .clip(RoundedCornerShape(14.dp))
                    .background(dialogBg)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {},
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Video Graphic Header
                Column(
                    modifier = Modifier.padding(top = 20.dp, bottom = 16.dp, start = 16.dp, end = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AppleVideosIcon(modifier = Modifier.size(64.dp))
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Save changes?",
                        color = titleColor,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        lineHeight = 22.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Save your video project before leaving?",
                        color = messageColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp
                    )
                }
                HorizontalDivider(color = dividerColor, thickness = 0.5.dp)
                // Actions:
                // 1. Save & Exit Button (Primary Blue)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clickable { onSaveDraftAndExit() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Save & Exit",
                        color = blueColor,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                HorizontalDivider(color = dividerColor, thickness = 0.5.dp)
                // 2. Discard Changes Button (Destructive Red)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clickable { onDiscardAndExit() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Discard",
                        color = redColor,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Normal
                    )
                }
                HorizontalDivider(color = dividerColor, thickness = 0.5.dp)
                // 3. Cancel Button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Cancel",
                        color = blueColor,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Normal
                    )
                }
            }
        }
    }
}
// ============================================================================
// DURATION WARNING DIALOG (> 1 MINUTE FLASH LIMIT)
// ============================================================================
@Composable
fun FcpDurationWarningDialog(
    totalDurationSec: Float,
    onAutoTrimTo1Min: () -> Unit,
    onExportFullToGallery: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalOscellionColors.current
    val dialogBg = colors.glassBg
    val titleColor = colors.textMain
    val messageColor = colors.textMuted
    val dividerColor = colors.glassBorder
    val blueColor = Color(0xFF0A84FF)
    val greenColor = Color(0xFF34C759)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        com.chroma.studio.ui.components.ConfigureDialogEdgeToEdge(isDark = colors.isDark)
        val scaleAnim = remember { Animatable(0.95f) }
        val alphaAnim = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            launch {
                scaleAnim.animateTo(
                    1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
            launch {
                alphaAnim.animateTo(1f, tween(180, easing = LinearOutSlowInEasing))
            }
        }
        val totalMinutes = (totalDurationSec / 60f).toInt()
        val remainingSeconds = (totalDurationSec % 60f).toInt()
        val formattedDuration = if (totalMinutes > 0) "${totalMinutes}m ${remainingSeconds}s" else "${remainingSeconds}s"
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.4f * alphaAnim.value))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .width(270.dp)
                    .graphicsLayer {
                        scaleX = scaleAnim.value
                        scaleY = scaleAnim.value
                        alpha = alphaAnim.value
                    }
                    .shadow(24.dp, RoundedCornerShape(14.dp), spotColor = Color.Black.copy(alpha = 0.35f))
                    .clip(RoundedCornerShape(14.dp))
                    .background(dialogBg)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {},
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier.padding(top = 20.dp, bottom = 16.dp, start = 16.dp, end = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Lucide.TriangleAlert,
                        contentDescription = "Warning alert",
                        tint = Color(0xFFFF9500),
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Video Exceeds 1 Minute",
                        color = titleColor,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        lineHeight = 22.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Your timeline is currently $formattedDuration.\nVideos shared to Flash or Community feeds must be 60 seconds or less. You can auto-trim to 1 minute or export the full video directly to your gallery.",
                        color = messageColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp
                    )
                }
                HorizontalDivider(color = dividerColor, thickness = 0.5.dp)
                // 1. Auto-Trim to 1 Min Button (Primary Blue)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clickable { onAutoTrimTo1Min() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Auto-Trim to 1 Min",
                        color = blueColor,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                HorizontalDivider(color = dividerColor, thickness = 0.5.dp)
                // 2. Export Full to Gallery Button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clickable { onExportFullToGallery() },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Lucide.Download,
                            contentDescription = "Download video",
                            tint = greenColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Export Full Video to Gallery",
                            color = greenColor,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                HorizontalDivider(color = dividerColor, thickness = 0.5.dp)
                // 3. Dismiss Button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Dismiss",
                        color = blueColor,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Normal
                    )
                }
            }
        }
    }
}
@Composable
private fun FcpAnimationThumbnailCard(
    animation: FcpClipAnimation,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalOscellionColors.current
    val cardBg = if (isSelected) colors.error.copy(alpha = 0.14f) else colors.inputBg
    val cardBorder = if (isSelected) colors.error else colors.cardBorder
    Column(
        modifier = Modifier
            .width(82.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(cardBg)
            .border(if (isSelected) 1.5.dp else 0.5.dp, cardBorder, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (isSelected) colors.error else colors.cardSurfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = animation.icon,
                contentDescription = animation.label,
                tint = if (isSelected) Color.White else colors.textMain,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = animation.label,
            fontSize = 10.5.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) Color(0xFFE11D48) else colors.textMain,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
@Composable
fun FcpClipAnimationDialog(
    clip: FcpClip,
    onDismiss: () -> Unit,
    onApplyAnimation: (FcpClipAnimation, Float) -> Unit
) {
    val colors = LocalOscellionColors.current
    val haptic = LocalHapticFeedback.current
    var selectedAnim by remember { mutableStateOf(clip.animationEffect) }
    var animIntensity by remember { mutableFloatStateOf(clip.animationIntensity) }
    val dlgScrubState = com.chroma.studio.ui.components.LocalSliderScrubbingState.current
    val dlgScrimColor by animateColorAsState(
        targetValue = if (dlgScrubState.isScrubbing) Color.Transparent else Color.Black.copy(alpha = 0.5f),
        animationSpec = tween(180),
        label = "animDlgScrim"
    )
    val dlgCardBg by animateColorAsState(
        targetValue = if (dlgScrubState.isScrubbing) Color.Transparent else colors.cardSurface,
        animationSpec = tween(180),
        label = "animDlgCardBg"
    )
    val dlgCardBorder by animateColorAsState(
        targetValue = if (dlgScrubState.isScrubbing) Color.Transparent else colors.glassBorder,
        animationSpec = tween(180),
        label = "animDlgCardBorder"
    )
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        com.chroma.studio.ui.components.ConfigureDialogEdgeToEdge(isDark = colors.isDark)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(dlgScrimColor)
                .clickable { onDismiss() },
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = false) {}
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .background(dlgCardBg)
                    .border(0.5.dp, dlgCardBorder, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .editorChromeFadeOnScrub(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                    // Header Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFE11D48).copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Lucide.Activity, contentDescription = "Processing", tint = Color(0xFFE11D48), modifier = Modifier.size(16.dp))
                            }
                            Column {
                                Text(
                                    text = "Clip Motion & Animations",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textMain
                                )
                                Text(
                                    text = "${clip.name} • Double-tap any clip to animate",
                                    fontSize = 11.sp,
                                    color = colors.textMuted
                                )
                            }
                        }
                        // Close Button
                        Icon(
                            Lucide.X,
                            contentDescription = "Close",
                            tint = colors.textMain,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable { onDismiss() }
                        )
                    }
                    HorizontalDivider(color = colors.glassBorder, thickness = 0.5.dp)
                    // Animation Cards Row
                    Text(
                        text = "SELECT ANIMATION PRESET",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textMuted,
                        letterSpacing = 0.5.sp
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FcpClipAnimation.entries.forEach { anim ->
                            val isSelected = selectedAnim == anim
                            FcpAnimationThumbnailCard(
                                animation = anim,
                                isSelected = isSelected,
                                onClick = {
                                    selectedAnim = anim
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onApplyAnimation(anim, animIntensity)
                                }
                            )
                        }
                    }
                    }
                    // Intensity Slider
                    if (selectedAnim != FcpClipAnimation.NONE) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusSliderContainer(
                                    sliderId = "FcpDialogAnimIntensity",
                                    isDark = colors.isDark,
                                    cornerRadius = 14.dp,
                                    horizontalPadding = 10.dp,
                                    verticalPadding = 6.dp
                                ),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${selectedAnim.label} Amount",
                                    fontSize = 12.sp,
                                    color = colors.textMuted,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "${(animIntensity * 100).toInt()}%",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = Color(0xFFE11D48)
                                )
                            }
                            AppleSlider(
                                value = animIntensity,
                                sliderId = "FcpDialogAnimIntensity",
                                onValueChange = {
                                    animIntensity = it
                                    onApplyAnimation(selectedAnim, it)
                                },
                                valueRange = 0.1f..1.0f,
                                gradientColors = listOf(Color(0xFFE11D48), Color(0xFFFB7185)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(32.dp)
                            )
                        }
                    }
                    // Action Buttons: Done & Reset
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .editorChromeFadeOnScrub(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (selectedAnim != FcpClipAnimation.NONE) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (colors.isDark) Color(0xFF282C37) else Color(0xFFF1F5F9))
                                    .border(0.5.dp, colors.glassBorder, RoundedCornerShape(8.dp))
                                    .clickable {
                                        selectedAnim = FcpClipAnimation.NONE
                                        onApplyAnimation(FcpClipAnimation.NONE, animIntensity)
                                        ToastManager.showToast("Animation removed")
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Remove", color = colors.textMain, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(if (selectedAnim != FcpClipAnimation.NONE) 2f else 1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFE11D48))
                                .clickable {
                                    onApplyAnimation(selectedAnim, animIntensity)
                                    onDismiss()
                                    ToastManager.showToast(if (selectedAnim == FcpClipAnimation.NONE) "Animation reset" else "${selectedAnim.label} applied")
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Done", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
// ============================================================================
// EXTRACTED MODULAR SUB-COMPOSABLES FOR JIT COMPILER OPTIMIZATION
// ============================================================================
data class FcpDialogState(
    val showAnimationQuickSheet: Boolean = false,
    val animationEditingClipId: String? = null,
    val selectedClip: FcpClip? = null,
    val clips: List<FcpClip> = emptyList(),
    val editingTransitionClipId: String? = null,
    val showExportSheet: Boolean = false,
    val initialExportRes: String = "1080p",
    val initialExportFps: String = "30 FPS",
    val totalDurationSec: Float = 0f,
    val aspectRatio: FcpAspectRatio = FcpAspectRatio.VERTICAL_9_16,
    val customAudio: FcpCustomAudio? = null,
    val isExporting: Boolean = false,
    val exportProgress: Float = 0f,
    val exportStageText: String = "",
    val showDurationWarningDialog: Boolean = false,
    val showExitConfirmationDialog: Boolean = false,
    val textLayerCount: Int = 0,
    val previewBitmap: Bitmap? = null,
    val isTemplateRestricted: Boolean = false
)
@Composable
private fun FcpTopHeaderBar(
    context: Context,
    clipsCount: Int,
    aspectRatio: FcpAspectRatio,
    undoEmpty: Boolean,
    redoEmpty: Boolean,
    isOverOneMinute: Boolean,
    totalDurationSec: Float,
    remixedFromAuthorUsername: String?,
    onSelectAspect: (FcpAspectRatio) -> Unit,
    onBackClick: () -> Unit,
    onUndoClick: () -> Unit,
    onRedoClick: () -> Unit,
    onDurationWarningClick: () -> Unit,
    onExportClick: () -> Unit
) {
    val colors = LocalOscellionColors.current
    var showAspectMenu by remember { mutableStateOf(false) }
    val shortAspect = when (aspectRatio) {
        FcpAspectRatio.VERTICAL_9_16 -> "9:16"
        FcpAspectRatio.SQUARE_1_1 -> "1:1"
        FcpAspectRatio.WIDESCREEN_16_9 -> "16:9"
        FcpAspectRatio.CINEMATIC_21_9 -> "21:9"
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(colors.bg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Back + Clip pill + Inline Aspect Ratio dropdown
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconGhostButton(
                    icon = Lucide.ArrowLeft,
                    contentDesc = "Back",
                    onClick = onBackClick
                )
                if (clipsCount > 0) {
                    Text(
                        text = "$clipsCount ${if (clipsCount == 1) "clip" else "clips"}",
                        color = colors.textMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
                Box {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.inputBg)
                            .clickable { showAspectMenu = true }
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = shortAspect,
                            color = colors.textMain,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                        Icon(
                            imageVector = Lucide.ChevronDown,
                            contentDescription = "Aspect Ratio",
                            tint = colors.textMuted,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    IosDropdownMenu(
                        expanded = showAspectMenu,
                        onDismissRequest = { showAspectMenu = false },
                        alignment = Alignment.TopStart,
                        minWidth = 176.dp
                    ) {
                        val modes = listOf(
                            FcpAspectRatio.VERTICAL_9_16,
                            FcpAspectRatio.SQUARE_1_1,
                            FcpAspectRatio.WIDESCREEN_16_9,
                            FcpAspectRatio.CINEMATIC_21_9
                        )
                        modes.forEachIndexed { idx, mode ->
                            IosDropdownMenuItem(
                                text = mode.label,
                                isSelected = mode == aspectRatio,
                                accentColor = colors.primary,
                                onClick = {
                                    showAspectMenu = false
                                    onSelectAspect(mode)
                                }
                            )
                            if (idx < modes.lastIndex) {
                                IosDropdownMenuDivider()
                            }
                        }
                    }
                }
            }
            // Right: Undo, Redo, Duration Warning (if >1m), Crisp Solid Apple Export Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconGhostButton(
                    icon = Lucide.Undo,
                    contentDesc = "Undo",
                    disabled = undoEmpty,
                    onClick = onUndoClick
                )
                IconGhostButton(
                    icon = Lucide.Redo,
                    contentDesc = "Redo",
                    disabled = redoEmpty,
                    onClick = onRedoClick
                )
                if (isOverOneMinute) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFFF9500).copy(alpha = 0.14f))
                            .clickable(onClick = onDurationWarningClick)
                            .padding(horizontal = 7.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Lucide.TriangleAlert,
                                contentDescription = "Warning alert",
                                tint = Color(0xFFFF9500),
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = ">1m",
                                color = Color(0xFFFF9500),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.primary)
                        .clickable(onClick = onExportClick)
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Export",
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
        HorizontalDivider(
            modifier = Modifier.align(Alignment.BottomCenter),
            thickness = 0.5.dp,
            color = colors.glassBorder
        )
    }
    if (remixedFromAuthorUsername != null) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF0A84FF).copy(alpha = 0.15f))
                .border(0.5.dp, Color(0xFF0A84FF).copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Lucide.Sparkles,
                contentDescription = "Remix",
                tint = Color(0xFF0A84FF),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Remixing Flash from @$remixedFromAuthorUsername",
                color = colors.primary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
@Composable
private fun FcpAspectRatioSelector(
    aspectRatio: FcpAspectRatio,
    onSelectAspect: (FcpAspectRatio) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 8.dp, horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val allAspects = listOf(
                FcpAspectRatio.VERTICAL_9_16,
                FcpAspectRatio.SQUARE_1_1,
                FcpAspectRatio.WIDESCREEN_16_9,
                FcpAspectRatio.CINEMATIC_21_9
            )
            allAspects.forEach { mode ->
                AspectRatioPill(
                    aspect = mode,
                    active = aspectRatio == mode,
                    onClick = { onSelectAspect(mode) }
                )
            }
        }
    }
}
@Composable
private fun FcpEditorDialogs(
    state: FcpDialogState,
    onDismissAnimation: () -> Unit,
    onApplyAnimation: (FcpClipAnimation, Float) -> Unit,
    onDismissTransition: () -> Unit,
    onApplyTransition: (FcpTransitionType, Float, TransitionEasing) -> Unit,
    onSaveToGallery: (String, String) -> Unit,
    onShareVideo: (String, String) -> Unit = { _, _ -> },
    onExportToStudio: (String, String) -> Unit,
    onSaveAndPostAsFlash: (String, String) -> Unit = { _, _ -> },
    onSaveDraftOnly: () -> Unit,
    onCreateTemplate: () -> Unit = {},
    onCancelExport: () -> Unit,
    onDismissExport: () -> Unit,
    onAutoTrimTo1Min: () -> Unit,
    onExportFullToGalleryFromWarning: () -> Unit,
    onDismissDurationWarning: () -> Unit,
    onSaveDraftAndExit: () -> Unit,
    onDiscardAndExit: () -> Unit,
    onDismissExitConfirmation: () -> Unit
) {
    if (state.showAnimationQuickSheet) {
        val targetClip = state.clips.firstOrNull { it.id == state.animationEditingClipId } ?: state.selectedClip
        if (targetClip != null) {
            FcpClipAnimationDialog(
                clip = targetClip,
                onDismiss = onDismissAnimation,
                onApplyAnimation = onApplyAnimation
            )
        } else {
            onDismissAnimation()
        }
    }
    if (state.editingTransitionClipId != null) {
        val clipIndex = state.clips.indexOfFirst { it.id == state.editingTransitionClipId }
        val clip = state.clips.getOrNull(clipIndex)
        val nextClip = if (clipIndex != -1 && clipIndex < state.clips.size - 1) state.clips.getOrNull(clipIndex + 1) else null
        if (clip != null) {
            FcpTransitionDialog(
                clip = clip,
                nextClip = nextClip,
                onDismiss = onDismissTransition,
                onApplyTransition = onApplyTransition
            )
        }
    }
    if (state.showExportSheet) {
        FcpExportSheet(
            totalDurationSec = state.totalDurationSec,
            clipCount = state.clips.size,
            textLayerCount = state.textLayerCount,
            aspectRatio = state.aspectRatio,
            customAudio = state.customAudio,
            isExporting = state.isExporting,
            exportProgress = state.exportProgress,
            exportStageText = state.exportStageText,
            initialRes = state.initialExportRes,
            initialFps = state.initialExportFps,
            previewBitmap = state.previewBitmap,
            isTemplateRestricted = state.isTemplateRestricted,
            onSaveToGallery = onSaveToGallery,
            onShareVideo = onShareVideo,
            onExportToStudio = onExportToStudio,
            onSaveAndPostAsFlash = onSaveAndPostAsFlash,
            onSaveDraftOnly = onSaveDraftOnly,
            onCreateTemplate = onCreateTemplate,
            onCancelExport = onCancelExport,
            onDismiss = onDismissExport
        )
    }
    if (state.showDurationWarningDialog) {
        FcpDurationWarningDialog(
            totalDurationSec = state.totalDurationSec,
            onAutoTrimTo1Min = onAutoTrimTo1Min,
            onExportFullToGallery = onExportFullToGalleryFromWarning,
            onDismiss = onDismissDurationWarning
        )
    }
    if (state.showExitConfirmationDialog) {
        FcpExitConfirmationDialog(
            onSaveDraftAndExit = onSaveDraftAndExit,
            onDiscardAndExit = onDiscardAndExit,
            onDismiss = onDismissExitConfirmation
        )
    }
}
