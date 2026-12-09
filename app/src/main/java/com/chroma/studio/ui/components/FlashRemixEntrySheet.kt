package com.chroma.studio.ui.components

import android.view.TextureView
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import coil.compose.AsyncImage
import com.chroma.studio.model.FlashRemixConfig
import com.chroma.studio.model.FlashRemixMode
import com.chroma.studio.model.FlashRemixPolicy
import com.chroma.studio.model.FlashVideo
import com.chroma.studio.ui.theme.LocalOscellionColors
import com.chroma.studio.utils.VideoProcessor
import com.composables.icons.lucide.ArrowUpDown
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.ChevronsRight
import com.composables.icons.lucide.Columns2
import com.composables.icons.lucide.Layers
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Music
import com.composables.icons.lucide.Pause
import com.composables.icons.lucide.Play
import com.composables.icons.lucide.Scissors
import com.composables.icons.lucide.Sparkles
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToLong

private data class RemixOptionCardModel(
    val mode: FlashRemixMode,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accentColor: Color,
    val enabled: Boolean
)

/**
 * Unified Instagram Reels Remix & TikTok Duet/Stitch entry sheet shown when tapping Remix
 * on a Flash video. Handles mode selection, visual MP4 pre-caching, inline 1s-5s Stitch hook
 * trimming, and fallback to Audio-Only Remix.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlashRemixEntrySheet(
    sourceVideo: FlashVideo,
    onStartVisualRemix: (FlashRemixConfig, VideoProcessor.FlashRemixSourcePrepared) -> Unit,
    onStartAudioRemix: () -> Unit,
    onViewExistingRemixes: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val colors = LocalOscellionColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val screenHeightDp = LocalConfiguration.current.screenHeightDp

    var preparedSource by remember(sourceVideo.id) {
        mutableStateOf<VideoProcessor.FlashRemixSourcePrepared?>(null)
    }
    var isPreparingMode by remember(sourceVideo.id) { mutableStateOf<FlashRemixMode?>(null) }
    var stitchModeActive by remember(sourceVideo.id) { mutableStateOf(false) }

    val allowVisual = FlashRemixPolicy.canVisualRemix(sourceVideo)
    val allowStitch = FlashRemixPolicy.canStitchRemix(sourceVideo)
    val allowAudio = FlashRemixPolicy.canAudioRemix(sourceVideo)

    val optionCards = remember(allowVisual, allowStitch, allowAudio) {
        listOf(
            RemixOptionCardModel(
                mode = FlashRemixMode.SIDE_BY_SIDE,
                title = "Side by Side",
                subtitle = "Split screen Duet",
                icon = Lucide.Columns2,
                accentColor = Color(0xFF0A84FF),
                enabled = allowVisual
            ),
            RemixOptionCardModel(
                mode = FlashRemixMode.TOP_BOTTOM,
                title = "Top & Bottom",
                subtitle = "Stacked follow-along",
                icon = Lucide.ArrowUpDown,
                accentColor = Color(0xFF30D158),
                enabled = allowVisual
            ),
            RemixOptionCardModel(
                mode = FlashRemixMode.PIP_REACT,
                title = "Reaction (PiP)",
                subtitle = "Floating cam bubble",
                icon = Lucide.Layers,
                accentColor = Color(0xFFBF5AF2),
                enabled = allowVisual
            ),
            RemixOptionCardModel(
                mode = FlashRemixMode.GREEN_SCREEN,
                title = "Green Screen",
                subtitle = "Selfie over original",
                icon = Lucide.Sparkles,
                accentColor = Color(0xFF32D74B),
                enabled = allowVisual
            ),
            RemixOptionCardModel(
                mode = FlashRemixMode.SEQUENCE_AFTER,
                title = "After Original",
                subtitle = "Add your clip next",
                icon = Lucide.ChevronsRight,
                accentColor = Color(0xFFFF9F0A),
                enabled = allowVisual
            ),
            RemixOptionCardModel(
                mode = FlashRemixMode.STITCH,
                title = "Stitch (1s–5s)",
                subtitle = "Clip hook & reply",
                icon = Lucide.Scissors,
                accentColor = Color(0xFFFF375F),
                enabled = allowStitch
            ),
            RemixOptionCardModel(
                mode = FlashRemixMode.AUDIO_ONLY,
                title = "Use Audio",
                subtitle = "Record with sound",
                icon = Lucide.Music,
                accentColor = Color(0xFF64D2FF),
                enabled = allowAudio
            )
        )
    }

    fun launchVisualMode(mode: FlashRemixMode) {
        if (isPreparingMode != null) return
        if (mode == FlashRemixMode.AUDIO_ONLY) {
            onStartAudioRemix()
            return
        }
        isPreparingMode = mode
        scope.launch {
            val source = preparedSource ?: VideoProcessor.prepareFlashRemixSource(context, sourceVideo)
            preparedSource = source
            isPreparingMode = null
            if (source == null) {
                ToastManager.showToast("Could not download this Flash video for remix")
                return@launch
            }
            if (mode == FlashRemixMode.STITCH) {
                stitchModeActive = true
            } else {
                val cfg = buildBaseRemixConfig(sourceVideo, source, mode)
                onStartVisualRemix(cfg, source)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        ConfigureDialogEdgeToEdge(
            isDark = colors.isDark,
            isBottomSheet = true
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.56f))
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
                    .heightIn(max = (screenHeightDp * 0.90f).dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = colors.cardSurfaceElevated,
                tonalElevation = 0.dp,
                shadowElevation = 18.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(bottom = 18.dp)
                ) {
                    // Drag handle
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, bottom = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(38.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(colors.textMuted.copy(alpha = 0.35f))
                        )
                    }

                    AnimatedContent(
                        targetState = stitchModeActive && preparedSource != null,
                        label = "FlashRemixEntryTransition"
                    ) { isStitchStep ->
                        if (!isStitchStep) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Remix Flash",
                                            color = colors.textMain,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        val handle = sourceVideo.authorUsername.ifBlank {
                                            sourceVideo.authorDisplayName.ifBlank { "creator" }
                                        }
                                        Text(
                                            text = "Featuring @$handle",
                                            color = colors.textMuted,
                                            fontSize = 12.sp
                                        )
                                    }

                                    if (sourceVideo.remixCount > 0 && onViewExistingRemixes != null) {
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(colors.primary.copy(alpha = 0.14f))
                                                .clickable(onClick = onViewExistingRemixes)
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "${sourceVideo.remixCount} remix${if (sourceVideo.remixCount == 1) "" else "es"}",
                                                color = colors.primary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Icon(
                                                imageVector = Lucide.ChevronRight,
                                                contentDescription = null,
                                                tint = colors.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }

                                    IconButton(
                                        onClick = onDismiss,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(colors.cardSurface)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Close",
                                            tint = colors.textMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                // Original Flash summary card
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(colors.cardSurface)
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    AsyncImage(
                                        model = sourceVideo.thumbnailUrl.ifBlank { sourceVideo.authorAvatarUrl },
                                        contentDescription = sourceVideo.caption,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(width = 46.dp, height = 62.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(colors.inputBg)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = sourceVideo.caption.ifBlank { "Flash Video" },
                                            color = colors.textMain,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        val audioSummary = sourceVideo.musicTitle?.takeIf { it.isNotBlank() }
                                            ?: "Original audio · @${sourceVideo.authorUsername.ifBlank { "creator" }}"
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Lucide.Music,
                                                contentDescription = null,
                                                tint = colors.primary,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = audioSummary,
                                                color = colors.textMuted,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                // Layout / Mode selector grid
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(2),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(bottom = 4.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(optionCards, key = { it.mode.name }) { card ->
                                        val loadingThis = isPreparingMode == card.mode
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(15.dp))
                                                .background(
                                                    if (card.enabled) {
                                                        colors.cardSurface
                                                    } else {
                                                        colors.cardSurface.copy(alpha = 0.45f)
                                                    }
                                                )
                                                .border(
                                                    width = 1.dp,
                                                    color = if (loadingThis) colors.primary else colors.cardBorderSubtle,
                                                    shape = RoundedCornerShape(15.dp)
                                                )
                                                .clickable(enabled = card.enabled && isPreparingMode == null) {
                                                    launchVisualMode(card.mode)
                                                }
                                                .padding(13.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(card.accentColor.copy(alpha = 0.15f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (loadingThis) {
                                                        CircularProgressIndicator(
                                                            modifier = Modifier.size(18.dp),
                                                            strokeWidth = 2.dp,
                                                            color = card.accentColor
                                                        )
                                                    } else {
                                                        Icon(
                                                            imageVector = card.icon,
                                                            contentDescription = card.title,
                                                            tint = if (card.enabled) {
                                                                card.accentColor
                                                            } else {
                                                                colors.textMuted.copy(alpha = 0.5f)
                                                            },
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Column {
                                                Text(
                                                    text = card.title,
                                                    color = if (card.enabled) {
                                                        colors.textMain
                                                    } else {
                                                        colors.textMuted.copy(alpha = 0.55f)
                                                    },
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = if (loadingThis) {
                                                        "Preparing video..."
                                                    } else if (!card.enabled) {
                                                        "Disabled by creator"
                                                    } else {
                                                        card.subtitle
                                                    },
                                                    color = colors.textMuted,
                                                    fontSize = 11.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            StitchHookTrimmerStep(
                                source = preparedSource!!,
                                onBack = { stitchModeActive = false },
                                onConfirm = { startMs, endMs ->
                                    val cfg = buildBaseRemixConfig(
                                        sourceVideo = sourceVideo,
                                        source = preparedSource!!,
                                        mode = FlashRemixMode.STITCH,
                                        stitchStartMs = startMs,
                                        stitchEndMs = endMs
                                    )
                                    onStartVisualRemix(cfg, preparedSource!!)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StitchHookTrimmerStep(
    source: VideoProcessor.FlashRemixSourcePrepared,
    onBack: () -> Unit,
    onConfirm: (startMs: Long, endMs: Long) -> Unit
) {
    val colors = LocalOscellionColors.current
    val context = LocalContext.current

    val totalMs = source.durationMs.coerceAtLeast(FlashRemixPolicy.MIN_STITCH_DURATION_MS)
    val maxWindowMs = FlashRemixPolicy.MAX_STITCH_DURATION_MS.coerceAtMost(totalMs)
    val initialClamped = FlashRemixPolicy.clampStitchWindow(totalMs, 0L, maxWindowMs)

    var trimStartMs by remember(source.localVideoUri) { mutableLongStateOf(initialClamped.first) }
    var trimEndMs by remember(source.localVideoUri) { mutableLongStateOf(initialClamped.second) }
    var isPlaying by remember { mutableStateOf(true) }

    val exoPlayer = remember(source.localVideoUri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(source.localVideoUri))
            prepare()
            playWhenReady = true
            repeatMode = Player.REPEAT_MODE_OFF
        }
    }

    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer.release() }
    }

    LaunchedEffect(trimStartMs, trimEndMs, isPlaying) {
        exoPlayer.playWhenReady = isPlaying
        if (exoPlayer.currentPosition !in trimStartMs..trimEndMs) {
            exoPlayer.seekTo(trimStartMs)
        }
        while (isPlaying) {
            if (exoPlayer.currentPosition >= trimEndMs) {
                exoPlayer.seekTo(trimStartMs)
            }
            delay(60L)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(colors.cardSurface)
            ) {
                Icon(
                    imageVector = Lucide.ChevronLeft,
                    contentDescription = "Back",
                    tint = colors.textMain,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Trim Stitch Clip",
                    color = colors.textMain,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Select 1s to 5s to play before your reply",
                    color = colors.textMuted,
                    fontSize = 12.sp
                )
            }
            val selectedSec = ((trimEndMs - trimStartMs).coerceAtLeast(0L) / 1000f)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(Color(0xFFFF375F).copy(alpha = 0.16f))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = String.format(Locale.US, "%.1fs", selectedSec),
                    color = Color(0xFFFF375F),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Video Preview Box
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.Black)
                .clickable { isPlaying = !isPlaying },
            contentAlignment = Alignment.Center
        ) {
            AndroidView(
                factory = { ctx ->
                    TextureView(ctx).also { tv ->
                        exoPlayer.setVideoTextureView(tv)
                    }
                },
                modifier = Modifier
                    .aspectRatio(9f / 16f)
                    .fillMaxSize()
            )

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Lucide.Pause else Lucide.Play,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // 1s-5s Clamped RangeSlider
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Start: ${formatStitchMs(trimStartMs)}",
                    color = colors.textMuted,
                    fontSize = 11.sp
                )
                Text(
                    text = "End: ${formatStitchMs(trimEndMs)}",
                    color = colors.textMuted,
                    fontSize = 11.sp
                )
            }
            RangeSlider(
                value = trimStartMs.toFloat()..trimEndMs.toFloat(),
                valueRange = 0f..totalMs.toFloat(),
                onValueChange = { range ->
                    val rawStart = range.start.roundToLong()
                    val rawEnd = range.endInclusive.roundToLong()
                    val movedStart = kotlin.math.abs(rawStart - trimStartMs) >
                        kotlin.math.abs(rawEnd - trimEndMs)
                    val adjusted = if (movedStart) {
                        val s = rawStart.coerceIn(0L, (totalMs - FlashRemixPolicy.MIN_STITCH_DURATION_MS).coerceAtLeast(0L))
                        val maxE = (s + FlashRemixPolicy.MAX_STITCH_DURATION_MS).coerceAtMost(totalMs)
                        val e = rawEnd.coerceIn((s + FlashRemixPolicy.MIN_STITCH_DURATION_MS).coerceAtMost(totalMs), maxE)
                        FlashRemixPolicy.clampStitchWindow(totalMs, s, e)
                    } else {
                        val e = rawEnd.coerceIn(FlashRemixPolicy.MIN_STITCH_DURATION_MS.coerceAtMost(totalMs), totalMs)
                        val minS = (e - FlashRemixPolicy.MAX_STITCH_DURATION_MS).coerceAtLeast(0L)
                        val s = rawStart.coerceIn(minS, (e - FlashRemixPolicy.MIN_STITCH_DURATION_MS).coerceAtLeast(0L))
                        FlashRemixPolicy.clampStitchWindow(totalMs, s, e)
                    }
                    trimStartMs = adjusted.first
                    trimEndMs = adjusted.second
                },
                colors = SliderDefaults.colors(
                    thumbColor = Color(0xFFFF375F),
                    activeTrackColor = Color(0xFFFF375F)
                )
            )
        }

        // Quick preset durations
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(2_000L, 3_000L, 5_000L).forEach { dur ->
                if (dur <= totalMs || dur == 2_000L) {
                    val isSelected = kotlin.math.abs((trimEndMs - trimStartMs) - dur.coerceAtMost(totalMs)) < 250L
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSelected) Color(0xFFFF375F).copy(alpha = 0.16f) else colors.cardSurface
                            )
                            .clickable {
                                val next = FlashRemixPolicy.clampStitchWindow(
                                    totalMs,
                                    trimStartMs,
                                    trimStartMs + dur
                                )
                                trimStartMs = next.first
                                trimEndMs = next.second
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${dur / 1000}s Hook",
                            color = if (isSelected) Color(0xFFFF375F) else colors.textMain,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        Button(
            onClick = { onConfirm(trimStartMs, trimEndMs) },
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.primary,
                contentColor = colors.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
        ) {
            Text(
                text = "Next: Film Reply",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

private fun buildBaseRemixConfig(
    sourceVideo: FlashVideo,
    source: VideoProcessor.FlashRemixSourcePrepared,
    mode: FlashRemixMode,
    stitchStartMs: Long = 0L,
    stitchEndMs: Long = FlashRemixPolicy.MAX_STITCH_DURATION_MS
): FlashRemixConfig {
    val clamped = FlashRemixPolicy.clampStitchWindow(source.durationMs, stitchStartMs, stitchEndMs)
    return FlashRemixConfig(
        sourcePostId = sourceVideo.id,
        sourceVideoUrl = sourceVideo.videoUrl,
        sourceLocalVideoUri = source.localVideoUri.toString(),
        sourceDurationMs = source.durationMs,
        sourceHasAudio = source.hasAudio,
        sourceAuthorId = sourceVideo.creatorId,
        sourceAuthorUsername = sourceVideo.authorUsername.ifBlank { sourceVideo.authorDisplayName },
        sourceAuthorDisplayName = sourceVideo.authorDisplayName,
        sourceAuthorAvatar = sourceVideo.authorAvatarUrl.takeIf { it.isNotBlank() },
        sourceThumbnailUrl = sourceVideo.thumbnailUrl,
        sourceMusicLabel = source.label,
        mode = mode,
        stitchTrimStartMs = clamped.first,
        stitchTrimEndMs = clamped.second
    )
}

private fun formatStitchMs(ms: Long): String {
    val totalTenths = (ms.coerceAtLeast(0L) / 100L)
    val secs = totalTenths / 10L
    val tenths = totalTenths % 10L
    return String.format(Locale.US, "%d.%ds", secs, tenths)
}
