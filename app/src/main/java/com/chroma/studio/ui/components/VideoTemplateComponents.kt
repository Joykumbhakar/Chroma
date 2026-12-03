package com.chroma.studio.ui.components

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.chroma.studio.data.PendingVideoTemplateHandoff
import com.chroma.studio.data.VideoTemplateEngine
import com.chroma.studio.data.VideoTemplateHandoffStore
import com.chroma.studio.data.VideoTemplateRepository
import com.chroma.studio.model.TemplateMediaType
import com.chroma.studio.model.VideoTemplateDocument
import com.chroma.studio.model.VideoTemplateRecord
import com.chroma.studio.model.VideoTemplateSlotSelection
import com.chroma.studio.model.VideoTemplateSlotSpec
import com.chroma.studio.ui.screens.probeMediaDurationForTemplateSec
import com.chroma.studio.ui.theme.InterFontFamily
import com.composables.icons.lucide.ArrowRight
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Clock
import com.composables.icons.lucide.Database
import com.composables.icons.lucide.Film
import com.composables.icons.lucide.Image
import com.composables.icons.lucide.Layers
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Play
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.ShieldAlert
import com.composables.icons.lucide.Sparkles
import com.composables.icons.lucide.X
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun templateCoverGradient(category: String): List<Color> = when (category.lowercase()) {
    "cinematic" -> listOf(Color(0xFFB45309), Color(0xFFF59E0B), Color(0xFF1E293B))
    "retro" -> listOf(Color(0xFF7E22CE), Color(0xFFEC4899), Color(0xFF1E1B4B))
    "flash" -> listOf(Color(0xFF0284C7), Color(0xFF00CAE0), Color(0xFF0F172A))
    "velocity" -> listOf(Color(0xFF2563EB), Color(0xFF06B6D4), Color(0xFF090D16))
    else -> listOf(Color(0xFF0066C0), Color(0xFF007AFF), Color(0xFF1D4ED8))
}

private fun formatUseCount(count: Int): String = when {
    count >= 1_000_000 -> "%.1fM".format(count / 1_000_000f)
    count >= 1_000 -> "%.1fK".format(count / 1_000f)
    else -> "$count"
}

/**
 * Explore/Search showcase card for a ready-made or community-created Video Editing Template.
 */
@Composable
fun VideoTemplateExploreCard(
    template: VideoTemplateRecord,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardBg = if (isDark) Color(0xFF17171A) else Color.White
    val borderColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFE5E7EB)
    val primaryText = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0A0A0D)
    val mutedText = if (isDark) Color(0xFF94A3B8) else Color(0xFF6B7280)
    val cobaltBlue = Color(0xFF0066C0)

    val cardShape = RoundedCornerShape(22.dp)
    val gradientColors = remember(template.category) { templateCoverGradient(template.category) }

    Surface(
        modifier = modifier
            .clip(cardShape)
            .clickable(onClick = onClick),
        shape = cardShape,
        color = cardBg,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top Visual Preview Cover
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 11f)
                    .background(Brush.linearGradient(gradientColors))
            ) {
                if (template.previewImageUrl.isNotBlank()) {
                    AsyncImage(
                        model = template.previewImageUrl,
                        contentDescription = template.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Black.copy(alpha = 0.15f), Color.Black.copy(alpha = 0.55f))
                                )
                            )
                    )
                } else {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.12f),
                            radius = size.minDimension * 0.45f,
                            center = Offset(size.width * 0.85f, size.height * 0.15f)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.08f),
                            radius = size.minDimension * 0.35f,
                            center = Offset(size.width * 0.18f, size.height * 0.88f)
                        )
                    }
                }

                // Top-left Aspect Ratio & Slot Count Pill
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.52f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Lucide.Layers, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                    Text(
                        text = "${template.slotCount} clips · ${VideoTemplateEngine.formatSec(template.totalDurationSec)}s",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = InterFontFamily
                    )
                }

                // Top-right Aspect Ratio badge
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.52f))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = template.aspectRatio,
                        color = Color.White,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                // Center Play Indicator
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.24f))
                        .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Lucide.Play, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                }
            }

            // Card Body + Action
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = template.title,
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = template.authorDisplayName.ifBlank { "@${template.authorUsername}" },
                            fontFamily = InterFontFamily,
                            fontSize = 11.sp,
                            color = mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (template.authorVerified) {
                            VerifiedBadge(size = 12.dp, tone = template.authorVerifiedTone, userId = template.creatorId)
                        }
                    }
                    Text(
                        text = "${formatUseCount(template.useCount)} uses",
                        fontFamily = InterFontFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = mutedText
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .clip(CircleShape)
                        .background(cobaltBlue)
                        .clickable(onClick = onClick),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Use Template",
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                        color = Color.White
                    )
                }
            }
        }
    }
}

private data class SlotPickerTarget(
    val slotIndex: Int,
    val slotSpec: VideoTemplateSlotSpec
)

private data class SlotUiError(
    val message: String
)

/**
 * Interactive Preview & Strict Slot Media Selector modal when a user clicks a template in Explore/Search.
 * Enforces slot media type and rejects under-length videos (`videoDuration < requiredSourceDuration`).
 */
@Composable
fun VideoTemplateUseDialog(
    template: VideoTemplateRecord,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onApplyAndOpenEditor: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val document = remember(template) {
        VideoTemplateEngine.decompressFromStoragePayload(template.compressedTemplateJson)
    }

    var isFillingSlots by remember(template.id) { mutableStateOf(false) }
    val selectionsMap = remember(template.id) { mutableStateMapOf<Int, VideoTemplateSlotSelection>() }
    val slotErrorsMap = remember(template.id) { mutableStateMapOf<Int, SlotUiError>() }
    var activePickerTarget by remember { mutableStateOf<SlotPickerTarget?>(null) }

    val cardBg = if (isDark) Color(0xFF17171A) else Color.White
    val subtleBg = if (isDark) Color(0xFF22232A) else Color(0xFFF3F6FB)
    val primaryText = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0A0A0D)
    val secondaryText = if (isDark) Color(0xFFD1D5DB) else Color(0xFF4B5563)
    val mutedText = if (isDark) Color(0xFF94A3B8) else Color(0xFF6B7280)
    val borderColor = if (isDark) Color.White.copy(alpha = 0.09f) else Color(0xFFE5E7EB)
    val cobaltBlue = Color(0xFF0066C0)
    val dangerRed = Color(0xFFFF3B30)
    val emeraldGreen = Color(0xFF22C55E)

    // Nested OscellionGalleryModal scoped specifically to the tapped template slot
    activePickerTarget?.let { target ->
        val filter = when (target.slotSpec.mediaType) {
            TemplateMediaType.VIDEO -> GalleryMediaTypeFilter.VIDEOS
            TemplateMediaType.PHOTO -> GalleryMediaTypeFilter.PHOTOS
            TemplateMediaType.ANY -> GalleryMediaTypeFilter.ALL
        }
        OscellionGalleryModal(
            isOpen = true,
            title = "Select for ${target.slotSpec.label} (≥ ${VideoTemplateEngine.formatSec(target.slotSpec.requiredSourceDurationSec)}s)",
            allowedMediaFilter = filter,
            lockMediaFilter = (filter != GalleryMediaTypeFilter.ALL),
            maxSelection = 1,
            singleTapImmediate = true,
            showCameraTile = false,
            showCaptionInput = false,
            showAlbumsTab = true,
            layoutMode = GalleryLayoutMode.BOTTOM_SHEET,
            onMediaSelected = { uris, _ ->
                val pickedUri = uris.firstOrNull()
                activePickerTarget = null
                if (pickedUri != null) {
                    scope.launch {
                        val (isVideo, durSec, displayName) = withContext(Dispatchers.IO) {
                            inspectPickedTemplateMedia(context, pickedUri)
                        }
                        val validation = VideoTemplateEngine.validateSlotMedia(
                            slot = target.slotSpec,
                            isVideo = isVideo,
                            sourceDurationSec = durSec,
                            desiredTrimStartSec = 0f
                        )
                        if (validation.isValid) {
                            slotErrorsMap.remove(target.slotIndex)
                            selectionsMap[target.slotIndex] = VideoTemplateSlotSelection(
                                slotIndex = target.slotIndex,
                                uriString = pickedUri.toString(),
                                displayName = displayName,
                                isVideo = isVideo,
                                sourceDurationSec = durSec,
                                trimStartSec = validation.trimStartSec,
                                trimEndSec = validation.trimEndSec
                            )
                        } else {
                            selectionsMap.remove(target.slotIndex)
                            val errMsg = validation.errorMessage ?: "Media does not meet template slot requirement."
                            slotErrorsMap[target.slotIndex] = SlotUiError(errMsg)
                            ToastManager.showToast(errMsg)
                        }
                    }
                }
            },
            onDismiss = { activePickerTarget = null }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        ConfigureDialogEdgeToEdge(isDark = isDark, isBottomSheet = true)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.60f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(cardBg)
                    .clickable(enabled = false) {}
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .heightIn(max = 650.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(38.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(mutedText.copy(alpha = 0.35f))
                )

                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isFillingSlots) "Select Media for Template" else template.title,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isFillingSlots) {
                                "${selectionsMap.size}/${document?.slots?.size ?: template.slotCount} slots ready · Auto-trims longer clips"
                            } else {
                                "by ${template.authorDisplayName} · ${template.aspectRatio} · ${VideoTemplateEngine.formatSec(template.totalDurationSec)}s"
                            },
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            color = mutedText
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(subtleBg)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Lucide.X, contentDescription = "Close", tint = mutedText, modifier = Modifier.size(15.dp))
                    }
                }

                if (document == null) {
                    Text(
                        text = "Unable to decode this template's JSON data.",
                        fontFamily = InterFontFamily,
                        fontSize = 13.sp,
                        color = dangerRed,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else if (!isFillingSlots) {
                    // ── Phase 1: Ready-Made Template Preview & Slot Breakdown ──
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (template.description.isNotBlank()) {
                            Text(
                                text = template.description,
                                fontFamily = InterFontFamily,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                color = secondaryText
                            )
                        }

                        // Compressed .json stats pill
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(subtleBg)
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Lucide.Database, contentDescription = null, tint = cobaltBlue, modifier = Modifier.size(15.dp))
                            Text(
                                text = "Template .json: ${VideoTemplateEngine.formatCompressionRatioLabel(template.rawSizeBytes, template.compressedSizeBytes)}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = secondaryText
                            )
                        }

                        Text(
                            text = "REQUIRED CLIPS & EFFECTS (${document.slots.size})",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp,
                            letterSpacing = 0.5.sp,
                            color = mutedText
                        )

                        document.slots.forEach { slot ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(subtleBg)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(cobaltBlue.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${slot.slotIndex + 1}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = cobaltBlue
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = slot.label,
                                        fontFamily = InterFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp,
                                        color = primaryText
                                    )
                                    val detailParts = buildList {
                                        add(slot.mediaType.label)
                                        add("Min ${VideoTemplateEngine.formatSec(slot.requiredSourceDurationSec)}s")
                                        if (slot.lutName != "NONE") add(slot.lutName.replace("_", " "))
                                        if (slot.transitionToNextName != "NONE") add("-> ${slot.transitionToNextName.replace("_", " ")}")
                                    }
                                    Text(
                                        text = detailParts.joinToString(" · "),
                                        fontFamily = InterFontFamily,
                                        fontSize = 11.5.sp,
                                        color = mutedText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { isFillingSlots = true },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = cobaltBlue, contentColor = Color.White),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Icon(Lucide.Sparkles, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Use This Template",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.5.sp
                        )
                    }
                } else {
                    // ── Phase 2: Media Picker Slots with Strict Duration Validation ──
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        document.slots.forEach { slot ->
                            val selection = selectionsMap[slot.slotIndex]
                            val uiError = slotErrorsMap[slot.slotIndex]
                            val slotBorder = when {
                                uiError != null -> dangerRed
                                selection != null -> emeraldGreen
                                else -> borderColor
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(subtleBg)
                                    .border(1.2.dp, slotBorder, RoundedCornerShape(16.dp))
                                    .clickable {
                                        activePickerTarget = SlotPickerTarget(slot.slotIndex, slot)
                                    }
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Thumbnail or Empty Add Box
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(cardBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selection != null) {
                                            AsyncImage(
                                                model = Uri.parse(selection.uriString),
                                                contentDescription = selection.displayName,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Lucide.Plus,
                                                contentDescription = "Select media",
                                                tint = cobaltBlue,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "${slot.slotIndex + 1}. ${slot.label}",
                                                fontFamily = InterFontFamily,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.5.sp,
                                                color = primaryText
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(cobaltBlue.copy(alpha = 0.12f))
                                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = "${slot.mediaType.label} ≥ ${VideoTemplateEngine.formatSec(slot.requiredSourceDurationSec)}s",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = cobaltBlue
                                                )
                                            }
                                        }
                                        Text(
                                            text = when {
                                                uiError != null -> uiError.message
                                                selection != null -> if (selection.isVideo) {
                                                    "Trimmed ${VideoTemplateEngine.formatSec(selection.trimStartSec)}s–${VideoTemplateEngine.formatSec(selection.trimEndSec)}s from ${VideoTemplateEngine.formatSec(selection.sourceDurationSec ?: 0f)}s video"
                                                } else {
                                                    "Photo selected (${VideoTemplateEngine.formatSec(slot.requiredDurationSec)}s slot)"
                                                }
                                                else -> "Tap to select matching ${slot.mediaType.label.lowercase()}"
                                            },
                                            fontFamily = InterFontFamily,
                                            fontSize = 11.5.sp,
                                            color = if (uiError != null) dangerRed else mutedText,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    if (selection != null) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(emeraldGreen.copy(alpha = 0.18f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Lucide.Check, contentDescription = null, tint = emeraldGreen, modifier = Modifier.size(13.dp))
                                        }
                                    } else if (uiError != null) {
                                        Icon(Lucide.ShieldAlert, contentDescription = null, tint = dangerRed, modifier = Modifier.size(18.dp))
                                    }
                                }

                                // Optional start-offset scrubber when a longer video was auto-trimmed
                                if (selection != null && selection.isVideo) {
                                    val dur = selection.sourceDurationSec ?: 0f
                                    val reqSrc = slot.requiredSourceDurationSec
                                    val maxOffset = (dur - reqSrc).coerceAtLeast(0f)
                                    if (maxOffset > 0.2f) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Lucide.Clock, contentDescription = null, tint = mutedText, modifier = Modifier.size(12.dp))
                                            Text(
                                                text = "Clip start: ${VideoTemplateEngine.formatSec(selection.trimStartSec)}s",
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 10.5.sp,
                                                color = mutedText
                                            )
                                            Slider(
                                                value = selection.trimStartSec.coerceIn(0f, maxOffset),
                                                onValueChange = { nextStart ->
                                                    val res = VideoTemplateEngine.validateSlotMedia(
                                                        slot = slot,
                                                        isVideo = true,
                                                        sourceDurationSec = dur,
                                                        desiredTrimStartSec = nextStart
                                                    )
                                                    if (res.isValid) {
                                                        selectionsMap[slot.slotIndex] = selection.copy(
                                                            trimStartSec = res.trimStartSec,
                                                            trimEndSec = res.trimEndSec
                                                        )
                                                    }
                                                },
                                                valueRange = 0f..maxOffset,
                                                colors = SliderDefaults.colors(
                                                    thumbColor = cobaltBlue,
                                                    activeTrackColor = cobaltBlue
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(28.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = borderColor)

                    val allSlotsReady = document.slots.isNotEmpty() &&
                        document.slots.all { selectionsMap.containsKey(it.slotIndex) && !slotErrorsMap.containsKey(it.slotIndex) }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { isFillingSlots = false },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = subtleBg, contentColor = primaryText),
                            modifier = Modifier.height(44.dp)
                        ) {
                            Text("Back", fontFamily = InterFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                        }

                        Button(
                            onClick = {
                                val orderedSelections = document.slots.mapNotNull { selectionsMap[it.slotIndex] }
                                if (orderedSelections.size == document.slots.size) {
                                    VideoTemplateHandoffStore.set(
                                        PendingVideoTemplateHandoff(
                                            templateRecord = template,
                                            document = document,
                                            selections = orderedSelections
                                        )
                                    )
                                    scope.launch {
                                        VideoTemplateRepository.getInstance().incrementUseCount(template.id)
                                    }
                                    onApplyAndOpenEditor()
                                }
                            },
                            enabled = allSlotsReady,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = cobaltBlue,
                                contentColor = Color.White,
                                disabledContainerColor = cobaltBlue.copy(alpha = 0.35f),
                                disabledContentColor = Color.White.copy(alpha = 0.7f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                        ) {
                            Text(
                                text = "Apply & Edit Video",
                                fontFamily = InterFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(Lucide.ArrowRight, contentDescription = null, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        }
    }
}

private fun inspectPickedTemplateMedia(context: Context, uri: Uri): Triple<Boolean, Float?, String> {
    val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty().lowercase()
    val rawName = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':') ?: "Media"
    val isPhotoByMime = mime.startsWith("image/") ||
        rawName.endsWith(".jpg", true) ||
        rawName.endsWith(".jpeg", true) ||
        rawName.endsWith(".png", true) ||
        rawName.endsWith(".webp", true)

    if (isPhotoByMime) {
        return Triple(false, null, rawName)
    }

    val durSec = probeMediaDurationForTemplateSec(context, uri)
    val isVideo = mime.startsWith("video/") || durSec != null
    return Triple(isVideo, durSec, rawName)
}
