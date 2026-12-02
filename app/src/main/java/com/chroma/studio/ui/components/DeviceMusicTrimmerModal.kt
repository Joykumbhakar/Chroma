package com.chroma.studio.ui.components

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import android.util.LruCache
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.geometry.Size as ComposeSize
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.chroma.studio.ui.theme.InterFontFamily
import com.chroma.studio.ui.theme.LocalOscellionColors
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.Ellipsis
import com.composables.icons.lucide.Folder
import com.composables.icons.lucide.ListMusic
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Music
import com.composables.icons.lucide.Pause
import com.composables.icons.lucide.Play
import com.composables.icons.lucide.Repeat
import com.composables.icons.lucide.Scissors
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.Shuffle
import com.composables.icons.lucide.Volume1
import com.composables.icons.lucide.Volume2
import com.composables.icons.lucide.VolumeX
import com.composables.icons.lucide.X
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.Random
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// ── Apple Music Design Tokens ──────────────────────────────────────────────
private val AppleMusicRedLight = Color(0xFFFA233B)
private val AppleMusicRedDark = Color(0xFFFA2D48)

private val AppleMusicGradientPalettes = listOf(
    Color(0xFF8E1B34) to Color(0xFF280B18), // Crimson Studio
    Color(0xFF243B6B) to Color(0xFF0C1426), // Midnight Indigo
    Color(0xFF7D3B1D) to Color(0xFF231109), // Warm Amber Vinyl
    Color(0xFF19534B) to Color(0xFF091B19), // Deep Emerald
    Color(0xFF532875) to Color(0xFF190C24), // Royal Violet
    Color(0xFF6B2145) to Color(0xFF1E0A16)  // Rose Burgundy
)

private object TrackArtworkCache {
    private val cache = LruCache<Long, Bitmap>(24)
    private val failedIds = mutableSetOf<Long>()

    fun getCached(trackId: Long): Bitmap? = cache.get(trackId)

    suspend fun load(context: Context, track: DeviceAudioTrack): Bitmap? {
        cache.get(track.id)?.let { return it }
        if (track.id in failedIds) return null

        val decoded = withContext(Dispatchers.IO) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    try {
                        val thumb = context.contentResolver.loadThumbnail(track.uri, Size(512, 512), null)
                        if (thumb != null) return@withContext thumb
                    } catch (_: Throwable) {}
                }

                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, track.uri)
                    val embedded = retriever.embeddedPicture
                    if (embedded != null && embedded.isNotEmpty()) {
                        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeByteArray(embedded, 0, embedded.size, opts)
                        val maxDim = max(opts.outWidth, opts.outHeight)
                        var sample = 1
                        while (maxDim / sample > 640) sample *= 2
                        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                        BitmapFactory.decodeByteArray(embedded, 0, embedded.size, decodeOpts)
                    } else {
                        null
                    }
                } finally {
                    try {
                        retriever.release()
                    } catch (_: Throwable) {}
                }
            } catch (_: Throwable) {
                null
            }
        }

        if (decoded != null) {
            cache.put(track.id, decoded)
        } else {
            failedIds.add(track.id)
        }
        return decoded
    }
}

private fun extractAmbientColor(bitmap: Bitmap?, trackId: Long): Pair<Color, Color> {
    if (bitmap == null) {
        return AppleMusicGradientPalettes[abs((trackId % AppleMusicGradientPalettes.size).toInt())]
    }
    return try {
        val w = bitmap.width.coerceAtLeast(1)
        val h = bitmap.height.coerceAtLeast(1)
        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var count = 0
        val steps = 5
        for (ix in 1 until steps) {
            for (iy in 1 until steps) {
                val pixel = bitmap.getPixel((w * ix) / steps, (h * iy) / steps)
                rSum += android.graphics.Color.red(pixel)
                gSum += android.graphics.Color.green(pixel)
                bSum += android.graphics.Color.blue(pixel)
                count++
            }
        }
        if (count == 0) {
            return AppleMusicGradientPalettes[0]
        }
        val r = (rSum / count).toInt().coerceIn(0, 255)
        val g = (gSum / count).toInt().coerceIn(0, 255)
        val b = (bSum / count).toInt().coerceIn(0, 255)
        // Ensure rich atmospheric luminance that always keeps white Apple Music chrome crisp
        val hsv = FloatArray(3)
        android.graphics.Color.RGBToHSV(r, g, b, hsv)
        hsv[1] = (hsv[1] * 1.15f).coerceIn(0.28f, 0.85f)
        val topHsv = floatArrayOf(hsv[0], hsv[1], hsv[2].coerceIn(0.24f, 0.56f))
        val bottomHsv = floatArrayOf(hsv[0], (hsv[1] * 0.85f).coerceIn(0.2f, 0.75f), hsv[2].coerceIn(0.08f, 0.16f))
        Color(android.graphics.Color.HSVToColor(topHsv)) to Color(android.graphics.Color.HSVToColor(bottomHsv))
    } catch (_: Throwable) {
        AppleMusicGradientPalettes[abs((trackId % AppleMusicGradientPalettes.size).toInt())]
    }
}

/**
 * Audio Track model fetched from Android device MediaStore or picked via file picker.
 */
data class DeviceAudioTrack(
    val id: Long,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val uri: Uri,
    val sizeBytes: Long = 0L,
    val album: String = "",
    val albumId: Long = -1L
) {
    val durationSec: Float get() = (durationMs / 1000f).coerceAtLeast(0.1f)
    val formattedDuration: String
        get() {
            val totalSec = (durationMs / 1000).coerceAtLeast(0L)
            val min = totalSec / 60
            val sec = totalSec % 60
            return String.format(Locale.US, "%d:%02d", min, sec)
        }
}

/**
 * Queries device storage for all music and audio files via MediaStore.
 */
fun queryDeviceAudioFiles(context: Context): List<DeviceAudioTrack> {
    val audioList = mutableListOf<DeviceAudioTrack>()
    val projection = arrayOf(
        MediaStore.Audio.Media._ID,
        MediaStore.Audio.Media.TITLE,
        MediaStore.Audio.Media.ARTIST,
        MediaStore.Audio.Media.DURATION,
        MediaStore.Audio.Media.SIZE,
        MediaStore.Audio.Media.DISPLAY_NAME,
        MediaStore.Audio.Media.ALBUM,
        MediaStore.Audio.Media.ALBUM_ID
    )
    val selection =
        "(${MediaStore.Audio.Media.DURATION} >= 500 OR ${MediaStore.Audio.Media.DURATION} IS NULL OR ${MediaStore.Audio.Media.DURATION} = 0) AND (${MediaStore.Audio.Media.SIZE} > 0 OR ${MediaStore.Audio.Media.SIZE} IS NULL)"
    val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

    try {
        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            null,
            sortOrder
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
            val albumCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                var title = if (!cursor.isNull(titleCol)) cursor.getString(titleCol) else null
                val displayName = if (!cursor.isNull(nameCol)) cursor.getString(nameCol) else null
                if (title.isNullOrBlank() || title.contains("unknown", ignoreCase = true)) {
                    title = displayName?.substringBeforeLast('.') ?: "Track $id"
                }
                val rawArtist = if (!cursor.isNull(artistCol)) cursor.getString(artistCol) else null
                val artist = if (rawArtist.isNullOrBlank() || rawArtist.contains("unknown", ignoreCase = true)) {
                    "Unknown Artist"
                } else {
                    rawArtist
                }
                val rawAlbum = if (albumCol != -1 && !cursor.isNull(albumCol)) cursor.getString(albumCol) else ""
                val album = if (rawAlbum.contains("unknown", ignoreCase = true)) "" else rawAlbum
                val albumId = if (albumIdCol != -1 && !cursor.isNull(albumIdCol)) cursor.getLong(albumIdCol) else -1L
                val durationMs = if (!cursor.isNull(durationCol)) cursor.getLong(durationCol) else 0L
                val sizeBytes = if (!cursor.isNull(sizeCol)) cursor.getLong(sizeCol) else 0L
                val contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)

                audioList.add(
                    DeviceAudioTrack(
                        id = id,
                        title = title,
                        artist = artist,
                        durationMs = durationMs,
                        uri = contentUri,
                        sizeBytes = sizeBytes,
                        album = album,
                        albumId = albumId
                    )
                )
            }
        }
    } catch (e: Exception) {
        Log.e("DeviceMusicLoader", "Failed to query media store audio", e)
    }
    return audioList
}

/**
 * Helper to query file name and duration from content resolver and MediaMetadataRetriever.
 */
fun queryAudioTrackInfo(context: Context, uri: Uri): Pair<String, Long> {
    var name = "Imported Audio Track"
    var durationMs = 0L
    try {
        context.contentResolver.query(uri, arrayOf(MediaStore.MediaColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
                if (idx != -1) {
                    name = (cursor.getString(idx) ?: name).substringBeforeLast('.')
                }
            }
        }
    } catch (_: Throwable) {}

    val retriever = MediaMetadataRetriever()
    try {
        retriever.setDataSource(context, uri)
        val extractedTitle = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
        if (!extractedTitle.isNullOrBlank()) {
            name = extractedTitle
        }
        val extractedDur = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
        if (extractedDur != null && extractedDur > 0L) {
            durationMs = extractedDur
        }
    } catch (_: Throwable) {
    } finally {
        try {
            retriever.release()
        } catch (_: Throwable) {}
    }

    return Pair(name, if (durationMs > 0L) durationMs else 30000L)
}

/**
 * Format seconds into Apple Music m:ss (e.g. 0:42, 3:08).
 */
fun formatAudioTime(seconds: Float): String {
    val totalSec = seconds.toInt().coerceAtLeast(0)
    val min = totalSec / 60
    val sec = totalSec % 60
    return String.format(Locale.US, "%d:%02d", min, sec)
}

private fun formatPrecisionTime(seconds: Float): String {
    val totalSec = seconds.toInt().coerceAtLeast(0)
    val min = totalSec / 60
    val sec = totalSec % 60
    val tenths = ((seconds - totalSec) * 10).toInt().coerceIn(0, 9)
    return String.format(Locale.US, "%d:%02d.%d", min, sec, tenths)
}

/**
 * Generates a deterministic waveform envelope for an audio track based on its id.
 */
fun generateTrackWaveform(trackId: Long, barCount: Int = 52): List<Float> {
    val rng = Random(trackId)
    return List(barCount) {
        0.22f + rng.nextFloat() * 0.78f
    }
}

/**
 * Renders embedded album artwork or an authentic Apple Music gradient quaver fallback.
 */
@Composable
private fun AppleMusicArtwork(
    track: DeviceAudioTrack,
    artworkBitmap: Bitmap?,
    cornerRadius: Dp,
    iconSize: Dp,
    modifier: Modifier = Modifier,
    isDark: Boolean = false
) {
    val imageBitmap: ImageBitmap? = remember(artworkBitmap) {
        artworkBitmap?.asImageBitmap()
    }
    val shape = RoundedCornerShape(cornerRadius)
    val palette = remember(track.id) {
        AppleMusicGradientPalettes[abs((track.id % AppleMusicGradientPalettes.size).toInt())]
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                if (imageBitmap != null) Color.Black
                else Color.Transparent
            )
            .then(
                if (imageBitmap == null) {
                    Modifier.background(
                        Brush.linearGradient(
                            colors = listOf(palette.first, palette.second),
                            start = Offset.Zero,
                            end = Offset.Infinite
                        )
                    )
                } else {
                    Modifier
                }
            )
            .border(
                width = 0.5.dp,
                color = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (imageBitmap != null) {
            Image(
                bitmap = imageBitmap,
                contentDescription = track.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Lucide.Music,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.88f),
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

/**
 * 4-Bar Mini Jumping Equalizer for Apple Music track list items.
 */
@Composable
fun MiniPlayingEqualizer(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    barColor: Color = Color.White
) {
    val infiniteTransition = rememberInfiniteTransition(label = "miniEq")
    val time by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(
            animation = tween(820, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "miniEqPhase"
    )

    Row(
        modifier = modifier.size(width = 16.dp, height = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        for (i in 0..3) {
            val freq = 1.6f + i * 0.65f
            val phase = i * 0.75f
            val factor = if (isPlaying) (sin((time * freq + phase).toDouble()).toFloat() * 0.42f + 0.56f) else 0.25f
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(factor.coerceIn(0.22f, 1f))
                    .clip(RoundedCornerShape(1.dp))
                    .background(barColor)
            )
        }
    }
}

/**
 * Authentic Apple-style slim scrub/volume slider (no oversized thumb knob; thickens gently while dragging).
 */
@Composable
private fun AppleSlimScrubber(
    valueFraction: Float,
    onValueChangeFraction: (Float) -> Unit,
    onDragStart: () -> Unit = {},
    onDragEnd: () -> Unit = {},
    activeColor: Color = Color.White,
    inactiveColor: Color = Color.White.copy(alpha = 0.24f),
    highlightStartFraction: Float? = null,
    highlightEndFraction: Float? = null,
    highlightColor: Color = AppleMusicRedDark,
    modifier: Modifier = Modifier
) {
    var isDragging by remember { mutableStateOf(false) }
    val trackHeight by animateDpAsState(
        targetValue = if (isDragging) 7.5.dp else 4.dp,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "appleScrubHeight"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val fraction = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                    onValueChangeFraction(fraction)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        onDragStart()
                        val fraction = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                        onValueChangeFraction(fraction)
                    },
                    onDragEnd = {
                        isDragging = false
                        onDragEnd()
                    },
                    onDragCancel = {
                        isDragging = false
                        onDragEnd()
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val fraction = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                        onValueChangeFraction(fraction)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight)
        ) {
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            // Base inactive track
            drawRoundRect(
                color = inactiveColor,
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = radius
            )

            // Optional active trim range marker
            if (highlightStartFraction != null && highlightEndFraction != null) {
                val sx = (highlightStartFraction.coerceIn(0f, 1f)) * size.width
                val ex = (highlightEndFraction.coerceIn(0f, 1f)) * size.width
                if (ex > sx) {
                    drawRoundRect(
                        color = highlightColor.copy(alpha = 0.45f),
                        topLeft = Offset(sx, 0f),
                        size = ComposeSize(ex - sx, size.height),
                        cornerRadius = radius
                    )
                }
            }

            // Active progress bar
            val clamped = valueFraction.coerceIn(0f, 1f)
            if (clamped > 0f) {
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset.Zero,
                    size = ComposeSize((size.width * clamped).coerceAtLeast(size.height), size.height),
                    cornerRadius = radius
                )
            }
        }
    }
}

/**
 * Interactive Multi-Segment Waveform Timeline & Trimmer styled for Apple Music Studio.
 */
@Composable
fun InteractiveAudioWaveform(
    waveformBars: List<Float>,
    currentPlaybackSec: Float,
    maxDuration: Float,
    trimStartSec: Float,
    trimEndSec: Float,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val startRatio = (trimStartSec / maxDuration).coerceIn(0f, 1f)
    val endRatio = (trimEndSec / maxDuration).coerceIn(0f, 1f)
    val playRatio = (currentPlaybackSec / maxDuration).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .pointerInput(maxDuration) {
                detectTapGestures { offset ->
                    val ratio = (offset.x / size.width).coerceIn(0f, 1f)
                    onSeek(ratio * maxDuration)
                }
            }
            .padding(horizontal = 8.dp, vertical = 7.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            waveformBars.forEachIndexed { index, amplitude ->
                val barProgress = index.toFloat() / (waveformBars.size - 1).coerceAtLeast(1)
                val inTrimWindow = barProgress in startRatio..endRatio

                val barColor = if (inTrimWindow) {
                    if (barProgress <= playRatio) Color.White else AppleMusicRedDark
                } else {
                    Color.White.copy(alpha = 0.20f)
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 1.dp)
                        .fillMaxHeight(amplitude.coerceIn(0.18f, 1f))
                        .clip(RoundedCornerShape(2.dp))
                        .background(barColor)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(playRatio.coerceIn(0.01f, 1f)),
            contentAlignment = Alignment.CenterEnd
        ) {
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}

/**
 * Apple Music Skip Prev/Next Double-Triangle Icon (iOS SF Symbols `backward.fill` / `forward.fill`).
 */
@Composable
private fun AppleSkipIcon(
    forward: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path()
        if (forward) {
            // Left triangle
            path.moveTo(w * 0.08f, h * 0.22f)
            path.lineTo(w * 0.50f, h * 0.50f)
            path.lineTo(w * 0.08f, h * 0.78f)
            path.close()
            // Right triangle
            path.moveTo(w * 0.50f, h * 0.22f)
            path.lineTo(w * 0.92f, h * 0.50f)
            path.lineTo(w * 0.50f, h * 0.78f)
            path.close()
        } else {
            // Right triangle
            path.moveTo(w * 0.92f, h * 0.22f)
            path.lineTo(w * 0.50f, h * 0.50f)
            path.lineTo(w * 0.92f, h * 0.78f)
            path.close()
            // Left triangle
            path.moveTo(w * 0.50f, h * 0.22f)
            path.lineTo(w * 0.08f, h * 0.50f)
            path.lineTo(w * 0.50f, h * 0.78f)
            path.close()
        }
        drawPath(path = path, color = tint)
    }
}

/**
 * Apple Music Large Play / Pause Glyph (`play.fill` / `pause.fill`).
 */
@Composable
private fun ApplePlayPauseGlyph(
    isPlaying: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (isPlaying) {
            val barW = w * 0.26f
            val barH = h * 0.74f
            val topY = (h - barH) / 2f
            val radius = CornerRadius(barW * 0.35f, barW * 0.35f)
            drawRoundRect(
                color = tint,
                topLeft = Offset(w * 0.18f, topY),
                size = ComposeSize(barW, barH),
                cornerRadius = radius
            )
            drawRoundRect(
                color = tint,
                topLeft = Offset(w - w * 0.18f - barW, topY),
                size = ComposeSize(barW, barH),
                cornerRadius = radius
            )
        } else {
            val path = Path().apply {
                moveTo(w * 0.24f, h * 0.14f)
                lineTo(w * 0.86f, h * 0.50f)
                lineTo(w * 0.24f, h * 0.86f)
                close()
            }
            drawPath(path = path, color = tint)
        }
    }
}

/**
 * Local Music Player & Studio Audio Trimmer styled strictly to the Apple Music Interface & HIG spec:
 * - Library View with large iOS title, Search field, Play/Shuffle action pair, real album art list, and floating MiniPlayer.
 * - Full-Screen Now Playing Sheet with album-tinted dynamic mesh gradient, spring-scaling hero cover art,
 *   thin scrub bar with `-remaining` tabular timer, bold transport controls, volume bar, and integrated Trim Studio drawer.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceMusicTrimmerModal(
    videoDurationSec: Float = 30f,
    onAudioSelected: (uri: Uri, name: String, durationSec: Float, trimStartSec: Float, trimEndSec: Float) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalOscellionColors.current
    val isDark = colors.isDark
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val appleAccent = if (isDark) AppleMusicRedDark else AppleMusicRedLight
    val sheetSurface = if (isDark) Color(0xFF1C1C1E) else Color.White
    val groupedControlFill = if (isDark) Color(0x3D767680) else Color(0x1F767680)
    val secondarySurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
    val primaryLabel = if (isDark) Color.White else Color.Black
    val secondaryLabel = if (isDark) Color(0x99EBEBF5) else Color(0x993C3C43)
    val dividerColor = if (isDark) Color(0x73545458) else Color(0x2E3C3C43)

    // Permissions state
    val permissionString = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, permissionString) == PackageManager.PERMISSION_GRANTED
        )
    }

    // Audio list & search query
    var audioTracks by remember { mutableStateOf<List<DeviceAudioTrack>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryTab by remember { mutableStateOf("All") }
    var isLoadingTracks by remember { mutableStateOf(false) }

    fun loadTracks() {
        isLoadingTracks = true
        scope.launch {
            audioTracks = withContext(Dispatchers.IO) { queryDeviceAudioFiles(context) }
            isLoadingTracks = false
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (granted) loadTracks()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = ContextCompat.checkSelfPermission(context, permissionString) == PackageManager.PERMISSION_GRANTED
                if (granted != hasPermission) {
                    hasPermission = granted
                    if (granted) loadTracks()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(hasPermission) {
        if (hasPermission) loadTracks()
    }

    // Preview Player State
    val previewPlayer = remember {
        ExoPlayer.Builder(context)
            .setLoadControl(com.chroma.studio.utils.DevicePerformanceManager.createOptimizedLoadControl(context, forEditor = true))
            .build().apply {
                repeatMode = Player.REPEAT_MODE_OFF
            }
    }

    var selectedTrack by remember { mutableStateOf<DeviceAudioTrack?>(null) }
    var isNowPlayingExpanded by remember { mutableStateOf(false) }
    var isTrimDrawerOpen by remember { mutableStateOf(false) }
    var showNowPlayingMenu by remember { mutableStateOf(false) }

    var isPlaying by remember { mutableStateOf(false) }
    var isScrubbing by remember { mutableStateOf(false) }
    var currentPlaybackSec by remember { mutableFloatStateOf(0f) }
    var isPreviewingTrimOnly by remember { mutableStateOf(false) }
    var isRepeatEnabled by remember { mutableStateOf(false) }
    var currentSpeed by remember { mutableFloatStateOf(1.0f) }
    var playerVolume by remember { mutableFloatStateOf(1.0f) }

    // Trimming State
    var trimStartSec by remember { mutableFloatStateOf(0f) }
    var trimEndSec by remember { mutableFloatStateOf(30f) }

    val filteredTracks = remember(audioTracks, searchQuery, selectedCategoryTab) {
        var list = audioTracks
        if (searchQuery.isNotBlank()) {
            val q = searchQuery.trim().lowercase()
            list = list.filter {
                it.title.lowercase().contains(q) ||
                    it.artist.lowercase().contains(q) ||
                    it.album.lowercase().contains(q)
            }
        }
        when (selectedCategoryTab) {
            "Short" -> list.filter { it.durationSec <= 30f }
            "Standard" -> list.filter { it.durationSec in 30f..120f }
            "Long" -> list.filter { it.durationSec > 120f }
            else -> list
        }
    }

    fun selectTrack(track: DeviceAudioTrack, openNowPlaying: Boolean = true) {
        selectedTrack = track
        trimStartSec = 0f
        val defaultTrimLength = if (videoDurationSec > 0f) min(videoDurationSec, track.durationSec) else min(30f, track.durationSec)
        trimEndSec = defaultTrimLength.coerceAtLeast(1f)
        currentPlaybackSec = 0f

        try {
            previewPlayer.stop()
            previewPlayer.setMediaItem(MediaItem.fromUri(track.uri))
            previewPlayer.prepare()
            previewPlayer.seekTo(0L)
            previewPlayer.setPlaybackSpeed(currentSpeed)
            previewPlayer.volume = playerVolume
            previewPlayer.playWhenReady = true
            previewPlayer.play()
            isPlaying = true
            isPreviewingTrimOnly = false
        } catch (e: Exception) {
            Log.e("DeviceMusicModal", "Error playing preview", e)
        }
        if (openNowPlaying) {
            isNowPlayingExpanded = true
        }
    }

    fun skipToAdjacentTrack(delta: Int) {
        val current = selectedTrack ?: return
        val pool = if (filteredTracks.isNotEmpty()) filteredTracks else audioTracks
        if (pool.isEmpty()) return
        // Apple Music behavior: pressing Previous after 3 seconds restarts the song first
        if (delta < 0 && currentPlaybackSec > 3f) {
            previewPlayer.seekTo(0L)
            currentPlaybackSec = 0f
            return
        }
        val idx = pool.indexOfFirst { it.id == current.id }
        val nextIdx = if (idx == -1) 0 else ((idx + delta) % pool.size + pool.size) % pool.size
        selectTrack(pool[nextIdx], openNowPlaying = isNowPlayingExpanded)
    }

    val customFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { pickedUri ->
        if (pickedUri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    pickedUri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Throwable) {}

            val (trackName, trackDuration) = queryAudioTrackInfo(context, pickedUri)
            val track = DeviceAudioTrack(
                id = System.currentTimeMillis(),
                title = trackName,
                artist = "Imported Audio",
                durationMs = trackDuration,
                uri = pickedUri,
                album = "Local Files"
            )
            audioTracks = listOf(track) + audioTracks.filter { it.uri != pickedUri }
            selectTrack(track, openNowPlaying = true)
        }
    }

    LaunchedEffect(selectedTrack, isPlaying, isScrubbing) {
        while (isPlaying && selectedTrack != null) {
            if (!isScrubbing) {
                val posMs = previewPlayer.currentPosition
                val trackDur = previewPlayer.duration
                if (trackDur > 0 && selectedTrack?.durationMs == 60000L) {
                    selectedTrack = selectedTrack?.copy(durationMs = trackDur)
                    if (trimEndSec == 30f) {
                        trimEndSec = min(trackDur / 1000f, if (videoDurationSec > 0f) videoDurationSec else 30f)
                    }
                }
                currentPlaybackSec = posMs / 1000f
            }

            if (isPreviewingTrimOnly) {
                val endTargetSec = trimEndSec.coerceAtLeast(trimStartSec + 0.5f)
                if (currentPlaybackSec >= endTargetSec || previewPlayer.playbackState == Player.STATE_ENDED) {
                    previewPlayer.seekTo((trimStartSec * 1000f).toLong())
                    previewPlayer.play()
                }
            } else if (previewPlayer.playbackState == Player.STATE_ENDED) {
                if (isRepeatEnabled) {
                    previewPlayer.seekTo(0L)
                    previewPlayer.play()
                } else {
                    val pool = if (filteredTracks.isNotEmpty()) filteredTracks else audioTracks
                    val idx = pool.indexOfFirst { it.id == selectedTrack?.id }
                    if (idx >= 0 && idx + 1 < pool.size) {
                        selectTrack(pool[idx + 1], openNowPlaying = isNowPlayingExpanded)
                    } else {
                        isPlaying = false
                        currentPlaybackSec = 0f
                    }
                }
            }
            delay(50L)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                previewPlayer.stop()
                previewPlayer.release()
            } catch (_: Throwable) {}
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (isNowPlayingExpanded && selectedTrack != null) Color(0xFF140D12) else sheetSurface,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        windowInsets = WindowInsets(0.dp)
    ) {
        ConfigureDialogEdgeToEdge(
            isDark = isDark || (isNowPlayingExpanded && selectedTrack != null),
            isBottomSheet = true
        )

        if (isNowPlayingExpanded && selectedTrack != null) {
            // ================================================================
            // APPLE MUSIC FULL NOW PLAYING SCREEN
            // ================================================================
            val track = selectedTrack!!
            val maxDuration = track.durationSec.coerceAtLeast(1f)
            val trackWaveform = remember(track.id) { generateTrackWaveform(track.id) }
            var nowPlayingBitmap by remember(track.id) { mutableStateOf(TrackArtworkCache.getCached(track.id)) }
            LaunchedEffect(track.id) {
                if (nowPlayingBitmap == null) {
                    nowPlayingBitmap = TrackArtworkCache.load(context, track)
                }
            }

            val ambientPair = remember(track.id, nowPlayingBitmap) {
                extractAmbientColor(nowPlayingBitmap, track.id)
            }
            val topAmbient by animateColorAsState(
                targetValue = ambientPair.first,
                animationSpec = tween(550, easing = FastOutSlowInEasing),
                label = "ambientTop"
            )
            val bottomAmbient by animateColorAsState(
                targetValue = ambientPair.second,
                animationSpec = tween(550, easing = FastOutSlowInEasing),
                label = "ambientBottom"
            )

            // Iconic Apple Music Scale-on-Pause Physics
            val artworkScale by animateFloatAsState(
                targetValue = if (isPlaying) 1.0f else 0.85f,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
                label = "appleArtworkScale"
            )
            val artworkShadowDp by animateDpAsState(
                targetValue = if (isPlaying) 24.dp else 6.dp,
                animationSpec = tween(300),
                label = "appleArtworkShadow"
            )

            var nowPlayingDragY by remember { mutableFloatStateOf(0f) }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.94f)
                    .background(
                        Brush.verticalGradient(
                            0.0f to topAmbient,
                            0.55f to bottomAmbient.copy(alpha = 0.96f),
                            1.0f to Color(0xFF0A0A0C)
                        )
                    )
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (nowPlayingDragY > 120f) {
                                    isNowPlayingExpanded = false
                                }
                                nowPlayingDragY = 0f
                            },
                            onDragCancel = { nowPlayingDragY = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                if (dragAmount > 0f && !isTrimDrawerOpen) {
                                    nowPlayingDragY += dragAmount
                                }
                            }
                        )
                    }
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp)
                    .padding(top = 10.dp, bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 1. Grabber Pill + Minimal Top Actions
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.36f))
                        .clickable { isNowPlayingExpanded = false }
                )

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                isNowPlayingExpanded = false
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Lucide.ChevronDown,
                            contentDescription = "Show Library",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(AppleMusicRedDark)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    try {
                                        previewPlayer.stop()
                                    } catch (_: Throwable) {}
                                    onAudioSelected(
                                        track.uri,
                                        track.title,
                                        track.durationSec,
                                        trimStartSec,
                                        trimEndSec
                                    )
                                }
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Use Audio",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                fontFamily = InterFontFamily
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.12f))
                                .clickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Lucide.X,
                                contentDescription = "Close",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.height(14.dp))

                    // 2. Hero Square Album Artwork Stage (with Apple Music Pause Shrink + Shadow)
                    BoxWithConstraints(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        val artSize = minOf(maxWidth - 16.dp, if (isTrimDrawerOpen) 168.dp else 296.dp)
                        AppleMusicArtwork(
                            track = track,
                            artworkBitmap = nowPlayingBitmap,
                            cornerRadius = 14.dp,
                            iconSize = if (isTrimDrawerOpen) 48.dp else 84.dp,
                            isDark = true,
                            modifier = Modifier
                                .size(artSize)
                                .graphicsLayer {
                                    scaleX = artworkScale
                                    scaleY = artworkScale
                                }
                                .shadow(
                                    elevation = artworkShadowDp,
                                    shape = RoundedCornerShape(14.dp),
                                    ambientColor = Color.Black.copy(alpha = 0.65f),
                                    spotColor = Color.Black.copy(alpha = 0.72f)
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (isPlaying) {
                                        previewPlayer.pause()
                                        isPlaying = false
                                    } else {
                                        previewPlayer.play()
                                        isPlaying = true
                                    }
                                }
                        )
                    }

                    Spacer(Modifier.height(22.dp))

                    // 3. Track Title, Artist & Action Buttons Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = track.title,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.4).sp,
                                color = Color.White,
                                fontFamily = InterFontFamily,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (track.album.isNotBlank()) "${track.artist} — ${track.album}" else track.artist,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color.White.copy(alpha = 0.68f),
                                fontFamily = InterFontFamily,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(if (isTrimDrawerOpen) Color.White else Color.White.copy(alpha = 0.14f))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        isTrimDrawerOpen = !isTrimDrawerOpen
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Lucide.Scissors,
                                    contentDescription = "Trim Audio",
                                    tint = if (isTrimDrawerOpen) topAmbient else Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }

                            Box {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.14f))
                                        .clickable { showNowPlayingMenu = true },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Lucide.Ellipsis,
                                        contentDescription = "Track Options",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                DropdownMenu(
                                    expanded = showNowPlayingMenu,
                                    onDismissRequest = { showNowPlayingMenu = false },
                                    modifier = Modifier.background(Color(0xFF2C2C2E), RoundedCornerShape(14.dp))
                                ) {
                                    listOf(0.75f, 1.0f, 1.25f, 1.5f).forEach { spd ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = "Playback Speed: ${spd}x",
                                                    color = if (currentSpeed == spd) AppleMusicRedDark else Color.White,
                                                    fontSize = 13.5.sp,
                                                    fontWeight = if (currentSpeed == spd) FontWeight.SemiBold else FontWeight.Normal
                                                )
                                            },
                                            trailingIcon = if (currentSpeed == spd) {
                                                { Icon(Lucide.Check, null, tint = AppleMusicRedDark, modifier = Modifier.size(15.dp)) }
                                            } else null,
                                            onClick = {
                                                currentSpeed = spd
                                                previewPlayer.setPlaybackSpeed(spd)
                                                showNowPlayingMenu = false
                                            }
                                        )
                                    }
                                    HorizontalDivider(color = Color.White.copy(alpha = 0.12f), thickness = 0.5.dp)
                                    DropdownMenuItem(
                                        text = { Text("Import Audio File...", color = Color.White, fontSize = 13.5.sp) },
                                        leadingIcon = { Icon(Lucide.Folder, null, tint = AppleMusicRedDark, modifier = Modifier.size(16.dp)) },
                                        onClick = {
                                            showNowPlayingMenu = false
                                            customFilePickerLauncher.launch("audio/*")
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // 4. Apple Music Interactive Scrub Bar + Elapsed / -Remaining Time
                    val playFraction = (currentPlaybackSec / maxDuration).coerceIn(0f, 1f)
                    AppleSlimScrubber(
                        valueFraction = playFraction,
                        onValueChangeFraction = { f ->
                            val targetSec = f * maxDuration
                            currentPlaybackSec = targetSec
                            previewPlayer.seekTo((targetSec * 1000f).toLong())
                        },
                        onDragStart = { isScrubbing = true },
                        onDragEnd = { isScrubbing = false },
                        highlightStartFraction = if (isTrimDrawerOpen) trimStartSec / maxDuration else null,
                        highlightEndFraction = if (isTrimDrawerOpen) trimEndSec / maxDuration else null
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatAudioTime(currentPlaybackSec),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.62f),
                            fontFamily = InterFontFamily,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                        Text(
                            text = if (currentSpeed != 1.0f) "Local · ${currentSpeed}x" else "Local Audio",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.3.sp,
                            color = Color.White.copy(alpha = 0.45f),
                            fontFamily = InterFontFamily
                        )
                        val remainingSec = (maxDuration - currentPlaybackSec).coerceAtLeast(0f)
                        Text(
                            text = "-${formatAudioTime(remainingSec)}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.62f),
                            fontFamily = InterFontFamily,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }

                    Spacer(Modifier.height(22.dp))

                    // 5. Iconic Apple Music Large Transport Controls (Previous / Play-Pause / Next)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .clickable(
                                    role = Role.Button,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        skipToAdjacentTrack(-1)
                                    }
                                )
                                .semantics { contentDescription = "Previous track" },
                            contentAlignment = Alignment.Center
                        ) {
                            AppleSkipIcon(
                                forward = false,
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .clickable(
                                    role = Role.Button,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (isPlaying) {
                                            previewPlayer.pause()
                                            isPlaying = false
                                        } else {
                                            previewPlayer.play()
                                            isPlaying = true
                                        }
                                    }
                                )
                                .semantics { contentDescription = if (isPlaying) "Pause" else "Play" },
                            contentAlignment = Alignment.Center
                        ) {
                            ApplePlayPauseGlyph(
                                isPlaying = isPlaying,
                                tint = Color.White,
                                modifier = Modifier.size(46.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .clickable(
                                    role = Role.Button,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        skipToAdjacentTrack(1)
                                    }
                                )
                                .semantics { contentDescription = "Next track" },
                            contentAlignment = Alignment.Center
                        ) {
                            AppleSkipIcon(
                                forward = true,
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(22.dp))

                    // 6. Apple Music Volume Slider Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (playerVolume <= 0.01f) Lucide.VolumeX else Lucide.Volume1,
                            contentDescription = "Mute",
                            tint = Color.White.copy(alpha = 0.60f),
                            modifier = Modifier
                                .size(17.dp)
                                .clickable {
                                    playerVolume = if (playerVolume > 0.01f) 0f else 1f
                                    previewPlayer.volume = playerVolume
                                }
                        )
                        AppleSlimScrubber(
                            valueFraction = playerVolume,
                            onValueChangeFraction = { vol ->
                                playerVolume = vol.coerceIn(0f, 1f)
                                previewPlayer.volume = playerVolume
                            },
                            activeColor = Color.White.copy(alpha = 0.90f),
                            inactiveColor = Color.White.copy(alpha = 0.22f),
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Lucide.Volume2,
                            contentDescription = "Max Volume",
                            tint = Color.White.copy(alpha = 0.60f),
                            modifier = Modifier
                                .size(17.dp)
                                .clickable {
                                    playerVolume = 1f
                                    previewPlayer.volume = 1f
                                }
                        )
                    }

                    // 7. Collapsible Studio Trim Panel (Preserves Audio Trimmer for Video/Story Editor)
                    AnimatedVisibility(
                        visible = isTrimDrawerOpen,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White.copy(alpha = 0.09f))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Trim Segment",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    fontFamily = InterFontFamily
                                )
                                val selectedDuration = (trimEndSec - trimStartSec).coerceAtLeast(0.1f)
                                Text(
                                    text = "${formatPrecisionTime(trimStartSec)} – ${formatPrecisionTime(trimEndSec)} (${String.format(Locale.US, "%.1fs", selectedDuration)})",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppleMusicRedDark,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                            }

                            InteractiveAudioWaveform(
                                waveformBars = trackWaveform,
                                currentPlaybackSec = currentPlaybackSec,
                                maxDuration = maxDuration,
                                trimStartSec = trimStartSec,
                                trimEndSec = trimEndSec,
                                onSeek = { seekSec ->
                                    previewPlayer.seekTo((seekSec * 1000f).toLong())
                                }
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Start", fontSize = 11.5.sp, color = Color.White.copy(alpha = 0.65f), modifier = Modifier.width(34.dp))
                                Slider(
                                    value = trimStartSec,
                                    onValueChange = { newStart ->
                                        trimStartSec = min(newStart, trimEndSec - 0.5f)
                                        previewPlayer.seekTo((trimStartSec * 1000f).toLong())
                                    },
                                    valueRange = 0f..max(1f, maxDuration - 0.5f),
                                    modifier = Modifier.weight(1f),
                                    colors = SliderDefaults.colors(
                                        thumbColor = Color.White,
                                        activeTrackColor = AppleMusicRedDark,
                                        inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                                    )
                                )
                                Text(
                                    text = formatPrecisionTime(trimStartSec),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    modifier = Modifier.width(48.dp)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("End", fontSize = 11.5.sp, color = Color.White.copy(alpha = 0.65f), modifier = Modifier.width(34.dp))
                                Slider(
                                    value = trimEndSec,
                                    onValueChange = { newEnd ->
                                        trimEndSec = max(newEnd, trimStartSec + 0.5f)
                                    },
                                    valueRange = 0.5f..maxDuration,
                                    modifier = Modifier.weight(1f),
                                    colors = SliderDefaults.colors(
                                        thumbColor = Color.White,
                                        activeTrackColor = AppleMusicRedDark,
                                        inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                                    )
                                )
                                Text(
                                    text = formatPrecisionTime(trimEndSec),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    modifier = Modifier.width(48.dp)
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (videoDurationSec > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(AppleMusicRedDark.copy(alpha = 0.22f))
                                            .clickable {
                                                trimEndSec = min(maxDuration, trimStartSec + videoDurationSec)
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text("Fit (${videoDurationSec.toInt()}s)", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                                    }
                                }
                                listOf(
                                    "Intro 15s" to { trimStartSec = 0f; trimEndSec = min(maxDuration, 15f) },
                                    "Hook 30s" to {
                                        val mid = maxDuration / 2f
                                        trimStartSec = max(0f, mid - 15f)
                                        trimEndSec = min(maxDuration, mid + 15f)
                                    },
                                    "Full Track" to { trimStartSec = 0f; trimEndSec = maxDuration }
                                ).forEach { (label, action) ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color.White.copy(alpha = 0.12f))
                                            .clickable { action() }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = Color.White)
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White.copy(alpha = 0.14f))
                                        .clickable {
                                            isPreviewingTrimOnly = true
                                            previewPlayer.seekTo((trimStartSec * 1000f).toLong())
                                            previewPlayer.play()
                                            isPlaying = true
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isPreviewingTrimOnly && isPlaying) "Looping Trim" else "Preview Trim",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .height(42.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(AppleMusicRedDark)
                                        .clickable {
                                            try {
                                                previewPlayer.stop()
                                            } catch (_: Throwable) {}
                                            onAudioSelected(
                                                track.uri,
                                                track.title,
                                                track.durationSec,
                                                trimStartSec,
                                                trimEndSec
                                            )
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Use Trimmed Audio",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // 8. Apple Music Bottom Dock (Trim, Repeat Loop, Queue/Library List)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isTrimDrawerOpen) Color.White.copy(alpha = 0.22f) else Color.Transparent)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                isTrimDrawerOpen = !isTrimDrawerOpen
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Lucide.Scissors,
                            contentDescription = "Trim",
                            tint = if (isTrimDrawerOpen) Color.White else Color.White.copy(alpha = 0.65f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isRepeatEnabled) Color.White.copy(alpha = 0.22f) else Color.Transparent)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                isRepeatEnabled = !isRepeatEnabled
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Lucide.Repeat,
                            contentDescription = "Repeat Track",
                            tint = if (isRepeatEnabled) AppleMusicRedDark else Color.White.copy(alpha = 0.65f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                isNowPlayingExpanded = false
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Lucide.ListMusic,
                            contentDescription = "Library Queue",
                            tint = Color.White.copy(alpha = 0.65f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        } else {
            // ================================================================
            // APPLE MUSIC LIBRARY VIEW + FLOATING MINI PLAYER
            // ================================================================
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.92f)
                    .background(sheetSurface)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Top Grabber + Navigation Actions
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(top = 10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .width(36.dp)
                                .height(4.5.dp)
                                .clip(CircleShape)
                                .background(secondaryLabel.copy(alpha = 0.35f))
                        )

                        Spacer(Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { customFilePickerLauncher.launch("audio/*") }
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Lucide.Folder,
                                    contentDescription = "Browse Files",
                                    tint = appleAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Browse",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = appleAccent,
                                    fontFamily = InterFontFamily
                                )
                            }

                            Text(
                                text = "Done",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = appleAccent,
                                fontFamily = InterFontFamily,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onDismiss)
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                            )
                        }

                        Spacer(Modifier.height(6.dp))

                        // Apple Music Large Title
                        Text(
                            text = "Songs",
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.6).sp,
                            color = primaryLabel,
                            fontFamily = InterFontFamily
                        )

                        Text(
                            text = if (audioTracks.isEmpty()) "On This Device"
                            else "On This Device · ${filteredTracks.size} ${if (filteredTracks.size == 1) "Song" else "Songs"}",
                            fontSize = 13.sp,
                            color = secondaryLabel,
                            fontFamily = InterFontFamily
                        )

                        Spacer(Modifier.height(12.dp))

                        // iOS Search Field
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(groupedControlFill)
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Lucide.Search,
                                contentDescription = null,
                                tint = secondaryLabel,
                                modifier = Modifier.size(16.dp)
                            )
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = primaryLabel,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Normal,
                                    fontFamily = InterFontFamily
                                ),
                                cursorBrush = SolidColor(appleAccent),
                                decorationBox = { innerTextField ->
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = "Find in Songs",
                                            color = secondaryLabel,
                                            fontSize = 15.sp,
                                            fontFamily = InterFontFamily
                                        )
                                    }
                                    innerTextField()
                                }
                            )
                            if (searchQuery.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(secondaryLabel)
                                        .clickable { searchQuery = "" },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Lucide.X,
                                        contentDescription = "Clear",
                                        tint = sheetSurface,
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        // Authentic Apple Music Play & Shuffle Action Pair
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(secondarySurface)
                                    .clickable(enabled = filteredTracks.isNotEmpty()) {
                                        filteredTracks.firstOrNull()?.let {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            selectTrack(it, openNowPlaying = true)
                                        }
                                    },
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Lucide.Play,
                                    contentDescription = null,
                                    tint = appleAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Play",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = appleAccent,
                                    fontFamily = InterFontFamily
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(secondarySurface)
                                    .clickable(enabled = filteredTracks.isNotEmpty()) {
                                        if (filteredTracks.isNotEmpty()) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            selectTrack(filteredTracks.random(), openNowPlaying = true)
                                        }
                                    },
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Lucide.Shuffle,
                                    contentDescription = null,
                                    tint = appleAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Shuffle",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = appleAccent,
                                    fontFamily = InterFontFamily
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        // Compact Duration Filter Chips
                        val categoryTabs = listOf("All", "Short", "Standard", "Long")
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(categoryTabs) { tab ->
                                val isSelected = selectedCategoryTab == tab
                                val chipLabel = when (tab) {
                                    "Short" -> "< 30s"
                                    "Standard" -> "30s – 2m"
                                    "Long" -> "> 2m"
                                    else -> "All Songs"
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (isSelected) appleAccent else secondarySurface)
                                        .clickable { selectedCategoryTab = tab }
                                        .padding(horizontal = 13.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = chipLabel,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isSelected) Color.White else primaryLabel,
                                        fontFamily = InterFontFamily
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        if (!hasPermission) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(appleAccent.copy(alpha = 0.09f))
                                    .padding(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Allow Music Library Access",
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = primaryLabel
                                        )
                                        Text(
                                            text = "Grant audio permission to show songs saved on this device.",
                                            fontSize = 12.sp,
                                            color = secondaryLabel
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(secondarySurface)
                                                .clickable {
                                                    val intent = android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                        data = android.net.Uri.fromParts("package", context.packageName, null)
                                                        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    }
                                                    context.startActivity(intent)
                                                }
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text("Settings", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = primaryLabel)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(appleAccent)
                                                .clickable { permissionLauncher.launch(permissionString) }
                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text("Allow", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                        }
                    }

                    HorizontalDivider(thickness = 0.5.dp, color = dividerColor)

                    // Apple Music Song List
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        if (isLoadingTracks) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = appleAccent, modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                            }
                        } else if (filteredTracks.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(28.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Lucide.Music, null, tint = secondaryLabel, modifier = Modifier.size(34.dp))
                                    Text(
                                        text = if (searchQuery.isNotBlank()) "No results for \"$searchQuery\""
                                        else if (!hasPermission) "Tap Allow above or Browse to pick audio"
                                        else "No audio tracks found on device",
                                        fontSize = 14.sp,
                                        color = secondaryLabel,
                                        fontWeight = FontWeight.Medium,
                                        fontFamily = InterFontFamily
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    bottom = if (selectedTrack != null) 108.dp else 28.dp
                                )
                            ) {
                                itemsIndexed(filteredTracks, key = { _, item -> item.id }) { index, track ->
                                    val isSelected = selectedTrack?.id == track.id
                                    val isThisPlaying = isSelected && isPlaying
                                    var rowArt by remember(track.id) { mutableStateOf(TrackArtworkCache.getCached(track.id)) }
                                    LaunchedEffect(track.id) {
                                        if (rowArt == null) {
                                            rowArt = TrackArtworkCache.load(context, track)
                                        }
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                selectTrack(track, openNowPlaying = true)
                                            }
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            AppleMusicArtwork(
                                                track = track,
                                                artworkBitmap = rowArt,
                                                cornerRadius = 6.dp,
                                                iconSize = 22.dp,
                                                isDark = isDark,
                                                modifier = Modifier.size(48.dp)
                                            )
                                            if (isSelected) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(Color.Black.copy(alpha = 0.45f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    MiniPlayingEqualizer(
                                                        isPlaying = isThisPlaying,
                                                        barColor = Color.White
                                                    )
                                                }
                                            }
                                        }

                                        Spacer(Modifier.width(12.dp))

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = track.title,
                                                fontSize = 15.5.sp,
                                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                                color = if (isSelected) appleAccent else primaryLabel,
                                                fontFamily = InterFontFamily,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (track.album.isNotBlank()) "${track.artist} · ${track.album}" else "${track.artist} · ${track.formattedDuration}",
                                                fontSize = 13.sp,
                                                color = secondaryLabel,
                                                fontFamily = InterFontFamily,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Spacer(Modifier.width(8.dp))

                                        Text(
                                            text = track.formattedDuration,
                                            fontSize = 12.5.sp,
                                            color = secondaryLabel,
                                            fontFamily = InterFontFamily,
                                            style = TextStyle(fontFeatureSettings = "tnum")
                                        )
                                    }

                                    if (index < filteredTracks.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 76.dp, end = 16.dp),
                                            thickness = 0.5.dp,
                                            color = dividerColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Floating Apple Music MiniPlayer Pill (docked cleanly at bottom when minimized from Now Playing)
                androidx.compose.animation.AnimatedVisibility(
                    visible = selectedTrack != null,
                    enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    selectedTrack?.let { track ->
                        var miniArt by remember(track.id) { mutableStateOf(TrackArtworkCache.getCached(track.id)) }
                        LaunchedEffect(track.id) {
                            if (miniArt == null) {
                                miniArt = TrackArtworkCache.load(context, track)
                            }
                        }
                        val miniBg = if (isDark) Color(0xFF28282B) else Color(0xFFFDFDFE)
                        val progressRatio = (currentPlaybackSec / track.durationSec.coerceAtLeast(1f)).coerceIn(0f, 1f)

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = miniBg.copy(alpha = 0.96f),
                            shadowElevation = 12.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    0.5.dp,
                                    if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f),
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { isNowPlayingExpanded = true }
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AppleMusicArtwork(
                                        track = track,
                                        artworkBitmap = miniArt,
                                        cornerRadius = 6.dp,
                                        iconSize = 18.dp,
                                        isDark = isDark,
                                        modifier = Modifier.size(40.dp)
                                    )

                                    Spacer(Modifier.width(10.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = track.title,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = primaryLabel,
                                            fontFamily = InterFontFamily,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = track.artist,
                                            fontSize = 12.sp,
                                            color = secondaryLabel,
                                            fontFamily = InterFontFamily,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .clickable(role = Role.Button) {
                                                if (isPlaying) {
                                                    previewPlayer.pause()
                                                    isPlaying = false
                                                } else {
                                                    previewPlayer.play()
                                                    isPlaying = true
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        ApplePlayPauseGlyph(
                                            isPlaying = isPlaying,
                                            tint = primaryLabel,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .clickable(role = Role.Button) { skipToAdjacentTrack(1) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AppleSkipIcon(
                                            forward = true,
                                            tint = primaryLabel,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    Spacer(Modifier.width(4.dp))

                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(appleAccent)
                                            .clickable {
                                                try {
                                                    previewPlayer.stop()
                                                } catch (_: Throwable) {}
                                                onAudioSelected(
                                                    track.uri,
                                                    track.title,
                                                    track.durationSec,
                                                    trimStartSec,
                                                    trimEndSec
                                                )
                                            }
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Use",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White,
                                            fontFamily = InterFontFamily
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(2.dp)
                                        .background(dividerColor.copy(alpha = 0.4f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(progressRatio)
                                            .background(appleAccent)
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
