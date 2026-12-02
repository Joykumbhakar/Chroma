/**
 * ==============================================================================
 * POST STUDIO — PRO MOBILE APPLE HIG EDITION (KOTLIN + JETPACK COMPOSE)
 * ==============================================================================
 * Single-file, zero-external-image-library implementation with 1:1 design,
 * logic, 3D borderless iconography, multi-touch ergonomics, Multiple Media
 * Selection, Create Collage Studio, Blur/Solid/Dropper Background Options,
 * Full-Screen Slider Scrubbing, and Multi-Ratio PNG Export parity.
 *
 * REQUIRED GRADLE DEPENDENCIES (app/build.gradle.kts):
 *   implementation(platform("androidx.compose:compose-bom:2025.02.00"))
 *   implementation("androidx.compose.ui:ui")
 *   implementation("androidx.compose.foundation:foundation")
 *   implementation("androidx.compose.material3:material3")
 *   implementation("androidx.activity:activity-compose:1.10.0")
 *   implementation("androidx.core:core-ktx:1.15.0")
 *
 * OPTIONAL FOR SYSTEM SHARE SHEET (AndroidManifest.xml):
 *   Register a FileProvider with authority "${applicationId}.fileprovider"
 *   pointing to cache-path "." for sharing exported PNGs via Intent.ACTION_SEND /
 *   Intent.ACTION_SEND_MULTIPLE.
 *
 * USAGE IN MainActivity.kt:
 *   enableEdgeToEdge()
 *   setContent { PostStudioScreen() } // or StoryStudioScreen() alias
 * ==============================================================================
 */
package com.chroma.studio.ui.screens

import com.chroma.studio.chat.sound.SoundManager
import com.chroma.studio.ui.components.IosDropdownMenu
import com.chroma.studio.ui.components.IosDropdownMenuDivider
import com.chroma.studio.ui.components.IosDropdownMenuItem
import com.chroma.studio.ui.components.IosDropdownSectionGap
import com.chroma.studio.ui.theme.LocalOscellionColors

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.ColorMatrix as AndroidColorMatrix
import android.graphics.ColorMatrixColorFilter as AndroidColorMatrixColorFilter
import android.graphics.LinearGradient as AndroidLinearGradient
import android.graphics.Matrix
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient as AndroidRadialGradient
import android.graphics.RectF
import android.graphics.Shader as AndroidShader
import android.graphics.Typeface
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/* ==============================================================================
   1. APPLE HIG DESIGN SYSTEM TOKENS (COMPLETE LIGHT & DARK MODE PALETTES)
   ============================================================================== */

@Immutable
private data class HigColors(
    val isDark: Boolean,
    val bgApp: Color,
    val bgSurface: Color,
    val bgSurfaceSecondary: Color,
    val bgSurfaceTertiary: Color,
    val bgMaterial: Color,
    val bgMaterialHeavy: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val separator: Color,
    val accent: Color,
    val accentText: Color,
    val semanticGreen: Color,
    val semanticRed: Color,
    val semanticOrange: Color,
    val semanticPurple: Color
)

private val LightHigColors = HigColors(
    isDark = false,
    bgApp = Color(0xFFF2F2F7),
    bgSurface = Color(0xFFFFFFFF),
    bgSurfaceSecondary = Color(0xFFE5E5EA),
    bgSurfaceTertiary = Color(0xFFD1D1D6),
    bgMaterial = Color(0xDEFFFFFF),
    bgMaterialHeavy = Color(0xF5F8F8FA),
    textPrimary = Color(0xFF000000),
    textSecondary = Color(0xAD3C3C43),
    textTertiary = Color(0x573C3C43),
    separator = Color(0x293C3C43),
    accent = Color(0xFF007AFF),
    accentText = Color(0xFFFFFFFF),
    semanticGreen = Color(0xFF34C759),
    semanticRed = Color(0xFFFF3B30),
    semanticOrange = Color(0xFFFF9500),
    semanticPurple = Color(0xFFAF52DE)
)

private val DarkHigColors = HigColors(
    isDark = true,
    bgApp = Color(0xFF000000),
    bgSurface = Color(0xFF1C1C1E),
    bgSurfaceSecondary = Color(0xFF2C2C2E),
    bgSurfaceTertiary = Color(0xFF3A3A3C),
    bgMaterial = Color(0xD91C1C1E),
    bgMaterialHeavy = Color(0xF51C1C1E),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xA3EBEBF5),
    textTertiary = Color(0x52EBEBF5),
    separator = Color(0x7A545458),
    accent = Color(0xFF0A84FF),
    accentText = Color(0xFFFFFFFF),
    semanticGreen = Color(0xFF30D158),
    semanticRed = Color(0xFFFF453A),
    semanticOrange = Color(0xFFFF9F0A),
    semanticPurple = Color(0xFFBF5AF2)
)

private val LocalHigColors = compositionLocalOf { DarkHigColors }

/* ==============================================================================
   2. DOMAIN MODELS & CURATED PRESETS (IMMUTABLE STATE FOR O(1) UNDO/REDO)
   ============================================================================== */

private const val MAX_POST_SLIDES = 20

private enum class PostAspectRatio(
    val label: String,
    val title: String,
    val outW: Int,
    val outH: Int,
    val ratio: Float
) {
    PORTRAIT_4_5("4:5", "Portrait", 1080, 1350, 4f / 5f),
    SQUARE_1_1("1:1", "Square", 1080, 1080, 1f),
    EDITORIAL_3_4("3:4", "Editorial", 1080, 1440, 3f / 4f),
    LANDSCAPE_16_9("16:9", "Wide", 1920, 1080, 16f / 9f),
    TALL_9_16("9:16", "Tall", 1080, 1920, 9f / 16f)
}

@Immutable
private data class PostMetadata(
    val aspectRatio: PostAspectRatio = PostAspectRatio.PORTRAIT_4_5,
    val caption: String = "",
    val location: String = "",
    val tags: String = ""
)

@Immutable
private data class StoryBackdrop(
    val name: String,
    val startColor: Color,
    val endColor: Color,
    val dotColor: Color,
    val isLight: Boolean
)

@Immutable
private data class BackgroundBlurState(
    val enabled: Boolean = false,
    val amountDp: Float = 22f,
    val dimPercent: Float = 22f
)

@Immutable
private data class FilterPreset(
    val name: String,
    val brightness: Float,
    val contrast: Float,
    val saturate: Float,
    val sepia: Float,
    val grayscale: Float,
    val vignette: Float
)

@Immutable
private data class MusicTrack(
    val id: String,
    val title: String,
    val artist: String,
    val duration: String,
    val freq: Double
)

@Immutable
private data class CollageCellSpec(val c: Int, val r: Int, val cs: Int, val rs: Int)

@Immutable
private data class CollageTemplate(val cols: Int, val rows: Int, val cells: List<CollageCellSpec>)

private enum class LayoutType(val label: String, val template: CollageTemplate?) {
    NONE("Single", null),
    SPLIT_H("2 Rows", CollageTemplate(1, 2, listOf(CollageCellSpec(0, 0, 1, 1), CollageCellSpec(0, 1, 1, 1)))),
    SPLIT_V("2 Cols", CollageTemplate(2, 1, listOf(CollageCellSpec(0, 0, 1, 1), CollageCellSpec(1, 0, 1, 1)))),
    GRID_3("1+2 Top", CollageTemplate(2, 2, listOf(CollageCellSpec(0, 0, 2, 1), CollageCellSpec(0, 1, 1, 1), CollageCellSpec(1, 1, 1, 1)))),
    GRID_3_SIDE("1+2 Side", CollageTemplate(2, 2, listOf(CollageCellSpec(0, 0, 1, 2), CollageCellSpec(1, 0, 1, 1), CollageCellSpec(1, 1, 1, 1)))),
    COLS_3("3 Cols", CollageTemplate(3, 1, listOf(CollageCellSpec(0, 0, 1, 1), CollageCellSpec(1, 0, 1, 1), CollageCellSpec(2, 0, 1, 1)))),
    GRID_4("4 Grid", CollageTemplate(2, 2, listOf(CollageCellSpec(0, 0, 1, 1), CollageCellSpec(1, 0, 1, 1), CollageCellSpec(0, 1, 1, 1), CollageCellSpec(1, 1, 1, 1)))),
    GRID_4_HERO("1+3 Hero", CollageTemplate(3, 2, listOf(CollageCellSpec(0, 0, 3, 1), CollageCellSpec(0, 1, 1, 1), CollageCellSpec(1, 1, 1, 1), CollageCellSpec(2, 1, 1, 1)))),
    GRID_5("5 Bento", CollageTemplate(6, 2, listOf(CollageCellSpec(0, 0, 3, 1), CollageCellSpec(3, 0, 3, 1), CollageCellSpec(0, 1, 2, 1), CollageCellSpec(2, 1, 2, 1), CollageCellSpec(4, 1, 2, 1)))),
    GRID_6("6 Grid", CollageTemplate(2, 3, listOf(CollageCellSpec(0, 0, 1, 1), CollageCellSpec(1, 0, 1, 1), CollageCellSpec(0, 1, 1, 1), CollageCellSpec(1, 1, 1, 1), CollageCellSpec(0, 2, 1, 1), CollageCellSpec(1, 2, 1, 1)))),
    GRID_9("9 Grid", CollageTemplate(3, 3, (0 until 9).map { CollageCellSpec(it % 3, it / 3, 1, 1) }))
}

private enum class CollageBorderMode(val label: String) {
    BACKDROP("Backdrop"),
    WHITE("White"),
    BLACK("Black")
}

@Immutable
private data class CollageCellMedia(
    val uriKey: String,
    val oxPercent: Float = 0f,
    val oyPercent: Float = 0f,
    val flipX: Boolean = false
)

private enum class PostFrameType(val label: String) {
    NONE("None"),
    MINIMAL("Minimal"),
    POLAROID("Polaroid"),
    FILM35("35mm"),
    CAMCORDER("REC HUD")
}

private enum class PsMediaType { IMAGE, VIDEO }

private enum class PhotoFitMode { CONTAIN, COVER }

private enum class TextFontStyle(val label: String) {
    SYSTEM("SF Modern"),
    SERIF("Editorial"),
    ITALIC("Classic"),
    MONO("Typewriter"),
    BOLD("Poster"),
    NEON("Glow")
}

private enum class TextBgMode(val label: String) {
    CLEAN("Clean"),
    PILL("Solid"),
    TRANSLUCENT("Frosted"),
    OUTLINE("Outline")
}

private enum class TextAnimStyle(val label: String) {
    NONE("Static"),
    FADE("Fade"),
    SLIDE("Slide Up"),
    POP("Pop")
}

private enum class TextAlignmentMode { CENTER, LEFT, RIGHT }

private enum class PhotoStickerShape(val label: String) {
    ROUNDED("rounded"),
    CIRCLE("circle"),
    POLAROID("polaroid"),
    HEART("heart"),
    STAR("star")
}

private enum class BrushType(val label: String) {
    PEN("Pen"),
    MARKER("Marker"),
    NEON("Neon"),
    EMOJI("Emoji"),
    ERASER("Eraser")
}

private enum class WidgetType {
    POLL, SLIDER, QUIZ, COUNTDOWN, QUESTION, ADD_YOURS, MENTION, HASHTAG, LINK, LOCATION, WEATHER, TIME, DATE, NOTIFY, MUSIC
}

private enum class ActiveSheet {
    NONE, STICKERS, DRAW, LAYOUT, FILTERS, MUSIC, SHARE, MULTI_MEDIA, ASPECT, CAPTION, BACKGROUND
}

private enum class EyedropperTarget {
    NONE, TOAST, TEXT, DRAW, BACKGROUND
}

private enum class StoryAudience { PUBLIC, CLOSE_FRIENDS }

@Immutable
private data class MultiMediaEntry(
    val id: String = newId("mm"),
    val uriKey: String,
    val thumbKey: String,
    val mediaType: PsMediaType
)

@Immutable
private data class PhotoState(
    val uriKey: String? = null,
    val thumbKey: String? = null,
    val mediaType: PsMediaType = PsMediaType.IMAGE,
    val xDp: Float = 0f,
    val yDp: Float = 0f,
    val scale: Float = 1f,
    val rotationDeg: Float = 0f,
    val fitMode: PhotoFitMode = PhotoFitMode.CONTAIN,
    val flipX: Boolean = false,
    val muted: Boolean = true,
    val paused: Boolean = false
)

@Immutable
private data class FilterState(
    val preset: String = "Original",
    val brightness: Float = 100f,
    val contrast: Float = 100f,
    val saturate: Float = 100f,
    val sepia: Float = 0f,
    val grayscale: Float = 0f,
    val vignette: Float = 0f,
    val blurDp: Float = 0f,
    val grainPercent: Float = 0f
)

@Immutable
private data class NormalizedPoint(val x: Float, val y: Float)

@Immutable
private data class DrawStroke(
    val brush: BrushType,
    val colorArgb: Int,
    val emoji: String = "✨",
    val sizeDp: Float = 6f,
    val points: List<NormalizedPoint> = emptyList()
)

@Immutable
private sealed interface StoryItem {
    val id: String
    val xDp: Float
    val yDp: Float
    val scale: Float
    val rotation: Float
    val opacity: Float
    val locked: Boolean

    fun copyTransform(
        xDp: Float = this.xDp,
        yDp: Float = this.yDp,
        scale: Float = this.scale,
        rotation: Float = this.rotation,
        opacity: Float = this.opacity,
        locked: Boolean = this.locked,
        id: String = this.id
    ): StoryItem
}

@Immutable
private data class TextStoryItem(
    override val id: String = newId("txt"),
    override val xDp: Float = 0f,
    override val yDp: Float = 0f,
    override val scale: Float = 1f,
    override val rotation: Float = 0f,
    override val opacity: Float = 1f,
    override val locked: Boolean = false,
    val text: String = "",
    val font: TextFontStyle = TextFontStyle.SYSTEM,
    val colorArgb: Int = AndroidColor.WHITE,
    val bgMode: TextBgMode = TextBgMode.CLEAN,
    val align: TextAlignmentMode = TextAlignmentMode.CENTER,
    val sizeSp: Float = 32f,
    val anim: TextAnimStyle = TextAnimStyle.NONE
) : StoryItem {
    override fun copyTransform(
        xDp: Float, yDp: Float, scale: Float, rotation: Float, opacity: Float, locked: Boolean, id: String
    ) = copy(id = id, xDp = xDp, yDp = yDp, scale = scale, rotation = rotation, opacity = opacity, locked = locked)
}

@Immutable
private data class EmojiStoryItem(
    override val id: String = newId("emo"),
    override val xDp: Float = 0f,
    override val yDp: Float = 0f,
    override val scale: Float = 1f,
    override val rotation: Float = 0f,
    override val opacity: Float = 1f,
    override val locked: Boolean = false,
    val emoji: String
) : StoryItem {
    override fun copyTransform(
        xDp: Float, yDp: Float, scale: Float, rotation: Float, opacity: Float, locked: Boolean, id: String
    ) = copy(id = id, xDp = xDp, yDp = yDp, scale = scale, rotation = rotation, opacity = opacity, locked = locked)
}

@Immutable
private data class PhotoStickerItem(
    override val id: String = newId("stk"),
    override val xDp: Float = 0f,
    override val yDp: Float = 0f,
    override val scale: Float = 1f,
    override val rotation: Float = 0f,
    override val opacity: Float = 1f,
    override val locked: Boolean = false,
    val uriKey: String,
    val shape: PhotoStickerShape = PhotoStickerShape.ROUNDED
) : StoryItem {
    override fun copyTransform(
        xDp: Float, yDp: Float, scale: Float, rotation: Float, opacity: Float, locked: Boolean, id: String
    ) = copy(id = id, xDp = xDp, yDp = yDp, scale = scale, rotation = rotation, opacity = opacity, locked = locked)
}

@Immutable
private data class WidgetStoryItem(
    override val id: String = newId("wdg"),
    override val xDp: Float = 0f,
    override val yDp: Float = 0f,
    override val scale: Float = 1f,
    override val rotation: Float = 0f,
    override val opacity: Float = 1f,
    override val locked: Boolean = false,
    val widgetType: WidgetType,
    val question: String = "",
    val optA: String = "Light HIG",
    val optB: String = "Dark Mode",
    val quizOpts: List<String> = listOf("Cupertino", "Tokyo", "Bengaluru"),
    val correctIndex: Int = 0,
    val prompt: String = "",
    val emoji: String = "🔥",
    val sliderValue: Int = 72,
    val title: String = "LAUNCH DAY",
    val days: String = "03",
    val hours: String = "14",
    val mins: String = "28",
    val handle: String = "@DESIGNER",
    val tag: String = "#DESIGN",
    val linkLabel: String = "apple.com/design",
    val place: String = "BENGALURU, IN",
    val temp: String = "24°C",
    val cond: String = "SUNNY",
    val timeText: String = "12:00 PM",
    val dateText: String = "DEC 02 2026",
    val notifyLabel: String = "Notify me for new drops",
    val addYoursCount: String = "1.4K",
    val musicTitle: String = "",
    val musicArtist: String = "",
    val musicFreq: Double = 261.63
) : StoryItem {
    override fun copyTransform(
        xDp: Float, yDp: Float, scale: Float, rotation: Float, opacity: Float, locked: Boolean, id: String
    ) = copy(id = id, xDp = xDp, yDp = yDp, scale = scale, rotation = rotation, opacity = opacity, locked = locked)
}

@Immutable
private data class StorySlide(
    val id: String = newId("slide"),
    val backdropIndex: Int = 0,
    val customBackdrop: StoryBackdrop? = null,
    val bgBlur: BackgroundBlurState = BackgroundBlurState(),
    val layout: LayoutType = LayoutType.NONE,
    val layoutImages: Map<Int, CollageCellMedia> = emptyMap(),
    val collageGapDp: Float = 4f,
    val collageRadiusDp: Float = 8f,
    val collageBorderMode: CollageBorderMode = CollageBorderMode.BACKDROP,
    val frame: PostFrameType = PostFrameType.NONE,
    val altText: String = "",
    val photo: PhotoState = PhotoState(),
    val filters: FilterState = FilterState(),
    val items: List<StoryItem> = emptyList(),
    val strokes: List<DrawStroke> = emptyList()
)

@Immutable
private data class SlideHistory(
    val stack: List<StorySlide>,
    val index: Int
)

private fun newId(prefix: String): String = "${prefix}_${UUID.randomUUID().toString().take(8)}"

private fun autoPickCollageLayout(count: Int): LayoutType = when {
    count <= 2 -> LayoutType.SPLIT_V
    count == 3 -> LayoutType.GRID_3
    count == 4 -> LayoutType.GRID_4
    count == 5 -> LayoutType.GRID_5
    count == 6 -> LayoutType.GRID_6
    else -> LayoutType.GRID_9
}

private val STORY_BACKDROPS = listOf(
    StoryBackdrop("Obsidian", Color(0xFF1E1E24), Color(0xFF121215), Color(0xFF2C2C2E), false),
    StoryBackdrop("Pure Light", Color(0xFFF9F9FB), Color(0xFFE5E5EA), Color(0xFFF2F2F7), true),
    StoryBackdrop("Cupertino Sky", Color(0xFF007AFF), Color(0xFF5856D6), Color(0xFF007AFF), false),
    StoryBackdrop("Sunset", Color(0xFFFF9500), Color(0xFFFF2D55), Color(0xFFFF5E3A), false),
    StoryBackdrop("Emerald", Color(0xFF34C759), Color(0xFF008060), Color(0xFF34C759), false),
    StoryBackdrop("Midnight Indigo", Color(0xFF0F172A), Color(0xFF1E1B4B), Color(0xFF1E1B4B), false)
)

private val APPLE_SWATCH_COLORS = listOf(
    Color(0xFFFFFFFF), Color(0xFF000000), Color(0xFF007AFF), Color(0xFF34C759), Color(0xFFFF9500),
    Color(0xFFFF3B30), Color(0xFFAF52DE), Color(0xFFFF2D55), Color(0xFF5AC8FA), Color(0xFFFFCC00)
)

private val STICKER_EMOJIS = listOf(
    "✨", "🔥", "❤️", "😂", "🙌", "🥳", "😍", "🤩",
    "💯", "📍", "🎶", "☕️", "🌿", "☀️", "🌙", "⚡️",
    "🥂", "📸", "🫶", "🚀", "🎨", "🌊", "🦋", ""
)

private val BRUSH_EMOJIS = listOf("✨", "❤️", "🔥", "⚡️", "🌸", "⭐️", "🦋", "💎")

private val QUICK_HASHTAGS = listOf("#photography", "#minimal", "#design", "#aesthetic", "#daily", "#creative")

private val FILTER_PRESETS = listOf(
    FilterPreset("Original", 100f, 100f, 100f, 0f, 0f, 0f),
    FilterPreset("Vivid", 104f, 114f, 132f, 0f, 0f, 10f),
    FilterPreset("Warm", 103f, 104f, 112f, 24f, 0f, 12f),
    FilterPreset("Cool", 102f, 108f, 90f, 0f, 0f, 8f),
    FilterPreset("Chrome", 106f, 122f, 118f, 4f, 0f, 18f),
    FilterPreset("Noir", 105f, 130f, 0f, 0f, 100f, 28f),
    FilterPreset("Fade", 109f, 84f, 82f, 12f, 0f, 0f),
    FilterPreset("Dramatic", 94f, 134f, 92f, 6f, 0f, 42f)
)

private val MUSIC_TRACKS = listOf(
    MusicTrack("m1", "Midnight Reflections", "Ambient Studio", "0:15", 261.63),
    MusicTrack("m2", "Golden Hour Drive", "West Coast Keys", "0:15", 329.63),
    MusicTrack("m3", "Rain on Glass", "Lo-Fi Collective", "0:15", 293.66),
    MusicTrack("m4", "Solaris Horizon", "Synthwave Lab", "0:15", 392.00)
)

/* ==============================================================================
   3. CLEAN 3D APPLE-INSPIRED VECTOR ICON SYSTEM (ZERO ICON BACKGROUNDS)
   ============================================================================== */

private enum class Icon3DName {
    IMAGE_PLUS, UNDO, REDO, PIPETTE, SUN, MOON, PLAY, PAUSE, VOLUME_ON, VOLUME_OFF, ARROW_UP_RIGHT,
    PLUS, MINUS, ROTATE_CCW, CLOSE, CHEVRON_DOWN, CHEVRON_LEFT, CHEVRON_RIGHT,
    TYPE, STICKERS, PEN_TOOL, LAYOUT_GRID, SLIDERS_HORIZONTAL, MUSIC, FILE_TEXT,
    ASPECT_RATIO, CHECK_SQUARE, SHUFFLE, ARROW_LEFT_RIGHT, BOOKMARK, MESSAGE_CIRCLE,
    IMAGES, POLL, SLIDER_WIDGET, QUIZ, TIMER, QUESTION, CAMERA, MENTION, HASH, LINK, MAP_PIN, CLOUD_SUN, CLOCK, CALENDAR, BELL,
    LAYOUT_SINGLE, LAYOUT_ROWS2, LAYOUT_COLS2, LAYOUT_GRID3, LAYOUT_GRID3_SIDE, LAYOUT_COLS3,
    LAYOUT_GRID4, LAYOUT_GRID4_HERO, LAYOUT_GRID5, LAYOUT_GRID6, LAYOUT_GRID9,
    CONTRAST, DROPLET, DROPLETS, THERMOMETER, APERTURE, FILM, FRAME,
    EDIT, LAYERS, EYE, LOCK, UNLOCK, COPY, TRASH, FLIP_HORIZONTAL, WAND,
    ALIGN_CENTER, ALIGN_LEFT, ALIGN_RIGHT, HIGHLIGHTER, SPARKLES,
    GLOBE, STAR, DOWNLOAD, SHARE, HEART, SEND, CHECK_CIRCLE, PALETTE, SHAPES, INFO, ALERT
}

@Composable
private fun Icon3D(
    icon: Icon3DName,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    alpha: Float = 1f
) {
    val isDark = LocalHigColors.current.isDark
    val ambientShadow = if (isDark) Color(0x88000000) else Color(0x2E0F172A)
    val softShadow = if (isDark) Color(0x45000000) else Color(0x180F172A)
    val glyphShadow = Color(0x42000000)

    Canvas(
        modifier = modifier
            .size(size)
            .alpha(alpha)
    ) {
        val s = this.size.minDimension / 24f
        fun px(v: Float) = v * s

        val gBlue = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to Color(0xFF93E2FE),
                0.35f to Color(0xFF3B82F6),
                0.82f to Color(0xFF1D4ED8),
                1.00f to Color(0xFF1E40AF)
            ),
            start = Offset(px(2f), px(1f)), end = Offset(px(22f), px(23f))
        )
        val gBlueDeep = Color(0xFF1E3A8A)

        val gAmber = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to Color(0xFFFEF08A),
                0.36f to Color(0xFFFBBF24),
                0.78f to Color(0xFFEA580C),
                1.00f to Color(0xFFC2410C)
            ),
            start = Offset(px(2f), px(1f)), end = Offset(px(22f), px(23f))
        )
        val gAmberDeep = Color(0xFF9A3412)

        val gPurple = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to Color(0xFFF3E8FF),
                0.32f to Color(0xFFC084FC),
                0.76f to Color(0xFF7C3AED),
                1.00f to Color(0xFF5B21B6)
            ),
            start = Offset(px(2f), px(1f)), end = Offset(px(22f), px(23f))
        )
        val gPurpleDeep = Color(0xFF4C1D95)

        val gEmerald = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to Color(0xFFA7F3D0),
                0.36f to Color(0xFF10B981),
                0.82f to Color(0xFF047857),
                1.00f to Color(0xFF065F46)
            ),
            start = Offset(px(2f), px(1f)), end = Offset(px(22f), px(23f))
        )
        val gEmeraldDeep = Color(0xFF064E3B)

        val gIndigo = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to Color(0xFFC7D2FE),
                0.36f to Color(0xFF6366F1),
                0.82f to Color(0xFF4338CA),
                1.00f to Color(0xFF312E81)
            ),
            start = Offset(px(2f), px(1f)), end = Offset(px(22f), px(23f))
        )
        val gIndigoDeep = Color(0xFF312E81)

        val gRose = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to Color(0xFFFECDD3),
                0.34f to Color(0xFFFB7185),
                0.76f to Color(0xFFE11D48),
                1.00f to Color(0xFF9F1239)
            ),
            start = Offset(px(2f), px(1f)), end = Offset(px(22f), px(23f))
        )
        val gRoseDeep = Color(0xFF881337)

        val gCyan = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to Color(0xFFCFFAFE),
                0.35f to Color(0xFF22D3EE),
                0.80f to Color(0xFF0891B2),
                1.00f to Color(0xFF0E7490)
            ),
            start = Offset(px(2f), px(1f)), end = Offset(px(22f), px(23f))
        )
        val gCyanDeep = Color(0xFF155E75)

        val gGold = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to Color(0xFFFEF9C3),
                0.40f to Color(0xFFFACC15),
                0.82f to Color(0xFFD97706),
                1.00f to Color(0xFF92400E)
            ),
            start = Offset(px(2f), px(1f)), end = Offset(px(22f), px(23f))
        )

        val gSilver = if (isDark) {
            Brush.linearGradient(
                colorStops = arrayOf(
                    0.00f to Color(0xFFFFFFFF),
                    0.44f to Color(0xFFDCE3EC),
                    0.85f to Color(0xFF94A3B8),
                    1.00f to Color(0xFF64748B)
                ),
                start = Offset(px(2f), px(1f)), end = Offset(px(22f), px(23f))
            )
        } else {
            Brush.linearGradient(
                colorStops = arrayOf(
                    0.00f to Color(0xFF94A3B8),
                    0.42f to Color(0xFF64748B),
                    0.85f to Color(0xFF334155),
                    1.00f to Color(0xFF1E293B)
                ),
                start = Offset(px(2f), px(1f)), end = Offset(px(22f), px(23f))
            )
        }
        val gSilverDeep = if (isDark) Color(0xFF475569) else Color(0xFF0F172A)

        val gGloss = Brush.verticalGradient(
            colorStops = arrayOf(
                0.00f to Color.White.copy(alpha = 0.68f),
                0.45f to Color.White.copy(alpha = 0.16f),
                1.00f to Color.Transparent
            ),
            startY = px(1.5f), endY = px(13.5f)
        )
        val gBevel = Brush.linearGradient(
            colorStops = arrayOf(
                0.00f to Color.White.copy(alpha = 0.82f),
                0.42f to Color.White.copy(alpha = 0.18f),
                1.00f to Color.Black.copy(alpha = 0.28f)
            ),
            start = Offset(px(2f), px(2f)), end = Offset(px(22f), px(22f))
        )

        fun DrawScope.drawSculptedRect(
            x: Float, y: Float, w: Float, h: Float, r: Float,
            brush: Brush, extrudeColor: Color? = null, gloss: Boolean = true
        ) {
            val tl = Offset(px(x), px(y))
            val sz = Size(px(w), px(h))
            val cr = CornerRadius(px(r), px(r))
            drawRoundRect(softShadow, Offset(px(x), px(y + 1.9f)), sz, cr)
            drawRoundRect(ambientShadow, Offset(px(x), px(y + 1.15f)), sz, cr)
            if (extrudeColor != null) {
                drawRoundRect(extrudeColor, Offset(px(x), px(y + 0.72f)), sz, cr)
            }
            drawRoundRect(brush, tl, sz, cr)
            if (gloss) {
                val clipP = Path().apply {
                    addRoundRect(androidx.compose.ui.geometry.RoundRect(px(x), px(y), px(x + w), px(y + h), cr))
                }
                clipPath(clipP) {
                    drawOval(
                        brush = gGloss,
                        topLeft = Offset(px(x - w * 0.12f), px(y - h * 0.22f)),
                        size = Size(px(w * 1.24f), px(h * 0.74f))
                    )
                }
            }
            drawRoundRect(gBevel, tl, sz, cr, style = Stroke(width = px(0.7f)))
        }

        fun DrawScope.drawSculptedOrb(
            cx: Float, cy: Float, r: Float,
            brush: Brush, extrudeColor: Color? = null
        ) {
            val center = Offset(px(cx), px(cy))
            drawCircle(softShadow, px(r * 1.02f), Offset(px(cx), px(cy + 1.85f)))
            drawCircle(ambientShadow, px(r), Offset(px(cx), px(cy + 1.1f)))
            if (extrudeColor != null) {
                drawCircle(extrudeColor, px(r), Offset(px(cx), px(cy + 0.65f)))
            }
            drawCircle(brush, px(r), center)
            rotate(-22f, Offset(px(cx - r * 0.2f), px(cy - r * 0.36f))) {
                drawOval(
                    brush = gGloss,
                    topLeft = Offset(px(cx - r * 0.68f), px(cy - r * 0.84f)),
                    size = Size(px(r * 1.22f), px(r * 0.66f))
                )
            }
            drawCircle(gBevel, px(r), center, style = Stroke(width = px(0.7f)))
        }

        fun DrawScope.drawSculptedPath(
            path: Path, brush: Brush, extrudeColor: Color? = null, gloss: Boolean = true
        ) {
            translate(0f, px(1.7f)) { drawPath(path, color = softShadow) }
            translate(0f, px(1.05f)) { drawPath(path, color = ambientShadow) }
            if (extrudeColor != null) {
                translate(0f, px(0.65f)) { drawPath(path, color = extrudeColor) }
            }
            drawPath(path, brush = brush)
            if (gloss) {
                clipPath(path) {
                    drawOval(brush = gGloss, topLeft = Offset(px(1f), px(0.5f)), size = Size(px(22f), px(12.5f)))
                }
            }
            drawPath(path, brush = gBevel, style = Stroke(width = px(0.65f), join = StrokeJoin.Round))
        }

        fun DrawScope.drawEmbossedLine(start: Offset, end: Offset, strokeWidth: Float, color: Color = Color.White) {
            drawLine(glyphShadow, start + Offset(0f, px(0.7f)), end + Offset(0f, px(0.7f)), strokeWidth, StrokeCap.Round)
            drawLine(color, start, end, strokeWidth, StrokeCap.Round)
        }

        when (icon) {
            Icon3DName.IMAGE_PLUS, Icon3DName.IMAGES -> {
                if (icon == Icon3DName.IMAGES) {
                    rotate(7f, Offset(px(13.5f), px(9.5f))) {
                        drawSculptedRect(5.6f, 2.6f, 15.2f, 13.0f, 3.6f, gIndigo, gIndigoDeep, gloss = false)
                    }
                }
                val topY = if (icon == Icon3DName.IMAGES) 5.5f else 3.6f
                val h = if (icon == Icon3DName.IMAGES) 14.2f else 15.4f
                drawSculptedRect(2.2f, topY, 16.8f, h, 4.2f, gBlue, gBlueDeep)
                drawCircle(Color(0x55FEF08A), px(2.5f), Offset(px(7.4f), px(topY + 4.2f)))
                drawCircle(gGold, px(1.65f), Offset(px(7.4f), px(topY + 4.2f)))
                val frontMtn = Path().apply {
                    moveTo(px(3.5f), px(topY + h - 1.6f))
                    lineTo(px(8.0f), px(topY + h - 6.9f))
                    lineTo(px(11.3f), px(topY + h - 3.6f))
                    lineTo(px(13.4f), px(topY + h - 5.5f))
                    lineTo(px(16.8f), px(topY + h - 0.9f))
                    lineTo(px(4.9f), px(topY + h - 0.9f))
                    close()
                }
                drawPath(frontMtn, color = Color.White.copy(alpha = 0.95f))
                if (icon == Icon3DName.IMAGE_PLUS) {
                    drawSculptedOrb(18.0f, 17.8f, 4.4f, gEmerald, gEmeraldDeep)
                    drawEmbossedLine(Offset(px(18.0f), px(15.7f)), Offset(px(18.0f), px(19.9f)), px(1.85f))
                    drawEmbossedLine(Offset(px(15.9f), px(17.8f)), Offset(px(20.1f), px(17.8f)), px(1.85f))
                }
            }

            Icon3DName.UNDO, Icon3DName.REDO -> {
                val flip = icon == Icon3DName.REDO
                val mx = { x: Float -> if (flip) px(24f - x) else px(x) }
                val ribbon = Path().apply {
                    moveTo(mx(9.4f), px(5.2f))
                    cubicTo(mx(9.4f), px(4.3f), mx(8.3f), px(3.9f), mx(7.6f), px(4.5f))
                    lineTo(mx(3.2f), px(8.6f))
                    cubicTo(mx(2.7f), px(9.05f), mx(2.7f), px(9.85f), mx(3.2f), px(10.3f))
                    lineTo(mx(7.6f), px(14.4f))
                    cubicTo(mx(8.3f), px(15.0f), mx(9.4f), px(14.6f), mx(9.4f), px(13.7f))
                    lineTo(mx(9.4f), px(11.3f))
                    lineTo(mx(14.0f), px(11.3f))
                    cubicTo(mx(16.5f), px(11.3f), mx(18.2f), px(12.9f), mx(18.2f), px(15.1f))
                    cubicTo(mx(18.2f), px(16.9f), mx(17.0f), px(18.2f), mx(15.1f), px(18.7f))
                    cubicTo(mx(14.5f), px(18.9f), mx(14.7f), px(19.7f), mx(15.4f), px(19.65f))
                    cubicTo(mx(18.9f), px(19.3f), mx(21.2f), px(16.9f), mx(21.2f), px(13.7f))
                    cubicTo(mx(21.2f), px(9.9f), mx(18.1f), px(7.5f), mx(14.0f), px(7.5f))
                    lineTo(mx(9.4f), px(7.5f))
                    close()
                }
                drawSculptedPath(ribbon, gSilver, gSilverDeep)
            }

            Icon3DName.PIPETTE -> {
                rotate(45f, Offset(px(12f), px(12f))) {
                    drawSculptedRect(9.0f, 1.8f, 6.0f, 6.4f, 3.0f, gPurple, gPurpleDeep)
                    drawSculptedRect(7.0f, 7.3f, 10.0f, 2.5f, 1.25f, gSilver, gSilverDeep, gloss = false)
                    val tube = Path().apply {
                        addRoundRect(androidx.compose.ui.geometry.RoundRect(px(9.6f), px(9.6f), px(14.4f), px(20.6f), CornerRadius(px(2.4f))))
                    }
                    drawSculptedPath(tube, gSilver, gSilverDeep, gloss = false)
                    drawRoundRect(gCyan, Offset(px(10.1f), px(13.8f)), Size(px(3.8f), px(6.4f)), CornerRadius(px(1.8f)))
                }
            }

            Icon3DName.SUN -> {
                for (i in 0 until 8) {
                    rotate(i * 45f, Offset(px(12f), px(12f))) {
                        drawRoundRect(gGold, Offset(px(10.9f), px(1.6f)), Size(px(2.2f), px(3.4f)), CornerRadius(px(1.1f)))
                    }
                }
                drawSculptedOrb(12f, 12f, 5.4f, gAmber, gAmberDeep)
            }

            Icon3DName.MOON -> {
                val base = Path().apply { addOval(Rect(px(3.2f), px(3.2f), px(20.8f), px(20.8f))) }
                val cutout = Path().apply { addOval(Rect(px(8.4f), px(1.0f), px(24.0f), px(16.6f))) }
                drawSculptedPath(Path.combine(PathOperation.Difference, base, cutout), gIndigo, gIndigoDeep)
            }

            Icon3DName.PLAY -> {
                val prism = Path().apply {
                    moveTo(px(6.8f), px(4.2f))
                    cubicTo(px(5.3f), px(3.35f), px(3.6f), px(4.45f), px(3.6f), px(6.15f))
                    lineTo(px(3.6f), px(17.85f))
                    cubicTo(px(3.6f), px(19.55f), px(5.3f), px(20.65f), px(6.8f), px(19.8f))
                    lineTo(px(18.6f), px(13.9f))
                    cubicTo(px(20.1f), px(13.15f), px(20.1f), px(10.85f), px(18.6f), px(10.1f))
                    close()
                }
                drawSculptedPath(prism, gEmerald, gEmeraldDeep)
            }

            Icon3DName.PAUSE -> {
                drawSculptedRect(6.2f, 4.4f, 4.1f, 15.2f, 1.7f, gSilver, gSilverDeep)
                drawSculptedRect(13.7f, 4.4f, 4.1f, 15.2f, 1.7f, gSilver, gSilverDeep)
            }

            Icon3DName.VOLUME_ON, Icon3DName.VOLUME_OFF -> {
                val spk = Path().apply {
                    moveTo(px(3.2f), px(9.2f)); lineTo(px(6.8f), px(9.2f)); lineTo(px(11.4f), px(5.0f))
                    lineTo(px(11.4f), px(19.0f)); lineTo(px(6.8f), px(14.8f)); lineTo(px(3.2f), px(14.8f)); close()
                }
                drawSculptedPath(spk, gSilver, gSilverDeep, gloss = false)
                if (icon == Icon3DName.VOLUME_ON) {
                    drawArc(gCyan, -42f, 84f, false, Offset(px(12.2f), px(8.2f)), Size(px(5.2f), px(7.6f)), style = Stroke(px(2.0f), cap = StrokeCap.Round))
                    drawArc(gCyan, -48f, 96f, false, Offset(px(12.4f), px(5.5f)), Size(px(8.4f), px(13.0f)), style = Stroke(px(2.0f), cap = StrokeCap.Round))
                } else {
                    drawLine(gRose, Offset(px(15.6f), px(9.4f)), Offset(px(20.6f), px(14.6f)), px(2.1f), StrokeCap.Round)
                    drawLine(gRose, Offset(px(20.6f), px(9.4f)), Offset(px(15.6f), px(14.6f)), px(2.1f), StrokeCap.Round)
                }
            }

            Icon3DName.ARROW_UP_RIGHT -> {
                val arrow = Path().apply { moveTo(px(7.4f), px(6.2f)); lineTo(px(17.8f), px(6.2f)); lineTo(px(17.8f), px(16.6f)) }
                drawPath(arrow, gBlue, style = Stroke(px(2.7f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawLine(gBlue, Offset(px(6.4f), px(17.6f)), Offset(px(17.2f), px(6.8f)), px(2.7f), StrokeCap.Round)
            }

            Icon3DName.PLUS -> {
                val merged = Path.combine(
                    PathOperation.Union,
                    Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(px(10.3f), px(3.8f), px(13.7f), px(20.2f), CornerRadius(px(1.7f)))) },
                    Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(px(3.8f), px(10.3f), px(20.2f), px(13.7f), CornerRadius(px(1.7f)))) }
                )
                drawSculptedPath(merged, gBlue, gBlueDeep)
            }

            Icon3DName.MINUS -> drawSculptedRect(4.0f, 10.2f, 16.0f, 3.6f, 1.8f, gSilver, gSilverDeep)

            Icon3DName.ROTATE_CCW -> {
                drawArc(gSilver, -140f, 290f, false, Offset(px(4.2f), px(4.2f)), Size(px(15.6f), px(15.6f)), style = Stroke(px(2.4f), cap = StrokeCap.Round))
                val head = Path().apply { moveTo(px(4.0f), px(3.4f)); lineTo(px(4.0f), px(8.8f)); lineTo(px(9.4f), px(8.8f)); close() }
                drawSculptedPath(head, gSilver, gSilverDeep, gloss = false)
            }

            Icon3DName.CLOSE -> {
                drawLine(gSilver, Offset(px(6.0f), px(6.0f)), Offset(px(18.0f), px(18.0f)), px(2.6f), StrokeCap.Round)
                drawLine(gSilver, Offset(px(18.0f), px(6.0f)), Offset(px(6.0f), px(18.0f)), px(2.6f), StrokeCap.Round)
            }

            Icon3DName.CHEVRON_DOWN -> {
                val p = Path().apply { moveTo(px(5.8f), px(9.0f)); lineTo(px(12f), px(15.2f)); lineTo(px(18.2f), px(9.0f)) }
                drawPath(p, gSilver, style = Stroke(px(2.6f), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }

            Icon3DName.CHEVRON_LEFT -> {
                val p = Path().apply { moveTo(px(14.8f), px(6.0f)); lineTo(px(8.8f), px(12f)); lineTo(px(14.8f), px(18.0f)) }
                drawPath(p, Color.White, style = Stroke(px(2.5f), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }

            Icon3DName.CHEVRON_RIGHT -> {
                val p = Path().apply { moveTo(px(9.2f), px(6.0f)); lineTo(px(15.2f), px(12f)); lineTo(px(9.2f), px(18.0f)) }
                drawPath(p, Color.White, style = Stroke(px(2.5f), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }

            Icon3DName.TYPE -> {
                drawSculptedRect(2.8f, 3.0f, 18.4f, 17.2f, 4.8f, gBlue, gBlueDeep)
                drawEmbossedLine(Offset(px(7.4f), px(8.0f)), Offset(px(16.6f), px(8.0f)), px(2.3f))
                drawEmbossedLine(Offset(px(12.0f), px(8.0f)), Offset(px(12.0f), px(16.0f)), px(2.3f))
                drawEmbossedLine(Offset(px(9.8f), px(16.0f)), Offset(px(14.2f), px(16.0f)), px(2.2f))
            }

            Icon3DName.FILE_TEXT -> {
                drawSculptedRect(4.0f, 2.8f, 16.0f, 18.4f, 3.8f, gIndigo, gIndigoDeep)
                drawEmbossedLine(Offset(px(8.0f), px(9.2f)), Offset(px(16.0f), px(9.2f)), px(1.9f))
                drawEmbossedLine(Offset(px(8.0f), px(12.8f)), Offset(px(16.0f), px(12.8f)), px(1.9f))
                drawEmbossedLine(Offset(px(8.0f), px(16.4f)), Offset(px(13.0f), px(16.4f)), px(1.9f))
            }

            Icon3DName.ASPECT_RATIO -> {
                drawRoundRect(gBlue, Offset(px(2.8f), px(4.8f)), Size(px(18.4f), px(14.4f)), CornerRadius(px(3.4f)), style = Stroke(px(2.2f)))
                val tl = Path().apply { moveTo(px(6.4f), px(10.6f)); lineTo(px(6.4f), px(8.2f)); lineTo(px(8.8f), px(8.2f)) }
                val br = Path().apply { moveTo(px(17.6f), px(13.4f)); lineTo(px(17.6f), px(15.8f)); lineTo(px(15.2f), px(15.8f)) }
                drawPath(tl, gCyan, style = Stroke(px(2.0f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(br, gCyan, style = Stroke(px(2.0f), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }

            Icon3DName.CHECK_SQUARE -> {
                drawSculptedRect(3.0f, 3.0f, 18.0f, 18.0f, 4.5f, gBlue, gBlueDeep)
                val chk = Path().apply { moveTo(px(7.6f), px(12.2f)); lineTo(px(10.6f), px(15.2f)); lineTo(px(16.6f), px(9.0f)) }
                drawPath(chk, Color.White, style = Stroke(px(2.2f), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }

            Icon3DName.SHUFFLE -> {
                drawLine(gBlue, Offset(px(4f), px(6f)), Offset(px(19.5f), px(19.5f)), px(2.1f), StrokeCap.Round)
                drawLine(gCyan, Offset(px(4f), px(18f)), Offset(px(9.5f), px(12.5f)), px(2.1f), StrokeCap.Round)
                drawLine(gBlue, Offset(px(14.5f), px(7.5f)), Offset(px(19.5f), px(4.5f)), px(2.1f), StrokeCap.Round)
                val topArr = Path().apply { moveTo(px(16f), px(4f)); lineTo(px(20f), px(4f)); lineTo(px(20f), px(8f)) }
                val botArr = Path().apply { moveTo(px(16f), px(20f)); lineTo(px(20f), px(20f)); lineTo(px(20f), px(16f)) }
                drawPath(topArr, gBlue, style = Stroke(px(2.1f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(botArr, gBlue, style = Stroke(px(2.1f), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }

            Icon3DName.ARROW_LEFT_RIGHT -> {
                drawLine(gCyan, Offset(px(4f), px(9f)), Offset(px(20f), px(9f)), px(2.0f), StrokeCap.Round)
                drawLine(gBlue, Offset(px(20f), px(15f)), Offset(px(4f), px(15f)), px(2.0f), StrokeCap.Round)
                val l = Path().apply { moveTo(px(8f), px(5f)); lineTo(px(4f), px(9f)); lineTo(px(8f), px(13f)) }
                val r = Path().apply { moveTo(px(16f), px(11f)); lineTo(px(20f), px(15f)); lineTo(px(16f), px(19f)) }
                drawPath(l, gCyan, style = Stroke(px(2.0f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(r, gBlue, style = Stroke(px(2.0f), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }

            Icon3DName.BOOKMARK -> {
                val p = Path().apply {
                    moveTo(px(6.2f), px(4.2f))
                    cubicTo(px(6.2f), px(3.32f), px(6.92f), px(2.6f), px(7.8f), px(2.6f))
                    lineTo(px(16.2f), px(2.6f))
                    cubicTo(px(17.08f), px(2.6f), px(17.8f), px(3.32f), px(17.8f), px(4.2f))
                    lineTo(px(17.8f), px(20.5f)); lineTo(px(12f), px(16.6f)); lineTo(px(6.2f), px(20.5f)); close()
                }
                drawSculptedPath(p, gSilver, gSilverDeep)
            }

            Icon3DName.MESSAGE_CIRCLE -> {
                val p = Path().apply {
                    moveTo(px(12f), px(3.2f))
                    cubicTo(px(7.05f), px(3.2f), px(3f), px(6.85f), px(3f), px(11.4f))
                    cubicTo(px(3f), px(13.75f), px(4.08f), px(15.85f), px(5.82f), px(17.35f))
                    lineTo(px(4.8f), px(20.6f)); lineTo(px(8.45f), px(18.95f))
                    cubicTo(px(9.55f), px(19.35f), px(10.75f), px(19.58f), px(12f), px(19.58f))
                    cubicTo(px(16.95f), px(19.58f), px(21f), px(15.93f), px(21f), px(11.4f))
                    cubicTo(px(21f), px(6.85f), px(16.95f), px(3.2f), px(12f), px(3.2f)); close()
                }
                drawSculptedPath(p, gSilver, gSilverDeep)
            }

            Icon3DName.STICKERS -> {
                val stickerBody = Path().apply {
                    moveTo(px(12f), px(2.4f))
                    cubicTo(px(6.7f), px(2.4f), px(2.4f), px(6.7f), px(2.4f), px(12f))
                    cubicTo(px(2.4f), px(17.3f), px(6.7f), px(21.6f), px(12f), px(21.6f))
                    cubicTo(px(13.5f), px(21.6f), px(14.9f), px(21.2f), px(16.1f), px(20.5f))
                    lineTo(px(20.5f), px(16.1f))
                    cubicTo(px(21.2f), px(14.9f), px(21.6f), px(13.5f), px(21.6f), px(12f))
                    cubicTo(px(21.6f), px(6.7f), px(17.3f), px(2.4f), px(12f), px(2.4f))
                    close()
                }
                drawSculptedPath(stickerBody, gAmber, gAmberDeep)
                drawCircle(Color(0xFF78240E), px(1.3f), Offset(px(8.8f), px(10.2f)))
                drawCircle(Color(0xFF78240E), px(1.3f), Offset(px(15.2f), px(10.2f)))
                drawArc(Color(0xFF78240E), 22f, 136f, false, Offset(px(8.3f), px(11.4f)), Size(px(7.4f), px(4.8f)), style = Stroke(px(1.85f), cap = StrokeCap.Round))
                val peelFlap = Path().apply {
                    moveTo(px(15.9f), px(20.5f)); lineTo(px(15.9f), px(17.4f))
                    cubicTo(px(15.9f), px(16.5f), px(16.5f), px(15.9f), px(17.4f), px(15.9f))
                    lineTo(px(20.5f), px(15.9f)); close()
                }
                drawPath(peelFlap, color = Color(0xFFFEF08A))
            }

            Icon3DName.PEN_TOOL -> {
                rotate(45f, Offset(px(12f), px(12f))) {
                    drawSculptedRect(9.1f, 1.8f, 5.8f, 4.0f, 2.0f, gRose, gRoseDeep, gloss = false)
                    drawSculptedRect(9.0f, 5.2f, 6.0f, 1.6f, 0.7f, gSilver, gSilverDeep, gloss = false)
                    drawSculptedRect(9.1f, 6.6f, 5.8f, 10.6f, 1.2f, gPurple, gPurpleDeep)
                    val tip = Path().apply { moveTo(px(9.1f), px(17.1f)); lineTo(px(14.9f), px(17.1f)); lineTo(px(12.0f), px(22.5f)); close() }
                    drawSculptedPath(tip, gSilver, gSilverDeep, gloss = false)
                }
            }

            Icon3DName.LAYOUT_GRID -> {
                drawSculptedRect(2.6f, 2.8f, 8.4f, 10.6f, 2.8f, gEmerald, gEmeraldDeep)
                drawSculptedRect(13.0f, 2.8f, 8.4f, 6.8f, 2.8f, gCyan, gCyanDeep)
                drawSculptedRect(13.0f, 11.4f, 8.4f, 9.6f, 2.8f, gEmerald, gEmeraldDeep, gloss = false)
                drawSculptedRect(2.6f, 15.2f, 8.4f, 5.8f, 2.8f, gCyan, gCyanDeep, gloss = false)
            }

            Icon3DName.SLIDERS_HORIZONTAL -> {
                val ys = listOf(6.4f, 12.0f, 17.6f)
                val knobs = listOf(15.2f, 8.8f, 16.4f)
                val brushes = listOf(gCyan, gBlue, gIndigo)
                val deeps = listOf(gCyanDeep, gBlueDeep, gIndigoDeep)
                ys.forEachIndexed { idx, y ->
                    drawRoundRect(
                        if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.12f),
                        Offset(px(2.8f), px(y - 1.3f)), Size(px(18.4f), px(2.6f)), CornerRadius(px(1.3f))
                    )
                    drawRoundRect(brushes[idx], Offset(px(2.8f), px(y - 1.3f)), Size(px(knobs[idx] - 2.8f), px(2.6f)), CornerRadius(px(1.3f)))
                    drawSculptedOrb(knobs[idx], y, 2.75f, Brush.linearGradient(listOf(Color.White, Color(0xFFE2E8F0), Color(0xFF94A3B8))), deeps[idx])
                }
            }

            Icon3DName.MUSIC -> {
                drawLine(gRose, Offset(px(9.4f), px(17.0f)), Offset(px(9.4f), px(5.8f)), px(2.5f), StrokeCap.Round)
                drawLine(gRose, Offset(px(19.8f), px(14.8f)), Offset(px(19.8f), px(4.0f)), px(2.5f), StrokeCap.Round)
                val beam = Path().apply {
                    moveTo(px(8.5f), px(5.4f)); lineTo(px(21.1f), px(3.0f)); lineTo(px(21.1f), px(6.1f)); lineTo(px(8.5f), px(8.6f)); close()
                }
                drawSculptedPath(beam, gRose, gRoseDeep)
                rotate(-16f, Offset(px(6.8f), px(17.4f))) { drawOval(gRose, Offset(px(3.2f), px(14.7f)), Size(px(7.2f), px(5.4f))) }
                rotate(-16f, Offset(px(17.2f), px(15.2f))) { drawOval(gRose, Offset(px(13.6f), px(12.5f)), Size(px(7.2f), px(5.4f))) }
            }

            Icon3DName.POLL -> {
                drawSculptedRect(2.8f, 10.6f, 4.9f, 10.4f, 2.0f, gCyan, gCyanDeep)
                drawSculptedRect(9.55f, 3.6f, 4.9f, 17.4f, 2.0f, gBlue, gBlueDeep)
                drawSculptedRect(16.3f, 7.6f, 4.9f, 13.4f, 2.0f, gIndigo, gIndigoDeep)
            }

            Icon3DName.SLIDER_WIDGET -> {
                drawRoundRect(if (isDark) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.12f), Offset(px(2.4f), px(10.0f)), Size(px(19.2f), px(4.0f)), CornerRadius(px(2.0f)))
                drawRoundRect(gAmber, Offset(px(2.4f), px(10.0f)), Size(px(12.8f), px(4.0f)), CornerRadius(px(2.0f)))
                drawSculptedOrb(15.2f, 12.0f, 4.4f, gRose, gRoseDeep)
            }

            Icon3DName.QUIZ -> {
                drawSculptedRect(2.8f, 2.8f, 18.4f, 18.4f, 4.8f, gPurple, gPurpleDeep)
                val chk = Path().apply { moveTo(px(6.6f), px(9.2f)); lineTo(px(8.2f), px(10.8f)); lineTo(px(11.2f), px(7.6f)) }
                drawPath(chk, Color(0xFF6EE7B7), style = Stroke(px(2.1f), cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawEmbossedLine(Offset(px(13.0f), px(9.2f)), Offset(px(17.4f), px(9.2f)), px(2.0f))
                drawCircle(Color.White.copy(alpha = 0.88f), px(1.45f), Offset(px(8.6f), px(15.0f)))
                drawEmbossedLine(Offset(px(13.0f), px(15.0f)), Offset(px(17.4f), px(15.0f)), px(2.0f), Color.White.copy(alpha = 0.88f))
            }

            Icon3DName.TIMER -> {
                drawSculptedRect(9.2f, 1.8f, 5.6f, 2.4f, 1.2f, gSilver, gSilverDeep, gloss = false)
                drawSculptedOrb(12.0f, 13.4f, 8.2f, gRose, gRoseDeep)
                drawEmbossedLine(Offset(px(12.0f), px(13.4f)), Offset(px(12.0f), px(9.2f)), px(2.05f))
                drawEmbossedLine(Offset(px(12.0f), px(13.4f)), Offset(px(15.2f), px(15.2f)), px(2.05f))
            }

            Icon3DName.QUESTION -> {
                val bubble = Path().apply {
                    moveTo(px(12f), px(2.6f))
                    cubicTo(px(6.6f), px(2.6f), px(2.3f), px(6.5f), px(2.3f), px(11.4f))
                    cubicTo(px(2.3f), px(14.0f), px(3.5f), px(16.3f), px(5.4f), px(17.9f))
                    lineTo(px(4.3f), px(21.2f)); lineTo(px(8.9f), px(19.95f))
                    cubicTo(px(9.9f), px(20.15f), px(10.9f), px(20.25f), px(12f), px(20.25f))
                    cubicTo(px(17.4f), px(20.25f), px(21.7f), px(16.35f), px(21.7f), px(11.4f))
                    cubicTo(px(21.7f), px(6.5f), px(17.4f), px(2.6f), px(12f), px(2.6f)); close()
                }
                drawSculptedPath(bubble, gAmber, gAmberDeep)
                drawArc(Color.White, 195f, 235f, false, Offset(px(9.4f), px(6.9f)), Size(px(5.2f), px(4.6f)), style = Stroke(px(2.1f), cap = StrokeCap.Round))
                drawCircle(Color.White, px(1.3f), Offset(px(12f), px(15.5f)))
            }

            Icon3DName.CAMERA -> {
                drawSculptedRect(2.6f, 6.8f, 18.8f, 13.2f, 3.6f, gIndigo, gIndigoDeep)
                drawSculptedRect(8.2f, 4.0f, 7.6f, 3.6f, 1.4f, gIndigo, gIndigoDeep, gloss = false)
                drawCircle(gCyan, px(3.9f), Offset(px(12f), px(13.4f)))
                drawCircle(Color.White, px(3.9f), Offset(px(12f), px(13.4f)), style = Stroke(px(1.3f)))
                drawCircle(gAmber, px(1.0f), Offset(px(17.8f), px(9.8f)))
            }

            Icon3DName.MENTION -> {
                drawSculptedOrb(12f, 12f, 9.4f, gBlue, gBlueDeep)
                drawCircle(Color.White, px(3.0f), Offset(px(12f), px(12f)), style = Stroke(px(2.0f)))
                drawArc(Color.White, 38f, 298f, false, Offset(px(5.8f), px(5.8f)), Size(px(12.4f), px(12.4f)), style = Stroke(px(1.85f), cap = StrokeCap.Round))
            }

            Icon3DName.HASH -> {
                drawLine(gPurple, Offset(px(9.6f), px(4.2f)), Offset(px(7.2f), px(19.8f)), px(2.6f), StrokeCap.Round)
                drawLine(gPurple, Offset(px(16.8f), px(4.2f)), Offset(px(14.4f), px(19.8f)), px(2.6f), StrokeCap.Round)
                drawLine(gBlue, Offset(px(4.2f), px(9.2f)), Offset(px(19.8f), px(9.2f)), px(2.6f), StrokeCap.Round)
                drawLine(gBlue, Offset(px(3.6f), px(14.8f)), Offset(px(19.2f), px(14.8f)), px(2.6f), StrokeCap.Round)
            }

            Icon3DName.LINK -> {
                drawRoundRect(gEmerald, Offset(px(2.4f), px(7.4f)), Size(px(11.4f), px(9.2f)), CornerRadius(px(4.6f)), style = Stroke(px(2.7f)))
                drawRoundRect(gCyan, Offset(px(10.2f), px(7.4f)), Size(px(11.4f), px(9.2f)), CornerRadius(px(4.6f)), style = Stroke(px(2.7f)))
                drawSculptedRect(7.6f, 10.6f, 8.8f, 2.8f, 1.4f, gSilver, gSilverDeep, gloss = false)
            }

            Icon3DName.MAP_PIN -> {
                val pin = Path().apply {
                    moveTo(px(12f), px(21.4f))
                    cubicTo(px(12f), px(21.4f), px(4.0f), px(15.0f), px(4.0f), px(10.0f))
                    cubicTo(px(4.0f), px(5.6f), px(7.6f), px(2.2f), px(12f), px(2.2f))
                    cubicTo(px(16.4f), px(2.2f), px(20.0f), px(5.6f), px(20.0f), px(10.0f))
                    cubicTo(px(20.0f), px(15.0f), px(12f), px(21.4f), px(12f), px(21.4f)); close()
                }
                drawSculptedPath(pin, gRose, gRoseDeep)
                drawCircle(Color.White, px(3.15f), Offset(px(12f), px(10.0f)))
            }

            Icon3DName.CLOUD_SUN -> {
                drawSculptedOrb(15.8f, 8.4f, 4.2f, gAmber, gAmberDeep)
                drawSculptedRect(3.2f, 12.0f, 17.6f, 7.6f, 3.8f, gSilver, gSilverDeep)
                drawSculptedOrb(10.8f, 12.2f, 4.6f, gSilver, gSilverDeep)
            }

            Icon3DName.CLOCK -> {
                drawSculptedOrb(12f, 12f, 9.4f, gEmerald, gEmeraldDeep)
                drawEmbossedLine(Offset(px(12f), px(7.2f)), Offset(px(12f), px(12.2f)), px(2.15f))
                drawEmbossedLine(Offset(px(12f), px(12.2f)), Offset(px(15.6f), px(14.3f)), px(2.15f))
            }

            Icon3DName.CALENDAR -> {
                drawSculptedRect(3.0f, 4.8f, 18.0f, 16.4f, 4.0f, gSilver, gSilverDeep, gloss = false)
                drawRoundRect(gRose, Offset(px(3.0f), px(4.8f)), Size(px(18.0f), px(5.4f)), CornerRadius(px(4.0f)))
                drawCircle(gBlue, px(1.4f), Offset(px(8.5f), px(14.4f)))
                drawCircle(gBlue, px(1.4f), Offset(px(12.0f), px(14.4f)))
                drawCircle(gBlue, px(1.4f), Offset(px(15.5f), px(14.4f)))
                drawCircle(gIndigo, px(1.4f), Offset(px(8.5f), px(17.8f)))
                drawCircle(gIndigo, px(1.4f), Offset(px(12.0f), px(17.8f)))
            }

            Icon3DName.BELL -> {
                val bell = Path().apply {
                    moveTo(px(12f), px(2.8f))
                    cubicTo(px(8.6f), px(2.8f), px(6f), px(5.5f), px(6f), px(9f))
                    lineTo(px(6f), px(13.4f)); lineTo(px(4.2f), px(16.6f)); lineTo(px(19.8f), px(16.6f))
                    lineTo(px(18f), px(13.4f)); lineTo(px(18f), px(9f))
                    cubicTo(px(18f), px(5.5f), px(15.4f), px(2.8f), px(12f), px(2.8f)); close()
                }
                drawSculptedPath(bell, gAmber, gAmberDeep)
                drawArc(gGold, 20f, 140f, false, Offset(px(9.4f), px(16.8f)), Size(px(5.2f), px(4.0f)), style = Stroke(px(2.1f), cap = StrokeCap.Round))
            }

            Icon3DName.LAYOUT_SINGLE -> drawSculptedRect(3.0f, 3.0f, 18.0f, 18.0f, 4.4f, gBlue, gBlueDeep)
            Icon3DName.LAYOUT_ROWS2 -> {
                drawSculptedRect(3.0f, 2.8f, 18.0f, 8.1f, 2.8f, gBlue, gBlueDeep)
                drawSculptedRect(3.0f, 13.1f, 18.0f, 8.1f, 2.8f, gIndigo, gIndigoDeep, gloss = false)
            }
            Icon3DName.LAYOUT_COLS2 -> {
                drawSculptedRect(2.8f, 3.0f, 8.1f, 18.0f, 2.8f, gBlue, gBlueDeep)
                drawSculptedRect(13.1f, 3.0f, 8.1f, 18.0f, 2.8f, gIndigo, gIndigoDeep, gloss = false)
            }
            Icon3DName.LAYOUT_GRID3 -> {
                drawSculptedRect(3.0f, 2.8f, 18.0f, 8.1f, 2.8f, gBlue, gBlueDeep)
                drawSculptedRect(3.0f, 13.1f, 8.0f, 8.1f, 2.6f, gIndigo, gIndigoDeep, gloss = false)
                drawSculptedRect(13.0f, 13.1f, 8.0f, 8.1f, 2.6f, gCyan, gCyanDeep, gloss = false)
            }
            Icon3DName.LAYOUT_GRID3_SIDE -> {
                drawSculptedRect(3.0f, 3.0f, 8.0f, 18.0f, 2.4f, gBlue, gBlueDeep)
                drawSculptedRect(13.0f, 3.0f, 8.0f, 8.0f, 2.2f, gCyan, gCyanDeep, gloss = false)
                drawSculptedRect(13.0f, 13.0f, 8.0f, 8.0f, 2.2f, gIndigo, gIndigoDeep, gloss = false)
            }
            Icon3DName.LAYOUT_COLS3 -> {
                drawSculptedRect(2.6f, 3.2f, 5.0f, 17.6f, 2.0f, gBlue, gBlueDeep)
                drawSculptedRect(9.5f, 3.2f, 5.0f, 17.6f, 2.0f, gCyan, gCyanDeep, gloss = false)
                drawSculptedRect(16.4f, 3.2f, 5.0f, 17.6f, 2.0f, gIndigo, gIndigoDeep, gloss = false)
            }
            Icon3DName.LAYOUT_GRID4 -> {
                drawSculptedRect(2.8f, 2.8f, 8.1f, 8.1f, 2.6f, gBlue, gBlueDeep)
                drawSculptedRect(13.1f, 2.8f, 8.1f, 8.1f, 2.6f, gCyan, gCyanDeep)
                drawSculptedRect(2.8f, 13.1f, 8.1f, 8.1f, 2.6f, gIndigo, gIndigoDeep, gloss = false)
                drawSculptedRect(13.1f, 13.1f, 8.1f, 8.1f, 2.6f, gBlue, gBlueDeep, gloss = false)
            }
            Icon3DName.LAYOUT_GRID4_HERO -> {
                drawSculptedRect(2.8f, 3.0f, 18.4f, 9.0f, 2.4f, gBlue, gBlueDeep)
                drawSculptedRect(2.8f, 14.0f, 4.8f, 7.0f, 1.6f, gCyan, gCyanDeep, gloss = false)
                drawSculptedRect(9.6f, 14.0f, 4.8f, 7.0f, 1.6f, gIndigo, gIndigoDeep, gloss = false)
                drawSculptedRect(16.4f, 14.0f, 4.8f, 7.0f, 1.6f, gPurple, gPurpleDeep, gloss = false)
            }
            Icon3DName.LAYOUT_GRID5 -> {
                drawSculptedRect(2.8f, 3.0f, 8.3f, 8.2f, 2.2f, gBlue, gBlueDeep)
                drawSculptedRect(12.9f, 3.0f, 8.3f, 8.2f, 2.2f, gCyan, gCyanDeep)
                drawSculptedRect(2.8f, 13.2f, 5.0f, 7.8f, 1.7f, gIndigo, gIndigoDeep, gloss = false)
                drawSculptedRect(9.5f, 13.2f, 5.0f, 7.8f, 1.7f, gPurple, gPurpleDeep, gloss = false)
                drawSculptedRect(16.2f, 13.2f, 5.0f, 7.8f, 1.7f, gEmerald, gEmeraldDeep, gloss = false)
            }
            Icon3DName.LAYOUT_GRID6 -> {
                listOf(2.8f, 9.5f, 16.2f).forEachIndexed { rIdx, ry ->
                    drawSculptedRect(3.2f, ry, 7.8f, 5.0f, 1.8f, if (rIdx % 2 == 0) gBlue else gIndigo, gBlueDeep, gloss = false)
                    drawSculptedRect(13.0f, ry, 7.8f, 5.0f, 1.8f, if (rIdx % 2 == 0) gCyan else gPurple, gCyanDeep, gloss = false)
                }
            }
            Icon3DName.LAYOUT_GRID9 -> {
                listOf(2.8f, 9.5f, 16.2f).forEach { ry ->
                    listOf(2.8f, 9.5f, 16.2f).forEach { rx ->
                        drawRoundRect(gCyan, Offset(px(rx), px(ry)), Size(px(4.9f), px(4.9f)), CornerRadius(px(1.4f)))
                    }
                }
            }

            Icon3DName.CONTRAST -> {
                drawSculptedOrb(12f, 12f, 9.2f, gSilver, gSilverDeep)
                drawArc(gIndigo, -90f, 180f, true, Offset(px(2.8f), px(2.8f)), Size(px(18.4f), px(18.4f)))
                drawCircle(gBevel, px(9.2f), Offset(px(12f), px(12f)), style = Stroke(px(0.7f)))
            }

            Icon3DName.DROPLET -> {
                val drop = Path().apply {
                    moveTo(px(12f), px(2.2f))
                    cubicTo(px(12f), px(2.2f), px(4.6f), px(10.0f), px(4.6f), px(14.8f))
                    cubicTo(px(4.6f), px(18.8f), px(7.9f), px(21.8f), px(12f), px(21.8f))
                    cubicTo(px(16.1f), px(21.8f), px(19.4f), px(18.8f), px(19.4f), px(14.8f))
                    cubicTo(px(19.4f), px(10.0f), px(12f), px(2.2f), px(12f), px(2.2f)); close()
                }
                drawSculptedPath(drop, gCyan, gCyanDeep)
            }

            Icon3DName.DROPLETS -> {
                drawSculptedOrb(8.5f, 12.2f, 4.4f, gBlue, gBlueDeep)
                drawSculptedOrb(16.4f, 16.0f, 3.8f, gCyan, gCyanDeep)
            }

            Icon3DName.THERMOMETER -> {
                drawSculptedRect(9.2f, 2.2f, 5.6f, 14.2f, 2.8f, gSilver, gSilverDeep, gloss = false)
                drawSculptedOrb(12f, 18.0f, 4.3f, gAmber, gAmberDeep)
                drawLine(gRose, Offset(px(12f), px(8.4f)), Offset(px(12f), px(18.0f)), px(2.4f), StrokeCap.Round)
            }

            Icon3DName.APERTURE -> {
                drawSculptedOrb(12f, 12f, 9.2f, gPurple, gPurpleDeep)
                drawCircle(Color(0xFF0F172A), px(4.2f), Offset(px(12f), px(12f)))
                drawCircle(Color.White.copy(alpha = 0.72f), px(4.2f), Offset(px(12f), px(12f)), style = Stroke(px(1.25f)))
            }

            Icon3DName.FILM -> {
                drawSculptedRect(2.8f, 4.0f, 18.4f, 16.0f, 3.4f, gIndigo, gIndigoDeep)
                drawRoundRect(gCyan, Offset(px(7.4f), px(6.2f)), Size(px(9.2f), px(11.6f)), CornerRadius(px(1.6f)))
                listOf(6.2f, 10.9f, 15.6f).forEach { hy ->
                    drawRoundRect(Color.White.copy(alpha = 0.9f), Offset(px(4.3f), px(hy)), Size(px(1.8f), px(2.2f)), CornerRadius(px(0.6f)))
                    drawRoundRect(Color.White.copy(alpha = 0.9f), Offset(px(17.9f), px(hy)), Size(px(1.8f), px(2.2f)), CornerRadius(px(0.6f)))
                }
            }

            Icon3DName.FRAME -> {
                drawRoundRect(gBlue, Offset(px(3.0f), px(3.0f)), Size(px(18.0f), px(18.0f)), CornerRadius(px(4.0f)), style = Stroke(px(2.5f)))
                drawRoundRect(gCyan, Offset(px(6.5f), px(6.5f)), Size(px(11.0f), px(11.0f)), CornerRadius(px(2.0f)), alpha = 0.45f)
            }

            Icon3DName.EDIT -> {
                rotate(45f, Offset(px(12f), px(12f))) {
                    drawSculptedRect(9.4f, 2.4f, 5.2f, 14.0f, 1.8f, gBlue, gBlueDeep)
                    val tip = Path().apply { moveTo(px(9.4f), px(16.3f)); lineTo(px(14.6f), px(16.3f)); lineTo(px(12f), px(21.6f)); close() }
                    drawSculptedPath(tip, gSilver, gSilverDeep, gloss = false)
                }
            }

            Icon3DName.LAYERS -> {
                fun diamond(cy: Float) = Path().apply {
                    moveTo(px(12f), px(cy - 4.4f)); lineTo(px(20.6f), px(cy)); lineTo(px(12f), px(cy + 4.4f)); lineTo(px(3.4f), px(cy)); close()
                }
                drawSculptedPath(diamond(16.2f), gCyan, gCyanDeep, gloss = false)
                drawSculptedPath(diamond(12.0f), gBlue, gBlueDeep, gloss = false)
                drawSculptedPath(diamond(7.6f), gIndigo, gIndigoDeep, gloss = true)
            }

            Icon3DName.EYE -> {
                val eyePath = Path().apply {
                    moveTo(px(2.6f), px(12f))
                    cubicTo(px(5.2f), px(6.8f), px(8.8f), px(5.6f), px(12f), px(5.6f))
                    cubicTo(px(15.2f), px(5.6f), px(18.8f), px(6.8f), px(21.4f), px(12f))
                    cubicTo(px(18.8f), px(17.2f), px(15.2f), px(18.4f), px(12f), px(18.4f))
                    cubicTo(px(8.8f), px(18.4f), px(5.2f), px(17.2f), px(2.6f), px(12f)); close()
                }
                drawSculptedPath(eyePath, gCyan, gCyanDeep)
                drawCircle(gIndigo, px(3.4f), Offset(px(12f), px(12f)))
                drawCircle(Color.White, px(1.1f), Offset(px(11f), px(11f)))
            }

            Icon3DName.LOCK, Icon3DName.UNLOCK -> {
                val isLocked = icon == Icon3DName.LOCK
                drawArc(gSilver, 180f, if (isLocked) 180f else 135f, false, Offset(px(8.3f), px(3.4f)), Size(px(7.4f), px(8.4f)), style = Stroke(px(2.35f), cap = StrokeCap.Round))
                drawLine(gSilver, Offset(px(8.3f), px(7.6f)), Offset(px(8.3f), px(10.5f)), px(2.35f), StrokeCap.Round)
                if (isLocked) drawLine(gSilver, Offset(px(15.7f), px(7.6f)), Offset(px(15.7f), px(10.5f)), px(2.35f), StrokeCap.Round)
                drawSculptedRect(4.3f, 10.0f, 15.4f, 11.2f, 3.6f, if (isLocked) gAmber else gEmerald, if (isLocked) gAmberDeep else gEmeraldDeep)
                drawCircle(Color.White, px(1.55f), Offset(px(12f), px(14.9f)))
            }

            Icon3DName.COPY -> {
                drawSculptedRect(8.4f, 2.8f, 12.2f, 13.6f, 3.2f, gIndigo, gIndigoDeep, gloss = false)
                drawSculptedRect(3.4f, 7.4f, 12.2f, 13.6f, 3.2f, gBlue, gBlueDeep)
            }

            Icon3DName.TRASH -> {
                drawSculptedRect(8.8f, 2.0f, 6.4f, 2.6f, 1.3f, gRose, gRoseDeep, gloss = false)
                drawSculptedRect(3.2f, 4.4f, 17.6f, 2.5f, 1.25f, gRose, gRoseDeep, gloss = false)
                drawSculptedRect(5.4f, 8.0f, 13.2f, 13.8f, 3.4f, gRose, gRoseDeep)
                drawEmbossedLine(Offset(px(9.6f), px(11.2f)), Offset(px(9.6f), px(18.4f)), px(1.85f), Color.White.copy(alpha = 0.88f))
                drawEmbossedLine(Offset(px(14.4f), px(11.2f)), Offset(px(14.4f), px(18.4f)), px(1.85f), Color.White.copy(alpha = 0.88f))
            }

            Icon3DName.FLIP_HORIZONTAL -> {
                val left = Path().apply { moveTo(px(9.7f), px(4.8f)); lineTo(px(3.4f), px(18.6f)); lineTo(px(9.7f), px(18.6f)); close() }
                val right = Path().apply { moveTo(px(14.3f), px(4.8f)); lineTo(px(20.6f), px(18.6f)); lineTo(px(14.3f), px(18.6f)); close() }
                drawSculptedPath(left, gBlue, gBlueDeep)
                drawSculptedPath(right, gCyan, gCyanDeep)
                drawLine(gSilver, Offset(px(12f), px(3.0f)), Offset(px(12f), px(21.0f)), px(1.7f), StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(px(2.4f), px(2.4f))))
            }

            Icon3DName.WAND -> {
                drawLine(gPurple, Offset(px(4.2f), px(19.8f)), Offset(px(14.8f), px(9.2f)), px(2.8f), StrokeCap.Round)
                drawLine(gGold, Offset(px(14.8f), px(9.2f)), Offset(px(17.4f), px(6.6f)), px(2.8f), StrokeCap.Round)
                val star = Path().apply {
                    moveTo(px(17.5f), px(2.4f)); lineTo(px(18.4f), px(4.9f)); lineTo(px(20.9f), px(5.8f))
                    lineTo(px(18.4f), px(6.7f)); lineTo(px(17.5f), px(9.2f)); lineTo(px(16.6f), px(6.7f))
                    lineTo(px(14.1f), px(5.8f)); lineTo(px(16.6f), px(4.9f)); close()
                }
                drawPath(star, brush = gGold)
                drawCircle(gCyan, px(1.2f), Offset(px(10.4f), px(5.4f)))
                drawCircle(gRose, px(1.2f), Offset(px(19.6f), px(12.6f)))
            }

            Icon3DName.ALIGN_CENTER -> {
                drawSculptedRect(3.4f, 4.6f, 17.2f, 2.8f, 1.4f, gSilver, gSilverDeep, gloss = false)
                drawSculptedRect(6.4f, 10.6f, 11.2f, 2.8f, 1.4f, gBlue, gBlueDeep, gloss = false)
                drawSculptedRect(4.4f, 16.6f, 15.2f, 2.8f, 1.4f, gSilver, gSilverDeep, gloss = false)
            }
            Icon3DName.ALIGN_LEFT -> {
                drawSculptedRect(3.4f, 4.6f, 17.2f, 2.8f, 1.4f, gSilver, gSilverDeep, gloss = false)
                drawSculptedRect(3.4f, 10.6f, 11.6f, 2.8f, 1.4f, gBlue, gBlueDeep, gloss = false)
                drawSculptedRect(3.4f, 16.6f, 14.6f, 2.8f, 1.4f, gSilver, gSilverDeep, gloss = false)
            }
            Icon3DName.ALIGN_RIGHT -> {
                drawSculptedRect(3.4f, 4.6f, 17.2f, 2.8f, 1.4f, gSilver, gSilverDeep, gloss = false)
                drawSculptedRect(9.0f, 10.6f, 11.6f, 2.8f, 1.4f, gBlue, gBlueDeep, gloss = false)
                drawSculptedRect(6.0f, 16.6f, 14.6f, 2.8f, 1.4f, gSilver, gSilverDeep, gloss = false)
            }

            Icon3DName.HIGHLIGHTER -> {
                rotate(45f, Offset(px(12f), px(10.8f))) {
                    drawSculptedRect(9.0f, 2.0f, 6.0f, 12.8f, 2.0f, gAmber, gAmberDeep)
                    drawSculptedRect(9.8f, 14.8f, 4.4f, 3.2f, 1.0f, gSilver, gSilverDeep, gloss = false)
                }
                drawSculptedRect(3.6f, 19.3f, 16.2f, 2.5f, 1.25f, gGold, gAmberDeep, gloss = false)
            }

            Icon3DName.SPARKLES -> {
                val big = Path().apply {
                    moveTo(px(10.6f), px(2.0f)); lineTo(px(12.7f), px(7.9f)); lineTo(px(18.6f), px(10.0f))
                    lineTo(px(12.7f), px(12.1f)); lineTo(px(10.6f), px(18.0f)); lineTo(px(8.5f), px(12.1f))
                    lineTo(px(2.6f), px(10.0f)); lineTo(px(8.5f), px(7.9f)); close()
                }
                drawSculptedPath(big, gGold, gAmberDeep)
                drawCircle(gCyan, px(1.1f), Offset(px(18.4f), px(4.8f)))
            }

            Icon3DName.GLOBE -> {
                drawSculptedOrb(12f, 12f, 9.4f, gBlue, gBlueDeep)
                drawOval(Color.White.copy(alpha = 0.68f), Offset(px(7.5f), px(2.8f)), Size(px(9.0f), px(18.4f)), style = Stroke(px(1.3f)))
                drawLine(Color.White.copy(alpha = 0.65f), Offset(px(3.0f), px(12f)), Offset(px(21.0f), px(12f)), px(1.25f))
            }

            Icon3DName.STAR -> drawSculptedPath(buildStarPathCompose(px(20.4f), Offset(px(12f), px(12.2f))), gEmerald, gEmeraldDeep)

            Icon3DName.DOWNLOAD -> {
                drawEmbossedLine(Offset(px(12f), px(3.4f)), Offset(px(12f), px(14.6f)), px(2.5f))
                drawEmbossedLine(Offset(px(12f), px(14.6f)), Offset(px(7.6f), px(10.2f)), px(2.5f))
                drawEmbossedLine(Offset(px(12f), px(14.6f)), Offset(px(16.4f), px(10.2f)), px(2.5f))
                val tray = Path().apply {
                    moveTo(px(4.4f), px(16.6f)); lineTo(px(4.4f), px(19.2f))
                    lineTo(px(19.6f), px(19.2f)); lineTo(px(19.6f), px(16.6f))
                }
                drawPath(tray, Color.White.copy(alpha = 0.95f), style = Stroke(px(2.4f), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }

            Icon3DName.SHARE -> {
                drawLine(gBlue, Offset(px(12f), px(14.8f)), Offset(px(12f), px(4.0f)), px(2.5f), StrokeCap.Round)
                drawLine(gBlue, Offset(px(12f), px(4.0f)), Offset(px(8.0f), px(8.0f)), px(2.5f), StrokeCap.Round)
                drawLine(gBlue, Offset(px(12f), px(4.0f)), Offset(px(16.0f), px(8.0f)), px(2.5f), StrokeCap.Round)
                val tray = Path().apply {
                    moveTo(px(4.8f), px(12.6f)); lineTo(px(4.8f), px(19.6f))
                    lineTo(px(19.2f), px(19.6f)); lineTo(px(19.2f), px(12.6f))
                }
                drawPath(tray, gSilver, style = Stroke(px(2.35f), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }

            Icon3DName.HEART -> {
                drawSculptedPath(buildHeartPathCompose(px(19.6f), Offset(px(12f), px(12.2f))), gRose, gRoseDeep)
            }

            Icon3DName.SEND -> {
                val upperWing = Path().apply { moveTo(px(21.2f), px(3.2f)); lineTo(px(2.8f), px(10.6f)); lineTo(px(10.2f), px(13.8f)); close() }
                val lowerWing = Path().apply { moveTo(px(21.2f), px(3.2f)); lineTo(px(10.2f), px(13.8f)); lineTo(px(13.0f), px(21.2f)); close() }
                drawSculptedPath(lowerWing, gIndigo, gIndigoDeep, gloss = false)
                drawSculptedPath(upperWing, gBlue, gBlueDeep)
            }

            Icon3DName.CHECK_CIRCLE -> {
                drawSculptedOrb(12f, 12f, 9.4f, gEmerald, gEmeraldDeep)
                val chk = Path().apply { moveTo(px(7.8f), px(12.3f)); lineTo(px(10.7f), px(15.2f)); lineTo(px(16.4f), px(9.1f)) }
                drawPath(chk, Color.White, style = Stroke(px(2.45f), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }

            Icon3DName.PALETTE -> {
                drawSculptedOrb(12f, 12f, 9.2f, gPurple, gPurpleDeep)
                drawCircle(gAmber, px(1.65f), Offset(px(7.4f), px(11.4f)))
                drawCircle(gRose, px(1.65f), Offset(px(9.8f), px(7.4f)))
                drawCircle(gCyan, px(1.65f), Offset(px(14.6f), px(7.4f)))
                drawCircle(gEmerald, px(1.65f), Offset(px(17.1f), px(10.6f)))
            }

            Icon3DName.SHAPES -> {
                val tri = Path().apply { moveTo(px(12f), px(2.4f)); lineTo(px(17.6f), px(11.8f)); lineTo(px(6.4f), px(11.8f)); close() }
                drawSculptedPath(tri, gAmber, gAmberDeep)
                drawSculptedOrb(7.5f, 16.8f, 4.1f, gRose, gRoseDeep)
                drawSculptedRect(12.6f, 13.0f, 7.8f, 7.8f, 2.2f, gBlue, gBlueDeep)
            }

            Icon3DName.INFO -> {
                drawSculptedOrb(12f, 12f, 9.4f, gBlue, gBlueDeep)
                drawCircle(Color.White, px(1.35f), Offset(px(12f), px(8.0f)))
                drawEmbossedLine(Offset(px(12f), px(11.2f)), Offset(px(12f), px(16.8f)), px(2.3f))
            }

            Icon3DName.ALERT -> {
                drawSculptedOrb(12f, 12f, 9.4f, gRose, gRoseDeep)
                drawEmbossedLine(Offset(px(12f), px(7.2f)), Offset(px(12f), px(13.2f)), px(2.35f))
                drawCircle(Color.White, px(1.35f), Offset(px(12f), px(16.2f)))
            }
        }
    }
}

/* ==============================================================================
   4. SHARED GEOMETRY SHAPES, COLOR MATRIX, BLUR & AUDIO SYNTHESIS HELPERS
   ============================================================================== */

private fun buildHeartPathCompose(sizePx: Float, center: Offset): Path {
    val mx = { nx: Float -> center.x + (nx - 0.5f) * sizePx }
    val my = { ny: Float -> center.y + (ny - 0.5f) * sizePx }
    return Path().apply {
        moveTo(mx(0.5f), my(0.92f))
        cubicTo(mx(0.5f), my(0.92f), mx(0.04f), my(0.62f), mx(0.04f), my(0.31f))
        cubicTo(mx(0.04f), my(0.14f), mx(0.17f), my(0.03f), mx(0.31f), my(0.03f))
        cubicTo(mx(0.40f), my(0.03f), mx(0.46f), my(0.08f), mx(0.50f), my(0.15f))
        cubicTo(mx(0.54f), my(0.08f), mx(0.60f), my(0.03f), mx(0.69f), my(0.03f))
        cubicTo(mx(0.83f), my(0.03f), mx(0.96f), my(0.14f), mx(0.96f), my(0.31f))
        cubicTo(mx(0.96f), my(0.62f), mx(0.50f), my(0.92f), mx(0.50f), my(0.92f))
        close()
    }
}

private fun buildStarPathCompose(sizePx: Float, center: Offset): Path {
    val pts = listOf(
        0.5f to 0.0f, 0.618f to 0.353f, 0.988f to 0.353f, 0.685f to 0.571f, 0.801f to 0.924f,
        0.5f to 0.706f, 0.199f to 0.924f, 0.315f to 0.571f, 0.012f to 0.353f, 0.382f to 0.353f
    )
    return Path().apply {
        pts.forEachIndexed { i, (nx, ny) ->
            val x = center.x + (nx - 0.5f) * sizePx
            val y = center.y + (ny - 0.5f) * sizePx
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}

private val HeartStickerShape = GenericShape { size, _ ->
    addPath(buildHeartPathCompose(size.minDimension, Offset(size.width / 2f, size.height / 2f)))
}

private val StarStickerShape = GenericShape { size, _ ->
    addPath(buildStarPathCompose(size.minDimension, Offset(size.width / 2f, size.height / 2f)))
}

private fun isLightArgb(argb: Int): Boolean {
    val r = AndroidColor.red(argb)
    val g = AndroidColor.green(argb)
    val b = AndroidColor.blue(argb)
    return (r * 0.299f + g * 0.587f + b * 0.114f) > 205f
}

private fun isLightColorCompose(color: Color): Boolean = isLightArgb(color.toArgb())

private fun buildFilterAndroidColorMatrix(f: FilterState): AndroidColorMatrix {
    val result = AndroidColorMatrix()
    val b = f.brightness / 100f
    result.postConcat(AndroidColorMatrix(floatArrayOf(b, 0f, 0f, 0f, 0f, 0f, b, 0f, 0f, 0f, 0f, 0f, b, 0f, 0f, 0f, 0f, 0f, 1f, 0f)))

    val c = f.contrast / 100f
    val t = 128f * (1f - c)
    result.postConcat(AndroidColorMatrix(floatArrayOf(c, 0f, 0f, 0f, t, 0f, c, 0f, 0f, t, 0f, 0f, c, 0f, t, 0f, 0f, 0f, 1f, 0f)))

    val effectiveSat = (f.saturate / 100f) * (1f - f.grayscale / 100f)
    result.postConcat(AndroidColorMatrix().apply { setSaturation(effectiveSat) })

    val sep = (f.sepia / 100f).coerceIn(0f, 1f)
    if (sep > 0f) {
        val inv = 1f - sep
        result.postConcat(
            AndroidColorMatrix(
                floatArrayOf(
                    inv + sep * 0.393f, sep * 0.769f, sep * 0.189f, 0f, 0f,
                    sep * 0.349f, inv + sep * 0.686f, sep * 0.168f, 0f, 0f,
                    sep * 0.272f, sep * 0.534f, inv + sep * 0.131f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }
    return result
}

private fun buildComposeColorFilter(f: FilterState): ColorFilter {
    return ColorFilter.colorMatrix(ColorMatrix(buildFilterAndroidColorMatrix(f).array))
}

private fun computeAutoBalanceFilter(bmp: Bitmap?, current: FilterState): FilterState {
    if (bmp == null) {
        return current.copy(
            preset = "Auto",
            brightness = 104f,
            contrast = 114f,
            saturate = 118f,
            sepia = 0f,
            grayscale = 0f,
            vignette = 6f
        )
    }
    val sample = Bitmap.createScaledBitmap(bmp, 32, 32, true)
    var lumSum = 0f
    var lumSqSum = 0f
    var satSum = 0f
    val total = 32 * 32
    val hsv = FloatArray(3)
    for (y in 0 until 32) {
        for (x in 0 until 32) {
            val px = sample.getPixel(x, y)
            val r = AndroidColor.red(px)
            val g = AndroidColor.green(px)
            val b = AndroidColor.blue(px)
            val lum = 0.299f * r + 0.587f * g + 0.114f * b
            lumSum += lum
            lumSqSum += lum * lum
            AndroidColor.RGBToHSV(r, g, b, hsv)
            satSum += hsv[1]
        }
    }
    if (sample !== bmp && !sample.isRecycled) sample.recycle()
    val meanLum = lumSum / total
    val variance = ((lumSqSum / total) - (meanLum * meanLum)).coerceAtLeast(0f)
    val stdDev = kotlin.math.sqrt(variance)
    val meanSat = satSum / total

    val targetBrightness = (100f + (126f - meanLum) * 0.28f).coerceIn(92f, 118f)
    val targetContrast = (118f - (stdDev - 48f) * 0.22f).coerceIn(106f, 128f)
    val targetSaturate = (124f - (meanSat - 0.35f) * 32f).coerceIn(106f, 134f)

    return current.copy(
        preset = "Auto",
        brightness = targetBrightness,
        contrast = targetContrast,
        saturate = targetSaturate,
        sepia = 0f,
        grayscale = 0f,
        vignette = 8f
    )
}

/**
 * Fast, zero-dependency separable box blur for both live background blur preview
 * (across all Android API levels) and 1:1 high-res PNG canvas export.
 */
private fun createBlurredBitmap(src: Bitmap, radius: Int, maxDimension: Int = 240): Bitmap {
    val safeRadius = radius.coerceIn(1, 36)
    val scaleDown = if (src.width > maxDimension || src.height > maxDimension) maxDimension.toFloat() / max(src.width, src.height) else 1f
    val w = max(16, (src.width * scaleDown).roundToInt())
    val h = max(16, (src.height * scaleDown).roundToInt())
    val scaled = Bitmap.createScaledBitmap(src, w, h, true)
    val pix = IntArray(w * h)
    scaled.getPixels(pix, 0, w, 0, 0, w, h)
    val tmp = IntArray(w * h)
    val r = (safeRadius * scaleDown * 1.4f).roundToInt().coerceIn(1, 24)
    val div = r * 2 + 1

    // 2 passes for smooth Gaussian-like falloff
    repeat(2) {
        // Horizontal
        for (y in 0 until h) {
            val row = y * w
            var sr = 0; var sg = 0; var sb = 0
            for (i in -r..r) {
                val c = pix[row + i.coerceIn(0, w - 1)]
                sr += (c shr 16) and 0xFF
                sg += (c shr 8) and 0xFF
                sb += c and 0xFF
            }
            for (x in 0 until w) {
                tmp[row + x] = (0xFF shl 24) or ((sr / div) shl 16) or ((sg / div) shl 8) or (sb / div)
                val addIdx = (x + r + 1).coerceAtMost(w - 1)
                val subIdx = (x - r).coerceAtLeast(0)
                val cAdd = pix[row + addIdx]
                val cSub = pix[row + subIdx]
                sr += ((cAdd shr 16) and 0xFF) - ((cSub shr 16) and 0xFF)
                sg += ((cAdd shr 8) and 0xFF) - ((cSub shr 8) and 0xFF)
                sb += (cAdd and 0xFF) - (cSub and 0xFF)
            }
        }
        // Vertical
        for (x in 0 until w) {
            var sr = 0; var sg = 0; var sb = 0
            for (i in -r..r) {
                val c = tmp[i.coerceIn(0, h - 1) * w + x]
                sr += (c shr 16) and 0xFF
                sg += (c shr 8) and 0xFF
                sb += c and 0xFF
            }
            for (y in 0 until h) {
                pix[y * w + x] = (0xFF shl 24) or ((sr / div) shl 16) or ((sg / div) shl 8) or (sb / div)
                val addIdx = (y + r + 1).coerceAtMost(h - 1)
                val subIdx = (y - r).coerceAtLeast(0)
                val cAdd = tmp[addIdx * w + x]
                val cSub = tmp[subIdx * w + x]
                sr += ((cAdd shr 16) and 0xFF) - ((cSub shr 16) and 0xFF)
                sg += ((cAdd shr 8) and 0xFF) - ((cSub shr 8) and 0xFF)
                sb += (cAdd and 0xFF) - (cSub and 0xFF)
            }
        }
    }
    scaled.setPixels(pix, 0, w, 0, 0, w, h)
    return scaled
}

private fun extractPhotoGradient(bmp: Bitmap): StoryBackdrop {
    val small = Bitmap.createScaledBitmap(bmp, 24, 36, true)
    fun avgBand(startY: Int, endY: Int): Pair<Color, Float> {
        var r = 0L; var g = 0L; var b = 0L; var count = 0L
        for (y in startY until endY) {
            for (x in 0 until 24) {
                val c = small.getPixel(x, y)
                r += AndroidColor.red(c)
                g += AndroidColor.green(c)
                b += AndroidColor.blue(c)
                count++
            }
        }
        val ar = (r / count).toInt()
        val ag = (g / count).toInt()
        val ab = (b / count).toInt()
        val lum = ar * 0.299f + ag * 0.587f + ab * 0.114f
        return Color(ar, ag, ab) to lum
    }
    val (topCol, topLum) = avgBand(0, 12)
    val (botCol, botLum) = avgBand(24, 36)
    if (small !== bmp && !small.isRecycled) small.recycle()
    return StoryBackdrop(
        name = "Photo Match",
        startColor = topCol,
        endColor = botCol,
        dotColor = topCol,
        isLight = ((topLum + botLum) / 2f) > 190f
    )
}

private suspend fun decodeMediaSafely(
    context: Context,
    uri: Uri,
    maxDim: Int = 2048
): Pair<Bitmap?, PsMediaType> = withContext(Dispatchers.IO) {
    val mime = context.contentResolver.getType(uri).orEmpty()
    val pathLower = uri.toString().lowercase(Locale.US)
    val isVideo = mime.startsWith("video/") ||
        pathLower.endsWith(".mp4") ||
        pathLower.endsWith(".mov") ||
        pathLower.endsWith(".m4v") ||
        pathLower.endsWith(".webm") ||
        pathLower.endsWith(".mkv")
    if (isVideo) {
        val retriever = MediaMetadataRetriever()
        val frame = try {
            if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                retriever.setDataSource(uri.path)
            } else {
                retriever.setDataSource(context, uri)
            }
            retriever.getFrameAtTime(200_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
        } catch (_: Throwable) {
            null
        } finally {
            try { retriever.release() } catch (_: Throwable) {}
        }
        return@withContext (frame to PsMediaType.VIDEO)
    }

    val bmp = decodeBitmapSafely(context, uri, maxDim)
    bmp to PsMediaType.IMAGE
}

private suspend fun decodeBitmapSafely(context: Context, uri: Uri, maxDim: Int = 2048): Bitmap? =
    withContext(Dispatchers.IO) {
        try {
            fun openStream() = if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                java.io.FileInputStream(File(uri.path!!))
            } else {
                context.contentResolver.openInputStream(uri)
            }

            val orientation = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                openStream()?.use { stream ->
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL
            } else {
                ExifInterface.ORIENTATION_NORMAL
            }

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            openStream()?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

            var sample = 1
            while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = openStream()?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return@withContext null

            val matrix = Matrix().apply {
                when (orientation) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> postRotate(90f)
                    ExifInterface.ORIENTATION_ROTATE_180 -> postRotate(180f)
                    ExifInterface.ORIENTATION_ROTATE_270 -> postRotate(270f)
                    ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> postScale(-1f, 1f)
                    ExifInterface.ORIENTATION_FLIP_VERTICAL -> postScale(1f, -1f)
                    ExifInterface.ORIENTATION_TRANSPOSE -> { postRotate(90f); postScale(-1f, 1f) }
                    ExifInterface.ORIENTATION_TRANSVERSE -> { postRotate(270f); postScale(-1f, 1f) }
                    else -> return@withContext decoded
                }
            }
            val oriented = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
            if (oriented !== decoded && !decoded.isRecycled) decoded.recycle()
            oriented
        } catch (_: Throwable) {
            null
        }
    }

private suspend fun playAmbientChordAudio(baseFreq: Double) = withContext(Dispatchers.Default) {
    try {
        val sampleRate = 22050
        val durationSec = 1.4
        val totalSamples = (sampleRate * durationSec).toInt()
        val pcm = ShortArray(totalSamples)
        val freqs = doubleArrayOf(baseFreq, baseFreq * 1.25, baseFreq * 1.5)

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            val env = if (t < 0.14) t / 0.14 else kotlin.math.exp(-2.8 * (t - 0.14))
            var sample = 0.0
            freqs.forEachIndexed { idx, f ->
                val delayT = t - idx * 0.07
                if (delayT > 0.0) sample += sin(2.0 * PI * f * delayT)
            }
            val normalized = (sample / 3.0) * env * 0.35
            pcm[i] = (normalized * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }

        val track = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(sampleRate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(pcm.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        track.write(pcm, 0, pcm.size)
        track.play()
        delay((durationSec * 1000).toLong() + 80L)
        track.stop()
        track.release()
    } catch (_: Throwable) {
    }
}

/* ==============================================================================
   5. TACTILE HIG BUTTONS & SCRUBBING SLIDER HELPER (FULLSCREEN PREVIEW ON DRAG)
   ============================================================================== */

@Composable
private fun HigPressable(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.88f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "higPressScale"
    )
    val alpha = if (!enabled) 0.28f else if (pressed) 0.65f else 1f

    Box(
        modifier = modifier
            .scale(scale)
            .alpha(alpha)
            .clickable(enabled = enabled, interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = contentAlignment
    ) {
        content()
    }
}

/**
 * Drop-in Material3 Slider that automatically broadcasts when the user presses or
 * drags its knob so surrounding sheets/controls vanish for full-screen live preview.
 */
@Composable
private fun HigScrubSlider(
    sliderId: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    activeScrubId: String?,
    onScrubChange: (String?) -> Unit,
    modifier: Modifier = Modifier,
    onValueChangeFinished: (() -> Unit)? = null,
    activeTrackColor: Color = LocalHigColors.current.accent,
    inactiveTrackColor: Color = LocalHigColors.current.bgSurfaceTertiary
) {
    val interactionSource = remember { MutableInteractionSource() }
    val latestActiveScrubId by rememberUpdatedState(activeScrubId)
    val latestOnScrubChange by rememberUpdatedState(onScrubChange)
    DisposableEffect(sliderId) {
        onDispose {
            if (latestActiveScrubId == sliderId) latestOnScrubChange(null)
        }
    }
    LaunchedEffect(interactionSource) {
        var pressed = false
        var dragged = false
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> { pressed = true; onScrubChange(sliderId) }
                is PressInteraction.Release, is PressInteraction.Cancel -> {
                    pressed = false
                    if (!dragged) onScrubChange(null)
                }
                is DragInteraction.Start -> { dragged = true; onScrubChange(sliderId) }
                is DragInteraction.Stop, is DragInteraction.Cancel -> {
                    dragged = false
                    if (!pressed) onScrubChange(null)
                }
            }
        }
    }

    Slider(
        value = value,
        onValueChange = onValueChange,
        onValueChangeFinished = {
            if (activeScrubId == sliderId) onScrubChange(null)
            onValueChangeFinished?.invoke()
        },
        valueRange = valueRange,
        interactionSource = interactionSource,
        modifier = modifier,
        colors = SliderDefaults.colors(
            thumbColor = Color.White,
            activeTrackColor = activeTrackColor,
            inactiveTrackColor = inactiveTrackColor
        )
    )
}

/* ==============================================================================
   6. MAIN POST STUDIO SCREEN (COMPATIBLE WITH StoryStudioScreen() ENTRY POINT)
   ============================================================================== */

@Composable
fun PostStudioScreen(
    modifier: Modifier = Modifier,
    initialPhotoUri: Uri = Uri.EMPTY,
    initialPhotoUris: List<Uri> = listOfNotNull(initialPhotoUri.takeIf { it != Uri.EMPTY }),
    initialIndex: Int = 0,
    initialAspectRatio: String? = null,
    exportButtonLabel: String = "Next",
    onExportSuccess: ((Uri) -> Unit)? = null,
    onExportAllSuccess: ((List<Uri>) -> Unit)? = null,
    onPostMetadataExport: ((aspectRatio: String, caption: String, location: String, tags: List<String>) -> Unit)? = null,
    onMusicSelected: ((com.chroma.studio.data.AttachedMusicSelection) -> Unit)? = null,
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val appColors = LocalOscellionColors.current

    // Theme, Audience & Global Post Metadata synced with Official Fixed Design System
    var isDark by remember(appColors.isDark) { mutableStateOf(appColors.isDark) }
    val baseColors = if (isDark) DarkHigColors else LightHigColors
    val colors = remember(isDark, appColors) {
        if (isDark == appColors.isDark) {
            baseColors.copy(
                bgApp = appColors.bg,
                bgSurface = appColors.cardSurface,
                bgSurfaceSecondary = appColors.cardSurfaceElevated,
                accent = appColors.primary
            )
        } else {
            baseColors
        }
    }
    var audience by remember { mutableStateOf(StoryAudience.PUBLIC) }
    var postMeta by remember {
        mutableStateOf(
            PostMetadata(
                aspectRatio = PostAspectRatio.entries.firstOrNull { it.label == initialAspectRatio }
                    ?: PostAspectRatio.PORTRAIT_4_5
            )
        )
    }

    // Multi-slide Carousel & Per-Slide Undo/Redo
    val slides = remember { mutableStateListOf(StorySlide()) }
    var currentSlideIndex by remember { mutableIntStateOf(0) }
    val currentSlide = slides[currentSlideIndex.coerceIn(0, slides.lastIndex)]

    val slideHistories = remember {
        mutableStateMapOf(slides[0].id to SlideHistory(listOf(slides[0]), 0))
    }
    val currentHistory = slideHistories[currentSlide.id] ?: SlideHistory(listOf(currentSlide), 0)
    val canUndo = currentHistory.index > 0
    val canRedo = currentHistory.index < currentHistory.stack.lastIndex

    // Multi-Select Carousel Slide Management State
    var isSlideMultiSelect by remember { mutableStateOf(false) }
    val selectedSlideIds = remember { mutableStateListOf<String>() }

    // Multiple Media Selection Importer Queue
    val multiMediaQueue = remember { mutableStateListOf<MultiMediaEntry>() }
    val selectedMultiMediaIds = remember { mutableStateListOf<String>() }
    var focusedMultiMediaId by remember { mutableStateOf<String?>(null) }

    // Bitmap & Blurred Background Cache
    val bitmapCache = remember { mutableStateMapOf<String, Bitmap>() }
    var isExporting by remember { mutableStateOf(false) }

    // Selection & Active UI Modals/Sheets
    var selectedItemId by remember { mutableStateOf<String?>(null) }
    var showItemOpacityBar by remember { mutableStateOf(false) }
    var selectedCollageCell by remember { mutableStateOf<Int?>(null) }
    var collageSwapSource by remember { mutableStateOf<Int?>(null) }
    var activeSheet by remember { mutableStateOf(ActiveSheet.NONE) }
    var isDrawingActive by remember { mutableStateOf(false) }
    var isDrawingPanelCollapsed by remember { mutableStateOf(false) }

    // Full-Screen Slider Scrubbing State (hides all surrounding UI when dragging any slider knob)
    var activeScrubSliderId by remember { mutableStateOf<String?>(null) }
    val isScrubbing = activeScrubSliderId != null

    // Drawing Tool State
    var brushType by remember { mutableStateOf(BrushType.PEN) }
    var drawColorArgb by remember { mutableIntStateOf(AndroidColor.WHITE) }
    var drawEmoji by remember { mutableStateOf("✨") }
    var drawSizeDp by remember { mutableFloatStateOf(6f) }
    var activeLiveStroke by remember { mutableStateOf<DrawStroke?>(null) }

    // Text Composer State
    var showTextComposer by remember { mutableStateOf(false) }
    var editingTextId by remember { mutableStateOf<String?>(null) }
    var draftText by remember { mutableStateOf("") }
    var draftFont by remember { mutableStateOf(TextFontStyle.SYSTEM) }
    var draftTextColorArgb by remember { mutableIntStateOf(AndroidColor.WHITE) }
    var draftBgMode by remember { mutableStateOf(TextBgMode.CLEAN) }
    var draftAlign by remember { mutableStateOf(TextAlignmentMode.CENTER) }
    var draftSizeSp by remember { mutableFloatStateOf(32f) }
    var draftAnim by remember { mutableStateOf(TextAnimStyle.NONE) }
    var lastAnimatedItemId by remember { mutableStateOf<String?>(null) }

    // Widget Edit Dialog State
    var editingWidget by remember { mutableStateOf<WidgetStoryItem?>(null) }

    // Stage metrics & Drag HUD state
    var stageSizePx by remember { mutableStateOf(IntSize(360, 450)) }
    var isDraggingItem by remember { mutableStateOf(false) }
    var showSnapV by remember { mutableStateOf(false) }
    var showSnapH by remember { mutableStateOf(false) }
    var isOverTrash by remember { mutableStateOf(false) }
    var activeTransformHint by remember { mutableStateOf<String?>(null) }

    // Live Pixel Eyedropper State
    var eyedropperTarget by remember { mutableStateOf(EyedropperTarget.NONE) }
    var eyedropperBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var eyedropperPos by remember { mutableStateOf<Offset?>(null) }
    var sampledColorArgb by remember { mutableIntStateOf(AndroidColor.WHITE) }
    var customSampledArgb by remember { mutableStateOf<Int?>(null) }
    var customBgArgb by remember { mutableStateOf<Int?>(null) }

    // Fullscreen Interactive Feed Post Preview Modal & Compare State
    var showPreviewPlayer by remember { mutableStateOf(false) }
    var showHeaderOverflow by remember { mutableStateOf(false) }
    var isComparingOriginal by remember { mutableStateOf(false) }
    var showMusicPickerModal by remember { mutableStateOf(false) }
    var selectedOscellionTrackId by remember { mutableStateOf<String?>(null) }

    // Toast Notification State
    var toastMsg by remember { mutableStateOf<String?>(null) }
    var toastIcon by remember { mutableStateOf(Icon3DName.CHECK_CIRCLE) }
    var toastJob by remember { mutableStateOf<Job?>(null) }

    fun showToast(message: String, icon: Icon3DName = Icon3DName.CHECK_CIRCLE) {
        toastMsg = message
        toastIcon = icon
        toastJob?.cancel()
        toastJob = scope.launch {
            delay(2100)
            toastMsg = null
        }
    }

    fun getSlideBackdrop(slide: StorySlide = currentSlide): StoryBackdrop {
        return slide.customBackdrop ?: STORY_BACKDROPS[slide.backdropIndex]
    }

    fun getSlideBlurThumbKey(slide: StorySlide = currentSlide): String? {
        if (slide.photo.uriKey != null) {
            return slide.photo.thumbKey ?: slide.photo.uriKey
        }
        return slide.layoutImages.entries.sortedBy { it.key }.firstOrNull()?.value?.uriKey
    }

    fun getSlidePreviewThumbKey(slide: StorySlide): String? {
        if (slide.layout != LayoutType.NONE) {
            val firstCell = slide.layoutImages.entries.sortedBy { it.key }.firstOrNull()?.value
            if (firstCell != null) return firstCell.uriKey
        }
        return slide.photo.thumbKey ?: slide.photo.uriKey
    }

    fun isSlideEmpty(slide: StorySlide): Boolean =
        slide.photo.uriKey == null &&
            slide.layout == LayoutType.NONE &&
            slide.layoutImages.isEmpty() &&
            slide.items.isEmpty() &&
            slide.strokes.isEmpty()

    fun updateCurrentSlide(commitHistory: Boolean = true, transform: (StorySlide) -> StorySlide) {
        val current = slides[currentSlideIndex]
        val updated = transform(current)
        slides[currentSlideIndex] = updated
        if (commitHistory) {
            val prev = slideHistories[updated.id] ?: SlideHistory(listOf(current), 0)
            val truncated = prev.stack.take(prev.index + 1) + updated
            val capped = if (truncated.size > 30) truncated.drop(1) else truncated
            slideHistories[updated.id] = SlideHistory(capped, capped.lastIndex)
        }
    }

    fun ensureHistoryForSlide(slide: StorySlide) {
        if (!slideHistories.containsKey(slide.id)) {
            slideHistories[slide.id] = SlideHistory(listOf(slide), 0)
        }
    }

    fun undo() {
        val hist = slideHistories[currentSlide.id] ?: return
        if (hist.index > 0) {
            val nextIdx = hist.index - 1
            slideHistories[currentSlide.id] = hist.copy(index = nextIdx)
            slides[currentSlideIndex] = hist.stack[nextIdx]
            selectedItemId = null
            selectedCollageCell = null
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    fun redo() {
        val hist = slideHistories[currentSlide.id] ?: return
        if (hist.index < hist.stack.lastIndex) {
            val nextIdx = hist.index + 1
            slideHistories[currentSlide.id] = hist.copy(index = nextIdx)
            slides[currentSlideIndex] = hist.stack[nextIdx]
            selectedItemId = null
            selectedCollageCell = null
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    fun closeAllSheets() {
        activeSheet = ActiveSheet.NONE
        isDrawingActive = false
        isDrawingPanelCollapsed = false
        activeScrubSliderId = null
    }

    fun openTextComposer(existing: TextStoryItem? = null) {
        closeAllSheets()
        if (existing != null) {
            editingTextId = existing.id
            draftText = existing.text
            draftFont = existing.font
            draftTextColorArgb = existing.colorArgb
            draftBgMode = existing.bgMode
            draftAlign = existing.align
            draftSizeSp = existing.sizeSp
            draftAnim = existing.anim
        } else {
            editingTextId = null
            draftText = ""
            draftFont = TextFontStyle.SYSTEM
            draftTextColorArgb = AndroidColor.WHITE
            draftBgMode = TextBgMode.CLEAN
            draftAlign = TextAlignmentMode.CENTER
            draftSizeSp = 32f
            draftAnim = TextAnimStyle.NONE
        }
        showTextComposer = true
    }

    fun applyPhotoMatchBackdrop() {
        val thumbKey = getSlideBlurThumbKey(currentSlide)
        val bmp = thumbKey?.let { bitmapCache[it] }
        if (bmp == null) {
            showToast("Add a photo first to match colors", Icon3DName.INFO)
            return
        }
        val matched = extractPhotoGradient(bmp)
        updateCurrentSlide {
            it.copy(
                bgBlur = it.bgBlur.copy(enabled = false),
                customBackdrop = matched
            )
        }
        showToast("Matched backdrop to media", Icon3DName.WAND)
    }

    fun setSolidBackdropColor(argb: Int) {
        val col = Color(argb)
        customBgArgb = argb
        updateCurrentSlide {
            it.copy(
                bgBlur = it.bgBlur.copy(enabled = false),
                customBackdrop = StoryBackdrop("Solid", col, col, col, isLightArgb(argb))
            )
        }
    }

    fun startEyedropper(target: EyedropperTarget) {
        closeAllSheets()
        showTextComposer = false
        selectedItemId = null
        selectedCollageCell = null
        val w = max(180, stageSizePx.width)
        val h = max(180, stageSizePx.height)
        val stageWdp = with(density) { stageSizePx.width.toDp().value }.coerceAtLeast(180f)
        val stageHdp = with(density) { stageSizePx.height.toDp().value }.coerceAtLeast(180f)
        scope.launch {
            val bmp = withContext(Dispatchers.Default) {
                renderCompositeBitmap(
                    slide = currentSlide,
                    bitmaps = bitmapCache,
                    outW = w,
                    outH = h,
                    stageWdp = stageWdp,
                    stageHdp = stageHdp
                )
            }
            eyedropperBitmap?.let { if (!it.isRecycled) it.recycle() }
            eyedropperBitmap = bmp
            eyedropperPos = null
            eyedropperTarget = target
        }
    }

    fun cancelEyedropper() {
        val prev = eyedropperTarget
        eyedropperTarget = EyedropperTarget.NONE
        eyedropperPos = null
        eyedropperBitmap?.let { if (!it.isRecycled) it.recycle() }
        eyedropperBitmap = null
        when (prev) {
            EyedropperTarget.TEXT -> showTextComposer = true
            EyedropperTarget.DRAW -> {
                isDrawingActive = true
                isDrawingPanelCollapsed = false
                activeSheet = ActiveSheet.DRAW
            }
            EyedropperTarget.BACKGROUND -> activeSheet = ActiveSheet.BACKGROUND
            else -> Unit
        }
    }

    // Native Android System Back Handler — closes active overlay/tool first, then cleanly exits editor
    BackHandler(enabled = true) {
        when {
            showPreviewPlayer -> showPreviewPlayer = false
            editingWidget != null -> editingWidget = null
            showTextComposer -> showTextComposer = false
            eyedropperTarget != EyedropperTarget.NONE -> cancelEyedropper()
            activeSheet != ActiveSheet.NONE || isDrawingActive -> closeAllSheets()
            selectedCollageCell != null -> {
                selectedCollageCell = null
                collageSwapSource = null
            }
            selectedItemId != null -> {
                selectedItemId = null
                showItemOpacityBar = false
            }
            else -> {
                SoundManager.playReaction()
                onBack()
            }
        }
    }

    // ==================================================================
    // NATIVE ANDROID MULTI-MEDIA LAUNCHERS
    // ==================================================================
    var pendingLayoutCell by remember { mutableStateOf<Int?>(null) }
    var appendToMultiMediaQueue by remember { mutableStateOf(false) }

    suspend fun loadUriIntoCache(uri: Uri, maxDim: Int = 2048): MultiMediaEntry? {
        val (bmp, mType) = decodeMediaSafely(context, uri, maxDim)
        if (bmp == null) return null
        val key = uri.toString()
        val thumbKey = if (mType == PsMediaType.VIDEO) "${key}#thumb" else key
        bitmapCache[thumbKey] = bmp
        if (mType == PsMediaType.IMAGE) bitmapCache[key] = bmp
        return MultiMediaEntry(uriKey = key, thumbKey = thumbKey, mediaType = mType)
    }

    LaunchedEffect(initialPhotoUris) {
        val validUris = initialPhotoUris.filter { it != Uri.EMPTY }
        if (validUris.isEmpty()) return@LaunchedEffect
        val loaded = validUris.mapNotNull { loadUriIntoCache(it, 2048) }
        if (loaded.isNotEmpty()) {
            slides.clear()
            slideHistories.clear()
            loaded.forEach { entry ->
                val slide = StorySlide(
                    photo = PhotoState(
                        uriKey = entry.uriKey,
                        thumbKey = entry.thumbKey,
                        mediaType = entry.mediaType,
                        fitMode = PhotoFitMode.CONTAIN
                    )
                )
                slides.add(slide)
                slideHistories[slide.id] = SlideHistory(listOf(slide), 0)
            }
            currentSlideIndex = initialIndex.coerceIn(0, slides.lastIndex)
            selectedItemId = null
            selectedCollageCell = null
        }
    }

    fun exportSlidesAndContinue() {
        if (isExporting) return
        isExporting = true
        val ratio = postMeta.aspectRatio
        val stageWdp = with(density) { stageSizePx.width.toDp().value }.coerceAtLeast(180f)
        val stageHdp = with(density) { stageSizePx.height.toDp().value }.coerceAtLeast(180f)
        val snapshot = slides.toList()
        val targetIndex = currentSlideIndex.coerceIn(0, (snapshot.size - 1).coerceAtLeast(0))
        scope.launch {
            val exportedUris = withContext(Dispatchers.IO) {
                val outDir = File(context.cacheDir, "edited_posts").apply { mkdirs() }
                snapshot.mapIndexedNotNull { idx, slide ->
                    val isUnmodifiedVideo = slide.layout == LayoutType.NONE &&
                        slide.photo.mediaType == PsMediaType.VIDEO &&
                        !slide.photo.uriKey.isNullOrBlank() &&
                        slide.items.isEmpty() &&
                        slide.strokes.isEmpty() &&
                        slide.filters == FilterState()
                    if (isUnmodifiedVideo) {
                        Uri.parse(slide.photo.uriKey)
                    } else {
                        try {
                            val bmp = renderCompositeBitmap(
                                slide = slide,
                                bitmaps = bitmapCache,
                                outW = ratio.outW,
                                outH = ratio.outH,
                                stageWdp = stageWdp,
                                stageHdp = stageHdp
                            )
                            val outFile = File(outDir, "post_studio_${System.currentTimeMillis()}_$idx.png")
                            FileOutputStream(outFile).use { stream ->
                                bmp.compress(Bitmap.CompressFormat.PNG, 100, stream)
                            }
                            if (!bmp.isRecycled) bmp.recycle()
                            Uri.fromFile(outFile)
                        } catch (_: Throwable) {
                            slide.photo.uriKey?.let { Uri.parse(it) }
                        }
                    }
                }
            }
            isExporting = false
            closeAllSheets()
            if (exportedUris.isNotEmpty()) {
                val parsedTags = postMeta.tags
                    .split(",", " ")
                    .map { it.trim().removePrefix("#").lowercase() }
                    .filter { it.isNotBlank() }
                    .distinct()
                onPostMetadataExport?.invoke(
                    ratio.label,
                    postMeta.caption.trim(),
                    postMeta.location.trim(),
                    parsedTags
                )
                SoundManager.playReaction()
                onExportAllSuccess?.invoke(exportedUris)
                if (onExportAllSuccess == null) {
                    onExportSuccess?.invoke(exportedUris.getOrElse(targetIndex) { exportedUris.first() })
                }
            } else {
                showToast("Could not export slides", Icon3DName.ALERT)
            }
        }
    }

    val mediaMultiPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(MAX_POST_SLIDES)
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            if (uris.size == 1 && !appendToMultiMediaQueue) {
                val entry = loadUriIntoCache(uris.first())
                if (entry != null) {
                    updateCurrentSlide { s ->
                        s.copy(
                            layout = LayoutType.NONE,
                            photo = PhotoState(
                                uriKey = entry.uriKey,
                                thumbKey = entry.thumbKey,
                                mediaType = entry.mediaType,
                                fitMode = PhotoFitMode.CONTAIN
                            )
                        )
                    }
                    showToast(if (entry.mediaType == PsMediaType.VIDEO) "Video added" else "Photo added", Icon3DName.IMAGES)
                }
            } else {
                showToast("Loading ${uris.size} media items...", Icon3DName.IMAGES)
                val loaded = uris.mapNotNull { loadUriIntoCache(it, 1440) }
                if (!appendToMultiMediaQueue) {
                    multiMediaQueue.clear()
                    selectedMultiMediaIds.clear()
                }
                multiMediaQueue.addAll(loaded)
                selectedMultiMediaIds.addAll(loaded.map { it.id })
                focusedMultiMediaId = loaded.firstOrNull()?.id ?: focusedMultiMediaId
                appendToMultiMediaQueue = false
                if (loaded.isNotEmpty()) {
                    closeAllSheets()
                    selectedItemId = null
                    activeSheet = ActiveSheet.MULTI_MEDIA
                }
            }
        }
    }

    val stickerPhotoMultiPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            val loaded = uris.mapNotNull { loadUriIntoCache(it, 1024) }
            if (loaded.isNotEmpty()) {
                val created = loaded.mapIndexed { idx, entry ->
                    val offset = (idx - (loaded.size - 1) / 2f) * 24f
                    PhotoStickerItem(
                        uriKey = entry.thumbKey,
                        shape = PhotoStickerShape.ROUNDED,
                        xDp = offset,
                        yDp = offset * 0.7f,
                        rotation = if (loaded.size > 1) (if (idx % 2 == 0) -1f else 1f) * idx * 3f else 0f
                    )
                }
                updateCurrentSlide { it.copy(items = it.items + created) }
                selectedItemId = created.last().id
                closeAllSheets()
                showToast(
                    if (created.size > 1) "Added ${created.size} photo stickers" else "Tap Shape on toolbar to change frame",
                    Icon3DName.IMAGES
                )
            }
        }
    }

    val layoutCellMultiPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(9)
    ) { uris ->
        val startCell = pendingLayoutCell ?: return@rememberLauncherForActivityResult
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            val totalCells = currentSlide.layout.template?.cells?.size ?: 4
            val loaded = uris.take(totalCells).mapNotNull { loadUriIntoCache(it, 1440) }
            if (loaded.isNotEmpty()) {
                updateCurrentSlide { s ->
                    val map = s.layoutImages.toMutableMap()
                    loaded.forEachIndexed { offset, entry ->
                        val target = (startCell + offset) % totalCells
                        map[target] = CollageCellMedia(uriKey = entry.thumbKey)
                    }
                    s.copy(layoutImages = map)
                }
                selectedCollageCell = null
                if (loaded.size > 1) showToast("Filled ${loaded.size} collage cells", Icon3DName.LAYOUT_GRID)
            }
        }
    }

    val createCollageMultiPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(9)
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            val loaded = uris.take(9).mapNotNull { loadUriIntoCache(it, 1440) }
            if (loaded.isNotEmpty()) {
                val chosen = autoPickCollageLayout(loaded.size)
                updateCurrentSlide { s ->
                    val map = loaded.mapIndexed { idx, entry -> idx to CollageCellMedia(entry.thumbKey) }.toMap()
                    s.copy(layout = chosen, layoutImages = map)
                }
                selectedCollageCell = null
                showToast("Created ${loaded.size}-photo collage", Icon3DName.LAYOUT_GRID)
            }
        }
    }

    // Blurred backdrop bitmap computed off-thread whenever slide blur config changes
    val blurThumbKey = getSlideBlurThumbKey(currentSlide)
    val blurSourceBmp = blurThumbKey?.let { bitmapCache[it] }
    var liveBlurredBackdropBmp by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(currentSlide.bgBlur.enabled, currentSlide.bgBlur.amountDp, blurThumbKey, blurSourceBmp) {
        liveBlurredBackdropBmp = if (currentSlide.bgBlur.enabled && blurSourceBmp != null) {
            withContext(Dispatchers.Default) {
                createBlurredBitmap(blurSourceBmp, currentSlide.bgBlur.amountDp.roundToInt(), maxDimension = 240)
            }
        } else {
            null
        }
    }

    // Soft-blur fallback bitmap on pre-Android 12 (API < 31) where RenderEffect blur is unavailable
    val singlePhotoKey = currentSlide.photo.thumbKey ?: currentSlide.photo.uriKey
    val singlePhotoSrc = singlePhotoKey?.let { bitmapCache[it] }
    var liveSoftBlurPhotoBmp by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(currentSlide.layout, currentSlide.filters.blurDp, singlePhotoKey, singlePhotoSrc) {
        liveSoftBlurPhotoBmp = if (
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S &&
            currentSlide.layout == LayoutType.NONE &&
            currentSlide.filters.blurDp > 0.5f &&
            singlePhotoSrc != null
        ) {
            withContext(Dispatchers.Default) {
                createBlurredBitmap(singlePhotoSrc, currentSlide.filters.blurDp.roundToInt(), maxDimension = 560)
            }
        } else {
            null
        }
    }

    // Live scrubbing HUD label
    val scrubHudText: String? = remember(activeScrubSliderId, currentSlide.filters, currentSlide.bgBlur, currentSlide.collageGapDp, currentSlide.collageRadiusDp, drawSizeDp, selectedItemId) {
        when (activeScrubSliderId) {
            "adj-brightness" -> "Exposure · ${currentSlide.filters.brightness.roundToInt()}%"
            "adj-contrast" -> "Contrast · ${currentSlide.filters.contrast.roundToInt()}%"
            "adj-saturate" -> "Vibrance · ${currentSlide.filters.saturate.roundToInt()}%"
            "adj-sepia" -> "Warmth · ${currentSlide.filters.sepia.roundToInt()}%"
            "adj-vignette" -> "Vignette · ${currentSlide.filters.vignette.roundToInt()}%"
            "adj-blur" -> "Soft Blur · ${String.format(Locale.US, "%.1f", currentSlide.filters.blurDp)}px"
            "adj-grain" -> "Film Grain · ${currentSlide.filters.grainPercent.roundToInt()}%"
            "brush-size" -> "Brush Size · ${drawSizeDp.roundToInt()}px"
            "item-opacity" -> {
                val op = currentSlide.items.find { it.id == selectedItemId }?.opacity ?: 1f
                "Opacity · ${(op * 100).roundToInt()}%"
            }
            "collage-gap" -> "Spacing · ${currentSlide.collageGapDp.roundToInt()}px"
            "collage-radius" -> "Corners · ${currentSlide.collageRadiusDp.roundToInt()}px"
            "bg-blur" -> "BG Blur · ${currentSlide.bgBlur.amountDp.roundToInt()}px"
            "bg-dim" -> "BG Dim · ${currentSlide.bgBlur.dimPercent.roundToInt()}%"
            else -> null
        }
    }

    val chromeAlpha by animateFloatAsState(if (isScrubbing) 0f else 1f, tween(160), label = "scrubChromeAlpha")

    CompositionLocalProvider(LocalHigColors provides colors) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(colors.bgApp)
        ) {
            // ==================================================================
            // MAIN MOBILE POST EDITOR SHELL
            // ==================================================================
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // --------------------------------------------------------------
                // TOP NAVIGATION BAR (Clean & spacious; fades out while scrubbing)
                // --------------------------------------------------------------
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(chromeAlpha)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        HigPressable(
                            onClick = {
                                SoundManager.playReaction()
                                onBack()
                            },
                            enabled = !isScrubbing && !isExporting,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(appColors.buttonCornerRadius))
                        ) {
                            Icon3D(Icon3DName.CHEVRON_LEFT, size = 20.dp)
                        }

                        HigPressable(
                            onClick = ::undo,
                            enabled = canUndo && !isScrubbing,
                            modifier = Modifier.size(32.dp, 36.dp)
                        ) {
                            Icon3D(Icon3DName.UNDO, size = 18.dp, alpha = if (canUndo) 1f else 0.35f)
                        }

                        HigPressable(
                            onClick = ::redo,
                            enabled = canRedo && !isScrubbing,
                            modifier = Modifier.size(32.dp, 36.dp)
                        ) {
                            Icon3D(Icon3DName.REDO, size = 18.dp, alpha = if (canRedo) 1f else 0.35f)
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Aspect Ratio Pill
                        HigPressable(
                            onClick = {
                                closeAllSheets()
                                selectedItemId = null
                                activeSheet = ActiveSheet.ASPECT
                            },
                            enabled = !isScrubbing,
                            modifier = Modifier
                                .height(30.dp)
                                .clip(RoundedCornerShape(appColors.chipCornerRadius))
                                .background(colors.bgSurface.copy(alpha = 0.65f))
                                .border(0.75.dp, colors.separator, RoundedCornerShape(appColors.chipCornerRadius))
                                .padding(horizontal = 8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon3D(Icon3DName.ASPECT_RATIO, size = 13.dp)
                                Text(postMeta.aspectRatio.label, fontSize = 11.5.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold, color = colors.textPrimary, maxLines = 1, softWrap = false)
                            }
                        }

                        // Background Swatch Orb
                        val backdrop = getSlideBackdrop(currentSlide)
                        HigPressable(
                            onClick = {
                                closeAllSheets()
                                selectedItemId = null
                                activeSheet = ActiveSheet.BACKGROUND
                            },
                            enabled = !isScrubbing,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(19.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (currentSlide.bgBlur.enabled) {
                                            Brush.radialGradient(listOf(Color.White.copy(alpha = 0.85f), Color(0xFF64748B), Color(0xFF0F172A)))
                                        } else {
                                            Brush.linearGradient(listOf(backdrop.startColor, backdrop.endColor))
                                        }
                                    )
                                    .border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape)
                            )
                        }

                        // Live Preview
                        HigPressable(
                            onClick = {
                                selectedItemId = null
                                closeAllSheets()
                                showPreviewPlayer = true
                            },
                            enabled = !isScrubbing,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon3D(Icon3DName.PLAY, size = 18.dp)
                        }

                        // Overflow Tools Menu (Add Media, Save PNG, Eyedropper, Theme, Reset)
                        Box {
                            HigPressable(
                                onClick = { showHeaderOverflow = true },
                                enabled = !isScrubbing && !isExporting,
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(appColors.buttonCornerRadius))
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(2.5.dp), verticalAlignment = Alignment.CenterVertically) {
                                    repeat(3) {
                                        Box(Modifier.size(3.5.dp).clip(CircleShape).background(colors.textPrimary))
                                    }
                                }
                            }

                            IosDropdownMenu(
                                expanded = showHeaderOverflow,
                                onDismissRequest = { showHeaderOverflow = false },
                                darkOverride = isDark
                            ) {
                                IosDropdownMenuItem(
                                    text = "Add Photo / Video",
                                    iconContent = { Icon3D(Icon3DName.IMAGE_PLUS, size = 18.dp) },
                                    darkOverride = isDark,
                                    onClick = {
                                        showHeaderOverflow = false
                                        appendToMultiMediaQueue = false
                                        mediaMultiPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                                    }
                                )
                                IosDropdownMenuDivider(darkOverride = isDark)
                                IosDropdownMenuItem(
                                    text = "Save PNG / Share",
                                    iconContent = { Icon3D(Icon3DName.DOWNLOAD, size = 18.dp) },
                                    darkOverride = isDark,
                                    onClick = {
                                        showHeaderOverflow = false
                                        closeAllSheets()
                                        selectedItemId = null
                                        activeSheet = ActiveSheet.SHARE
                                    }
                                )
                                IosDropdownMenuDivider(darkOverride = isDark)
                                IosDropdownMenuItem(
                                    text = "Color Eyedropper",
                                    iconContent = { Icon3D(Icon3DName.PIPETTE, size = 18.dp) },
                                    darkOverride = isDark,
                                    onClick = {
                                        showHeaderOverflow = false
                                        startEyedropper(EyedropperTarget.TOAST)
                                    }
                                )
                                IosDropdownMenuDivider(darkOverride = isDark)
                                IosDropdownMenuItem(
                                    text = if (isDark) "Light Canvas" else "Dark Canvas",
                                    iconContent = { Icon3D(if (isDark) Icon3DName.SUN else Icon3DName.MOON, size = 18.dp) },
                                    darkOverride = isDark,
                                    onClick = {
                                        showHeaderOverflow = false
                                        isDark = !isDark
                                    }
                                )
                                IosDropdownSectionGap(darkOverride = isDark)
                                IosDropdownMenuItem(
                                    text = "Reset Slide",
                                    iconContent = { Icon3D(Icon3DName.ROTATE_CCW, size = 18.dp) },
                                    isDestructive = true,
                                    darkOverride = isDark,
                                    onClick = {
                                        showHeaderOverflow = false
                                        updateCurrentSlide { s -> StorySlide(id = s.id) }
                                        selectedItemId = null
                                        selectedCollageCell = null
                                        showToast("Slide reset · Tap Undo to restore", Icon3DName.ROTATE_CCW)
                                    }
                                )
                            }
                        }

                        // Primary Continue / Export Action
                        HigPressable(
                            onClick = {
                                selectedItemId = null
                                closeAllSheets()
                                if (onExportAllSuccess != null || onExportSuccess != null) {
                                    exportSlidesAndContinue()
                                } else {
                                    activeSheet = ActiveSheet.SHARE
                                }
                            },
                            enabled = !isScrubbing && !isExporting,
                            modifier = Modifier
                                .height(34.dp)
                                .clip(RoundedCornerShape(appColors.buttonCornerRadius))
                                .background(colors.accent)
                                .padding(horizontal = 14.dp)
                        ) {
                            if (isExporting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    text = if (onExportAllSuccess != null || onExportSuccess != null) exportButtonLabel else "Post",
                                    color = Color.White,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                // --------------------------------------------------------------
                // MULTI-MEDIA CAROUSEL STRIP & BATCH MULTI-SELECT ACTION BAR
                // --------------------------------------------------------------
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(chromeAlpha)
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            slides.forEachIndexed { idx, slideItem ->
                                val isCurrent = idx == currentSlideIndex
                                val msIdx = selectedSlideIds.indexOf(slideItem.id)
                                val isMultiSel = msIdx != -1
                                val slideBg = getSlideBackdrop(slideItem)
                                val thumbKey = getSlidePreviewThumbKey(slideItem)
                                val thumbBmp = thumbKey?.let { bitmapCache[it] }
                                val thumbImg = remember(thumbBmp) { thumbBmp?.asImageBitmap() }

                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (isCurrent) colors.bgSurface else Color.Transparent)
                                        .border(
                                            if (isMultiSel) 1.5.dp else 0.75.dp,
                                            if (isMultiSel || isCurrent) colors.accent else colors.separator,
                                            CircleShape
                                        )
                                        .clickable(enabled = !isScrubbing) {
                                            if (isSlideMultiSelect) {
                                                if (isMultiSel) selectedSlideIds.remove(slideItem.id)
                                                else selectedSlideIds.add(slideItem.id)
                                            } else if (idx != currentSlideIndex) {
                                                currentSlideIndex = idx
                                                selectedItemId = null
                                                selectedCollageCell = null
                                                ensureHistoryForSlide(slideItem)
                                            }
                                        }
                                        .padding(start = 6.dp, end = 9.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    if (isSlideMultiSelect) {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(if (isMultiSel) colors.accent else Color.Transparent)
                                                .border(1.dp, if (isMultiSel) colors.accent else colors.separator, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isMultiSel) {
                                                Text("${msIdx + 1}", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                            }
                                        }
                                    }

                                    if (thumbImg != null) {
                                        Image(
                                            bitmap = thumbImg,
                                            contentDescription = "Slide ${idx + 1}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .border(0.5.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(Brush.linearGradient(listOf(slideBg.startColor, slideBg.endColor)))
                                                .border(0.5.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
                                        )
                                    }

                                    Text(
                                        text = if (slideItem.photo.mediaType == PsMediaType.VIDEO) "${idx + 1} · Vid" else "${idx + 1}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isCurrent || isMultiSel) colors.accent else colors.textSecondary
                                    )

                                    if (!isSlideMultiSelect && slides.size > 1 && isCurrent) {
                                        HigPressable(
                                            onClick = {
                                                val removed = slides.removeAt(idx)
                                                slideHistories.remove(removed.id)
                                                currentSlideIndex = max(0, currentSlideIndex - 1)
                                                selectedItemId = null
                                                selectedCollageCell = null
                                                ensureHistoryForSlide(slides[currentSlideIndex])
                                                showToast("Slide removed", Icon3DName.TRASH)
                                            },
                                            modifier = Modifier.size(14.dp)
                                        ) { Icon3D(Icon3DName.CLOSE, size = 11.dp) }
                                    }
                                }
                            }
                            HigPressable(
                                onClick = {
                                    if (slides.size >= MAX_POST_SLIDES) {
                                        showToast("Maximum $MAX_POST_SLIDES slides reached", Icon3DName.INFO)
                                    } else {
                                        val fresh = StorySlide()
                                        slides.add(fresh)
                                        currentSlideIndex = slides.lastIndex
                                        selectedItemId = null
                                        selectedCollageCell = null
                                        ensureHistoryForSlide(fresh)
                                        showToast("Created Slide ${slides.size}", Icon3DName.LAYERS)
                                    }
                                },
                                enabled = !isScrubbing,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .border(0.75.dp, colors.separator, CircleShape)
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Icon3D(Icon3DName.PLUS, size = 13.dp)
                                    Text("Slide", color = colors.accent, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        if (slides.size > 1 || isSlideMultiSelect) {
                            HigPressable(
                                onClick = {
                                    isSlideMultiSelect = !isSlideMultiSelect
                                    selectedSlideIds.clear()
                                    if (isSlideMultiSelect) selectedSlideIds.add(currentSlide.id)
                                },
                                enabled = !isScrubbing,
                                modifier = Modifier
                                    .padding(start = 6.dp)
                                    .clip(CircleShape)
                                    .background(if (isSlideMultiSelect) colors.bgSurface else Color.Transparent)
                                    .border(0.75.dp, if (isSlideMultiSelect) colors.accent else colors.separator, CircleShape)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon3D(Icon3DName.CHECK_SQUARE, size = 13.dp)
                                    Text(
                                        text = if (isSlideMultiSelect) "Done" else "Select",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSlideMultiSelect) colors.accent else colors.textSecondary
                                    )
                                }
                            }
                        }
                    }

                    // Contextual Batch Multi-Select Action Bar
                    if (isSlideMultiSelect) {
                        val validIds = slides.map { it.id }.toSet()
                        selectedSlideIds.removeAll { it !in validIds }
                        val selCount = selectedSlideIds.size

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.bgMaterial)
                                .border(0.5.dp, colors.separator, RoundedCornerShape(16.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("$selCount selected", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.accent)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                @Composable
                                fun MsBtn(label: String, enabled: Boolean = selCount > 0, danger: Boolean = false, onClick: () -> Unit) {
                                    HigPressable(
                                        onClick = onClick,
                                        enabled = enabled,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .border(0.75.dp, colors.separator, RoundedCornerShape(8.dp))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (danger) colors.semanticRed else colors.textPrimary
                                        )
                                    }
                                }

                                MsBtn("◀") {
                                    val set = selectedSlideIds.toSet()
                                    val curId = currentSlide.id
                                    for (i in 1 until slides.size) {
                                        if (slides[i].id in set && slides[i - 1].id !in set) {
                                            val tmp = slides[i - 1]
                                            slides[i - 1] = slides[i]
                                            slides[i] = tmp
                                        }
                                    }
                                    currentSlideIndex = slides.indexOfFirst { it.id == curId }.coerceAtLeast(0)
                                }
                                MsBtn("▶") {
                                    val set = selectedSlideIds.toSet()
                                    val curId = currentSlide.id
                                    for (i in slides.size - 2 downTo 0) {
                                        if (slides[i].id in set && slides[i + 1].id !in set) {
                                            val tmp = slides[i + 1]
                                            slides[i + 1] = slides[i]
                                            slides[i] = tmp
                                        }
                                    }
                                    currentSlideIndex = slides.indexOfFirst { it.id == curId }.coerceAtLeast(0)
                                }
                                MsBtn("Collage", enabled = selCount in 2..9) {
                                    val imgs = selectedSlideIds.mapNotNull { sid ->
                                        val s = slides.find { it.id == sid } ?: return@mapNotNull null
                                        if (s.photo.uriKey != null && s.photo.mediaType != PsMediaType.VIDEO) s.photo.uriKey
                                        else s.layoutImages.entries.sortedBy { it.key }.firstOrNull()?.value?.uriKey
                                    }
                                    if (imgs.size < 2) {
                                        showToast("Select 2–9 photo slides for collage", Icon3DName.INFO)
                                    } else {
                                        val count = min(9, imgs.size)
                                        val merged = StorySlide(
                                            layout = autoPickCollageLayout(count),
                                            layoutImages = imgs.take(count).mapIndexed { i, k -> i to CollageCellMedia(k) }.toMap()
                                        )
                                        if (slides.size < MAX_POST_SLIDES) {
                                            slides.add(currentSlideIndex + 1, merged)
                                            currentSlideIndex += 1
                                        } else {
                                            slides[currentSlideIndex] = merged
                                        }
                                        ensureHistoryForSlide(merged)
                                        isSlideMultiSelect = false
                                        selectedSlideIds.clear()
                                        showToast("Created $count-photo collage slide", Icon3DName.LAYOUT_GRID)
                                    }
                                }
                                MsBtn("Sync Look") {
                                    val set = selectedSlideIds.toSet()
                                    val src = currentSlide
                                    var updated = 0
                                    slides.forEachIndexed { i, s ->
                                        if (s.id in set) {
                                            slides[i] = s.copy(filters = src.filters, frame = src.frame, bgBlur = src.bgBlur)
                                            updated++
                                        }
                                    }
                                    showToast("Synced look to $updated slide${if (updated > 1) "s" else ""}", Icon3DName.SPARKLES)
                                }
                                MsBtn("Dup") {
                                    val set = selectedSlideIds.toSet()
                                    val clones = slides.filter { it.id in set }.take((MAX_POST_SLIDES - slides.size).coerceAtLeast(0)).map {
                                        it.copy(id = newId("slide"))
                                    }
                                    if (clones.isEmpty()) {
                                        showToast("Maximum $MAX_POST_SLIDES slides reached", Icon3DName.INFO)
                                    } else {
                                        slides.addAll(clones)
                                        clones.forEach(::ensureHistoryForSlide)
                                        isSlideMultiSelect = false
                                        selectedSlideIds.clear()
                                        showToast("Duplicated ${clones.size} slide${if (clones.size > 1) "s" else ""}", Icon3DName.COPY)
                                    }
                                }
                                MsBtn("Delete", enabled = selCount > 0 && slides.size - selCount >= 1, danger = true) {
                                    val set = selectedSlideIds.toSet()
                                    slides.removeAll { it.id in set }
                                    set.forEach { slideHistories.remove(it) }
                                    currentSlideIndex = currentSlideIndex.coerceIn(0, slides.lastIndex)
                                    selectedItemId = null
                                    selectedCollageCell = null
                                    isSlideMultiSelect = false
                                    selectedSlideIds.clear()
                                    ensureHistoryForSlide(slides[currentSlideIndex])
                                    showToast("Deleted selected slides", Icon3DName.TRASH)
                                }
                            }
                        }
                    }
                }

                // --------------------------------------------------------------
                // MULTI-RATIO POST STAGE
                // --------------------------------------------------------------
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val targetRatio = postMeta.aspectRatio.ratio
                    val availRatio = maxWidth / maxHeight
                    val stageW = if (availRatio > targetRatio) maxHeight * targetRatio else maxWidth
                    val stageH = if (availRatio > targetRatio) maxHeight else maxWidth / targetRatio

                    val backdrop = getSlideBackdrop(currentSlide)
                    val activeFilters = if (isComparingOriginal) FilterState() else currentSlide.filters
                    val composeColorFilter = remember(activeFilters) {
                        buildComposeColorFilter(activeFilters)
                    }

                    Box(
                        modifier = Modifier
                            .size(width = stageW, height = stageH)
                            .shadow(16.dp, RoundedCornerShape(20.dp))
                            .clip(RoundedCornerShape(20.dp))
                            .border(0.5.dp, colors.separator, RoundedCornerShape(20.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(backdrop.startColor, backdrop.endColor),
                                    start = Offset.Zero,
                                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                                )
                            )
                            .onGloballyPositioned { coords -> stageSizePx = coords.size }
                            .pointerInput(isDrawingActive) {
                                if (!isDrawingActive) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        selectedItemId = null
                                        showItemOpacityBar = false
                                        selectedCollageCell = null
                                        collageSwapSource = null
                                    }
                                }
                            }
                    ) {
                        // Layer 1B: Blurred Photo Background (with 14% overscan)
                        val blurBmp = liveBlurredBackdropBmp
                        if (currentSlide.bgBlur.enabled && blurBmp != null) {
                            val blurImg = remember(blurBmp) { blurBmp.asImageBitmap() }
                            Image(
                                bitmap = blurImg,
                                contentDescription = "Blurred Background",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = 1.28f
                                        scaleY = 1.28f
                                    }
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = (currentSlide.bgBlur.dimPercent / 100f).coerceIn(0f, 0.75f)))
                            )
                        }

                        // Layer 2: Collage Grid OR Single Photo/Video OR Empty State
                        val stageBaseUriKey = currentSlide.photo.uriKey
                        val stageDisplayKey = currentSlide.photo.thumbKey ?: stageBaseUriKey
                        if (currentSlide.layout != LayoutType.NONE) {
                            CollageLayoutGridLayer(
                                slide = if (isComparingOriginal) currentSlide.copy(filters = FilterState()) else currentSlide,
                                bitmapCache = bitmapCache,
                                colorFilter = composeColorFilter,
                                selectedCell = selectedCollageCell,
                                swapSourceCell = collageSwapSource,
                                isDrawingActive = isDrawingActive,
                                onCellTap = { cellIdx ->
                                    val hasPhoto = currentSlide.layoutImages[cellIdx]?.uriKey != null
                                    if (collageSwapSource != null) {
                                        if (collageSwapSource != cellIdx) {
                                            val srcIdx = collageSwapSource!!
                                            updateCurrentSlide { s ->
                                                val map = s.layoutImages.toMutableMap()
                                                val a = map[srcIdx]
                                                val b = map[cellIdx]
                                                if (b != null) map[srcIdx] = b else map.remove(srcIdx)
                                                if (a != null) map[cellIdx] = a else map.remove(cellIdx)
                                                s.copy(layoutImages = map)
                                            }
                                            showToast("Swapped collage photos", Icon3DName.ARROW_LEFT_RIGHT)
                                        }
                                        collageSwapSource = null
                                        selectedCollageCell = cellIdx
                                    } else if (hasPhoto) {
                                        selectedCollageCell = if (selectedCollageCell == cellIdx) null else cellIdx
                                        selectedItemId = null
                                    } else {
                                        selectedCollageCell = null
                                        pendingLayoutCell = cellIdx
                                        layoutCellMultiPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    }
                                },
                                onCellPan = { cellIdx, ox, oy, commit ->
                                    updateCurrentSlide(commitHistory = commit) { s ->
                                        val existing = s.layoutImages[cellIdx] ?: return@updateCurrentSlide s
                                        s.copy(layoutImages = s.layoutImages + (cellIdx to existing.copy(oxPercent = ox, oyPercent = oy)))
                                    }
                                },
                                onCellDoubleTap = { cellIdx ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    updateCurrentSlide { s ->
                                        val existing = s.layoutImages[cellIdx] ?: return@updateCurrentSlide s
                                        s.copy(layoutImages = s.layoutImages + (cellIdx to existing.copy(oxPercent = 0f, oyPercent = 0f)))
                                    }
                                    showToast("Centered collage photo", Icon3DName.LAYOUT_GRID)
                                }
                            )
                        } else if (stageBaseUriKey != null && stageDisplayKey != null && bitmapCache.containsKey(stageDisplayKey)) {
                            val photo = currentSlide.photo
                            val bmp = (if (isComparingOriginal) null else liveSoftBlurPhotoBmp) ?: bitmapCache[stageDisplayKey]!!
                            val imageBmp = remember(bmp) { bmp.asImageBitmap() }
                            val mediaBlurModifier = if (!isComparingOriginal && activeFilters.blurDp > 0.5f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                Modifier.blur(activeFilters.blurDp.dp, BlurredEdgeTreatment.Rectangle)
                            } else {
                                Modifier
                            }
                            var lastPhotoTapMs by remember(currentSlide.id) { mutableStateOf(0L) }

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(currentSlide.id, isDrawingActive) {
                                        if (isDrawingActive) return@pointerInput
                                        awaitEachGesture {
                                            awaitFirstDown(requireUnconsumed = false)
                                            selectedItemId = null
                                            showItemOpacityBar = false
                                            var photoMoved = false
                                            while (true) {
                                                val event = awaitPointerEvent()
                                                if (event.changes.none { it.pressed }) break
                                                val pan = event.calculatePan()
                                                val zoom = event.calculateZoom()
                                                val rot = event.calculateRotation()
                                                if (pan != Offset.Zero || zoom != 1f || rot != 0f) {
                                                    if (hypot(pan.x.toDouble(), pan.y.toDouble()) > 1.0 || abs(zoom - 1f) > 0.005f || abs(rot) > 0.35f) {
                                                        photoMoved = true
                                                    }
                                                    event.changes.forEach { it.consume() }
                                                    val dxDp = with(density) { pan.x.toDp().value }
                                                    val dyDp = with(density) { pan.y.toDp().value }
                                                    updateCurrentSlide(commitHistory = false) { s ->
                                                        val p = s.photo
                                                        s.copy(
                                                            photo = p.copy(
                                                                xDp = p.xDp + dxDp,
                                                                yDp = p.yDp + dyDp,
                                                                scale = (p.scale * zoom).coerceIn(0.35f, 3.5f),
                                                                rotationDeg = (p.rotationDeg + rot) % 360f
                                                            )
                                                        )
                                                    }
                                                }
                                            }
                                            if (photoMoved) {
                                                updateCurrentSlide(commitHistory = true) { it }
                                            } else {
                                                val now = System.currentTimeMillis()
                                                if (now - lastPhotoTapMs < 280L) {
                                                    lastPhotoTapMs = 0L
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    updateCurrentSlide { s ->
                                                        s.copy(photo = s.photo.copy(xDp = 0f, yDp = 0f, scale = 1f, rotationDeg = 0f))
                                                    }
                                                    showToast("Reset photo framing", Icon3DName.WAND)
                                                } else {
                                                    lastPhotoTapMs = now
                                                }
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (photo.mediaType == PsMediaType.VIDEO) {
                                    key(currentSlide.id, stageBaseUriKey) {
                                        AndroidView(
                                            factory = { ctx ->
                                                VideoView(ctx).apply {
                                                    setVideoURI(Uri.parse(stageBaseUriKey))
                                                    setOnPreparedListener { mp ->
                                                        tag = mp
                                                        mp.isLooping = true
                                                        val vol = if (photo.muted) 0f else 1f
                                                        mp.setVolume(vol, vol)
                                                        if (!photo.paused) start()
                                                    }
                                                }
                                            },
                                            update = { vv ->
                                                (vv.tag as? MediaPlayer)?.let { mp ->
                                                    val vol = if (photo.muted) 0f else 1f
                                                    try { mp.setVolume(vol, vol) } catch (_: Throwable) {}
                                                }
                                                if (photo.paused && vv.isPlaying) vv.pause()
                                                else if (!photo.paused && !vv.isPlaying) vv.start()
                                            },
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .then(mediaBlurModifier)
                                                .graphicsLayer {
                                                    translationX = with(density) { photo.xDp.dp.toPx() }
                                                    translationY = with(density) { photo.yDp.dp.toPx() }
                                                    scaleX = photo.scale * (if (photo.flipX) -1f else 1f)
                                                    scaleY = photo.scale
                                                    rotationZ = photo.rotationDeg
                                                }
                                        )
                                    }
                                } else {
                                    Image(
                                        bitmap = imageBmp,
                                        contentDescription = "Post Media",
                                        contentScale = if (photo.fitMode == PhotoFitMode.COVER) ContentScale.Crop else ContentScale.Fit,
                                        colorFilter = composeColorFilter,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .then(mediaBlurModifier)
                                            .graphicsLayer {
                                                translationX = with(density) { photo.xDp.dp.toPx() }
                                                translationY = with(density) { photo.yDp.dp.toPx() }
                                                scaleX = photo.scale * (if (photo.flipX) -1f else 1f)
                                                scaleY = photo.scale
                                                rotationZ = photo.rotationDeg
                                            }
                                    )
                                }
                            }
                        } else {
                            // Empty Stage Prompt + Quick "Create Collage" Action
                            val lightBg = backdrop.isLight && !(currentSlide.bgBlur.enabled && blurSourceBmp != null)
                            Column(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Column(
                                    modifier = Modifier
                                        .clickable {
                                            appendToMultiMediaQueue = false
                                            mediaMultiPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                                        },
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon3D(Icon3DName.IMAGE_PLUS, size = 40.dp)
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = "Tap to select media",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (lightBg) Color(0xE0000000) else Color(0xEBFFFFFF)
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Pick one or multiple photos & videos for carousel posts, collages & edits",
                                        fontSize = 12.sp,
                                        textAlign = TextAlign.Center,
                                        color = if (lightBg) Color(0x85000000) else Color(0x8CFFFFFF),
                                        modifier = Modifier.widthIn(max = 230.dp)
                                    )
                                }

                                Spacer(Modifier.height(14.dp))
                                HigPressable(
                                    onClick = {
                                        createCollageMultiPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (lightBg) Color.Black.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.12f))
                                        .border(0.75.dp, if (lightBg) Color.Black.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.25f), CircleShape)
                                        .padding(horizontal = 14.dp, vertical = 7.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon3D(Icon3DName.LAYOUT_GRID, size = 16.dp)
                                        Text(
                                            text = "Create Collage",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (lightBg) Color(0xDB000000) else Color.White
                                        )
                                    }
                                }
                            }
                        }

                        // Layer 4: Optical Vignette & Film Grain
                        if (!isComparingOriginal && activeFilters.vignette > 0f) {
                            val vigAlpha = (activeFilters.vignette / 100f).coerceIn(0f, 0.85f)
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.radialGradient(
                                            colorStops = arrayOf(0.42f to Color.Transparent, 1.0f to Color.Black.copy(alpha = vigAlpha))
                                        )
                                    )
                            )
                        }

                        if (!isComparingOriginal && activeFilters.grainPercent > 0f) {
                            FilmGrainOverlay(alpha = (activeFilters.grainPercent / 100f) * 0.45f)
                        }

                        if (isComparingOriginal) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(12.dp)
                                    .clip(RoundedCornerShape(appColors.chipCornerRadius))
                                    .background(Color.Black.copy(alpha = 0.68f))
                                    .border(0.5.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(appColors.chipCornerRadius))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "ORIGINAL",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    color = Color.White
                                )
                            }
                        }

                        // Layer 4B: Editorial Post Frame Overlay
                        if (currentSlide.frame != PostFrameType.NONE) {
                            PostFrameOverlay(currentSlide.frame)
                        }

                        // Layer 5: Isolated Offscreen Markup Canvas
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                                .then(
                                    if (isDrawingActive) {
                                        Modifier.pointerInput(brushType, drawColorArgb, drawEmoji, drawSizeDp) {
                                            awaitEachGesture {
                                                val down = awaitFirstDown()
                                                down.consume()
                                                val w = size.width.toFloat().coerceAtLeast(1f)
                                                val h = size.height.toFloat().coerceAtLeast(1f)
                                                var stroke = DrawStroke(
                                                    brush = brushType,
                                                    colorArgb = drawColorArgb,
                                                    emoji = drawEmoji,
                                                    sizeDp = drawSizeDp,
                                                    points = listOf(NormalizedPoint(down.position.x / w, down.position.y / h))
                                                )
                                                activeLiveStroke = stroke
                                                while (true) {
                                                    val event = awaitPointerEvent()
                                                    val change = event.changes.firstOrNull() ?: break
                                                    if (!change.pressed) { change.consume(); break }
                                                    if (change.position != change.previousPosition) {
                                                        change.consume()
                                                        stroke = stroke.copy(points = stroke.points + NormalizedPoint(change.position.x / w, change.position.y / h))
                                                        activeLiveStroke = stroke
                                                    }
                                                }
                                                activeLiveStroke = null
                                                updateCurrentSlide { s -> s.copy(strokes = s.strokes + stroke) }
                                            }
                                        }
                                    } else Modifier
                                )
                        ) {
                            val allStrokes = if (activeLiveStroke != null) currentSlide.strokes + activeLiveStroke!! else currentSlide.strokes
                            drawStrokesInCompose(allStrokes, density.density)
                        }

                        // Layer 6: Interactive Draggable / Pinchable / Rotatable Objects
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            currentSlide.items.forEach { item ->
                                DraggableStoryObject(
                                    item = item,
                                    isSelected = item.id == selectedItemId,
                                    isDrawingActive = isDrawingActive,
                                    animateEntrance = item.id == lastAnimatedItemId,
                                    stageHeightPx = stageSizePx.height.toFloat(),
                                    bitmapCache = bitmapCache,
                                    onSelect = {
                                        selectedItemId = item.id
                                        selectedCollageCell = null
                                    },
                                    onDragStart = { isDraggingItem = true },
                                    onTransformDelta = { dxDp, dyDp, zoom, rotDelta, screenYInStage ->
                                        val nowOverTrash = screenYInStage > stageSizePx.height - with(density) { 72.dp.toPx() }
                                        if (nowOverTrash && !isOverTrash) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        isOverTrash = nowOverTrash
                                        updateCurrentSlide(commitHistory = false) { s ->
                                            s.copy(
                                                items = s.items.map { live ->
                                                    if (live.id != item.id) live
                                                    else {
                                                        var nextX = live.xDp + dxDp
                                                        var nextY = live.yDp + dyDp
                                                        val hitV = abs(nextX) < 8f
                                                        val hitH = abs(nextY) < 8f
                                                        if ((hitV && !showSnapV) || (hitH && !showSnapH)) {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        }
                                                        if (hitV) nextX = 0f
                                                        if (hitH) nextY = 0f
                                                        showSnapV = hitV
                                                        showSnapH = hitH
                                                        val nextScale = (live.scale * zoom).coerceIn(0.35f, 3.2f)
                                                        var nextRot = live.rotation + rotDelta
                                                        if (abs(nextRot % 360f) < 4f) nextRot = 0f
                                                        if (abs(zoom - 1f) > 0.004f || abs(rotDelta) > 0.4f) {
                                                            activeTransformHint = "${(nextScale * 100).roundToInt()}% · ${nextRot.roundToInt()}°"
                                                        }
                                                        live.copyTransform(xDp = nextX, yDp = nextY, scale = nextScale, rotation = nextRot)
                                                    }
                                                }
                                            )
                                        }
                                    },
                                    onDragEnd = { shouldDelete ->
                                        isDraggingItem = false
                                        showSnapV = false
                                        showSnapH = false
                                        isOverTrash = false
                                        activeTransformHint = null
                                        if (shouldDelete) {
                                            updateCurrentSlide { s -> s.copy(items = s.items.filterNot { it.id == item.id }) }
                                            selectedItemId = null
                                            showToast("Deleted", Icon3DName.TRASH)
                                        } else {
                                            updateCurrentSlide(commitHistory = true) { it }
                                        }
                                    },
                                    onDoubleTap = {
                                        when (item) {
                                            is TextStoryItem -> openTextComposer(item)
                                            is PhotoStickerItem -> {
                                                val shapes = PhotoStickerShape.entries
                                                val nextShape = shapes[(shapes.indexOf(item.shape) + 1) % shapes.size]
                                                updateCurrentSlide { s ->
                                                    s.copy(items = s.items.map { if (it.id == item.id) item.copy(shape = nextShape) else it })
                                                }
                                                showToast("Frame: ${nextShape.label}", Icon3DName.SHAPES)
                                            }
                                            is WidgetStoryItem -> {
                                                if (item.widgetType == WidgetType.MUSIC) activeSheet = ActiveSheet.MUSIC
                                                else if (item.widgetType != WidgetType.TIME && item.widgetType != WidgetType.DATE) editingWidget = item
                                            }
                                            else -> Unit
                                        }
                                    }
                                )
                            }
                        }

                        // Layer 7: Magnetic Snap Guides
                        if (showSnapV) {
                            Box(Modifier.align(Alignment.Center).fillMaxHeight().width(1.dp).background(colors.accent.copy(alpha = 0.92f)))
                        }
                        if (showSnapH) {
                            Box(Modifier.align(Alignment.Center).fillMaxWidth().height(1.dp).background(colors.accent.copy(alpha = 0.92f)))
                        }

                        // Live Transform / Slider Scrubbing HUD Pill
                        val hudLabel = scrubHudText ?: activeTransformHint
                        androidx.compose.animation.AnimatedVisibility(
                            visible = hudLabel != null,
                            enter = fadeIn(tween(100)),
                            exit = fadeOut(tween(140)),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = if (scrubHudText != null) 14.dp else 64.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(colors.bgMaterial)
                                    .border(0.5.dp, colors.separator, CircleShape)
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = hudLabel.orEmpty(),
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary
                                )
                            }
                        }

                        // Layer 8: Rule-of-Thirds Post Framing Grid while Dragging
                        androidx.compose.animation.AnimatedVisibility(
                            visible = isDraggingItem,
                            enter = fadeIn(tween(150)),
                            exit = fadeOut(tween(150)),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Canvas(Modifier.fillMaxSize()) {
                                val lineCol = Color.White.copy(alpha = 0.30f)
                                val sw = 0.75.dp.toPx()
                                drawLine(lineCol, Offset(size.width / 3f, 0f), Offset(size.width / 3f, size.height), sw)
                                drawLine(lineCol, Offset(size.width * 2f / 3f, 0f), Offset(size.width * 2f / 3f, size.height), sw)
                                drawLine(lineCol, Offset(0f, size.height / 3f), Offset(size.width, size.height / 3f), sw)
                                drawLine(lineCol, Offset(0f, size.height * 2f / 3f), Offset(size.width, size.height * 2f / 3f), sw)
                            }
                        }

                        // Drag-to-Trash Drop Zone Indicator
                        androidx.compose.animation.AnimatedVisibility(
                            visible = isDraggingItem,
                            enter = fadeIn(tween(150)),
                            exit = fadeOut(tween(150)),
                            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon3D(Icon3DName.TRASH, size = if (isOverTrash) 32.dp else 26.dp)
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = if (isOverTrash) "Release to delete" else "DROP TO DELETE",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isOverTrash) colors.semanticRed else Color.White
                                )
                            }
                        }

                        // Floating Drawing Pill
                        if (isDrawingActive && isDrawingPanelCollapsed) {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 12.dp)
                                    .clip(CircleShape)
                                    .background(colors.bgMaterial)
                                    .border(0.5.dp, colors.separator, CircleShape)
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                HigPressable(onClick = { isDrawingPanelCollapsed = false; activeSheet = ActiveSheet.DRAW }) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Icon3D(Icon3DName.SLIDERS_HORIZONTAL, size = 16.dp)
                                        Text("Brushes", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                                    }
                                }
                                Box(Modifier.width(0.5.dp).height(14.dp).background(colors.separator))
                                HigPressable(onClick = ::closeAllSheets) {
                                    Text("Done", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.accent)
                                }
                            }
                        }

                        // Selected Collage Cell Floating Toolbar
                        val selCell = selectedCollageCell
                        if (selCell != null && currentSlide.layout != LayoutType.NONE && currentSlide.layoutImages[selCell] != null && !isScrubbing && !isDrawingActive) {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 12.dp)
                                    .clip(CircleShape)
                                    .background(colors.bgMaterial)
                                    .border(0.5.dp, colors.separator, CircleShape)
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                HigPressable(
                                    onClick = {
                                        pendingLayoutCell = selCell
                                        layoutCellMultiPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    modifier = Modifier.height(30.dp).padding(horizontal = 4.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon3D(Icon3DName.IMAGES, size = 15.dp)
                                        Text("Replace", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                                    }
                                }
                                Box(Modifier.width(0.5.dp).height(14.dp).background(colors.separator))
                                HigPressable(
                                    onClick = {
                                        collageSwapSource = if (collageSwapSource == selCell) null else selCell
                                        if (collageSwapSource != null) showToast("Tap another cell to swap", Icon3DName.ARROW_LEFT_RIGHT)
                                    },
                                    modifier = Modifier.height(30.dp).padding(horizontal = 4.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon3D(Icon3DName.ARROW_LEFT_RIGHT, size = 15.dp)
                                        Text(if (collageSwapSource != null) "Tap Target" else "Swap", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.accent)
                                    }
                                }
                                HigPressable(
                                    onClick = {
                                        updateCurrentSlide { s ->
                                            val c = s.layoutImages[selCell] ?: return@updateCurrentSlide s
                                            s.copy(layoutImages = s.layoutImages + (selCell to c.copy(flipX = !c.flipX)))
                                        }
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) { Icon3D(Icon3DName.FLIP_HORIZONTAL, size = 15.dp) }
                                HigPressable(
                                    onClick = {
                                        updateCurrentSlide { s -> s.copy(layoutImages = s.layoutImages - selCell) }
                                        selectedCollageCell = null
                                        collageSwapSource = null
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) { Icon3D(Icon3DName.TRASH, size = 15.dp) }
                                HigPressable(
                                    onClick = {
                                        selectedCollageCell = null
                                        collageSwapSource = null
                                    },
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                ) { Text("Done", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.accent) }
                            }
                        }

                        // Selected Object Floating Inspector Bar
                        val selectedItem = currentSlide.items.find { it.id == selectedItemId }
                        if (selectedItem != null && !isDraggingItem && !isDrawingActive && !isScrubbing) {
                            val isEditable = selectedItem is TextStoryItem ||
                                selectedItem is PhotoStickerItem ||
                                (selectedItem is WidgetStoryItem && selectedItem.widgetType != WidgetType.TIME && selectedItem.widgetType != WidgetType.DATE)
                            val editLabel = when {
                                selectedItem is PhotoStickerItem -> "Shape"
                                selectedItem is WidgetStoryItem && selectedItem.widgetType == WidgetType.MUSIC -> "Track"
                                else -> "Edit"
                            }

                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 12.dp, start = 8.dp, end = 8.dp)
                                    .clip(CircleShape)
                                    .background(colors.bgMaterial)
                                    .border(0.5.dp, colors.separator, CircleShape)
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                if (isEditable) {
                                    HigPressable(
                                        onClick = {
                                            when (selectedItem) {
                                                is TextStoryItem -> openTextComposer(selectedItem)
                                                is PhotoStickerItem -> {
                                                    val shapes = PhotoStickerShape.entries
                                                    val nextShape = shapes[(shapes.indexOf(selectedItem.shape) + 1) % shapes.size]
                                                    updateCurrentSlide { s ->
                                                        s.copy(items = s.items.map { if (it.id == selectedItem.id) selectedItem.copy(shape = nextShape) else it })
                                                    }
                                                    showToast("Frame: ${nextShape.label}", Icon3DName.SHAPES)
                                                }
                                                is WidgetStoryItem -> {
                                                    if (selectedItem.widgetType == WidgetType.MUSIC) activeSheet = ActiveSheet.MUSIC
                                                    else editingWidget = selectedItem
                                                }
                                                is EmojiStoryItem -> Unit
                                            }
                                        },
                                        modifier = Modifier.height(30.dp).padding(horizontal = 6.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon3D(Icon3DName.EDIT, size = 15.dp)
                                            Text(editLabel, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                                        }
                                    }
                                    Box(Modifier.width(0.5.dp).height(16.dp).background(colors.separator))
                                }

                                HigPressable(
                                    onClick = {
                                        if (!selectedItem.locked) {
                                            updateCurrentSlide { s ->
                                                s.copy(items = s.items.map { if (it.id == selectedItem.id) it.copyTransform(scale = max(0.35f, it.scale - 0.12f)) else it })
                                            }
                                        }
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) { Icon3D(Icon3DName.MINUS, size = 15.dp) }

                                HigPressable(
                                    onClick = {
                                        if (!selectedItem.locked) {
                                            updateCurrentSlide { s ->
                                                s.copy(items = s.items.map { if (it.id == selectedItem.id) it.copyTransform(scale = min(3.2f, it.scale + 0.12f)) else it })
                                            }
                                        }
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) { Icon3D(Icon3DName.PLUS, size = 15.dp) }

                                HigPressable(
                                    onClick = {
                                        if (currentSlide.items.size > 1) {
                                            val idx = currentSlide.items.indexOfFirst { it.id == selectedItem.id }
                                            val mutable = currentSlide.items.toMutableList()
                                            val moved = mutable.removeAt(idx)
                                            if (idx == mutable.size) {
                                                mutable.add(0, moved)
                                                showToast("Sent to back", Icon3DName.LAYERS)
                                            } else {
                                                mutable.add(moved)
                                                showToast("Brought to front", Icon3DName.LAYERS)
                                            }
                                            updateCurrentSlide { it.copy(items = mutable) }
                                        }
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) { Icon3D(Icon3DName.LAYERS, size = 16.dp) }

                                HigPressable(
                                    onClick = { showItemOpacityBar = !showItemOpacityBar },
                                    modifier = Modifier.size(28.dp)
                                ) { Icon3D(Icon3DName.EYE, size = 16.dp) }

                                HigPressable(
                                    onClick = {
                                        val nextLock = !selectedItem.locked
                                        updateCurrentSlide { s ->
                                            s.copy(items = s.items.map { if (it.id == selectedItem.id) it.copyTransform(locked = nextLock) else it })
                                        }
                                        showToast(if (nextLock) "Layer locked" else "Layer unlocked", if (nextLock) Icon3DName.LOCK else Icon3DName.UNLOCK)
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) { Icon3D(if (selectedItem.locked) Icon3DName.LOCK else Icon3DName.UNLOCK, size = 16.dp) }

                                HigPressable(
                                    onClick = {
                                        val copy = selectedItem.copyTransform(
                                            id = newId("dup"),
                                            xDp = selectedItem.xDp + 18f,
                                            yDp = selectedItem.yDp + 18f,
                                            locked = false
                                        )
                                        updateCurrentSlide { it.copy(items = it.items + copy) }
                                        selectedItemId = copy.id
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) { Icon3D(Icon3DName.COPY, size = 16.dp) }

                                HigPressable(
                                    onClick = {
                                        updateCurrentSlide { s -> s.copy(items = s.items.filterNot { it.id == selectedItem.id }) }
                                        selectedItemId = null
                                        showItemOpacityBar = false
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) { Icon3D(Icon3DName.TRASH, size = 16.dp) }
                            }
                        }

                        // Inline Layer Opacity Popover Pill (Supports Fullscreen Scrub)
                        if (selectedItem != null && showItemOpacityBar && !isDraggingItem) {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 56.dp)
                                    .width(224.dp)
                                    .clip(CircleShape)
                                    .background(colors.bgMaterial)
                                    .border(0.5.dp, colors.separator, CircleShape)
                                    .padding(horizontal = 14.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Opacity", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = colors.textSecondary)
                                HigScrubSlider(
                                    sliderId = "item-opacity",
                                    value = selectedItem.opacity * 100f,
                                    onValueChange = { pct ->
                                        updateCurrentSlide(commitHistory = false) { s ->
                                            s.copy(items = s.items.map {
                                                if (it.id == selectedItem.id) it.copyTransform(opacity = (pct / 100f).coerceIn(0.15f, 1f)) else it
                                            })
                                        }
                                    },
                                    onValueChangeFinished = { updateCurrentSlide(commitHistory = true) { it } },
                                    valueRange = 15f..100f,
                                    activeScrubId = activeScrubSliderId,
                                    onScrubChange = { activeScrubSliderId = it },
                                    modifier = Modifier.weight(1f).height(30.dp)
                                )
                                Text("${(selectedItem.opacity * 100).roundToInt()}%", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = colors.textPrimary)
                            }
                        }

                        // Media Quick Controls Pill (Video Play/Mute, Fit/Fill, Flip, Auto-Match BG, Zoom %, Reset)
                        if (currentSlide.layout == LayoutType.NONE && currentSlide.photo.uriKey != null && !isDraggingItem && !isScrubbing) {
                            val p = currentSlide.photo
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(12.dp)
                                    .clip(CircleShape)
                                    .background(colors.bgMaterial)
                                    .border(0.5.dp, colors.separator, CircleShape)
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (p.mediaType == PsMediaType.VIDEO) {
                                    HigPressable(onClick = {
                                        updateCurrentSlide(commitHistory = false) { it.copy(photo = p.copy(paused = !p.paused)) }
                                    }) {
                                        Icon3D(if (p.paused) Icon3DName.PLAY else Icon3DName.PAUSE, size = 15.dp)
                                    }
                                    HigPressable(onClick = {
                                        updateCurrentSlide(commitHistory = false) { it.copy(photo = p.copy(muted = !p.muted)) }
                                    }) {
                                        Icon3D(if (p.muted) Icon3DName.VOLUME_OFF else Icon3DName.VOLUME_ON, size = 15.dp)
                                    }
                                    Box(Modifier.width(0.5.dp).height(12.dp).background(colors.separator))
                                }

                                HigPressable(onClick = {
                                    val nextFit = if (p.fitMode == PhotoFitMode.CONTAIN) PhotoFitMode.COVER else PhotoFitMode.CONTAIN
                                    updateCurrentSlide { it.copy(photo = p.copy(fitMode = nextFit, xDp = 0f, yDp = 0f, scale = 1f)) }
                                }) {
                                    Text(if (p.fitMode == PhotoFitMode.COVER) "Fill" else "Fit", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                                }
                                Box(Modifier.width(0.5.dp).height(12.dp).background(colors.separator))
                                HigPressable(onClick = {
                                    val nextRot = (p.rotationDeg + 90f) % 360f
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    updateCurrentSlide { it.copy(photo = p.copy(rotationDeg = nextRot)) }
                                    showToast("Rotated ${nextRot.roundToInt()}°", Icon3DName.ROTATE_CCW)
                                }) { Icon3D(Icon3DName.ROTATE_CCW, size = 15.dp) }
                                Box(Modifier.width(0.5.dp).height(12.dp).background(colors.separator))
                                HigPressable(onClick = {
                                    updateCurrentSlide { it.copy(photo = p.copy(flipX = !p.flipX)) }
                                }) { Icon3D(Icon3DName.FLIP_HORIZONTAL, size = 16.dp) }
                                Box(Modifier.width(0.5.dp).height(12.dp).background(colors.separator))
                                Box(
                                    modifier = Modifier
                                        .pointerInput(Unit) {
                                            awaitEachGesture {
                                                awaitFirstDown(requireUnconsumed = false)
                                                isComparingOriginal = true
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                waitForUpOrCancellation()
                                                isComparingOriginal = false
                                            }
                                        }
                                        .padding(2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon3D(Icon3DName.EYE, size = 15.dp, alpha = if (isComparingOriginal) 1f else 0.78f)
                                }
                                Box(Modifier.width(0.5.dp).height(12.dp).background(colors.separator))
                                HigPressable(onClick = ::applyPhotoMatchBackdrop) {
                                    Icon3D(Icon3DName.WAND, size = 15.dp)
                                }
                                Box(Modifier.width(0.5.dp).height(12.dp).background(colors.separator))
                                Text("${(p.scale * 100).roundToInt()}%", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = colors.textSecondary)
                                HigPressable(onClick = {
                                    updateCurrentSlide { it.copy(photo = p.copy(xDp = 0f, yDp = 0f, scale = 1f, rotationDeg = 0f, flipX = false)) }
                                }) {
                                    Text("Reset", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.accent)
                                }
                            }
                        }

                        // Layer 9: Interactive Live Pixel Eyedropper Overlay
                        if (eyedropperTarget != EyedropperTarget.NONE && eyedropperBitmap != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(eyedropperBitmap) {
                                        awaitEachGesture {
                                            val down = awaitFirstDown()
                                            down.consume()
                                            fun sample(pos: Offset) {
                                                eyedropperPos = pos
                                                val bmp = eyedropperBitmap ?: return
                                                val px = ((pos.x / size.width.coerceAtLeast(1)) * bmp.width).toInt().coerceIn(0, bmp.width - 1)
                                                val py = ((pos.y / size.height.coerceAtLeast(1)) * bmp.height).toInt().coerceIn(0, bmp.height - 1)
                                                sampledColorArgb = bmp.getPixel(px, py)
                                            }
                                            sample(down.position)
                                            while (true) {
                                                val ev = awaitPointerEvent()
                                                val ch = ev.changes.firstOrNull() ?: break
                                                if (!ch.pressed) { ch.consume(); break }
                                                ch.consume()
                                                sample(ch.position)
                                            }

                                            val hex = String.format("#%06X", 0xFFFFFF and sampledColorArgb)
                                            customSampledArgb = sampledColorArgb
                                            drawColorArgb = sampledColorArgb
                                            draftTextColorArgb = sampledColorArgb
                                            val target = eyedropperTarget
                                            eyedropperTarget = EyedropperTarget.NONE
                                            eyedropperPos = null
                                            eyedropperBitmap?.let { if (!it.isRecycled) it.recycle() }
                                            eyedropperBitmap = null

                                            when (target) {
                                                EyedropperTarget.BACKGROUND -> {
                                                    setSolidBackdropColor(sampledColorArgb)
                                                    activeSheet = ActiveSheet.BACKGROUND
                                                    showToast("Background: $hex", Icon3DName.PIPETTE)
                                                }
                                                EyedropperTarget.TEXT -> {
                                                    showTextComposer = true
                                                    showToast("Picked $hex", Icon3DName.PIPETTE)
                                                }
                                                EyedropperTarget.DRAW -> {
                                                    if (brushType == BrushType.ERASER) brushType = BrushType.PEN
                                                    isDrawingActive = true
                                                    isDrawingPanelCollapsed = false
                                                    activeSheet = ActiveSheet.DRAW
                                                    showToast("Picked $hex", Icon3DName.PIPETTE)
                                                }
                                                EyedropperTarget.TOAST -> {
                                                    val sel = currentSlide.items.find { it.id == selectedItemId }
                                                    if (sel is TextStoryItem) {
                                                        updateCurrentSlide { s ->
                                                            s.copy(items = s.items.map { if (it.id == sel.id) sel.copy(colorArgb = sampledColorArgb) else it })
                                                        }
                                                    }
                                                    showToast("Picked $hex", Icon3DName.PIPETTE)
                                                }
                                                EyedropperTarget.NONE -> Unit
                                            }
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .padding(top = 12.dp)
                                        .clip(CircleShape)
                                        .background(colors.bgMaterial)
                                        .border(0.5.dp, colors.separator, CircleShape)
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("Drag to pick color", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.textPrimary)
                                    HigPressable(onClick = ::cancelEyedropper) {
                                        Text("Cancel", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.accent)
                                    }
                                }

                                eyedropperPos?.let { pos ->
                                    Box(
                                        modifier = Modifier
                                            .offset {
                                                IntOffset((pos.x - 29.dp.toPx()).roundToInt(), (pos.y - 78.dp.toPx()).roundToInt())
                                            }
                                            .size(58.dp)
                                            .shadow(10.dp, CircleShape)
                                            .clip(CircleShape)
                                            .background(Color(sampledColorArgb))
                                            .border(3.dp, Color.White, CircleShape)
                                    )
                                }
                            }
                        }
                    }
                }

                // --------------------------------------------------------------
                // BOTTOM MOBILE CREATIVE DOCK (7 POST TOOLS, ZERO BACKGROUNDS)
                // --------------------------------------------------------------
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(chromeAlpha)
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BottomDockTab("Caption", Icon3DName.FILE_TEXT, activeSheet == ActiveSheet.CAPTION && !isScrubbing) {
                        closeAllSheets()
                        selectedItemId = null
                        activeSheet = ActiveSheet.CAPTION
                    }
                    BottomDockTab("Text", Icon3DName.TYPE, false) {
                        selectedItemId = null
                        openTextComposer()
                    }
                    BottomDockTab("Stickers", Icon3DName.STICKERS, activeSheet == ActiveSheet.STICKERS && !isScrubbing) {
                        closeAllSheets()
                        selectedItemId = null
                        activeSheet = ActiveSheet.STICKERS
                    }
                    BottomDockTab("Draw", Icon3DName.PEN_TOOL, isDrawingActive && !isScrubbing) {
                        closeAllSheets()
                        selectedItemId = null
                        isDrawingActive = true
                        isDrawingPanelCollapsed = false
                        activeSheet = ActiveSheet.DRAW
                    }
                    BottomDockTab("Collage", Icon3DName.LAYOUT_GRID, activeSheet == ActiveSheet.LAYOUT && !isScrubbing) {
                        closeAllSheets()
                        selectedItemId = null
                        activeSheet = ActiveSheet.LAYOUT
                    }
                    BottomDockTab("Adjust", Icon3DName.SLIDERS_HORIZONTAL, activeSheet == ActiveSheet.FILTERS && !isScrubbing) {
                        closeAllSheets()
                        selectedItemId = null
                        activeSheet = ActiveSheet.FILTERS
                    }
                    BottomDockTab("Audio", Icon3DName.MUSIC, activeSheet == ActiveSheet.MUSIC && !isScrubbing) {
                        closeAllSheets()
                        selectedItemId = null
                        activeSheet = ActiveSheet.MUSIC
                    }
                }
            }

            // ==================================================================
            // SHEET BACKDROP (Fades out while scrubbing any slider knob)
            // ==================================================================
            val showSheetBackdrop = activeSheet != ActiveSheet.NONE && activeSheet != ActiveSheet.DRAW && !isScrubbing
            AnimatedVisibility(
                visible = showSheetBackdrop,
                enter = fadeIn(tween(200)),
                exit = fadeOut(tween(160))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.28f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = ::closeAllSheets
                        )
                )
            }

            // ==================================================================
            // ANIMATED APPLE HIG BOTTOM SHEETS (SUPPORT FULLSCREEN SLIDER SCRUB)
            // ==================================================================
            AnimatedVisibility(
                visible = activeSheet != ActiveSheet.NONE,
                enter = slideInVertically(initialOffsetY = { it }, animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
                exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(220)),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                val sheetShape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 500.dp)
                        .then(
                            if (isScrubbing) Modifier
                            else Modifier
                                .shadow(20.dp, sheetShape)
                                .clip(sheetShape)
                                .background(colors.bgMaterialHeavy)
                                .border(0.5.dp, colors.separator, sheetShape)
                        )
                        .navigationBarsPadding()
                        .imePadding()
                        .pointerInput(activeSheet, isScrubbing) {
                            if (isScrubbing) return@pointerInput
                            var dragSum = 0f
                            detectDragGestures(
                                onDragStart = { dragSum = 0f },
                                onDragEnd = {
                                    if (dragSum > 140f) {
                                        if (activeSheet == ActiveSheet.DRAW && isDrawingActive) {
                                            activeSheet = ActiveSheet.NONE
                                            isDrawingPanelCollapsed = true
                                        } else {
                                            closeAllSheets()
                                        }
                                    }
                                }
                            ) { _, dragAmount -> dragSum += dragAmount.y }
                        }
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    // Sheet Grabber Handle (hidden while scrubbing)
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .alpha(chromeAlpha)
                            .width(40.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(colors.bgSurfaceTertiary)
                    )
                    Spacer(Modifier.height(12.dp))

                    when (activeSheet) {
                        ActiveSheet.STICKERS -> StickersAndWidgetsSheet(
                            onClose = ::closeAllSheets,
                            onAddPhotoSticker = {
                                stickerPhotoMultiPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onAddWidget = { type ->
                                val nowStr = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
                                val dateStr = SimpleDateFormat("MMM dd yyyy", Locale.US).format(Date()).uppercase()
                                val item = when (type) {
                                    WidgetType.POLL -> WidgetStoryItem(widgetType = type, question = "Which aesthetic wins?", optA = "Light HIG", optB = "Dark Mode")
                                    WidgetType.SLIDER -> WidgetStoryItem(widgetType = type, prompt = "How good is this vibe?", emoji = "🔥", sliderValue = 72)
                                    WidgetType.QUIZ -> WidgetStoryItem(widgetType = type, question = "Guess the city!", quizOpts = listOf("Cupertino", "Tokyo", "Bengaluru"), correctIndex = 0)
                                    WidgetType.COUNTDOWN -> WidgetStoryItem(widgetType = type, title = "LAUNCH DAY", days = "03", hours = "14", mins = "28")
                                    WidgetType.QUESTION -> WidgetStoryItem(widgetType = type, prompt = "Ask me anything...")
                                    WidgetType.ADD_YOURS -> WidgetStoryItem(widgetType = type, prompt = "Show your current view 📸")
                                    WidgetType.MENTION -> WidgetStoryItem(widgetType = type, handle = "@DESIGNER")
                                    WidgetType.HASHTAG -> WidgetStoryItem(widgetType = type, tag = "#DESIGN")
                                    WidgetType.LINK -> WidgetStoryItem(widgetType = type, linkLabel = "apple.com/design")
                                    WidgetType.LOCATION -> WidgetStoryItem(widgetType = type, place = "BENGALURU, IN")
                                    WidgetType.WEATHER -> WidgetStoryItem(widgetType = type, temp = "24°C", cond = "SUNNY")
                                    WidgetType.TIME -> WidgetStoryItem(widgetType = type, timeText = nowStr)
                                    WidgetType.DATE -> WidgetStoryItem(widgetType = type, dateText = dateStr)
                                    WidgetType.NOTIFY -> WidgetStoryItem(widgetType = type, notifyLabel = "Notify me for new drops")
                                    WidgetType.MUSIC -> WidgetStoryItem(widgetType = type)
                                }
                                updateCurrentSlide { it.copy(items = it.items + item) }
                                selectedItemId = item.id
                                closeAllSheets()
                            },
                            onAddEmoji = { em ->
                                val item = EmojiStoryItem(emoji = em)
                                updateCurrentSlide { it.copy(items = it.items + item) }
                                selectedItemId = item.id
                                closeAllSheets()
                            }
                        )

                        ActiveSheet.DRAW -> MarkupDrawSheet(
                            brush = brushType,
                            colorArgb = drawColorArgb,
                            customArgb = customSampledArgb,
                            emoji = drawEmoji,
                            sizeDp = drawSizeDp,
                            canUndoStroke = currentSlide.strokes.isNotEmpty(),
                            activeScrubId = activeScrubSliderId,
                            onScrubChange = { activeScrubSliderId = it },
                            onBrushChange = { brushType = it },
                            onColorChange = {
                                drawColorArgb = it
                                if (brushType == BrushType.ERASER) brushType = BrushType.PEN
                            },
                            onEmojiChange = {
                                drawEmoji = it
                                showToast("Brush: $it", Icon3DName.SPARKLES)
                            },
                            onSizeChange = { drawSizeDp = it },
                            onPickEyedropper = { startEyedropper(EyedropperTarget.DRAW) },
                            onUndoStroke = {
                                if (currentSlide.strokes.isNotEmpty()) {
                                    updateCurrentSlide { it.copy(strokes = it.strokes.dropLast(1)) }
                                }
                            },
                            onCollapse = {
                                activeSheet = ActiveSheet.NONE
                                isDrawingPanelCollapsed = true
                            },
                            onClear = { updateCurrentSlide { it.copy(strokes = emptyList()) } },
                            onDone = ::closeAllSheets
                        )

                        ActiveSheet.LAYOUT -> CreateCollageSheet(
                            slide = currentSlide,
                            activeScrubId = activeScrubSliderId,
                            onScrubChange = { activeScrubSliderId = it },
                            onPickPhotosForCollage = {
                                createCollageMultiPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onShuffle = {
                                if (currentSlide.layout == LayoutType.NONE) {
                                    showToast("Pick a collage grid first", Icon3DName.INFO)
                                } else {
                                    val filled = currentSlide.layoutImages.entries.sortedBy { it.key }.map { it.value }
                                    if (filled.size < 2) {
                                        showToast("Add at least 2 photos to shuffle", Icon3DName.INFO)
                                    } else {
                                        val shuffled = filled.shuffled()
                                        updateCurrentSlide { s ->
                                            s.copy(layoutImages = shuffled.mapIndexed { idx, m -> idx to m }.toMap())
                                        }
                                        selectedCollageCell = null
                                        showToast("Shuffled collage photos", Icon3DName.SHUFFLE)
                                    }
                                }
                            },
                            onSelectLayout = { layout ->
                                updateCurrentSlide { it.copy(layout = layout) }
                                selectedCollageCell = null
                                showToast(
                                    if (layout == LayoutType.NONE) "Single frame mode" else "Collage: ${layout.label}",
                                    Icon3DName.LAYOUT_GRID
                                )
                            },
                            onGapChange = { gap ->
                                updateCurrentSlide(commitHistory = false) { s ->
                                    val nextLayout = if (s.layout == LayoutType.NONE) LayoutType.GRID_4 else s.layout
                                    s.copy(layout = nextLayout, collageGapDp = gap)
                                }
                            },
                            onRadiusChange = { rad ->
                                updateCurrentSlide(commitHistory = false) { s ->
                                    val nextLayout = if (s.layout == LayoutType.NONE) LayoutType.GRID_4 else s.layout
                                    s.copy(layout = nextLayout, collageRadiusDp = rad)
                                }
                            },
                            onCommitHistory = { updateCurrentSlide(commitHistory = true) { it } },
                            onBorderModeChange = { mode ->
                                updateCurrentSlide { s ->
                                    val nextLayout = if (s.layout == LayoutType.NONE) LayoutType.GRID_4 else s.layout
                                    s.copy(layout = nextLayout, collageBorderMode = mode)
                                }
                            },
                            onFrameSelected = { frame ->
                                updateCurrentSlide { it.copy(frame = frame) }
                                showToast(if (frame == PostFrameType.NONE) "Frame removed" else "Frame: ${frame.label}", Icon3DName.FRAME)
                            },
                            onClose = ::closeAllSheets
                        )

                        ActiveSheet.FILTERS -> FiltersAdjustSheet(
                            filters = currentSlide.filters,
                            previewBitmap = blurSourceBmp,
                            backdrop = getSlideBackdrop(currentSlide),
                            activeScrubId = activeScrubSliderId,
                            isComparingOriginal = isComparingOriginal,
                            onCompareHold = { holding -> isComparingOriginal = holding },
                            onAutoEnhance = {
                                scope.launch {
                                    val balanced = withContext(Dispatchers.Default) {
                                        computeAutoBalanceFilter(blurSourceBmp, currentSlide.filters)
                                    }
                                    updateCurrentSlide { it.copy(filters = balanced) }
                                    try { SoundManager.playReaction() } catch (_: Throwable) {}
                                    showToast("Applied Auto Enhance", Icon3DName.SPARKLES)
                                }
                            },
                            onScrubChange = { activeScrubSliderId = it },
                            onPresetSelected = { preset ->
                                updateCurrentSlide {
                                    it.copy(
                                        filters = it.filters.copy(
                                            preset = preset.name,
                                            brightness = preset.brightness,
                                            contrast = preset.contrast,
                                            saturate = preset.saturate,
                                            sepia = preset.sepia,
                                            grayscale = preset.grayscale,
                                            vignette = preset.vignette
                                        )
                                    )
                                }
                            },
                            onFilterChanged = { newFilters ->
                                updateCurrentSlide(commitHistory = false) { it.copy(filters = newFilters) }
                            },
                            onCommitHistory = { updateCurrentSlide(commitHistory = true) { it } },
                            onReset = {
                                updateCurrentSlide { it.copy(filters = FilterState()) }
                                showToast("Adjustments reset", Icon3DName.ROTATE_CCW)
                            },
                            onClose = ::closeAllSheets
                        )

                        ActiveSheet.MUSIC -> SoundtrackSheet(
                            activeMusicTitle = currentSlide.items.filterIsInstance<WidgetStoryItem>()
                                .firstOrNull { it.widgetType == WidgetType.MUSIC }?.musicTitle,
                            onBrowseLibrary = {
                                closeAllSheets()
                                showMusicPickerModal = true
                            },
                            onSelectTrack = { track ->
                                scope.launch { playAmbientChordAudio(track.freq) }
                                val musicWidget = WidgetStoryItem(
                                    widgetType = WidgetType.MUSIC,
                                    musicTitle = track.title,
                                    musicArtist = track.artist,
                                    musicFreq = track.freq,
                                    yDp = -150f
                                )
                                updateCurrentSlide { s ->
                                    val filtered = s.items.filterNot { it is WidgetStoryItem && it.widgetType == WidgetType.MUSIC }
                                    s.copy(items = filtered + musicWidget)
                                }
                                closeAllSheets()
                                showToast("Added \"${track.title}\"", Icon3DName.MUSIC)
                            },
                            onRemoveMusic = {
                                updateCurrentSlide { s ->
                                    s.copy(items = s.items.filterNot { it is WidgetStoryItem && it.widgetType == WidgetType.MUSIC })
                                }
                                selectedOscellionTrackId = null
                                closeAllSheets()
                                showToast("Soundtrack removed", Icon3DName.MUSIC)
                            },
                            onClose = ::closeAllSheets
                        )

                        ActiveSheet.MULTI_MEDIA -> MultiMediaSelectionSheet(
                            queue = multiMediaQueue,
                            selectedIds = selectedMultiMediaIds,
                            focusedId = focusedMultiMediaId,
                            bitmapCache = bitmapCache,
                            onAddMore = {
                                appendToMultiMediaQueue = true
                                mediaMultiPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                            },
                            onToggleItem = { id ->
                                focusedMultiMediaId = id
                                if (id in selectedMultiMediaIds) selectedMultiMediaIds.remove(id)
                                else selectedMultiMediaIds.add(id)
                            },
                            onSelectAll = {
                                selectedMultiMediaIds.clear()
                                selectedMultiMediaIds.addAll(multiMediaQueue.map { it.id })
                            },
                            onClearSelection = { selectedMultiMediaIds.clear() },
                            onMoveFocused = { delta ->
                                val fId = focusedMultiMediaId ?: return@MultiMediaSelectionSheet
                                val idx = multiMediaQueue.indexOfFirst { it.id == fId }
                                val target = idx + delta
                                if (idx != -1 && target in 0 until multiMediaQueue.size) {
                                    val tmp = multiMediaQueue[target]
                                    multiMediaQueue[target] = multiMediaQueue[idx]
                                    multiMediaQueue[idx] = tmp
                                    val sIdx = selectedMultiMediaIds.indexOf(fId)
                                    val sTarget = sIdx + delta
                                    if (sIdx != -1 && sTarget in 0 until selectedMultiMediaIds.size) {
                                        val sTmp = selectedMultiMediaIds[sTarget]
                                        selectedMultiMediaIds[sTarget] = selectedMultiMediaIds[sIdx]
                                        selectedMultiMediaIds[sIdx] = sTmp
                                    }
                                }
                            },
                            onRemoveFocused = {
                                val fId = focusedMultiMediaId ?: return@MultiMediaSelectionSheet
                                multiMediaQueue.removeAll { it.id == fId }
                                selectedMultiMediaIds.remove(fId)
                                focusedMultiMediaId = multiMediaQueue.firstOrNull()?.id
                            },
                            onApplyAsCarousel = {
                                val selected = selectedMultiMediaIds.mapNotNull { id -> multiMediaQueue.find { it.id == id } }.toMutableList()
                                if (selected.isNotEmpty()) {
                                    var inserted = 0
                                    var targetIdx = currentSlideIndex
                                    if (isSlideEmpty(currentSlide)) {
                                        val first = selected.removeAt(0)
                                        updateCurrentSlide {
                                            it.copy(
                                                layout = LayoutType.NONE,
                                                photo = PhotoState(uriKey = first.uriKey, thumbKey = first.thumbKey, mediaType = first.mediaType)
                                            )
                                        }
                                        inserted++
                                    }
                                    val slots = (MAX_POST_SLIDES - slides.size).coerceAtLeast(0)
                                    val newSlides = selected.take(slots).map { e ->
                                        StorySlide(photo = PhotoState(uriKey = e.uriKey, thumbKey = e.thumbKey, mediaType = e.mediaType))
                                    }
                                    if (newSlides.isNotEmpty()) {
                                        slides.addAll(currentSlideIndex + 1, newSlides)
                                        newSlides.forEach(::ensureHistoryForSlide)
                                        if (inserted == 0) targetIdx = currentSlideIndex + 1
                                        inserted += newSlides.size
                                    }
                                    currentSlideIndex = targetIdx.coerceIn(0, slides.lastIndex)
                                    closeAllSheets()
                                    showToast("Added $inserted carousel slide${if (inserted > 1) "s" else ""}", Icon3DName.LAYERS)
                                }
                            },
                            onApplyAsCollage = {
                                val imgs = selectedMultiMediaIds.mapNotNull { id -> multiMediaQueue.find { it.id == id } }
                                    .filter { it.mediaType == PsMediaType.IMAGE }.take(9)
                                if (imgs.size >= 2) {
                                    updateCurrentSlide {
                                        it.copy(
                                            layout = autoPickCollageLayout(imgs.size),
                                            layoutImages = imgs.mapIndexed { i, e -> i to CollageCellMedia(e.thumbKey) }.toMap()
                                        )
                                    }
                                    closeAllSheets()
                                    showToast("Created ${imgs.size}-photo collage", Icon3DName.LAYOUT_GRID)
                                }
                            },
                            onApplyAsStickers = {
                                val imgs = selectedMultiMediaIds.mapNotNull { id -> multiMediaQueue.find { it.id == id } }
                                    .filter { it.mediaType == PsMediaType.IMAGE }
                                if (imgs.isNotEmpty()) {
                                    val created = imgs.mapIndexed { idx, e ->
                                        val off = (idx - (imgs.size - 1) / 2f) * 26f
                                        PhotoStickerItem(
                                            uriKey = e.thumbKey,
                                            xDp = off,
                                            yDp = off * 0.7f,
                                            rotation = (if (idx % 2 == 0) -1f else 1f) * idx * 3f
                                        )
                                    }
                                    updateCurrentSlide { it.copy(items = it.items + created) }
                                    closeAllSheets()
                                    showToast("Added ${created.size} photo sticker${if (created.size > 1) "s" else ""}", Icon3DName.IMAGES)
                                }
                            },
                            onClose = ::closeAllSheets
                        )

                        ActiveSheet.ASPECT -> AspectRatioSheet(
                            selectedRatio = postMeta.aspectRatio,
                            onSelectRatio = { ratio ->
                                postMeta = postMeta.copy(aspectRatio = ratio)
                                closeAllSheets()
                                showToast("Aspect Ratio: ${ratio.label} (${ratio.title})", Icon3DName.ASPECT_RATIO)
                            },
                            onClose = ::closeAllSheets
                        )

                        ActiveSheet.CAPTION -> PostCaptionSheet(
                            metadata = postMeta,
                            slideIndex = currentSlideIndex,
                            slideAltText = currentSlide.altText,
                            onMetadataChange = { postMeta = it },
                            onSlideAltChange = { alt -> updateCurrentSlide(commitHistory = false) { it.copy(altText = alt) } },
                            onDone = ::closeAllSheets
                        )

                        ActiveSheet.BACKGROUND -> BackgroundOptionsSheet(
                            slide = currentSlide,
                            hasMediaForBlur = blurSourceBmp != null,
                            customBgArgb = customBgArgb,
                            activeScrubId = activeScrubSliderId,
                            onScrubChange = { activeScrubSliderId = it },
                            onSelectBlurPreset = { presetAmount ->
                                if (presetAmount == null) {
                                    updateCurrentSlide { it.copy(bgBlur = it.bgBlur.copy(enabled = false)) }
                                } else if (blurSourceBmp == null) {
                                    showToast("Add a photo first to blur background", Icon3DName.INFO)
                                } else {
                                    updateCurrentSlide { it.copy(bgBlur = it.bgBlur.copy(enabled = true, amountDp = presetAmount)) }
                                }
                            },
                            onBlurAmountChange = { amt ->
                                if (blurSourceBmp != null) {
                                    updateCurrentSlide(commitHistory = false) { it.copy(bgBlur = it.bgBlur.copy(enabled = true, amountDp = amt)) }
                                }
                            },
                            onDimChange = { dim ->
                                if (blurSourceBmp != null) {
                                    updateCurrentSlide(commitHistory = false) { it.copy(bgBlur = it.bgBlur.copy(enabled = true, dimPercent = dim)) }
                                }
                            },
                            onCommitHistory = { updateCurrentSlide(commitHistory = true) { it } },
                            onPickEyedropper = { startEyedropper(EyedropperTarget.BACKGROUND) },
                            onSelectSolidColor = ::setSolidBackdropColor,
                            onSelectGradient = { idx ->
                                updateCurrentSlide {
                                    it.copy(
                                        bgBlur = it.bgBlur.copy(enabled = false),
                                        customBackdrop = null,
                                        backdropIndex = idx
                                    )
                                }
                            },
                            onMatchPhoto = ::applyPhotoMatchBackdrop,
                            onClose = ::closeAllSheets
                        )

                        ActiveSheet.SHARE -> ShareExportSheet(
                            audience = audience,
                            aspectRatio = postMeta.aspectRatio,
                            slideCount = slides.size,
                            isExporting = isExporting,
                            onAudienceChange = { audience = it },
                            onSavePng = {
                                if (isExporting) return@ShareExportSheet
                                isExporting = true
                                val ratio = postMeta.aspectRatio
                                val stageWdp = with(density) { stageSizePx.width.toDp().value }.coerceAtLeast(180f)
                                val stageHdp = with(density) { stageSizePx.height.toDp().value }.coerceAtLeast(180f)
                                scope.launch {
                                    val saved = withContext(Dispatchers.IO) {
                                        val bmp = renderCompositeBitmap(currentSlide, bitmapCache, ratio.outW, ratio.outH, stageWdp, stageHdp)
                                        saveBitmapToGallery(context, bmp, "post-slide-${currentSlideIndex + 1}-${System.currentTimeMillis()}.png")
                                    }
                                    isExporting = false
                                    closeAllSheets()
                                    if (saved) showToast("Saved ${ratio.outW}×${ratio.outH} PNG", Icon3DName.DOWNLOAD)
                                    else showToast("Could not save PNG", Icon3DName.ALERT)
                                }
                            },
                            onSaveAllSlides = {
                                if (isExporting) return@ShareExportSheet
                                isExporting = true
                                val ratio = postMeta.aspectRatio
                                val stageWdp = with(density) { stageSizePx.width.toDp().value }.coerceAtLeast(180f)
                                val stageHdp = with(density) { stageSizePx.height.toDp().value }.coerceAtLeast(180f)
                                val snapshot = slides.toList()
                                scope.launch {
                                    val savedCount = withContext(Dispatchers.IO) {
                                        var count = 0
                                        snapshot.forEachIndexed { idx, s ->
                                            val bmp = renderCompositeBitmap(s, bitmapCache, ratio.outW, ratio.outH, stageWdp, stageHdp)
                                            if (saveBitmapToGallery(context, bmp, "post-slide-${idx + 1}-${System.currentTimeMillis()}.png")) count++
                                        }
                                        count
                                    }
                                    isExporting = false
                                    closeAllSheets()
                                    showToast("Saved $savedCount of ${snapshot.size} slides to Gallery", Icon3DName.DOWNLOAD)
                                }
                            },
                            onCopyCaption = {
                                val parts = buildList {
                                    if (postMeta.caption.isNotBlank()) add(postMeta.caption.trim())
                                    if (postMeta.location.isNotBlank()) add("📍 ${postMeta.location.trim()}")
                                    if (postMeta.tags.isNotBlank()) add("Tagged: ${postMeta.tags.trim()}")
                                }
                                val text = parts.joinToString("\n\n").ifEmpty { "Post Studio Draft" }
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("Post Caption", text))
                                showToast("Caption & tags copied", Icon3DName.COPY)
                            },
                            onSystemShare = {
                                if (isExporting) return@ShareExportSheet
                                isExporting = true
                                val ratio = postMeta.aspectRatio
                                val stageWdp = with(density) { stageSizePx.width.toDp().value }.coerceAtLeast(180f)
                                val stageHdp = with(density) { stageSizePx.height.toDp().value }.coerceAtLeast(180f)
                                val snapshot = slides.toList()
                                scope.launch {
                                    val shared = withContext(Dispatchers.IO) {
                                        val bitmaps = snapshot.map { s ->
                                            renderCompositeBitmap(s, bitmapCache, ratio.outW, ratio.outH, stageWdp, stageHdp)
                                        }
                                        shareBitmapsViaIntent(context, bitmaps, postMeta.caption.trim())
                                    }
                                    isExporting = false
                                    closeAllSheets()
                                    if (!shared) showToast("Configure FileProvider to share", Icon3DName.INFO)
                                }
                            },
                            onClose = ::closeAllSheets
                        )

                        ActiveSheet.NONE -> Unit
                    }
                }
            }

            // ==================================================================
            // FULLSCREEN TYPOGRAPHY COMPOSER OVERLAY
            // ==================================================================
            if (showTextComposer) {
                TextComposerOverlay(
                    text = draftText,
                    font = draftFont,
                    colorArgb = draftTextColorArgb,
                    customArgb = customSampledArgb,
                    bgMode = draftBgMode,
                    align = draftAlign,
                    sizeSp = draftSizeSp,
                    anim = draftAnim,
                    activeScrubId = activeScrubSliderId,
                    onScrubChange = { activeScrubSliderId = it },
                    onTextChange = { draftText = it },
                    onFontChange = { draftFont = it },
                    onColorChange = { draftTextColorArgb = it },
                    onBgModeCycle = {
                        val all = TextBgMode.entries
                        draftBgMode = all[(all.indexOf(draftBgMode) + 1) % all.size]
                    },
                    onAlignCycle = {
                        val all = TextAlignmentMode.entries
                        draftAlign = all[(all.indexOf(draftAlign) + 1) % all.size]
                    },
                    onAnimCycle = {
                        val all = TextAnimStyle.entries
                        draftAnim = all[(all.indexOf(draftAnim) + 1) % all.size]
                    },
                    onSizeChange = { draftSizeSp = it },
                    onPickEyedropper = { startEyedropper(EyedropperTarget.TEXT) },
                    onDone = {
                        val content = draftText.trim()
                        showTextComposer = false
                        activeScrubSliderId = null
                        if (content.isNotEmpty()) {
                            val existingId = editingTextId
                            if (existingId != null) {
                                updateCurrentSlide { s ->
                                    s.copy(
                                        items = s.items.map {
                                            if (it.id == existingId && it is TextStoryItem) {
                                                it.copy(
                                                    text = content, font = draftFont, colorArgb = draftTextColorArgb,
                                                    bgMode = draftBgMode, align = draftAlign, sizeSp = draftSizeSp, anim = draftAnim
                                                )
                                            } else it
                                        }
                                    )
                                }
                                lastAnimatedItemId = existingId
                            } else {
                                val created = TextStoryItem(
                                    text = content, font = draftFont, colorArgb = draftTextColorArgb,
                                    bgMode = draftBgMode, align = draftAlign, sizeSp = draftSizeSp, anim = draftAnim
                                )
                                updateCurrentSlide { it.copy(items = it.items + created) }
                                selectedItemId = created.id
                                lastAnimatedItemId = created.id
                            }
                        }
                        editingTextId = null
                    }
                )
            }

            // ==================================================================
            // WIDGET CUSTOMIZATION DIALOG
            // ==================================================================
            editingWidget?.let { widget ->
                WidgetEditDialog(
                    widget = widget,
                    onDismiss = { editingWidget = null },
                    onSave = { updated ->
                        updateCurrentSlide { s ->
                            s.copy(items = s.items.map { if (it.id == updated.id) updated else it })
                        }
                        editingWidget = null
                    }
                )
            }

            // ==================================================================
            // INTERACTIVE FEED POST & CAROUSEL PREVIEW MODAL
            // ==================================================================
            if (showPreviewPlayer) {
                PostPreviewModal(
                    slides = slides.toList(),
                    initialSlideIndex = currentSlideIndex,
                    audience = audience,
                    postMeta = postMeta,
                    bitmapCache = bitmapCache,
                    stageWdp = with(density) { stageSizePx.width.toDp().value }.coerceAtLeast(180f),
                    stageHdp = with(density) { stageSizePx.height.toDp().value }.coerceAtLeast(180f),
                    onPlayChord = { freq -> scope.launch { playAmbientChordAudio(freq) } },
                    onToast = ::showToast,
                    onClose = { showPreviewPlayer = false }
                )
            }

            if (showMusicPickerModal) {
                com.chroma.studio.ui.components.StoryMusicPickerModal(
                    isOpen = true,
                    initialTrackId = selectedOscellionTrackId,
                    headerTitle = "Add Soundtrack",
                    onDismiss = { showMusicPickerModal = false },
                    onClipConfirmed = { picked ->
                        selectedOscellionTrackId = picked.trackId
                        val musicWidget = WidgetStoryItem(
                            widgetType = WidgetType.MUSIC,
                            musicTitle = picked.title,
                            musicArtist = picked.artist,
                            yDp = -150f
                        )
                        updateCurrentSlide { s ->
                            val filtered = s.items.filterNot { it is WidgetStoryItem && it.widgetType == WidgetType.MUSIC }
                            s.copy(items = filtered + musicWidget)
                        }
                        onMusicSelected?.invoke(picked)
                        showMusicPickerModal = false
                        try { SoundManager.playReaction() } catch (_: Throwable) {}
                        showToast("Added \"${picked.title}\"", Icon3DName.MUSIC)
                    }
                )
            }

            // ==================================================================
            // APPLE HIG FLOATING TOAST PILL
            // ==================================================================
            AnimatedVisibility(
                visible = toastMsg != null,
                enter = fadeIn(tween(200)) + slideInVertically(initialOffsetY = { -it }),
                exit = fadeOut(tween(200)) + slideOutVertically(targetOffsetY = { -it }),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 52.dp)
            ) {
                Row(
                    modifier = Modifier
                        .shadow(12.dp, CircleShape)
                        .clip(CircleShape)
                        .background(colors.bgMaterial)
                        .border(0.5.dp, colors.separator, CircleShape)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon3D(toastIcon, size = 18.dp)
                    Text(toastMsg.orEmpty(), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.textPrimary)
                }
            }
        }
    }
}

/* ==============================================================================
   7. SUB-COMPONENTS: DOCK TAB, COLLAGE GRID, GRAIN, FRAMES, OBJECTS & WIDGETS
   ============================================================================== */

@Composable
private fun RowScope.BottomDockTab(
    label: String,
    icon: Icon3DName,
    active: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalHigColors.current
    val liftScale by animateFloatAsState(if (active) 1.10f else 1f, spring(stiffness = Spring.StiffnessMediumLow), label = "dockScale")
    HigPressable(
        onClick = onClick,
        modifier = Modifier.weight(1f).padding(vertical = 4.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Icon3D(icon = icon, size = 21.dp, alpha = if (active) 1f else 0.9f, modifier = Modifier.scale(liftScale))
            Text(
                text = label,
                fontSize = 10.sp,
                maxLines = 1,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                color = if (active) colors.accent else colors.textSecondary
            )
        }
    }
}

@Composable
private fun CollageLayoutGridLayer(
    slide: StorySlide,
    bitmapCache: Map<String, Bitmap>,
    colorFilter: ColorFilter,
    selectedCell: Int?,
    swapSourceCell: Int?,
    isDrawingActive: Boolean,
    onCellTap: (Int) -> Unit,
    onCellPan: (cellIdx: Int, ox: Float, oy: Float, commit: Boolean) -> Unit,
    onCellDoubleTap: (Int) -> Unit
) {
    val tpl = slide.layout.template ?: return
    val colors = LocalHigColors.current
    val density = LocalDensity.current

    var preApi31BlurredCells by remember { mutableStateOf<Map<Int, Bitmap>>(emptyMap()) }
    LaunchedEffect(slide.layoutImages, slide.filters.blurDp, bitmapCache.size) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && slide.filters.blurDp > 0.5f) {
            val blurRadius = slide.filters.blurDp.roundToInt()
            preApi31BlurredCells = withContext(Dispatchers.Default) {
                buildMap {
                    slide.layoutImages.forEach { (idx, media) ->
                        val src = bitmapCache[media.uriKey] ?: return@forEach
                        put(idx, createBlurredBitmap(src, blurRadius, maxDimension = 380))
                    }
                }
            }
        } else {
            preApi31BlurredCells = emptyMap()
        }
    }

    val bgCol = when (slide.collageBorderMode) {
        CollageBorderMode.WHITE -> Color.White
        CollageBorderMode.BLACK -> Color.Black
        CollageBorderMode.BACKDROP -> Color.Transparent
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(bgCol)
    ) {
        val gapPx = with(density) { slide.collageGapDp.dp.toPx() }
        val radDp = slide.collageRadiusDp.dp
        val wPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val hPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val pad = gapPx
        val unitW = (wPx - pad * 2f - gapPx * (tpl.cols - 1)) / tpl.cols
        val unitH = (hPx - pad * 2f - gapPx * (tpl.rows - 1)) / tpl.rows

        tpl.cells.forEachIndexed { idx, spec ->
            val xPx = pad + spec.c * (unitW + gapPx)
            val yPx = pad + spec.r * (unitH + gapPx)
            val cellWPx = spec.cs * unitW + (spec.cs - 1) * gapPx
            val cellHPx = spec.rs * unitH + (spec.rs - 1) * gapPx
            val cellWDp = with(density) { cellWPx.toDp() }
            val cellHDp = with(density) { cellHPx.toDp() }

            val cellMedia = slide.layoutImages[idx]
            val bmp = preApi31BlurredCells[idx] ?: cellMedia?.uriKey?.let { bitmapCache[it] }
            val imgBmp = remember(bmp) { bmp?.asImageBitmap() }
            var lastCellTapMs by remember(slide.id, idx) { mutableStateOf(0L) }

            val isSelected = selectedCell == idx
            val isSwapTarget = swapSourceCell != null && swapSourceCell != idx
            val borderCol = when {
                isSwapTarget -> colors.semanticGreen
                isSelected -> colors.accent
                else -> Color.Transparent
            }

            Box(
                modifier = Modifier
                    .offset { IntOffset(xPx.roundToInt(), yPx.roundToInt()) }
                    .size(width = cellWDp, height = cellHDp)
                    .clip(RoundedCornerShape(radDp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .then(
                        if (isSelected || isSwapTarget) Modifier.border(2.5.dp, borderCol, RoundedCornerShape(radDp))
                        else Modifier
                    )
                    .pointerInput(idx, cellMedia, isDrawingActive, swapSourceCell) {
                        if (isDrawingActive) return@pointerInput
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            down.consume()
                            if (cellMedia == null) {
                                while (true) {
                                    val ev = awaitPointerEvent()
                                    if (ev.changes.none { it.pressed }) break
                                }
                                onCellTap(idx)
                                return@awaitEachGesture
                            }

                            var moved = false
                            var totalDx = 0f
                            var totalDy = 0f
                            val origOx = cellMedia.oxPercent
                            val origOy = cellMedia.oyPercent
                            while (true) {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull() ?: break
                                if (!ch.pressed) { ch.consume(); break }
                                val d = ch.position - ch.previousPosition
                                totalDx += d.x
                                totalDy += d.y
                                if (hypot(totalDx.toDouble(), totalDy.toDouble()) > 4.0) moved = true
                                if (moved) {
                                    ch.consume()
                                    val nextOx = (origOx - (totalDx / cellWPx.coerceAtLeast(40f)) * 100f).coerceIn(-50f, 50f)
                                    val nextOy = (origOy - (totalDy / cellHPx.coerceAtLeast(40f)) * 100f).coerceIn(-50f, 50f)
                                    onCellPan(idx, nextOx, nextOy, false)
                                }
                            }
                            if (moved) {
                                val nextOx = (origOx - (totalDx / cellWPx.coerceAtLeast(40f)) * 100f).coerceIn(-50f, 50f)
                                val nextOy = (origOy - (totalDy / cellHPx.coerceAtLeast(40f)) * 100f).coerceIn(-50f, 50f)
                                onCellPan(idx, nextOx, nextOy, true)
                            } else {
                                val now = System.currentTimeMillis()
                                if (now - lastCellTapMs < 280L) {
                                    lastCellTapMs = 0L
                                    onCellDoubleTap(idx)
                                } else {
                                    lastCellTapMs = now
                                    onCellTap(idx)
                                }
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (imgBmp != null && cellMedia != null) {
                    val cellBlurMod = if (slide.filters.blurDp > 0.5f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Modifier.blur(slide.filters.blurDp.dp, BlurredEdgeTreatment.Rectangle)
                    } else {
                        Modifier
                    }
                    Canvas(Modifier.fillMaxSize().then(cellBlurMod)) {
                        drawIntoCanvas { canvas ->
                            val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG or AndroidPaint.FILTER_BITMAP_FLAG).apply {
                                this.setColorFilter(AndroidColorMatrixColorFilter(buildFilterAndroidColorMatrix(slide.filters)))
                            }
                            val scale = max(size.width / bmp!!.width, size.height / bmp.height)
                            val sw = size.width / scale
                            val sh = size.height / scale
                            val posX = ((50f + cellMedia.oxPercent) / 100f).coerceIn(0f, 1f)
                            val posY = ((50f + cellMedia.oyPercent) / 100f).coerceIn(0f, 1f)
                            val sx = (bmp.width - sw) * posX
                            val sy = (bmp.height - sh) * posY
                            val src = android.graphics.Rect(sx.roundToInt(), sy.roundToInt(), (sx + sw).roundToInt(), (sy + sh).roundToInt())
                            val dst = RectF(0f, 0f, size.width, size.height)
                            canvas.nativeCanvas.save()
                            if (cellMedia.flipX) {
                                canvas.nativeCanvas.translate(size.width, 0f)
                                canvas.nativeCanvas.scale(-1f, 1f)
                            }
                            canvas.nativeCanvas.drawBitmap(bmp, src, dst, paint)
                            canvas.nativeCanvas.restore()
                        }
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon3D(Icon3DName.PLUS, size = 24.dp)
                        Spacer(Modifier.height(2.dp))
                        Text("Photo ${idx + 1}", fontSize = 10.5.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = 0.7f))
                    }
                }
            }
        }
    }
}

@Composable
private fun FilmGrainOverlay(alpha: Float) {
    val grainBmp = remember {
        val b = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        val pix = IntArray(128 * 128)
        val rng = Random(42)
        for (i in pix.indices) {
            val v = rng.nextInt(256)
            pix[i] = AndroidColor.argb(255, v, v, v)
        }
        b.setPixels(pix, 0, 128, 0, 0, 128, 128)
        b.asImageBitmap()
    }
    Canvas(Modifier.fillMaxSize().alpha(alpha.coerceIn(0f, 0.65f))) {
        val tileW = grainBmp.width
        val tileH = grainBmp.height
        var y = 0
        while (y < size.height) {
            var x = 0
            while (x < size.width) {
                drawImage(grainBmp, topLeft = Offset(x.toFloat(), y.toFloat()), blendMode = BlendMode.Overlay)
                x += tileW
            }
            y += tileH
        }
    }
}

@Composable
private fun PostFrameOverlay(frame: PostFrameType) {
    val dateStr = remember { SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date()).uppercase() }
    when (frame) {
        PostFrameType.NONE -> Unit
        PostFrameType.MINIMAL -> {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(14.dp)
                    .border(1.25.dp, Color.White.copy(alpha = 0.75f), RoundedCornerShape(16.dp))
            )
        }
        PostFrameType.POLAROID -> {
            Box(Modifier.fillMaxSize()) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .border(14.dp, Color.White.copy(alpha = 0.96f), RoundedCornerShape(20.dp))
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(52.dp)
                        .background(Color.White.copy(alpha = 0.96f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "POST STUDIO · INSTANT",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.8.sp,
                        color = Color(0xFF737373),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        PostFrameType.FILM35 -> {
            Box(Modifier.fillMaxSize()) {
                listOf(Alignment.CenterStart, Alignment.CenterEnd).forEach { align ->
                    Column(
                        modifier = Modifier
                            .align(align)
                            .fillMaxHeight()
                            .width(20.dp)
                            .background(Color.Black.copy(alpha = 0.86f))
                            .padding(vertical = 12.dp),
                        verticalArrangement = Arrangement.SpaceAround,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        repeat(12) {
                            Box(Modifier.size(width = 10.dp, height = 14.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.82f)))
                        }
                    }
                }
                Text(
                    text = "KODAK 400 · 35MM",
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp,
                    color = Color(0xFFFBBF24).copy(alpha = 0.92f),
                    modifier = Modifier.align(Alignment.BottomStart).padding(start = 28.dp, bottom = 12.dp)
                )
            }
        }
        PostFrameType.CAMCORDER -> {
            Box(Modifier.fillMaxSize().padding(18.dp)) {
                Canvas(Modifier.fillMaxSize()) {
                    val arm = 20.dp.toPx()
                    val sw = 2.dp.toPx()
                    val c = Color.White.copy(alpha = 0.82f)
                    drawLine(c, Offset(0f, arm), Offset(0f, 0f), sw); drawLine(c, Offset(0f, 0f), Offset(arm, 0f), sw)
                    drawLine(c, Offset(size.width - arm, 0f), Offset(size.width, 0f), sw); drawLine(c, Offset(size.width, 0f), Offset(size.width, arm), sw)
                    drawLine(c, Offset(0f, size.height - arm), Offset(0f, size.height), sw); drawLine(c, Offset(0f, size.height), Offset(arm, size.height), sw)
                    drawLine(c, Offset(size.width - arm, size.height), Offset(size.width, size.height), sw); drawLine(c, Offset(size.width, size.height), Offset(size.width, size.height - arm), sw)
                }
                Row(Modifier.align(Alignment.TopStart).padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(9.dp).clip(CircleShape).background(Color(0xFFEF4444)))
                    Text("REC", color = Color.White, fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                }
                Text("HD 60FPS", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp))
                Text(dateStr, color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.align(Alignment.BottomStart).padding(8.dp))
                Text("BAT 98%", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp))
            }
        }
    }
}

@Composable
private fun DraggableStoryObject(
    item: StoryItem,
    isSelected: Boolean,
    isDrawingActive: Boolean,
    animateEntrance: Boolean,
    stageHeightPx: Float,
    bitmapCache: Map<String, Bitmap>,
    onSelect: () -> Unit,
    onDragStart: () -> Unit,
    onTransformDelta: (dxDp: Float, dyDp: Float, zoom: Float, rotDelta: Float, screenYInStage: Float) -> Unit,
    onDragEnd: (shouldDelete: Boolean) -> Unit,
    onDoubleTap: () -> Unit
) {
    val colors = LocalHigColors.current
    val density = LocalDensity.current
    var lastTapMs by remember { mutableStateOf(0L) }

    val latestItem by rememberUpdatedState(item)
    val latestStageHeightPx by rememberUpdatedState(stageHeightPx)
    val latestOnSelect by rememberUpdatedState(onSelect)
    val latestOnDragStart by rememberUpdatedState(onDragStart)
    val latestOnTransformDelta by rememberUpdatedState(onTransformDelta)
    val latestOnDragEnd by rememberUpdatedState(onDragEnd)
    val latestOnDoubleTap by rememberUpdatedState(onDoubleTap)

    val animProgress = remember(item.id, animateEntrance) { Animatable(if (animateEntrance) 0f else 1f) }
    LaunchedEffect(item.id, animateEntrance) {
        if (animateEntrance) {
            animProgress.snapTo(0f)
            animProgress.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow))
        }
    }

    val animMod = if (item is TextStoryItem && item.anim != TextAnimStyle.NONE) {
        val p = animProgress.value
        Modifier.graphicsLayer {
            when (item.anim) {
                TextAnimStyle.FADE -> alpha = p
                TextAnimStyle.SLIDE -> { alpha = p; translationY = (1f - p) * 22.dp.toPx() }
                TextAnimStyle.POP -> { alpha = p; val sc = 0.72f + p * 0.28f; scaleX = sc; scaleY = sc }
                TextAnimStyle.NONE -> Unit
            }
        }
    } else Modifier

    Box(
        modifier = Modifier
            .graphicsLayer {
                translationX = with(density) { item.xDp.dp.toPx() }
                translationY = with(density) { item.yDp.dp.toPx() }
                scaleX = item.scale
                scaleY = item.scale
                rotationZ = item.rotation
                alpha = item.opacity
            }
            .then(animMod)
            .then(
                if (isSelected) {
                    Modifier.drawBehind {
                        drawRoundRect(
                            color = if (item.locked) colors.semanticOrange else Color.White.copy(alpha = 0.92f),
                            topLeft = Offset(-6.dp.toPx(), -6.dp.toPx()),
                            size = Size(size.width + 12.dp.toPx(), size.height + 12.dp.toPx()),
                            cornerRadius = CornerRadius(10.dp.toPx()),
                            style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
                        )
                    }
                } else Modifier
            )
            .pointerInput(item.id, item.locked, isDrawingActive) {
                if (isDrawingActive) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    latestOnSelect()
                    if (latestItem.locked) return@awaitEachGesture

                    var moved = false
                    var lastScreenY = latestStageHeightPx / 2f + with(density) { latestItem.yDp.dp.toPx() }

                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.changes.none { it.pressed }) break
                        val pan = event.calculatePan()
                        val zoom = event.calculateZoom()
                        val rot = event.calculateRotation()
                        if (pan != Offset.Zero || zoom != 1f || rot != 0f) {
                            if (!moved && (hypot(pan.x.toDouble(), pan.y.toDouble()) > 3.0 || abs(zoom - 1f) > 0.01f || abs(rot) > 0.5f)) {
                                moved = true
                                latestOnDragStart()
                            }
                            if (moved) {
                                event.changes.forEach { it.consume() }
                                lastScreenY += pan.y
                                val dxDp = with(density) { pan.x.toDp().value }
                                val dyDp = with(density) { pan.y.toDp().value }
                                latestOnTransformDelta(dxDp, dyDp, zoom, rot, lastScreenY)
                            }
                        }
                    }

                    if (!moved) {
                        val now = System.currentTimeMillis()
                        if (now - lastTapMs < 300L) latestOnDoubleTap()
                        lastTapMs = now
                    } else {
                        val overTrash = lastScreenY > latestStageHeightPx - with(density) { 72.dp.toPx() }
                        latestOnDragEnd(overTrash)
                    }
                }
            }
    ) {
        when (item) {
            is TextStoryItem -> StoryTextNode(item)
            is EmojiStoryItem -> Text(text = item.emoji, fontSize = 54.sp, lineHeight = 56.sp)
            is PhotoStickerItem -> StoryPhotoStickerNode(item, bitmapCache[item.uriKey])
            is WidgetStoryItem -> StoryWidgetNode(item)
        }
    }
}

@Composable
private fun StoryTextNode(item: TextStoryItem, scaleFactor: Float = 1f) {
    val fontFamily = when (item.font) {
        TextFontStyle.SERIF, TextFontStyle.ITALIC -> FontFamily.Serif
        TextFontStyle.MONO -> FontFamily.Monospace
        else -> FontFamily.SansSerif
    }
    val textColor = Color(item.colorArgb)
    val contentColor = if (item.bgMode == TextBgMode.PILL && isLightArgb(item.colorArgb)) Color.Black else textColor
    val displayText = if (item.font == TextFontStyle.BOLD) item.text.uppercase() else item.text
    val align = when (item.align) {
        TextAlignmentMode.LEFT -> TextAlign.Left
        TextAlignmentMode.RIGHT -> TextAlign.Right
        TextAlignmentMode.CENTER -> TextAlign.Center
    }

    val boxMod = when (item.bgMode) {
        TextBgMode.CLEAN -> Modifier
        TextBgMode.PILL -> Modifier
            .shadow(8.dp, RoundedCornerShape((14f * scaleFactor).dp))
            .clip(RoundedCornerShape((14f * scaleFactor).dp))
            .background(textColor)
            .padding(horizontal = (16f * scaleFactor).dp, vertical = (8f * scaleFactor).dp)
        TextBgMode.TRANSLUCENT -> Modifier
            .clip(RoundedCornerShape((14f * scaleFactor).dp))
            .background(Color(0xC71C1C1E))
            .padding(horizontal = (16f * scaleFactor).dp, vertical = (8f * scaleFactor).dp)
        TextBgMode.OUTLINE -> Modifier
            .clip(RoundedCornerShape((12f * scaleFactor).dp))
            .border((2f * scaleFactor).dp, textColor, RoundedCornerShape((12f * scaleFactor).dp))
            .padding(horizontal = (14f * scaleFactor).dp, vertical = (6f * scaleFactor).dp)
    }

    val shadow = when {
        item.font == TextFontStyle.NEON -> Shadow(color = textColor, offset = Offset.Zero, blurRadius = 24f * scaleFactor)
        item.bgMode == TextBgMode.CLEAN -> Shadow(color = Color.Black.copy(alpha = 0.4f), offset = Offset(0f, 3f), blurRadius = 10f)
        else -> null
    }

    Box(modifier = boxMod) {
        Text(
            text = displayText,
            color = contentColor,
            fontSize = (item.sizeSp * scaleFactor).sp,
            lineHeight = (item.sizeSp * 1.2f * scaleFactor).sp,
            fontFamily = fontFamily,
            fontWeight = if (item.font == TextFontStyle.BOLD) FontWeight.ExtraBold else FontWeight.SemiBold,
            fontStyle = if (item.font == TextFontStyle.ITALIC) FontStyle.Italic else FontStyle.Normal,
            textAlign = align,
            style = TextStyle(shadow = shadow),
            modifier = Modifier.widthIn(max = (275f * scaleFactor).dp)
        )
    }
}

@Composable
private fun StoryPhotoStickerNode(item: PhotoStickerItem, bitmap: Bitmap?) {
    if (bitmap == null) return
    val imageBmp = remember(bitmap) { bitmap.asImageBitmap() }
    when (item.shape) {
        PhotoStickerShape.POLAROID -> {
            Box(
                modifier = Modifier
                    .size(width = 160.dp, height = 180.dp)
                    .shadow(12.dp, RoundedCornerShape(6.dp))
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White)
                    .padding(start = 8.dp, top = 8.dp, end = 8.dp, bottom = 28.dp)
            ) {
                Image(bitmap = imageBmp, contentDescription = "Polaroid Sticker", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
        }
        else -> {
            val shape = when (item.shape) {
                PhotoStickerShape.CIRCLE -> CircleShape
                PhotoStickerShape.HEART -> HeartStickerShape
                PhotoStickerShape.STAR -> StarStickerShape
                else -> RoundedCornerShape(18.dp)
            }
            Image(bitmap = imageBmp, contentDescription = "Photo Sticker", contentScale = ContentScale.Crop, modifier = Modifier.size(144.dp).shadow(12.dp, shape).clip(shape))
        }
    }
}

@Composable
private fun StoryWidgetNode(item: WidgetStoryItem) {
    when (item.widgetType) {
        WidgetType.POLL -> {
            Column(
                modifier = Modifier.width(236.dp).shadow(12.dp, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp)).background(Color(0xF5FFFFFF)).padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(item.question, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF111111), textAlign = TextAlign.Center)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(Modifier.weight(1f).clip(RoundedCornerShape(11.dp)).background(Color(0xFFF2F2F7)).padding(vertical = 8.dp, horizontal = 6.dp), contentAlignment = Alignment.Center) {
                        Text(item.optA, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF007AFF), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Box(Modifier.weight(1f).clip(RoundedCornerShape(11.dp)).background(Color(0xFFF2F2F7)).padding(vertical = 8.dp, horizontal = 6.dp), contentAlignment = Alignment.Center) {
                        Text(item.optB, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1C1C1E), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        WidgetType.SLIDER -> {
            Column(
                modifier = Modifier.width(236.dp).shadow(12.dp, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp)).background(Color(0xF5FFFFFF)).padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(item.prompt, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF111111), textAlign = TextAlign.Center)
                Spacer(Modifier.height(14.dp))
                BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp), contentAlignment = Alignment.CenterStart) {
                    val frac = (item.sliderValue / 100f).coerceIn(0.05f, 0.95f)
                    Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(Color(0xFFE5E5EA)))
                    Box(Modifier.fillMaxWidth(frac).height(8.dp).clip(CircleShape).background(Brush.horizontalGradient(listOf(Color(0xFFFF9500), Color(0xFFFF2D55)))))
                    Text(item.emoji, fontSize = 20.sp, modifier = Modifier.offset(x = maxWidth * frac - 12.dp))
                }
            }
        }
        WidgetType.QUIZ -> {
            val letters = listOf("A", "B", "C")
            Column(
                modifier = Modifier.width(236.dp).shadow(12.dp, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp)).background(Color(0xF5FFFFFF)).padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(item.question, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF111111), textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    item.quizOpts.forEachIndexed { idx, opt ->
                        val isCorrect = idx == item.correctIndex
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp))
                                .background(if (isCorrect) Color(0xFFECFDF3) else Color(0xFFF9FAFB))
                                .border(1.dp, if (isCorrect) Color(0xFF34C759) else Color(0xFFE5E5EA), RoundedCornerShape(11.dp))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(Modifier.size(20.dp).clip(CircleShape).background(if (isCorrect) Color(0xFF34C759) else Color(0xFFE5E5EA)), contentAlignment = Alignment.Center) {
                                Text(letters.getOrElse(idx) { "?" }, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (isCorrect) Color.White else Color(0xFF3A3A3C))
                            }
                            Text(opt, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Color(0xFF111111), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
        WidgetType.COUNTDOWN -> {
            Column(
                modifier = Modifier.width(230.dp).shadow(12.dp, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp))
                    .background(Color(0xEB1C1C1E)).border(0.5.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp)).padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(item.title, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp, color = Color.White.copy(alpha = 0.68f))
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(item.days to "DAYS", item.hours to "HRS", item.mins to "MIN").forEach { (v, l) ->
                        Column(Modifier.weight(1f).clip(RoundedCornerShape(11.dp)).background(Color.White.copy(alpha = 0.11f)).padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(v, fontSize = 18.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = Color.White)
                            Text(l, fontSize = 9.sp, color = Color.White.copy(alpha = 0.5f))
                        }
                    }
                }
            }
        }
        WidgetType.QUESTION -> {
            Column(
                modifier = Modifier.width(232.dp).shadow(12.dp, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp)).background(Color(0xF5FFFFFF)).padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(item.prompt, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF111111), textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFFF2F2F7)).padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                    Text("Type something...", fontSize = 12.sp, color = Color(0xFF9CA3AF), fontWeight = FontWeight.Medium)
                }
            }
        }
        WidgetType.ADD_YOURS -> {
            Column(
                modifier = Modifier.width(236.dp).shadow(12.dp, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp)).background(Color(0xF5FFFFFF)).padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(item.prompt, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF111111), textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth().height(0.5.dp).background(Color(0xFFE5E5EA)))
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(item.addYoursCount, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF737373))
                    Box(Modifier.clip(CircleShape).background(Color(0xFF007AFF)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                        Text("Add Yours", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
        WidgetType.MENTION -> Box(Modifier.shadow(10.dp, CircleShape).clip(CircleShape).background(Color(0xF5FFFFFF)).padding(horizontal = 14.dp, vertical = 6.dp)) {
            Text(item.handle, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF007AFF))
        }
        WidgetType.HASHTAG -> Box(
            Modifier.shadow(10.dp, CircleShape).clip(CircleShape).background(Brush.horizontalGradient(listOf(Color(0xFF6366F1), Color(0xFFA855F7))))
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) { Text(item.tag, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White) }
        WidgetType.LINK -> Row(Modifier.shadow(10.dp, CircleShape).clip(CircleShape).background(Color(0xF5FFFFFF)).padding(horizontal = 14.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("🔗", fontSize = 12.sp); Text(item.linkLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF111111))
        }
        WidgetType.LOCATION -> Row(Modifier.shadow(10.dp, CircleShape).clip(CircleShape).background(Color(0xF5FFFFFF)).padding(horizontal = 14.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("📍", fontSize = 12.sp); Text(item.place, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF111111))
        }
        WidgetType.WEATHER -> Row(Modifier.shadow(10.dp, CircleShape).clip(CircleShape).background(Color(0xF5FFFFFF)).padding(horizontal = 14.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("☀️", fontSize = 12.sp); Text(item.temp, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF111111))
            Text("·", color = Color(0xFF9CA3AF)); Text(item.cond, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD97706))
        }
        WidgetType.TIME -> Box(Modifier.clip(RoundedCornerShape(14.dp)).background(Color.Black.copy(alpha = 0.58f)).border(0.75.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 6.dp)) {
            Text(item.timeText, fontSize = 18.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = Color.White)
        }
        WidgetType.DATE -> Box(Modifier.clip(RoundedCornerShape(8.dp)).background(Color.Black.copy(alpha = 0.52f)).border(0.75.dp, Color(0x88FBBF24), RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 4.dp)) {
            Text(item.dateText, fontSize = 13.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp, color = Color(0xFFFCD34D))
        }
        WidgetType.NOTIFY -> Row(Modifier.shadow(10.dp, RoundedCornerShape(14.dp)).clip(RoundedCornerShape(14.dp)).background(Color(0xF5FFFFFF)).padding(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("🔔", fontSize = 12.sp); Text(item.notifyLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF111111))
        }
        WidgetType.MUSIC -> Row(
            modifier = Modifier.shadow(12.dp, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp)).background(Color(0xE817171A)).border(0.5.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(16.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).background(Brush.linearGradient(listOf(Color(0xFF007AFF), Color(0xFF5856D6)))), contentAlignment = Alignment.Center) {
                Text("♫", color = Color.White, fontSize = 14.sp)
            }
            Column {
                Text(item.musicTitle, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                Text(item.musicArtist, fontSize = 10.sp, color = Color.White.copy(alpha = 0.62f))
            }
        }
    }
}

/* ==============================================================================
   8. MARKUP STROKES RENDERER
   ============================================================================== */

private fun buildSmoothComposePath(points: List<NormalizedPoint>, w: Float, h: Float): Path = Path().apply {
    val x0 = points[0].x * w; val y0 = points[0].y * h
    moveTo(x0, y0)
    when (points.size) {
        1 -> lineTo(x0 + 0.1f, y0 + 0.1f)
        2 -> lineTo(points[1].x * w, points[1].y * h)
        else -> {
            for (i in 1 until points.size - 1) {
                val cx = points[i].x * w; val cy = points[i].y * h
                val nx = points[i + 1].x * w; val ny = points[i + 1].y * h
                quadraticBezierTo(cx, cy, (cx + nx) / 2f, (cy + ny) / 2f)
            }
            lineTo(points.last().x * w, points.last().y * h)
        }
    }
}

private fun buildSmoothAndroidPath(points: List<NormalizedPoint>, w: Float, h: Float): AndroidPath = AndroidPath().apply {
    val x0 = points[0].x * w; val y0 = points[0].y * h
    moveTo(x0, y0)
    when (points.size) {
        1 -> lineTo(x0 + 0.1f, y0 + 0.1f)
        2 -> lineTo(points[1].x * w, points[1].y * h)
        else -> {
            for (i in 1 until points.size - 1) {
                val cx = points[i].x * w; val cy = points[i].y * h
                val nx = points[i + 1].x * w; val ny = points[i + 1].y * h
                quadTo(cx, cy, (cx + nx) / 2f, (cy + ny) / 2f)
            }
            lineTo(points.last().x * w, points.last().y * h)
        }
    }
}

private fun DrawScope.drawStrokesInCompose(strokes: List<DrawStroke>, densityScale: Float) {
    strokes.forEach { stroke ->
        if (stroke.points.isEmpty()) return@forEach
        val w = size.width; val h = size.height
        if (stroke.brush == BrushType.EMOJI) {
            drawIntoCanvas { canvas ->
                val paint = AndroidPaint().apply {
                    textSize = max(18f, stroke.sizeDp * 2.4f) * densityScale
                    textAlign = AndroidPaint.Align.CENTER
                    isAntiAlias = true
                }
                var lastX = -999f; var lastY = -999f
                val minGap = max(22f, stroke.sizeDp * 2.5f) * densityScale
                stroke.points.forEach { pt ->
                    val px = pt.x * w; val py = pt.y * h
                    if (hypot((px - lastX).toDouble(), (py - lastY).toDouble()) >= minGap) {
                        canvas.nativeCanvas.drawText(stroke.emoji, px, py + paint.textSize / 3f, paint)
                        lastX = px; lastY = py
                    }
                }
            }
            return@forEach
        }

        val path = buildSmoothComposePath(stroke.points, w, h)
        val strokePx = stroke.sizeDp * densityScale
        when (stroke.brush) {
            BrushType.ERASER -> drawPath(path, Color.Transparent, style = Stroke(strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round), blendMode = BlendMode.Clear)
            BrushType.MARKER -> drawPath(path, Color(stroke.colorArgb).copy(alpha = 0.42f), style = Stroke(strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round))
            BrushType.NEON -> {
                drawIntoCanvas { canvas ->
                    val glowPaint = AndroidPaint().apply {
                        isAntiAlias = true; style = AndroidPaint.Style.STROKE; strokeCap = AndroidPaint.Cap.ROUND; strokeJoin = AndroidPaint.Join.ROUND
                        color = stroke.colorArgb; strokeWidth = strokePx * 1.15f
                        maskFilter = BlurMaskFilter(16f * densityScale, BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.nativeCanvas.drawPath(buildSmoothAndroidPath(stroke.points, w, h), glowPaint)
                }
                drawPath(path, Color.White, style = Stroke(strokePx * 0.68f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            BrushType.PEN -> drawPath(path, Color(stroke.colorArgb), style = Stroke(strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round))
            BrushType.EMOJI -> Unit
        }
    }
}

/* ==============================================================================
   9. APPLE HIG BOTTOM SHEETS (ALL TOOLS + MULTI-MEDIA + COLLAGE + BACKGROUND)
   ============================================================================== */

@Composable
private fun StickersAndWidgetsSheet(
    onClose: () -> Unit,
    onAddPhotoSticker: () -> Unit,
    onAddWidget: (WidgetType) -> Unit,
    onAddEmoji: (String) -> Unit
) {
    val colors = LocalHigColors.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("Stickers & Widgets", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
        HigPressable(onClick = onClose, modifier = Modifier.size(32.dp)) { Icon3D(Icon3DName.CLOSE, size = 18.dp) }
    }
    Spacer(Modifier.height(10.dp))
    Text("INTERACTIVE & CUTOUTS", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary, letterSpacing = 0.8.sp)
    Spacer(Modifier.height(8.dp))

    val widgetButtons = listOf(
        Triple("Photo", Icon3DName.IMAGES, null),
        Triple("Poll", Icon3DName.POLL, WidgetType.POLL),
        Triple("Slider", Icon3DName.SLIDER_WIDGET, WidgetType.SLIDER),
        Triple("Quiz", Icon3DName.QUIZ, WidgetType.QUIZ),
        Triple("Timer", Icon3DName.TIMER, WidgetType.COUNTDOWN),
        Triple("Ask Me", Icon3DName.QUESTION, WidgetType.QUESTION),
        Triple("Add Yours", Icon3DName.CAMERA, WidgetType.ADD_YOURS),
        Triple("Mention", Icon3DName.MENTION, WidgetType.MENTION),
        Triple("Hashtag", Icon3DName.HASH, WidgetType.HASHTAG),
        Triple("Link", Icon3DName.LINK, WidgetType.LINK),
        Triple("Place", Icon3DName.MAP_PIN, WidgetType.LOCATION),
        Triple("Weather", Icon3DName.CLOUD_SUN, WidgetType.WEATHER),
        Triple("Clock", Icon3DName.CLOCK, WidgetType.TIME),
        Triple("Date", Icon3DName.CALENDAR, WidgetType.DATE),
        Triple("Notify", Icon3DName.BELL, WidgetType.NOTIFY)
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        widgetButtons.chunked(5).forEach { rowItems ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                rowItems.forEach { (label, icon, type) ->
                    HigPressable(
                        onClick = { if (type == null) onAddPhotoSticker() else onAddWidget(type) },
                        modifier = Modifier.weight(1f).padding(vertical = 3.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Icon3D(icon, size = 22.dp)
                            Text(label, fontSize = 10.sp, maxLines = 1, fontWeight = FontWeight.Medium, color = colors.textPrimary)
                        }
                    }
                }
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    Text("EMOJIS", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary, letterSpacing = 0.8.sp)
    Spacer(Modifier.height(6.dp))
    LazyVerticalGrid(
        columns = GridCells.Fixed(8),
        modifier = Modifier.height(124.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items(STICKER_EMOJIS) { em ->
            HigPressable(onClick = { onAddEmoji(em) }, modifier = Modifier.height(36.dp)) { Text(em, fontSize = 22.sp) }
        }
    }
}

@Composable
private fun MarkupDrawSheet(
    brush: BrushType,
    colorArgb: Int,
    customArgb: Int?,
    emoji: String,
    sizeDp: Float,
    canUndoStroke: Boolean,
    activeScrubId: String?,
    onScrubChange: (String?) -> Unit,
    onBrushChange: (BrushType) -> Unit,
    onColorChange: (Int) -> Unit,
    onEmojiChange: (String) -> Unit,
    onSizeChange: (Float) -> Unit,
    onPickEyedropper: () -> Unit,
    onUndoStroke: () -> Unit,
    onCollapse: () -> Unit,
    onClear: () -> Unit,
    onDone: () -> Unit
) {
    val colors = LocalHigColors.current
    val hideOthersAlpha by animateFloatAsState(if (activeScrubId != null) 0f else 1f, tween(140), label = "drawHideAlpha")

    Row(Modifier.fillMaxWidth().alpha(hideOthersAlpha), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("Markup", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HigPressable(onClick = onUndoStroke, enabled = canUndoStroke && activeScrubId == null, modifier = Modifier.size(30.dp)) { Icon3D(Icon3DName.UNDO, size = 18.dp) }
            HigPressable(onClick = onPickEyedropper, enabled = activeScrubId == null, modifier = Modifier.size(30.dp)) { Icon3D(Icon3DName.PIPETTE, size = 19.dp) }
            HigPressable(onClick = onCollapse, enabled = activeScrubId == null, modifier = Modifier.size(30.dp)) { Icon3D(Icon3DName.CHEVRON_DOWN, size = 20.dp) }
            HigPressable(onClick = onClear, enabled = canUndoStroke && activeScrubId == null) { Text("Clear", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.semanticRed) }
            HigPressable(onClick = onDone, enabled = activeScrubId == null) { Text("Done", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.accent) }
        }
    }
    Spacer(Modifier.height(12.dp))

    Row(
        modifier = Modifier.fillMaxWidth().alpha(hideOthersAlpha).clip(RoundedCornerShape(12.dp)).background(colors.bgSurfaceSecondary).padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        BrushType.entries.forEach { b ->
            val selected = b == brush
            Box(
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(9.dp))
                    .background(if (selected) colors.bgSurface else Color.Transparent)
                    .clickable(enabled = activeScrubId == null) { onBrushChange(b) }
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(b.label, fontSize = 12.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium, color = if (selected) colors.textPrimary else colors.textSecondary)
            }
        }
    }

    if (brush == BrushType.EMOJI) {
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth().alpha(hideOthersAlpha).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BRUSH_EMOJIS.forEach { em ->
                HigPressable(onClick = { onEmojiChange(em) }, enabled = activeScrubId == null) {
                    Text(em, fontSize = if (em == emoji) 26.sp else 21.sp)
                }
            }
        }
    }

    Spacer(Modifier.height(10.dp))
    val isBrushScrub = activeScrubId == "brush-size"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isBrushScrub) Modifier.clip(CircleShape).background(colors.bgMaterial).padding(horizontal = 10.dp)
                else Modifier
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
            val previewDiameter = (sizeDp * 0.85f).coerceIn(5f, 28f).dp
            if (brush == BrushType.EMOJI) Text(emoji, fontSize = (sizeDp * 0.7f).coerceIn(13f, 24f).sp)
            else Box(
                modifier = Modifier.size(previewDiameter).clip(CircleShape)
                    .background(when (brush) { BrushType.ERASER -> colors.bgSurfaceTertiary; BrushType.MARKER -> Color(colorArgb).copy(alpha = 0.45f); else -> Color(colorArgb) })
                    .border(0.75.dp, colors.separator, CircleShape)
            )
        }
        HigScrubSlider(
            sliderId = "brush-size",
            value = sizeDp,
            onValueChange = onSizeChange,
            valueRange = 2f..34f,
            activeScrubId = activeScrubId,
            onScrubChange = onScrubChange,
            modifier = Modifier.weight(1f)
        )
        Text("${sizeDp.roundToInt()}px", fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = colors.textPrimary, modifier = Modifier.width(36.dp), textAlign = TextAlign.End)
    }

    Spacer(Modifier.height(6.dp))
    Box(Modifier.alpha(hideOthersAlpha)) {
        ColorSwatchesRow(selectedArgb = colorArgb, customArgb = customArgb, onSelect = onColorChange)
    }
}

@Composable
private fun CreateCollageSheet(
    slide: StorySlide,
    activeScrubId: String?,
    onScrubChange: (String?) -> Unit,
    onPickPhotosForCollage: () -> Unit,
    onShuffle: () -> Unit,
    onSelectLayout: (LayoutType) -> Unit,
    onGapChange: (Float) -> Unit,
    onRadiusChange: (Float) -> Unit,
    onCommitHistory: () -> Unit,
    onBorderModeChange: (CollageBorderMode) -> Unit,
    onFrameSelected: (PostFrameType) -> Unit,
    onClose: () -> Unit
) {
    val colors = LocalHigColors.current
    val hideOthersAlpha by animateFloatAsState(if (activeScrubId != null) 0f else 1f, tween(140), label = "drawHideAlpha")

    Row(Modifier.fillMaxWidth().alpha(hideOthersAlpha), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column {
            Text("Create Collage", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
            Text("Pick 2–9 photos, drag cells to adjust crop, tap to swap", fontSize = 12.sp, color = colors.textSecondary)
        }
        HigPressable(onClick = onClose, enabled = activeScrubId == null, modifier = Modifier.size(32.dp)) { Icon3D(Icon3DName.CLOSE, size = 18.dp) }
    }
    Spacer(Modifier.height(10.dp))

    Row(Modifier.fillMaxWidth().alpha(hideOthersAlpha), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        HigPressable(
            onClick = onPickPhotosForCollage,
            enabled = activeScrubId == null,
            modifier = Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(14.dp)).background(colors.accent)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon3D(Icon3DName.IMAGES, size = 17.dp)
                Text("Pick Photos for Collage", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            }
        }
        HigPressable(
            onClick = onShuffle,
            enabled = activeScrubId == null,
            modifier = Modifier.height(40.dp).clip(RoundedCornerShape(14.dp)).background(colors.bgSurface).border(0.75.dp, colors.separator, RoundedCornerShape(14.dp)).padding(horizontal = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon3D(Icon3DName.SHUFFLE, size = 16.dp)
                Text("Shuffle", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
            }
        }
    }

    Spacer(Modifier.height(10.dp))
    val layoutOptions = listOf(
        LayoutType.NONE to Icon3DName.LAYOUT_SINGLE,
        LayoutType.SPLIT_H to Icon3DName.LAYOUT_ROWS2,
        LayoutType.SPLIT_V to Icon3DName.LAYOUT_COLS2,
        LayoutType.GRID_3 to Icon3DName.LAYOUT_GRID3,
        LayoutType.GRID_3_SIDE to Icon3DName.LAYOUT_GRID3_SIDE,
        LayoutType.COLS_3 to Icon3DName.LAYOUT_COLS3,
        LayoutType.GRID_4 to Icon3DName.LAYOUT_GRID4,
        LayoutType.GRID_4_HERO to Icon3DName.LAYOUT_GRID4_HERO,
        LayoutType.GRID_5 to Icon3DName.LAYOUT_GRID5,
        LayoutType.GRID_6 to Icon3DName.LAYOUT_GRID6,
        LayoutType.GRID_9 to Icon3DName.LAYOUT_GRID9
    )
    Row(
        modifier = Modifier.fillMaxWidth().alpha(hideOthersAlpha).horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        layoutOptions.forEach { (layout, icon) ->
            val selected = layout == slide.layout
            HigPressable(onClick = { onSelectLayout(layout) }, enabled = activeScrubId == null, modifier = Modifier.width(56.dp).padding(vertical = 4.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon3D(icon, size = 24.dp, alpha = if (selected) 1f else 0.56f, modifier = Modifier.scale(if (selected) 1.08f else 1f))
                    Text(layout.label, fontSize = 10.5.sp, maxLines = 1, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium, color = if (selected) colors.accent else colors.textSecondary)
                }
            }
        }
    }

    Spacer(Modifier.height(8.dp))
    Box(Modifier.fillMaxWidth().alpha(hideOthersAlpha).height(0.5.dp).background(colors.separator))
    Spacer(Modifier.height(8.dp))

    // Spacing & Corner Radius Sliders (Full-Screen Scrub Enabled)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val gapActive = activeScrubId == "collage-gap"
        val gapAlpha by animateFloatAsState(if (activeScrubId != null && !gapActive) 0f else 1f, tween(140), label = "gapAlpha")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(gapAlpha)
                .then(if (gapActive) Modifier.clip(CircleShape).background(colors.bgMaterial).padding(horizontal = 10.dp) else Modifier),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Spacing", fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = colors.textSecondary, modifier = Modifier.width(54.dp))
            HigScrubSlider(
                sliderId = "collage-gap",
                value = slide.collageGapDp,
                onValueChange = onGapChange,
                onValueChangeFinished = onCommitHistory,
                valueRange = 0f..20f,
                activeScrubId = activeScrubId,
                onScrubChange = onScrubChange,
                modifier = Modifier.weight(1f).height(32.dp)
            )
            Text("${slide.collageGapDp.roundToInt()}px", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = colors.textPrimary, modifier = Modifier.width(34.dp), textAlign = TextAlign.End)
        }

        val radActive = activeScrubId == "collage-radius"
        val radAlpha by animateFloatAsState(if (activeScrubId != null && !radActive) 0f else 1f, tween(140), label = "radAlpha")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(radAlpha)
                .then(if (radActive) Modifier.clip(CircleShape).background(colors.bgMaterial).padding(horizontal = 10.dp) else Modifier),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Corners", fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = colors.textSecondary, modifier = Modifier.width(54.dp))
            HigScrubSlider(
                sliderId = "collage-radius",
                value = slide.collageRadiusDp,
                onValueChange = onRadiusChange,
                onValueChangeFinished = onCommitHistory,
                valueRange = 0f..24f,
                activeScrubId = activeScrubId,
                onScrubChange = onScrubChange,
                modifier = Modifier.weight(1f).height(32.dp)
            )
            Text("${slide.collageRadiusDp.roundToInt()}px", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = colors.textPrimary, modifier = Modifier.width(34.dp), textAlign = TextAlign.End)
        }
    }

    Spacer(Modifier.height(6.dp))
    Row(Modifier.fillMaxWidth().alpha(hideOthersAlpha), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("Border Style", fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = colors.textSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CollageBorderMode.entries.forEach { mode ->
                val active = mode == slide.collageBorderMode
                HigPressable(
                    onClick = { onBorderModeChange(mode) },
                    enabled = activeScrubId == null,
                    modifier = Modifier.clip(CircleShape).border(0.75.dp, if (active) colors.accent else colors.separator, CircleShape).padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(mode.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = if (active) colors.accent else colors.textSecondary)
                }
            }
        }
    }

    Spacer(Modifier.height(10.dp))
    Box(Modifier.fillMaxWidth().alpha(hideOthersAlpha).height(0.5.dp).background(colors.separator))
    Spacer(Modifier.height(8.dp))

    Text("EDITORIAL POST FRAMES", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp, color = colors.textSecondary, modifier = Modifier.alpha(hideOthersAlpha))
    Spacer(Modifier.height(6.dp))
    val frameOptions = listOf(
        PostFrameType.NONE to Icon3DName.CLOSE,
        PostFrameType.MINIMAL to Icon3DName.FRAME,
        PostFrameType.POLAROID to Icon3DName.IMAGES,
        PostFrameType.FILM35 to Icon3DName.FILM,
        PostFrameType.CAMCORDER to Icon3DName.CAMERA
    )
    Row(Modifier.fillMaxWidth().alpha(hideOthersAlpha), horizontalArrangement = Arrangement.SpaceBetween) {
        frameOptions.forEach { (fr, icon) ->
            val selected = fr == slide.frame
            HigPressable(onClick = { onFrameSelected(fr) }, enabled = activeScrubId == null, modifier = Modifier.weight(1f).padding(vertical = 4.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon3D(icon, size = 21.dp, alpha = if (selected) 1f else 0.56f, modifier = Modifier.scale(if (selected) 1.08f else 1f))
                    Text(fr.label, fontSize = 10.5.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium, color = if (selected) colors.accent else colors.textSecondary)
                }
            }
        }
    }
}

@Composable
private fun FiltersAdjustSheet(
    filters: FilterState,
    previewBitmap: Bitmap?,
    backdrop: StoryBackdrop,
    activeScrubId: String?,
    isComparingOriginal: Boolean,
    onCompareHold: (Boolean) -> Unit,
    onAutoEnhance: () -> Unit,
    onScrubChange: (String?) -> Unit,
    onPresetSelected: (FilterPreset) -> Unit,
    onFilterChanged: (FilterState) -> Unit,
    onCommitHistory: () -> Unit,
    onReset: () -> Unit,
    onClose: () -> Unit
) {
    val colors = LocalHigColors.current
    val appColors = LocalOscellionColors.current
    val thumbImageBmp = remember(previewBitmap) { previewBitmap?.asImageBitmap() }
    val hideOthersAlpha by animateFloatAsState(if (activeScrubId != null) 0f else 1f, tween(140), label = "filtersHideAlpha")

    Row(Modifier.fillMaxWidth().alpha(hideOthersAlpha), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("Filters & Light", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (previewBitmap != null) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(appColors.chipCornerRadius))
                        .background(if (isComparingOriginal) colors.accent.copy(alpha = 0.22f) else colors.bgSurface)
                        .border(0.75.dp, if (isComparingOriginal) colors.accent else colors.separator, RoundedCornerShape(appColors.chipCornerRadius))
                        .pointerInput(activeScrubId) {
                            if (activeScrubId != null) return@pointerInput
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                onCompareHold(true)
                                waitForUpOrCancellation()
                                onCompareHold(false)
                            }
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon3D(Icon3DName.EYE, size = 14.dp)
                    Text("Hold", fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = if (isComparingOriginal) colors.accent else colors.textSecondary)
                }
            }
            HigPressable(
                onClick = onAutoEnhance,
                enabled = activeScrubId == null,
                modifier = Modifier
                    .clip(RoundedCornerShape(appColors.chipCornerRadius))
                    .background(colors.accent.copy(alpha = 0.14f))
                    .border(0.75.dp, colors.accent.copy(alpha = 0.45f), RoundedCornerShape(appColors.chipCornerRadius))
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon3D(Icon3DName.SPARKLES, size = 14.dp)
                    Text("Auto", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = colors.accent)
                }
            }
            HigPressable(onClick = onReset, enabled = activeScrubId == null) { Text("Reset", fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = colors.textSecondary) }
            HigPressable(onClick = onClose, enabled = activeScrubId == null, modifier = Modifier.size(30.dp)) { Icon3D(Icon3DName.CLOSE, size = 18.dp) }
        }
    }
    Spacer(Modifier.height(10.dp))

    LazyRow(modifier = Modifier.alpha(hideOthersAlpha), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(FILTER_PRESETS) { preset ->
            val selected = preset.name == filters.preset
            val presetFilter = remember(preset) {
                buildComposeColorFilter(FilterState(preset.name, preset.brightness, preset.contrast, preset.saturate, preset.sepia, preset.grayscale, preset.vignette))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(enabled = activeScrubId == null) { onPresetSelected(preset) }) {
                Box(
                    modifier = Modifier.size(width = 54.dp, height = 64.dp).clip(RoundedCornerShape(12.dp))
                        .border(if (selected) 2.dp else 0.75.dp, if (selected) colors.accent else colors.separator, RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(listOf(backdrop.startColor, backdrop.endColor)))
                ) {
                    if (thumbImageBmp != null) {
                        Image(bitmap = thumbImageBmp, contentDescription = preset.name, contentScale = ContentScale.Crop, colorFilter = presetFilter, modifier = Modifier.fillMaxSize())
                    } else {
                        Box(
                            Modifier.fillMaxSize().background(
                                Brush.linearGradient(
                                    when (preset.name) {
                                        "Vivid" -> listOf(Color(0xFF0A84FF), Color(0xFFFF375F))
                                        "Warm" -> listOf(Color(0xFFFF9F0A), Color(0xFFD97706))
                                        "Cool" -> listOf(Color(0xFF38BDF8), Color(0xFF3730A3))
                                        "Noir" -> listOf(Color(0xFF52525B), Color(0xFF09090B))
                                        "Fade" -> listOf(Color(0xFF94A3B8), Color(0xFF475569))
                                        "Dramatic" -> listOf(Color(0xFF312E81), Color(0xFF09090B))
                                        else -> listOf(backdrop.startColor, backdrop.endColor)
                                    }
                                )
                            )
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(preset.name, fontSize = 10.5.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium, color = if (selected) colors.accent else colors.textSecondary)
            }
        }
    }

    Spacer(Modifier.height(10.dp))
    Box(Modifier.fillMaxWidth().alpha(hideOthersAlpha).height(0.5.dp).background(colors.separator))
    Spacer(Modifier.height(8.dp))

    @Composable
    fun AdjustRow(sliderId: String, icon: Icon3DName, label: String, value: Float, defaultValue: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
        val isActive = activeScrubId == sliderId
        val isModified = abs(value - defaultValue) > 0.4f
        val rowAlpha by animateFloatAsState(if (activeScrubId != null && !isActive) 0f else 1f, tween(140), label = "adjRow_$sliderId")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(rowAlpha)
                .then(if (isActive) Modifier.clip(CircleShape).background(colors.bgMaterial).padding(horizontal = 10.dp) else Modifier),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon3D(icon, size = 18.dp)
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (isModified) FontWeight.SemiBold else FontWeight.Medium,
                color = if (isModified) colors.accent else colors.textSecondary,
                modifier = Modifier
                    .width(62.dp)
                    .clickable(enabled = activeScrubId == null && isModified) {
                        onChange(defaultValue)
                        onCommitHistory()
                    }
            )
            HigScrubSlider(
                sliderId = sliderId,
                value = value,
                onValueChange = onChange,
                onValueChangeFinished = onCommitHistory,
                valueRange = range,
                activeScrubId = activeScrubId,
                onScrubChange = onScrubChange,
                modifier = Modifier.weight(1f).height(30.dp)
            )
            Text(
                text = "${value.roundToInt()}",
                fontSize = 10.5.sp,
                fontFamily = FontFamily.Monospace,
                color = if (isModified) colors.textPrimary else colors.textTertiary,
                modifier = Modifier.width(28.dp),
                textAlign = TextAlign.End
            )
        }
    }

    Column(
        modifier = Modifier.heightIn(max = 216.dp).verticalScroll(rememberScrollState(), enabled = activeScrubId == null),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        AdjustRow("adj-brightness", Icon3DName.SUN, "Exposure", filters.brightness, 100f, 60f..140f) { onFilterChanged(filters.copy(brightness = it, preset = "Custom")) }
        AdjustRow("adj-contrast", Icon3DName.CONTRAST, "Contrast", filters.contrast, 100f, 60f..150f) { onFilterChanged(filters.copy(contrast = it, preset = "Custom")) }
        AdjustRow("adj-saturate", Icon3DName.DROPLET, "Vibrance", filters.saturate, 100f, 0f..180f) { onFilterChanged(filters.copy(saturate = it, preset = "Custom")) }
        AdjustRow("adj-sepia", Icon3DName.THERMOMETER, "Warmth", filters.sepia, 0f, 0f..60f) { onFilterChanged(filters.copy(sepia = it, preset = "Custom")) }
        AdjustRow("adj-vignette", Icon3DName.APERTURE, "Vignette", filters.vignette, 0f, 0f..85f) { onFilterChanged(filters.copy(vignette = it, preset = "Custom")) }
        AdjustRow("adj-blur", Icon3DName.DROPLETS, "Soft Blur", filters.blurDp, 0f, 0f..14f) { onFilterChanged(filters.copy(blurDp = it, preset = "Custom")) }
        AdjustRow("adj-grain", Icon3DName.FILM, "Film Grain", filters.grainPercent, 0f, 0f..60f) { onFilterChanged(filters.copy(grainPercent = it, preset = "Custom")) }
    }
}

@Composable
private fun BackgroundOptionsSheet(
    slide: StorySlide,
    hasMediaForBlur: Boolean,
    customBgArgb: Int?,
    activeScrubId: String?,
    onScrubChange: (String?) -> Unit,
    onSelectBlurPreset: (Float?) -> Unit,
    onBlurAmountChange: (Float) -> Unit,
    onDimChange: (Float) -> Unit,
    onCommitHistory: () -> Unit,
    onPickEyedropper: () -> Unit,
    onSelectSolidColor: (Int) -> Unit,
    onSelectGradient: (Int) -> Unit,
    onMatchPhoto: () -> Unit,
    onClose: () -> Unit
) {
    val colors = LocalHigColors.current
    val hideOthersAlpha by animateFloatAsState(if (activeScrubId != null) 0f else 1f, tween(140), label = "bgHideAlpha")
    val blurCfg = slide.bgBlur

    Row(Modifier.fillMaxWidth().alpha(hideOthersAlpha), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column {
            Text("Background", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
            Text("Blur photo, pick a solid color, sample with dropper, or gradient", fontSize = 11.5.sp, color = colors.textSecondary)
        }
        HigPressable(onClick = onClose, enabled = activeScrubId == null, modifier = Modifier.size(30.dp)) { Icon3D(Icon3DName.CLOSE, size = 18.dp) }
    }
    Spacer(Modifier.height(10.dp))

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 360.dp)
            .verticalScroll(rememberScrollState(), enabled = activeScrubId == null)
    ) {
        // 1. Blur Photo Background Presets & Sliders
        Row(Modifier.fillMaxWidth().alpha(hideOthersAlpha), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = if (hasMediaForBlur) "BLUR PHOTO BACKGROUND" else "BLUR PHOTO BACKGROUND (ADD PHOTO FIRST)",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
                color = colors.textSecondary
            )
            Text(if (blurCfg.enabled) "${blurCfg.amountDp.roundToInt()}px" else "Off", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = colors.textSecondary)
        }
        Spacer(Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth().alpha(hideOthersAlpha).clip(RoundedCornerShape(12.dp)).background(colors.bgSurfaceSecondary).padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            val presets = listOf("Off" to null, "Soft" to 12f, "Medium" to 24f, "Dreamy" to 40f)
            presets.forEach { (label, amt) ->
                val selected = (amt == null && !blurCfg.enabled) || (amt != null && blurCfg.enabled && blurCfg.amountDp.roundToInt() == amt.roundToInt())
                Box(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(9.dp))
                        .background(if (selected) colors.bgSurface else Color.Transparent)
                        .clickable(enabled = activeScrubId == null) { onSelectBlurPreset(amt) }
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, fontSize = 12.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium, color = if (selected) colors.textPrimary else colors.textSecondary)
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        val blurActive = activeScrubId == "bg-blur"
        val blurRowAlpha by animateFloatAsState(if (activeScrubId != null && !blurActive) 0f else if (hasMediaForBlur) 1f else 0.5f, tween(140), label = "bgBlurRow")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(blurRowAlpha)
                .then(if (blurActive) Modifier.clip(CircleShape).background(colors.bgMaterial).padding(horizontal = 10.dp) else Modifier),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Blur", fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = colors.textSecondary, modifier = Modifier.width(42.dp))
            HigScrubSlider(
                sliderId = "bg-blur",
                value = blurCfg.amountDp,
                onValueChange = { if (hasMediaForBlur) onBlurAmountChange(it) },
                onValueChangeFinished = onCommitHistory,
                valueRange = 4f..48f,
                activeScrubId = activeScrubId,
                onScrubChange = onScrubChange,
                modifier = Modifier.weight(1f).height(30.dp)
            )
            Text("${blurCfg.amountDp.roundToInt()}px", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = colors.textPrimary, modifier = Modifier.width(34.dp), textAlign = TextAlign.End)
        }

        val dimActive = activeScrubId == "bg-dim"
        val dimRowAlpha by animateFloatAsState(if (activeScrubId != null && !dimActive) 0f else if (hasMediaForBlur) 1f else 0.5f, tween(140), label = "bgDimRow")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(dimRowAlpha)
                .then(if (dimActive) Modifier.clip(CircleShape).background(colors.bgMaterial).padding(horizontal = 10.dp) else Modifier),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Dim", fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = colors.textSecondary, modifier = Modifier.width(42.dp))
            HigScrubSlider(
                sliderId = "bg-dim",
                value = blurCfg.dimPercent,
                onValueChange = { if (hasMediaForBlur) onDimChange(it) },
                onValueChangeFinished = onCommitHistory,
                valueRange = 0f..65f,
                activeScrubId = activeScrubId,
                onScrubChange = onScrubChange,
                modifier = Modifier.weight(1f).height(30.dp)
            )
            Text("${blurCfg.dimPercent.roundToInt()}%", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = colors.textPrimary, modifier = Modifier.width(34.dp), textAlign = TextAlign.End)
        }

        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().alpha(hideOthersAlpha).height(0.5.dp).background(colors.separator))
        Spacer(Modifier.height(10.dp))

        // 2. Solid Color & Dropper
        Text("SOLID COLOR & DROPPER", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp, color = colors.textSecondary, modifier = Modifier.alpha(hideOthersAlpha))
        Spacer(Modifier.height(8.dp))

        val currentBackdrop = slide.customBackdrop ?: STORY_BACKDROPS[slide.backdropIndex]
        val activeSolidArgb = if (!blurCfg.enabled && currentBackdrop.startColor == currentBackdrop.endColor) currentBackdrop.startColor.toArgb() else Int.MIN_VALUE

        Row(
            modifier = Modifier.fillMaxWidth().alpha(hideOthersAlpha).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HigPressable(
                onClick = onPickEyedropper,
                enabled = activeScrubId == null,
                modifier = Modifier.size(32.dp).clip(CircleShape).background(colors.bgSurface).border(0.75.dp, colors.separator, CircleShape)
            ) {
                Icon3D(Icon3DName.PIPETTE, size = 18.dp)
            }

            val swatches = buildList {
                if (customBgArgb != null && APPLE_SWATCH_COLORS.none { it.toArgb() == customBgArgb }) add(Color(customBgArgb))
                addAll(APPLE_SWATCH_COLORS)
            }
            swatches.forEach { swatch ->
                val argb = swatch.toArgb()
                val selected = argb == activeSolidArgb
                Box(
                    modifier = Modifier
                        .size(if (selected) 32.dp else 28.dp)
                        .clip(CircleShape)
                        .then(if (selected) Modifier.border(2.dp, colors.accent, CircleShape).padding(3.dp) else Modifier)
                        .clip(CircleShape)
                        .background(swatch)
                        .border(1.5.dp, Color.White.copy(alpha = 0.72f), CircleShape)
                        .clickable(enabled = activeScrubId == null) { onSelectSolidColor(argb) }
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().alpha(hideOthersAlpha).height(0.5.dp).background(colors.separator))
        Spacer(Modifier.height(10.dp))

        // 3. Gradients & Match Photo
        Row(Modifier.fillMaxWidth().alpha(hideOthersAlpha), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("GRADIENTS", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp, color = colors.textSecondary)
            HigPressable(onClick = onMatchPhoto, enabled = activeScrubId == null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon3D(Icon3DName.WAND, size = 14.dp)
                    Text("Match Photo", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.accent)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth().alpha(hideOthersAlpha).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            STORY_BACKDROPS.forEachIndexed { idx, bg ->
                val selected = !blurCfg.enabled && slide.customBackdrop == null && slide.backdropIndex == idx
                Box(
                    modifier = Modifier
                        .size(if (selected) 34.dp else 30.dp)
                        .clip(CircleShape)
                        .then(if (selected) Modifier.border(2.dp, colors.accent, CircleShape).padding(3.dp) else Modifier)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(bg.startColor, bg.endColor)))
                        .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                        .clickable(enabled = activeScrubId == null) { onSelectGradient(idx) }
                )
            }
        }
    }
}

@Composable
private fun MultiMediaSelectionSheet(
    queue: List<MultiMediaEntry>,
    selectedIds: List<String>,
    focusedId: String?,
    bitmapCache: Map<String, Bitmap>,
    onAddMore: () -> Unit,
    onToggleItem: (String) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onMoveFocused: (Int) -> Unit,
    onRemoveFocused: () -> Unit,
    onApplyAsCarousel: () -> Unit,
    onApplyAsCollage: () -> Unit,
    onApplyAsStickers: () -> Unit,
    onClose: () -> Unit
) {
    val colors = LocalHigColors.current
    val selCount = selectedIds.size
    val selectedEntries = selectedIds.mapNotNull { id -> queue.find { it.id == id } }
    val selectedImageCount = selectedEntries.count { it.mediaType == PsMediaType.IMAGE }

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column {
            Text("Select Multiple Media", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
            Text("$selCount of ${queue.size} selected · Tap to toggle order", fontSize = 12.sp, color = colors.textSecondary)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HigPressable(onClick = onAddMore) { Text("+ Add", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.accent) }
            HigPressable(onClick = onClose, modifier = Modifier.size(30.dp)) { Icon3D(Icon3DName.CLOSE, size = 18.dp) }
        }
    }

    Spacer(Modifier.height(10.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            HigPressable(onClick = onSelectAll, modifier = Modifier.clip(CircleShape).border(0.75.dp, colors.separator, CircleShape).padding(horizontal = 10.dp, vertical = 4.dp)) {
                Text("Select All", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
            }
            HigPressable(onClick = onClearSelection, modifier = Modifier.clip(CircleShape).border(0.75.dp, colors.separator, CircleShape).padding(horizontal = 10.dp, vertical = 4.dp)) {
                Text("Clear", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            HigPressable(onClick = { onMoveFocused(-1) }, enabled = focusedId != null, modifier = Modifier.clip(RoundedCornerShape(8.dp)).border(0.75.dp, colors.separator, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 4.dp)) {
                Text("◀", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
            }
            HigPressable(onClick = { onMoveFocused(1) }, enabled = focusedId != null, modifier = Modifier.clip(RoundedCornerShape(8.dp)).border(0.75.dp, colors.separator, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 4.dp)) {
                Text("▶", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
            }
            HigPressable(onClick = onRemoveFocused, enabled = focusedId != null, modifier = Modifier.clip(RoundedCornerShape(8.dp)).border(0.75.dp, colors.separator, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 4.dp)) {
                Text("Remove", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.semanticRed)
            }
        }
    }

    Spacer(Modifier.height(10.dp))
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.height(210.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(queue, key = { it.id }) { entry ->
            val orderIdx = selectedIds.indexOf(entry.id)
            val isSel = orderIdx != -1
            val isFocused = focusedId == entry.id
            val bmp = bitmapCache[entry.thumbKey]
            val imgBmp = remember(bmp) { bmp?.asImageBitmap() }

            Box(
                modifier = Modifier
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.bgSurfaceSecondary)
                    .border(if (isSel) 2.dp else 1.dp, if (isSel) colors.accent else colors.separator, RoundedCornerShape(14.dp))
                    .then(if (isFocused) Modifier.border(1.5.dp, Color.White, RoundedCornerShape(12.dp)) else Modifier)
                    .clickable { onToggleItem(entry.id) }
            ) {
                if (imgBmp != null) {
                    Image(
                        bitmap = imgBmp,
                        contentDescription = "Selected Media",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().alpha(if (isSel) 1f else 0.55f)
                    )
                }
                if (entry.mediaType == PsMediaType.VIDEO) {
                    Box(Modifier.align(Alignment.BottomStart).padding(6.dp).clip(RoundedCornerShape(4.dp)).background(Color.Black.copy(alpha = 0.65f)).padding(horizontal = 5.dp, vertical = 2.dp)) {
                        Text("VIDEO", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (isSel) colors.accent else Color.Black.copy(alpha = 0.42f))
                        .border(1.5.dp, Color.White.copy(alpha = 0.9f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSel) Text("${orderIdx + 1}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }

    Spacer(Modifier.height(10.dp))
    Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.separator))
    Spacer(Modifier.height(10.dp))

    HigPressable(
        onClick = onApplyAsCarousel,
        enabled = selCount > 0,
        modifier = Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(16.dp)).background(colors.accent)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon3D(Icon3DName.LAYERS, size = 18.dp)
            Text(
                text = if (selCount > 0) "Add $selCount as Carousel Slide${if (selCount > 1) "s" else ""}" else "Select Media Above",
                fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White
            )
        }
    }

    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        HigPressable(
            onClick = onApplyAsCollage,
            enabled = selectedImageCount >= 2,
            modifier = Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(14.dp)).background(colors.bgSurface).border(0.75.dp, colors.separator, RoundedCornerShape(14.dp))
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon3D(Icon3DName.LAYOUT_GRID, size = 16.dp)
                Text("Fill Collage Grid", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
            }
        }
        HigPressable(
            onClick = onApplyAsStickers,
            enabled = selectedImageCount > 0,
            modifier = Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(14.dp)).background(colors.bgSurface).border(0.75.dp, colors.separator, RoundedCornerShape(14.dp))
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon3D(Icon3DName.IMAGES, size = 16.dp)
                Text("Layer as Stickers", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
            }
        }
    }
}

@Composable
private fun AspectRatioSheet(
    selectedRatio: PostAspectRatio,
    onSelectRatio: (PostAspectRatio) -> Unit,
    onClose: () -> Unit
) {
    val colors = LocalHigColors.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column {
            Text("Post Aspect Ratio", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
            Text("Applies consistently across all carousel slides", fontSize = 12.sp, color = colors.textSecondary)
        }
        HigPressable(onClick = onClose, modifier = Modifier.size(30.dp)) { Icon3D(Icon3DName.CLOSE, size = 18.dp) }
    }
    Spacer(Modifier.height(14.dp))

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PostAspectRatio.entries.forEach { ratio ->
            val selected = ratio == selectedRatio
            val previewW = when (ratio) {
                PostAspectRatio.PORTRAIT_4_5 -> 24.dp
                PostAspectRatio.SQUARE_1_1 -> 28.dp
                PostAspectRatio.EDITORIAL_3_4 -> 22.dp
                PostAspectRatio.LANDSCAPE_16_9 -> 32.dp
                PostAspectRatio.TALL_9_16 -> 18.dp
            }
            val previewH = when (ratio) {
                PostAspectRatio.PORTRAIT_4_5 -> 30.dp
                PostAspectRatio.SQUARE_1_1 -> 28.dp
                PostAspectRatio.EDITORIAL_3_4 -> 30.dp
                PostAspectRatio.LANDSCAPE_16_9 -> 18.dp
                PostAspectRatio.TALL_9_16 -> 32.dp
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.bgSurface)
                    .border(if (selected) 1.5.dp else 0.75.dp, if (selected) colors.accent else colors.separator, RoundedCornerShape(16.dp))
                    .clickable { onSelectRatio(ratio) }
                    .padding(vertical = 10.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(Modifier.height(32.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(previewW, previewH).border(2.dp, if (selected) colors.accent else colors.textSecondary, RoundedCornerShape(4.dp)))
                }
                Text(ratio.label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                Text(ratio.title, fontSize = 10.sp, color = colors.textSecondary, maxLines = 1)
            }
        }
    }
}

@Composable
private fun PostCaptionSheet(
    metadata: PostMetadata,
    slideIndex: Int,
    slideAltText: String,
    onMetadataChange: (PostMetadata) -> Unit,
    onSlideAltChange: (String) -> Unit,
    onDone: () -> Unit
) {
    val colors = LocalHigColors.current
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        focusedBorderColor = colors.accent,
        unfocusedBorderColor = colors.separator
    )

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("Post Details", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
        HigPressable(onClick = onDone) { Text("Done", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.accent) }
    }
    Spacer(Modifier.height(10.dp))

    Column(
        modifier = Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("CAPTION", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.8.sp, color = colors.textSecondary)
                Text("${metadata.caption.length} / 2200", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = colors.textSecondary)
            }
            Spacer(Modifier.height(4.dp))
            OutlinedTextField(
                value = metadata.caption,
                onValueChange = { if (it.length <= 2200) onMetadataChange(metadata.copy(caption = it)) },
                placeholder = { Text("Write a caption... Use #hashtags and @mentions", fontSize = 13.sp, color = colors.textTertiary) },
                minLines = 3,
                maxLines = 4,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                QUICK_HASHTAGS.forEach { tag ->
                    HigPressable(
                        onClick = {
                            val sep = if (metadata.caption.isNotEmpty() && !metadata.caption.endsWith(" ") && !metadata.caption.endsWith("\n")) " " else ""
                            onMetadataChange(metadata.copy(caption = (metadata.caption + sep + tag).take(2200)))
                        },
                        modifier = Modifier.clip(CircleShape).border(0.75.dp, colors.separator, CircleShape).padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(tag, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.accent)
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = metadata.location,
                onValueChange = { onMetadataChange(metadata.copy(location = it)) },
                label = { Text("Location", fontSize = 11.sp) },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = metadata.tags,
                onValueChange = { onMetadataChange(metadata.copy(tags = it)) },
                label = { Text("Tag People", fontSize = 11.sp) },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.weight(1f)
            )
        }

        OutlinedTextField(
            value = slideAltText,
            onValueChange = onSlideAltChange,
            label = { Text("Slide ${slideIndex + 1} Alt Text (Accessibility)", fontSize = 11.sp) },
            singleLine = true,
            colors = fieldColors,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SoundtrackSheet(
    activeMusicTitle: String?,
    onBrowseLibrary: () -> Unit,
    onSelectTrack: (MusicTrack) -> Unit,
    onRemoveMusic: () -> Unit,
    onClose: () -> Unit
) {
    val colors = LocalHigColors.current
    val appColors = LocalOscellionColors.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("Soundtrack", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (activeMusicTitle != null) HigPressable(onClick = onRemoveMusic) { Text("Remove", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.semanticRed) }
            HigPressable(onClick = onClose, modifier = Modifier.size(30.dp)) { Icon3D(Icon3DName.CLOSE, size = 18.dp) }
        }
    }
    Spacer(Modifier.height(10.dp))

    HigPressable(
        onClick = onBrowseLibrary,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(appColors.buttonCornerRadius))
            .background(colors.accent.copy(alpha = 0.14f))
            .border(0.75.dp, colors.accent.copy(alpha = 0.45f), RoundedCornerShape(appColors.buttonCornerRadius))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon3D(Icon3DName.SPARKLES, size = 20.dp)
                Column {
                    Text("Browse Oscellion Library", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = colors.accent)
                    Text("Trending tracks, trim clip & album artwork", fontSize = 11.5.sp, color = colors.textSecondary)
                }
            }
            Icon3D(Icon3DName.CHEVRON_RIGHT, size = 16.dp)
        }
    }

    Spacer(Modifier.height(10.dp))
    Text("QUICK AMBIENT CHORDS", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary, letterSpacing = 0.8.sp)
    Spacer(Modifier.height(8.dp))

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        MUSIC_TRACKS.forEach { track ->
            val isActive = track.title == activeMusicTitle
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(appColors.cardCornerRadius)).background(colors.bgSurface)
                    .border(0.75.dp, if (isActive) colors.accent else colors.separator, RoundedCornerShape(appColors.cardCornerRadius))
                    .clickable { onSelectTrack(track) }.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon3D(Icon3DName.MUSIC, size = 22.dp)
                    Column {
                        Text(track.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                        Text("${track.artist} · ${track.duration}", fontSize = 12.sp, color = colors.textSecondary)
                    }
                }
                Text(if (isActive) "Active" else "Add", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.accent)
            }
        }
    }
}

@Composable
private fun ShareExportSheet(
    audience: StoryAudience,
    aspectRatio: PostAspectRatio,
    slideCount: Int,
    isExporting: Boolean,
    onAudienceChange: (StoryAudience) -> Unit,
    onSavePng: () -> Unit,
    onSaveAllSlides: () -> Unit,
    onCopyCaption: () -> Unit,
    onSystemShare: () -> Unit,
    onClose: () -> Unit
) {
    val colors = LocalHigColors.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column {
            Text("Share Post", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
            Text("${aspectRatio.label} ${aspectRatio.title} · $slideCount slide${if (slideCount > 1) "s" else ""}", fontSize = 11.5.sp, color = colors.textSecondary)
        }
        HigPressable(onClick = onClose, enabled = !isExporting, modifier = Modifier.size(30.dp)) { Icon3D(Icon3DName.CLOSE, size = 18.dp) }
    }
    Spacer(Modifier.height(14.dp))

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(colors.bgSurface)
                .border(1.dp, if (audience == StoryAudience.PUBLIC) colors.accent else colors.separator, RoundedCornerShape(16.dp))
                .clickable(enabled = !isExporting) { onAudienceChange(StoryAudience.PUBLIC) }.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon3D(Icon3DName.GLOBE, size = 24.dp)
            Column {
                Text("Public Feed", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                Text("All followers", fontSize = 11.sp, color = colors.textSecondary)
            }
        }
        Row(
            modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(colors.bgSurface)
                .border(1.dp, if (audience == StoryAudience.CLOSE_FRIENDS) colors.semanticGreen else colors.separator, RoundedCornerShape(16.dp))
                .clickable(enabled = !isExporting) { onAudienceChange(StoryAudience.CLOSE_FRIENDS) }.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon3D(Icon3DName.STAR, size = 24.dp)
            Column {
                Text("Close Circle", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                Text("Private feed", fontSize = 11.sp, color = colors.textSecondary)
            }
        }
    }

    Spacer(Modifier.height(14.dp))
    HigPressable(
        onClick = onSavePng,
        enabled = !isExporting,
        modifier = Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(16.dp)).background(colors.accent)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (isExporting) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                Text("Rendering ${aspectRatio.outW}×${aspectRatio.outH} PNG...", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            } else {
                Icon3D(Icon3DName.DOWNLOAD, size = 18.dp)
                Text("Save Current Slide (${aspectRatio.outW}×${aspectRatio.outH} PNG)", fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            }
        }
    }

    if (slideCount > 1) {
        Spacer(Modifier.height(8.dp))
        HigPressable(
            onClick = onSaveAllSlides,
            enabled = !isExporting,
            modifier = Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(16.dp)).background(colors.bgSurface)
                .border(0.75.dp, colors.accent.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon3D(Icon3DName.LAYERS, size = 18.dp)
                Text("Save All $slideCount Carousel Slides", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = colors.accent)
            }
        }
    }

    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        HigPressable(
            onClick = onCopyCaption,
            enabled = !isExporting,
            modifier = Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(16.dp)).background(colors.bgSurface).border(0.75.dp, colors.separator, RoundedCornerShape(16.dp))
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon3D(Icon3DName.COPY, size = 16.dp)
                Text("Copy Caption", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
            }
        }
        HigPressable(
            onClick = onSystemShare,
            enabled = !isExporting,
            modifier = Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(16.dp)).background(colors.bgSurface).border(0.75.dp, colors.separator, RoundedCornerShape(16.dp))
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon3D(Icon3DName.SHARE, size = 16.dp)
                Text("System Share", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
            }
        }
    }
}

@Composable
private fun ColorSwatchesRow(
    selectedArgb: Int,
    customArgb: Int?,
    onSelect: (Int) -> Unit
) {
    val colors = LocalHigColors.current
    val allSwatches = buildList {
        if (customArgb != null && APPLE_SWATCH_COLORS.none { it.toArgb() == customArgb }) add(Color(customArgb))
        addAll(APPLE_SWATCH_COLORS)
    }

    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        allSwatches.forEach { swatch ->
            val argb = swatch.toArgb()
            val isSelected = argb == selectedArgb
            Box(
                modifier = Modifier
                    .size(if (isSelected) 32.dp else 28.dp)
                    .clip(CircleShape)
                    .then(if (isSelected) Modifier.border(2.dp, colors.accent, CircleShape).padding(3.dp) else Modifier)
                    .clip(CircleShape)
                    .background(swatch)
                    .border(1.5.dp, Color.White.copy(alpha = 0.72f), CircleShape)
                    .clickable { onSelect(argb) }
            )
        }
    }
}

/* ==============================================================================
   10. FULLSCREEN ADVANCED TYPOGRAPHY COMPOSER OVERLAY
   ============================================================================== */

@Composable
private fun TextComposerOverlay(
    text: String,
    font: TextFontStyle,
    colorArgb: Int,
    customArgb: Int?,
    bgMode: TextBgMode,
    align: TextAlignmentMode,
    sizeSp: Float,
    anim: TextAnimStyle,
    activeScrubId: String?,
    onScrubChange: (String?) -> Unit,
    onTextChange: (String) -> Unit,
    onFontChange: (TextFontStyle) -> Unit,
    onColorChange: (Int) -> Unit,
    onBgModeCycle: () -> Unit,
    onAlignCycle: () -> Unit,
    onAnimCycle: () -> Unit,
    onSizeChange: (Float) -> Unit,
    onPickEyedropper: () -> Unit,
    onDone: () -> Unit
) {
    val colors = LocalHigColors.current
    val isTextScrub = activeScrubId == "text-size"
    val chromeAlpha by animateFloatAsState(if (isTextScrub) 0f else 1f, tween(140), label = "textChromeAlpha")
    val textColor = Color(colorArgb)
    val contentColor = if (bgMode == TextBgMode.PILL && isLightArgb(colorArgb)) Color.Black else textColor
    val fontFamily = when (font) {
        TextFontStyle.SERIF, TextFontStyle.ITALIC -> FontFamily.Serif
        TextFontStyle.MONO -> FontFamily.Monospace
        else -> FontFamily.SansSerif
    }
    val textAlign = when (align) {
        TextAlignmentMode.LEFT -> TextAlign.Left
        TextAlignmentMode.RIGHT -> TextAlign.Right
        TextAlignmentMode.CENTER -> TextAlign.Center
    }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(50)
        try { focusRequester.requestFocus() } catch (_: Throwable) {}
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (isTextScrub) 0.28f else 0.84f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(Modifier.fillMaxWidth().alpha(chromeAlpha), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HigPressable(onClick = onAlignCycle, enabled = !isTextScrub, modifier = Modifier.size(36.dp)) {
                    Icon3D(when (align) { TextAlignmentMode.LEFT -> Icon3DName.ALIGN_LEFT; TextAlignmentMode.RIGHT -> Icon3DName.ALIGN_RIGHT; TextAlignmentMode.CENTER -> Icon3DName.ALIGN_CENTER }, size = 20.dp)
                }
                HigPressable(onClick = onBgModeCycle, enabled = !isTextScrub) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon3D(Icon3DName.HIGHLIGHTER, size = 18.dp)
                        Text(bgMode.label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                HigPressable(onClick = onAnimCycle, enabled = !isTextScrub) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon3D(Icon3DName.SPARKLES, size = 18.dp)
                        Text(anim.label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                HigPressable(onClick = onPickEyedropper, enabled = !isTextScrub, modifier = Modifier.size(36.dp)) { Icon3D(Icon3DName.PIPETTE, size = 19.dp) }
            }
            HigPressable(onClick = onDone, enabled = !isTextScrub) { Text("Done", color = colors.accent, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (isTextScrub) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                        .clip(CircleShape)
                        .background(colors.bgMaterial)
                        .border(0.5.dp, colors.separator, CircleShape)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text("Size · ${sizeSp.roundToInt()}pt", fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                }
            }
            Column(modifier = Modifier.align(Alignment.CenterStart), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("A", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Box(modifier = Modifier.height(140.dp).width(32.dp), contentAlignment = Alignment.Center) {
                    HigScrubSlider(
                        sliderId = "text-size",
                        value = sizeSp,
                        onValueChange = onSizeChange,
                        valueRange = 16f..64f,
                        activeScrubId = activeScrubId,
                        onScrubChange = onScrubChange,
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color.White.copy(alpha = 0.3f),
                        modifier = Modifier.requiredWidth(136.dp).graphicsLayer { rotationZ = -90f }
                    )
                }
                Text("A", color = Color.White.copy(alpha = 0.6f), fontSize = 10.sp)
            }

            val inputContainerMod = when (bgMode) {
                TextBgMode.CLEAN -> Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                TextBgMode.PILL -> Modifier.clip(RoundedCornerShape(16.dp)).background(textColor).padding(horizontal = 18.dp, vertical = 10.dp)
                TextBgMode.TRANSLUCENT -> Modifier.clip(RoundedCornerShape(16.dp)).background(Color(0xC71C1C1E)).padding(horizontal = 18.dp, vertical = 10.dp)
                TextBgMode.OUTLINE -> Modifier.clip(RoundedCornerShape(14.dp)).border(2.dp, textColor, RoundedCornerShape(14.dp)).padding(horizontal = 16.dp, vertical = 8.dp)
            }

            Box(modifier = Modifier.padding(start = 40.dp, end = 16.dp).then(inputContainerMod), contentAlignment = Alignment.Center) {
                if (text.isEmpty()) {
                    Text("Type something...", color = Color.White.copy(alpha = 0.4f), fontSize = sizeSp.sp, fontWeight = FontWeight.SemiBold, textAlign = textAlign)
                }
                BasicTextField(
                    value = text,
                    onValueChange = onTextChange,
                    cursorBrush = SolidColor(colors.accent),
                    textStyle = TextStyle(
                        color = contentColor,
                        fontSize = sizeSp.sp,
                        lineHeight = (sizeSp * 1.2f).sp,
                        fontFamily = fontFamily,
                        fontWeight = if (font == TextFontStyle.BOLD) FontWeight.ExtraBold else FontWeight.SemiBold,
                        fontStyle = if (font == TextFontStyle.ITALIC) FontStyle.Italic else FontStyle.Normal,
                        textAlign = textAlign,
                        shadow = if (font == TextFontStyle.NEON) Shadow(textColor, Offset.Zero, 26f) else null
                    ),
                    modifier = Modifier.widthIn(min = 160.dp, max = 300.dp).focusRequester(focusRequester)
                )
            }
        }

        Column(modifier = Modifier.alpha(chromeAlpha), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextFontStyle.entries.forEach { f ->
                    val selected = f == font
                    Box(
                        modifier = Modifier.clip(CircleShape).background(if (selected) Color.White else Color.Transparent)
                            .border(if (selected) 0.dp else 1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                            .clickable(enabled = !isTextScrub) { onFontChange(f) }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = if (f == TextFontStyle.BOLD) f.label.uppercase() else f.label,
                            fontSize = 13.sp,
                            fontWeight = if (f == TextFontStyle.BOLD) FontWeight.ExtraBold else FontWeight.SemiBold,
                            fontStyle = if (f == TextFontStyle.ITALIC) FontStyle.Italic else FontStyle.Normal,
                            fontFamily = when (f) { TextFontStyle.SERIF, TextFontStyle.ITALIC -> FontFamily.Serif; TextFontStyle.MONO -> FontFamily.Monospace; else -> FontFamily.SansSerif },
                            color = if (selected) Color.Black else Color.White
                        )
                    }
                }
            }
            ColorSwatchesRow(selectedArgb = colorArgb, customArgb = customArgb, onSelect = onColorChange)
        }
    }
}

/* ==============================================================================
   11. WIDGET CONFIGURATION DIALOG
   ============================================================================== */

@Composable
private fun WidgetEditDialog(
    widget: WidgetStoryItem,
    onDismiss: () -> Unit,
    onSave: (WidgetStoryItem) -> Unit
) {
    val colors = LocalHigColors.current
    var q by remember(widget) { mutableStateOf(widget.question) }
    var optA by remember(widget) { mutableStateOf(widget.optA) }
    var optB by remember(widget) { mutableStateOf(widget.optB) }
    var prompt by remember(widget) { mutableStateOf(widget.prompt) }
    var emoji by remember(widget) { mutableStateOf(widget.emoji) }
    var sliderVal by remember(widget) { mutableFloatStateOf(widget.sliderValue.toFloat()) }
    var q0 by remember(widget) { mutableStateOf(widget.quizOpts.getOrElse(0) { "A" }) }
    var q1 by remember(widget) { mutableStateOf(widget.quizOpts.getOrElse(1) { "B" }) }
    var q2 by remember(widget) { mutableStateOf(widget.quizOpts.getOrElse(2) { "C" }) }
    var correctIdx by remember(widget) { mutableIntStateOf(widget.correctIndex) }
    var title by remember(widget) { mutableStateOf(widget.title) }
    var days by remember(widget) { mutableStateOf(widget.days) }
    var hours by remember(widget) { mutableStateOf(widget.hours) }
    var mins by remember(widget) { mutableStateOf(widget.mins) }
    var handle by remember(widget) { mutableStateOf(widget.handle) }
    var tag by remember(widget) { mutableStateOf(widget.tag) }
    var link by remember(widget) { mutableStateOf(widget.linkLabel) }
    var place by remember(widget) { mutableStateOf(widget.place) }
    var temp by remember(widget) { mutableStateOf(widget.temp) }
    var cond by remember(widget) { mutableStateOf(widget.cond) }
    var notifyLbl by remember(widget) { mutableStateOf(widget.notifyLabel) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = colors.textPrimary, unfocusedTextColor = colors.textPrimary,
        focusedBorderColor = colors.accent, unfocusedBorderColor = colors.separator
    )

    Box(
        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)).imePadding()
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss).padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().widthIn(max = 380.dp).clip(RoundedCornerShape(24.dp))
                .background(colors.bgSurface).border(0.5.dp, colors.separator, RoundedCornerShape(24.dp))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
                .padding(20.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Customize Widget", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)

            when (widget.widgetType) {
                WidgetType.POLL -> {
                    OutlinedTextField(q, { q = it }, label = { Text("Question") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(optA, { optA = it }, label = { Text("Option 1") }, singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
                        OutlinedTextField(optB, { optB = it }, label = { Text("Option 2") }, singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
                    }
                }
                WidgetType.SLIDER -> {
                    OutlinedTextField(prompt, { prompt = it }, label = { Text("Prompt") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(emoji, { if (it.length <= 4) emoji = it }, singleLine = true, colors = fieldColors, modifier = Modifier.width(68.dp))
                        Slider(value = sliderVal, onValueChange = { sliderVal = it }, valueRange = 10f..95f, modifier = Modifier.weight(1f))
                    }
                }
                WidgetType.QUIZ -> {
                    OutlinedTextField(q, { q = it }, label = { Text("Quiz Question") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    Text("Tap A, B, or C to mark the correct answer:", fontSize = 11.sp, color = colors.textSecondary)
                    listOf(Triple(0, "A", q0 to { v: String -> q0 = v }), Triple(1, "B", q1 to { v: String -> q1 = v }), Triple(2, "C", q2 to { v: String -> q2 = v }))
                        .forEach { (idx, lbl, pair) ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp))
                                        .border(1.5.dp, if (idx == correctIdx) colors.semanticGreen else colors.separator, RoundedCornerShape(12.dp))
                                        .clickable { correctIdx = idx },
                                    contentAlignment = Alignment.Center
                                ) { Text(lbl, fontWeight = FontWeight.Bold, color = if (idx == correctIdx) colors.semanticGreen else colors.textSecondary) }
                                OutlinedTextField(pair.first, pair.second, singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
                            }
                        }
                }
                WidgetType.COUNTDOWN -> {
                    OutlinedTextField(title, { title = it }, label = { Text("Event Name") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(days, { if (it.length <= 2) days = it }, label = { Text("Days") }, singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
                        OutlinedTextField(hours, { if (it.length <= 2) hours = it }, label = { Text("Hrs") }, singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
                        OutlinedTextField(mins, { if (it.length <= 2) mins = it }, label = { Text("Min") }, singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
                    }
                }
                WidgetType.QUESTION, WidgetType.ADD_YOURS -> OutlinedTextField(prompt, { prompt = it }, label = { Text("Prompt") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                WidgetType.MENTION -> OutlinedTextField(handle, { handle = it }, label = { Text("@username") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                WidgetType.HASHTAG -> OutlinedTextField(tag, { tag = it }, label = { Text("#topic") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                WidgetType.LINK -> OutlinedTextField(link, { link = it }, label = { Text("URL / Label") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                WidgetType.LOCATION -> OutlinedTextField(place, { place = it }, label = { Text("City or Venue") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                WidgetType.WEATHER -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(temp, { temp = it }, label = { Text("Temp") }, singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
                    OutlinedTextField(cond, { cond = it }, label = { Text("Condition") }, singleLine = true, colors = fieldColors, modifier = Modifier.weight(1f))
                }
                WidgetType.NOTIFY -> OutlinedTextField(notifyLbl, { notifyLbl = it }, label = { Text("Reminder message") }, singleLine = true, colors = fieldColors, modifier = Modifier.fillMaxWidth())
                else -> Unit
            }

            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                HigPressable(onClick = onDismiss, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Text("Cancel", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colors.textSecondary)
                }
                HigPressable(
                    onClick = {
                        val updated = when (widget.widgetType) {
                            WidgetType.POLL -> widget.copy(question = q.trim().ifEmpty { "Poll" }, optA = optA.trim().ifEmpty { "Yes" }, optB = optB.trim().ifEmpty { "No" })
                            WidgetType.SLIDER -> widget.copy(prompt = prompt.trim().ifEmpty { "Rate this" }, emoji = emoji.trim().ifEmpty { "🔥" }, sliderValue = sliderVal.roundToInt())
                            WidgetType.QUIZ -> widget.copy(question = q.trim().ifEmpty { "Quiz" }, quizOpts = listOf(q0.trim().ifEmpty { "A" }, q1.trim().ifEmpty { "B" }, q2.trim().ifEmpty { "C" }), correctIndex = correctIdx)
                            WidgetType.COUNTDOWN -> widget.copy(title = title.trim().ifEmpty { "EVENT" }.uppercase(), days = days.trim().ifEmpty { "00" }.padStart(2, '0'), hours = hours.trim().ifEmpty { "00" }.padStart(2, '0'), mins = mins.trim().ifEmpty { "00" }.padStart(2, '0'))
                            WidgetType.QUESTION -> widget.copy(prompt = prompt.trim().ifEmpty { "Ask me anything" })
                            WidgetType.ADD_YOURS -> widget.copy(prompt = prompt.trim().ifEmpty { "Add Yours" })
                            WidgetType.MENTION -> widget.copy(handle = (handle.trim().ifEmpty { "USER" }).let { if (it.startsWith("@")) it else "@$it" }.uppercase())
                            WidgetType.HASHTAG -> widget.copy(tag = (tag.trim().ifEmpty { "POST" }).let { if (it.startsWith("#")) it else "#$it" }.uppercase())
                            WidgetType.LINK -> widget.copy(linkLabel = link.trim().ifEmpty { "apple.com" })
                            WidgetType.LOCATION -> widget.copy(place = place.trim().ifEmpty { "LOCATION" }.uppercase())
                            WidgetType.WEATHER -> widget.copy(temp = temp.trim().ifEmpty { "24°C" }, cond = cond.trim().ifEmpty { "SUNNY" }.uppercase())
                            WidgetType.NOTIFY -> widget.copy(notifyLabel = notifyLbl.trim().ifEmpty { "Notify me" })
                            else -> widget
                        }
                        onSave(updated)
                    },
                    modifier = Modifier.clip(CircleShape).background(colors.accent).padding(horizontal = 20.dp, vertical = 10.dp)
                ) { Text("Update", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White) }
            }
        }
    }
}

/* ==============================================================================
   12. INTERACTIVE FEED POST & CAROUSEL PREVIEW MODAL
   ============================================================================== */

@Composable
private fun PostPreviewModal(
    slides: List<StorySlide>,
    initialSlideIndex: Int,
    audience: StoryAudience,
    postMeta: PostMetadata,
    bitmapCache: Map<String, Bitmap>,
    stageWdp: Float,
    stageHdp: Float,
    onPlayChord: (Double) -> Unit,
    onToast: (String, Icon3DName) -> Unit,
    onClose: () -> Unit
) {
    val colors = LocalHigColors.current
    var slideIdx by remember { mutableIntStateOf(initialSlideIndex.coerceIn(0, slides.lastIndex)) }
    var liked by remember { mutableStateOf(false) }
    var bookmarked by remember { mutableStateOf(false) }
    var renderedBmp by remember { mutableStateOf<Bitmap?>(null) }

    val slide = slides[slideIdx.coerceIn(0, slides.lastIndex)]
    val ratio = postMeta.aspectRatio
    val isLiveVideo = slide.layout == LayoutType.NONE && slide.photo.uriKey != null && slide.photo.mediaType == PsMediaType.VIDEO

    LaunchedEffect(slideIdx, postMeta.aspectRatio) {
        val nextBmp = withContext(Dispatchers.Default) {
            renderCompositeBitmap(
                slide = slide,
                bitmaps = bitmapCache,
                outW = ratio.outW,
                outH = ratio.outH,
                stageWdp = stageWdp,
                stageHdp = stageHdp,
                skipAnimatedText = true,
                skipBaseMedia = isLiveVideo
            )
        }
        renderedBmp = nextBmp
        val music = slide.items.filterIsInstance<WidgetStoryItem>().firstOrNull { it.widgetType == WidgetType.MUSIC }
        if (music != null) onPlayChord(music.musicFreq)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.86f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 430.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(colors.bgSurface)
                .border(0.5.dp, colors.separator, RoundedCornerShape(24.dp))
                .verticalScroll(rememberScrollState())
        ) {
            // Post Author Header
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier.size(36.dp).clip(CircleShape)
                            .background(if (audience == StoryAudience.CLOSE_FRIENDS) Brush.linearGradient(listOf(Color(0xFF34C759), Color(0xFF30D158))) else Brush.linearGradient(listOf(Color(0xFF007AFF), Color(0xFF5856D6))))
                            .padding(2.dp)
                    ) {
                        Box(Modifier.fillMaxSize().clip(CircleShape).background(colors.bgSurface), contentAlignment = Alignment.Center) {
                            Text("You", color = colors.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("you", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Box(Modifier.clip(CircleShape).background(colors.bgSurfaceSecondary).padding(horizontal = 6.dp, vertical = 2.dp)) {
                                Text(if (audience == StoryAudience.CLOSE_FRIENDS) "Close Circle" else "Public Feed", fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary)
                            }
                        }
                        Text(
                            text = if (postMeta.location.isNotBlank()) "${postMeta.location.trim()} · ${ratio.label}" else "Post Studio · ${ratio.label} ${ratio.title}",
                            fontSize = 11.sp, color = colors.textSecondary
                        )
                    }
                }
                HigPressable(onClick = onClose, modifier = Modifier.size(32.dp)) { Icon3D(Icon3DName.CLOSE, size = 18.dp) }
            }

            // Carousel Media Viewport
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(ratio.ratio)
                    .background(Color.Black)
                    .pointerInput(slideIdx, slides.size) {
                        var dragX = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { dragX = 0f },
                            onDragEnd = {
                                if (dragX < -60f && slideIdx < slides.lastIndex) slideIdx++
                                else if (dragX > 60f && slideIdx > 0) slideIdx--
                            }
                        ) { _, amount -> dragX += amount }
                    }
            ) {
                val scaleFactor = maxWidth.value / stageWdp.coerceAtLeast(180f)
                val previewImageBmp = remember(renderedBmp) { renderedBmp?.asImageBitmap() }

                val videoUriStr = slide.photo.uriKey.orEmpty()
                if (isLiveVideo) {
                    AndroidView(
                        factory = { ctx ->
                            VideoView(ctx).apply {
                                setVideoURI(Uri.parse(videoUriStr))
                                setOnPreparedListener { mp ->
                                    mp.isLooping = true
                                    val vol = if (slide.photo.muted) 0f else 1f
                                    mp.setVolume(vol, vol)
                                    start()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (previewImageBmp != null) {
                    Image(bitmap = previewImageBmp, contentDescription = "Post Slide Preview", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                }

                // Live animated text overlays
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    slide.items.filterIsInstance<TextStoryItem>().filter { it.anim != TextAnimStyle.NONE }.forEach { item ->
                        val anim = remember(slideIdx, item.id) { Animatable(0f) }
                        LaunchedEffect(slideIdx, item.id) {
                            anim.snapTo(0f)
                            anim.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow))
                        }
                        val p = anim.value
                        Box(
                            modifier = Modifier.graphicsLayer {
                                translationX = (item.xDp * scaleFactor).dp.toPx()
                                translationY = (item.yDp * scaleFactor).dp.toPx() + if (item.anim == TextAnimStyle.SLIDE) (1f - p) * 22.dp.toPx() else 0f
                                val popMult = if (item.anim == TextAnimStyle.POP) 0.72f + p * 0.28f else 1f
                                scaleX = item.scale * popMult; scaleY = item.scale * popMult; rotationZ = item.rotation; alpha = p * item.opacity
                            }
                        ) { StoryTextNode(item, scaleFactor = scaleFactor) }
                    }
                }

                if (slides.size > 1) {
                    Box(Modifier.align(Alignment.TopEnd).padding(12.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.6f)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                        Text("${slideIdx + 1} / ${slides.size}", color = Color.White, fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold)
                    }
                    if (slideIdx > 0) {
                        HigPressable(onClick = { slideIdx-- }, modifier = Modifier.align(Alignment.CenterStart).padding(start = 8.dp).size(32.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.5f))) {
                            Icon3D(Icon3DName.CHEVRON_LEFT, size = 16.dp)
                        }
                    }
                    if (slideIdx < slides.lastIndex) {
                        HigPressable(onClick = { slideIdx++ }, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 8.dp).size(32.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.5f))) {
                            Icon3D(Icon3DName.CHEVRON_RIGHT, size = 16.dp)
                        }
                    }
                }

                if (slide.altText.isNotBlank()) {
                    Box(Modifier.align(Alignment.BottomStart).padding(10.dp).clip(RoundedCornerShape(6.dp)).background(Color.Black.copy(alpha = 0.65f)).padding(horizontal = 6.dp, vertical = 2.dp)) {
                        Text("ALT", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }

            // Action Row + Carousel Dots
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HigPressable(onClick = { liked = !liked }) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon3D(Icon3DName.HEART, size = 21.dp, alpha = if (liked) 1f else 0.72f)
                            Text(if (liked) "129" else "128", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon3D(Icon3DName.MESSAGE_CIRCLE, size = 20.dp)
                        Text("14", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.textSecondary)
                    }
                    Icon3D(Icon3DName.SEND, size = 20.dp)
                }

                if (slides.size > 1) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        slides.forEachIndexed { idx, _ ->
                            Box(
                                modifier = Modifier
                                    .width(if (idx == slideIdx) 16.dp else 6.dp)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(if (idx == slideIdx) colors.accent else colors.bgSurfaceTertiary)
                                    .clickable { slideIdx = idx }
                            )
                        }
                    }
                }

                HigPressable(onClick = {
                    bookmarked = !bookmarked
                    onToast(if (bookmarked) "Saved to collection" else "Removed from saved", Icon3DName.BOOKMARK)
                }) {
                    Icon3D(Icon3DName.BOOKMARK, size = 20.dp, alpha = if (bookmarked) 1f else 0.58f)
                }
            }

            // Caption, People Tags & Soundtrack Metadata
            Column(modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val annotatedCaption = buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = colors.textPrimary)) { append("you  ") }
                    val raw = postMeta.caption.trim()
                    if (raw.isEmpty()) {
                        withStyle(SpanStyle(color = colors.textSecondary)) { append("No caption added yet — tap Caption in the dock to write one.") }
                    } else {
                        val regex = Regex("""([#@][a-zA-Z0-9_.]+)""")
                        var lastEnd = 0
                        regex.findAll(raw).forEach { m ->
                            if (m.range.first > lastEnd) append(raw.substring(lastEnd, m.range.first))
                            withStyle(SpanStyle(color = colors.accent, fontWeight = FontWeight.SemiBold)) { append(m.value) }
                            lastEnd = m.range.last + 1
                        }
                        if (lastEnd < raw.length) append(raw.substring(lastEnd))
                    }
                }
                Text(annotatedCaption, fontSize = 13.sp, lineHeight = 18.sp, color = colors.textPrimary)

                val tagList = postMeta.tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                if (tagList.isNotEmpty()) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        tagList.forEach { t ->
                            val clean = if (t.startsWith("@")) t else "@$t"
                            Box(Modifier.clip(CircleShape).background(colors.bgSurfaceSecondary).padding(horizontal = 8.dp, vertical = 3.dp)) {
                                Text(clean, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.accent)
                            }
                        }
                    }
                }

                val music = slide.items.filterIsInstance<WidgetStoryItem>().firstOrNull { it.widgetType == WidgetType.MUSIC }
                if (music != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon3D(Icon3DName.MUSIC, size = 14.dp)
                        Text("${music.musicTitle} · ${music.musicArtist}", fontSize = 11.5.sp, color = colors.textSecondary)
                    }
                }
            }
        }
    }
}

/* ==============================================================================
   13. HIGH-RES MULTI-RATIO COMPOSITOR & ANDROID GALLERY / MULTI-FILE SHARE
   ============================================================================== */

private fun renderCompositeBitmap(
    slide: StorySlide,
    bitmaps: Map<String, Bitmap>,
    outW: Int,
    outH: Int,
    stageWdp: Float,
    stageHdp: Float,
    skipAnimatedText: Boolean = false,
    skipBaseMedia: Boolean = false
): Bitmap {
    val bitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    val ratioX = outW / stageWdp.coerceAtLeast(1f)
    val ratioY = outH / stageHdp.coerceAtLeast(1f)
    val ratio = min(ratioX, ratioY)

    fun drawCoverBitmap(bmp: Bitmap, dest: RectF, paint: AndroidPaint, ox: Float = 0f, oy: Float = 0f, flipX: Boolean = false) {
        val scale = max(dest.width() / bmp.width, dest.height() / bmp.height)
        val sw = dest.width() / scale
        val sh = dest.height() / scale
        val posX = ((50f + ox) / 100f).coerceIn(0f, 1f)
        val posY = ((50f + oy) / 100f).coerceIn(0f, 1f)
        val sx = (bmp.width - sw) * posX
        val sy = (bmp.height - sh) * posY
        val src = android.graphics.Rect(sx.roundToInt(), sy.roundToInt(), (sx + sw).roundToInt(), (sy + sh).roundToInt())
        if (flipX) {
            canvas.save()
            canvas.translate(dest.left + dest.right, 0f)
            canvas.scale(-1f, 1f)
            canvas.drawBitmap(bmp, src, dest, paint)
            canvas.restore()
        } else {
            canvas.drawBitmap(bmp, src, dest, paint)
        }
    }

    // 1. Backdrop Gradient / Solid
    if (!skipBaseMedia) {
        val bg = slide.customBackdrop ?: STORY_BACKDROPS[slide.backdropIndex]
        val bgPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            shader = AndroidLinearGradient(0f, 0f, outW * 0.4f, outH.toFloat(), bg.startColor.toArgb(), bg.endColor.toArgb(), AndroidShader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, outW.toFloat(), outH.toFloat(), bgPaint)
    }

    // 1B. Blurred Photo Background
    if (!skipBaseMedia && slide.bgBlur.enabled) {
        val blurKey = slide.photo.thumbKey ?: slide.photo.uriKey ?: slide.layoutImages.entries.sortedBy { it.key }.firstOrNull()?.value?.uriKey
        val srcBmp = blurKey?.let { bitmaps[it] }
        if (srcBmp != null) {
            val blurred = createBlurredBitmap(srcBmp, slide.bgBlur.amountDp.roundToInt())
            val pad = max(outW, outH) * 0.14f
            val p = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG or AndroidPaint.FILTER_BITMAP_FLAG)
            drawCoverBitmap(blurred, RectF(-pad, -pad, outW + pad, outH + pad), p)
            if (!blurred.isRecycled) blurred.recycle()

            val dimAlpha = ((slide.bgBlur.dimPercent / 100f) * 255f).roundToInt().coerceIn(0, 200)
            if (dimAlpha > 0) canvas.drawColor(AndroidColor.argb(dimAlpha, 0, 0, 0))
        }
    }

    val filterPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG or AndroidPaint.FILTER_BITMAP_FLAG).apply {
        colorFilter = AndroidColorMatrixColorFilter(buildFilterAndroidColorMatrix(slide.filters))
    }

    // 2. Collage Grid OR Single Media
    val tpl = slide.layout.template
    if (!skipBaseMedia && slide.layout != LayoutType.NONE && tpl != null) {
        val gap = slide.collageGapDp * ratio
        val rad = slide.collageRadiusDp * ratio
        if (slide.collageBorderMode == CollageBorderMode.WHITE) canvas.drawColor(AndroidColor.WHITE)
        else if (slide.collageBorderMode == CollageBorderMode.BLACK) canvas.drawColor(AndroidColor.BLACK)

        val pad = gap
        val unitW = (outW - pad * 2f - gap * (tpl.cols - 1)) / tpl.cols
        val unitH = (outH - pad * 2f - gap * (tpl.rows - 1)) / tpl.rows
        val emptyPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.argb(20, 255, 255, 255) }

        tpl.cells.forEachIndexed { idx, spec ->
            val x = pad + spec.c * (unitW + gap)
            val y = pad + spec.r * (unitH + gap)
            val w = spec.cs * unitW + (spec.cs - 1) * gap
            val h = spec.rs * unitH + (spec.rs - 1) * gap
            val dest = RectF(x, y, x + w, y + h)
            val cellMedia = slide.layoutImages[idx]
            val cellBmp = cellMedia?.uriKey?.let { bitmaps[it] }

            canvas.save()
            val clipP = AndroidPath().apply { addRoundRect(dest, rad, rad, AndroidPath.Direction.CW) }
            canvas.clipPath(clipP)
            if (cellBmp != null) {
                val drawCell = if (slide.filters.blurDp > 0.5f) {
                    createBlurredBitmap(cellBmp, slide.filters.blurDp.roundToInt(), maxDimension = 560)
                } else {
                    cellBmp
                }
                drawCoverBitmap(drawCell, dest, filterPaint, cellMedia.oxPercent, cellMedia.oyPercent, cellMedia.flipX)
                if (drawCell !== cellBmp && !drawCell.isRecycled) drawCell.recycle()
            } else {
                canvas.drawRect(dest, emptyPaint)
            }
            canvas.restore()
        }
    } else if (!skipBaseMedia && slide.photo.uriKey != null) {
        val key = slide.photo.thumbKey ?: slide.photo.uriKey
        val bmp = bitmaps[key]
        if (bmp != null) {
            val p = slide.photo
            val drawSrc = if (slide.filters.blurDp > 0.5f) createBlurredBitmap(bmp, slide.filters.blurDp.roundToInt(), maxDimension = 720) else bmp
            canvas.save()
            canvas.translate(outW / 2f + p.xDp * ratioX, outH / 2f + p.yDp * ratioY)
            canvas.rotate(p.rotationDeg)
            canvas.scale(p.scale * (if (p.flipX) -1f else 1f), p.scale)
            val baseScale = if (p.fitMode == PhotoFitMode.COVER) max(outW.toFloat() / bmp.width, outH.toFloat() / bmp.height) else min(outW.toFloat() / bmp.width, outH.toFloat() / bmp.height)
            val dw = bmp.width * baseScale
            val dh = bmp.height * baseScale
            canvas.drawBitmap(drawSrc, null, RectF(-dw / 2f, -dh / 2f, dw / 2f, dh / 2f), filterPaint)
            canvas.restore()
            if (drawSrc !== bmp && !drawSrc.isRecycled) drawSrc.recycle()
        }
    }

    // 3. Optical Vignette
    if (slide.filters.vignette > 0f) {
        val alphaInt = ((slide.filters.vignette / 100f) * 255).roundToInt().coerceIn(0, 220)
        val vigPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            shader = AndroidRadialGradient(
                outW / 2f, outH / 2f, max(outW, outH) * 0.65f,
                intArrayOf(AndroidColor.TRANSPARENT, AndroidColor.argb(alphaInt, 0, 0, 0)),
                floatArrayOf(0.38f, 1.0f),
                AndroidShader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, outW.toFloat(), outH.toFloat(), vigPaint)
    }

    // 3B. Film Grain Overlay
    if (slide.filters.grainPercent > 0f) {
        val gTile = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        val pix = IntArray(128 * 128)
        val rng = Random(42)
        for (i in pix.indices) {
            val v = rng.nextInt(256)
            pix[i] = AndroidColor.argb(255, v, v, v)
        }
        gTile.setPixels(pix, 0, 128, 0, 0, 128, 128)
        val grainPaint = AndroidPaint().apply {
            alpha = ((slide.filters.grainPercent / 100f) * 0.45f * 255f).roundToInt().coerceIn(0, 120)
        }
        var gy = 0
        while (gy < outH) {
            var gx = 0
            while (gx < outW) {
                canvas.drawBitmap(gTile, gx.toFloat(), gy.toFloat(), grainPaint)
                gx += 128
            }
            gy += 128
        }
        gTile.recycle()
    }

    // 3C. Editorial Post Frame Overlay
    if (slide.frame != PostFrameType.NONE) {
        val framePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG)
        when (slide.frame) {
            PostFrameType.MINIMAL -> {
                framePaint.style = AndroidPaint.Style.STROKE
                framePaint.strokeWidth = 1.5f * ratio
                framePaint.color = AndroidColor.argb(192, 255, 255, 255)
                canvas.drawRoundRect(RectF(14f * ratio, 14f * ratio, outW - 14f * ratio, outH - 14f * ratio), 16f * ratio, 16f * ratio, framePaint)
            }
            PostFrameType.POLAROID -> {
                val b = 14f * ratio; val bb = 54f * ratio
                framePaint.color = AndroidColor.argb(245, 255, 255, 255)
                canvas.drawRect(0f, 0f, outW.toFloat(), b, framePaint)
                canvas.drawRect(0f, 0f, b, outH.toFloat(), framePaint)
                canvas.drawRect(outW - b, 0f, outW.toFloat(), outH.toFloat(), framePaint)
                canvas.drawRect(0f, outH - bb, outW.toFloat(), outH.toFloat(), framePaint)
                val tp = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                    color = AndroidColor.parseColor("#737373")
                    textSize = 11f * ratio
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    textAlign = AndroidPaint.Align.CENTER
                }
                drawCenteredAndroidText(canvas, "POST STUDIO · INSTANT", outW / 2f, outH - bb / 2f, tp)
            }
            PostFrameType.FILM35 -> {
                val rw = 20f * ratio
                framePaint.color = AndroidColor.argb(224, 0, 0, 0)
                canvas.drawRect(0f, 0f, rw, outH.toFloat(), framePaint)
                canvas.drawRect(outW - rw, 0f, outW.toFloat(), outH.toFloat(), framePaint)
                framePaint.color = AndroidColor.argb(210, 255, 255, 255)
                for (i in 0 until 12) {
                    val hy = (outH / 12f) * i + (outH / 24f) - 7f * ratio
                    canvas.drawRoundRect(RectF(5f * ratio, hy, 15f * ratio, hy + 14f * ratio), 2f * ratio, 2f * ratio, framePaint)
                    canvas.drawRoundRect(RectF(outW - 15f * ratio, hy, outW - 5f * ratio, hy + 14f * ratio), 2f * ratio, 2f * ratio, framePaint)
                }
                val tp = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                    color = AndroidColor.argb(235, 251, 191, 36)
                    textSize = 10f * ratio
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                }
                canvas.drawText("KODAK 400 · 35MM", 28f * ratio, outH - 18f * ratio, tp)
            }
            PostFrameType.CAMCORDER -> {
                val m = 18f * ratio; val arm = 20f * ratio
                framePaint.style = AndroidPaint.Style.STROKE
                framePaint.strokeWidth = 2f * ratio
                framePaint.color = AndroidColor.argb(210, 255, 255, 255)
                val p = AndroidPath().apply {
                    moveTo(m, m + arm); lineTo(m, m); lineTo(m + arm, m)
                    moveTo(outW - m - arm, m); lineTo(outW - m, m); lineTo(outW - m, m + arm)
                    moveTo(m, outH - m - arm); lineTo(m, outH - m); lineTo(m + arm, outH - m)
                    moveTo(outW - m - arm, outH - m); lineTo(outW - m, outH - m); lineTo(outW - m, outH - m - arm)
                }
                canvas.drawPath(p, framePaint)
                framePaint.style = AndroidPaint.Style.FILL
                framePaint.color = AndroidColor.parseColor("#EF4444")
                canvas.drawCircle(30f * ratio, 30f * ratio, 5f * ratio, framePaint)
                val tp = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                    color = AndroidColor.WHITE
                    textSize = 11f * ratio
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                }
                drawCenteredAndroidText(canvas, "REC", 40f * ratio, 30f * ratio, tp)
                val dateStr = SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date()).uppercase()
                drawCenteredAndroidText(canvas, dateStr, 26f * ratio, outH - 28f * ratio, tp)
                tp.textAlign = AndroidPaint.Align.RIGHT
                drawCenteredAndroidText(canvas, "HD 60FPS", outW - 26f * ratio, 30f * ratio, tp)
                drawCenteredAndroidText(canvas, "BAT 98%", outW - 26f * ratio, outH - 28f * ratio, tp)
            }
            PostFrameType.NONE -> Unit
        }
    }

    // 4. Isolated Offscreen Markup Layer
    if (slide.strokes.isNotEmpty()) {
        val strokeBmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val sCanvas = AndroidCanvas(strokeBmp)
        slide.strokes.forEach { stroke ->
            if (stroke.points.isEmpty()) return@forEach
            if (stroke.brush == BrushType.EMOJI) {
                val ePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                    textSize = max(18f, stroke.sizeDp * 2.4f) * ratio
                    textAlign = AndroidPaint.Align.CENTER
                }
                var lx = -999f; var ly = -999f
                val gap = max(22f, stroke.sizeDp * 2.5f) * ratio
                stroke.points.forEach { pt ->
                    val px = pt.x * outW; val py = pt.y * outH
                    if (hypot((px - lx).toDouble(), (py - ly).toDouble()) >= gap) {
                        sCanvas.drawText(stroke.emoji, px, py + ePaint.textSize / 3f, ePaint)
                        lx = px; ly = py
                    }
                }
                return@forEach
            }
            val path = buildSmoothAndroidPath(stroke.points, outW.toFloat(), outH.toFloat())
            val p = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                style = AndroidPaint.Style.STROKE; strokeCap = AndroidPaint.Cap.ROUND; strokeJoin = AndroidPaint.Join.ROUND
                strokeWidth = stroke.sizeDp * ratio
            }
            when (stroke.brush) {
                BrushType.ERASER -> { p.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR); sCanvas.drawPath(path, p) }
                BrushType.MARKER -> { p.color = stroke.colorArgb; p.alpha = 107; sCanvas.drawPath(path, p) }
                BrushType.NEON -> {
                    p.color = stroke.colorArgb; p.strokeWidth = stroke.sizeDp * 1.15f * ratio; p.maskFilter = BlurMaskFilter(16f * ratio, BlurMaskFilter.Blur.NORMAL)
                    sCanvas.drawPath(path, p); p.maskFilter = null; p.color = AndroidColor.WHITE; p.strokeWidth = stroke.sizeDp * 0.68f * ratio; sCanvas.drawPath(path, p)
                }
                BrushType.PEN -> { p.color = stroke.colorArgb; sCanvas.drawPath(path, p) }
                BrushType.EMOJI -> Unit
            }
        }
        canvas.drawBitmap(strokeBmp, 0f, 0f, null)
        strokeBmp.recycle()
    }

    // 5. Stage Objects (with per-item opacity)
    slide.items.forEach { item ->
        if (skipAnimatedText && item is TextStoryItem && item.anim != TextAnimStyle.NONE) return@forEach
        val itemAlpha = (item.opacity * 255f).roundToInt().coerceIn(0, 255)
        canvas.saveLayerAlpha(0f, 0f, outW.toFloat(), outH.toFloat(), itemAlpha)
        canvas.translate(outW / 2f + item.xDp * ratioX, outH / 2f + item.yDp * ratioY)
        canvas.scale(item.scale, item.scale)
        canvas.rotate(item.rotation)

        when (item) {
            is EmojiStoryItem -> {
                val p = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { textSize = 54f * ratio; textAlign = AndroidPaint.Align.CENTER }
                canvas.drawText(item.emoji, 0f, p.textSize / 3f, p)
            }
            is PhotoStickerItem -> {
                val pBmp = bitmaps[item.uriKey]
                if (pBmp != null) {
                    val plainPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG or AndroidPaint.FILTER_BITMAP_FLAG)
                    val s = 144f * ratio; val half = s / 2f
                    canvas.save()
                    if (item.shape == PhotoStickerShape.POLAROID) {
                        val bgP = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                            color = AndroidColor.WHITE
                            setShadowLayer(16f * ratio, 0f, 6f * ratio, AndroidColor.argb(72, 0, 0, 0))
                        }
                        canvas.drawRoundRect(RectF(-half - 8f * ratio, -half - 8f * ratio, half + 8f * ratio, half + 28f * ratio), 6f * ratio, 6f * ratio, bgP)
                        drawCoverBitmap(pBmp, RectF(-half, -half, half, half), plainPaint)
                    } else {
                        val clipPath = when (item.shape) {
                            PhotoStickerShape.CIRCLE -> AndroidPath().apply { addCircle(0f, 0f, half, AndroidPath.Direction.CW) }
                            PhotoStickerShape.HEART -> buildHeartAndroidPath(s)
                            PhotoStickerShape.STAR -> buildStarAndroidPath(s)
                            else -> AndroidPath().apply { addRoundRect(RectF(-half, -half, half, half), 18f * ratio, 18f * ratio, AndroidPath.Direction.CW) }
                        }
                        canvas.clipPath(clipPath)
                        drawCoverBitmap(pBmp, RectF(-half, -half, half, half), plainPaint)
                    }
                    canvas.restore()
                }
            }
            is TextStoryItem -> {
                val fontSize = item.sizeSp * ratio
                val typeface = when (item.font) {
                    TextFontStyle.SERIF -> Typeface.create(Typeface.SERIF, Typeface.BOLD)
                    TextFontStyle.ITALIC -> Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
                    TextFontStyle.MONO -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    else -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                val textPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                    textSize = fontSize; this.typeface = typeface
                    textAlign = when (item.align) { TextAlignmentMode.LEFT -> AndroidPaint.Align.LEFT; TextAlignmentMode.RIGHT -> AndroidPaint.Align.RIGHT; TextAlignmentMode.CENTER -> AndroidPaint.Align.CENTER }
                }
                val displayText = if (item.font == TextFontStyle.BOLD) item.text.uppercase() else item.text
                val maxTextW = 275f * ratio
                val lines = wrapAndroidText(textPaint, displayText, maxTextW)
                val lh = fontSize * 1.2f
                val totalH = lines.size * lh
                val maxW = min(maxTextW, lines.maxOfOrNull { textPaint.measureText(it) } ?: 0f)

                if (item.bgMode == TextBgMode.PILL || item.bgMode == TextBgMode.TRANSLUCENT || item.bgMode == TextBgMode.OUTLINE) {
                    val padX = 16f * ratio; val padY = 8f * ratio
                    val rect = RectF(-maxW / 2f - padX, -totalH / 2f - padY, maxW / 2f + padX, totalH / 2f + padY)
                    val bgPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG)
                    if (item.bgMode == TextBgMode.OUTLINE) {
                        bgPaint.style = AndroidPaint.Style.STROKE; bgPaint.strokeWidth = 2f * ratio; bgPaint.color = item.colorArgb
                    } else {
                        bgPaint.style = AndroidPaint.Style.FILL
                        bgPaint.color = if (item.bgMode == TextBgMode.PILL) item.colorArgb else AndroidColor.argb(199, 28, 28, 30)
                    }
                    canvas.drawRoundRect(rect, 14f * ratio, 14f * ratio, bgPaint)
                }
                if (item.font == TextFontStyle.NEON) textPaint.setShadowLayer(18f * ratio, 0f, 0f, item.colorArgb)
                else if (item.bgMode == TextBgMode.CLEAN) textPaint.setShadowLayer(10f * ratio, 0f, 2f * ratio, AndroidColor.argb(102, 0, 0, 0))
                textPaint.color = if (item.bgMode == TextBgMode.PILL && isLightArgb(item.colorArgb)) AndroidColor.BLACK else item.colorArgb

                val drawX = when (item.align) { TextAlignmentMode.LEFT -> -maxW / 2f; TextAlignmentMode.RIGHT -> maxW / 2f; TextAlignmentMode.CENTER -> 0f }
                lines.forEachIndexed { idx, line -> drawCenteredAndroidText(canvas, line, drawX, (idx - (lines.size - 1) / 2f) * lh, textPaint) }
            }
            is WidgetStoryItem -> drawWidgetOnAndroidCanvas(canvas, item, ratio)
        }
        canvas.restore()
    }

    return bitmap
}

private fun buildHeartAndroidPath(s: Float): AndroidPath {
    val mx = { nx: Float -> (nx - 0.5f) * s }
    val my = { ny: Float -> (ny - 0.5f) * s }
    return AndroidPath().apply {
        moveTo(mx(0.5f), my(0.92f))
        cubicTo(mx(0.5f), my(0.92f), mx(0.04f), my(0.62f), mx(0.04f), my(0.31f))
        cubicTo(mx(0.04f), my(0.14f), mx(0.17f), my(0.03f), mx(0.31f), my(0.03f))
        cubicTo(mx(0.40f), my(0.03f), mx(0.46f), my(0.08f), mx(0.50f), my(0.15f))
        cubicTo(mx(0.54f), my(0.08f), mx(0.60f), my(0.03f), mx(0.69f), my(0.03f))
        cubicTo(mx(0.83f), my(0.03f), mx(0.96f), my(0.14f), mx(0.96f), my(0.31f))
        cubicTo(mx(0.96f), my(0.62f), mx(0.50f), my(0.92f), mx(0.50f), my(0.92f)); close()
    }
}

private fun buildStarAndroidPath(s: Float): AndroidPath {
    val pts = listOf(0.5f to 0.0f, 0.618f to 0.353f, 0.988f to 0.353f, 0.685f to 0.571f, 0.801f to 0.924f, 0.5f to 0.706f, 0.199f to 0.924f, 0.315f to 0.571f, 0.012f to 0.353f, 0.382f to 0.353f)
    return AndroidPath().apply {
        pts.forEachIndexed { idx, (nx, ny) -> val x = (nx - 0.5f) * s; val y = (ny - 0.5f) * s; if (idx == 0) moveTo(x, y) else lineTo(x, y) }
        close()
    }
}

private fun wrapAndroidText(paint: AndroidPaint, text: String, maxWidth: Float): List<String> {
    val out = mutableListOf<String>()
    text.split('\n').forEach { para ->
        val words = para.split(' ')
        var line = ""
        words.forEachIndexed { idx, word ->
            val test = if (idx == 0 || line.isEmpty()) word else "$line $word"
            if (paint.measureText(test) > maxWidth && line.isNotEmpty()) { out.add(line); line = word } else { line = test }
        }
        out.add(line)
    }
    return out
}

private fun drawCenteredAndroidText(canvas: AndroidCanvas, text: String, x: Float, centerY: Float, paint: AndroidPaint) {
    val fm = paint.fontMetrics
    canvas.drawText(text, x, centerY - (fm.ascent + fm.descent) / 2f, paint)
}

private fun drawWidgetOnAndroidCanvas(canvas: AndroidCanvas, item: WidgetStoryItem, r: Float) {
    val fillPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG)
    val cardShadowPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(54, 0, 0, 0); maskFilter = BlurMaskFilter(14f * r, BlurMaskFilter.Blur.NORMAL)
    }
    val strokePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { style = AndroidPaint.Style.STROKE }
    val textPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply { textAlign = AndroidPaint.Align.CENTER }

    fun drawCardShadow(w: Float, h: Float, radius: Float) {
        canvas.drawRoundRect(RectF(-w / 2f, -h / 2f + 4f * r, w / 2f, h / 2f + 4f * r), radius, radius, cardShadowPaint)
    }

    when (item.widgetType) {
        WidgetType.POLL -> {
            val w = 236f * r; val h = 92f * r; drawCardShadow(w, h, 16f * r)
            fillPaint.color = AndroidColor.argb(245, 255, 255, 255)
            canvas.drawRoundRect(RectF(-w / 2f, -h / 2f, w / 2f, h / 2f), 16f * r, 16f * r, fillPaint)
            textPaint.color = AndroidColor.parseColor("#111111"); textPaint.textSize = 13f * r; textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            drawCenteredAndroidText(canvas, item.question, 0f, -22f * r, textPaint)
            val bw = 100f * r; val bh = 34f * r; val by = 2f * r
            fillPaint.color = AndroidColor.parseColor("#F2F2F7")
            canvas.drawRoundRect(RectF(-w / 2f + 14f * r, by, -w / 2f + 14f * r + bw, by + bh), 11f * r, 11f * r, fillPaint)
            canvas.drawRoundRect(RectF(4f * r, by, 4f * r + bw, by + bh), 11f * r, 11f * r, fillPaint)
            textPaint.textSize = 12f * r; textPaint.color = AndroidColor.parseColor("#007AFF")
            drawCenteredAndroidText(canvas, item.optA, -w / 2f + 14f * r + bw / 2f, by + bh / 2f, textPaint)
            textPaint.color = AndroidColor.parseColor("#1C1C1E")
            drawCenteredAndroidText(canvas, item.optB, 4f * r + bw / 2f, by + bh / 2f, textPaint)
        }
        WidgetType.SLIDER -> {
            val w = 236f * r; val h = 84f * r; drawCardShadow(w, h, 16f * r)
            fillPaint.color = AndroidColor.argb(245, 255, 255, 255)
            canvas.drawRoundRect(RectF(-w / 2f, -h / 2f, w / 2f, h / 2f), 16f * r, 16f * r, fillPaint)
            textPaint.color = AndroidColor.parseColor("#111111"); textPaint.textSize = 13f * r; textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            drawCenteredAndroidText(canvas, item.prompt, 0f, -17f * r, textPaint)
            val trackW = 196f * r; val trackH = 8f * r; val ty = 14f * r
            fillPaint.color = AndroidColor.parseColor("#E5E5EA")
            canvas.drawRoundRect(RectF(-trackW / 2f, ty - trackH / 2f, trackW / 2f, ty + trackH / 2f), 4f * r, 4f * r, fillPaint)
            val fillW = trackW * (item.sliderValue / 100f).coerceIn(0.05f, 0.95f)
            val gradPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                shader = AndroidLinearGradient(-trackW / 2f, 0f, trackW / 2f, 0f, AndroidColor.parseColor("#FF9500"), AndroidColor.parseColor("#FF2D55"), AndroidShader.TileMode.CLAMP)
            }
            canvas.drawRoundRect(RectF(-trackW / 2f, ty - trackH / 2f, -trackW / 2f + fillW, ty + trackH / 2f), 4f * r, 4f * r, gradPaint)
            textPaint.textSize = 22f * r; drawCenteredAndroidText(canvas, item.emoji, -trackW / 2f + fillW, ty, textPaint)
        }
        WidgetType.QUIZ -> {
            val w = 236f * r; val h = 152f * r; drawCardShadow(w, h, 16f * r)
            fillPaint.color = AndroidColor.argb(245, 255, 255, 255)
            canvas.drawRoundRect(RectF(-w / 2f, -h / 2f, w / 2f, h / 2f), 16f * r, 16f * r, fillPaint)
            textPaint.color = AndroidColor.parseColor("#111111"); textPaint.textSize = 13f * r; textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            drawCenteredAndroidText(canvas, item.question, 0f, -h / 2f + 22f * r, textPaint)
            val labels = listOf("A", "B", "C")
            item.quizOpts.forEachIndexed { idx, opt ->
                val ry = -h / 2f + 40f * r + idx * 35f * r; val rw = w - 28f * r; val rh = 29f * r; val isCorr = idx == item.correctIndex
                fillPaint.color = AndroidColor.parseColor(if (isCorr) "#ECFDF3" else "#F9FAFB")
                canvas.drawRoundRect(RectF(-rw / 2f, ry, rw / 2f, ry + rh), 10f * r, 10f * r, fillPaint)
                strokePaint.color = AndroidColor.parseColor(if (isCorr) "#34C759" else "#E5E5EA"); strokePaint.strokeWidth = 1.2f * r
                canvas.drawRoundRect(RectF(-rw / 2f, ry, rw / 2f, ry + rh), 10f * r, 10f * r, strokePaint)
                fillPaint.color = AndroidColor.parseColor(if (isCorr) "#34C759" else "#E5E5EA")
                canvas.drawCircle(-rw / 2f + 16f * r, ry + rh / 2f, 9f * r, fillPaint)
                textPaint.textAlign = AndroidPaint.Align.CENTER; textPaint.textSize = 10f * r
                textPaint.color = if (isCorr) AndroidColor.WHITE else AndroidColor.parseColor("#3A3A3C")
                drawCenteredAndroidText(canvas, labels.getOrElse(idx) { "?" }, -rw / 2f + 16f * r, ry + rh / 2f, textPaint)
                textPaint.textAlign = AndroidPaint.Align.LEFT; textPaint.textSize = 12f * r; textPaint.color = AndroidColor.parseColor("#111111")
                drawCenteredAndroidText(canvas, opt, -rw / 2f + 32f * r, ry + rh / 2f, textPaint)
            }
        }
        WidgetType.COUNTDOWN -> {
            val w = 230f * r; val h = 98f * r; drawCardShadow(w, h, 16f * r)
            fillPaint.color = AndroidColor.argb(235, 28, 28, 30)
            canvas.drawRoundRect(RectF(-w / 2f, -h / 2f, w / 2f, h / 2f), 16f * r, 16f * r, fillPaint)
            textPaint.color = AndroidColor.argb(173, 255, 255, 255); textPaint.textSize = 10f * r; textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            drawCenteredAndroidText(canvas, item.title, 0f, -28f * r, textPaint)
            val units = listOf(item.days to "DAYS", item.hours to "HRS", item.mins to "MIN")
            val bw = 62f * r; val bh = 46f * r; val gap = 8f * r
            units.forEachIndexed { i, (value, lbl) ->
                val bx = -w / 2f + 14f * r + i * (bw + gap); val by = -10f * r
                fillPaint.color = AndroidColor.argb(31, 255, 255, 255)
                canvas.drawRoundRect(RectF(bx, by, bx + bw, by + bh), 11f * r, 11f * r, fillPaint)
                textPaint.color = AndroidColor.WHITE; textPaint.textSize = 18f * r; textPaint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                drawCenteredAndroidText(canvas, value, bx + bw / 2f, by + 18f * r, textPaint)
                textPaint.color = AndroidColor.argb(128, 255, 255, 255); textPaint.textSize = 9f * r; textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                drawCenteredAndroidText(canvas, lbl, bx + bw / 2f, by + 35f * r, textPaint)
            }
        }
        WidgetType.QUESTION -> {
            val w = 232f * r; val h = 88f * r; drawCardShadow(w, h, 16f * r)
            fillPaint.color = AndroidColor.argb(245, 255, 255, 255)
            canvas.drawRoundRect(RectF(-w / 2f, -h / 2f, w / 2f, h / 2f), 16f * r, 16f * r, fillPaint)
            textPaint.color = AndroidColor.parseColor("#111111"); textPaint.textSize = 13f * r; textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            drawCenteredAndroidText(canvas, item.prompt, 0f, -18f * r, textPaint)
            fillPaint.color = AndroidColor.parseColor("#F2F2F7")
            canvas.drawRoundRect(RectF(-w / 2f + 14f * r, 2f * r, w / 2f - 14f * r, 34f * r), 10f * r, 10f * r, fillPaint)
            textPaint.color = AndroidColor.parseColor("#9CA3AF"); textPaint.textSize = 12f * r; textPaint.typeface = Typeface.SANS_SERIF
            drawCenteredAndroidText(canvas, "Type something...", 0f, 18f * r, textPaint)
        }
        WidgetType.ADD_YOURS -> {
            val w = 236f * r; val h = 92f * r; drawCardShadow(w, h, 16f * r)
            fillPaint.color = AndroidColor.argb(245, 255, 255, 255)
            canvas.drawRoundRect(RectF(-w / 2f, -h / 2f, w / 2f, h / 2f), 16f * r, 16f * r, fillPaint)
            textPaint.color = AndroidColor.parseColor("#111111"); textPaint.textSize = 12.5f * r; textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            drawCenteredAndroidText(canvas, item.prompt, 0f, -18f * r, textPaint)
            fillPaint.color = AndroidColor.parseColor("#007AFF")
            canvas.drawRoundRect(RectF(w / 2f - 86f * r, 12f * r, w / 2f - 14f * r, 36f * r), 12f * r, 12f * r, fillPaint)
            textPaint.color = AndroidColor.WHITE; textPaint.textSize = 10f * r
            drawCenteredAndroidText(canvas, "Add Yours", w / 2f - 50f * r, 24f * r, textPaint)
        }
        WidgetType.MENTION, WidgetType.LINK, WidgetType.LOCATION, WidgetType.WEATHER, WidgetType.NOTIFY -> {
            val label = when (item.widgetType) {
                WidgetType.MENTION -> item.handle
                WidgetType.LINK -> "🔗 ${item.linkLabel}"
                WidgetType.WEATHER -> "☀️ ${item.temp} · ${item.cond}"
                WidgetType.NOTIFY -> "🔔 ${item.notifyLabel}"
                else -> "📍 ${item.place}"
            }
            textPaint.textSize = 13f * r; textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            val pw = textPaint.measureText(label) + 30f * r; val ph = 34f * r; val cr = if (item.widgetType == WidgetType.NOTIFY) 14f * r else ph / 2f
            drawCardShadow(pw, ph, cr)
            fillPaint.color = AndroidColor.argb(245, 255, 255, 255)
            canvas.drawRoundRect(RectF(-pw / 2f, -ph / 2f, pw / 2f, ph / 2f), cr, cr, fillPaint)
            textPaint.color = if (item.widgetType == WidgetType.MENTION) AndroidColor.parseColor("#007AFF") else AndroidColor.parseColor("#111111")
            drawCenteredAndroidText(canvas, label, 0f, 0f, textPaint)
        }
        WidgetType.HASHTAG -> {
            textPaint.textSize = 13f * r; textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            val pw = textPaint.measureText(item.tag) + 30f * r; val ph = 34f * r
            val gradPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                shader = AndroidLinearGradient(-pw / 2f, 0f, pw / 2f, 0f, AndroidColor.parseColor("#6366F1"), AndroidColor.parseColor("#A855F7"), AndroidShader.TileMode.CLAMP)
            }
            canvas.drawRoundRect(RectF(-pw / 2f, -ph / 2f, pw / 2f, ph / 2f), ph / 2f, ph / 2f, gradPaint)
            textPaint.color = AndroidColor.WHITE
            drawCenteredAndroidText(canvas, item.tag, 0f, 0f, textPaint)
        }
        WidgetType.TIME -> {
            textPaint.textSize = 18f * r; textPaint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            val pw = textPaint.measureText(item.timeText) + 30f * r; val ph = 40f * r
            fillPaint.color = AndroidColor.argb(148, 0, 0, 0)
            canvas.drawRoundRect(RectF(-pw / 2f, -ph / 2f, pw / 2f, ph / 2f), 14f * r, 14f * r, fillPaint)
            strokePaint.color = AndroidColor.argb(56, 255, 255, 255); strokePaint.strokeWidth = 1f * r
            canvas.drawRoundRect(RectF(-pw / 2f, -ph / 2f, pw / 2f, ph / 2f), 14f * r, 14f * r, strokePaint)
            textPaint.color = AndroidColor.WHITE; drawCenteredAndroidText(canvas, item.timeText, 0f, 0f, textPaint)
        }
        WidgetType.DATE -> {
            textPaint.textSize = 13f * r; textPaint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            val pw = textPaint.measureText(item.dateText) + 26f * r; val ph = 30f * r
            fillPaint.color = AndroidColor.argb(132, 0, 0, 0)
            canvas.drawRoundRect(RectF(-pw / 2f, -ph / 2f, pw / 2f, ph / 2f), 8f * r, 8f * r, fillPaint)
            strokePaint.color = AndroidColor.argb(140, 251, 191, 36); strokePaint.strokeWidth = 1.2f * r
            canvas.drawRoundRect(RectF(-pw / 2f, -ph / 2f, pw / 2f, ph / 2f), 8f * r, 8f * r, strokePaint)
            textPaint.color = AndroidColor.parseColor("#FCD34D"); drawCenteredAndroidText(canvas, item.dateText, 0f, 0f, textPaint)
        }
        WidgetType.MUSIC -> {
            textPaint.textSize = 12f * r; textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            val tw = max(textPaint.measureText(item.musicTitle), textPaint.measureText(item.musicArtist))
            val pw = tw + 68f * r; val ph = 48f * r; drawCardShadow(pw, ph, 16f * r)
            fillPaint.color = AndroidColor.argb(235, 23, 23, 26)
            canvas.drawRoundRect(RectF(-pw / 2f, -ph / 2f, pw / 2f, ph / 2f), 16f * r, 16f * r, fillPaint)
            val artS = 32f * r; val artLeft = -pw / 2f + 10f * r
            val artPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                shader = AndroidLinearGradient(artLeft, -artS / 2f, artLeft + artS, artS / 2f, AndroidColor.parseColor("#007AFF"), AndroidColor.parseColor("#5856D6"), AndroidShader.TileMode.CLAMP)
            }
            canvas.drawRoundRect(RectF(artLeft, -artS / 2f, artLeft + artS, artS / 2f), 8f * r, 8f * r, artPaint)
            textPaint.color = AndroidColor.WHITE; textPaint.textSize = 14f * r; drawCenteredAndroidText(canvas, "♫", artLeft + artS / 2f, 0f, textPaint)
            textPaint.textAlign = AndroidPaint.Align.LEFT; textPaint.textSize = 12f * r; drawCenteredAndroidText(canvas, item.musicTitle, -pw / 2f + 52f * r, -7f * r, textPaint)
            textPaint.textSize = 10f * r; textPaint.typeface = Typeface.SANS_SERIF; textPaint.color = AndroidColor.argb(158, 255, 255, 255)
            drawCenteredAndroidText(canvas, item.musicArtist, -pw / 2f + 52f * r, 8f * r, textPaint)
        }
    }
}

/* ==============================================================================
   14. ANDROID GALLERY EXPORT (MEDIASTORE) & SINGLE/MULTI-FILE SYSTEM SHARE
   ============================================================================== */

private fun saveBitmapToGallery(context: Context, bitmap: Bitmap, filename: String): Boolean {
    return try {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, filename)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/PostStudio")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
        resolver.openOutputStream(uri)?.use { stream -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream) } ?: return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear(); values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
        true
    } catch (_: Throwable) {
        false
    } finally {
        if (!bitmap.isRecycled) bitmap.recycle()
    }
}

private fun shareBitmapsViaIntent(context: Context, bitmaps: List<Bitmap>, caption: String): Boolean {
    return try {
        val dir = File(context.cacheDir, "shared_posts").apply { mkdirs() }
        val uris = ArrayList<Uri>()
        bitmaps.forEachIndexed { idx, bmp ->
            val file = File(dir, "post-slide-${idx + 1}-${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 100, out) }
            uris.add(FileProvider.getUriForFile(context, "${context.packageName}.provider", file))
        }
        if (uris.isEmpty()) return false

        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uris.first())
                if (caption.isNotEmpty()) putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "image/png"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                if (caption.isNotEmpty()) putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        val chooser = Intent.createChooser(intent, "Share Post").apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        context.startActivity(chooser)
        true
    } catch (_: Throwable) {
        false
    } finally {
        bitmaps.forEach { if (!it.isRecycled) it.recycle() }
    }
}
