package com.chroma.studio.ui.components

import android.graphics.BlurMaskFilter
import android.graphics.Matrix
import android.graphics.Paint
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.chroma.studio.ui.theme.InterFontFamily
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Pause
import com.composables.icons.lucide.Play
import kotlin.math.min

private const val FILLED_MUSIC_NOTE_PATH_DATA =
    "M49.6 8.35L23.6 13.05C21.52 13.43 20 15.24 20 17.36V42.45C18.73 41.68 17.2 41.25 15.55 41.25C10.83 41.25 7 44.72 7 49C7 53.28 10.83 56.75 15.55 56.75C20.27 56.75 24.1 53.28 24.1 49V25.15L48.9 20.66V38.45C47.63 37.68 46.1 37.25 44.45 37.25C39.73 37.25 35.9 40.72 35.9 45C35.9 49.28 39.73 52.75 44.45 52.75C49.17 52.75 53 49.28 53 45V11.22C53 9.38 51.41 8.02 49.6 8.35Z"

@Immutable
data class AppleMusicCardPalette(
    val id: String,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val scrimBottom: Color,
    val scrimMid: Color,
    val iconGradMid: Color,
    val iconGradEnd: Color,
    val iconShadow: Color,
)

@Immutable
data class ExploreAppleMusicDisplayMeta(
    val usesCount: String,
    val artist: String,
    val duration: String,
)

/**
 * 11 curated vibrant Apple-inspired palettes from `apple_style_music_card_shelf.kt`.
 */
val AppleMusicCardPalettes: List<AppleMusicCardPalette> = listOf(
    AppleMusicCardPalette(
        id = "apple-red",
        bgTop = Color(0xFFFA233B),
        bgMid = Color(0xFFE81B33),
        bgBottom = Color(0xFFCC1027),
        scrimBottom = Color(0x668A0818),
        scrimMid = Color(0x1AA30B1E),
        iconGradMid = Color(0xFFFFF2F4),
        iconGradEnd = Color(0xFFFFCCD4),
        iconShadow = Color(0x52730614),
    ),
    AppleMusicCardPalette(
        id = "pacific-blue",
        bgTop = Color(0xFF0A84FF),
        bgMid = Color(0xFF0071E3),
        bgBottom = Color(0xFF0055B8),
        scrimBottom = Color(0x66002D66),
        scrimMid = Color(0x1A003F8C),
        iconGradMid = Color(0xFFEEF7FF),
        iconGradEnd = Color(0xFFC4E2FF),
        iconShadow = Color(0x52002C63),
    ),
    AppleMusicCardPalette(
        id = "midnight-indigo",
        bgTop = Color(0xFF6361E5),
        bgMid = Color(0xFF504ED1),
        bgBottom = Color(0xFF3937B2),
        scrimBottom = Color(0x731E1C6E),
        scrimMid = Color(0x1A29278A),
        iconGradMid = Color(0xFFF3F3FF),
        iconGradEnd = Color(0xFFD4D3FF),
        iconShadow = Color(0x57201E6E),
    ),
    AppleMusicCardPalette(
        id = "royal-violet",
        bgTop = Color(0xFFB558E6),
        bgMid = Color(0xFF9C3FD0),
        bgBottom = Color(0xFF7D26B0),
        scrimBottom = Color(0x664B0E6E),
        scrimMid = Color(0x1A60188A),
        iconGradMid = Color(0xFFFAF0FF),
        iconGradEnd = Color(0xFFEBCBFF),
        iconShadow = Color(0x524E1073),
    ),
    AppleMusicCardPalette(
        id = "sunset-tangerine",
        bgTop = Color(0xFFFF7624),
        bgMid = Color(0xFFF25C0C),
        bgBottom = Color(0xFFD44400),
        scrimBottom = Color(0x66852600),
        scrimMid = Color(0x1AA33200),
        iconGradMid = Color(0xFFFFF5EE),
        iconGradEnd = Color(0xFFFFD8BE),
        iconShadow = Color(0x4D802600),
    ),
    AppleMusicCardPalette(
        id = "apple-emerald",
        bgTop = Color(0xFF28C756),
        bgMid = Color(0xFF1EB04A),
        bgBottom = Color(0xFF138F39),
        scrimBottom = Color(0x66084D1D),
        scrimMid = Color(0x1A0E6629),
        iconGradMid = Color(0xFFEEFFF3),
        iconGradEnd = Color(0xFFC2F5D0),
        iconShadow = Color(0x4D084D1D),
    ),
    AppleMusicCardPalette(
        id = "ocean-teal",
        bgTop = Color(0xFF18B8BE),
        bgMid = Color(0xFF0FA1A8),
        bgBottom = Color(0xFF087E85),
        scrimBottom = Color(0x66034A4F),
        scrimMid = Color(0x1A056066),
        iconGradMid = Color(0xFFEDFEFF),
        iconGradEnd = Color(0xFFC0F1F4),
        iconShadow = Color(0x4D03484D),
    ),
    AppleMusicCardPalette(
        id = "rose-magenta",
        bgTop = Color(0xFFFF377F),
        bgMid = Color(0xFFE82068),
        bgBottom = Color(0xFFC21050),
        scrimBottom = Color(0x667A0630),
        scrimMid = Color(0x1A990A3E),
        iconGradMid = Color(0xFFFFF0F6),
        iconGradEnd = Color(0xFFFFC8DC),
        iconShadow = Color(0x527A0630),
    ),
    AppleMusicCardPalette(
        id = "warm-amber",
        bgTop = Color(0xFFF5A31A),
        bgMid = Color(0xFFE38B09),
        bgBottom = Color(0xFFC26E00),
        scrimBottom = Color(0x667A4200),
        scrimMid = Color(0x1A965300),
        iconGradMid = Color(0xFFFFF8EB),
        iconGradEnd = Color(0xFFFFE3B3),
        iconShadow = Color(0x47754000),
    ),
    AppleMusicCardPalette(
        id = "obsidian-graphite",
        bgTop = Color(0xFF3A3A3C),
        bgMid = Color(0xFF262629),
        bgBottom = Color(0xFF141416),
        scrimBottom = Color(0x8C000000),
        scrimMid = Color(0x26000000),
        iconGradMid = Color(0xFFF5F5F7),
        iconGradEnd = Color(0xFFC7C7CC),
        iconShadow = Color(0x73000000),
    ),
    AppleMusicCardPalette(
        id = "deep-forest-pine",
        bgTop = Color(0xFF1E8A68),
        bgMid = Color(0xFF157355),
        bgBottom = Color(0xFF0D563F),
        scrimBottom = Color(0x73063325),
        scrimMid = Color(0x1A094230),
        iconGradMid = Color(0xFFEEFAF6),
        iconGradEnd = Color(0xFFBFE8DA),
        iconShadow = Color(0x57063325),
    ),
)

fun paletteForAudioRailIndex(index: Int): AppleMusicCardPalette {
    val safeIndex = ((index % AppleMusicCardPalettes.size) + AppleMusicCardPalettes.size) % AppleMusicCardPalettes.size
    return AppleMusicCardPalettes[safeIndex]
}

fun resolveAppleMusicDisplayMeta(item: ExploreFeedCardItem): ExploreAppleMusicDisplayMeta {
    val usesCount = item.musicTrack?.let { formatCompactMetric(maxOf(1, it.useCount)) }
        ?: item.badge.substringBefore(" ").ifBlank { "1" }
    val artist = item.musicTrack?.artist?.takeIf { it.isNotBlank() }
        ?: item.subtitle.ifBlank { "Oscellion Audio" }
    val duration = item.musicTrack?.durationSec?.takeIf { it > 0 }?.let { formatDurationClock(it) }
        ?: item.meta.substringAfter("·", "").trim().ifBlank { "0:15" }
    return ExploreAppleMusicDisplayMeta(
        usesCount = usesCount,
        artist = artist,
        duration = duration,
    )
}

/**
 * Compact Explore-rail adaptation of `AppleMusicCard` from `apple_style_music_card_shelf.kt`:
 * preserves the solid 9:16 vibrant Apple surface, radial specular light, bottom scrim,
 * filled gradient Lucide music icon, top-left `"Uses"` metric, and bottom-left metadata,
 * while adding a crisp inline Play/Pause + animated equalizer control.
 */
@Composable
fun ExploreAppleMusicCard(
    item: ExploreFeedCardItem,
    paletteIndex: Int,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onAudioToggle: () -> Unit,
) {
    val context = LocalContext.current
    val palette = remember(paletteIndex) { paletteForAudioRailIndex(paletteIndex) }
    val meta = remember(item) { resolveAppleMusicDisplayMeta(item) }
    val hasCoverArt = item.imageUrl.isNotBlank()
    val haptic = LocalHapticFeedback.current
    val cardShape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .aspectRatio(9f / 16f)
            .clip(cardShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            )
            .drawWithCache {
                val surfaceBrush = Brush.verticalGradient(
                    colors = listOf(palette.bgTop, palette.bgMid, palette.bgBottom),
                    startY = 0f,
                    endY = size.height,
                )

                val specularCenter = Offset(size.width * 0.04f, size.height * 0.02f)
                val specularRadius = size.width * 0.96f
                val specularBrush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.16f),
                        Color.White.copy(alpha = 0.05f),
                        Color.Transparent,
                    ),
                    center = specularCenter,
                    radius = specularRadius,
                )

                val scrimStartY = size.height * 0.54f
                val scrimSize = Size(size.width, size.height - scrimStartY)
                val scrimBrush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Transparent,
                        0.45f to palette.scrimMid,
                        1.0f to palette.scrimBottom,
                    ),
                    startY = scrimStartY,
                    endY = size.height,
                )

                onDrawBehind {
                    drawRect(brush = surfaceBrush)
                    drawCircle(
                        brush = specularBrush,
                        radius = specularRadius,
                        center = specularCenter,
                    )
                    drawRect(
                        brush = scrimBrush,
                        topLeft = Offset(0f, scrimStartY),
                        size = scrimSize,
                    )
                }
            }
            .border(
                width = if (isPlaying) 1.5.dp else 1.dp,
                color = if (isPlaying) Color.White.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.20f),
                shape = cardShape,
            )
            .semantics {
                contentDescription =
                    "Music Track Card: ${item.title} by ${meta.artist}, ${meta.usesCount} uses, duration ${meta.duration}"
            },
    ) {
        if (hasCoverArt) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(item.imageUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = "${item.title} album cover",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            // Top & bottom contrast scrims keep uses badge, play button, title & artist crisp over cover art
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.42f),
                            0.32f to Color.Transparent,
                            0.55f to Color.Black.copy(alpha = 0.12f),
                            1.0f to Color.Black.copy(alpha = 0.84f),
                        ),
                    ),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(11.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top Row: Apple "100k Uses" plain metric + inline Play/Pause & live equalizer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (isPlaying) {
                        DiscoverAnimatedEqualizerBars()
                    }
                    Text(
                        text = buildAnnotatedString {
                            withStyle(
                                SpanStyle(
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum",
                                ),
                            ) {
                                append(meta.usesCount)
                            }
                            append(" ")
                            withStyle(
                                SpanStyle(
                                    color = Color.White.copy(alpha = 0.82f),
                                    fontWeight = FontWeight.Medium,
                                ),
                            ) {
                                append("Uses")
                            }
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = 10.sp,
                            letterSpacing = (-0.1).sp,
                            lineHeight = 12.sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }

                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(
                            if (isPlaying) Color.White
                            else Color.Black.copy(alpha = 0.34f),
                        )
                        .border(
                            width = 0.75.dp,
                            color = Color.White.copy(alpha = if (isPlaying) 0.95f else 0.34f),
                            shape = CircleShape,
                        )
                        .clickable(role = Role.Button) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAudioToggle()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isPlaying) Lucide.Pause else Lucide.Play,
                        contentDescription = if (isPlaying) "Pause preview" else "Play preview",
                        tint = if (isPlaying) palette.bgMid else Color.White,
                        modifier = Modifier.size(10.dp),
                    )
                }
            }

            // Centerpiece: Show Apple gradient music note when track has no album cover art
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                if (!hasCoverArt) {
                    AppleFilledMusicNoteIcon(
                        gradientMid = palette.iconGradMid,
                        gradientEnd = palette.iconGradEnd,
                        shadowColor = palette.iconShadow,
                        iconSize = 58.dp,
                        modifier = Modifier.offset(y = (-2).dp),
                    )
                }
            }

            // Bottom-Left Track Metadata (left-aligned, no pill capsules)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = item.title.ifBlank { "Untitled Audio" },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 15.sp,
                        letterSpacing = (-0.28).sp,
                        color = Color.White,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = meta.artist,
                        modifier = Modifier.weight(1f, fill = false),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = (-0.1).sp,
                            color = Color.White.copy(alpha = 0.88f),
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                    Text(
                        text = "·",
                        style = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.55f),
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                    Text(
                        text = meta.duration,
                        maxLines = 1,
                        style = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = (-0.1).sp,
                            fontFeatureSettings = "tnum",
                            color = Color.White.copy(alpha = 0.84f),
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun AppleFilledMusicNoteIcon(
    gradientMid: Color,
    gradientEnd: Color,
    shadowColor: Color,
    iconSize: Dp,
    modifier: Modifier = Modifier,
) {
    val rawAndroidPath = remember {
        try {
            PathParser()
                .parsePathString(FILLED_MUSIC_NOTE_PATH_DATA)
                .toPath()
                .asAndroidPath()
        } catch (_: Exception) {
            android.graphics.Path()
        }
    }

    Box(
        modifier = modifier
            .size(iconSize)
            .semantics { contentDescription = "Music Icon" }
            .drawWithCache {
                val paddingPx = min(size.width, size.height) * 0.08f
                val drawWidth = (size.width - paddingPx * 2f).coerceAtLeast(1f)
                val drawHeight = (size.height - paddingPx * 2f).coerceAtLeast(1f)
                val scale = min(drawWidth, drawHeight) / 64f
                val offsetX = (size.width - 64f * scale) / 2f
                val offsetY = (size.height - 64f * scale) / 2f

                val scaleMatrix = Matrix().apply {
                    setScale(scale, scale)
                    postTranslate(offsetX, offsetY)
                }

                val scaledAndroidPath = android.graphics.Path(rawAndroidPath).apply {
                    transform(scaleMatrix)
                }
                val scaledComposePath = scaledAndroidPath.asComposePath()

                val blurRadiusPx = (4.5f * scale).coerceAtLeast(1f)
                val shadowOffsetYPx = 3.4f * scale
                val shadowPaint = Paint().apply {
                    isAntiAlias = true
                    color = shadowColor.toArgb()
                    maskFilter = BlurMaskFilter(blurRadiusPx, BlurMaskFilter.Blur.NORMAL)
                }

                val iconBrush = Brush.linearGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White,
                        0.52f to gradientMid,
                        1.0f to gradientEnd,
                    ),
                    start = Offset(offsetX + 12f * scale, offsetY + 8f * scale),
                    end = Offset(offsetX + 52f * scale, offsetY + 56f * scale),
                )

                onDrawBehind {
                    drawIntoCanvas { canvas ->
                        canvas.save()
                        canvas.translate(0f, shadowOffsetYPx)
                        canvas.nativeCanvas.drawPath(scaledAndroidPath, shadowPaint)
                        canvas.restore()
                    }

                    drawPath(
                        path = scaledComposePath,
                        brush = iconBrush,
                    )
                }
            },
    )
}
