package com.chroma.studio.chat.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.ExifInterface
import android.view.TextureView
import androidx.compose.foundation.layout.PaddingValues
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.view.ScaleGestureDetector
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.*
import androidx.camera.video.VideoCapture
import androidx.camera.view.PreviewView
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.graphics.StrokeCap
import kotlin.math.ln
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.cos
import kotlin.math.PI
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.chroma.studio.chat.media.MediaStoreHelper
import com.chroma.studio.chat.sound.SoundManager
import com.chroma.studio.ui.components.AppleSlider
import com.chroma.studio.ui.components.GalleryLayoutMode
import com.chroma.studio.ui.components.GalleryMediaTypeFilter
import com.chroma.studio.ui.components.OscellionGalleryModal
import com.chroma.studio.ui.components.editorChromeFadeOnScrub
import com.chroma.studio.ui.components.focusSliderContainer
import com.chroma.studio.chat.util.PermissionHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.composables.icons.lucide.*
import kotlin.math.abs
import kotlin.math.roundToInt

enum class IosCameraMode(val title: String) {
    PHOTO("PHOTO"),
    VIDEO("VIDEO"),
    PORTRAIT("PORTRAIT"),
    SQUARE("SQUARE")
}

enum class IosFlashMode {
    OFF,
    AUTO,
    ON,
    TORCH
}

enum class ProAspectRatio(val title: String, val ratioNumerator: Float, val ratioDenominator: Float) {
    RATIO_4_3("4:3", 3f, 4f),
    RATIO_16_9("16:9", 9f, 16f),
    RATIO_1_1("1:1", 1f, 1f)
}

enum class FilterCategory(val title: String) {
    BEAUTY("Beauty"),
    STYLES("Styles")
}

enum class ProCameraFilter(
    val displayName: String,
    val category: FilterCategory,
    val colorMatrixValues: FloatArray?,
    val beautyGlowStrength: Float = 0f,
    val swatchColor: Color = Color.White,
    val liveOverlayColor: Color? = null,
    val liveOverlayAlpha: Float = 0f
) {
    // ── BEAUTY FILTERS ──
    PORCELAIN(
        displayName = "Porcelain",
        category = FilterCategory.BEAUTY,
        colorMatrixValues = floatArrayOf(
            1.08f, 0f, 0f, 0f, 16f,
            0f, 1.06f, 0f, 0f, 14f,
            0f, 0f, 1.04f, 0f, 12f,
            0f, 0f, 0f, 1f, 0f
        ),
        beautyGlowStrength = 0.22f,
        swatchColor = Color(0xFFFFF0F5),
        liveOverlayColor = Color(0xFFFFF0F5),
        liveOverlayAlpha = 0.10f
    ),
    ROSY_BLUSH(
        displayName = "Rosy Blush",
        category = FilterCategory.BEAUTY,
        colorMatrixValues = floatArrayOf(
            1.16f, 0f, 0f, 0f, 18f,
            0f, 1.04f, 0f, 0f, 6f,
            0f, 0f, 0.98f, 0f, -4f,
            0f, 0f, 0f, 1f, 0f
        ),
        beautyGlowStrength = 0.25f,
        swatchColor = Color(0xFFFF8DA1),
        liveOverlayColor = Color(0xFFFF69B4),
        liveOverlayAlpha = 0.11f
    ),
    GOLDEN_HOUR(
        displayName = "Golden Glow",
        category = FilterCategory.BEAUTY,
        colorMatrixValues = floatArrayOf(
            1.16f, 0f, 0f, 0f, 22f,
            0f, 1.08f, 0f, 0f, 10f,
            0f, 0f, 0.88f, 0f, -16f,
            0f, 0f, 0f, 1f, 0f
        ),
        beautyGlowStrength = 0.26f,
        swatchColor = Color(0xFFFFD54F),
        liveOverlayColor = Color(0xFFFFB300),
        liveOverlayAlpha = 0.12f
    ),
    SOFT_SILK(
        displayName = "Soft Silk",
        category = FilterCategory.BEAUTY,
        colorMatrixValues = floatArrayOf(
            1.06f, 0f, 0f, 0f, 14f,
            0f, 1.06f, 0f, 0f, 14f,
            0f, 0f, 1.06f, 0f, 14f,
            0f, 0f, 0f, 1f, 0f
        ),
        beautyGlowStrength = 0.30f,
        swatchColor = Color(0xFFFCE4EC),
        liveOverlayColor = Color(0xFFFFEBEE),
        liveOverlayAlpha = 0.12f
    ),
    CRYSTAL_DEW(
        displayName = "Crystal Dew",
        category = FilterCategory.BEAUTY,
        colorMatrixValues = floatArrayOf(
            1.10f, 0f, 0f, 0f, 10f,
            0f, 1.12f, 0f, 0f, 12f,
            0f, 0f, 1.14f, 0f, 16f,
            0f, 0f, 0f, 1f, 0f
        ),
        beautyGlowStrength = 0.18f,
        swatchColor = Color(0xFFE0F7FA),
        liveOverlayColor = Color(0xFFE0F7FA),
        liveOverlayAlpha = 0.09f
    ),
    CARAMEL_BRONZE(
        displayName = "Caramel",
        category = FilterCategory.BEAUTY,
        colorMatrixValues = floatArrayOf(
            1.18f, 0f, 0f, 0f, 24f,
            0f, 1.06f, 0f, 0f, 8f,
            0f, 0f, 0.82f, 0f, -22f,
            0f, 0f, 0f, 1f, 0f
        ),
        beautyGlowStrength = 0.24f,
        swatchColor = Color(0xFFD7CCC8),
        liveOverlayColor = Color(0xFFFFAB40),
        liveOverlayAlpha = 0.11f
    ),

    // ── CLASSIC STYLES ──
    STANDARD(
        displayName = "Original",
        category = FilterCategory.STYLES,
        colorMatrixValues = null,
        beautyGlowStrength = 0f,
        swatchColor = Color.White
    ),
    VIVID(
        displayName = "Vivid",
        category = FilterCategory.STYLES,
        colorMatrixValues = floatArrayOf(
            1.22f, 0f, 0f, 0f, -8f,
            0f, 1.22f, 0f, 0f, -8f,
            0f, 0f, 1.22f, 0f, -8f,
            0f, 0f, 0f, 1f, 0f
        ),
        beautyGlowStrength = 0f,
        swatchColor = Color(0xFFFF5252),
        liveOverlayColor = Color(0xFFFF3B30),
        liveOverlayAlpha = 0.06f
    ),
    WARM(
        displayName = "Warm",
        category = FilterCategory.STYLES,
        colorMatrixValues = floatArrayOf(
            1.15f, 0f, 0f, 0f, 14f,
            0f, 1.05f, 0f, 0f, 6f,
            0f, 0f, 0.90f, 0f, -14f,
            0f, 0f, 0f, 1f, 0f
        ),
        beautyGlowStrength = 0f,
        swatchColor = Color(0xFFFFB74D),
        liveOverlayColor = Color(0xFFFF9500),
        liveOverlayAlpha = 0.08f
    ),
    COOL(
        displayName = "Cool",
        category = FilterCategory.STYLES,
        colorMatrixValues = floatArrayOf(
            0.90f, 0f, 0f, 0f, -10f,
            0f, 1.05f, 0f, 0f, 4f,
            0f, 0f, 1.22f, 0f, 18f,
            0f, 0f, 0f, 1f, 0f
        ),
        beautyGlowStrength = 0f,
        swatchColor = Color(0xFF64B5F6),
        liveOverlayColor = Color(0xFF0A84FF),
        liveOverlayAlpha = 0.08f
    ),
    DRAMATIC_NOIR(
        displayName = "Noir",
        category = FilterCategory.STYLES,
        colorMatrixValues = floatArrayOf(
            0.33f, 0.59f, 0.11f, 0f, -10f,
            0.33f, 0.59f, 0.11f, 0f, -10f,
            0.33f, 0.59f, 0.11f, 0f, -10f,
            0f, 0f, 0f, 1f, 0f
        ),
        beautyGlowStrength = 0f,
        swatchColor = Color(0xFF424242)
    ),
    SILVERTONE(
        displayName = "Silver",
        category = FilterCategory.STYLES,
        colorMatrixValues = floatArrayOf(
            0.30f, 0.55f, 0.15f, 0f, 22f,
            0.30f, 0.55f, 0.15f, 0f, 22f,
            0.30f, 0.55f, 0.15f, 0f, 28f,
            0f, 0f, 0f, 1f, 0f
        ),
        beautyGlowStrength = 0f,
        swatchColor = Color(0xFFB0BEC5)
    );

    val colorMatrix: ColorMatrix?
        get() = colorMatrixValues?.let { ColorMatrix(it) }

    fun getInterpolatedMatrix(intensity: Float): ColorMatrix? {
        val base = colorMatrixValues ?: return null
        val alpha = intensity.coerceIn(0f, 1f)
        val identity = floatArrayOf(
            1f, 0f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f, 0f,
            0f, 0f, 1f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
        val result = FloatArray(20) { i ->
            identity[i] * (1f - alpha) + base[i] * alpha
        }
        return ColorMatrix(result)
    }
}

/**
 * Authentic Apple iOS Pro In-App Camera Screen.
 * 
 * Advanced & Professional Features Integrated:
 * 1. Dual Photo & Video Capture with CameraX VideoCapture<Recorder>
 * 2. QuickTake: Hold shutter in Photo mode to seamlessly record video
 * 3. Interactive Tap-to-Focus with Vertical Exposure (EV Sun Icon Slider
 * 4. Long-Press AE / AF Lock with yellow pill indicator banner
 * 5. 3x3 Rule-of-Thirds Grid & Horizon Level indicator
 * 6. Aspect Ratio Switcher (4:3, 16:9, 1:1) with live viewfinder framing
 * 7. 4-State Flash System (Off, Auto, On, Continuous Torch)
 * 8. Pro Photographic Styles / Live Color Grading Filters (Standard, Vivid, Warm, Cool, Noir, Silver)
 * 9. Multi-Lens Zoom System (.5x, 1x, 2x, 3x, 5x) with smooth dial
 * 10. Front Camera Screen Flash & 3D Spring Camera Switcher
 * 11. Self-Timer (Off, 3s, 10s) with acoustic & visual countdown
 * 12. Full-featured Media Review Studio with looping Video playback, Save to Device, and Direct Send
 */
@SuppressLint("ClickableViewAccessibility")
@Composable
fun IosCameraScreen(
    onDismiss: () -> Unit,
    onPhotoCaptured: (Uri, String?) -> Unit,
    onVideoCaptured: ((Uri, String?) -> Unit)? = null,
    modifier: Modifier = Modifier,
    initialMode: IosCameraMode = IosCameraMode.PHOTO,
    lockToVideoMode: Boolean = false,
    presetAudioUri: Uri? = null,
    presetAudioLabel: String? = null,
    presetAudioStartMs: Long = 0L,
    presetAudioDurationMs: Long = 0L,
    muxPresetAudioIntoOutput: Boolean = false,
    remixConfig: com.chroma.studio.model.FlashRemixConfig? = null,
    onUpdateRemixConfig: ((com.chroma.studio.model.FlashRemixConfig) -> Unit)? = null,
    initialCaption: String = "",
    autoDismissOnCapture: Boolean = true,
    showViewOnceToggle: Boolean = false,
    isViewOnce: Boolean = false,
    onToggleViewOnce: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(PermissionHelper.hasCameraPermission(context))
    }
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val camGranted = grants[Manifest.permission.CAMERA] ?: PermissionHelper.hasCameraPermission(context)
        val micGranted = grants[Manifest.permission.RECORD_AUDIO]
            ?: (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
        hasCameraPermission = camGranted
        hasMicPermission = micGranted
        if (!camGranted) {
            onDismiss()
        }
    }

    LaunchedEffect(Unit) {
        val needed = buildList {
            if (!hasCameraPermission) add(Manifest.permission.CAMERA)
            if ((lockToVideoMode || remixConfig != null || initialMode == IosCameraMode.VIDEO) && !hasMicPermission) {
                add(Manifest.permission.RECORD_AUDIO)
            }
        }
        if (needed.isNotEmpty()) {
            permissionLauncher.launch(needed.toTypedArray())
        }
    }

    if (!hasCameraPermission) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Camera permission required",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
        }
        return
    }

    var activeRemixConfig by remember(remixConfig?.sourcePostId) { mutableStateOf(remixConfig) }
    val isVisualRemixMode = activeRemixConfig?.mode?.isVisualComposite == true
    var recordingSpeed by remember { mutableFloatStateOf(1f) }
    var isCountdownRunning by remember { mutableStateOf(false) }

    // Camera Configuration State
    var cameraSelector by remember { mutableStateOf(CameraSelector.DEFAULT_BACK_CAMERA) }
    var flashMode by remember { mutableStateOf(IosFlashMode.OFF) }
    var selectedMode by remember {
        mutableStateOf(if (lockToVideoMode || presetAudioUri != null || activeRemixConfig != null) IosCameraMode.VIDEO else initialMode)
    }
    var aspectRatio by remember {
        mutableStateOf(
            if (lockToVideoMode || presetAudioUri != null || activeRemixConfig != null) ProAspectRatio.RATIO_16_9
            else ProAspectRatio.RATIO_4_3
        )
    }
    var selectedFilter by remember { mutableStateOf(ProCameraFilter.STANDARD) }
    var selectedCategory by remember { mutableStateOf(FilterCategory.BEAUTY) }
    var filterIntensity by remember { mutableFloatStateOf(0.80f) }
    var showFilterTray by remember { mutableStateOf(false) }
    var showGrid by remember { mutableStateOf(false) }
    var showLevel by remember { mutableStateOf(false) }
    var horizonRollDeg by remember { mutableFloatStateOf(0f) }
    var isGalleryPickerOpen by remember { mutableStateOf(false) }

    // Real Accelerometer Horizon Level Sensor when Level is enabled
    DisposableEffect(showLevel, context) {
        if (!showLevel) {
            onDispose {}
        } else {
            val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            if (sensorManager == null || sensor == null) {
                onDispose {}
            } else {
                var smoothedGx = 0f
                var smoothedGy = 9.81f
                val listener = object : SensorEventListener {
                    override fun onSensorChanged(event: SensorEvent) {
                        val alpha = 0.18f
                        smoothedGx = smoothedGx * (1f - alpha) + event.values[0] * alpha
                        smoothedGy = smoothedGy * (1f - alpha) + event.values[1] * alpha
                        horizonRollDeg = IosCameraMath.computeAccelerometerRollDegrees(smoothedGx, smoothedGy)
                    }
                    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
                }
                sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
                onDispose {
                    sensorManager.unregisterListener(listener)
                }
            }
        }
    }

    // Zoom state
    var currentZoomRatio by remember { mutableFloatStateOf(1f) }
    var minZoom by remember { mutableFloatStateOf(1f) }
    var maxZoom by remember { mutableFloatStateOf(8f) }

    // Timer state
    var timerSeconds by remember { mutableIntStateOf(0) }
    var countdownValue by remember { mutableIntStateOf(0) }

    // Tap to focus & Exposure state
    var focusPoint by remember { mutableStateOf<Offset?>(null) }
    var isFocusing by remember { mutableStateOf(false) }
    var isAeAfLocked by remember { mutableStateOf(false) }
    var exposureCompensationIndex by remember { mutableIntStateOf(0) }
    var minExposureIndex by remember { mutableIntStateOf(-4) }
    var maxExposureIndex by remember { mutableIntStateOf(4) }

    // Video Recording state
    var isRecordingVideo by remember { mutableStateOf(false) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }
    var videoDurationSeconds by remember { mutableIntStateOf(0) }
    var isQuickTake by remember { mutableStateOf(false) }

    // Review Captured Media State
    var capturedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var capturedPhotoFile by remember { mutableStateOf<File?>(null) }
    var capturedVideoUri by remember { mutableStateOf<Uri?>(null) }
    var capturedVideoFile by remember { mutableStateOf<File?>(null) }
    var isCapturingPhotoAnimation by remember { mutableStateOf(false) }
    var isReviewing by remember { mutableStateOf(false) }
    var captionText by remember(initialCaption) { mutableStateOf(initialCaption) }
    var isPreviewingPresetAudio by remember(presetAudioUri) { mutableStateOf(false) }
    var isMuxingPresetAudio by remember { mutableStateOf(false) }

    // Pre-loaded Original Audio / Soundtrack player for Flash Remix recording
    val presetAudioPlayer = remember(presetAudioUri, context) {
        if (presetAudioUri == null) null
        else androidx.media3.exoplayer.ExoPlayer.Builder(context)
            .setAudioAttributes(
                androidx.media3.common.AudioAttributes.Builder()
                    .setUsage(androidx.media3.common.C.USAGE_MEDIA)
                    .setContentType(androidx.media3.common.C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true
            )
            .build().apply {
                setMediaItem(androidx.media3.common.MediaItem.fromUri(presetAudioUri))
                repeatMode = androidx.media3.common.Player.REPEAT_MODE_ONE
                prepare()
                if (presetAudioStartMs > 0L) seekTo(presetAudioStartMs)
            }
    }
    DisposableEffect(presetAudioPlayer) {
        onDispose {
            try {
                presetAudioPlayer?.stop()
                presetAudioPlayer?.release()
            } catch (_: Throwable) {}
        }
    }

    val headphonesConnected = remember(context) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        am?.getDevices(AudioManager.GET_DEVICES_OUTPUTS)?.any { dev ->
            dev.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                dev.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                dev.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                dev.type == AudioDeviceInfo.TYPE_USB_HEADSET
        } == true
    }

    // Synchronized Reference Video Player for Visual Remix Modes (Duet / Top-Bottom / PiP / Stitch)
    val referenceVideoPlayer = remember(activeRemixConfig?.sourceLocalVideoUri, context) {
        val uriStr = activeRemixConfig?.takeIf { it.mode.isVisualComposite }?.sourceLocalVideoUri
        if (uriStr.isNullOrBlank()) null
        else androidx.media3.exoplayer.ExoPlayer.Builder(context)
            .setAudioAttributes(
                androidx.media3.common.AudioAttributes.Builder()
                    .setUsage(androidx.media3.common.C.USAGE_MEDIA)
                    .setContentType(androidx.media3.common.C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                false
            )
            .build().apply {
                setMediaItem(androidx.media3.common.MediaItem.fromUri(Uri.parse(uriStr)))
                repeatMode = if (activeRemixConfig?.mode?.isSimultaneousSplitOrOverlay == true) {
                    androidx.media3.common.Player.REPEAT_MODE_ONE
                } else {
                    androidx.media3.common.Player.REPEAT_MODE_OFF
                }
                prepare()
            }
    }
    DisposableEffect(referenceVideoPlayer) {
        onDispose {
            try {
                referenceVideoPlayer?.stop()
                referenceVideoPlayer?.release()
            } catch (_: Throwable) {}
        }
    }
    LaunchedEffect(
        referenceVideoPlayer,
        isRecordingVideo,
        isReviewing,
        activeRemixConfig?.mode,
        activeRemixConfig?.stitchTrimStartMs,
        activeRemixConfig?.stitchTrimEndMs,
        activeRemixConfig?.originalAudioVolume
    ) {
        val rp = referenceVideoPlayer ?: return@LaunchedEffect
        val cfg = activeRemixConfig ?: return@LaunchedEffect
        if (isReviewing) {
            runCatching {
                rp.playWhenReady = false
                rp.pause()
            }
            return@LaunchedEffect
        }
        val effectiveVol = ((if (headphonesConnected) 0.9f else 0.65f) * cfg.originalAudioVolume.coerceIn(0f, 1f)).coerceIn(0f, 1f)
        if (!isRecordingVideo) {
            if (cfg.mode == com.chroma.studio.model.FlashRemixMode.STITCH) {
                val sMs = cfg.stitchTrimStartMs.coerceAtLeast(0L)
                val eMs = cfg.stitchTrimEndMs.coerceAtLeast(sMs + 500L)
                rp.setPlaybackSpeed(1f)
                rp.seekTo(sMs)
                rp.volume = effectiveVol
                rp.playWhenReady = true
                while (kotlinx.coroutines.currentCoroutineContext()[kotlinx.coroutines.Job]?.isActive != false) {
                    if (rp.currentPosition >= eMs || rp.currentPosition < (sMs - 150L).coerceAtLeast(0L)) {
                        rp.seekTo(sMs)
                    }
                    delay(50L)
                }
            } else {
                rp.playWhenReady = false
                rp.seekTo(0L)
            }
        }
    }

    // Recent device media thumbnail for bottom-left preview
    var recentMediaUri by remember { mutableStateOf<Uri?>(null) }
    LaunchedEffect(Unit) {
        try {
            val media = MediaStoreHelper.loadDeviceMedia(context)
            recentMediaUri = media.firstOrNull()?.uri
        } catch (_: Exception) {}
    }

    // CameraX controllers
    var imageCapture: ImageCapture? by remember { mutableStateOf(null) }
    var videoCapture: VideoCapture<Recorder>? by remember { mutableStateOf(null) }
    var cameraControl: CameraControl? by remember { mutableStateOf(null) }
    var cameraInfo: CameraInfo? by remember { mutableStateOf(null) }

    // Recording duration timer
    LaunchedEffect(isRecordingVideo) {
        if (isRecordingVideo) {
            videoDurationSeconds = 0
            while (isRecordingVideo) {
                delay(1000)
                videoDurationSeconds++
                if ((lockToVideoMode || muxPresetAudioIntoOutput) && videoDurationSeconds >= 60) {
                    activeRecording?.stop()
                    activeRecording = null
                    isRecordingVideo = false
                    isQuickTake = false
                    break
                }
            }
        } else {
            videoDurationSeconds = 0
        }
    }

    // Flash white shutter effect for selfie front camera
    var isFrontScreenFlashActive by remember { mutableStateOf(false) }

    // Helper: Stop video recording cleanly
    fun stopVideoRecording() {
        if (isRecordingVideo) {
            activeRecording?.stop()
            activeRecording = null
            isRecordingVideo = false
            isQuickTake = false
            try {
                presetAudioPlayer?.pause()
                if (presetAudioStartMs > 0L) presetAudioPlayer?.seekTo(presetAudioStartMs) else presetAudioPlayer?.seekTo(0L)
                referenceVideoPlayer?.pause()
                referenceVideoPlayer?.seekTo(0L)
            } catch (_: Throwable) {}
            SoundManager.playPop()
        }
    }

    androidx.activity.compose.BackHandler(enabled = lockToVideoMode || presetAudioUri != null || activeRemixConfig != null) {
        when {
            isMuxingPresetAudio -> Unit
            isRecordingVideo -> stopVideoRecording()
            isReviewing -> {
                capturedPhotoFile?.delete()
                capturedVideoFile?.delete()
                capturedPhotoUri = null
                capturedVideoUri = null
                capturedPhotoFile = null
                capturedVideoFile = null
                isReviewing = false
            }
            else -> {
                try { presetAudioPlayer?.pause() } catch (_: Throwable) {}
                onDismiss()
            }
        }
    }

    // Helper: Start video recording
    fun startVideoRecording(videoCap: VideoCapture<Recorder>?) {
        val cap = videoCap ?: return
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        SoundManager.playPop()
        isPreviewingPresetAudio = false
        try { presetAudioPlayer?.pause() } catch (_: Throwable) {}

        val videoFile = File(context.cacheDir, "camera_video_${System.currentTimeMillis()}.mp4")
        val outputOptions = FileOutputOptions.Builder(videoFile).build()

        val skipCameraMic = muxPresetAudioIntoOutput && !isVisualRemixMode
        val pendingRecording = cap.output.prepareRecording(context, outputOptions)
        if (!skipCameraMic &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        ) {
            try {
                pendingRecording.withAudioEnabled()
            } catch (_: Exception) {}
        }

        activeRecording = pendingRecording.start(ContextCompat.getMainExecutor(context)) { recordEvent ->
            when (recordEvent) {
                is VideoRecordEvent.Start -> {
                    isRecordingVideo = true
                    try {
                        presetAudioPlayer?.let { audioExo ->
                            audioExo.seekTo(presetAudioStartMs.coerceAtLeast(0L))
                            audioExo.setPlaybackSpeed(recordingSpeed)
                            audioExo.volume = 1f
                            audioExo.play()
                        }
                        if (isVisualRemixMode && activeRemixConfig?.mode?.isSimultaneousSplitOrOverlay == true) {
                            referenceVideoPlayer?.let { refExo ->
                                refExo.seekTo(0L)
                                refExo.setPlaybackSpeed(1f)
                                val volScale = (activeRemixConfig?.originalAudioVolume ?: 1f).coerceIn(0f, 1f)
                                refExo.volume = ((if (headphonesConnected) 1f else 0.65f) * volScale).coerceIn(0f, 1f)
                                refExo.play()
                            }
                        } else {
                            referenceVideoPlayer?.pause()
                        }
                    } catch (_: Throwable) {}
                }
                is VideoRecordEvent.Finalize -> {
                    isRecordingVideo = false
                    try {
                        presetAudioPlayer?.pause()
                        presetAudioPlayer?.seekTo(presetAudioStartMs.coerceAtLeast(0L))
                        referenceVideoPlayer?.pause()
                        referenceVideoPlayer?.seekTo(0L)
                    } catch (_: Throwable) {}
                    if (!recordEvent.hasError()) {
                        if (!isVisualRemixMode && presetAudioUri != null && muxPresetAudioIntoOutput) {
                            coroutineScope.launch {
                                isMuxingPresetAudio = true
                                val muxedFile = File(context.cacheDir, "camera_remix_${System.currentTimeMillis()}.mp4")
                                val finalFile = com.chroma.studio.utils.VideoProcessor.muxVideoWithExternalAudio(
                                    context = context,
                                    videoFile = videoFile,
                                    audioUri = presetAudioUri,
                                    audioStartMs = presetAudioStartMs,
                                    outputFile = muxedFile
                                )
                                isMuxingPresetAudio = false
                                if (finalFile != null && finalFile.exists() && finalFile.length() > 0L) {
                                    try { videoFile.delete() } catch (_: Throwable) {}
                                    capturedVideoFile = finalFile
                                    capturedVideoUri = Uri.fromFile(finalFile)
                                    isReviewing = true
                                } else {
                                    Toast.makeText(context, "Could not attach original sound — keeping camera clip", Toast.LENGTH_SHORT).show()
                                    capturedVideoFile = videoFile
                                    capturedVideoUri = Uri.fromFile(videoFile)
                                    isReviewing = true
                                }
                            }
                        } else {
                            capturedVideoFile = videoFile
                            capturedVideoUri = Uri.fromFile(videoFile)
                            isReviewing = true
                        }
                    } else {
                        Toast.makeText(context, "Video recording error: ${recordEvent.cause?.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    // Camera & review screens always render on a dark black canvas
    com.chroma.studio.ui.components.OverrideSystemBars(
        lightStatusBars = false,
        lightNavigationBars = false,
        layer = com.chroma.studio.ui.components.SystemBarLayer.MODAL
    )

    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    var cameraProviderRef by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    // Cleanly unbind CameraX hardware while reviewing a captured photo/video, and rebind when resuming
    LaunchedEffect(cameraSelector, aspectRatio, isReviewing, previewViewRef) {
        if (isReviewing) {
            runCatching { cameraProviderRef?.unbindAll() }
            return@LaunchedEffect
        }
        val previewView = previewViewRef ?: return@LaunchedEffect
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()
                cameraProviderRef = cameraProvider

                val cameraAspect = when (aspectRatio) {
                    ProAspectRatio.RATIO_16_9 -> AspectRatio.RATIO_16_9
                    ProAspectRatio.RATIO_4_3, ProAspectRatio.RATIO_1_1 -> AspectRatio.RATIO_4_3
                }

                @Suppress("DEPRECATION")
                val preview = Preview.Builder()
                    .setTargetAspectRatio(cameraAspect)
                    .build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }

                @Suppress("DEPRECATION")
                val capture = ImageCapture.Builder()
                    .setTargetAspectRatio(cameraAspect)
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .setFlashMode(
                        when (flashMode) {
                            IosFlashMode.ON -> ImageCapture.FLASH_MODE_ON
                            IosFlashMode.AUTO -> ImageCapture.FLASH_MODE_AUTO
                            IosFlashMode.OFF, IosFlashMode.TORCH -> ImageCapture.FLASH_MODE_OFF
                        }
                    )
                    .build()
                imageCapture = capture

                val recorder = Recorder.Builder()
                    .setQualitySelector(QualitySelector.from(Quality.HD, FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)))
                    .build()
                val vidCapture = VideoCapture.Builder(recorder)
                    .setMirrorMode(MirrorMode.MIRROR_MODE_ON_FRONT_ONLY)
                    .build()
                videoCapture = vidCapture

                cameraProvider.unbindAll()
                val camera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    cameraSelector,
                    preview,
                    capture,
                    vidCapture
                )
                cameraControl = camera.cameraControl
                cameraInfo = camera.cameraInfo

                if (camera.cameraInfo.hasFlashUnit()) {
                    camera.cameraControl.enableTorch(flashMode == IosFlashMode.TORCH)
                }

                val expState = camera.cameraInfo.exposureState
                minExposureIndex = expState.exposureCompensationRange.lower
                maxExposureIndex = expState.exposureCompensationRange.upper
                exposureCompensationIndex = expState.exposureCompensationIndex

                camera.cameraInfo.zoomState.observe(lifecycleOwner) { zoomState ->
                    currentZoomRatio = zoomState.zoomRatio
                    minZoom = zoomState.minZoomRatio
                    maxZoom = zoomState.maxZoomRatio
                }
            } catch (e: Exception) {
                Log.e("IosCamera", "Failed to bind CameraX use cases", e)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    DisposableEffect(Unit) {
        onDispose {
            try { cameraProviderRef?.unbindAll() } catch (_: Exception) {}
        }
    }

    // If reviewing captured photo or video, show the Pro Review Screen
    if (isReviewing && (capturedPhotoUri != null || capturedVideoUri != null)) {
        IosCameraReviewScreen(
            photoUri = capturedPhotoUri,
            videoUri = capturedVideoUri,
            captionText = captionText,
            showViewOnceToggle = showViewOnceToggle,
            isViewOnce = isViewOnce,
            onToggleViewOnce = onToggleViewOnce,
            activeFilter = selectedFilter,
            filterIntensity = filterIntensity,
            aspectRatio = aspectRatio,
            onFilterChange = { selectedFilter = it },
            onCaptionChange = { captionText = it },
            onRetake = {
                capturedPhotoFile?.delete()
                capturedVideoFile?.delete()
                capturedPhotoUri = null
                capturedVideoUri = null
                capturedPhotoFile = null
                capturedVideoFile = null
                captionText = ""
                isReviewing = false
            },
            onSend = { finalProcessedUri ->
                if (capturedVideoUri != null) {
                    val vidUri = capturedVideoUri!!
                    val caption = captionText.takeIf { it.isNotBlank() }
                    if (onVideoCaptured != null) {
                        onVideoCaptured(vidUri, caption)
                    } else {
                        onPhotoCaptured(vidUri, caption)
                    }
                    if (autoDismissOnCapture) onDismiss()
                } else if (finalProcessedUri != null) {
                    val caption = captionText.takeIf { it.isNotBlank() }
                    onPhotoCaptured(finalProcessedUri, caption)
                    if (autoDismissOnCapture) onDismiss()
                }
            }
        )
        return
    }

    // In-Camera Quick Media Picker Modal (opens from bottom-left Recent Thumbnail)
    if (isGalleryPickerOpen) {
        OscellionGalleryModal(
            isOpen = true,
            title = "Choose Photo or Video",
            allowedMediaFilter = if (lockToVideoMode) GalleryMediaTypeFilter.VIDEOS else GalleryMediaTypeFilter.ALL,
            maxSelection = 1,
            showCameraTile = false,
            layoutMode = GalleryLayoutMode.BOTTOM_SHEET,
            onMediaSelected = { uris, _ ->
                isGalleryPickerOpen = false
                val picked = uris.firstOrNull() ?: return@OscellionGalleryModal
                val mime = runCatching { context.contentResolver.getType(picked).orEmpty() }.getOrDefault("")
                if (mime.startsWith("video/")) {
                    if (!isVisualRemixMode && presetAudioUri != null && muxPresetAudioIntoOutput) {
                        coroutineScope.launch {
                            isMuxingPresetAudio = true
                            val srcCopy = File(context.cacheDir, "picked_remix_src_${System.currentTimeMillis()}.mp4")
                            val copiedOk = withContext(Dispatchers.IO) {
                                runCatching {
                                    context.contentResolver.openInputStream(picked)?.use { inp ->
                                        FileOutputStream(srcCopy).use { out -> inp.copyTo(out) }
                                    }
                                    srcCopy.exists() && srcCopy.length() > 0L
                                }.getOrDefault(false)
                            }
                            val finalOut = if (copiedOk) {
                                val muxed = File(context.cacheDir, "camera_remix_${System.currentTimeMillis()}.mp4")
                                com.chroma.studio.utils.VideoProcessor.muxVideoWithExternalAudio(
                                    context = context,
                                    videoFile = srcCopy,
                                    audioUri = presetAudioUri,
                                    audioStartMs = presetAudioStartMs,
                                    outputFile = muxed
                                )
                            } else null
                            runCatching { srcCopy.delete() }
                            isMuxingPresetAudio = false
                            val resolvedUri = if (finalOut != null && finalOut.exists() && finalOut.length() > 0L) {
                                Uri.fromFile(finalOut)
                            } else {
                                picked
                            }
                            if (onVideoCaptured != null) {
                                onVideoCaptured(resolvedUri, captionText.takeIf { it.isNotBlank() })
                            } else {
                                onPhotoCaptured(resolvedUri, captionText.takeIf { it.isNotBlank() })
                            }
                            if (autoDismissOnCapture) onDismiss()
                        }
                    } else {
                        if (onVideoCaptured != null) {
                            onVideoCaptured(picked, captionText.takeIf { it.isNotBlank() })
                        } else {
                            onPhotoCaptured(picked, captionText.takeIf { it.isNotBlank() })
                        }
                        if (autoDismissOnCapture) onDismiss()
                    }
                } else {
                    onPhotoCaptured(picked, captionText.takeIf { it.isNotBlank() })
                    if (autoDismissOnCapture) onDismiss()
                }
            },
            onDismiss = { isGalleryPickerOpen = false }
        )
    }

    // Full Professional Camera Viewport
    val density = LocalDensity.current
    val latestZoomRatio by rememberUpdatedState(currentZoomRatio)
    val latestMinZoom by rememberUpdatedState(minZoom)
    val latestMaxZoom by rememberUpdatedState(maxZoom)
    val latestCameraControl by rememberUpdatedState(cameraControl)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // ── 1. CameraX Viewfinder (with Synchronized Visual Remix Layout when active) ──
        val cameraViewfinderComposable: @Composable (Modifier) -> Unit = { vfModifier ->
            AndroidView(
                factory = { ctx ->
                    val previewView = PreviewView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        implementationMode = if (isVisualRemixMode) {
                            PreviewView.ImplementationMode.COMPATIBLE
                        } else {
                            PreviewView.ImplementationMode.PERFORMANCE
                        }
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }

                    // Pinch to Zoom gesture with fresh state refs
                    val scaleGestureDetector = ScaleGestureDetector(ctx, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
                        override fun onScale(detector: ScaleGestureDetector): Boolean {
                            val newZoom = (latestZoomRatio * detector.scaleFactor).coerceIn(latestMinZoom, latestMaxZoom)
                            latestCameraControl?.setZoomRatio(newZoom)
                            return true
                        }
                    })

                    previewView.setOnTouchListener { _, event ->
                        scaleGestureDetector.onTouchEvent(event)
                        event.pointerCount > 1
                    }

                    previewViewRef = previewView
                    previewView
                },
                modifier = vfModifier
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { offset ->
                                focusPoint = offset
                                isFocusing = true
                                isAeAfLocked = false
                                cameraControl?.let { control ->
                                    val factory = previewViewRef?.meteringPointFactory
                                        ?: SurfaceOrientedMeteringPointFactory(size.width.toFloat(), size.height.toFloat())
                                    val meteringPoint = factory.createPoint(offset.x, offset.y)
                                    val action = FocusMeteringAction.Builder(
                                        meteringPoint,
                                        FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
                                    ).build()
                                    control.startFocusAndMetering(action)
                                }
                            },
                            onLongPress = { offset ->
                                focusPoint = offset
                                isFocusing = true
                                isAeAfLocked = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                SoundManager.playPop()
                                cameraControl?.let { control ->
                                    val factory = previewViewRef?.meteringPointFactory
                                        ?: SurfaceOrientedMeteringPointFactory(size.width.toFloat(), size.height.toFloat())
                                    val meteringPoint = factory.createPoint(offset.x, offset.y)
                                    val action = FocusMeteringAction.Builder(
                                        meteringPoint,
                                        FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE
                                    )
                                        .disableAutoCancel()
                                        .build()
                                    control.startFocusAndMetering(action)
                                }
                            }
                        )
                    }
            )
        }

        val referenceVideoSurface: @Composable (Modifier) -> Unit = { refMod ->
            val rp = referenceVideoPlayer
            if (rp != null) {
                AndroidView(
                    factory = { ctx ->
                        TextureView(ctx).also { tv -> rp.setVideoTextureView(tv) }
                    },
                    onRelease = { tv ->
                        runCatching { rp.clearVideoTextureView(tv) }
                    },
                    modifier = refMod
                )
            } else {
                Box(modifier = refMod.background(Color.Black))
            }
        }

        val activeRmx = activeRemixConfig
        when {
            activeRmx != null && activeRmx.mode == com.chroma.studio.model.FlashRemixMode.SIDE_BY_SIDE -> {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (activeRmx.swapPanels) {
                        cameraViewfinderComposable(Modifier.weight(1f).fillMaxHeight())
                        referenceVideoSurface(Modifier.weight(1f).fillMaxHeight())
                    } else {
                        referenceVideoSurface(Modifier.weight(1f).fillMaxHeight())
                        cameraViewfinderComposable(Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }
            activeRmx != null && activeRmx.mode == com.chroma.studio.model.FlashRemixMode.TOP_BOTTOM -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    if (activeRmx.swapPanels) {
                        cameraViewfinderComposable(Modifier.weight(1f).fillMaxWidth())
                        referenceVideoSurface(Modifier.weight(1f).fillMaxWidth())
                    } else {
                        referenceVideoSurface(Modifier.weight(1f).fillMaxWidth())
                        cameraViewfinderComposable(Modifier.weight(1f).fillMaxWidth())
                    }
                }
            }
            activeRmx != null && activeRmx.mode == com.chroma.studio.model.FlashRemixMode.PIP_REACT -> {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val containerW = with(LocalDensity.current) { maxWidth.toPx() }.coerceAtLeast(1f)
                    val containerH = with(LocalDensity.current) { maxHeight.toPx() }.coerceAtLeast(1f)
                    val bubbleScale = activeRmx.pipScale.coerceIn(0.18f, 0.48f)
                    val pipW = containerW * bubbleScale
                    val pipH = containerH * bubbleScale
                    val maxOffsetX = (containerW - pipW).coerceAtLeast(1f)
                    val maxOffsetY = (containerH - pipH).coerceAtLeast(1f)
                    val xPx = (activeRmx.pipNormalizedX.coerceIn(0f, 1f) * maxOffsetX).roundToInt()
                    val yPx = (activeRmx.pipNormalizedY.coerceIn(0f, 1f) * maxOffsetY).roundToInt()
                    val pipShape = if (activeRmx.pipShape == "circle") CircleShape else RoundedCornerShape(16.dp)
                    val latestCfg by rememberUpdatedState(activeRmx)
                    val latestMaxX by rememberUpdatedState(maxOffsetX)
                    val latestMaxY by rememberUpdatedState(maxOffsetY)

                    if (activeRmx.swapPanels) {
                        cameraViewfinderComposable(Modifier.fillMaxSize())
                    } else {
                        referenceVideoSurface(Modifier.fillMaxSize())
                    }
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(xPx, yPx) }
                            .size(width = maxWidth * bubbleScale, height = maxHeight * bubbleScale)
                            .clip(pipShape)
                            .border(1.5.dp, Color.White.copy(alpha = 0.85f), pipShape)
                            .pointerInput(Unit) {
                                var dragXPx = 0f
                                var dragYPx = 0f
                                detectDragGestures(
                                    onDragStart = {
                                        val cfg = latestCfg
                                        dragXPx = cfg.pipNormalizedX.coerceIn(0f, 1f) * latestMaxX
                                        dragYPx = cfg.pipNormalizedY.coerceIn(0f, 1f) * latestMaxY
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dragXPx = (dragXPx + dragAmount.x).coerceIn(0f, latestMaxX)
                                        dragYPx = (dragYPx + dragAmount.y).coerceIn(0f, latestMaxY)
                                        val next = latestCfg.copy(
                                            pipNormalizedX = (dragXPx / latestMaxX).coerceIn(0f, 1f),
                                            pipNormalizedY = (dragYPx / latestMaxY).coerceIn(0f, 1f)
                                        )
                                        activeRemixConfig = next
                                        onUpdateRemixConfig?.invoke(next)
                                    }
                                )
                            }
                    ) {
                        if (activeRmx.swapPanels) {
                            referenceVideoSurface(Modifier.fillMaxSize())
                        } else {
                            cameraViewfinderComposable(Modifier.fillMaxSize())
                        }
                    }
                }
            }
            activeRmx != null && activeRmx.mode == com.chroma.studio.model.FlashRemixMode.GREEN_SCREEN -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (activeRmx.swapPanels) {
                        cameraViewfinderComposable(Modifier.fillMaxSize())
                    } else {
                        referenceVideoSurface(Modifier.fillMaxSize())
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 140.dp)
                            .size(width = 210.dp, height = 340.dp)
                            .clip(RoundedCornerShape(topStart = 110.dp, topEnd = 110.dp, bottomStart = 28.dp, bottomEnd = 28.dp))
                            .border(1.5.dp, Color(0xFF32D74B).copy(alpha = 0.85f), RoundedCornerShape(topStart = 110.dp, topEnd = 110.dp, bottomStart = 28.dp, bottomEnd = 28.dp))
                    ) {
                        if (activeRmx.swapPanels) {
                            referenceVideoSurface(Modifier.fillMaxSize())
                        } else {
                            cameraViewfinderComposable(Modifier.fillMaxSize())
                        }
                    }
                }
            }
            activeRmx != null && activeRmx.mode.isSequential -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    cameraViewfinderComposable(Modifier.fillMaxSize())
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .statusBarsPadding()
                            .padding(top = 66.dp, end = 14.dp)
                            .size(width = 96.dp, height = 152.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                    ) {
                        referenceVideoSurface(Modifier.fillMaxSize())
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(Color.Black.copy(alpha = 0.65f))
                                .padding(vertical = 3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (activeRmx.mode == com.chroma.studio.model.FlashRemixMode.STITCH) {
                                    "Hook Preview"
                                } else {
                                    "Original 1st"
                                },
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
            else -> {
                cameraViewfinderComposable(Modifier.fillMaxSize())
            }
        }

        // ── 2. Photographic Style & Beauty Color Grading Overlay ───────────
        if (selectedFilter != ProCameraFilter.STANDARD && selectedFilter.liveOverlayColor != null) {
            val overlayColor = selectedFilter.liveOverlayColor!!
            val alpha = selectedFilter.liveOverlayAlpha * filterIntensity
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(overlayColor.copy(alpha = alpha))
            )
        }

        // Portrait Mode optical edge vignette
        if (selectedMode == IosCameraMode.PORTRAIT) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.42f)),
                            radius = 950f
                        )
                    )
            )
        }

        // ── 3. Pro Composition Overlays (Grid & Live Accelerometer Level) ──
        if (showGrid) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val gridStroke = Stroke(width = 0.8.dp.toPx())
                val gridColor = Color.White.copy(alpha = 0.28f)

                drawLine(gridColor, Offset(w / 3f, 0f), Offset(w / 3f, h), strokeWidth = gridStroke.width)
                drawLine(gridColor, Offset(2 * w / 3f, 0f), Offset(2 * w / 3f, h), strokeWidth = gridStroke.width)
                drawLine(gridColor, Offset(0f, h / 3f), Offset(w, h / 3f), strokeWidth = gridStroke.width)
                drawLine(gridColor, Offset(0f, 2 * h / 3f), Offset(w, 2 * h / 3f), strokeWidth = gridStroke.width)
            }
        }

        if (showLevel) {
            val isLeveled = IosCameraMath.isHorizonLeveled(horizonRollDeg)
            val reticleTilt = IosCameraMath.normalizeReticleTiltDegrees(horizonRollDeg)
            val levelColor by animateColorAsState(
                targetValue = if (isLeveled) Color(0xFF34C759) else Color(0xFFFFCC00),
                animationSpec = tween(140),
                label = "horizonLevelColor"
            )
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                // Static outer reference ticks + rotating live horizon indicator
                Canvas(modifier = Modifier.size(96.dp, 20.dp)) {
                    val midY = size.height / 2f
                    drawLine(
                        Color.White.copy(alpha = 0.45f),
                        Offset(0f, midY),
                        Offset(16.dp.toPx(), midY),
                        strokeWidth = 1.5.dp.toPx()
                    )
                    drawLine(
                        Color.White.copy(alpha = 0.45f),
                        Offset(size.width - 16.dp.toPx(), midY),
                        Offset(size.width, midY),
                        strokeWidth = 1.5.dp.toPx()
                    )
                }
                Canvas(
                    modifier = Modifier
                        .size(64.dp, 16.dp)
                        .rotate(-reticleTilt)
                ) {
                    val midY = size.height / 2f
                    drawLine(
                        levelColor,
                        Offset(0f, midY),
                        Offset(size.width, midY),
                        strokeWidth = if (isLeveled) 2.5.dp.toPx() else 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        levelColor,
                        radius = 2.5.dp.toPx(),
                        center = Offset(size.width / 2f, midY)
                    )
                }
            }
        }

        // ── 4. Aspect Ratio Masking (1:1 Square & 4:3 Viewfinder Framing) ────
        if (!lockToVideoMode && !isVisualRemixMode) {
            if (aspectRatio == ProAspectRatio.RATIO_1_1) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth().background(Color.Black.copy(alpha = 0.85f)))
                    Spacer(modifier = Modifier.fillMaxWidth().aspectRatio(1f))
                    Box(modifier = Modifier.weight(1f).fillMaxWidth().background(Color.Black.copy(alpha = 0.85f)))
                }
            } else if (aspectRatio == ProAspectRatio.RATIO_4_3) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth().background(Color.Black.copy(alpha = 0.65f)))
                    Spacer(modifier = Modifier.fillMaxWidth().aspectRatio(3f / 4f))
                    Box(modifier = Modifier.weight(1f).fillMaxWidth().background(Color.Black.copy(alpha = 0.65f)))
                }
            }
        }

        // ── 5. Tap to Focus with Accurate Pixel-Mapped Reticle + EV Sun Slider ─
        focusPoint?.let { pt ->
            LaunchedEffect(pt, isAeAfLocked) {
                if (!isAeAfLocked) {
                    isFocusing = true
                    delay(2000)
                    isFocusing = false
                }
            }

            AnimatedVisibility(
                visible = isFocusing || isAeAfLocked,
                enter = scaleIn(initialScale = 1.35f, animationSpec = tween(150)) + fadeIn(),
                exit = fadeOut(animationSpec = tween(300)),
                modifier = Modifier.offset {
                    with(density) {
                        val halfBoxPx = 36.dp.toPx()
                        IntOffset(
                            x = (pt.x - halfBoxPx).roundToInt(),
                            y = (pt.y - halfBoxPx).roundToInt()
                        )
                    }
                }
            ) {
                Box(modifier = Modifier.wrapContentSize()) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .border(1.3.dp, Color(0xFFFFCC00), RoundedCornerShape(3.dp))
                    )
                    // Vertical EV Sun Icon Slider + Readout
                    Row(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .offset(x = 38.dp)
                            .height(84.dp)
                            .pointerInput(minExposureIndex, maxExposureIndex) {
                                detectDragGestures { _, dragAmount ->
                                    val delta = -dragAmount.y / 22f
                                    val current = exposureCompensationIndex
                                    val newIndex = (current + delta.roundToInt()).coerceIn(minExposureIndex, maxExposureIndex)
                                    if (newIndex != current) {
                                        exposureCompensationIndex = newIndex
                                        cameraControl?.setExposureCompensationIndex(newIndex)
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Canvas(modifier = Modifier.width(2.dp).height(52.dp)) {
                            drawLine(Color(0xFFFFCC00).copy(alpha = 0.6f), Offset(0f, 0f), Offset(0f, size.height), strokeWidth = 2.dp.toPx())
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(start = 4.dp)
                        ) {
                            CameraSunIcon(tint = Color(0xFFFFCC00), size = 15.dp)
                            if (exposureCompensationIndex != 0) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = IosCameraMath.formatEvLabel(exposureCompensationIndex),
                                    color = Color(0xFFFFCC00),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // ── 6. AE / AF Lock Banner ─────────────────────────────────────────
        if (isAeAfLocked) {
            Box(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(top = 54.dp)
                    .align(Alignment.TopCenter)
            ) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = Color(0xFFFFCC00),
                    shadowElevation = 6.dp
                ) {
                    Text(
                        text = "AE/AF LOCK",
                        color = Color.Black,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        // ── 7. Video Recording HUD Header ──────────────────────────────────
        if (isRecordingVideo) {
            Box(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(top = 16.dp)
                    .align(Alignment.TopCenter)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.65f),
                    border = androidx.compose.foundation.BorderStroke(0.5.dp, Color.White.copy(alpha = 0.2f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Pulsing red recording dot
                        val infiniteTransition = rememberInfiniteTransition(label = "pulseRed")
                        val redAlpha by infiniteTransition.animateFloat(
                            initialValue = 0.3f,
                            targetValue = 1.0f,
                            animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse),
                            label = "dotAlpha"
                        )
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFF3B30).copy(alpha = redAlpha))
                        )

                        val mins = videoDurationSeconds / 60
                        val secs = videoDurationSeconds % 60
                        Text(
                            text = String.format(Locale.US, "%02d:%02d", mins, secs),
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // ── 8. Timer Countdown Overlay ─────────────────────────────────────
        if (countdownValue > 0) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.35f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$countdownValue",
                    color = Color.White,
                    fontSize = 92.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // ── 9. Shutter Animation White Flash ───────────────────────────────
        AnimatedVisibility(
            visible = isCapturingPhotoAnimation || isFrontScreenFlashActive,
            enter = fadeIn(animationSpec = tween(40)),
            exit = fadeOut(animationSpec = tween(140))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White)
            )
        }

        // ── 10. Top Pro Tools Bar ──────────────────────────────────────────
        if (!isRecordingVideo) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .editorChromeFadeOnScrub()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Dismiss / Close
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDismiss()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    PhosphorCloseX(tint = Color.White, size = 16.dp)
                }

                // Middle Pro Controls: Flash, Aspect Ratio, Grid/Level, Styles, Timer
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Flash / Torch Button (Off, Auto, On, Torch)
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (flashMode != IosFlashMode.OFF) Color(0xFFFFCC00) else Color.Black.copy(alpha = 0.45f))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                flashMode = when (flashMode) {
                                    IosFlashMode.OFF -> IosFlashMode.AUTO
                                    IosFlashMode.AUTO -> IosFlashMode.ON
                                    IosFlashMode.ON -> IosFlashMode.TORCH
                                    IosFlashMode.TORCH -> IosFlashMode.OFF
                                }
                                imageCapture?.flashMode = when (flashMode) {
                                    IosFlashMode.ON -> ImageCapture.FLASH_MODE_ON
                                    IosFlashMode.AUTO -> ImageCapture.FLASH_MODE_AUTO
                                    IosFlashMode.OFF, IosFlashMode.TORCH -> ImageCapture.FLASH_MODE_OFF
                                }
                                try {
                                    cameraControl?.enableTorch(flashMode == IosFlashMode.TORCH)
                                } catch (_: Exception) {}
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        when (flashMode) {
                            IosFlashMode.ON -> CameraFlashOnIcon(tint = Color.Black, size = 18.dp)
                            IosFlashMode.AUTO -> CameraFlashAutoIcon(tint = Color.Black, size = 18.dp)
                            IosFlashMode.TORCH -> CameraTorchIcon(tint = Color.Black, size = 18.dp)
                            IosFlashMode.OFF -> CameraFlashOffIcon(tint = Color.White, size = 18.dp)
                        }
                    }

                    // Aspect Ratio Toggle (4:3, 16:9, 1:1) — hidden during locked video / Remix capture
                    if (!lockToVideoMode && !isVisualRemixMode) {
                        Box(
                            modifier = Modifier
                                .height(36.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.45f))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    aspectRatio = when (aspectRatio) {
                                        ProAspectRatio.RATIO_4_3 -> ProAspectRatio.RATIO_16_9
                                        ProAspectRatio.RATIO_16_9 -> ProAspectRatio.RATIO_1_1
                                        ProAspectRatio.RATIO_1_1 -> ProAspectRatio.RATIO_4_3
                                    }
                                }
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = aspectRatio.title,
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Grid & Level Reticle Toggle
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (showGrid || showLevel) Color(0xFFFFCC00) else Color.Black.copy(alpha = 0.45f))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (!showGrid && !showLevel) {
                                    showGrid = true
                                } else if (showGrid && !showLevel) {
                                    showLevel = true
                                } else {
                                    showGrid = false
                                    showLevel = false
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            showGrid && showLevel -> CameraGridLevelIcon(tint = Color.Black, size = 18.dp)
                            showGrid -> CameraGridIcon(tint = Color.Black, size = 18.dp)
                            showLevel -> CameraLevelIcon(tint = Color.Black, size = 18.dp)
                            else -> CameraGridIcon(tint = Color.White, size = 18.dp)
                        }
                    }

                    // Photographic Styles / Filters Drawer Toggle
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (selectedFilter != ProCameraFilter.STANDARD || showFilterTray) Color(0xFFFFCC00) else Color.Black.copy(alpha = 0.45f))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showFilterTray = !showFilterTray
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selectedFilter.category == FilterCategory.BEAUTY && selectedFilter != ProCameraFilter.STANDARD) {
                            CameraBeautySparkleIcon(
                                tint = Color.Black,
                                size = 18.dp
                            )
                        } else {
                            CameraFilterIcon(
                                tint = if (selectedFilter != ProCameraFilter.STANDARD || showFilterTray) Color.Black else Color.White,
                                size = 18.dp
                            )
                        }
                    }

                    // Self-Timer (Off, 3s, 10s)
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (timerSeconds > 0) Color(0xFFFFCC00) else Color.Black.copy(alpha = 0.45f))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                timerSeconds = when (timerSeconds) {
                                    0 -> 3
                                    3 -> 10
                                    else -> 0
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (timerSeconds > 0) {
                            Text(
                                text = "${timerSeconds}s",
                                color = Color.Black,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            CameraTimerIcon(
                                tint = Color.White,
                                size = 18.dp
                            )
                        }
                    }
                }

                // Balance right spacer
                Spacer(Modifier.size(36.dp))
            }
        }

        // Visual Remix Mode Controls Pill (Layout Switcher, Swap, Speed & Headphone Hint)
        val rmxHud = activeRemixConfig
        if (rmxHud != null && rmxHud.mode.isVisualComposite && !isRecordingVideo) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 64.dp, start = 16.dp, end = 16.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.Black.copy(alpha = 0.68f),
                    border = androidx.compose.foundation.BorderStroke(0.5.dp, Color.White.copy(alpha = 0.24f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (rmxHud.mode.isSimultaneousSplitOrOverlay) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                listOf(
                                    com.chroma.studio.model.FlashRemixMode.SIDE_BY_SIDE to "Side",
                                    com.chroma.studio.model.FlashRemixMode.TOP_BOTTOM to "Stack",
                                    com.chroma.studio.model.FlashRemixMode.PIP_REACT to "PiP",
                                    com.chroma.studio.model.FlashRemixMode.GREEN_SCREEN to "Green"
                                ).forEach { (modeItem, titleText) ->
                                    val selected = rmxHud.mode == modeItem
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (selected) Color(0xFF0A84FF) else Color.White.copy(alpha = 0.14f))
                                            .clickable {
                                                val next = rmxHud.copy(mode = modeItem)
                                                activeRemixConfig = next
                                                onUpdateRemixConfig?.invoke(next)
                                            }
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = titleText,
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (rmxHud.swapPanels) Color(0xFFFF9F0A) else Color.White.copy(alpha = 0.14f))
                                        .clickable {
                                            val next = rmxHud.copy(swapPanels = !rmxHud.swapPanels)
                                            activeRemixConfig = next
                                            onUpdateRemixConfig?.invoke(next)
                                        }
                                        .padding(horizontal = 9.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "Swap",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "${rmxHud.mode.displayLabel} · @${rmxHud.sourceAuthorUsername}",
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        if (rmxHud.mode.isSimultaneousSplitOrOverlay) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "1x Synced",
                                    color = Color(0xFF64D2FF),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (!headphonesConnected) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Lucide.Headphones,
                                            contentDescription = null,
                                            tint = Color(0xFFFFCC00),
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = "Headphones tip",
                                            color = Color.White.copy(alpha = 0.8f),
                                            fontSize = 10.5.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Preset Original Audio / Soundtrack Pill when Remixing in Camera
        if (!presetAudioLabel.isNullOrBlank() && presetAudioUri != null && !isVisualRemixMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 64.dp, start = 24.dp, end = 24.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.65f),
                    border = androidx.compose.foundation.BorderStroke(0.5.dp, Color.White.copy(alpha = 0.24f))
                ) {
                    Row(
                        modifier = Modifier
                            .clickable(enabled = !isRecordingVideo && presetAudioPlayer != null) {
                                val nextPlay = !isPreviewingPresetAudio
                                isPreviewingPresetAudio = nextPlay
                                try {
                                    presetAudioPlayer?.let { p ->
                                        if (nextPlay) {
                                            p.seekTo(presetAudioStartMs.coerceAtLeast(0L))
                                            p.volume = 1f
                                            p.play()
                                        } else {
                                            p.pause()
                                        }
                                    }
                                } catch (_: Throwable) {}
                            }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Lucide.Music,
                            contentDescription = null,
                            tint = Color(0xFFFFCC00),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = presetAudioLabel,
                            color = Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (!isRecordingVideo && presetAudioPlayer != null) {
                            Icon(
                                imageVector = if (isPreviewingPresetAudio) Lucide.Pause else Lucide.Play,
                                contentDescription = if (isPreviewingPresetAudio) "Pause audio preview" else "Preview audio",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }

        if (isMuxingPresetAudio) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f))
                    .clickable(enabled = false) {},
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = Color(0xFFFFCC00), strokeWidth = 3.dp)
                    Text(
                        text = "Applying original audio…",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // ── 11. Bottom Controls: Filters, Zoom, Mode Carousel, Shutter ──────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Live Filter Styles & Beauty Pill Tray
            AnimatedVisibility(
                visible = showFilterTray,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Category Selector Tabs [ Beauty ] [ Styles ]
                    Row(
                        modifier = Modifier
                            .editorChromeFadeOnScrub()
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f))
                            .border(0.5.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterCategory.values().forEach { cat ->
                            val isCatActive = selectedCategory == cat
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (isCatActive) Color(0xFFFFCC00) else Color.Transparent)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedCategory = cat
                                    }
                                    .padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (cat == FilterCategory.BEAUTY) {
                                    CameraBeautySparkleIcon(
                                        tint = if (isCatActive) Color.Black else Color.White,
                                        size = 13.dp
                                    )
                                } else {
                                    CameraFilterIcon(
                                        tint = if (isCatActive) Color.Black else Color.White,
                                        size = 13.dp
                                    )
                                }
                                Text(
                                    text = cat.title,
                                    color = if (isCatActive) Color.Black else Color.White,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isCatActive) FontWeight.Bold else FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // Beauty / Filter Intensity Slider (Visible when any non-standard filter is active)
                    if (selectedFilter != ProCameraFilter.STANDARD) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .focusSliderContainer(
                                    sliderId = "CameraFilterIntensity",
                                    isDark = true,
                                    cornerRadius = 14.dp,
                                    horizontalPadding = 10.dp,
                                    verticalPadding = 4.dp
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (selectedFilter.category == FilterCategory.BEAUTY) "Smooth" else "Strength",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            AppleSlider(
                                value = filterIntensity,
                                sliderId = "CameraFilterIntensity",
                                onValueChange = { newIntensity ->
                                    filterIntensity = newIntensity
                                },
                                valueRange = 0.2f..1.0f,
                                gradientColors = listOf(Color(0xFFFFCC00), Color(0xFFFF9500)),
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${(filterIntensity * 100).roundToInt()}%",
                                color = Color(0xFFFFCC00),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.width(36.dp),
                                textAlign = TextAlign.End
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                    }

                    // Filter Chips Row
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .editorChromeFadeOnScrub(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                        val currentCategoryFilters = ProCameraFilter.values().filter { it.category == selectedCategory }
                        items(currentCategoryFilters) { filter ->
                            val isSelected = selectedFilter == filter
                            val filterMatrix = remember(filter, filterIntensity) {
                                filter.getInterpolatedMatrix(filterIntensity)
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedFilter = filter
                                    }
                                    .padding(horizontal = 3.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(
                                            width = if (isSelected) 2.dp else 0.5.dp,
                                            color = if (isSelected) Color(0xFFFFCC00) else Color.White.copy(alpha = 0.35f),
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .background(Color.Black.copy(alpha = 0.65f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (recentMediaUri != null) {
                                        AsyncImage(
                                            model = recentMediaUri,
                                            contentDescription = filter.displayName,
                                            contentScale = ContentScale.Crop,
                                            colorFilter = filterMatrix?.let { ColorFilter.colorMatrix(it) },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else if (filter != ProCameraFilter.STANDARD) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(filter.swatchColor)
                                        )
                                    } else {
                                        PhosphorPhotoPlaceholder(tint = Color.White, size = 18.dp)
                                    }

                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color(0xFFFFCC00).copy(alpha = 0.2f))
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = filter.displayName,
                                    color = if (isSelected) Color(0xFFFFCC00) else Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Interactive Animated Zoom Circle Slider (.5, 1x, 2, 3, 5) with radial arc dial
            AnimatedZoomCircleSlider(
                currentZoom = currentZoomRatio,
                minZoom = minZoom,
                maxZoom = maxZoom,
                onZoomChanged = { targetZoom ->
                    cameraControl?.setZoomRatio(targetZoom)
                },
                modifier = Modifier
                    .editorChromeFadeOnScrub()
                    .padding(horizontal = 16.dp)
            )

            Spacer(Modifier.height(10.dp))

            // Pro Camera Mode Carousel Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .editorChromeFadeOnScrub()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val visibleModes = if (lockToVideoMode) listOf(IosCameraMode.VIDEO) else IosCameraMode.values().toList()
                visibleModes.forEach { mode ->
                    val isSelected = selectedMode == mode
                    Text(
                        text = if (lockToVideoMode && presetAudioUri != null) "REMIX · VIDEO" else mode.title,
                        color = if (isSelected) Color(0xFFFFCC00) else Color.White.copy(alpha = 0.65f),
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        letterSpacing = 0.8.sp,
                        modifier = Modifier
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (!isRecordingVideo && !lockToVideoMode) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedMode = mode
                                    if (mode == IosCameraMode.SQUARE) {
                                        aspectRatio = ProAspectRatio.RATIO_1_1
                                    }
                                }
                            }
                            .padding(vertical = 4.dp, horizontal = 6.dp)
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            // Shutter Row: Gallery Thumb | Concentric Shutter Ring | Camera Flip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .editorChromeFadeOnScrub()
                    .padding(horizontal = 34.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Bottom-Left: Recent Device Photo Thumbnail (opens Inbuilt Gallery Picker)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, Color.White.copy(alpha = 0.75f), CircleShape)
                        .background(Color.DarkGray)
                        .clickable {
                            if (!isRecordingVideo) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                isGalleryPickerOpen = true
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (recentMediaUri != null) {
                        AsyncImage(
                            model = recentMediaUri,
                            contentDescription = "Recent Photo",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        PhosphorPhotoPlaceholder(tint = Color.White, size = 20.dp)
                    }
                }

                // Center: Apple Concentric Shutter Button with QuickTake & Video Recording
                val shutterInteractionSource = remember { MutableInteractionSource() }
                val isShutterPressed by shutterInteractionSource.collectIsPressedAsState()
                val shutterInnerScale by animateFloatAsState(
                    targetValue = if (isShutterPressed || isRecordingVideo) 0.82f else 1f,
                    animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
                    label = "shutterScale"
                )

                // Shutter actions (Photo capture, Video start/stop, QuickTake hold + release)
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .border(4.5.dp, Color.White, CircleShape)
                        .padding(4.5.dp)
                        .pointerInput(selectedMode, isRecordingVideo) {
                            detectTapGestures(
                                onPress = {
                                    tryAwaitRelease()
                                    if (isQuickTake && isRecordingVideo) {
                                        stopVideoRecording()
                                    }
                                },
                                onTap = {
                                    if (isCountdownRunning) return@detectTapGestures
                                    if (selectedMode == IosCameraMode.VIDEO) {
                                        if (isRecordingVideo) {
                                            stopVideoRecording()
                                        } else if (timerSeconds > 0) {
                                            coroutineScope.launch {
                                                isCountdownRunning = true
                                                countdownValue = timerSeconds
                                                while (countdownValue > 0 && isCountdownRunning) {
                                                    SoundManager.playReaction()
                                                    delay(1000)
                                                    countdownValue--
                                                }
                                                isCountdownRunning = false
                                                startVideoRecording(videoCapture)
                                            }
                                        } else {
                                            startVideoRecording(videoCapture)
                                        }
                                    } else {
                                        // Still Photo Capture (keep raw file untouched until Review Save/Send)
                                        coroutineScope.launch {
                                            if (timerSeconds > 0) {
                                                countdownValue = timerSeconds
                                                while (countdownValue > 0) {
                                                    SoundManager.playReaction()
                                                    delay(1000)
                                                    countdownValue--
                                                }
                                            }

                                            // Trigger screen flash if front camera
                                            if (cameraSelector == CameraSelector.DEFAULT_FRONT_CAMERA) {
                                                isFrontScreenFlashActive = true
                                            }
                                            isCapturingPhotoAnimation = true
                                            SoundManager.playReaction()
                                            delay(120)
                                            isCapturingPhotoAnimation = false
                                            isFrontScreenFlashActive = false

                                            val photoFile = File(context.cacheDir, "camera_capture_${System.currentTimeMillis()}.jpg")
                                            val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

                                            imageCapture?.takePicture(
                                                outputOptions,
                                                ContextCompat.getMainExecutor(context),
                                                object : ImageCapture.OnImageSavedCallback {
                                                    override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                                        normalizeCapturedExifOrientation(photoFile)
                                                        capturedPhotoUri = Uri.fromFile(photoFile)
                                                        capturedPhotoFile = photoFile
                                                        isReviewing = true
                                                    }

                                                    override fun onError(exc: ImageCaptureException) {
                                                        exc.printStackTrace()
                                                        Toast.makeText(context, "Capture error: ${exc.message}", Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            )
                                        }
                                    }
                                },
                                onLongPress = {
                                    // QuickTake: Hold shutter in PHOTO mode to record video, release stops automatically
                                    if (selectedMode != IosCameraMode.VIDEO && !isRecordingVideo) {
                                        isQuickTake = true
                                        startVideoRecording(videoCapture)
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val innerColor = if (selectedMode == IosCameraMode.VIDEO || isRecordingVideo) Color(0xFFFF3B30) else Color.White
                    val innerShape = if (isRecordingVideo) RoundedCornerShape(10.dp) else CircleShape

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .scale(shutterInnerScale)
                            .clip(innerShape)
                            .background(innerColor)
                    )
                }

                // Bottom-Right: Camera Flip (Front/Back) with 3D Rotation Animation
                var flipRotation by remember { mutableFloatStateOf(0f) }
                val animatedRotation by animateFloatAsState(
                    targetValue = flipRotation,
                    animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
                    label = "flipCameraRotation"
                )

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f))
                        .clickable {
                            if (!isRecordingVideo) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                flipRotation += 180f
                                cameraSelector = if (cameraSelector == CameraSelector.DEFAULT_BACK_CAMERA) {
                                    CameraSelector.DEFAULT_FRONT_CAMERA
                                } else {
                                    CameraSelector.DEFAULT_BACK_CAMERA
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    PhosphorCameraSwitchIcon(
                        tint = Color.White,
                        size = 24.dp,
                        modifier = Modifier.rotate(animatedRotation)
                    )
                }
            }
        }
    }
}


/**
 * Interactive Animated Zoom Circle Slider for Pro Camera.
 * 
 * Features:
 * 1. Compact Multi-Lens Capsule (.5, 1x, 2, 3, 5) with animated indicator.
 * 2. Circular Radial Arc Dial: Expands smoothly on drag, viewfinder pinch, or long-press.
 * 3. Dynamic radial arc tick ruler with major stops and minor tenths ticks.
 * 4. Center floating loupe badge with glowing yellow accent (#FFCC00) showing real-time zoom readout (e.g. 1.0x, 2.4x).
 * 5. Logarithmic gesture mapping for smooth natural zoom response across wide and telephoto ranges.
 * 6. Tactile haptic feedback on increments.
 * 7. Inactivity timer auto-collapses dial back to compact capsule after 2.5s.
 */
@Composable
fun AnimatedZoomCircleSlider(
    currentZoom: Float,
    minZoom: Float,
    maxZoom: Float,
    onZoomChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var isExpanded by remember { mutableStateOf(false) }
    var lastInteractionTime by remember { mutableLongStateOf(0L) }
    var prevZoomForPinch by remember { mutableFloatStateOf(currentZoom) }

    // Auto-expand dial when zoom changes via viewfinder pinch gesture
    LaunchedEffect(currentZoom) {
        if (kotlin.math.abs(currentZoom - prevZoomForPinch) > 0.08f) {
            isExpanded = true
            lastInteractionTime = System.currentTimeMillis()
        }
        prevZoomForPinch = currentZoom
    }

    // Auto-collapse back to compact capsule after 2.5 seconds of inactivity
    LaunchedEffect(isExpanded, lastInteractionTime) {
        if (isExpanded) {
            delay(2500)
            isExpanded = false
        }
    }

    // Filter available stops based on device camera hardware bounds
    val standardStops = remember(minZoom, maxZoom) {
        val stops = mutableListOf<Float>()
        if (minZoom <= 0.65f) stops.add(0.5f)
        stops.add(1f)
        if (maxZoom >= 1.8f) stops.add(2f)
        if (maxZoom >= 2.8f) stops.add(3f)
        if (maxZoom >= 4.5f) stops.add(5f)
        stops
    }

    // Tick markers generation for smooth radial dial
    val tickValues = remember(minZoom, maxZoom) {
        val list = mutableListOf<Float>()
        var z = if (minZoom < 0.9f) 0.5f else 1.0f
        while (z <= maxZoom + 0.05f) {
            list.add((z * 10f).roundToInt() / 10f)
            z += if (z < 2f) 0.1f else if (z < 5f) 0.2f else 0.5f
        }
        list
    }

    val textMeasurer = rememberTextMeasurer()

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AnimatedContent(
            targetState = isExpanded,
            transitionSpec = {
                fadeIn(animationSpec = tween(220)) + expandVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) togetherWith
                fadeOut(animationSpec = tween(180)) + shrinkVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
            },
            label = "zoomSliderTransition"
        ) { expanded ->
            if (expanded) {
                // ── EXPANDED RADIAL CIRCLE ARC SLIDER ──────────────────────────────
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.Black.copy(alpha = 0.68f))
                        .border(0.5.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(24.dp))
                        .pointerInput(minZoom, maxZoom, currentZoom) {
                            detectDragGestures(
                                onDragStart = {
                                    lastInteractionTime = System.currentTimeMillis()
                                },
                                onDragEnd = {
                                    lastInteractionTime = System.currentTimeMillis()
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    lastInteractionTime = System.currentTimeMillis()
                                    // Logarithmic sensitivity
                                    val sensitivity = 360f
                                    val currentLog = ln(currentZoom.coerceIn(minZoom, maxZoom))
                                    val logDelta = -dragAmount.x / sensitivity
                                    val newZoom = exp(currentLog + logDelta).coerceIn(minZoom, maxZoom)

                                    val oldStep = (currentZoom * 10f).roundToInt()
                                    val newStep = (newZoom * 10f).roundToInt()
                                    if (oldStep != newStep) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onZoomChanged(newZoom)
                                }
                            )
                        }
                        .padding(top = 10.dp, bottom = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Curved Arc Canvas
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            val centerX = w / 2f
                            val arcRadius = 180.dp.toPx()
                            val centerY = h + arcRadius - 42.dp.toPx()

                            // Base arc track
                            val arcBounds = Size(arcRadius * 2f, arcRadius * 2f)
                            val arcTopLeft = Offset(centerX - arcRadius, centerY - arcRadius)
                            drawArc(
                                color = Color.White.copy(alpha = 0.15f),
                                startAngle = 245f,
                                sweepAngle = 50f,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcBounds,
                                style = Stroke(width = 1.dp.toPx())
                            )

                            val currentLog = ln(currentZoom.coerceIn(minZoom, maxZoom))
                            val angularSensitivity = 0.40f // radians per natural log unit

                            // Draw dynamic ticks along the arc
                            for (tick in tickValues) {
                                val tickLog = ln(tick)
                                val theta = (tickLog - currentLog) * angularSensitivity

                                // Render within visible arc angle bounds (+/- 0.42 rad)
                                if (kotlin.math.abs(theta) < 0.42f) {
                                    val isMajor = tick in listOf(0.5f, 1f, 2f, 3f, 4f, 5f, 8f, 10f)
                                    val tickLen = if (isMajor) 15.dp.toPx() else 8.dp.toPx()
                                    val strokeW = if (isMajor) 2.dp.toPx() else 1.dp.toPx()
                                    val color = if (isMajor) Color.White.copy(alpha = 0.95f) else Color.White.copy(alpha = 0.42f)

                                    // Position along circle
                                    val sinT = sin(theta)
                                    val cosT = cos(theta)
                                    val xStart = centerX + arcRadius * sinT
                                    val yStart = centerY - arcRadius * cosT
                                    val xEnd = centerX + (arcRadius - tickLen) * sinT
                                    val yEnd = centerY - (arcRadius - tickLen) * cosT

                                    drawLine(
                                        color = color,
                                        start = Offset(xStart, yStart),
                                        end = Offset(xEnd, yEnd),
                                        strokeWidth = strokeW,
                                        cap = StrokeCap.Round
                                    )

                                    // Label major ticks
                                    if (isMajor && kotlin.math.abs(theta) < 0.36f) {
                                        val labelText = if (tick < 1f) ".5" else if (tick == 1f) "1x" else "${tick.toInt()}"
                                        val textResult = textMeasurer.measure(
                                            text = labelText,
                                            style = TextStyle(
                                                color = Color.White.copy(alpha = 0.85f),
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        val labelRadius = arcRadius - tickLen - 12.dp.toPx()
                                        val labelX = centerX + labelRadius * sinT - (textResult.size.width / 2f)
                                        val labelY = centerY - labelRadius * cosT - (textResult.size.height / 2f)
                                        drawText(
                                            textLayoutResult = textResult,
                                            topLeft = Offset(labelX, labelY)
                                        )
                                    }
                                }
                            }

                            // Center Reticle Needle (Amber Gold)
                            val needleLen = 22.dp.toPx()
                            drawLine(
                                color = Color(0xFFFFCC00),
                                start = Offset(centerX, centerY - arcRadius + 4.dp.toPx()),
                                end = Offset(centerX, centerY - arcRadius - needleLen),
                                strokeWidth = 2.5.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            drawCircle(
                                color = Color(0xFFFFCC00),
                                radius = 2.5.dp.toPx(),
                                center = Offset(centerX, centerY - arcRadius + 4.dp.toPx())
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    // Center Animated Glowing Loupe Badge (Click to collapse)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.85f))
                                .border(1.5.dp, Color(0xFFFFCC00), CircleShape)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    isExpanded = false
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.1fx", currentZoom),
                                color = Color(0xFFFFCC00),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // Lens Stops Quick Selector Row
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        standardStops.forEach { stop ->
                            val isSelected = kotlin.math.abs(currentZoom - stop) < 0.2f
                            val label = if (stop < 1f) ".5" else if (stop == 1f) "1x" else "${stop.toInt()}"
                            Surface(
                                shape = CircleShape,
                                color = if (isSelected) Color(0xFFFFCC00) else Color.White.copy(alpha = 0.15f),
                                modifier = Modifier
                                    .size(30.dp)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        lastInteractionTime = System.currentTimeMillis()
                                        onZoomChanged(stop.coerceIn(minZoom, maxZoom))
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        color = if (isSelected) Color.Black else Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // ── COMPACT LENS CAPSULE (DEFAULT) ─────────────────────────────────
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .border(0.5.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                        .pointerInput(minZoom, maxZoom, currentZoom) {
                            detectDragGestures(
                                onDragStart = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    isExpanded = true
                                    lastInteractionTime = System.currentTimeMillis()
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    lastInteractionTime = System.currentTimeMillis()
                                    val sensitivity = 360f
                                    val currentLog = ln(currentZoom.coerceIn(minZoom, maxZoom))
                                    val logDelta = -dragAmount.x / sensitivity
                                    val newZoom = exp(currentLog + logDelta).coerceIn(minZoom, maxZoom)
                                    onZoomChanged(newZoom)
                                }
                            )
                        }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    standardStops.forEach { stop ->
                        val isSelected = kotlin.math.abs(currentZoom - stop) < 0.35f
                        val label = if (isSelected && kotlin.math.abs(currentZoom - stop) > 0.15f) {
                            String.format(Locale.US, "%.1f", currentZoom)
                        } else {
                            if (stop < 1f) ".5" else if (stop == 1f) "1x" else "${stop.toInt()}"
                        }

                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) Color(0xFFFFCC00) else Color.Transparent)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (isSelected) {
                                        // Tap on current active lens stop expands the full circular radial dial
                                        isExpanded = true
                                        lastInteractionTime = System.currentTimeMillis()
                                    } else {
                                        onZoomChanged(stop.coerceIn(minZoom, maxZoom))
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (isSelected) Color.Black else Color.White,
                                fontSize = if (label.length > 2) 10.sp else 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Applies physical EXIF orientation transform directly to [photoFile] pixel data so crop & preview
 * match true upright sensor orientation on every device.
 */
private fun normalizeCapturedExifOrientation(photoFile: File) {
    try {
        val exif = ExifInterface(photoFile.absolutePath)
        val orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        if (orientation == ExifInterface.ORIENTATION_NORMAL || orientation == ExifInterface.ORIENTATION_UNDEFINED) {
            return
        }
        val bitmap = BitmapFactory.decodeFile(photoFile.absolutePath) ?: return
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.preScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.preScale(-1f, 1f)
            }
        }
        val oriented = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (oriented != bitmap) {
            bitmap.recycle()
        }
        FileOutputStream(photoFile).use { out ->
            oriented.compress(Bitmap.CompressFormat.JPEG, 96, out)
        }
        oriented.recycle()
    } catch (e: Exception) {
        Log.w("IosCamera", "Failed EXIF orientation normalize", e)
    }
}

/**
 * Applies aspect ratio crop and final color grading filter non-destructively from [sourceFile] to [targetFile].
 */
private fun applyPostCaptureFiltersAndAspect(
    sourceFile: File,
    targetFile: File = sourceFile,
    aspectRatio: ProAspectRatio,
    filter: ProCameraFilter,
    intensity: Float = 0.8f
): File {
    try {
        val originalBitmap = BitmapFactory.decodeFile(sourceFile.absolutePath) ?: return sourceFile

        // 1. Center Aspect Crop (aligned with portrait sensor dimensions)
        val cropRect = IosCameraMath.resolveCenterCropRect(
            sourceWidth = originalBitmap.width,
            sourceHeight = originalBitmap.height,
            targetWidthRatio = aspectRatio.ratioNumerator,
            targetHeightRatio = aspectRatio.ratioDenominator
        )
        val croppedBitmap = if (cropRect.width != originalBitmap.width || cropRect.height != originalBitmap.height) {
            Bitmap.createBitmap(originalBitmap, cropRect.left, cropRect.top, cropRect.width, cropRect.height).also {
                if (it != originalBitmap) originalBitmap.recycle()
            }
        } else {
            originalBitmap
        }

        // 2. Beauty Glow / Skin Smoothing Diffusion Pass
        val glowStrength = filter.beautyGlowStrength * intensity.coerceIn(0f, 1f)
        val glowBitmap = if (glowStrength > 0.02f) {
            applyBeautyGlowDiffusion(croppedBitmap, glowStrength).also {
                if (it != croppedBitmap) croppedBitmap.recycle()
            }
        } else {
            croppedBitmap
        }

        // 3. Color Grading Filter Application with User Intensity
        val finalMatrix = filter.getInterpolatedMatrix(intensity)
        val finalBitmap = if (finalMatrix != null) {
            val result = Bitmap.createBitmap(glowBitmap.width, glowBitmap.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(result)
            val paint = Paint()
            val androidMatrix = android.graphics.ColorMatrix(finalMatrix.values)
            paint.colorFilter = ColorMatrixColorFilter(androidMatrix)
            canvas.drawBitmap(glowBitmap, 0f, 0f, paint)
            glowBitmap.recycle()
            result
        } else {
            glowBitmap
        }

        FileOutputStream(targetFile).use { out ->
            finalBitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
        }
        finalBitmap.recycle()
        return targetFile
    } catch (e: Exception) {
        Log.w("IosCamera", "Failed post capture processing", e)
        return sourceFile
    }
}

/**
 * Optical Bilinear Diffusion pass for natural, airbrushed skin smoothing.
 * Softens harsh pores and blemishes while preserving sharp eye/hair details.
 */
private fun applyBeautyGlowDiffusion(source: Bitmap, strength: Float): Bitmap {
    return try {
        val width = source.width
        val height = source.height
        val smallW = (width / 4).coerceAtLeast(64)
        val smallH = (height / 4).coerceAtLeast(64)
        val downsampled = Bitmap.createScaledBitmap(source, smallW, smallH, true)
        val blurred = Bitmap.createScaledBitmap(downsampled, width, height, true)
        downsampled.recycle()

        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawBitmap(source, 0f, 0f, null)

        val paint = Paint().apply {
            alpha = (strength * 255f).roundToInt().coerceIn(0, 255)
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
        }
        canvas.drawBitmap(blurred, 0f, 0f, paint)
        blurred.recycle()
        output
    } catch (e: Exception) {
        source
    }
}

/**
 * Apple iOS Camera Review Screen for captured photo or video.
 * Displays interactive media playback, filter selector, device gallery save, and direct send.
 */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
fun IosCameraReviewScreen(
    photoUri: Uri?,
    videoUri: Uri?,
    captionText: String,
    showViewOnceToggle: Boolean = false,
    isViewOnce: Boolean = false,
    onToggleViewOnce: (() -> Unit)? = null,
    activeFilter: ProCameraFilter,
    filterIntensity: Float = 0.85f,
    aspectRatio: ProAspectRatio = ProAspectRatio.RATIO_4_3,
    onFilterChange: (ProCameraFilter) -> Unit,
    onCaptionChange: (String) -> Unit,
    onRetake: () -> Unit,
    onSend: (Uri?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val reviewScope = rememberCoroutineScope()
    var isProcessingOutput by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Media Preview: Photo or Aspect-Preserving ExoPlayer Video
        if (videoUri != null) {
            var isMuted by remember(videoUri) { mutableStateOf(false) }
            var isVideoPaused by remember(videoUri) { mutableStateOf(false) }
            val reviewPlayer = remember(videoUri, context) {
                androidx.media3.exoplayer.ExoPlayer.Builder(context).build().apply {
                    setMediaItem(androidx.media3.common.MediaItem.fromUri(videoUri))
                    repeatMode = androidx.media3.common.Player.REPEAT_MODE_ONE
                    playWhenReady = true
                    prepare()
                    play()
                }
            }
            DisposableEffect(reviewPlayer) {
                onDispose {
                    runCatching {
                        reviewPlayer.stop()
                        reviewPlayer.release()
                    }
                }
            }
            LaunchedEffect(isMuted) {
                reviewPlayer.volume = if (isMuted) 0f else 1f
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable {
                        if (reviewPlayer.isPlaying) {
                            reviewPlayer.pause()
                            isVideoPaused = true
                        } else {
                            reviewPlayer.play()
                            isVideoPaused = false
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                AndroidView(
                    factory = { ctx ->
                        androidx.media3.ui.AspectRatioFrameLayout(ctx).apply {
                            resizeMode = androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT
                            val tv = android.view.TextureView(ctx)
                            addView(
                                tv,
                                ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            )
                            tag = tv
                        }
                    },
                    update = { frame ->
                        val tv = frame.tag as? android.view.TextureView
                        val vs = reviewPlayer.videoSize
                        if (vs.width > 0 && vs.height > 0) {
                            frame.setAspectRatio(vs.width.toFloat() / vs.height.toFloat())
                        }
                        if (tv != null) {
                            reviewPlayer.setVideoTextureView(tv)
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                if (isVideoPaused) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.58f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Lucide.Play,
                            contentDescription = "Play Video",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                // Floating Mute/Unmute button
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 60.dp, end = 16.dp)
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .clickable { isMuted = !isMuted },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isMuted) Lucide.VolumeX else Lucide.Volume2,
                        contentDescription = if (isMuted) "Unmute" else "Mute",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        } else if (photoUri != null) {
            val reviewMatrix = remember(activeFilter, filterIntensity) {
                activeFilter.getInterpolatedMatrix(filterIntensity)
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 140.dp),
                contentAlignment = Alignment.Center
            ) {
                val frameModifier = when (aspectRatio) {
                    ProAspectRatio.RATIO_1_1 -> Modifier.fillMaxWidth().aspectRatio(1f)
                    ProAspectRatio.RATIO_4_3 -> Modifier.fillMaxWidth().aspectRatio(3f / 4f)
                    ProAspectRatio.RATIO_16_9 -> Modifier.fillMaxSize()
                }
                AsyncImage(
                    model = photoUri,
                    contentDescription = "Captured Photo",
                    colorFilter = reviewMatrix?.let { ColorFilter.colorMatrix(it) },
                    modifier = frameModifier.clip(RoundedCornerShape(4.dp)),
                    contentScale = ContentScale.Crop
                )
            }
        }

        // Top Navigation: Retake Button + Save to Device Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Retake
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable(enabled = !isProcessingOutput) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onRetake()
                    }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Retake",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Save to Device Gallery Action
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable(enabled = !isProcessingOutput) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        reviewScope.launch {
                            isProcessingOutput = true
                            val savedMsg = withContext(Dispatchers.IO) {
                                try {
                                    if (photoUri != null) {
                                        val srcFile = File(photoUri.path ?: "")
                                        if (srcFile.exists()) {
                                            val exportFile = File(context.cacheDir, "camera_save_${System.currentTimeMillis()}.jpg")
                                            applyPostCaptureFiltersAndAspect(
                                                sourceFile = srcFile,
                                                targetFile = exportFile,
                                                aspectRatio = aspectRatio,
                                                filter = activeFilter,
                                                intensity = filterIntensity
                                            )
                                            val values = ContentValues().apply {
                                                put(MediaStore.Images.Media.DISPLAY_NAME, "Chroma_${System.currentTimeMillis()}.jpg")
                                                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                                                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/ChromaStudio")
                                            }
                                            context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)?.let { uri ->
                                                context.contentResolver.openOutputStream(uri)?.use { out ->
                                                    exportFile.inputStream().use { input -> input.copyTo(out) }
                                                }
                                            }
                                            runCatching { exportFile.delete() }
                                            "Saved to device gallery!"
                                        } else null
                                    } else if (videoUri != null) {
                                        val file = File(videoUri.path ?: "")
                                        if (file.exists()) {
                                            val values = ContentValues().apply {
                                                put(MediaStore.Video.Media.DISPLAY_NAME, "Chroma_${System.currentTimeMillis()}.mp4")
                                                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                                                put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/ChromaStudio")
                                            }
                                            context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)?.let { uri ->
                                                context.contentResolver.openOutputStream(uri)?.use { out ->
                                                    file.inputStream().use { input -> input.copyTo(out) }
                                                }
                                            }
                                            "Video saved to gallery!"
                                        } else null
                                    } else null
                                } catch (_: Exception) {
                                    "Saved to cache"
                                }
                            }
                            isProcessingOutput = false
                            if (!savedMsg.isNullOrBlank()) {
                                Toast.makeText(context, savedMsg, Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CameraSaveIcon(tint = Color.White, size = 16.dp)
                    Text(text = "Save", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Bottom Action Bar: Filter Preview Carousel + Caption Field + Blue Send Button
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            val currentMediaUri = photoUri ?: videoUri
            if (currentMediaUri != null) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp)
                ) {
                    items(ProCameraFilter.values()) { filter ->
                        val isSelected = activeFilter == filter
                        val fMatrix = remember(filter, filterIntensity) {
                            filter.getInterpolatedMatrix(filterIntensity)
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onFilterChange(filter)
                                }
                                .padding(horizontal = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(
                                        width = if (isSelected) 2.dp else 0.5.dp,
                                        color = if (isSelected) Color(0xFFFFCC00) else Color.White.copy(alpha = 0.35f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .background(Color.Black.copy(alpha = 0.65f)),
                                contentAlignment = Alignment.Center
                            ) {
                                AsyncImage(
                                    model = currentMediaUri,
                                    contentDescription = filter.displayName,
                                    contentScale = ContentScale.Crop,
                                    colorFilter = fMatrix?.let { ColorFilter.colorMatrix(it) },
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color(0xFFFFCC00).copy(alpha = 0.2f))
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = filter.displayName,
                                color = if (isSelected) Color(0xFFFFCC00) else Color.White,
                                fontSize = 10.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color.Black.copy(alpha = 0.70f))
                    .border(0.5.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(26.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BasicTextField(
                    value = captionText,
                    onValueChange = onCaptionChange,
                    modifier = Modifier.weight(1f),
                    textStyle = TextStyle(fontSize = 14.5.sp, color = Color.White),
                    cursorBrush = SolidColor(Color(0xFF0A84FF)),
                    decorationBox = { innerTextField ->
                        if (captionText.isEmpty()) {
                            Text(
                                text = "Add a caption...",
                                fontSize = 14.5.sp,
                                color = Color.White.copy(alpha = 0.6f)
                            )
                        }
                        innerTextField()
                    }
                )

                if (showViewOnceToggle && onToggleViewOnce != null) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (isViewOnce) Color(0xFF0A84FF) else Color.White.copy(alpha = 0.12f))
                            .border(
                                width = 1.25.dp,
                                color = if (isViewOnce) Color(0xFF0A84FF) else Color.White.copy(alpha = 0.5f),
                                shape = CircleShape
                            )
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleViewOnce()
                            }
                            .padding(horizontal = if (isViewOnce) 10.dp else 0.dp)
                            .height(28.dp)
                            .widthIn(min = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "1",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            if (isViewOnce) {
                                Text(
                                    text = "View once",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                // Send Button (bakes final filter + aspect crop once without double-filtering)
                if (isProcessingOutput) {
                    CircularProgressIndicator(
                        color = Color(0xFF0A84FF),
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(24.dp).padding(2.dp)
                    )
                } else {
                    PhosphorSendArrowIcon(
                        tint = Color(0xFF0A84FF),
                        size = 28.dp,
                        modifier = Modifier
                            .clickable {
                                SoundManager.playSend()
                                if (videoUri != null) {
                                    onSend(videoUri)
                                } else if (photoUri != null) {
                                    reviewScope.launch {
                                        isProcessingOutput = true
                                        val finalUri = withContext(Dispatchers.IO) {
                                            val src = File(photoUri.path ?: "")
                                            if (!src.exists()) return@withContext photoUri
                                            val outFile = File(context.cacheDir, "camera_final_${System.currentTimeMillis()}.jpg")
                                            val produced = applyPostCaptureFiltersAndAspect(
                                                sourceFile = src,
                                                targetFile = outFile,
                                                aspectRatio = aspectRatio,
                                                filter = activeFilter,
                                                intensity = filterIntensity
                                            )
                                            Uri.fromFile(produced)
                                        }
                                        isProcessingOutput = false
                                        onSend(finalUri)
                                    }
                                }
                            }
                            .padding(4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PhosphorPhotoPlaceholder(tint: Color, size: androidx.compose.ui.unit.Dp) {
    Canvas(modifier = Modifier.size(size)) {
        drawCircle(color = tint.copy(alpha = 0.5f), radius = size.toPx() / 2.5f)
    }
}

@Composable
private fun PhosphorCameraSwitchIcon(tint: Color, size: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val stroke = Stroke(width = 2.dp.toPx())
        val radius = size.toPx() * 0.38f
        val centerPt = Offset(size.toPx() / 2, size.toPx() / 2)
        drawArc(
            color = tint,
            startAngle = 45f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = Offset(centerPt.x - radius, centerPt.y - radius),
            size = Size(radius * 2, radius * 2),
            style = stroke
        )
        drawArc(
            color = tint,
            startAngle = 225f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = Offset(centerPt.x - radius, centerPt.y - radius),
            size = Size(radius * 2, radius * 2),
            style = stroke
        )
    }
}

@Composable
private fun PhosphorCloseX(tint: Color, size: androidx.compose.ui.unit.Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val s = size.toPx()
        val pad = s * 0.25f
        val stroke = Stroke(width = 2.dp.toPx())
        drawLine(tint, Offset(pad, pad), Offset(s - pad, s - pad), strokeWidth = stroke.width)
        drawLine(tint, Offset(s - pad, pad), Offset(pad, s - pad), strokeWidth = stroke.width)
    }
}
