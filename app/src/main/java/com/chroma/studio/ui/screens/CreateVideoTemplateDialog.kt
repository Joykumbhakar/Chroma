package com.chroma.studio.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.chroma.studio.data.VideoTemplateEngine
import com.chroma.studio.data.VideoTemplateRepository
import com.chroma.studio.model.TemplateMediaType
import com.chroma.studio.ui.components.ConfigureDialogEdgeToEdge
import com.chroma.studio.ui.components.ToastManager
import com.chroma.studio.ui.theme.InterFontFamily
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Database
import com.composables.icons.lucide.Film
import com.composables.icons.lucide.Image
import com.composables.icons.lucide.Layers
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Sparkles
import com.composables.icons.lucide.X
import kotlinx.coroutines.launch

private val TEMPLATE_PUBLISH_CATEGORIES = listOf(
    "Trending",
    "Cinematic",
    "Velocity",
    "Flash",
    "Retro",
    "Travel",
    "Aesthetic"
)

/**
 * Dark CapCut-style sheet inside FinalCutProVideoEditorScreen allowing creators to package
 * their timeline, keyframes, LUTs, VFX, transitions, audio, and titles into a compressed `.json`
 * template and publish it to Community Explore/Search.
 */
@Composable
internal fun CreateVideoTemplateDialog(
    clips: List<FcpClip>,
    textLayers: List<FcpTextLayer>,
    customAudio: FcpCustomAudio?,
    aspectRatio: FcpAspectRatio,
    canvasBackground: FcpCanvasBackground,
    dialogueGainDb: Float,
    voiceIsolation: Boolean,
    aiMaskEnabled: Boolean,
    bokehAperture: Float,
    previewBitmap: Bitmap?,
    onDismiss: () -> Unit,
    onPublished: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Trending") }
    var publishToCommunity by remember { mutableStateOf(true) }
    var slotDrafts by remember(clips) {
        mutableStateOf(buildEditableSlotDrafts(context, clips))
    }
    var isPublishing by remember { mutableStateOf(false) }

    val previewDoc = remember(
        title, description, selectedCategory, slotDrafts,
        clips, textLayers, customAudio, aspectRatio, canvasBackground
    ) {
        buildTemplateDocumentFromFcp(
            title = title.ifBlank { "My Video Template" },
            description = description,
            tags = listOf(selectedCategory),
            clips = clips,
            slotDrafts = slotDrafts,
            textLayers = textLayers,
            customAudio = customAudio,
            aspectRatio = aspectRatio,
            canvasBackground = canvasBackground,
            dialogueGainDb = dialogueGainDb,
            voiceIsolation = voiceIsolation,
            aiMaskEnabled = aiMaskEnabled,
            bokehAperture = bokehAperture
        )
    }
    val compressionPreview = remember(previewDoc) {
        VideoTemplateEngine.compressToStoragePayload(previewDoc)
    }

    Dialog(
        onDismissRequest = { if (!isPublishing) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        ConfigureDialogEdgeToEdge(isDark = true)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                .clickable(enabled = !isPublishing) { onDismiss() },
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .background(CapCutColors.DockBg)
                    .clickable(enabled = false) {}
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
                    .heightIn(max = 640.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(CapCutColors.TextMuted.copy(alpha = 0.35f))
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Create Video Template",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = CapCutColors.TextPrimary
                        )
                        Text(
                            text = "${clips.size} slots · ${VideoTemplateEngine.formatSec(previewDoc.totalDurationSec)}s · ${textLayers.size} titles",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = CapCutColors.CyanAccent
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(CapCutColors.ElevatedBg)
                            .clickable(enabled = !isPublishing) { onDismiss() },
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

                // Title Input
                TemplateDarkInputField(
                    label = "Template Title",
                    value = title,
                    placeholder = "e.g. Velocity Beat Cut",
                    onValueChange = { title = it.take(48) }
                )

                // Description Input
                TemplateDarkInputField(
                    label = "Description",
                    value = description,
                    placeholder = "Short note about vibe, beats, or transitions…",
                    onValueChange = { description = it.take(140) }
                )

                // Category Chips
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Category",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CapCutColors.TextSecondary
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TEMPLATE_PUBLISH_CATEGORIES.forEach { cat ->
                            val selected = cat == selectedCategory
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (selected) CapCutColors.CyanAccent else CapCutColors.CardBg)
                                    .clickable { selectedCategory = cat }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = cat,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) CapCutColors.OnCyanDark else CapCutColors.TextPrimary
                                )
                            }
                        }
                    }
                }

                // Clip Slot Requirements Editor
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Template Slots & Required Lengths",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CapCutColors.TextSecondary
                    )
                    slotDrafts.forEachIndexed { idx, slot ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(CapCutColors.CardBg)
                                .border(0.75.dp, CapCutColors.Hairline, RoundedCornerShape(12.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BasicTextField(
                                    value = slot.label,
                                    onValueChange = { nextLabel ->
                                        slotDrafts = slotDrafts.mapIndexed { i, d ->
                                            if (i == idx) d.copy(label = nextLabel.take(24)) else d
                                        }
                                    },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        color = CapCutColors.TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = InterFontFamily
                                    ),
                                    cursorBrush = SolidColor(CapCutColors.CyanAccent),
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "≥ ${VideoTemplateEngine.formatSec(slot.requiredSourceDurationSec)}s",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CapCutColors.CyanAccent
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TemplateMediaType.entries.forEach { mType ->
                                    val selected = slot.mediaType == mType
                                    val icon = when (mType) {
                                        TemplateMediaType.VIDEO -> Lucide.Film
                                        TemplateMediaType.PHOTO -> Lucide.Image
                                        TemplateMediaType.ANY -> Lucide.Layers
                                    }
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (selected) CapCutColors.CyanAccent.copy(alpha = 0.18f) else CapCutColors.ElevatedBg)
                                            .border(
                                                0.75.dp,
                                                if (selected) CapCutColors.CyanAccent else CapCutColors.Hairline,
                                                RoundedCornerShape(8.dp)
                                            )
                                            .clickable {
                                                slotDrafts = slotDrafts.mapIndexed { i, d ->
                                                    if (i == idx) d.copy(mediaType = mType) else d
                                                }
                                            }
                                            .padding(horizontal = 6.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = if (selected) CapCutColors.CyanAccent else CapCutColors.TextMuted,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = mType.label.replace(" or ", "/"),
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = if (selected) CapCutColors.CyanAccent else CapCutColors.TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // GZIP JSON Compression Telemetry Card
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(CapCutColors.ElevatedBg)
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Lucide.Database,
                        contentDescription = null,
                        tint = CapCutColors.CyanAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = ".json (GZIP): ${VideoTemplateEngine.formatCompressionRatioLabel(compressionPreview.rawSizeBytes, compressionPreview.compressedSizeBytes)}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = CapCutColors.TextSecondary,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Publish to Community Toggle Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(CapCutColors.CardBg)
                        .clickable { publishToCommunity = !publishToCommunity }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Publish to Explore / Community",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = CapCutColors.TextPrimary
                        )
                        Text(
                            text = "Others can click Use This Template from Explore & Search",
                            fontSize = 11.sp,
                            color = CapCutColors.TextMuted
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(if (publishToCommunity) CapCutColors.CyanAccent else CapCutColors.ElevatedBg),
                        contentAlignment = Alignment.Center
                    ) {
                        if (publishToCommunity) {
                            Icon(Lucide.Check, contentDescription = null, tint = CapCutColors.OnCyanDark, modifier = Modifier.size(13.dp))
                        }
                    }
                }

                // Primary Publish CTA
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isPublishing) CapCutColors.CyanAccent.copy(alpha = 0.55f) else CapCutColors.CyanAccent)
                        .clickable(enabled = !isPublishing) {
                            if (title.trim().isBlank()) {
                                ToastManager.showToast("Please enter a template title")
                                return@clickable
                            }
                            if (clips.isEmpty()) {
                                ToastManager.showToast("Add at least 1 clip to save a template")
                                return@clickable
                            }
                            isPublishing = true
                            scope.launch {
                                val res = VideoTemplateRepository.getInstance().publishTemplate(
                                    context = context,
                                    document = previewDoc.copy(title = title.trim(), description = description.trim()),
                                    category = selectedCategory,
                                    previewBitmap = previewBitmap,
                                    publishToCommunity = publishToCommunity
                                )
                                isPublishing = false
                                res.onSuccess { saved ->
                                    ToastManager.showToast(
                                        if (publishToCommunity) "Template '${saved.title}' published!" else "Template saved locally!"
                                    )
                                    onPublished()
                                }.onFailure { err ->
                                    ToastManager.showToast(err.message ?: "Failed to save template")
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (isPublishing) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(
                                color = CapCutColors.OnCyanDark,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Compressing & Publishing…",
                                color = CapCutColors.OnCyanDark,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Lucide.Sparkles, contentDescription = null, tint = CapCutColors.OnCyanDark, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (publishToCommunity) "Publish Compressed Template" else "Save Compressed Template",
                                color = CapCutColors.OnCyanDark,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TemplateDarkInputField(
    label: String,
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = CapCutColors.TextSecondary
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(CapCutColors.CardBg)
                .border(0.75.dp, CapCutColors.Hairline, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    fontSize = 13.sp,
                    color = CapCutColors.TextMuted
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = CapCutColors.TextPrimary,
                    fontSize = 13.sp,
                    fontFamily = InterFontFamily
                ),
                cursorBrush = SolidColor(CapCutColors.CyanAccent),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
