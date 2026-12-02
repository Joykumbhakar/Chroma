package com.chroma.studio.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import coil.compose.AsyncImage
import com.chroma.studio.chat.sound.SoundManager
import com.chroma.studio.data.DiscoverRepository
import com.chroma.studio.model.UserProfile
import com.chroma.studio.ui.components.AppleProfileCardSheet
import com.chroma.studio.ui.components.ToastManager
import com.chroma.studio.ui.components.VerifiedBadge
import com.chroma.studio.ui.components.getAvatarPresetDrawableRes
import com.chroma.studio.ui.theme.LocalOscellionColors
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.AtSign
import com.composables.icons.lucide.Camera
import com.composables.icons.lucide.Image as LucideImageIcon
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.MessageCircle
import com.composables.icons.lucide.QrCode
import com.composables.icons.lucide.RefreshCw
import com.composables.icons.lucide.ScanLine
import com.composables.icons.lucide.Shield
import com.composables.icons.lucide.UserCheck
import com.composables.icons.lucide.UserPlus
import com.composables.icons.lucide.Zap
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.EnumMap
import java.util.concurrent.Executors

enum class QrProfileLookupKind {
    HANDLE,
    UID,
    EITHER
}

data class QrProfileLookupTarget(
    val kind: QrProfileLookupKind,
    val value: String
)

private val VALID_TOKEN_REGEX = Regex("^[A-Za-z0-9._-]{2,64}$")

/**
 * Parses an Oscellion Profile QR payload, deep link, `@username`, or UID token.
 * Rejects unrelated URLs or invalid strings so external QR codes do not misroute.
 */
fun parseOscellionQrProfilePayload(raw: String): QrProfileLookupTarget? {
    val trimmed = raw.trim()
    if (trimmed.isBlank() || '\n' in trimmed || '\r' in trimmed) return null

    if (trimmed.startsWith("deeplink_user:", ignoreCase = true)) {
        val candidate = trimmed.substringAfter(':').trim().removePrefix("@")
        return if (VALID_TOKEN_REGEX.matches(candidate)) {
            QrProfileLookupTarget(QrProfileLookupKind.EITHER, candidate)
        } else {
            null
        }
    }

    if (trimmed.startsWith("@")) {
        val handle = trimmed.removePrefix("@").trim()
        return if (VALID_TOKEN_REGEX.matches(handle)) {
            QrProfileLookupTarget(QrProfileLookupKind.HANDLE, handle.lowercase())
        } else {
            null
        }
    }

    if (trimmed.contains("://")) {
        val parsed = runCatching { java.net.URI(trimmed) }.getOrNull() ?: return null
        val scheme = parsed.scheme?.lowercase().orEmpty()
        val host = parsed.host?.lowercase().orEmpty()
        val segments = parsed.path
            ?.split('/')
            ?.filter { it.isNotBlank() }
            .orEmpty()

        if (scheme == "http" || scheme == "https") {
            val isOscellionHost = host == "oscellion.vercel.app" ||
                host == "www.oscellion.vercel.app" ||
                host == "oscellion.app" ||
                host == "www.oscellion.app"
            if (!isOscellionHost) return null
            return parseUriSegmentsForProfile(segments)
        }

        if (scheme == "oscellion" || scheme == "chromastudio") {
            return when (host) {
                "u", "user" -> {
                    val handle = segments.firstOrNull()?.removePrefix("@")?.trim().orEmpty()
                    if (VALID_TOKEN_REGEX.matches(handle)) {
                        QrProfileLookupTarget(QrProfileLookupKind.HANDLE, handle.lowercase())
                    } else null
                }
                "profile" -> {
                    val uid = segments.firstOrNull()?.trim().orEmpty()
                    if (VALID_TOKEN_REGEX.matches(uid)) {
                        QrProfileLookupTarget(QrProfileLookupKind.UID, uid)
                    } else null
                }
                else -> parseUriSegmentsForProfile(segments)
            }
        }
        return null
    }

    if (VALID_TOKEN_REGEX.matches(trimmed)) {
        return QrProfileLookupTarget(QrProfileLookupKind.EITHER, trimmed)
    }
    return null
}

private fun parseUriSegmentsForProfile(segments: List<String>): QrProfileLookupTarget? {
    if (segments.size < 2) {
        val single = segments.firstOrNull()?.removePrefix("@")?.trim().orEmpty()
        return if (VALID_TOKEN_REGEX.matches(single)) {
            QrProfileLookupTarget(QrProfileLookupKind.HANDLE, single.lowercase())
        } else null
    }
    val prefix = segments[0].lowercase()
    val target = segments[1].removePrefix("@").trim()
    if (!VALID_TOKEN_REGEX.matches(target)) return null
    return when (prefix) {
        "u", "user" -> QrProfileLookupTarget(QrProfileLookupKind.HANDLE, target.lowercase())
        "profile" -> QrProfileLookupTarget(QrProfileLookupKind.UID, target)
        else -> null
    }
}

private val QR_DECODE_HINTS: Map<DecodeHintType, Any> = EnumMap<DecodeHintType, Any>(DecodeHintType::class.java).apply {
    put(DecodeHintType.POSSIBLE_FORMATS, listOf(BarcodeFormat.QR_CODE))
    put(DecodeHintType.TRY_HARDER, true)
    put(DecodeHintType.CHARACTER_SET, "UTF-8")
}

private fun decodeQrWithReader(source: com.google.zxing.LuminanceSource): String? {
    val reader = QRCodeReader()
    val direct = runCatching {
        reader.decode(BinaryBitmap(HybridBinarizer(source)), QR_DECODE_HINTS)?.text
    }.getOrNull()
    if (!direct.isNullOrBlank()) return direct

    // Also try inverted polarity so dark-card QR codes scan cleanly
    return runCatching {
        reader.reset()
        reader.decode(BinaryBitmap(HybridBinarizer(source.invert())), QR_DECODE_HINTS)?.text
    }.getOrNull()
}

private fun decodeQrFromImageProxy(imageProxy: ImageProxy): String? {
    val plane = imageProxy.planes.firstOrNull() ?: return null
    val width = imageProxy.width
    val height = imageProxy.height
    if (width <= 0 || height <= 0) return null

    val rowStride = plane.rowStride
    val pixelStride = plane.pixelStride
    val buffer = plane.buffer
    buffer.rewind()

    val yBytes = ByteArray(width * height)
    if (pixelStride == 1 && rowStride == width && buffer.remaining() >= yBytes.size) {
        buffer.get(yBytes, 0, yBytes.size)
    } else {
        val rowBuffer = ByteArray(rowStride)
        for (row in 0 until height) {
            val remaining = buffer.remaining()
            if (remaining <= 0) break
            val bytesToRead = minOf(rowStride, remaining)
            buffer.get(rowBuffer, 0, bytesToRead)
            val dstOffset = row * width
            if (pixelStride == 1) {
                System.arraycopy(rowBuffer, 0, yBytes, dstOffset, minOf(width, bytesToRead))
            } else {
                for (col in 0 until width) {
                    val srcIdx = col * pixelStride
                    if (srcIdx < bytesToRead) {
                        yBytes[dstOffset + col] = rowBuffer[srcIdx]
                    }
                }
            }
        }
    }

    val source = PlanarYUVLuminanceSource(yBytes, width, height, 0, 0, width, height, false)
    return decodeQrWithReader(source)
}

private fun decodeQrFromBitmap(bitmap: Bitmap): String? {
    val w = bitmap.width
    val h = bitmap.height
    if (w <= 0 || h <= 0) return null
    val pixels = IntArray(w * h)
    bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
    return decodeQrWithReader(RGBLuminanceSource(w, h, pixels))
}

private suspend fun decodeQrFromUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    try {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
        var sample = 1
        while (maxDim > 0 && maxDim / sample > 1600) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bmp = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return@withContext null
        try {
            decodeQrFromBitmap(bmp)
        } finally {
            bmp.recycle()
        }
    } catch (_: Exception) {
        null
    }
}

private suspend fun resolveUserProfileFromQrTarget(
    target: QrProfileLookupTarget,
    discoverRepo: DiscoverRepository
): UserProfile? = withContext(Dispatchers.IO) {
    when (target.kind) {
        QrProfileLookupKind.UID -> {
            discoverRepo.getUserProfile(target.value)
        }
        QrProfileLookupKind.HANDLE -> {
            val handle = target.value.lowercase()
            val mappedUid = try {
                FirebaseFirestore.getInstance()
                    .collection("usernames")
                    .document(handle)
                    .get()
                    .await()
                    .getString("uid")
            } catch (_: Exception) {
                null
            }
            if (!mappedUid.isNullOrBlank()) {
                discoverRepo.getUserProfile(mappedUid)
            } else {
                discoverRepo.getUserByUsername(handle)
            }
        }
        QrProfileLookupKind.EITHER -> {
            val lower = target.value.lowercase()
            val mappedUid = try {
                FirebaseFirestore.getInstance()
                    .collection("usernames")
                    .document(lower)
                    .get()
                    .await()
                    .getString("uid")
            } catch (_: Exception) {
                null
            }
            if (!mappedUid.isNullOrBlank()) {
                discoverRepo.getUserProfile(mappedUid)
            } else {
                discoverRepo.getUserProfile(target.value)
                    ?: discoverRepo.getUserByUsername(lower)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrProfileScannerScreen(
    onNavigateToProfile: (String) -> Unit,
    onNavigateToChat: ((String) -> Unit)? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val colors = LocalOscellionColors.current

    val discoverRepo = remember { DiscoverRepository() }
    val currentUid = remember { FirebaseAuth.getInstance().currentUser?.uid.orEmpty() }
    var myProfile by remember { mutableStateOf<UserProfile?>(null) }
    LaunchedEffect(currentUid) {
        if (currentUid.isNotBlank()) {
            myProfile = runCatching { discoverRepo.getUserProfile(currentUid) }.getOrNull()
        }
    }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasCameraPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var isTorchOn by remember { mutableStateOf(false) }
    var cameraControlRef by remember { mutableStateOf<Camera?>(null) }

    var isResolvingProfile by remember { mutableStateOf(false) }
    var scannedProfile by remember { mutableStateOf<UserProfile?>(null) }
    var isFollowingScanned by remember { mutableStateOf(false) }
    var hasRequestedFollow by remember { mutableStateOf(false) }
    var isFollowBusy by remember { mutableStateOf(false) }
    var showMyCardSheet by remember { mutableStateOf(false) }
    var showManualDialog by remember { mutableStateOf(false) }
    var manualInput by remember { mutableStateOf("") }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var lastDecodedAtMs by remember { mutableLongStateOf(0L) }
    var lastDecodedRaw by remember { mutableStateOf("") }

    fun handleRawPayload(rawText: String, fromGalleryOrManual: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!fromGalleryOrManual) {
            if (isResolvingProfile || scannedProfile != null) return
            if (rawText == lastDecodedRaw && (now - lastDecodedAtMs) < 2200L) return
        }
        lastDecodedAtMs = now
        lastDecodedRaw = rawText

        val target = parseOscellionQrProfilePayload(rawText)
        if (target == null) {
            statusBanner = "Unrecognized QR code — point at an Oscellion Profile Card"
            return
        }

        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        statusBanner = null
        isResolvingProfile = true
        scope.launch {
            val profile = resolveUserProfileFromQrTarget(target, discoverRepo)
            if (profile == null) {
                isResolvingProfile = false
                statusBanner = "Creator profile not found for \"${target.value}\""
                ToastManager.showToast("Profile not found")
                return@launch
            }
            val following = if (currentUid.isNotBlank() && currentUid != profile.uid) {
                discoverRepo.checkIsFollowing(currentUid, profile.uid)
            } else false
            val requested = if (!following && currentUid.isNotBlank() && currentUid != profile.uid) {
                discoverRepo.checkHasFollowRequest(currentUid, profile.uid)
            } else false

            isFollowingScanned = following
            hasRequestedFollow = requested
            scannedProfile = profile
            isResolvingProfile = false
            SoundManager.playSend()
        }
    }

    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isResolvingProfile = true
        statusBanner = null
        scope.launch {
            val decoded = decodeQrFromUri(context, uri)
            if (decoded.isNullOrBlank()) {
                isResolvingProfile = false
                statusBanner = "No QR code detected inside the selected image"
                ToastManager.showToast("No QR code found in image")
            } else {
                handleRawPayload(decoded, fromGalleryOrManual = true)
            }
        }
    }

    BackHandler {
        when {
            showMyCardSheet -> showMyCardSheet = false
            scannedProfile != null -> {
                scannedProfile = null
                lastDecodedRaw = ""
            }
            else -> onBack()
        }
    }

    LaunchedEffect(isTorchOn, cameraControlRef) {
        runCatching { cameraControlRef?.cameraControl?.enableTorch(isTorchOn) }
    }

    LaunchedEffect(statusBanner) {
        if (statusBanner != null) {
            kotlinx.coroutines.delay(3200L)
            statusBanner = null
        }
    }

    // QR Scanner uses a dark camera viewfinder background regardless of app theme
    com.chroma.studio.ui.components.OverrideSystemBars(
        lightStatusBars = false,
        lightNavigationBars = false,
        layer = com.chroma.studio.ui.components.SystemBarLayer.SCREEN
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF060911))
    ) {
        if (hasCameraPermission) {
            val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
            val previewView = remember {
                PreviewView(context).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                }
            }

            DisposableEffect(Unit) {
                onDispose {
                    runCatching { cameraControlRef?.cameraControl?.enableTorch(false) }
                    analysisExecutor.shutdown()
                }
            }

            LaunchedEffect(lensFacing, lifecycleOwner) {
                val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                cameraProviderFuture.addListener({
                    try {
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.setSurfaceProvider(previewView.surfaceProvider)
                        }
                        val analysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                            .also { imageAnalysis ->
                                imageAnalysis.setAnalyzer(analysisExecutor) { imageProxy ->
                                    try {
                                        if (scannedProfile == null && !isResolvingProfile && !showMyCardSheet && !showManualDialog) {
                                            val decoded = decodeQrFromImageProxy(imageProxy)
                                            if (!decoded.isNullOrBlank()) {
                                                ContextCompat.getMainExecutor(context).execute {
                                                    handleRawPayload(decoded, fromGalleryOrManual = false)
                                                }
                                            }
                                        }
                                    } finally {
                                        imageProxy.close()
                                    }
                                }
                            }
                        val selector = CameraSelector.Builder()
                            .requireLensFacing(lensFacing)
                            .build()
                        cameraProvider.unbindAll()
                        cameraControlRef = cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            selector,
                            preview,
                            analysis
                        )
                    } catch (_: Exception) {
                        statusBanner = "Could not start camera preview"
                    }
                }, ContextCompat.getMainExecutor(context))
            }

            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )

            // Scrim cutout & animated scanning reticle
            ScannerReticleOverlay(
                isActive = scannedProfile == null && !isResolvingProfile
            )
        } else {
            // Permission rationale state
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0064FA).copy(alpha = 0.16f))
                        .border(1.dp, Color(0xFF0064FA).copy(alpha = 0.4f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Lucide.Camera,
                        contentDescription = null,
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = "Camera Access Needed",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Allow camera access to scan any Oscellion creator's QR pass card instantly, or import a QR screenshot from Photos.",
                    color = Color(0xFF94A3B8),
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(22.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(Color(0xFF1A7EFF), Color(0xFF0064FA))))
                            .clickable { permissionLauncher.launch(Manifest.permission.CAMERA) }
                            .padding(horizontal = 20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Grant Camera",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                            .clickable {
                                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.fromParts("package", context.packageName, null)
                                }
                                context.startActivity(intent)
                            }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Settings",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Top Floating Header Bar
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Lucide.ArrowLeft,
                    contentDescription = "Back",
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Scan Profile QR",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Instant Creator Lookup",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 11.5.sp
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (isTorchOn) Color(0xFF0064FA) else Color.Black.copy(alpha = 0.45f)
                        )
                        .border(
                            0.75.dp,
                            if (isTorchOn) Color(0xFF60A5FA) else Color.White.copy(alpha = 0.22f),
                            CircleShape
                        )
                        .clickable(enabled = hasCameraPermission && lensFacing == CameraSelector.LENS_FACING_BACK) {
                            isTorchOn = !isTorchOn
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Lucide.Zap,
                        contentDescription = if (isTorchOn) "Turn off flash" else "Turn on flash",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .border(0.75.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                        .clickable(enabled = hasCameraPermission) {
                            isTorchOn = false
                            lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                                CameraSelector.LENS_FACING_FRONT
                            } else {
                                CameraSelector.LENS_FACING_BACK
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Lucide.RefreshCw,
                        contentDescription = "Flip camera",
                        tint = Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }

        // Loading / Status Feedback Pill above Bottom Dock
        AnimatedVisibility(
            visible = isResolvingProfile || statusBanner != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 110.dp, start = 24.dp, end = 24.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xE6101727))
                    .border(0.75.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isResolvingProfile) {
                    CircularProgressIndicator(
                        color = Color(0xFF38BDF8),
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Loading profile...",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                } else {
                    Icon(
                        imageVector = Lucide.ScanLine,
                        contentDescription = null,
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = statusBanner.orEmpty(),
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2
                    )
                }
            }
        }

        // Bottom Action Dock: Import Photos | Enter @Handle | My QR Card
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 22.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xD90E1525))
                .border(0.75.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(26.dp))
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ScannerDockButton(
                icon = Lucide.LucideImageIcon,
                label = "Photos",
                onClick = { galleryPickerLauncher.launch("image/*") },
                modifier = Modifier.weight(1f)
            )
            ScannerDockButton(
                icon = Lucide.AtSign,
                label = "Enter @",
                onClick = {
                    manualInput = ""
                    showManualDialog = true
                },
                modifier = Modifier.weight(1f)
            )
            if (myProfile != null) {
                ScannerDockButton(
                    icon = Lucide.QrCode,
                    label = "My QR",
                    highlighted = true,
                    onClick = { showMyCardSheet = true },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    // Manual @handle / link dialog
    if (showManualDialog) {
        AlertDialog(
            onDismissRequest = { showManualDialog = false },
            properties = androidx.compose.ui.window.DialogProperties(decorFitsSystemWindows = false),
            containerColor = if (colors.isDark) Color(0xFF151B27) else Color.White,
            title = {
                com.chroma.studio.ui.components.ConfigureDialogEdgeToEdge(isDark = true)
                Text(
                    text = "Find Profile by @handle or Link",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textMain
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Enter an Oscellion @username or paste a profile link.",
                        fontSize = 13.sp,
                        color = colors.textMuted
                    )
                    OutlinedTextField(
                        value = manualInput,
                        onValueChange = { manualInput = it },
                        singleLine = true,
                        placeholder = { Text("@username") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                val candidate = manualInput.trim()
                                showManualDialog = false
                                if (candidate.isNotBlank()) {
                                    handleRawPayload(candidate, fromGalleryOrManual = true)
                                }
                            }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF0064FA),
                            unfocusedBorderColor = colors.cardBorder,
                            focusedTextColor = colors.textMain,
                            unfocusedTextColor = colors.textMain
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val candidate = manualInput.trim()
                        showManualDialog = false
                        if (candidate.isNotBlank()) {
                            handleRawPayload(candidate, fromGalleryOrManual = true)
                        }
                    }
                ) {
                    Text("Find", color = Color(0xFF0064FA), fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showManualDialog = false }) {
                    Text("Cancel", color = colors.textMuted)
                }
            }
        )
    }

    // Profile in Hand Sheet
    if (scannedProfile != null) {
        val targetProfile = scannedProfile!!
        val isOwn = currentUid.isNotBlank() && currentUid == targetProfile.uid
        ModalBottomSheet(
            onDismissRequest = {
                scannedProfile = null
                lastDecodedRaw = ""
            },
            containerColor = if (colors.isDark) Color(0xFF121826) else Color.White,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            windowInsets = WindowInsets(0.dp)
        ) {
            com.chroma.studio.ui.components.ConfigureDialogEdgeToEdge(isDark = colors.isDark, isBottomSheet = true)
            ScannedProfileInHandContent(
                profile = targetProfile,
                isOwnProfile = isOwn,
                isFollowing = isFollowingScanned,
                hasRequestedFollow = hasRequestedFollow,
                isFollowBusy = isFollowBusy,
                isDark = colors.isDark,
                onViewProfile = {
                    val uid = targetProfile.uid
                    scannedProfile = null
                    onNavigateToProfile(uid)
                },
                onToggleFollow = {
                    if (currentUid.isBlank()) {
                        ToastManager.showToast("Sign in to follow creators")
                        return@ScannedProfileInHandContent
                    }
                    if (isFollowBusy) return@ScannedProfileInHandContent
                    isFollowBusy = true
                    scope.launch {
                        val nextFollow = !isFollowingScanned && !hasRequestedFollow
                        val ok = discoverRepo.setFollow(currentUid, targetProfile.uid, nextFollow)
                        isFollowBusy = false
                        if (ok) {
                            if (nextFollow && targetProfile.isPrivateAccount) {
                                isFollowingScanned = false
                                hasRequestedFollow = true
                            } else {
                                isFollowingScanned = nextFollow
                                hasRequestedFollow = false
                                scannedProfile = targetProfile.copy(
                                    followersCount = (targetProfile.followersCount + if (nextFollow) 1 else -1).coerceAtLeast(0)
                                )
                            }
                        } else {
                            ToastManager.showToast("Could not update follow state")
                        }
                    }
                },
                onMessage = if (!isOwn && onNavigateToChat != null) {
                    {
                        val uid = targetProfile.uid
                        scannedProfile = null
                        onNavigateToChat(uid)
                    }
                } else null,
                onScanAgain = {
                    scannedProfile = null
                    lastDecodedRaw = ""
                }
            )
        }
    }

    // Own QR Pass Card Sheet
    if (showMyCardSheet && myProfile != null) {
        AppleProfileCardSheet(
            profile = myProfile!!,
            userId = myProfile!!.uid.ifBlank { currentUid },
            worksCount = 0,
            onDismiss = { showMyCardSheet = false }
        )
    }
}

@Composable
private fun ScannerReticleOverlay(isActive: Boolean) {
    val transition = rememberInfiniteTransition(label = "scannerSweep")
    val sweepProgress by transition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2100, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sweepY"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val boxSide = minOf(size.width * 0.68f, 268.dp.toPx())
            val left = (size.width - boxSide) / 2f
            val top = (size.height - boxSide) / 2f - 28.dp.toPx()
            val radius = 26.dp.toPx()

            val fullPath = Path().apply {
                addRect(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height))
            }
            val cutoutPath = Path().apply {
                addRoundRect(
                    RoundRect(
                        left = left,
                        top = top,
                        right = left + boxSide,
                        bottom = top + boxSide,
                        cornerRadius = CornerRadius(radius, radius)
                    )
                )
            }
            val scrimPath = Path.combine(PathOperation.Difference, fullPath, cutoutPath)
            drawPath(scrimPath, color = Color(0x9904070E))

            drawRoundRect(
                color = Color.White.copy(alpha = 0.22f),
                topLeft = Offset(left, top),
                size = Size(boxSide, boxSide),
                cornerRadius = CornerRadius(radius, radius),
                style = Stroke(width = 1.dp.toPx())
            )

            // Four corner brackets (cyan-blue gradient look)
            val cornerLen = 30.dp.toPx()
            val strokePx = 4.dp.toPx()
            val bracketColor = Color(0xFF38BDF8)
            val right = left + boxSide
            val bottom = top + boxSide

            fun drawCorner(cornerPath: Path) {
                drawPath(
                    path = cornerPath,
                    color = bracketColor,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            drawCorner(Path().apply {
                moveTo(left, top + cornerLen)
                lineTo(left, top + radius * 0.5f)
                quadraticBezierTo(left, top, left + radius * 0.5f, top)
                lineTo(left + cornerLen, top)
            })
            drawCorner(Path().apply {
                moveTo(right - cornerLen, top)
                lineTo(right - radius * 0.5f, top)
                quadraticBezierTo(right, top, right, top + radius * 0.5f)
                lineTo(right, top + cornerLen)
            })
            drawCorner(Path().apply {
                moveTo(left, bottom - cornerLen)
                lineTo(left, bottom - radius * 0.5f)
                quadraticBezierTo(left, bottom, left + radius * 0.5f, bottom)
                lineTo(left + cornerLen, bottom)
            })
            drawCorner(Path().apply {
                moveTo(right - cornerLen, bottom)
                lineTo(right - radius * 0.5f, bottom)
                quadraticBezierTo(right, bottom, right, bottom - radius * 0.5f)
                lineTo(right, bottom - cornerLen)
            })

            if (isActive) {
                val laserY = top + (boxSide * sweepProgress)
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color(0xFF38BDF8),
                            Color(0xFF0064FA),
                            Color(0xFF38BDF8),
                            Color.Transparent
                        ),
                        startX = left + 16.dp.toPx(),
                        endX = right - 16.dp.toPx()
                    ),
                    start = Offset(left + 16.dp.toPx(), laserY),
                    end = Offset(right - 16.dp.toPx(), laserY),
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun ScannerDockButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    highlighted: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (highlighted) {
                    Brush.horizontalGradient(listOf(Color(0xFF1A7EFF), Color(0xFF0064FA)))
                } else {
                    Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.08f)))
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun ScannedProfileInHandContent(
    profile: UserProfile,
    isOwnProfile: Boolean,
    isFollowing: Boolean,
    hasRequestedFollow: Boolean,
    isFollowBusy: Boolean,
    isDark: Boolean,
    onViewProfile: () -> Unit,
    onToggleFollow: () -> Unit,
    onMessage: (() -> Unit)?,
    onScanAgain: () -> Unit
) {
    val inkPrimary = if (isDark) Color(0xFFF5F8FF) else Color(0xFF070B18)
    val inkMuted = if (isDark) Color(0xFF8C9AB0) else Color(0xFF64748B)
    val cardBorder = if (isDark) Color(0xFF283247) else Color(0xFFE2E8F0)
    val surfaceSoft = if (isDark) Color(0xFF1B2335) else Color(0xFFF4F7FD)
    val presetAvatar = remember(profile.avatarUrl) { getAvatarPresetDrawableRes(profile.avatarUrl) }
    val customAvatar = profile.avatarUrl.isNotBlank() && !profile.avatarUrl.contains("default_avatar") && presetAvatar == null

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Profile Scanned",
                color = inkPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(surfaceSoft)
                    .clickable(onClick = onScanAgain)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Scan Again",
                    color = Color(0xFF0064FA),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Identity Card Preview
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(surfaceSoft)
                .border(1.dp, cardBorder, RoundedCornerShape(22.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .border(2.dp, Color(0xFF0064FA), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        presetAvatar != null -> Image(
                            painter = painterResource(id = presetAvatar),
                            contentDescription = profile.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        customAvatar -> AsyncImage(
                            model = profile.avatarUrl,
                            contentDescription = profile.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        else -> MacOsDefaultAvatarCanvas(modifier = Modifier.fillMaxSize())
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = profile.displayName.ifBlank { profile.username.ifBlank { "Creator" } },
                            color = inkPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (profile.verified) {
                            VerifiedBadge(
                                size = 16.dp,
                                tone = profile.verifiedTone,
                                userId = profile.uid,
                                showGlow = false
                            )
                        }
                    }
                    Text(
                        text = "@${profile.username}",
                        color = Color(0xFF0064FA),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (profile.role.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Lucide.Shield,
                                contentDescription = null,
                                tint = inkMuted,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = profile.role,
                                color = inkMuted,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            if (profile.bio.isNotBlank()) {
                Text(
                    text = profile.bio,
                    color = inkMuted,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            HorizontalDivider(color = cardBorder, thickness = 0.75.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = profile.followersCount.coerceAtLeast(0).toString(),
                        color = inkPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(text = "Followers", color = inkMuted, fontSize = 12.5.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = profile.followingCount.coerceAtLeast(0).toString(),
                        color = inkPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(text = "Following", color = inkMuted, fontSize = 12.5.sp)
                }
            }
        }

        // Action Buttons Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .shadow(8.dp, CircleShape, ambientColor = Color(0x440064FA), spotColor = Color(0x440064FA))
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(Color(0xFF1A7EFF), Color(0xFF0064FA))))
                    .clickable(onClick = onViewProfile),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "View Profile",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (!isOwnProfile) {
                Box(
                    modifier = Modifier
                        .height(46.dp)
                        .clip(CircleShape)
                        .background(surfaceSoft)
                        .border(1.dp, cardBorder, CircleShape)
                        .clickable(enabled = !isFollowBusy, onClick = onToggleFollow)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isFollowing || hasRequestedFollow) Lucide.UserCheck else Lucide.UserPlus,
                            contentDescription = null,
                            tint = Color(0xFF0064FA),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = when {
                                isFollowing -> "Following"
                                hasRequestedFollow -> "Requested"
                                else -> "Follow"
                            },
                            color = inkPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (onMessage != null) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(surfaceSoft)
                        .border(1.dp, cardBorder, CircleShape)
                        .clickable(onClick = onMessage),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Lucide.MessageCircle,
                        contentDescription = "Message",
                        tint = inkPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
