package com.chroma.studio.ui.screens

import android.net.Uri
import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.chroma.studio.ui.components.AppleJellySlider
import com.chroma.studio.ui.components.ApplePrimaryButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.chroma.studio.model.FlashRemixConfig
import com.chroma.studio.model.FlashRemixMode
import com.chroma.studio.ui.components.ConfigureDialogEdgeToEdge
import com.chroma.studio.ui.theme.LocalOscellionColors
import com.chroma.studio.utils.GreenScreenSelfieSegmenter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import com.composables.icons.lucide.ArrowLeftRight
import com.composables.icons.lucide.ArrowUpDown
import com.composables.icons.lucide.Columns2
import com.composables.icons.lucide.Layers
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Mic
import com.composables.icons.lucide.Sparkles
import com.composables.icons.lucide.Volume2
import kotlin.math.roundToInt

/**
 * Interactive Remix Layout & Audio Mixer banner embedded beneath the top bar inside
 * [FinalCutProVideoEditorScreen] whenever editing a Flash Remix.
 */
@Composable
fun FcpRemixToolbarBanner(
    remixConfig: FlashRemixConfig,
    onUpdateConfig: (FlashRemixConfig) -> Unit,
    onOpenAudioMixer: () -> Unit
) {
    val colors = LocalOscellionColors.current
    val creatorLabel = remixConfig.sourceAuthorUsername.ifBlank { "creator" }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0A84FF).copy(alpha = 0.12f))
            .border(0.75.dp, Color(0xFF0A84FF).copy(alpha = 0.28f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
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
                Icon(
                    imageVector = Lucide.Sparkles,
                    contentDescription = null,
                    tint = Color(0xFF0A84FF),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "${remixConfig.mode.displayLabel} · @$creatorLabel",
                    color = colors.primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.primary.copy(alpha = 0.16f))
                    .clickable(onClick = onOpenAudioMixer)
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Lucide.Volume2,
                    contentDescription = "Audio Mixer",
                    tint = colors.primary,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "Mixer",
                    color = colors.primary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (remixConfig.mode.isSimultaneousSplitOrOverlay) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RemixLayoutChip(
                    label = "Side",
                    icon = Lucide.Columns2,
                    selected = remixConfig.mode == FlashRemixMode.SIDE_BY_SIDE,
                    onClick = { onUpdateConfig(remixConfig.copy(mode = FlashRemixMode.SIDE_BY_SIDE)) }
                )
                RemixLayoutChip(
                    label = "Stack",
                    icon = Lucide.ArrowUpDown,
                    selected = remixConfig.mode == FlashRemixMode.TOP_BOTTOM,
                    onClick = { onUpdateConfig(remixConfig.copy(mode = FlashRemixMode.TOP_BOTTOM)) }
                )
                RemixLayoutChip(
                    label = "React PiP",
                    icon = Lucide.Layers,
                    selected = remixConfig.mode == FlashRemixMode.PIP_REACT,
                    onClick = { onUpdateConfig(remixConfig.copy(mode = FlashRemixMode.PIP_REACT)) }
                )
                RemixLayoutChip(
                    label = "Green",
                    icon = Lucide.Sparkles,
                    selected = remixConfig.mode == FlashRemixMode.GREEN_SCREEN,
                    onClick = { onUpdateConfig(remixConfig.copy(mode = FlashRemixMode.GREEN_SCREEN)) }
                )
                RemixLayoutChip(
                    label = if (remixConfig.swapPanels) "Swapped" else "Swap",
                    icon = Lucide.ArrowLeftRight,
                    selected = remixConfig.swapPanels,
                    onClick = { onUpdateConfig(remixConfig.copy(swapPanels = !remixConfig.swapPanels)) }
                )
                if (remixConfig.mode == FlashRemixMode.SIDE_BY_SIDE || remixConfig.mode == FlashRemixMode.TOP_BOTTOM) {
                    RemixLayoutChip(
                        label = if (remixConfig.fitInsteadOfCrop) "Fit" else "Fill",
                        icon = null,
                        selected = remixConfig.fitInsteadOfCrop,
                        onClick = {
                            onUpdateConfig(remixConfig.copy(fitInsteadOfCrop = !remixConfig.fitInsteadOfCrop))
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun RemixLayoutChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalOscellionColors.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) colors.primary else colors.cardSurfaceElevated)
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) colors.onPrimary else colors.textMain,
                modifier = Modifier.size(12.dp)
            )
        }
        Text(
            text = label,
            color = if (selected) colors.onPrimary else colors.textMain,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/**
 * Synchronized Dual-Stream Preview Stage inside [FinalCutProVideoEditorScreen] that mirrors the
 * exact FFmpeg layout output (`SIDE_BY_SIDE`, `TOP_BOTTOM`, draggable `PIP_REACT`, `SEQUENCE_AFTER`,
 * or `STITCH`) and lets users reposition PiP bubbles directly on the canvas.
 */
@Composable
fun FcpRemixPreviewStage(
    remixConfig: FlashRemixConfig,
    isPlaying: Boolean,
    creatorCurrentTimeSec: Float,
    creatorDurationSec: Float,
    onUpdateConfig: (FlashRemixConfig) -> Unit,
    creatorPrimaryUri: Uri? = null,
    creatorContent: @Composable (Modifier) -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    val referencePlayer = remember(remixConfig.sourceLocalVideoUri) {
        ExoPlayer.Builder(context).build().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                false
            )
            setMediaItem(MediaItem.fromUri(Uri.parse(remixConfig.sourceLocalVideoUri)))
            repeatMode = if (remixConfig.mode.isSimultaneousSplitOrOverlay && remixConfig.loopOriginalToMatchCreator) {
                Player.REPEAT_MODE_ONE
            } else {
                Player.REPEAT_MODE_OFF
            }
            prepare()
        }
    }

    DisposableEffect(referencePlayer) {
        onDispose { referencePlayer.release() }
    }

    LaunchedEffect(remixConfig.originalAudioVolume, remixConfig.sourceHasAudio) {
        referencePlayer.volume = if (remixConfig.sourceHasAudio) {
            remixConfig.originalAudioVolume.coerceIn(0f, 1f)
        } else 0f
    }

    LaunchedEffect(
        isPlaying,
        remixConfig.mode,
        remixConfig.stitchTrimStartMs,
        remixConfig.stitchTrimEndMs,
        remixConfig.loopOriginalToMatchCreator
    ) {
        referencePlayer.repeatMode = if (remixConfig.mode.isSimultaneousSplitOrOverlay && remixConfig.loopOriginalToMatchCreator) {
            Player.REPEAT_MODE_ONE
        } else {
            Player.REPEAT_MODE_OFF
        }
        val durMs = remixConfig.sourceDurationMs
            .coerceAtLeast(referencePlayer.duration.takeIf { it > 0L } ?: 1L)
        if (isPlaying) {
            if (remixConfig.mode == FlashRemixMode.STITCH) {
                val sMs = remixConfig.stitchTrimStartMs.coerceAtLeast(0L)
                val eMs = remixConfig.stitchTrimEndMs.coerceAtLeast(sMs + 500L)
                referencePlayer.seekTo(sMs)
                referencePlayer.playWhenReady = true
                while (isActive) {
                    if (referencePlayer.currentPosition >= eMs || referencePlayer.currentPosition < (sMs - 150L).coerceAtLeast(0L)) {
                        referencePlayer.seekTo(sMs)
                    }
                    delay(50L)
                }
            } else {
                val rawTarget = (creatorCurrentTimeSec * 1000f).toLong().coerceAtLeast(0L)
                val targetPos = if (remixConfig.loopOriginalToMatchCreator) (rawTarget % durMs) else rawTarget.coerceAtMost(durMs)
                if (kotlin.math.abs(referencePlayer.currentPosition - targetPos) > 350L) {
                    referencePlayer.seekTo(targetPos)
                }
                referencePlayer.playWhenReady = remixConfig.loopOriginalToMatchCreator || rawTarget < durMs
            }
        } else {
            referencePlayer.playWhenReady = false
        }
    }

    LaunchedEffect(creatorCurrentTimeSec, isPlaying, remixConfig.mode, remixConfig.loopOriginalToMatchCreator) {
        if (!isPlaying && remixConfig.mode.isSimultaneousSplitOrOverlay) {
            val durMs = remixConfig.sourceDurationMs
                .coerceAtLeast(referencePlayer.duration.takeIf { it > 0L } ?: 1L)
            val rawTarget = (creatorCurrentTimeSec * 1000f).toLong().coerceAtLeast(0L)
            val targetPos = if (remixConfig.loopOriginalToMatchCreator) (rawTarget % durMs) else rawTarget.coerceAtMost(durMs)
            if (kotlin.math.abs(referencePlayer.currentPosition - targetPos) > 250L) {
                referencePlayer.seekTo(targetPos)
            }
        }
    }

    val referenceSurface: @Composable (Modifier) -> Unit = { mod ->
        AndroidView(
            factory = { ctx ->
                TextureView(ctx).also { tv ->
                    referencePlayer.setVideoTextureView(tv)
                }
            },
            onRelease = { tv ->
                runCatching { referencePlayer.clearVideoTextureView(tv) }
            },
            modifier = mod
        )
    }

    when (remixConfig.mode) {
        FlashRemixMode.SIDE_BY_SIDE -> {
            Row(modifier = Modifier.fillMaxSize()) {
                if (remixConfig.swapPanels) {
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        creatorContent(Modifier.fillMaxSize())
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        referenceSurface(Modifier.fillMaxSize())
                    }
                } else {
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        referenceSurface(Modifier.fillMaxSize())
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        creatorContent(Modifier.fillMaxSize())
                    }
                }
            }
        }

        FlashRemixMode.TOP_BOTTOM -> {
            Column(modifier = Modifier.fillMaxSize()) {
                if (remixConfig.swapPanels) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        creatorContent(Modifier.fillMaxSize())
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        referenceSurface(Modifier.fillMaxSize())
                    }
                } else {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        referenceSurface(Modifier.fillMaxSize())
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        creatorContent(Modifier.fillMaxSize())
                    }
                }
            }
        }

        FlashRemixMode.GREEN_SCREEN -> {
            val subjectUri = if (remixConfig.swapPanels) {
                Uri.parse(remixConfig.sourceLocalVideoUri)
            } else {
                creatorPrimaryUri
            }
            var cutoutMaskImage by remember(subjectUri) { mutableStateOf<ImageBitmap?>(null) }
            LaunchedEffect(subjectUri) {
                cutoutMaskImage = null
                val targetUri = subjectUri ?: return@LaunchedEffect
                val bmp = withContext(Dispatchers.Default) {
                    var tempCopy: File? = null
                    val file = if (targetUri.scheme == "file" && !targetUri.path.isNullOrBlank()) {
                        File(targetUri.path!!).takeIf { it.exists() && it.length() > 0L }
                    } else {
                        val tmp = File(context.cacheDir, "fcp_gs_prev_${targetUri.hashCode()}.tmp")
                        val ok = runCatching {
                            context.contentResolver.openInputStream(targetUri)?.use { inp ->
                                FileOutputStream(tmp).use { out -> inp.copyTo(out) }
                            }
                            tmp.exists() && tmp.length() > 0L
                        }.getOrDefault(false)
                        if (ok) { tempCopy = tmp; tmp } else { tmp.delete(); null }
                    }
                    try {
                        file?.let { GreenScreenSelfieSegmenter.createPreviewAlphaMaskBitmap(it, 270, 480) }
                    } finally {
                        tempCopy?.delete()
                    }
                }
                cutoutMaskImage = bmp?.asImageBitmap()
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                if (remixConfig.swapPanels) {
                    creatorContent(Modifier.fillMaxSize())
                } else {
                    referenceSurface(Modifier.fillMaxSize())
                }
                val maskImg = cutoutMaskImage
                val fgMod = if (maskImg != null) {
                    Modifier
                        .align(Alignment.BottomCenter)
                        .size(width = maxWidth * 0.62f, height = maxHeight * 0.62f)
                        .zIndex(28f)
                        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                        .drawWithContent {
                            drawContent()
                            drawImage(
                                image = maskImg,
                                dstSize = IntSize(
                                    size.width.roundToInt().coerceAtLeast(1),
                                    size.height.roundToInt().coerceAtLeast(1)
                                ),
                                blendMode = BlendMode.DstIn
                            )
                        }
                } else {
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp)
                        .size(width = maxWidth * 0.62f, height = maxHeight * 0.62f)
                        .zIndex(28f)
                        .clip(RoundedCornerShape(topStart = 96.dp, topEnd = 96.dp, bottomStart = 20.dp, bottomEnd = 20.dp))
                        .border(1.5.dp, Color(0xFF32D74B).copy(alpha = 0.85f), RoundedCornerShape(topStart = 96.dp, topEnd = 96.dp, bottomStart = 20.dp, bottomEnd = 20.dp))
                }
                Box(modifier = fgMod) {
                    if (remixConfig.swapPanels) {
                        referenceSurface(Modifier.fillMaxSize())
                    } else {
                        creatorContent(Modifier.fillMaxSize())
                    }
                }
            }
        }

        FlashRemixMode.PIP_REACT -> {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val containerW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
                val containerH = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
                val bubbleScale = remixConfig.pipScale.coerceIn(0.18f, 0.48f)
                val pipW = containerW * bubbleScale
                val pipH = containerH * bubbleScale
                val maxOffsetX = (containerW - pipW).coerceAtLeast(1f)
                val maxOffsetY = (containerH - pipH).coerceAtLeast(1f)
                val xPx = (remixConfig.pipNormalizedX.coerceIn(0f, 1f) * maxOffsetX).roundToInt()
                val yPx = (remixConfig.pipNormalizedY.coerceIn(0f, 1f) * maxOffsetY).roundToInt()
                val pipShape = if (remixConfig.pipShape == "circle") CircleShape else RoundedCornerShape(14.dp)
                val latestCfg by rememberUpdatedState(remixConfig)
                val latestMaxOffsetX by rememberUpdatedState(maxOffsetX)
                val latestMaxOffsetY by rememberUpdatedState(maxOffsetY)
                val latestOnUpdate by rememberUpdatedState(onUpdateConfig)

                if (remixConfig.swapPanels) {
                    creatorContent(Modifier.fillMaxSize())
                } else {
                    referenceSurface(Modifier.fillMaxSize())
                }

                Box(
                    modifier = Modifier
                        .offset { IntOffset(xPx, yPx) }
                        .size(width = maxWidth * bubbleScale, height = maxHeight * bubbleScale)
                        .zIndex(28f)
                        .clip(pipShape)
                        .border(1.5.dp, Color.White.copy(alpha = 0.85f), pipShape)
                        .pointerInput(Unit) {
                            var dragXPx = 0f
                            var dragYPx = 0f
                            detectDragGestures(
                                onDragStart = {
                                    val cfg = latestCfg
                                    dragXPx = cfg.pipNormalizedX.coerceIn(0f, 1f) * latestMaxOffsetX
                                    dragYPx = cfg.pipNormalizedY.coerceIn(0f, 1f) * latestMaxOffsetY
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragXPx = (dragXPx + dragAmount.x).coerceIn(0f, latestMaxOffsetX)
                                    dragYPx = (dragYPx + dragAmount.y).coerceIn(0f, latestMaxOffsetY)
                                    val nextX = (dragXPx / latestMaxOffsetX).coerceIn(0f, 1f)
                                    val nextY = (dragYPx / latestMaxOffsetY).coerceIn(0f, 1f)
                                    latestOnUpdate(latestCfg.copy(pipNormalizedX = nextX, pipNormalizedY = nextY))
                                }
                            )
                        }
                ) {
                    if (remixConfig.swapPanels) {
                        referenceSurface(Modifier.fillMaxSize())
                    } else {
                        creatorContent(Modifier.fillMaxSize())
                    }
                }
            }
        }

        FlashRemixMode.SEQUENCE_AFTER,
        FlashRemixMode.STITCH -> {
            val hookSec = if (remixConfig.mode == FlashRemixMode.STITCH) {
                (remixConfig.stitchTrimEndMs - remixConfig.stitchTrimStartMs).coerceIn(1_000L, 5_000L) / 1000f
            } else {
                (remixConfig.sourceDurationMs.coerceAtLeast(1_000L) / 1000f)
            }
            Box(modifier = Modifier.fillMaxSize()) {
                creatorContent(Modifier.fillMaxSize())
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(width = 76.dp, height = 122.dp)
                        .zIndex(26f)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                        .background(Color.Black)
                ) {
                    referenceSurface(Modifier.fillMaxSize())
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.65f))
                            .padding(vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (remixConfig.mode == FlashRemixMode.STITCH) {
                                String.format(java.util.Locale.US, "Hook %.1fs", hookSec)
                            } else {
                                "1st Clip"
                            },
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        FlashRemixMode.AUDIO_ONLY -> {
            creatorContent(Modifier.fillMaxSize())
        }
    }
}

/**
 * Dual-track Remix Volume Mixer balancing Original Flash audio vs Creator Mic audio
 * (plus PiP bubble shape/size controls for Reaction mode).
 */
@Composable
fun FcpRemixAudioMixerDialog(
    remixConfig: FlashRemixConfig,
    onUpdateConfig: (FlashRemixConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalOscellionColors.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        ConfigureDialogEdgeToEdge(isDark = colors.isDark, isBottomSheet = true)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                color = colors.cardSurfaceElevated
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Remix Audio & Layout",
                        color = colors.textMain,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                                    imageVector = Lucide.Volume2,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Original Flash Audio",
                                    color = colors.textMain,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = "${(remixConfig.originalAudioVolume * 100).roundToInt()}%",
                                color = colors.textMuted,
                                fontSize = 12.sp
                            )
                        }
                        AppleJellySlider(
                            value = remixConfig.originalAudioVolume,
                            onValueChange = { v ->
                                onUpdateConfig(remixConfig.copy(originalAudioVolume = v))
                            },
                            valueRange = 0f..1.5f,
                            enabled = remixConfig.sourceHasAudio,
                            activeColor = colors.appleBlue,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                                    imageVector = Lucide.Mic,
                                    contentDescription = null,
                                    tint = Color(0xFF30D158),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Your Mic Audio",
                                    color = colors.textMain,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = "${(remixConfig.creatorMicVolume * 100).roundToInt()}%",
                                color = colors.textMuted,
                                fontSize = 12.sp
                            )
                        }
                        AppleJellySlider(
                            value = remixConfig.creatorMicVolume,
                            onValueChange = { v ->
                                onUpdateConfig(remixConfig.copy(creatorMicVolume = v))
                            },
                            valueRange = 0f..1.5f,
                            activeColor = Color(0xFF34C759),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (remixConfig.mode == FlashRemixMode.PIP_REACT) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Reaction Bubble Style",
                                color = colors.textMain,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val isCircle = remixConfig.pipShape == "circle"
                                listOf("rounded" to "Rounded", "circle" to "Circle").forEach { (key, label) ->
                                    val active = remixConfig.pipShape == key
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (active) colors.primary else colors.cardSurface)
                                            .clickable { onUpdateConfig(remixConfig.copy(pipShape = key)) }
                                            .padding(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (active) colors.onPrimary else colors.textMain,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.cardSurface)
                                        .clickable {
                                            val nextScale = if (remixConfig.pipScale > 0.36f) 0.24f else if (remixConfig.pipScale < 0.28f) 0.32f else 0.42f
                                            onUpdateConfig(remixConfig.copy(pipScale = nextScale))
                                        }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "Size ${(remixConfig.pipScale * 100).roundToInt()}%",
                                        color = colors.textMain,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    ApplePrimaryButton(
                        text = "Done",
                        onClick = onDismiss,
                        height = 44.dp,
                        cornerRadius = 12.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
