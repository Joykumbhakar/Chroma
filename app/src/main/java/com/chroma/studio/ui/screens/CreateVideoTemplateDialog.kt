package com.chroma.studio.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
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
import com.chroma.studio.model.VideoTemplateDocument
import com.chroma.studio.model.VideoTemplateRecord
import com.chroma.studio.model.VideoTemplateSlotSpec
import com.chroma.studio.ui.components.ConfigureDialogEdgeToEdge
import com.chroma.studio.ui.components.ToastManager
import com.chroma.studio.ui.theme.InterFontFamily
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.ArrowRight
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Database
import com.composables.icons.lucide.Film
import com.composables.icons.lucide.Globe
import com.composables.icons.lucide.Image
import com.composables.icons.lucide.Layers
import com.composables.icons.lucide.Lock
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Minus
import com.composables.icons.lucide.Music
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Share2
import com.composables.icons.lucide.Sparkles
import com.composables.icons.lucide.X
import java.io.File
import kotlinx.coroutines.launch

private val TEMPLATE_PUBLISH_CATEGORIES = listOf(
    "Trending",
    "Flash",
    "Cinematic",
    "Velocity",
    "Retro",
    "Travel",
    "Aesthetic"
)

private enum class ShareAsTemplateStep(val stepNumber: Int, val title: String) {
    DETAILS(1, "Template Details"),
    SLOTS(2, "Clip Slots & Edits"),
    SHARE(3, "Visibility & Share")
}

/**
 * Guided 3-step CapCut-style dialog inside FinalCutProVideoEditorScreen allowing creators to
 * share an edited Flash timeline (cuts, keyframes, LUTs, VFX, transitions, audio, titles) as
 * a compressed `.json` template on Community Explore/Search.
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
    val initialDoc = remember(
        clips, textLayers, customAudio, aspectRatio, canvasBackground,
        dialogueGainDb, voiceIsolation, aiMaskEnabled, bokehAperture
    ) {
        val drafts = buildEditableSlotDrafts(context, clips)
        buildTemplateDocumentFromFcp(
            title = "",
            description = "",
            tags = listOf("trending"),
            clips = clips,
            slotDrafts = drafts,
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

    ShareAsTemplateStepsDialog(
        initialDocument = initialDoc,
        initialCategory = "Trending",
        previewBitmap = previewBitmap,
        onDismiss = onDismiss,
        onPublished = { onPublished() }
    )
}

/**
 * Reusable 3-step guided wizard ("Details" -> "Clip Slots & Edits" -> "Visibility & Share")
 * used from both [FinalCutProVideoEditorScreen] and [PostCreationFlowScreen].
 */
@Composable
internal fun ShareAsTemplateStepsDialog(
    initialDocument: VideoTemplateDocument,
    initialCategory: String = "Trending",
    initialPublishToCommunity: Boolean = true,
    previewBitmap: Bitmap? = null,
    previewVideoFile: File? = null,
    fallbackMediaUri: Uri? = null,
    onDismiss: () -> Unit,
    onAttachToPost: ((document: VideoTemplateDocument, category: String, publishToCommunity: Boolean) -> Unit)? = null,
    onPublished: (VideoTemplateRecord) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var currentStep by remember { mutableStateOf(ShareAsTemplateStep.DETAILS) }
    var title by remember(initialDocument.id) {
        mutableStateOf(
            initialDocument.title
                .takeIf { it.isNotBlank() && it != "Untitled Template" && it != "Flash Video Template" }
                .orEmpty()
        )
    }
    var description by remember(initialDocument.id) { mutableStateOf(initialDocument.description) }
    var tagsInput by remember(initialDocument.id) {
        mutableStateOf(
            initialDocument.tags
                .filterNot { tag -> TEMPLATE_PUBLISH_CATEGORIES.any { it.equals(tag, ignoreCase = true) } }
                .joinToString(", ") { "#${it.removePrefix("#")}" }
        )
    }
    var selectedCategory by remember(initialCategory) {
        mutableStateOf(TEMPLATE_PUBLISH_CATEGORIES.firstOrNull { it.equals(initialCategory, ignoreCase = true) } ?: "Trending")
    }
    var publishToCommunity by remember(initialPublishToCommunity) { mutableStateOf(initialPublishToCommunity) }
    var editableSlots by remember(initialDocument.id) {
        mutableStateOf(
            initialDocument.slots.ifEmpty {
                listOf(VideoTemplateSlotSpec(slotIndex = 0, label = "Main Clip", requiredDurationSec = 5f))
            }
        )
    }
    var isPublishing by remember { mutableStateOf(false) }
    var publishedRecord by remember { mutableStateOf<VideoTemplateRecord?>(null) }

    val workingDoc = remember(title, description, tagsInput, selectedCategory, editableSlots, initialDocument) {
        val parsedTags = tagsInput
            .split(',', ' ', '\n')
            .map { it.trim().removePrefix("#").lowercase() }
            .filter { it.isNotBlank() }
        val cleanTags = (parsedTags + selectedCategory)
            .map { it.trim().removePrefix("#").lowercase() }
            .filter { it.isNotBlank() }
            .distinct()
        initialDocument.copy(
            title = title.trim().ifBlank { "My Video Template" },
            description = description.trim(),
            slots = editableSlots,
            tags = cleanTags
        )
    }
    val compressionPreview = remember(workingDoc) {
        VideoTemplateEngine.compressToStoragePayload(workingDoc)
    }

    fun stepBackOrDismiss() {
        if (isPublishing) return
        if (publishedRecord != null) {
            onPublished(publishedRecord!!)
            return
        }
        when (currentStep) {
            ShareAsTemplateStep.DETAILS -> onDismiss()
            ShareAsTemplateStep.SLOTS -> currentStep = ShareAsTemplateStep.DETAILS
            ShareAsTemplateStep.SHARE -> currentStep = ShareAsTemplateStep.SLOTS
        }
    }

    BackHandler(onBack = ::stepBackOrDismiss)

    fun publishNow() {
        if (title.trim().isBlank()) {
            ToastManager.showToast("Please enter a template title")
            currentStep = ShareAsTemplateStep.DETAILS
            return
        }
        if (editableSlots.isEmpty()) {
            ToastManager.showToast("Add at least 1 clip slot")
            return
        }
        isPublishing = true
        scope.launch {
            val res = VideoTemplateRepository.getInstance().publishTemplate(
                context = context,
                document = workingDoc.copy(title = title.trim(), description = description.trim()),
                category = selectedCategory,
                previewBitmap = previewBitmap,
                previewVideoFile = previewVideoFile,
                fallbackMediaUri = fallbackMediaUri,
                publishToCommunity = publishToCommunity
            )
            isPublishing = false
            res.onSuccess { saved ->
                publishedRecord = saved
                ToastManager.showToast(
                    if (publishToCommunity) "Template '${saved.title}' published!" else "Template saved locally!"
                )
            }.onFailure { err ->
                ToastManager.showToast(err.message ?: "Failed to save template")
            }
        }
    }

    Dialog(
        onDismissRequest = { if (!isPublishing) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        ConfigureDialogEdgeToEdge(isDark = true)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.74f))
                .clickable(enabled = !isPublishing) {
                    if (publishedRecord != null) onPublished(publishedRecord!!) else onDismiss()
                },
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
                    .heightIn(max = 670.dp)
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

                val doneRecord = publishedRecord
                if (doneRecord != null) {
                    // ── Completion / Share Confirmation State ──────────────────
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(CapCutColors.CyanAccent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Lucide.Check,
                                contentDescription = "Published",
                                tint = CapCutColors.CyanAccent,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Text(
                            text = if (publishToCommunity) "Shared as Video Template!" else "Template Saved Locally",
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = CapCutColors.TextPrimary
                        )
                        Text(
                            text = "${doneRecord.title} · ${doneRecord.slotCount} ${if (doneRecord.slotCount == 1) "slot" else "slots"} · ${VideoTemplateEngine.formatSec(doneRecord.totalDurationSec)}s",
                            fontSize = 12.5.sp,
                            color = CapCutColors.TextSecondary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (publishToCommunity) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(CapCutColors.ElevatedBg)
                                        .clickable {
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(
                                                    Intent.EXTRA_TEXT,
                                                    "Try my \"${doneRecord.title}\" Flash template on Oscellion: https://oscellion.app/template/${doneRecord.id}"
                                                )
                                            }
                                            context.startActivity(Intent.createChooser(sendIntent, "Share Template"))
                                        },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Lucide.Share2, contentDescription = null, tint = CapCutColors.CyanAccent, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Share Link", color = CapCutColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(CapCutColors.CyanAccent)
                                    .clickable { onPublished(doneRecord) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Done", color = CapCutColors.OnCyanDark, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                        }
                    }
                } else {
                    // ── Top Header + Step Progress Bar ────────────────────────
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (currentStep != ShareAsTemplateStep.DETAILS) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(CapCutColors.ElevatedBg)
                                        .clickable(enabled = !isPublishing) { stepBackOrDismiss() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Lucide.ArrowLeft, contentDescription = "Back", tint = CapCutColors.TextPrimary, modifier = Modifier.size(15.dp))
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Step ${currentStep.stepNumber} of 3 · ${currentStep.title}",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = CapCutColors.CyanAccent
                                )
                                Text(
                                    text = "Share as Video Template",
                                    fontFamily = InterFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    color = CapCutColors.TextPrimary
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(CapCutColors.ElevatedBg)
                                .clickable(enabled = !isPublishing) { onDismiss() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Lucide.X, contentDescription = "Close", tint = CapCutColors.TextSecondary, modifier = Modifier.size(15.dp))
                        }
                    }

                    // 3-Segment Stepper Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ShareAsTemplateStep.entries.forEach { step ->
                            val reached = step.stepNumber <= currentStep.stepNumber
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(enabled = !isPublishing && step.stepNumber < currentStep.stepNumber) {
                                        currentStep = step
                                    },
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.5.dp)
                                        .clip(CircleShape)
                                        .background(if (reached) CapCutColors.CyanAccent else CapCutColors.ElevatedBg)
                                )
                                Text(
                                    text = "${step.stepNumber}. ${step.title}",
                                    fontSize = 10.sp,
                                    fontWeight = if (step == currentStep) FontWeight.Bold else FontWeight.Medium,
                                    color = if (reached) CapCutColors.TextPrimary else CapCutColors.TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // ── Step Body ─────────────────────────────────────────────
                    when (currentStep) {
                        ShareAsTemplateStep.DETAILS -> {
                            // Summary & Preview Thumbnail Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(CapCutColors.CardBg)
                                    .border(0.75.dp, CapCutColors.Hairline, RoundedCornerShape(12.dp))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(46.dp)
                                        .aspectRatio(9f / 16f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            Brush.linearGradient(listOf(Color(0xFF0066C0), Color(0xFF00D2FF)))
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (previewBitmap != null) {
                                        Image(
                                            bitmap = previewBitmap.asImageBitmap(),
                                            contentDescription = "Template preview",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(Lucide.Film, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = "${editableSlots.size} ${if (editableSlots.size == 1) "Clip Slot" else "Clip Slots"} · ${VideoTemplateEngine.formatSec(workingDoc.totalDurationSec)}s",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = CapCutColors.TextPrimary
                                    )
                                    val extras = buildList {
                                        if (workingDoc.textLayers.isNotEmpty()) add("${workingDoc.textLayers.size} text")
                                        val audioTitle = workingDoc.audio?.musicTitle?.takeIf { it.isNotBlank() } ?: workingDoc.audio?.name
                                        if (!audioTitle.isNullOrBlank()) add(audioTitle)
                                    }.joinToString(" · ")
                                    Text(
                                        text = extras.ifBlank { "Cuts, effects & timing preserved" },
                                        fontSize = 11.5.sp,
                                        color = CapCutColors.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            TemplateDarkInputField(
                                label = "Template Title",
                                value = title,
                                placeholder = "e.g. Velocity Beat Cut",
                                onValueChange = { title = it.take(48) }
                            )

                            TemplateDarkInputField(
                                label = "Description",
                                value = description,
                                placeholder = "Short note about vibe, beats, or transitions…",
                                onValueChange = { description = it.take(140) }
                            )

                            TemplateDarkInputField(
                                label = "Hashtags",
                                value = tagsInput,
                                placeholder = "#velocity, #cinematic, #travel",
                                onValueChange = { tagsInput = it.take(90) }
                            )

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

                            // Step 1 Next CTA
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(CapCutColors.CyanAccent)
                                    .clickable {
                                        if (title.trim().isBlank()) {
                                            ToastManager.showToast("Please enter a template title")
                                        } else {
                                            currentStep = ShareAsTemplateStep.SLOTS
                                        }
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "Next: Clip Slots & Edits",
                                    color = CapCutColors.OnCyanDark,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Spacer(Modifier.width(6.dp))
                                Icon(Lucide.ArrowRight, contentDescription = null, tint = CapCutColors.OnCyanDark, modifier = Modifier.size(16.dp))
                            }
                        }

                        ShareAsTemplateStep.SLOTS -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Customize each replaceable clip slot and review preserved effects:",
                                    fontSize = 12.sp,
                                    color = CapCutColors.TextSecondary
                                )
                                editableSlots.forEachIndexed { idx, slot ->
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
                                                    editableSlots = editableSlots.mapIndexed { i, d ->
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
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .clip(CircleShape)
                                                        .background(CapCutColors.ElevatedBg)
                                                        .clickable {
                                                            editableSlots = editableSlots.mapIndexed { i, d ->
                                                                if (i == idx) d.copy(requiredDurationSec = (d.requiredDurationSec - 0.5f).coerceIn(0.5f, 30f)) else d
                                                            }
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Lucide.Minus, contentDescription = "Decrease duration", tint = CapCutColors.TextSecondary, modifier = Modifier.size(11.dp))
                                                }
                                                Text(
                                                    text = "${VideoTemplateEngine.formatSec(slot.requiredDurationSec)}s",
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = CapCutColors.CyanAccent
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .clip(CircleShape)
                                                        .background(CapCutColors.ElevatedBg)
                                                        .clickable {
                                                            editableSlots = editableSlots.mapIndexed { i, d ->
                                                                if (i == idx) d.copy(requiredDurationSec = (d.requiredDurationSec + 0.5f).coerceIn(0.5f, 30f)) else d
                                                            }
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Lucide.Plus, contentDescription = "Increase duration", tint = CapCutColors.TextSecondary, modifier = Modifier.size(11.dp))
                                                }
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Requires ≥ ${VideoTemplateEngine.formatSec(slot.requiredSourceDurationSec)}s clip",
                                                fontSize = 10.5.sp,
                                                color = CapCutColors.TextMuted
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (slot.durationLocked) CapCutColors.CyanAccent.copy(alpha = 0.16f)
                                                        else CapCutColors.ElevatedBg
                                                    )
                                                    .border(
                                                        0.75.dp,
                                                        if (slot.durationLocked) CapCutColors.CyanAccent.copy(alpha = 0.5f) else CapCutColors.Hairline,
                                                        CircleShape
                                                    )
                                                    .clickable {
                                                        editableSlots = editableSlots.mapIndexed { i, d ->
                                                            if (i == idx) d.copy(durationLocked = !d.durationLocked) else d
                                                        }
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Lucide.Lock,
                                                    contentDescription = null,
                                                    tint = if (slot.durationLocked) CapCutColors.CyanAccent else CapCutColors.TextMuted,
                                                    modifier = Modifier.size(10.dp)
                                                )
                                                Text(
                                                    text = if (slot.durationLocked) "Beat Locked" else "Flexible Length",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = if (slot.durationLocked) CapCutColors.CyanAccent else CapCutColors.TextSecondary
                                                )
                                            }
                                        }

                                        val editChips = buildList {
                                            if (slot.speed != 1f) add("${slot.speed}x speed")
                                            if (slot.lutName != "NONE") add("LUT: ${slot.lutName}")
                                            if (slot.effectName != "NONE") add("FX: ${slot.effectName}")
                                            if (slot.animationName != "NONE") add("Anim: ${slot.animationName}")
                                            if (slot.transitionToNextName != "NONE") add("Cut: ${slot.transitionToNextName}")
                                        }
                                        if (editChips.isNotEmpty()) {
                                            Row(
                                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                editChips.forEach { badge ->
                                                    Text(
                                                        text = badge,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = CapCutColors.CyanAccent,
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(6.dp))
                                                            .background(CapCutColors.CyanAccent.copy(alpha = 0.14f))
                                                            .padding(horizontal = 7.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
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
                                                            editableSlots = editableSlots.mapIndexed { i, d ->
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

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(0.9f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(CapCutColors.ElevatedBg)
                                        .clickable { currentStep = ShareAsTemplateStep.DETAILS },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Back", color = CapCutColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                }
                                Row(
                                    modifier = Modifier
                                        .weight(1.6f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(CapCutColors.CyanAccent)
                                        .clickable { currentStep = ShareAsTemplateStep.SHARE },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text("Next: Share Settings", color = CapCutColors.OnCyanDark, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Lucide.ArrowRight, contentDescription = null, tint = CapCutColors.OnCyanDark, modifier = Modifier.size(16.dp))
                                }
                            }
                        }

                        ShareAsTemplateStep.SHARE -> {
                            // Publish to Community Toggle Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(CapCutColors.CardBg)
                                    .border(
                                        0.75.dp,
                                        if (publishToCommunity) CapCutColors.CyanAccent.copy(alpha = 0.55f) else CapCutColors.Hairline,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { publishToCommunity = !publishToCommunity }
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (publishToCommunity) Lucide.Globe else Lucide.Lock,
                                    contentDescription = null,
                                    tint = if (publishToCommunity) CapCutColors.CyanAccent else CapCutColors.TextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (publishToCommunity) "Publish to Explore & Trending Templates" else "Save Privately on Device (.json)",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = CapCutColors.TextPrimary
                                    )
                                    Text(
                                        text = if (publishToCommunity) {
                                            "Anyone can discover & tap Use This Template in Explore"
                                        } else {
                                            "Only saved offline on this device; hidden from Community"
                                        },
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
                                Icon(Lucide.Database, contentDescription = null, tint = CapCutColors.CyanAccent, modifier = Modifier.size(15.dp))
                                Text(
                                    text = ".json (GZIP): ${VideoTemplateEngine.formatCompressionRatioLabel(compressionPreview.rawSizeBytes, compressionPreview.compressedSizeBytes)}",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = CapCutColors.TextSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Review Checklist Card
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(CapCutColors.CardBg)
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Ready to Share · ${title.trim()} ($selectedCategory)",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CapCutColors.TextPrimary
                                )
                                Text(
                                    text = "${editableSlots.size} clip ${if (editableSlots.size == 1) "slot" else "slots"} · ${VideoTemplateEngine.formatSec(workingDoc.totalDurationSec)}s · ${workingDoc.textLayers.size} titles",
                                    fontSize = 11.5.sp,
                                    color = CapCutColors.TextSecondary
                                )
                                workingDoc.audio?.let { audio ->
                                    val audioName = audio.musicTitle?.takeIf { it.isNotBlank() } ?: audio.name
                                    if (audioName.isNotBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(Lucide.Music, contentDescription = null, tint = CapCutColors.CyanAccent, modifier = Modifier.size(12.dp))
                                            Text(audioName, fontSize = 11.5.sp, color = CapCutColors.CyanAccent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }

                            if (onAttachToPost != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(CapCutColors.CyanAccent.copy(alpha = 0.16f))
                                        .border(1.dp, CapCutColors.CyanAccent.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                        .clickable(enabled = !isPublishing) {
                                            onAttachToPost(
                                                workingDoc.copy(title = title.trim(), description = description.trim()),
                                                selectedCategory,
                                                publishToCommunity
                                            )
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Save & Bundle with Flash Post",
                                        color = CapCutColors.CyanAccent,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isPublishing) CapCutColors.CyanAccent.copy(alpha = 0.55f) else CapCutColors.CyanAccent)
                                    .clickable(enabled = !isPublishing) { publishNow() },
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
                                            text = if (publishToCommunity) "Publish Template Now" else "Save Local Template",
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
