package com.chroma.studio.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.ColorMatrix as AndroidColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint as AndroidPaint
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.chroma.studio.chat.sound.SoundManager
import com.chroma.studio.data.AttachedMusicSelection
import com.chroma.studio.data.DiscoverRepository
import com.chroma.studio.data.DraftPostRepository
import com.chroma.studio.data.FlashUploadManager
import com.chroma.studio.data.PendingEditedTemplateRecipeStore
import com.chroma.studio.data.SavedAccountManager
import com.chroma.studio.data.StoryRepository
import com.chroma.studio.data.VideoTemplateEngine
import com.chroma.studio.data.VideoTemplateRepository
import com.chroma.studio.data.WorkRepository
import com.chroma.studio.model.ChromaWork
import com.chroma.studio.model.CreatorPostDraft
import com.chroma.studio.model.DiscoverPost
import com.chroma.studio.model.FlashMediaType
import com.chroma.studio.model.FlashVideo
import com.chroma.studio.model.GradientLayer
import com.chroma.studio.model.UserProfile
import com.chroma.studio.model.VideoTemplateDocument
import com.chroma.studio.ui.components.AppleSwitch
import com.chroma.studio.ui.components.AspectRatioShapeIcon
import com.chroma.studio.ui.components.CanvasPreview
import com.chroma.studio.ui.components.FrameRatio
import com.chroma.studio.ui.components.GalleryMediaTypeFilter
import com.chroma.studio.ui.components.Hig3DCapsuleButton
import com.chroma.studio.ui.components.HigBottomActionBar
import com.chroma.studio.ui.components.HigCapsuleTextField
import com.chroma.studio.ui.components.HigCard
import com.chroma.studio.ui.components.HigHairlineDivider
import com.chroma.studio.ui.components.HigIconBadge
import com.chroma.studio.ui.components.HigIcons
import com.chroma.studio.ui.components.HigSectionHeader
import com.chroma.studio.ui.components.HigSegmentedControl
import com.chroma.studio.ui.components.HigSettingToggleRow
import com.chroma.studio.ui.components.HigTheme
import com.chroma.studio.ui.components.HigTopNavBar
import com.chroma.studio.ui.components.IosAlertDialog
import com.chroma.studio.ui.components.IosAvatarView
import com.chroma.studio.ui.components.LocalHigColors
import com.chroma.studio.ui.components.OneUiGlassCard
import com.chroma.studio.ui.components.OneUiIconBadge
import com.chroma.studio.ui.components.OneUiSettingsGroup
import com.chroma.studio.ui.components.OscellionGalleryLayout
import com.chroma.studio.ui.components.ToastManager
import com.chroma.studio.ui.components.VerifiedBadge
import com.chroma.studio.ui.theme.InterFontFamily
import com.chroma.studio.ui.theme.LocalOscellionColors
import com.chroma.studio.utils.VideoProcessor
import com.chroma.studio.utils.compressImageToUnder50KB
import com.chroma.studio.viewmodel.DiscoverViewModel
import com.chroma.studio.viewmodel.FlashViewModel
import com.chroma.studio.viewmodel.StoryViewModel
import com.composables.icons.lucide.*
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Universal Post Types for Chroma Studio Creator System.
 */
enum class PostType(val id: String, val title: String, val subtitle: String, val icon: ImageVector) {
    PHOTO("photo", "Post", "Multi-Image & Carousel", Lucide.Image),
    FLASH("flash", "Flash", "Short-Form Video & Flashes", Lucide.Film),
    STORY("story", "Story", "Ephemeral 24h Status", Lucide.CirclePlus),
    WORK("work", "Work", "Portfolio Showcase & Masterwork", Lucide.Palette)
}

/**
 * 3-Stage Universal Post Creation Flow
 * Following Samsung One UI 7.0 design principles.
 */
enum class PostCreationStep {
    MEDIA_PICKER,   // Stage 1: Select media source / project
    IMAGE_EDITOR,   // Stage 2: Dedicated Apple/One UI Editor & Studio Preview
    POST_DETAILS    // Stage 3: Title/Caption, metadata, tags, audience, permissions & publishing
}

/**
 * Quick Filter Presets
 */
data class QuickFilterPreset(
    val id: String,
    val name: String,
    val description: String,
    val matrix: FloatArray
)

private val QUICK_FILTER_PRESETS = listOf(
    QuickFilterPreset(
        id = "normal",
        name = "Normal",
        description = "Original natural look",
        matrix = floatArrayOf(
            1f, 0f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f, 0f,
            0f, 0f, 1f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    QuickFilterPreset(
        id = "vivid",
        name = "Vivid",
        description = "Enhanced saturation & punchy vibrance",
        matrix = floatArrayOf(
            1.18f, 0f, 0f, 0f, 5f,
            0f, 1.18f, 0f, 0f, 5f,
            0f, 0f, 1.18f, 0f, 5f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    QuickFilterPreset(
        id = "film_35mm",
        name = "35mm Film",
        description = "Warm analog golden tones with soft blacks",
        matrix = floatArrayOf(
            1.15f, 0.05f, 0.02f, 0f, 12f,
            0.02f, 1.05f, 0.03f, 0f, 6f,
            0.01f, 0.04f, 0.95f, 0f, -6f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    QuickFilterPreset(
        id = "clarendon",
        name = "Clarendon",
        description = "Cool shadows with intense warm highlights",
        matrix = floatArrayOf(
            1.20f, 0f, 0f, 0f, 4f,
            0f, 1.15f, 0f, 0f, 2f,
            0f, 0f, 1.30f, 0f, 10f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    QuickFilterPreset(
        id = "mono_noir",
        name = "Mono Noir",
        description = "Deep blacks, studio contrast monochrome",
        matrix = floatArrayOf(
            0.30f, 0.59f, 0.11f, 0f, -5f,
            0.30f, 0.59f, 0.11f, 0f, -5f,
            0.30f, 0.59f, 0.11f, 0f, -5f,
            0f, 0f, 0f, 1f, 0f
        )
    ),
    QuickFilterPreset(
        id = "cyber_pop",
        name = "Cyber Pop",
        description = "Punchy high-fashion saturated tones",
        matrix = floatArrayOf(
            1.28f, -0.05f, 0.05f, 0f, 10f,
            -0.05f, 1.25f, -0.05f, 0f, 8f,
            0.05f, -0.05f, 1.30f, 0f, 12f,
            0f, 0f, 0f, 1f, 0f
        )
    )
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PostCreationFlowScreen(
    initialPostType: PostType = PostType.PHOTO,
    initialMediaUri: Uri? = null,
    initialPhotoUri: Uri? = initialMediaUri,
    initialMediaUris: List<Uri> = emptyList(),
    initialTrimStartMs: Long = 0L,
    initialTrimEndMs: Long = 60000L,
    initialDraftId: String? = null,
    initialWorkId: String? = null,
    openAtDetails: Boolean = false,
    remixedFromPostId: String? = null,
    remixedFromAuthorUsername: String? = null,
    initialCaption: String = "",
    flashViewModel: FlashViewModel? = null,
    discoverViewModel: DiscoverViewModel? = null,
    onNavigateToDrafts: (() -> Unit)? = null,
    onFinish: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val colors = LocalOscellionColors.current
    val scope = rememberCoroutineScope()
    val discoverRepo = remember { DiscoverRepository() }
    val workRepo = remember { WorkRepository(context) }
    val draftRepo = remember { DraftPostRepository(context) }
    val activeRemixConfig = remember(initialDraftId) { com.chroma.studio.data.FlashRemixHandoffStore.peek() }
    val allDrafts by draftRepo.draftsFlow.collectAsState()
    val storyVm: StoryViewModel = viewModel()
    val flashVm: FlashViewModel = flashViewModel ?: viewModel()
    val discoverVm: DiscoverViewModel = discoverViewModel ?: viewModel()
    val onlyFriendsIds by storyVm.onlyFriendsIds.collectAsState()
    val flashIsUploading by flashVm.isUploading.collectAsState()
    val flashUploadProgress by flashVm.uploadProgress.collectAsState()

    val loadedDraft = remember(initialDraftId) {
        initialDraftId?.takeIf { it.isNotBlank() }?.let { draftRepo.getDraftById(it) }
    }
    val effectiveRemixPostId = remixedFromPostId ?: activeRemixConfig?.sourcePostId ?: loadedDraft?.remixedFromPostId
    val effectiveRemixAuthorId = activeRemixConfig?.sourceAuthorId ?: loadedDraft?.remixedFromAuthorId
    val effectiveRemixAuthorUsername = remixedFromAuthorUsername ?: activeRemixConfig?.sourceAuthorUsername ?: loadedDraft?.remixedFromAuthorUsername
    val effectiveRemixVideoUrl = activeRemixConfig?.sourceVideoUrl ?: loadedDraft?.remixedFromVideoUrl
    val effectiveRemixMode = activeRemixConfig?.mode?.key ?: loadedDraft?.remixMode
    val effectiveStitchStartMs = activeRemixConfig?.stitchTrimStartMs ?: loadedDraft?.stitchTrimStartMs ?: 0L
    val effectiveStitchEndMs = activeRemixConfig?.stitchTrimEndMs ?: loadedDraft?.stitchTrimEndMs ?: 0L
    var activeDraftId by remember(initialDraftId) {
        mutableStateOf(initialDraftId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString())
    }

    // Active Post Type (restores from draft when resuming)
    var currentPostType by remember {
        mutableStateOf(
            when (loadedDraft?.mode?.lowercase()) {
                "flash" -> PostType.FLASH
                "work" -> PostType.WORK
                "story" -> PostType.STORY
                "post" -> PostType.PHOTO
                else -> initialPostType
            }
        )
    }

    val effectiveInitialUri = initialMediaUri ?: initialPhotoUri
    val draftInitialUris = remember(loadedDraft) {
        if (loadedDraft == null) emptyList()
        else buildList {
            loadedDraft.videoUri?.takeIf { it.isNotBlank() }?.let { add(Uri.parse(it)) }
            loadedDraft.imageUris.forEach { raw ->
                raw.takeIf { it.isNotBlank() }?.let { add(Uri.parse(it)) }
            }
        }.distinct()
    }
    val effectiveInitialUris = remember(initialMediaUris, effectiveInitialUri, draftInitialUris) {
        when {
            initialMediaUris.isNotEmpty() -> initialMediaUris
            effectiveInitialUri != null -> listOf(effectiveInitialUri)
            else -> draftInitialUris
        }
    }

    // Navigation Step
    var currentStep by remember {
        mutableStateOf(
            when {
                openAtDetails && (effectiveInitialUris.isNotEmpty() || !initialWorkId.isNullOrBlank() || loadedDraft?.workIds?.isNotEmpty() == true || loadedDraft?.useGradientCanvas == true) ->
                    PostCreationStep.POST_DETAILS
                !initialWorkId.isNullOrBlank() -> PostCreationStep.IMAGE_EDITOR
                effectiveInitialUris.isNotEmpty() -> PostCreationStep.IMAGE_EDITOR
                loadedDraft != null && (loadedDraft.workIds.isNotEmpty() || loadedDraft.useGradientCanvas) -> PostCreationStep.POST_DETAILS
                else -> PostCreationStep.MEDIA_PICKER
            }
        )
    }

    // Media & Editing States
    var selectedPhotoUris by remember {
        mutableStateOf<List<Uri>>(effectiveInitialUris)
    }
    var currentPhotoIndex by remember { mutableIntStateOf(0) }
    var editedPhotoUris by remember { mutableStateOf<Map<Uri, Uri>>(emptyMap()) }
    val rawPhotoUri: Uri? by remember {
        derivedStateOf { selectedPhotoUris.getOrNull(currentPhotoIndex) ?: selectedPhotoUris.firstOrNull() }
    }
    val editedPhotoUri: Uri? by remember {
        derivedStateOf { rawPhotoUri?.let { editedPhotoUris[it] } }
    }

    // Work-specific Project selection state
    var selectedLocalWork by remember { mutableStateOf<ChromaWork?>(null) }
    var userSavedWorks by remember { mutableStateOf<List<ChromaWork>>(emptyList()) }
    LaunchedEffect(currentPostType, loadedDraft, initialWorkId) {
        if (currentPostType == PostType.WORK) {
            withContext(Dispatchers.IO) {
                try {
                    val loaded = workRepo.loadActiveWorks()
                    withContext(Dispatchers.Main) {
                        userSavedWorks = loaded
                        val targetWorkId = initialWorkId?.takeIf { it.isNotBlank() } ?: loadedDraft?.workIds?.firstOrNull()
                        if (selectedLocalWork == null && !targetWorkId.isNullOrBlank()) {
                            selectedLocalWork = loaded.firstOrNull { it.id == targetWorkId }
                        }
                    }
                } catch (_: Exception) {}
            }
        }
    }

    // Story-specific states
    var useGradientCanvas by remember { mutableStateOf(loadedDraft?.useGradientCanvas ?: false) }
    var storyGradientIndex by remember { mutableIntStateOf(loadedDraft?.storyGradientIndex ?: 0) }
    var storyHeadline by remember { mutableStateOf(loadedDraft?.storyHeadline.orEmpty()) }
    var storyBody by remember { mutableStateOf(loadedDraft?.storyBody.orEmpty()) }

    // Flash-specific states
    var flashTrimStartMs by remember {
        mutableLongStateOf(loadedDraft?.flashTrimStartMs ?: initialTrimStartMs)
    }
    var flashTrimEndMs by remember {
        mutableLongStateOf(
            when {
                loadedDraft != null && loadedDraft.flashTrimEndMs > 0L -> loadedDraft.flashTrimEndMs
                initialTrimEndMs > 0L -> initialTrimEndMs
                else -> 60000L
            }
        )
    }
    var customCoverUri by remember {
        mutableStateOf(loadedDraft?.customCoverUri?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) })
    }
    var selectedCoverFrameMs by remember {
        mutableLongStateOf(loadedDraft?.selectedCoverFrameMs ?: flashTrimStartMs)
    }
    var flashThumbnailBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showCoverPickerSheet by remember { mutableStateOf(false) }
    var audioTrackName by remember(effectiveRemixAuthorUsername, loadedDraft) {
        val pending = com.chroma.studio.data.PendingMusicHandoff.peek()
        mutableStateOf(
            when {
                pending != null -> "${pending.title} · ${pending.artist}"
                !loadedDraft?.musicTitle.isNullOrBlank() ->
                    "${loadedDraft.musicTitle} · ${loadedDraft.musicArtist.orEmpty().ifBlank { "Chroma Music" }}"
                !effectiveRemixAuthorUsername.isNullOrBlank() -> "Original audio · @$effectiveRemixAuthorUsername"
                else -> "Original Audio"
            }
        )
    }

    // Aspect Ratio & Filters
    var selectedAspectRatio by remember {
        mutableStateOf(
            loadedDraft?.aspectRatio?.takeIf { it.isNotBlank() }
                ?: when (currentPostType) {
                    PostType.PHOTO -> "4:5"
                    PostType.FLASH -> "9:16"
                    PostType.WORK -> "4:3"
                    PostType.STORY -> "9:16"
                }
        )
    }
    var selectedFilterIndex by remember { mutableIntStateOf(0) }
    var brightnessOffset by remember { mutableFloatStateOf(0f) }
    var contrastScale by remember { mutableFloatStateOf(1f) }

    // Work category, title & details
    var workCategory by remember { mutableStateOf(loadedDraft?.workCategory?.ifBlank { "Digital Art" } ?: "Digital Art") }
    var workToolsUsed by remember {
        mutableStateOf(
            loadedDraft?.workToolsUsed?.takeIf { it.isNotEmpty() } ?: listOf("Chroma Studio")
        )
    }
    var workTitle by remember {
        mutableStateOf(
            loadedDraft?.takeIf { it.mode.equals("work", ignoreCase = true) }?.title.orEmpty()
        )
    }
    var allowDownload by remember { mutableStateOf(loadedDraft?.allowDownloads ?: true) }
    var editingWorkPhoto by remember { mutableStateOf(false) }

    // Post Details Input States
    var caption by remember {
        mutableStateOf(
            when {
                initialCaption.isNotBlank() -> initialCaption
                !loadedDraft?.description.isNullOrBlank() -> loadedDraft.description.orEmpty()
                !loadedDraft?.title.isNullOrBlank() && currentPostType != PostType.WORK -> loadedDraft.title.orEmpty()
                !effectiveRemixAuthorUsername.isNullOrBlank() -> "Remix with @$effectiveRemixAuthorUsername "
                else -> ""
            }
        )
    }
    LaunchedEffect(selectedLocalWork) {
        val w = selectedLocalWork ?: return@LaunchedEffect
        if (workTitle.isBlank()) workTitle = w.name
        if (caption.isBlank()) caption = w.description
    }
    var tags by remember {
        mutableStateOf(
            loadedDraft?.hashtags?.takeIf { it.isNotEmpty() }
                ?: when (currentPostType) {
                    PostType.PHOTO -> listOf("art", "creative", "photo")
                    PostType.FLASH -> listOf("flash", "flashes", "motion")
                    PostType.WORK -> listOf("design", "branding", "artwork")
                    PostType.STORY -> listOf("moment", "daily")
                }
        )
    }
    var tagInput by remember { mutableStateOf("") }
    var mentions by remember { mutableStateOf(loadedDraft?.mentions.orEmpty()) }
    var mentionInput by remember { mutableStateOf("") }
    var invitedCollaborators by remember { mutableStateOf(loadedDraft?.collaborators.orEmpty()) }
    var showCollabPickerSheet by remember { mutableStateOf(false) }
    var selectedMusic by remember {
        mutableStateOf<AttachedMusicSelection?>(
            com.chroma.studio.data.PendingMusicHandoff.peek()
                ?: loadedDraft?.takeIf { !it.musicTrackId.isNullOrBlank() || !it.musicTitle.isNullOrBlank() }?.let { d ->
                    AttachedMusicSelection(
                        trackId = d.musicTrackId.orEmpty(),
                        title = d.musicTitle.orEmpty(),
                        artist = d.musicArtist.orEmpty(),
                        album = d.musicAlbum.orEmpty(),
                        coverUrl = d.musicCoverUrl.orEmpty(),
                        audioUrl = d.musicAudioUrl.orEmpty(),
                        startSec = d.musicStartSec,
                        durationSec = d.musicDurationSec.coerceAtLeast(5),
                        totalTrackSec = d.musicDurationSec.coerceAtLeast(30),
                        showLyricsSticker = d.musicShowLyrics
                    )
                }
        )
    }
    var showMusicPickerSheet by remember { mutableStateOf(false) }
    var locationInput by remember { mutableStateOf(loadedDraft?.location.orEmpty()) }
    var selectedAudience by remember {
        mutableStateOf(
            when (loadedDraft?.audienceVisibility?.lowercase()) {
                "followers" -> "Followers"
                "only_friends" -> "Only Friends"
                else -> "Public"
            }
        )
    }
    var hideLikesCount by remember { mutableStateOf(loadedDraft?.hideLikeCount ?: false) }
    var turnOffComments by remember { mutableStateOf(loadedDraft?.turnOffComments ?: false) }
    var allowRemix by remember { mutableStateOf(!(loadedDraft?.turnOffRemix ?: false)) }
    var allowVisualRemix by remember { mutableStateOf(loadedDraft?.allowVisualRemix ?: true) }
    var allowStitchRemix by remember { mutableStateOf(loadedDraft?.allowStitch ?: true) }
    var allowAudioRemix by remember { mutableStateOf(loadedDraft?.allowAudioRemix ?: true) }
    var highQualityUpload by remember { mutableStateOf(loadedDraft?.highQualityUpload ?: true) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showAddPhotoPicker by remember { mutableStateOf(false) }

    // Fetch current user's profile/following metadata cleanly
    var myUserProfile by remember { mutableStateOf<UserProfile?>(null) }
    LaunchedEffect(Unit) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (!uid.isNullOrBlank()) {
            try {
                myUserProfile = discoverRepo.getUserProfile(uid)
            } catch (_: Exception) {}
        }
    }

    // Extract / decode cover bitmap whenever Flash video or selected cover changes
    val activeFlashUri = editedPhotoUri ?: selectedPhotoUris.firstOrNull()
    LaunchedEffect(currentPostType, activeFlashUri, customCoverUri, selectedCoverFrameMs) {
        if (currentPostType != PostType.FLASH) return@LaunchedEffect
        val chosenCover = customCoverUri
        if (chosenCover != null) {
            val bmp = withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openInputStream(chosenCover)?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                } catch (_: Exception) { null }
            }
            if (bmp != null) {
                flashThumbnailBitmap = bmp
                return@LaunchedEffect
            }
        }
        if (activeFlashUri != null) {
            val extracted = withContext(Dispatchers.IO) {
                try {
                    val retriever = MediaMetadataRetriever()
                    try {
                        if (activeFlashUri.scheme == "file" && !activeFlashUri.path.isNullOrBlank()) {
                            retriever.setDataSource(activeFlashUri.path)
                        } else {
                            retriever.setDataSource(context, activeFlashUri)
                        }
                        val targetUs = selectedCoverFrameMs.coerceAtLeast(100L) * 1000L
                        retriever.getFrameAtTime(targetUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                            ?: retriever.getFrameAtTime()
                    } finally {
                        try { retriever.release() } catch (_: Throwable) {}
                    }
                } catch (_: Exception) { null }
            }
            if (extracted != null) {
                flashThumbnailBitmap = extracted
            }
        }
    }

    // Inline @mention autocomplete from caption OR mentionInput
    var suggestedCreators by remember { mutableStateOf<List<UserProfile>>(emptyList()) }
    LaunchedEffect(mentionInput) {
        val q = mentionInput.trim().removePrefix("@").lowercase()
        if (q.length >= 2) {
            delay(180)
            suggestedCreators = try {
                discoverRepo.searchUsersByUsername(q)
                    .ifEmpty {
                        discoverRepo.getSuggestedCreators(12).filter {
                            it.username.lowercase().contains(q) || it.displayName.lowercase().contains(q)
                        }
                    }
            } catch (_: Exception) {
                emptyList()
            }
        } else {
            suggestedCreators = emptyList()
        }
    }

    var captionMentionSuggestions by remember { mutableStateOf<List<UserProfile>>(emptyList()) }
    LaunchedEffect(caption) {
        val lastAt = caption.lastIndexOf('@')
        if (lastAt >= 0) {
            val afterAt = caption.substring(lastAt + 1)
            val partial = afterAt.takeWhile { it.isLetterOrDigit() || it == '_' || it == '.' }
            val stillTypingMention = partial.length >= 2 && partial.length == afterAt.length
            if (stillTypingMention) {
                delay(220)
                captionMentionSuggestions = try {
                    discoverRepo.searchUsersByUsername(partial.lowercase())
                } catch (_: Exception) { emptyList() }
            } else {
                captionMentionSuggestions = emptyList()
            }
        } else {
            captionMentionSuggestions = emptyList()
        }
    }

    // Publishing state
    var isPublishing by remember { mutableStateOf(false) }

    // Share edited Flash video as reusable Video Template (3-step wizard or bundled publish)
    val usedTemplateAttribution = remember { com.chroma.studio.data.PendingUsedTemplateAttributionStore.peek() }
    var shareAsTemplate by remember { mutableStateOf(false) }
    var configuredTemplateDoc by remember { mutableStateOf<VideoTemplateDocument?>(null) }
    var configuredTemplateCategory by remember { mutableStateOf("Flash") }
    var configuredTemplatePublishToCommunity by remember { mutableStateOf(true) }
    var showTemplateStepsDialog by remember { mutableStateOf(false) }

    // Combined active matrix for Quick Filter
    val activeColorMatrix = remember(selectedFilterIndex, brightnessOffset, contrastScale) {
        val base = QUICK_FILTER_PRESETS[selectedFilterIndex].matrix.copyOf()
        base[4] += brightnessOffset
        base[9] += brightnessOffset
        base[14] += brightnessOffset
        base[0] *= contrastScale
        base[6] *= contrastScale
        base[12] *= contrastScale
        ColorMatrix(base)
    }

    fun resolvedMergedTags(): List<String> {
        val inlineTags = Regex("""#([A-Za-z0-9_]+)""").findAll(caption)
            .map { it.groupValues[1].lowercase() }
            .toList()
        return (tags + inlineTags).map { it.trim().removePrefix("#").lowercase() }.filter { it.isNotBlank() }.distinct()
    }

    fun buildActiveFlashTemplateDocument(): VideoTemplateDocument {
        configuredTemplateDoc?.let { existing ->
            return if (existing.title.isBlank() && caption.isNotBlank()) {
                existing.copy(title = caption.lineSequence().firstOrNull { it.isNotBlank() }?.take(48) ?: "Flash Video Template")
            } else {
                existing
            }
        }
        val recipe = PendingEditedTemplateRecipeStore.peek()
        if (recipe != null) {
            val defaultTitle = recipe.title
                .takeIf { it.isNotBlank() && it != "Untitled Template" && it != "Flash Video Template" }
                ?: caption.lineSequence().firstOrNull { it.isNotBlank() }?.take(48)
                ?: "Flash Video Template"
            return recipe.copy(
                title = defaultTitle,
                description = recipe.description.ifBlank { caption.take(140) },
                tags = (recipe.tags + resolvedMergedTags()).filter { it.isNotBlank() }.distinct()
            )
        }
        val durSec = ((flashTrimEndMs - flashTrimStartMs).coerceAtLeast(3000L) / 1000f)
        return VideoTemplateEngine.buildFallbackFlashTemplateDocument(
            title = caption.lineSequence().firstOrNull { it.isNotBlank() }?.take(48) ?: "Flash Video Template",
            description = caption.take(140),
            durationSec = durSec,
            aspectRatioLabel = "9:16",
            tags = resolvedMergedTags(),
            music = selectedMusic
        )
    }

    fun resolvedMergedMentions(): List<String> {
        val inlineMentions = Regex("""@([A-Za-z0-9_.]+)""").findAll(caption)
            .map { it.groupValues[1].lowercase() }
            .toList()
        return (mentions + inlineMentions).map { it.trim().removePrefix("@").lowercase() }.filter { it.isNotBlank() }.distinct()
    }

    fun resolvedAudienceKey(): String = when (selectedAudience) {
        "Followers" -> "followers"
        "Only Friends" -> "only_friends"
        else -> "public"
    }

    fun buildCurrentDraft(): CreatorPostDraft {
        val finalVideoUri = if (currentPostType == PostType.FLASH) {
            (editedPhotoUri ?: selectedPhotoUris.firstOrNull())?.toString()
        } else null
        val finalImageUris = if (currentPostType != PostType.FLASH) {
            selectedPhotoUris.map { raw -> (editedPhotoUris[raw] ?: raw).toString() }
        } else emptyList()
        val draftTitle = when (currentPostType) {
            PostType.WORK -> workTitle.ifBlank { caption.take(40) }.ifBlank { "Untitled Masterwork" }
            PostType.FLASH -> caption.take(40).ifBlank { "New Flash Video" }
            PostType.STORY -> storyHeadline.ifBlank { caption.take(40) }.ifBlank { "Story Draft" }
            PostType.PHOTO -> caption.take(40).ifBlank { "New Photo Post" }
        }
        return CreatorPostDraft(
            id = activeDraftId,
            mode = when (currentPostType) {
                PostType.PHOTO -> "post"
                PostType.FLASH -> "flash"
                PostType.WORK -> "work"
                PostType.STORY -> "story"
            },
            title = draftTitle,
            description = caption,
            aspectRatio = selectedAspectRatio,
            categoryTag = if (currentPostType == PostType.WORK) workCategory else null,
            hashtags = resolvedMergedTags(),
            mentions = resolvedMergedMentions(),
            hideLikeCount = hideLikesCount,
            turnOffComments = turnOffComments,
            turnOffRemix = !allowRemix || (!allowVisualRemix && !allowStitchRemix && !allowAudioRemix),
            remixedFromPostId = effectiveRemixPostId,
            remixedFromAuthorId = effectiveRemixAuthorId,
            remixedFromAuthorUsername = effectiveRemixAuthorUsername,
            remixedFromVideoUrl = effectiveRemixVideoUrl,
            remixMode = effectiveRemixMode,
            stitchTrimStartMs = effectiveStitchStartMs,
            stitchTrimEndMs = effectiveStitchEndMs,
            allowVisualRemix = allowRemix && allowVisualRemix,
            allowAudioRemix = allowRemix && allowAudioRemix,
            allowStitch = allowRemix && allowStitchRemix,
            imageUris = finalImageUris,
            videoUri = finalVideoUri,
            workIds = listOfNotNull(selectedLocalWork?.id),
            flashTrimStartMs = flashTrimStartMs,
            flashTrimEndMs = flashTrimEndMs,
            customCoverUri = customCoverUri?.toString(),
            selectedCoverFrameMs = selectedCoverFrameMs,
            audienceVisibility = resolvedAudienceKey(),
            allowDownloads = allowDownload,
            highQualityUpload = highQualityUpload,
            collaborators = invitedCollaborators,
            location = locationInput.trim(),
            workCategory = workCategory,
            workToolsUsed = workToolsUsed,
            storyHeadline = storyHeadline,
            storyBody = storyBody,
            storyGradientIndex = storyGradientIndex,
            useGradientCanvas = useGradientCanvas,
            musicTrackId = selectedMusic?.trackId,
            musicTitle = selectedMusic?.title,
            musicArtist = selectedMusic?.artist,
            musicAlbum = selectedMusic?.album,
            musicCoverUrl = selectedMusic?.coverUrl,
            musicAudioUrl = selectedMusic?.audioUrl,
            musicStartSec = selectedMusic?.startSec ?: 0,
            musicDurationSec = selectedMusic?.durationSec ?: 15,
            musicShowLyrics = selectedMusic?.showLyricsSticker ?: false
        )
    }

    fun saveDraftLocally(showToast: Boolean = true) {
        val draft = buildCurrentDraft()
        activeDraftId = draft.id
        draftRepo.saveDraft(draft)
        if (showToast) {
            ToastManager.showToast("Draft saved")
        }
    }

    val hasUnsavedChanges by remember {
        derivedStateOf {
            caption.isNotBlank() ||
                workTitle.isNotBlank() ||
                locationInput.isNotBlank() ||
                invitedCollaborators.isNotEmpty() ||
                selectedMusic != null ||
                editedPhotoUris.isNotEmpty() ||
                selectedPhotoUris.isNotEmpty() ||
                selectedLocalWork != null
        }
    }

    fun requestCloseFlow() {
        if (hasUnsavedChanges && currentStep != PostCreationStep.MEDIA_PICKER) {
            showDiscardDialog = true
        } else {
            onClose()
        }
    }

    // Share / Publish Post
    fun executePublish() {
        validationError = null
        val user = FirebaseAuth.getInstance().currentUser
        if (user == null || SavedAccountManager.isGuest(context)) {
            validationError = "Please sign in with an account to publish."
            ToastManager.showToast("Please log in to publish")
            return
        }

        if (currentPostType != PostType.STORY || !useGradientCanvas) {
            if (selectedPhotoUris.isEmpty() && selectedLocalWork == null) {
                validationError = "Please select media before publishing."
                ToastManager.showToast("Please select media first")
                return
            }
        }

        if (currentPostType == PostType.WORK && workTitle.trim().isBlank()) {
            validationError = "Please enter a Work Title before publishing."
            ToastManager.showToast("Please enter a Work Title")
            return
        }

        val finalTags = resolvedMergedTags()
        val finalMentions = resolvedMergedMentions()
        val audienceKey = resolvedAudienceKey()
        val resolvedAllowedViewerIds = if (audienceKey == "only_friends") {
            onlyFriendsIds.ifEmpty { myUserProfile?.onlyFriends.orEmpty() }.distinct()
        } else {
            emptyList()
        }
        val cleanLocation = locationInput.trim()
        val turnOffRemix = !allowRemix

        isPublishing = true
        scope.launch {
            try {
                val resolvedMusic = selectedMusic?.let { track ->
                    com.chroma.studio.data.MusicRepository.getInstance()
                        .resolvePlayableAudioSelection(context, track)
                }
                when (currentPostType) {
                    PostType.PHOTO -> {
                        val firstPreviewUri = (editedPhotoUris[selectedPhotoUris.first()] ?: selectedPhotoUris.first())
                        val thumbBmp = withContext(Dispatchers.IO) {
                            try {
                                context.contentResolver.openInputStream(firstPreviewUri)?.use { BitmapFactory.decodeStream(it) }
                            } catch (_: Exception) { null }
                        }
                        val savedId = activeDraftId
                        draftRepo.saveDraft(buildCurrentDraft())
                        FlashUploadManager.startUpload(
                            thumbnailBitmap = thumbBmp,
                            title = caption.ifBlank { "New Photo Post" },
                            statusText = if (selectedPhotoUris.size > 1) "Uploading ${selectedPhotoUris.size} photos…" else "Uploading photo…",
                            draftId = savedId,
                            retryAction = { executePublish() }
                        )
                        val success = withContext(Dispatchers.IO) {
                            if (selectedPhotoUris.size > 1) {
                                val bytesList = selectedPhotoUris.mapNotNull { rawUri ->
                                    val finalUri = editedPhotoUris[rawUri] ?: rawUri
                                    com.chroma.studio.utils.ImageUtils.compressPostImage(
                                        context,
                                        finalUri,
                                        highQuality = highQualityUpload
                                    )
                                }
                                if (bytesList.isEmpty()) throw Exception("Failed to process images")
                                FlashUploadManager.updateProgress(0.45f, "Publishing carousel to Community…")
                                discoverRepo.uploadMultiImagePost(
                                    imageBytesList = bytesList,
                                    caption = caption.ifBlank { "Untitled creation" },
                                    description = caption,
                                    aspectRatio = selectedAspectRatio,
                                    tags = finalTags,
                                    mentions = finalMentions,
                                    hideLikesCount = hideLikesCount,
                                    turnOffComments = turnOffComments,
                                    turnOffRemix = turnOffRemix,
                                    audienceVisibility = audienceKey,
                                    allowedViewerIds = resolvedAllowedViewerIds,
                                    location = cleanLocation,
                                    collaborators = invitedCollaborators,
                                    musicTrack = resolvedMusic
                                )
                            } else {
                                val singleRaw = selectedPhotoUris.first()
                                val finalToUploadUri = editedPhotoUris[singleRaw] ?: singleRaw
                                val imageBytes = com.chroma.studio.utils.ImageUtils.compressPostImage(
                                    context,
                                    finalToUploadUri,
                                    highQuality = highQualityUpload
                                ) ?: throw Exception("Failed to process image")
                                FlashUploadManager.updateProgress(0.45f, "Publishing photo to Community…")
                                discoverRepo.uploadImagePost(
                                    imageBytes = imageBytes,
                                    caption = caption.ifBlank { "Untitled creation" },
                                    description = caption,
                                    aspectRatio = selectedAspectRatio,
                                    tags = finalTags,
                                    mentions = finalMentions,
                                    hideLikesCount = hideLikesCount,
                                    turnOffComments = turnOffComments,
                                    turnOffRemix = turnOffRemix,
                                    audienceVisibility = audienceKey,
                                    allowedViewerIds = resolvedAllowedViewerIds,
                                    location = cleanLocation,
                                    allowDownload = allowDownload,
                                    collaborators = invitedCollaborators,
                                    musicTrack = resolvedMusic
                                )
                            }
                        }
                        if (success) {
                            draftRepo.deleteDraft(savedId)
                            FlashUploadManager.setSuccess("Posted! 🎉")
                            com.chroma.studio.data.PendingMusicHandoff.consume()
                            SoundManager.playSend()
                            ToastManager.showToast("Photo post shared successfully! ✨")
                            onFinish()
                        } else {
                            FlashUploadManager.setFailed("Photo upload failed. Retry from Community or Drafts.") { executePublish() }
                            validationError = "Upload failed. Your work is saved in Drafts — please try again."
                        }
                    }

                    PostType.FLASH -> {
                        val videoUri = editedPhotoUri ?: selectedPhotoUris.firstOrNull() ?: throw Exception("No video selected")
                        val finalCaption = caption.ifBlank { "Untitled Flash" }
                        val savedDraftId = activeDraftId
                        draftRepo.saveDraft(buildCurrentDraft())

                        val thumbBitmap = flashThumbnailBitmap ?: withContext(Dispatchers.IO) {
                            try {
                                VideoProcessor.extractThumbnail(context, videoUri, selectedCoverFrameMs.coerceAtLeast(100L))
                            } catch (_: Throwable) { null }
                        }

                        val rawName = myUserProfile?.displayName?.takeIf { it.isNotBlank() }
                            ?: user.displayName?.ifBlank { null }
                            ?: "Creator"
                        val authorUsername = myUserProfile?.username?.takeIf { it.isNotBlank() }
                            ?: rawName.lowercase().replace(" ", ".")
                        val avatarUrl = myUserProfile?.avatarUrl?.takeIf { it.isNotBlank() }
                            ?: user.photoUrl?.toString().orEmpty()
                        val isVerified = myUserProfile?.verified == true
                        val verifiedTone = myUserProfile?.verifiedTone
                        val tempPostId = "temp_flash_${System.currentTimeMillis()}"

                        discoverVm.addOptimisticPost(
                            DiscoverPost(
                                id = tempPostId,
                                creatorId = user.uid,
                                authorUsername = authorUsername,
                                authorDisplayName = rawName,
                                authorAvatarUrl = avatarUrl,
                                authorVerified = isVerified,
                                authorVerifiedTone = verifiedTone,
                                title = finalCaption.take(40),
                                description = finalCaption,
                                aspectRatio = "9:16",
                                postType = "video",
                                videoUrl = videoUri.toString(),
                                tags = finalTags,
                                mentions = finalMentions,
                                location = cleanLocation,
                                audienceVisibility = audienceKey,
                                hideLikesCount = hideLikesCount,
                                turnOffComments = turnOffComments,
                                turnOffRemix = !allowRemix || (!allowVisualRemix && !allowStitchRemix && !allowAudioRemix),
                                remixedFromPostId = effectiveRemixPostId,
                                remixedFromAuthorId = effectiveRemixAuthorId,
                                remixedFromAuthorUsername = effectiveRemixAuthorUsername,
                                remixedFromVideoUrl = effectiveRemixVideoUrl,
                                remixMode = effectiveRemixMode,
                                stitchTrimStartMs = effectiveStitchStartMs,
                                stitchTrimEndMs = effectiveStitchEndMs,
                                allowVisualRemix = allowRemix && allowVisualRemix,
                                allowAudioRemix = allowRemix && allowAudioRemix,
                                allowStitch = allowRemix && allowStitchRemix,
                                templateId = usedTemplateAttribution?.templateId,
                                templateTitle = usedTemplateAttribution?.templateTitle,
                                templateCreatorUsername = usedTemplateAttribution?.creatorUsername,
                                timestamp = System.currentTimeMillis()
                            )
                        )

                        val templateDocForUpload = if (shareAsTemplate && usedTemplateAttribution == null) {
                            buildActiveFlashTemplateDocument()
                        } else null
                        val templateCategoryForUpload = configuredTemplateCategory
                        val templatePublicForUpload = configuredTemplatePublishToCommunity
                        val templateThumbForUpload = thumbBitmap
                        val previewVideoFileForTemplate = videoUri.takeIf { it.scheme == "file" }?.path
                            ?.let { java.io.File(it) }
                            ?.takeIf { it.exists() && it.length() > 0L }

                        fun startFlashPublish() {
                            FlashUploadManager.startUpload(
                                thumbnailBitmap = thumbBitmap,
                                title = finalCaption,
                                statusText = if (templateDocForUpload != null) "Posting Flash & Template…" else "Posting Flash to Community…",
                                draftId = savedDraftId,
                                retryAction = { startFlashPublish() }
                            )

                            flashVm.publishFlash(
                                context = appContext,
                                mediaUri = videoUri,
                                mediaType = FlashMediaType.VIDEO,
                                trimStartMs = flashTrimStartMs,
                                trimEndMs = flashTrimEndMs,
                                thumbnailBitmap = thumbBitmap,
                                caption = finalCaption,
                                hashtags = finalTags,
                                mentions = finalMentions,
                                filterName = "Normal",
                                remixedFromPostId = effectiveRemixPostId,
                                remixedFromAuthorId = effectiveRemixAuthorId,
                                remixedFromAuthorUsername = effectiveRemixAuthorUsername,
                                remixedFromVideoUrl = effectiveRemixVideoUrl,
                                remixMode = effectiveRemixMode,
                                stitchTrimStartMs = effectiveStitchStartMs,
                                stitchTrimEndMs = effectiveStitchEndMs,
                                hideLikesCount = hideLikesCount,
                                turnOffComments = turnOffComments,
                                turnOffRemix = !allowRemix || (!allowVisualRemix && !allowStitchRemix && !allowAudioRemix),
                                allowVisualRemix = allowRemix && allowVisualRemix,
                                allowAudioRemix = allowRemix && allowAudioRemix,
                                allowStitch = allowRemix && allowStitchRemix,
                                audienceVisibility = audienceKey,
                                allowedViewerIds = resolvedAllowedViewerIds,
                                location = cleanLocation,
                                collaborators = invitedCollaborators,
                                musicTrack = resolvedMusic,
                                templateId = usedTemplateAttribution?.templateId,
                                templateTitle = usedTemplateAttribution?.templateTitle,
                                templateCreatorUsername = usedTemplateAttribution?.creatorUsername,
                                onSuccess = {
                                    com.chroma.studio.data.PendingMusicHandoff.consume()
                                    com.chroma.studio.data.FlashRemixHandoffStore.clear()
                                    PendingEditedTemplateRecipeStore.consume()
                                    com.chroma.studio.data.PendingUsedTemplateAttributionStore.consume()
                                    draftRepo.deleteDraft(savedDraftId)
                                    discoverVm.removeOptimisticPost(tempPostId)
                                    if (templateDocForUpload != null) {
                                        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                                            val tplRes = VideoTemplateRepository.getInstance().publishTemplate(
                                                context = appContext,
                                                document = templateDocForUpload,
                                                category = templateCategoryForUpload,
                                                previewBitmap = templateThumbForUpload,
                                                previewVideoFile = previewVideoFileForTemplate,
                                                fallbackMediaUri = videoUri,
                                                publishToCommunity = templatePublicForUpload
                                            )
                                            tplRes.onFailure { err ->
                                                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                                    ToastManager.showToast(
                                                        "Flash posted, but template save failed: ${err.message ?: "error"}"
                                                    )
                                                }
                                            }
                                        }
                                        FlashUploadManager.setSuccess("Flash & Template shared! 🎉")
                                    } else {
                                        FlashUploadManager.setSuccess("Posted! 🎉")
                                    }
                                    discoverVm.loadWorks(isRefresh = true)
                                    flashVm.loadFeed(isRefresh = true)
                                    SoundManager.playSend()
                                },
                                onError = { err ->
                                    discoverVm.removeOptimisticPost(tempPostId)
                                    FlashUploadManager.setFailed(err) { startFlashPublish() }
                                }
                            )
                        }

                        startFlashPublish()
                        isPublishing = false
                        onFinish()
                        return@launch
                    }

                    PostType.WORK -> {
                        val savedId = activeDraftId
                        draftRepo.saveDraft(buildCurrentDraft())
                        val firstWorkPreviewUri = selectedPhotoUris.firstOrNull()?.let { editedPhotoUris[it] ?: it }
                        val workThumbBmp = if (firstWorkPreviewUri != null) {
                            withContext(Dispatchers.IO) {
                                try {
                                    context.contentResolver.openInputStream(firstWorkPreviewUri)?.use { BitmapFactory.decodeStream(it) }
                                } catch (_: Exception) { null }
                            }
                        } else null
                        val localWork = selectedLocalWork
                        val resolvedWorkTitle = workTitle.trim().ifBlank { localWork?.name ?: "New Masterwork" }
                        FlashUploadManager.startUpload(
                            thumbnailBitmap = workThumbBmp,
                            title = resolvedWorkTitle,
                            statusText = if (selectedPhotoUris.size > 1) "Uploading ${selectedPhotoUris.size} work visuals…" else "Publishing Masterwork…",
                            draftId = savedId,
                            retryAction = { executePublish() }
                        )
                        val success = withContext(Dispatchers.IO) {
                            if (localWork != null) {
                                val editedWork = localWork.copy(
                                    name = resolvedWorkTitle,
                                    description = caption.trim().ifBlank { localWork.description }
                                )
                                val userProfile = myUserProfile ?: discoverRepo.getUserProfile(user.uid)
                                FlashUploadManager.updateProgress(0.45f, "Publishing project to Portfolio…")
                                discoverRepo.shareWork(
                                    work = editedWork,
                                    authorName = userProfile?.displayName ?: (user.displayName ?: "Creator"),
                                    authorUsername = userProfile?.username ?: "creator",
                                    creatorId = user.uid,
                                    authorAvatarUrl = userProfile?.avatarUrl ?: "",
                                    authorVerified = userProfile?.verified ?: false,
                                    aspectRatio = selectedAspectRatio,
                                    tags = finalTags,
                                    mentions = finalMentions,
                                    hideLikesCount = hideLikesCount,
                                    turnOffComments = turnOffComments,
                                    turnOffRemix = turnOffRemix,
                                    audienceVisibility = audienceKey,
                                    allowedViewerIds = resolvedAllowedViewerIds,
                                    location = cleanLocation,
                                    allowDownload = allowDownload,
                                    categoryTag = workCategory,
                                    toolsUsed = workToolsUsed,
                                    collaborators = invitedCollaborators,
                                    musicTrack = resolvedMusic
                                )
                            } else {
                                val descWithMeta = buildString {
                                    if (caption.isNotBlank()) append(caption.trim())
                                    if (workToolsUsed.isNotEmpty()) {
                                        if (isNotEmpty()) append("\n\n")
                                        append("Category: ").append(workCategory)
                                        append(" · Tools: ").append(workToolsUsed.joinToString(", "))
                                    }
                                }
                                if (selectedPhotoUris.size > 1) {
                                    val bytesList = selectedPhotoUris.mapNotNull { rawUri ->
                                        val finalUri = editedPhotoUris[rawUri] ?: rawUri
                                        com.chroma.studio.utils.ImageUtils.compressPostImage(
                                            context,
                                            finalUri,
                                            highQuality = highQualityUpload
                                        )
                                    }
                                    if (bytesList.isEmpty()) throw Exception("Failed to process showcase images")
                                    FlashUploadManager.updateProgress(0.45f, "Publishing ${bytesList.size} showcase visuals…")
                                    discoverRepo.uploadMultiImagePost(
                                        imageBytesList = bytesList,
                                        caption = resolvedWorkTitle,
                                        description = descWithMeta,
                                        aspectRatio = selectedAspectRatio,
                                        tags = finalTags,
                                        mentions = finalMentions,
                                        categoryTag = workCategory,
                                        hideLikesCount = hideLikesCount,
                                        turnOffComments = turnOffComments,
                                        turnOffRemix = turnOffRemix,
                                        audienceVisibility = audienceKey,
                                        allowedViewerIds = resolvedAllowedViewerIds,
                                        location = cleanLocation,
                                        toolsUsed = workToolsUsed,
                                        allowDownload = allowDownload,
                                        collaborators = invitedCollaborators,
                                        musicTrack = resolvedMusic,
                                        postType = "work"
                                    )
                                } else {
                                    val singleRaw = selectedPhotoUris.first()
                                    val finalToUploadUri = editedPhotoUris[singleRaw] ?: singleRaw
                                    val imageBytes = com.chroma.studio.utils.ImageUtils.compressPostImage(
                                        context,
                                        finalToUploadUri,
                                        highQuality = highQualityUpload
                                    ) ?: throw Exception("Failed to process artwork image")
                                    FlashUploadManager.updateProgress(0.45f, "Publishing artwork to Portfolio…")
                                    discoverRepo.uploadImagePost(
                                        imageBytes = imageBytes,
                                        caption = resolvedWorkTitle,
                                        description = descWithMeta,
                                        aspectRatio = selectedAspectRatio,
                                        tags = (finalTags + workCategory.lowercase().replace(" ", "")).distinct(),
                                        mentions = finalMentions,
                                        hideLikesCount = hideLikesCount,
                                        turnOffComments = turnOffComments,
                                        turnOffRemix = turnOffRemix,
                                        audienceVisibility = audienceKey,
                                        allowedViewerIds = resolvedAllowedViewerIds,
                                        location = cleanLocation,
                                        categoryTag = workCategory,
                                        toolsUsed = workToolsUsed,
                                        allowDownload = allowDownload,
                                        collaborators = invitedCollaborators,
                                        musicTrack = resolvedMusic,
                                        postType = "work"
                                    )
                                }
                            }
                        }
                        if (success) {
                            draftRepo.deleteDraft(savedId)
                            FlashUploadManager.setSuccess("Published! 🎨")
                            com.chroma.studio.data.PendingMusicHandoff.consume()
                            SoundManager.playSend()
                            ToastManager.showToast("Creative Work published to Portfolio! 🎨")
                            onFinish()
                        } else {
                            FlashUploadManager.setFailed("Work upload failed. Retry from Drafts.") { executePublish() }
                            validationError = "Failed to publish work. Your progress is saved in Drafts."
                        }
                    }

                    PostType.STORY -> {
                        val storyAudienceIds = if (audienceKey == "only_friends") resolvedAllowedViewerIds else emptyList()
                        if (useGradientCanvas || selectedPhotoUris.isEmpty()) {
                            val currentTheme = StoryGradientThemes.getOrElse(storyGradientIndex) { StoryGradientThemes.first() }
                            val bgHex = String.format("#%06X", (0xFFFFFF and currentTheme.colors.first().toArgb()))
                            storyVm.publishTextStory(
                                textContent = if (storyHeadline.isNotBlank()) (storyHeadline + "\n" + storyBody).trim() else caption.ifBlank { "Story Moment" },
                                textFormat = "story_v1",
                                backgroundColor = bgHex,
                                audienceType = audienceKey,
                                customAudienceIds = storyAudienceIds,
                                musicTrack = resolvedMusic,
                                context = context
                            )
                        } else {
                            val storyUri = selectedPhotoUris.first()
                            storyVm.uploadStory(
                                context = context,
                                uri = storyUri,
                                audienceType = audienceKey,
                                customAudienceIds = storyAudienceIds,
                                textContent = if (storyHeadline.isNotBlank()) (storyHeadline + "\n" + caption).trim() else caption,
                                musicTrack = resolvedMusic
                            )
                        }
                        draftRepo.deleteDraft(activeDraftId)
                        com.chroma.studio.data.PendingMusicHandoff.consume()
                        SoundManager.playSend()
                        ToastManager.showToast("Story published! 🌟 (Expires in 24h)")
                        onFinish()
                    }
                }
            } catch (e: Exception) {
                isPublishing = false
                validationError = e.message ?: "Publishing failed"
                ToastManager.showToast("Error: ${e.message}")
            } finally {
                if (currentPostType != PostType.FLASH) {
                    isPublishing = false
                }
            }
        }
    }

    val isEmbeddedEditorActive = currentStep == PostCreationStep.IMAGE_EDITOR && (
        ((currentPostType == PostType.FLASH || currentPostType == PostType.PHOTO) &&
            (rawPhotoUri != null || selectedPhotoUris.isNotEmpty())) ||
            (currentPostType == PostType.WORK && editingWorkPhoto && (rawPhotoUri != null || selectedPhotoUris.isNotEmpty()))
        )

    // Back handling (yield to embedded Video / PostStudio editors' own BackHandlers while active)
    BackHandler(enabled = !isEmbeddedEditorActive) {
        when (currentStep) {
            PostCreationStep.POST_DETAILS -> {
                if (selectedPhotoUris.isNotEmpty() || selectedLocalWork != null || useGradientCanvas) {
                    currentStep = PostCreationStep.IMAGE_EDITOR
                } else {
                    requestCloseFlow()
                }
            }
            PostCreationStep.IMAGE_EDITOR -> {
                if (effectiveInitialUri != null || effectiveInitialUris.isNotEmpty() || !initialWorkId.isNullOrBlank()) requestCloseFlow()
                else currentStep = PostCreationStep.MEDIA_PICKER
            }
            PostCreationStep.MEDIA_PICKER -> requestCloseFlow()
        }
    }

    // Stage 2: Render Tailored Editor depending on PostType
    var handledByStage2 = false
    if (currentStep == PostCreationStep.IMAGE_EDITOR) {
        when (currentPostType) {
            PostType.PHOTO -> {
                if (rawPhotoUri != null || selectedPhotoUris.isNotEmpty()) {
                    handledByStage2 = true
                    val allUris = if (selectedPhotoUris.isNotEmpty()) selectedPhotoUris else listOfNotNull(rawPhotoUri)
                    val targetUri = editedPhotoUri ?: allUris.getOrElse(currentPhotoIndex) { allUris.first() }
                    PostStudioScreen(
                        initialPhotoUri = targetUri,
                        initialPhotoUris = allUris,
                        initialIndex = currentPhotoIndex,
                        initialAspectRatio = selectedAspectRatio,
                        exportButtonLabel = "Next",
                        onPostMetadataExport = { ratioLabel, exportedCaption, exportedLocation, exportedTags ->
                            selectedAspectRatio = ratioLabel
                            if (exportedCaption.isNotBlank() && caption.isBlank()) {
                                caption = exportedCaption
                            }
                            if (exportedLocation.isNotBlank() && locationInput.isBlank()) {
                                locationInput = exportedLocation
                            }
                            if (exportedTags.isNotEmpty()) {
                                tags = (tags + exportedTags).distinct().take(20)
                            }
                        },
                        onMusicSelected = { picked ->
                            selectedMusic = picked
                            audioTrackName = "${picked.title} · ${picked.artist}"
                        },
                        onExportSuccess = { proEditedUri ->
                            val activeRaw = allUris.getOrElse(currentPhotoIndex) { allUris.first() }
                            editedPhotoUris = editedPhotoUris + (activeRaw to proEditedUri)
                            SoundManager.playReaction()
                            currentStep = PostCreationStep.POST_DETAILS
                        },
                        onExportAllSuccess = { allEditedUris ->
                            if (allEditedUris.isNotEmpty()) {
                                if (allEditedUris.size != allUris.size) {
                                    selectedPhotoUris = allEditedUris
                                    editedPhotoUris = allEditedUris.associateWith { it }
                                } else {
                                    val updatedMap = editedPhotoUris.toMutableMap()
                                    allUris.forEachIndexed { idx, raw ->
                                        if (idx < allEditedUris.size) {
                                            updatedMap[raw] = allEditedUris[idx]
                                        }
                                    }
                                    editedPhotoUris = updatedMap
                                }
                            }
                            SoundManager.playReaction()
                            currentStep = PostCreationStep.POST_DETAILS
                        },
                        onBack = {
                            if (effectiveInitialUri != null || effectiveInitialUris.isNotEmpty()) requestCloseFlow()
                            else currentStep = PostCreationStep.MEDIA_PICKER
                        }
                    )
                }
            }

            PostType.FLASH -> {
                if (rawPhotoUri != null || selectedPhotoUris.isNotEmpty()) {
                    handledByStage2 = true
                    val activeOriginalRaw = rawPhotoUri ?: selectedPhotoUris.first()
                    FinalCutProVideoEditorScreen(
                        initialUri = activeOriginalRaw,
                        initialUris = selectedPhotoUris,
                        draftId = activeDraftId,
                        initialRemixConfig = activeRemixConfig,
                        remixedFromAuthorUsername = effectiveRemixAuthorUsername,
                        onDone = { startMs, endMs, clips ->
                            val renderedUri = clips.firstOrNull() ?: activeOriginalRaw
                            selectedPhotoUris = clips.ifEmpty { listOf(renderedUri) }
                            editedPhotoUris = editedPhotoUris + (activeOriginalRaw to renderedUri)
                            flashTrimStartMs = startMs
                            flashTrimEndMs = endMs
                            selectedCoverFrameMs = startMs.coerceAtLeast(100L)
                            SoundManager.playReaction()
                            currentStep = PostCreationStep.POST_DETAILS
                        },
                        onMusicAttached = { attached ->
                            if (attached != null || selectedMusic?.mixedInVideo != true) {
                                selectedMusic = attached
                                if (attached != null) {
                                    audioTrackName = "${attached.title} · ${attached.artist}"
                                }
                            }
                        },
                        onBack = {
                            // FinalCutProVideoEditorScreen already confirmed Save/Discard via FcpExitConfirmationDialog.
                            if (effectiveInitialUris.isNotEmpty()) onClose()
                            else currentStep = PostCreationStep.MEDIA_PICKER
                        }
                    )
                }
            }

            PostType.WORK -> {
                handledByStage2 = true
                if (editingWorkPhoto && (rawPhotoUri != null || selectedPhotoUris.isNotEmpty())) {
                    val allUris = if (selectedPhotoUris.isNotEmpty()) selectedPhotoUris else listOfNotNull(rawPhotoUri)
                    val targetUri = editedPhotoUri ?: allUris.getOrElse(currentPhotoIndex) { allUris.first() }
                    PostStudioScreen(
                        initialPhotoUri = targetUri,
                        initialPhotoUris = allUris,
                        initialIndex = currentPhotoIndex,
                        initialAspectRatio = selectedAspectRatio,
                        exportButtonLabel = "Apply",
                        onPostMetadataExport = { ratioLabel, exportedCaption, exportedLocation, exportedTags ->
                            selectedAspectRatio = ratioLabel
                            if (exportedCaption.isNotBlank() && caption.isBlank()) {
                                caption = exportedCaption
                            }
                            if (exportedLocation.isNotBlank() && locationInput.isBlank()) {
                                locationInput = exportedLocation
                            }
                            if (exportedTags.isNotEmpty()) {
                                tags = (tags + exportedTags).distinct().take(20)
                            }
                        },
                        onMusicSelected = { picked ->
                            selectedMusic = picked
                            audioTrackName = "${picked.title} · ${picked.artist}"
                        },
                        onExportSuccess = { proEditedUri ->
                            val activeRaw = allUris.getOrElse(currentPhotoIndex) { allUris.first() }
                            editedPhotoUris = editedPhotoUris + (activeRaw to proEditedUri)
                            SoundManager.playReaction()
                            editingWorkPhoto = false
                        },
                        onExportAllSuccess = { allEditedUris ->
                            if (allEditedUris.isNotEmpty()) {
                                if (allEditedUris.size != allUris.size) {
                                    selectedPhotoUris = allEditedUris
                                    editedPhotoUris = allEditedUris.associateWith { it }
                                } else {
                                    val updatedMap = editedPhotoUris.toMutableMap()
                                    allUris.forEachIndexed { idx, raw ->
                                        if (idx < allEditedUris.size) {
                                            updatedMap[raw] = allEditedUris[idx]
                                        }
                                    }
                                    editedPhotoUris = updatedMap
                                }
                            }
                            SoundManager.playReaction()
                            editingWorkPhoto = false
                        },
                        onBack = {
                            editingWorkPhoto = false
                        }
                    )
                } else {
                    Scaffold(
                        containerColor = colors.bg,
                        contentWindowInsets = WindowInsets(0.dp),
                        topBar = {
                            OneUiPostCreationTopBar(
                                postType = currentPostType,
                                currentStep = currentStep,
                                onBack = {
                                    if (effectiveInitialUri != null || effectiveInitialUris.isNotEmpty() || !initialWorkId.isNullOrBlank()) requestCloseFlow()
                                    else currentStep = PostCreationStep.MEDIA_PICKER
                                },
                                onNext = {
                                    SoundManager.playReaction()
                                    currentStep = PostCreationStep.POST_DETAILS
                                },
                                isNextEnabled = true,
                                isPublishing = false
                            )
                        }
                    ) { stage2Padding ->
                        Box(modifier = Modifier.fillMaxSize().padding(stage2Padding)) {
                            WorkStudioPresentationView(
                                workRepo = workRepo,
                                photoUris = selectedPhotoUris.map { editedPhotoUris[it] ?: it },
                                selectedPhotoIndex = currentPhotoIndex.coerceIn(0, (selectedPhotoUris.size - 1).coerceAtLeast(0)),
                                onSelectPhotoIndex = { currentPhotoIndex = it },
                                onEditPhotosClick = { editingWorkPhoto = true },
                                onAddMorePhotosClick = { showAddPhotoPicker = true },
                                selectedWork = selectedLocalWork,
                                workTitle = workTitle,
                                onWorkTitleChange = {
                                    workTitle = it
                                    validationError = null
                                },
                                aspectRatio = selectedAspectRatio,
                                onAspectRatioChange = { selectedAspectRatio = it },
                                category = workCategory,
                                onCategoryChange = { workCategory = it },
                                tools = workToolsUsed,
                                onToggleTool = { tool ->
                                    workToolsUsed = if (workToolsUsed.contains(tool)) workToolsUsed - tool else workToolsUsed + tool
                                    SoundManager.playReaction()
                                },
                                onNext = {
                                    SoundManager.playReaction()
                                    currentStep = PostCreationStep.POST_DETAILS
                                },
                                onBack = {
                                    if (effectiveInitialUri != null || effectiveInitialUris.isNotEmpty()) requestCloseFlow()
                                    else currentStep = PostCreationStep.MEDIA_PICKER
                                }
                            )
                        }
                    }
                }
            }

            PostType.STORY -> {
                handledByStage2 = true
                Scaffold(
                    containerColor = colors.bg,
                    contentWindowInsets = WindowInsets(0.dp),
                    topBar = {
                        OneUiPostCreationTopBar(
                            postType = currentPostType,
                            currentStep = currentStep,
                            onBack = {
                                if (effectiveInitialUri != null || effectiveInitialUris.isNotEmpty()) requestCloseFlow()
                                else currentStep = PostCreationStep.MEDIA_PICKER
                            },
                            onNext = {
                                SoundManager.playReaction()
                                currentStep = PostCreationStep.POST_DETAILS
                            },
                            isNextEnabled = true,
                            isPublishing = false
                        )
                    }
                ) { stage2Padding ->
                    Box(modifier = Modifier.fillMaxSize().padding(stage2Padding)) {
                        StoryStudioStylingView(
                            backgroundUri = editedPhotoUri ?: rawPhotoUri,
                            useGradientCanvas = useGradientCanvas,
                            selectedThemeIndex = storyGradientIndex,
                            onThemeIndexChange = { storyGradientIndex = it },
                            headline = storyHeadline,
                            onHeadlineChange = { storyHeadline = it },
                            body = storyBody,
                            onBodyChange = { storyBody = it },
                            onNext = {
                                SoundManager.playReaction()
                                currentStep = PostCreationStep.POST_DETAILS
                            },
                            onBack = {
                                if (effectiveInitialUri != null || effectiveInitialUris.isNotEmpty()) requestCloseFlow()
                                else currentStep = PostCreationStep.MEDIA_PICKER
                            }
                        )
                    }
                }
            }
        }
    }

    if (!handledByStage2) {
        val higScaffoldBg = if (colors.isDark) Color(0xFF000000) else Color(0xFFF2F2F7)
        Scaffold(
        containerColor = if (currentStep == PostCreationStep.POST_DETAILS) higScaffoldBg else colors.bg,
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            if (currentStep != PostCreationStep.POST_DETAILS) {
                OneUiPostCreationTopBar(
                    postType = currentPostType,
                    currentStep = currentStep,
                    onBack = {
                        when (currentStep) {
                            PostCreationStep.POST_DETAILS -> currentStep = PostCreationStep.IMAGE_EDITOR
                            PostCreationStep.IMAGE_EDITOR -> {
                                if (effectiveInitialUri != null) requestCloseFlow()
                                else currentStep = PostCreationStep.MEDIA_PICKER
                            }
                            PostCreationStep.MEDIA_PICKER -> requestCloseFlow()
                        }
                    },
                    onNext = {
                        when (currentStep) {
                            PostCreationStep.MEDIA_PICKER -> {
                                if (selectedPhotoUris.isNotEmpty() || selectedLocalWork != null || useGradientCanvas) {
                                    SoundManager.playReaction()
                                    currentStep = PostCreationStep.IMAGE_EDITOR
                                }
                            }
                            PostCreationStep.IMAGE_EDITOR -> {
                                currentStep = PostCreationStep.POST_DETAILS
                            }
                            PostCreationStep.POST_DETAILS -> {
                                executePublish()
                            }
                        }
                    },
                    onSaveDraft = null,
                    isNextEnabled = when (currentStep) {
                        PostCreationStep.MEDIA_PICKER -> selectedPhotoUris.isNotEmpty() || selectedLocalWork != null || useGradientCanvas
                        PostCreationStep.IMAGE_EDITOR -> true
                        PostCreationStep.POST_DETAILS -> !isPublishing && !(currentPostType == PostType.FLASH && flashIsUploading)
                    },
                    isPublishing = isPublishing || (currentPostType == PostType.FLASH && flashIsUploading)
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentStep) {
                PostCreationStep.MEDIA_PICKER -> {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            // Quick Drafts Strip if user has pending drafts
                            if (allDrafts.isNotEmpty() && onNavigateToDrafts != null) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp)
                                        .clip(RoundedCornerShape(colors.cardCornerRadius))
                                        .background(colors.cardSurface)
                                        .border(0.5.dp, colors.cardBorderSubtle, RoundedCornerShape(colors.cardCornerRadius))
                                        .clickable {
                                            SoundManager.playReaction()
                                            onNavigateToDrafts()
                                        }
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Lucide.FileText, null, tint = colors.primary, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = "Resume from Drafts (${allDrafts.size})",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.textMain,
                                            fontFamily = InterFontFamily
                                        )
                                    }
                                    Icon(Lucide.ChevronRight, null, tint = colors.textMuted, modifier = Modifier.size(15.dp))
                                }
                            }

                            // 2. Extra quick actions for WORK or STORY
                            if (currentPostType == PostType.WORK && userSavedWorks.isNotEmpty()) {
                                WorkSavedProjectsQuickStrip(
                                    works = userSavedWorks,
                                    workRepo = workRepo,
                                    selectedWork = selectedLocalWork,
                                    onSelectWork = { w ->
                                        selectedLocalWork = w
                                        selectedPhotoUris = emptyList()
                                        editedPhotoUris = emptyMap()
                                        currentPhotoIndex = 0
                                        useGradientCanvas = false
                                        editingWorkPhoto = false
                                        validationError = null
                                        workTitle = w.name
                                        if (caption.isBlank()) caption = w.description
                                        SoundManager.playReaction()
                                        currentStep = PostCreationStep.IMAGE_EDITOR
                                    }
                                )
                            }

                            if (currentPostType == PostType.STORY) {
                                StoryGradientPromptCard(
                                    onSelectGradient = {
                                        useGradientCanvas = true
                                        SoundManager.playReaction()
                                        currentStep = PostCreationStep.IMAGE_EDITOR
                                    }
                                )
                            }

                            // 3. Media Picker Gallery with filter tailored to PostType
                            val mediaFilter = when (currentPostType) {
                                PostType.PHOTO -> GalleryMediaTypeFilter.PHOTOS
                                PostType.FLASH -> GalleryMediaTypeFilter.ALL
                                PostType.WORK -> GalleryMediaTypeFilter.PHOTOS
                                PostType.STORY -> GalleryMediaTypeFilter.ALL
                            }

                            val maxMediaCount = when (currentPostType) {
                                PostType.PHOTO -> 10
                                PostType.FLASH -> 20
                                PostType.WORK -> 4
                                PostType.STORY -> 1
                            }

                            OscellionGalleryLayout(
                                title = currentPostType.title,
                                badgeText = if (currentPostType == PostType.FLASH) "Multi-Clip Video" else "",
                                maxSelection = maxMediaCount,
                                allowedMediaFilter = mediaFilter,
                                showCameraTile = true,
                                showAlbumsTab = false,
                                showHeader = false,
                                onSelectionChanged = { uris ->
                                    selectedPhotoUris = uris
                                    if (uris.isNotEmpty()) {
                                        selectedLocalWork = null
                                        currentPhotoIndex = 0
                                        editedPhotoUris = emptyMap()
                                        useGradientCanvas = false
                                        validationError = null
                                    }
                                },
                                onPhotosSelected = { uris ->
                                    if (uris.isNotEmpty()) {
                                        selectedPhotoUris = uris
                                        selectedLocalWork = null
                                        currentPhotoIndex = 0
                                        editedPhotoUris = emptyMap()
                                        useGradientCanvas = false
                                        editingWorkPhoto = false
                                        validationError = null
                                        SoundManager.playReaction()
                                        currentStep = PostCreationStep.IMAGE_EDITOR
                                    }
                                },
                                onClose = { requestCloseFlow() }
                            )
                        }

                        // Floating Rounded Icon-Only Navigation Dock Panel (Post, Flash, Story, Work)
                        AnimatedVisibility(
                            visible = selectedPhotoUris.isEmpty(),
                            enter = slideInVertically(
                                initialOffsetY = { it / 2 },
                                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
                            ) + fadeIn(tween(220)) + scaleIn(initialScale = 0.90f, animationSpec = tween(220)),
                            exit = slideOutVertically(
                                targetOffsetY = { it / 2 },
                                animationSpec = tween(180)
                            ) + fadeOut(tween(160)) + scaleOut(targetScale = 0.92f, animationSpec = tween(160)),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(bottom = 18.dp)
                        ) {
                            PostTypeSegmentedBar(
                                selectedType = currentPostType,
                                onSelectType = { newType ->
                                    if (currentPostType != newType) {
                                        SoundManager.playReaction()
                                        currentPostType = newType
                                        selectedPhotoUris = emptyList()
                                        editedPhotoUris = emptyMap()
                                        currentPhotoIndex = 0
                                        selectedLocalWork = null
                                        useGradientCanvas = false
                                        editingWorkPhoto = false
                                        validationError = null
                                        selectedAspectRatio = when (newType) {
                                            PostType.PHOTO -> "4:5"
                                            PostType.FLASH -> "9:16"
                                            PostType.WORK -> "4:3"
                                            PostType.STORY -> "9:16"
                                        }
                                    }
                                }
                            )
                        }
                    }
                }

                PostCreationStep.IMAGE_EDITOR -> {
                    // Handled above before Scaffold
                }

                PostCreationStep.POST_DETAILS -> {
                    // STAGE 3: POST INFORMATION INPUTS & PUBLISHING
                    val activeRecipeDoc = configuredTemplateDoc ?: PendingEditedTemplateRecipeStore.peek()
                    val templateSummary = if (activeRecipeDoc != null) {
                        "${activeRecipeDoc.slots.size} ${if (activeRecipeDoc.slots.size == 1) "slot" else "slots"} · $configuredTemplateCategory"
                    } else {
                        "3 guided steps · Custom slots & category"
                    }
                    UniversalPostDetailsInputView(
                        postType = currentPostType,
                        workRepo = workRepo,
                        previewUri = editedPhotoUri ?: rawPhotoUri,
                        flashThumbnailBitmap = flashThumbnailBitmap,
                        flashDurationSec = ((flashTrimEndMs - flashTrimStartMs) / 1000L).coerceAtLeast(1L),
                        selectedPhotoUris = selectedPhotoUris.map { editedPhotoUris[it] ?: it },
                        onRemovePhotoAt = { idx ->
                            if (selectedPhotoUris.size > 1 && idx in selectedPhotoUris.indices) {
                                val target = selectedPhotoUris[idx]
                                selectedPhotoUris = selectedPhotoUris.filterIndexed { i, _ -> i != idx }
                                editedPhotoUris = editedPhotoUris - target
                                if (currentPhotoIndex >= selectedPhotoUris.size) {
                                    currentPhotoIndex = (selectedPhotoUris.size - 1).coerceAtLeast(0)
                                }
                            }
                        },
                        onEditMediaClick = {
                            when {
                                currentPostType == PostType.FLASH -> showCoverPickerSheet = true
                                currentPostType == PostType.WORK -> {
                                    editingWorkPhoto = false
                                    currentStep = PostCreationStep.IMAGE_EDITOR
                                }
                                else -> currentStep = PostCreationStep.IMAGE_EDITOR
                            }
                        },
                        onReopenEditorClick = {
                            if (currentPostType == PostType.WORK) {
                                editingWorkPhoto = true
                            }
                            currentStep = PostCreationStep.IMAGE_EDITOR
                        },
                        onAddMorePhotosClick = {
                            showAddPhotoPicker = true
                        },
                        selectedWork = selectedLocalWork,
                        useGradientCanvas = useGradientCanvas,
                        storyGradientIndex = storyGradientIndex,
                        storyHeadline = storyHeadline,
                        storyBody = storyBody,
                        colorMatrix = if (editedPhotoUri == null) activeColorMatrix else null,
                        aspectRatio = selectedAspectRatio,
                        onAspectRatioChange = { selectedAspectRatio = it },
                        workTitle = workTitle,
                        onWorkTitleChange = {
                            workTitle = it
                            validationError = null
                        },
                        caption = caption,
                        onCaptionChange = {
                            caption = it
                            validationError = null
                        },
                        captionMentionSuggestions = captionMentionSuggestions,
                        onSelectCaptionMention = { user ->
                            val lastAt = caption.lastIndexOf('@')
                            if (lastAt >= 0) {
                                caption = "${caption.substring(0, lastAt)}@${user.username} "
                            }
                            captionMentionSuggestions = emptyList()
                        },
                        tags = tags,
                        onAddTag = { tag ->
                            val clean = tag.trim().removePrefix("#").lowercase()
                            if (clean.isNotBlank() && !tags.contains(clean) && tags.size < 20) {
                                tags = tags + clean
                                SoundManager.playReaction()
                            }
                        },
                        onRemoveTag = { tag ->
                            tags = tags - tag
                            SoundManager.playReaction()
                        },
                        tagInput = tagInput,
                        onTagInputChange = { tagInput = it },
                        mentions = mentions,
                        onAddMention = { mention ->
                            val clean = mention.trim().removePrefix("@").lowercase()
                            if (clean.isNotBlank() && !mentions.contains(clean) && mentions.size < 20) {
                                mentions = mentions + clean
                                SoundManager.playReaction()
                            }
                        },
                        onRemoveMention = { mention ->
                            mentions = mentions - mention
                            SoundManager.playReaction()
                        },
                        mentionInput = mentionInput,
                        onMentionInputChange = { mentionInput = it },
                        suggestedCreators = suggestedCreators,
                        invitedCollaborators = invitedCollaborators,
                        onRemoveCollaborator = { uid ->
                            invitedCollaborators = invitedCollaborators.filterNot { it.uid == uid }
                        },
                        onOpenCollabPicker = { showCollabPickerSheet = true },
                        location = locationInput,
                        onLocationChange = { locationInput = it },
                        audience = selectedAudience,
                        onAudienceChange = { selectedAudience = it },
                        onlyFriendsCount = onlyFriendsIds.size,
                        hideLikesCount = hideLikesCount,
                        onHideLikesCountChange = { hideLikesCount = it },
                        turnOffComments = turnOffComments,
                        onTurnOffCommentsChange = { turnOffComments = it },
                        allowRemix = allowRemix,
                        onAllowRemixChange = { allowRemix = it },
                        allowVisualRemix = allowVisualRemix,
                        onAllowVisualRemixChange = { allowVisualRemix = it },
                        allowStitchRemix = allowStitchRemix,
                        onAllowStitchRemixChange = { allowStitchRemix = it },
                        allowAudioRemix = allowAudioRemix,
                        onAllowAudioRemixChange = { allowAudioRemix = it },
                        shareAsTemplate = shareAsTemplate && usedTemplateAttribution == null,
                        onShareAsTemplateChange = { enabled ->
                            if (usedTemplateAttribution == null) {
                                shareAsTemplate = enabled
                                if (enabled && configuredTemplateDoc == null) {
                                    configuredTemplateDoc = buildActiveFlashTemplateDocument()
                                }
                            }
                        },
                        usedTemplateAttribution = usedTemplateAttribution,
                        templateSummaryText = templateSummary,
                        onOpenTemplateSteps = { showTemplateStepsDialog = true },
                        highQuality = highQualityUpload,
                        onHighQualityChange = { highQualityUpload = it },
                        selectedMusic = selectedMusic,
                        onOpenMusicPicker = { showMusicPickerSheet = true },
                        onClearMusic = { selectedMusic = null },
                        workCategory = workCategory,
                        allowDownload = allowDownload,
                        onAllowDownloadChange = { allowDownload = it },
                        validationError = validationError,
                        isPublishing = isPublishing || (currentPostType == PostType.FLASH && flashIsUploading),
                        uploadProgress = if (currentPostType == PostType.FLASH) flashUploadProgress else 0f,
                        onBack = { currentStep = PostCreationStep.IMAGE_EDITOR },
                        onPublish = { executePublish() },
                        onSaveDraft = {
                            SoundManager.playReaction()
                            saveDraftLocally(showToast = true)
                        }
                    )
                }
            }
        }
        }
    }

        if (showTemplateStepsDialog && currentPostType == PostType.FLASH && usedTemplateAttribution == null) {
            val activeVideoUri = editedPhotoUri ?: rawPhotoUri
            val activeVideoFile = activeVideoUri?.takeIf { it.scheme == "file" }?.path
                ?.let { java.io.File(it) }
                ?.takeIf { it.exists() && it.length() > 0L }
            ShareAsTemplateStepsDialog(
                initialDocument = buildActiveFlashTemplateDocument(),
                initialCategory = configuredTemplateCategory,
                initialPublishToCommunity = configuredTemplatePublishToCommunity,
                previewBitmap = flashThumbnailBitmap,
                previewVideoFile = activeVideoFile,
                fallbackMediaUri = activeVideoUri,
                onDismiss = { showTemplateStepsDialog = false },
                onAttachToPost = { configuredDoc, category, publishToCommunity ->
                    configuredTemplateDoc = configuredDoc
                    configuredTemplateCategory = category
                    configuredTemplatePublishToCommunity = publishToCommunity
                    shareAsTemplate = true
                    showTemplateStepsDialog = false
                    ToastManager.showToast("Template steps saved — ready to share with Flash!")
                },
                onPublished = {
                    PendingEditedTemplateRecipeStore.consume()
                    shareAsTemplate = false
                    showTemplateStepsDialog = false
                }
            )
        }

        if (showAddPhotoPicker) {
            val addSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            val maxMediaLimit = if (currentPostType == PostType.WORK) 4 else 10
            ModalBottomSheet(
                onDismissRequest = { showAddPhotoPicker = false },
                sheetState = addSheetState,
                containerColor = colors.cardSurface,
                contentColor = colors.textMain,
                shape = RoundedCornerShape(topStart = colors.sheetCornerRadius, topEnd = colors.sheetCornerRadius)
            ) {
                Box(modifier = Modifier.fillMaxWidth().fillMaxHeight(0.85f)) {
                    OscellionGalleryLayout(
                        layoutMode = com.chroma.studio.ui.components.GalleryLayoutMode.BOTTOM_SHEET,
                        title = if (currentPostType == PostType.WORK) "Add Showcase Images" else "Add Carousel Photos",
                        maxSelection = (maxMediaLimit - selectedPhotoUris.size).coerceAtLeast(1),
                        allowedMediaFilter = GalleryMediaTypeFilter.PHOTOS,
                        showCameraTile = false,
                        showAlbumsTab = false,
                        showHeader = true,
                        onPhotosSelected = { newUris ->
                            if (newUris.isNotEmpty()) {
                                selectedLocalWork = null
                                selectedPhotoUris = (selectedPhotoUris + newUris).distinct().take(maxMediaLimit)
                                validationError = null
                            }
                            showAddPhotoPicker = false
                        },
                        onClose = { showAddPhotoPicker = false }
                    )
                }
            }
        }

        if (showCoverPickerSheet && currentPostType == PostType.FLASH && activeFlashUri != null) {
            FlashCoverPickerBottomSheet(
                videoUri = activeFlashUri,
                trimStartMs = flashTrimStartMs,
                trimEndMs = flashTrimEndMs,
                initialFrameMs = selectedCoverFrameMs,
                initialCustomCoverUri = customCoverUri,
                onApply = { pickedCustomUri, pickedFrameMs, pickedBitmap ->
                    customCoverUri = pickedCustomUri
                    selectedCoverFrameMs = pickedFrameMs
                    if (pickedBitmap != null) {
                        flashThumbnailBitmap = pickedBitmap
                    }
                    showCoverPickerSheet = false
                },
                onDismiss = { showCoverPickerSheet = false }
            )
        }

        if (showCollabPickerSheet) {
            com.chroma.studio.ui.components.CollabPickerModalSheet(
                currentUserUid = FirebaseAuth.getInstance().currentUser?.uid.orEmpty(),
                initialSelection = invitedCollaborators,
                repository = discoverRepo,
                onDone = { picked ->
                    invitedCollaborators = picked
                    showCollabPickerSheet = false
                },
                onDismiss = { showCollabPickerSheet = false }
            )
        }

        if (showMusicPickerSheet) {
            com.chroma.studio.ui.components.StoryMusicPickerModal(
                isOpen = true,
                initialTrackId = selectedMusic?.trackId,
                headerTitle = "Add Music",
                onDismiss = { showMusicPickerSheet = false },
                onClipConfirmed = { picked ->
                    selectedMusic = picked
                    audioTrackName = "${picked.title} · ${picked.artist}"
                    showMusicPickerSheet = false
                }
            )
        }

        if (showDiscardDialog) {
            IosAlertDialog(
                title = "Save Draft Before Leaving?",
                message = "Keep your edits, caption, and settings so you can continue publishing later from Drafts.",
                confirmText = "Save Draft",
                onConfirm = {
                    saveDraftLocally(showToast = true)
                    showDiscardDialog = false
                    onClose()
                },
                dismissText = "Discard",
                onDismiss = {
                    showDiscardDialog = false
                    onClose()
                }
            )
        }
}

/**
 * Top Navigation Bar with Step Pill Indicator & PostType Label
 */
@Composable
private fun OneUiPostCreationTopBar(
    postType: PostType,
    currentStep: PostCreationStep,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onSaveDraft: (() -> Unit)? = null,
    isNextEnabled: Boolean,
    isPublishing: Boolean
) {
    val colors = LocalOscellionColors.current
    val isDark = colors.isDark
    val barBg = if (currentStep == PostCreationStep.POST_DETAILS) {
        if (isDark) Color(0xFF080808) else Color(0xFFFAFAFA)
    } else {
        colors.bg
    }
    val textPrimary = if (isDark) Color(0xFFFAFAFA) else Color(0xFF000000)
    val textMuted = if (isDark) Color(0xFF8E8E93) else Color(0xFF71717A)
    val draftBg = if (isDark) Color(0xFF17171A) else Color(0xFFF2F4F7)
    val postGradient = if (isNextEnabled) {
        Brush.horizontalGradient(listOf(Color(0xFF0381FE), Color(0xFF0072DE)))
    } else {
        Brush.horizontalGradient(
            listOf(
                Color(0xFF0381FE).copy(alpha = 0.38f),
                Color(0xFF0072DE).copy(alpha = 0.38f)
            )
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(barBg)
            .statusBarsPadding()
            .height(56.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Clean borderless Back / Close IconButton matching LoginScreen
        IconButton(
            onClick = {
                SoundManager.playReaction()
                onBack()
            },
            modifier = Modifier.size(38.dp)
        ) {
            Icon(
                imageVector = if (currentStep == PostCreationStep.MEDIA_PICKER) Lucide.X else Lucide.ChevronLeft,
                contentDescription = "Back",
                tint = textPrimary,
                modifier = Modifier.size(if (currentStep == PostCreationStep.MEDIA_PICKER) 20.dp else 24.dp)
            )
        }

        // Center Step Indicator matching LoginScreen progress pills (20dp / 6dp / 4dp)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val stepIndex = when (currentStep) {
                PostCreationStep.MEDIA_PICKER -> 0
                PostCreationStep.IMAGE_EDITOR -> 1
                PostCreationStep.POST_DETAILS -> 2
            }
            repeat(3) { index ->
                val isActive = index == stepIndex
                val isDone = index <= stepIndex
                val pillWidth by animateFloatAsState(
                    targetValue = if (isActive) 20f else 6f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "stepPillWidth"
                )
                Box(
                    modifier = Modifier
                        .height(4.dp)
                        .width(pillWidth.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            if (isDone) Color(0xFF0381FE)
                            else textMuted.copy(alpha = 0.25f)
                        )
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (onSaveDraft != null && !isPublishing) {
                OscellionSecondaryPillButton(
                    onClick = onSaveDraft,
                    isDark = isDark,
                    height = 36.dp,
                    modifier = Modifier
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Lucide.Save, contentDescription = "Save Draft", tint = Color(0xFF0064FA), modifier = Modifier.size(14.dp))
                        Text(
                            text = "Draft",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.2).sp,
                            color = textPrimary,
                            fontFamily = InterFontFamily
                        )
                    }
                }
            }

            // Primary gradient pill matching UserProfileScreen button
            val buttonLabel = when (currentStep) {
                PostCreationStep.POST_DETAILS -> "Post"
                else -> "Next"
            }

            OscellionPrimaryGradientButton(
                onClick = onNext,
                height = 36.dp,
                enabled = isNextEnabled,
                modifier = Modifier.widthIn(min = 74.dp)
            ) {
                if (isPublishing) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Text(
                        text = buttonLabel,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.2).sp,
                        color = Color.White,
                        fontFamily = InterFontFamily,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }
}

/**
 * Floating Rounded Icon-Only Navigation Dock Panel for Switching Post Types (Post, Flash, Story, Work)
 */
@Composable
private fun PostTypeSegmentedBar(
    selectedType: PostType,
    onSelectType: (PostType) -> Unit
) {
    val colors = LocalOscellionColors.current
    val isDark = colors.isDark
    val haptic = LocalHapticFeedback.current
    val types = PostType.entries
    val selectedIndex = types.indexOf(selectedType).coerceAtLeast(0)

    val dockSurface = if (isDark) Color(0xEB1A1A1E) else Color(0xF5FFFFFF)
    val dockBorder = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)

    Surface(
        shape = RoundedCornerShape(30.dp),
        color = dockSurface,
        shadowElevation = 18.dp,
        border = BorderStroke(0.75.dp, dockBorder),
        modifier = Modifier.width(244.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(5.dp)
                .height(48.dp)
        ) {
            val slotWidth = maxWidth / types.size
            val indicatorOffset by animateDpAsState(
                targetValue = slotWidth * selectedIndex,
                animationSpec = spring(
                    dampingRatio = 0.70f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "floatingDockSlideX"
            )

            // Animated sliding active rounded capsule
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(slotWidth)
                    .fillMaxHeight()
                    .padding(horizontal = 2.dp)
                    .shadow(
                        elevation = 8.dp,
                        shape = RoundedCornerShape(24.dp),
                        ambientColor = Color(0xFF0381FE).copy(alpha = 0.40f),
                        spotColor = Color(0xFF0381FE).copy(alpha = 0.50f)
                    )
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF0A84FF), Color(0xFF0066DF))
                        )
                    )
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                types.forEach { type ->
                    val isSelected = type == selectedType
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()

                    val iconScale by animateFloatAsState(
                        targetValue = when {
                            isPressed -> 0.84f
                            isSelected -> 1.15f
                            else -> 1.0f
                        },
                        animationSpec = spring(
                            dampingRatio = 0.58f,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "dockIconScale_${type.id}"
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (isSelected) Color.White else colors.textMuted,
                        animationSpec = tween(durationMillis = 200),
                        label = "dockIconTint_${type.id}"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(24.dp))
                            .semantics {
                                contentDescription = type.title
                            }
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.Tab
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectType(type)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = type.icon,
                            contentDescription = type.title,
                            tint = iconTint,
                            modifier = Modifier
                                .size(21.dp)
                                .scale(iconScale)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkLayersCanvasThumb(
    layersJson: String,
    workRepo: WorkRepository,
    modifier: Modifier = Modifier
) {
    val colors = LocalOscellionColors.current
    var layers by remember(layersJson) { mutableStateOf<List<GradientLayer>?>(null) }

    LaunchedEffect(layersJson) {
        layers = withContext(Dispatchers.IO) {
            try {
                workRepo.deserializeLayers(layersJson)
            } catch (_: Exception) {
                emptyList()
            }
        }
    }

    val loaded = layers
    if (!loaded.isNullOrEmpty()) {
        CanvasPreview(
            layers = loaded,
            shape = "full",
            borderColor = Color.Transparent,
            isStatic = true,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(Brush.linearGradient(listOf(Color(0xFF6366F1), colors.primary))),
            contentAlignment = Alignment.Center
        ) {
            Icon(Lucide.Palette, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(22.dp))
        }
    }
}

/**
 * Quick Picker for User's Saved Chroma Works
 */
@Composable
private fun WorkSavedProjectsQuickStrip(
    works: List<ChromaWork>,
    workRepo: WorkRepository,
    selectedWork: ChromaWork?,
    onSelectWork: (ChromaWork) -> Unit
) {
    val colors = LocalOscellionColors.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Pick From Your Chroma Works",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.textMain,
                fontFamily = InterFontFamily
            )
            Text(
                text = "${works.size} projects",
                fontSize = 11.sp,
                color = colors.textMuted,
                fontFamily = InterFontFamily
            )
        }
        Spacer(Modifier.height(6.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(works) { work ->
                val isSelected = selectedWork?.id == work.id
                Box(
                    modifier = Modifier
                        .width(130.dp)
                        .clip(RoundedCornerShape(colors.cardCornerRadius))
                        .background(colors.cardSurface)
                        .border(
                            width = if (isSelected) 1.5.dp else 0.5.dp,
                            color = if (isSelected) colors.primary else colors.cardBorder,
                            shape = RoundedCornerShape(colors.cardCornerRadius)
                        )
                        .clickable { onSelectWork(work) }
                        .padding(10.dp)
                ) {
                    Column {
                        WorkLayersCanvasThumb(
                            layersJson = work.layersJson,
                            workRepo = workRepo,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = work.name.ifBlank { "Untitled" },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textMain,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Canvas project",
                            fontSize = 10.sp,
                            color = colors.textMuted
                        )
                    }
                }
            }
        }
    }
}

/**
 * Quick Option Card to start Story with a Gradient Theme
 */
@Composable
private fun StoryGradientPromptCard(
    onSelectGradient: () -> Unit
) {
    val colors = LocalOscellionColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(colors.cardCornerRadius))
            .background(
                Brush.horizontalGradient(
                    if (colors.isDark) listOf(Color(0xFF1E1035), Color(0xFF0F0C20))
                    else listOf(Color(0xFFEEF2FF), Color(0xFFF5F3FF))
                )
            )
            .border(
                0.5.dp,
                if (colors.isDark) Color(0xFF6366F1).copy(alpha = 0.4f) else Color(0xFF6366F1).copy(alpha = 0.2f),
                RoundedCornerShape(colors.cardCornerRadius)
            )
            .clickable { onSelectGradient() }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(Color(0xFF4A00E0), Color(0xFFFF416C)))),
            contentAlignment = Alignment.Center
        ) {
            Icon(Lucide.Sparkles, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Create with Gradient Story Canvas",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.textMain,
                fontFamily = InterFontFamily
            )
            Text(
                text = "Type thoughts, quotes & design on live vibrant colors",
                fontSize = 11.5.sp,
                color = colors.textMuted,
                fontFamily = InterFontFamily
            )
        }
        Icon(Lucide.ChevronRight, contentDescription = null, tint = Color(0xFF6366F1), modifier = Modifier.size(16.dp))
    }
}

/**
 * Dedicated Presentation Studio for Creative Work Posts (Stage 2)
 */
@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun WorkStudioPresentationView(
    workRepo: WorkRepository,
    photoUris: List<Uri>,
    selectedPhotoIndex: Int,
    onSelectPhotoIndex: (Int) -> Unit,
    onEditPhotosClick: () -> Unit,
    onAddMorePhotosClick: () -> Unit,
    selectedWork: ChromaWork?,
    workTitle: String,
    onWorkTitleChange: (String) -> Unit,
    aspectRatio: String,
    onAspectRatioChange: (String) -> Unit,
    category: String,
    onCategoryChange: (String) -> Unit,
    tools: List<String>,
    onToggleTool: (String) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalOscellionColors.current
    val scrollState = rememberScrollState()
    val textMain = colors.textMain
    val textMuted = colors.textMuted
    val coverUri = photoUris.getOrNull(selectedPhotoIndex) ?: photoUris.firstOrNull()
    val previewAspect = when (aspectRatio) {
        "16:9" -> 1.777f
        "1:1" -> 1f
        "4:5" -> 0.8f
        else -> 1.333f
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .imePadding()
            .navigationBarsPadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Presentation Preview Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(previewAspect)
                .clip(RoundedCornerShape(colors.cardCornerRadius))
                .background(colors.cardSurface)
                .border(0.5.dp, colors.glassBorder, RoundedCornerShape(colors.cardCornerRadius))
                .shadow(12.dp, RoundedCornerShape(colors.cardCornerRadius)),
            contentAlignment = Alignment.Center
        ) {
            if (coverUri != null) {
                AsyncImage(
                    model = coverUri,
                    contentDescription = "Work Showcase Visual",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (selectedWork != null) {
                WorkLayersCanvasThumb(
                    layersJson = selectedWork.layersJson,
                    workRepo = workRepo,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFF6366F1), colors.primary))),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Lucide.Palette, null, tint = colors.onPrimary, modifier = Modifier.size(40.dp))
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = workTitle.ifBlank { "Chroma Showcase Project" },
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.onPrimary
                        )
                    }
                }
            }

            if (coverUri != null) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(colors.buttonCornerRadius))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .border(0.5.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(colors.buttonCornerRadius))
                        .clickable {
                            SoundManager.playReaction()
                            onEditPhotosClick()
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Lucide.SlidersHorizontal, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                    Text("Edit in Studio", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                }
            }
        }

        // Showcase Multi-Image Strip (when gallery photos selected)
        if (selectedWork == null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(photoUris) { idx, uri ->
                        val isCurrent = idx == selectedPhotoIndex
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(colors.buttonCornerRadius))
                                .border(
                                    width = if (isCurrent) 2.dp else 0.75.dp,
                                    color = if (isCurrent) colors.primary else colors.cardBorderSubtle,
                                    shape = RoundedCornerShape(colors.buttonCornerRadius)
                                )
                                .clickable { onSelectPhotoIndex(idx) }
                        ) {
                            AsyncImage(
                                model = uri,
                                contentDescription = "Showcase ${idx + 1}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(3.dp)
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.65f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("${idx + 1}", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                    if (photoUris.size < 4) {
                        item {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(colors.buttonCornerRadius))
                                    .background(colors.cardSurface)
                                    .border(0.75.dp, colors.cardBorderSubtle, RoundedCornerShape(colors.buttonCornerRadius))
                                    .clickable { onAddMorePhotosClick() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Lucide.Plus, contentDescription = "Add Image", tint = colors.primary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Work Title Field
        OneUiSettingsGroup(title = "Work Title") {
            TextField(
                value = workTitle,
                onValueChange = { if (it.length <= 120) onWorkTitleChange(it) },
                placeholder = { Text("Name your masterwork (e.g. Obsidian HUD System)", color = textMuted, fontSize = 13.5.sp) },
                singleLine = true,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedTextColor = textMain,
                    unfocusedTextColor = textMain
                ),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
            )
        }

        // Aspect Ratio Pills
        OneUiSettingsGroup(title = "Showcase Ratio") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("4:3", "16:9", "1:1", "4:5").forEach { ratio ->
                    val isSelected = aspectRatio == ratio
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(colors.pillCornerRadius))
                            .background(if (isSelected) colors.primary else colors.cardSurfaceElevated)
                            .clickable {
                                SoundManager.playReaction()
                                onAspectRatioChange(ratio)
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = ratio,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isSelected) colors.onPrimary else textMuted
                        )
                    }
                }
            }
        }

        // Project Category Selector
        OneUiSettingsGroup(title = "Project Category") {
            val categories = listOf("Digital Art", "UI / UX", "3D & Motion", "Branding", "Illustration", "Typography")
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                categories.forEach { cat ->
                    val isSelected = category == cat
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(colors.pillCornerRadius))
                            .background(if (isSelected) colors.primary else colors.cardSurfaceElevated)
                            .clickable {
                                SoundManager.playReaction()
                                onCategoryChange(cat)
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = cat,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) colors.onPrimary else textMuted
                        )
                    }
                }
            }
        }

        // Tools Used Selector
        OneUiSettingsGroup(title = "Tools Used") {
            val toolPresets = listOf("Chroma Studio", "Figma", "Blender", "Procreate", "Photoshop", "Illustrator")
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                toolPresets.forEach { tool ->
                    val isSelected = tools.contains(tool)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(colors.pillCornerRadius))
                            .background(if (isSelected) colors.success else colors.cardSurfaceElevated)
                            .clickable { onToggleTool(tool) }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = tool,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) colors.onPrimary else textMuted
                        )
                    }
                }
            }
        }

        Button(
            onClick = onNext,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(colors.pillCornerRadius),
            colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary)
        ) {
            Text("Proceed to Work Details", color = colors.onPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/**
 * Dedicated Styling Studio for 24h Story Posts (Stage 2)
 */
@Composable
private fun StoryStudioStylingView(
    backgroundUri: Uri?,
    useGradientCanvas: Boolean,
    selectedThemeIndex: Int,
    onThemeIndexChange: (Int) -> Unit,
    headline: String,
    onHeadlineChange: (String) -> Unit,
    body: String,
    onBodyChange: (String) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalOscellionColors.current
    val textMain = colors.textMain
    val textMuted = colors.textMuted
    val activeTheme = StoryGradientThemes.getOrElse(selectedThemeIndex) { StoryGradientThemes.first() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 9:16 Full Screen Live Story Card
        Box(
            modifier = Modifier
                .width(220.dp)
                .height(390.dp)
                .clip(RoundedCornerShape(colors.sheetCornerRadius))
                .background(Brush.verticalGradient(activeTheme.colors))
                .shadow(16.dp, RoundedCornerShape(colors.sheetCornerRadius)),
            contentAlignment = Alignment.Center
        ) {
            if (backgroundUri != null && !useGradientCanvas) {
                AsyncImage(
                    model = backgroundUri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.35f))
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (headline.isNotBlank()) {
                    Text(
                        text = headline,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                }
                if (body.isNotBlank()) {
                    Text(
                        text = body,
                        fontSize = 14.sp,
                        color = Color.White.copy(alpha = 0.9f),
                        textAlign = TextAlign.Center
                    )
                } else if (headline.isBlank()) {
                    Text(
                        text = "Your Story text will appear here",
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.6f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Expiration pill badge
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                .clip(RoundedCornerShape(colors.pillCornerRadius))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Lucide.Clock, null, tint = Color.White, modifier = Modifier.size(10.dp))
                    Text("24h", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Live Gradient Theme Selector
        OneUiSettingsGroup(title = "Gradient Story Palette") {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(StoryGradientThemes) { idx, theme ->
                    val isSelected = idx == selectedThemeIndex
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(theme.colors))
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) Color.White else Color.Transparent,
                                shape = CircleShape
                            )
                            .clickable {
                                SoundManager.playReaction()
                                onThemeIndexChange(idx)
                            }
                    )
                }
            }
        }

        // Text Overlay inputs
        OneUiSettingsGroup(title = "Story Content") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextField(
                    value = headline,
                    onValueChange = onHeadlineChange,
                    placeholder = { Text("Add headline / mood...", fontSize = 13.sp, color = textMuted) },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = colors.inputBg,
                        unfocusedContainerColor = colors.inputBg,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedTextColor = textMain,
                        unfocusedTextColor = textMain
                    ),
                    shape = RoundedCornerShape(colors.buttonCornerRadius),
                    modifier = Modifier.fillMaxWidth()
                )

                TextField(
                    value = body,
                    onValueChange = onBodyChange,
                    placeholder = { Text("Write your story message...", fontSize = 13.sp, color = textMuted) },
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = colors.inputBg,
                        unfocusedContainerColor = colors.inputBg,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        focusedTextColor = textMain,
                        unfocusedTextColor = textMain
                    ),
                    shape = RoundedCornerShape(colors.buttonCornerRadius),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp, max = 120.dp)
                )
            }
        }

        Button(
            onClick = onNext,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(colors.pillCornerRadius),
            colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary)
        ) {
            Text("Proceed to Story Settings", color = colors.onPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/**
 * Universal Stage 3: Post Details Input & Information Form tailored to PostType
 * Follows the Official Fixed Design System (LocalOscellionColors, crisp rounded surfaces, InterFontFamily).
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun UniversalPostDetailsInputView(
    postType: PostType,
    workRepo: WorkRepository,
    previewUri: Uri?,
    flashThumbnailBitmap: Bitmap? = null,
    flashDurationSec: Long = 0L,
    selectedPhotoUris: List<Uri> = emptyList(),
    onRemovePhotoAt: (Int) -> Unit = {},
    onEditMediaClick: () -> Unit = {},
    onReopenEditorClick: () -> Unit = {},
    onAddMorePhotosClick: () -> Unit = {},
    selectedWork: ChromaWork? = null,
    useGradientCanvas: Boolean = false,
    storyGradientIndex: Int = 0,
    storyHeadline: String = "",
    storyBody: String = "",
    colorMatrix: ColorMatrix?,
    aspectRatio: String,
    onAspectRatioChange: (String) -> Unit = {},
    workTitle: String = "",
    onWorkTitleChange: (String) -> Unit = {},
    caption: String,
    onCaptionChange: (String) -> Unit,
    captionMentionSuggestions: List<UserProfile> = emptyList(),
    onSelectCaptionMention: (UserProfile) -> Unit = {},
    tags: List<String>,
    onAddTag: (String) -> Unit,
    onRemoveTag: (String) -> Unit,
    tagInput: String,
    onTagInputChange: (String) -> Unit,
    mentions: List<String>,
    onAddMention: (String) -> Unit,
    onRemoveMention: (String) -> Unit,
    mentionInput: String,
    onMentionInputChange: (String) -> Unit,
    suggestedCreators: List<UserProfile>,
    invitedCollaborators: List<com.chroma.studio.model.CollabParticipant> = emptyList(),
    onRemoveCollaborator: (String) -> Unit = {},
    onOpenCollabPicker: () -> Unit = {},
    location: String,
    onLocationChange: (String) -> Unit,
    audience: String,
    onAudienceChange: (String) -> Unit,
    onlyFriendsCount: Int = 0,
    hideLikesCount: Boolean = false,
    onHideLikesCountChange: (Boolean) -> Unit = {},
    turnOffComments: Boolean = false,
    onTurnOffCommentsChange: (Boolean) -> Unit = {},
    allowRemix: Boolean,
    onAllowRemixChange: (Boolean) -> Unit,
    allowVisualRemix: Boolean = true,
    onAllowVisualRemixChange: (Boolean) -> Unit = {},
    allowStitchRemix: Boolean = true,
    onAllowStitchRemixChange: (Boolean) -> Unit = {},
    allowAudioRemix: Boolean = true,
    onAllowAudioRemixChange: (Boolean) -> Unit = {},
    shareAsTemplate: Boolean = false,
    onShareAsTemplateChange: (Boolean) -> Unit = {},
    usedTemplateAttribution: com.chroma.studio.model.TemplateAttributionRef? = null,
    templateSummaryText: String = "3 guided steps",
    onOpenTemplateSteps: () -> Unit = {},
    highQuality: Boolean,
    onHighQualityChange: (Boolean) -> Unit,
    selectedMusic: com.chroma.studio.data.AttachedMusicSelection? = null,
    onOpenMusicPicker: () -> Unit = {},
    onClearMusic: () -> Unit = {},
    workCategory: String,
    allowDownload: Boolean,
    onAllowDownloadChange: (Boolean) -> Unit,
    validationError: String? = null,
    isPublishing: Boolean,
    uploadProgress: Float = 0f,
    onBack: () -> Unit = {},
    onPublish: () -> Unit,
    onSaveDraft: () -> Unit = {}
) {
    val oscellionColors = LocalOscellionColors.current
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()
    val isScrolled by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 36 }
    }
    var activePhotoIndex by remember(selectedPhotoUris.size) {
        mutableIntStateOf(0)
    }
    var showNearbyLocationsSheet by remember { mutableStateOf(false) }

    val screenTitle = when (postType) {
        PostType.PHOTO -> "New Photo Post"
        PostType.FLASH -> "Publish Flash Video"
        PostType.WORK -> "Publish Creative Work"
        PostType.STORY -> "Share 24h Story"
    }
    val mainActionText = when (postType) {
        PostType.PHOTO -> "Share Post"
        PostType.FLASH -> if (shareAsTemplate) "Post Flash & Template" else "Post Flash"
        PostType.WORK -> "Publish Masterwork"
        PostType.STORY -> "Share to Story"
    }

    HigTheme(darkTheme = oscellionColors.isDark) {
        val colors = LocalHigColors.current

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.bgGrouped)
                .imePadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                HigTopNavBar(
                    inlineTitle = screenTitle,
                    isScrolled = isScrolled,
                    onBack = onBack,
                    onDraft = onSaveDraft
                )

                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    // Large Navigation Title matching ios_hig_post_composer
                    item {
                        Text(
                            text = screenTitle,
                            color = colors.labelPrimary,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.6).sp,
                            modifier = Modifier.padding(top = 6.dp, bottom = 14.dp)
                        )
                    }

                    // Validation Error Banner
                    if (!validationError.isNullOrBlank()) {
                        item {
                            HigCard(modifier = Modifier.padding(bottom = 12.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(colors.sysRed.copy(alpha = 0.12f))
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    Icon(Lucide.TriangleAlert, null, tint = colors.sysRed, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = validationError,
                                        color = colors.sysRed,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    // SECTION 1: PREVIEW, CAPTION, FRAME SHAPE / COVER ACTIONS & SELECTED STRIP
                    item {
                        val showRatioAndStrip = postType == PostType.PHOTO || (postType == PostType.WORK && selectedWork == null)
                        val ratioChoices = remember(postType) {
                            if (postType == PostType.WORK) {
                                listOf(
                                    FrameRatio.CLASSIC_4_3,
                                    FrameRatio.LANDSCAPE_16_9,
                                    FrameRatio.SQUARE_1_1,
                                    FrameRatio.PORTRAIT_4_5
                                )
                            } else {
                                listOf(
                                    FrameRatio.PORTRAIT_4_5,
                                    FrameRatio.SQUARE_1_1,
                                    FrameRatio.TALL_3_4,
                                    FrameRatio.LANDSCAPE_16_9
                                )
                            }
                        }
                        val selectedFrameRatio = ratioChoices.firstOrNull { it.ratioString == aspectRatio }
                            ?: ratioChoices.first()
                        val selectedRatioIndex = ratioChoices.indexOf(selectedFrameRatio).coerceAtLeast(0)
                        val displayedPreviewUri = selectedPhotoUris.getOrNull(activePhotoIndex) ?: previewUri

                        HigCard {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier.padding(16.dp)
                            ) {
                                if (postType == PostType.FLASH) {
                                    // 3:4 Vertical Flash Cover Preview
                                    Box(
                                        modifier = Modifier
                                            .width(84.dp)
                                            .aspectRatio(3f / 4f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(colors.bgFillTertiary)
                                            .clickable { onEditMediaClick() }
                                    ) {
                                        if (flashThumbnailBitmap != null) {
                                            Image(
                                                bitmap = flashThumbnailBitmap.asImageBitmap(),
                                                contentDescription = "Flash Cover Thumbnail",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else if (displayedPreviewUri != null) {
                                            AsyncImage(
                                                model = displayedPreviewUri,
                                                contentDescription = "Flash Cover Thumbnail",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(Brush.verticalGradient(colors.btnPrimaryColors)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                HigIcons.FilmStrip(color = Color.White, modifier = Modifier.size(24.dp))
                                            }
                                        }

                                        // Play Badge
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.45f))
                                        ) {
                                            HigIcons.PlayTriangle(color = Color.White, modifier = Modifier.size(10.dp))
                                        }

                                        // Cover Label Bar
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .fillMaxWidth()
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                                                    )
                                                )
                                                .padding(vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = if (flashDurationSec > 0L) "Cover · ${flashDurationSec}s" else "Edit Cover",
                                                color = Color.White,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                } else {
                                    // Live Morphing Photo / Work / Story Preview + Edit Capsule
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.width(88.dp)
                                    ) {
                                        val previewRatio = when {
                                            postType == PostType.STORY -> 3f / 4f
                                            showRatioAndStrip -> selectedFrameRatio.ratioFloat
                                            else -> 1f
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(max = 118.dp)
                                                .aspectRatio(previewRatio)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(colors.bgFillTertiary)
                                                .clickable {
                                                    if (postType == PostType.WORK && selectedWork == null && selectedPhotoUris.isNotEmpty()) {
                                                        onReopenEditorClick()
                                                    } else {
                                                        onEditMediaClick()
                                                    }
                                                }
                                        ) {
                                            if (useGradientCanvas && postType == PostType.STORY) {
                                                val activeTheme = StoryGradientThemes.getOrElse(storyGradientIndex) { StoryGradientThemes.first() }
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .background(Brush.linearGradient(activeTheme.colors)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (storyHeadline.isNotBlank()) {
                                                        Text(
                                                            text = storyHeadline,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color.White,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis,
                                                            textAlign = TextAlign.Center,
                                                            modifier = Modifier.padding(6.dp)
                                                        )
                                                    } else {
                                                        Icon(Lucide.Sparkles, null, tint = Color.White, modifier = Modifier.size(22.dp))
                                                    }
                                                }
                                            } else if (displayedPreviewUri != null) {
                                                AsyncImage(
                                                    model = displayedPreviewUri,
                                                    contentDescription = "Post Thumbnail",
                                                    contentScale = ContentScale.Crop,
                                                    colorFilter = colorMatrix?.let { ColorFilter.colorMatrix(it) },
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else if (selectedWork != null) {
                                                WorkLayersCanvasThumb(
                                                    layersJson = selectedWork.layersJson,
                                                    workRepo = workRepo,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .background(Brush.verticalGradient(colors.btnPrimaryColors)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(postType.icon, null, tint = Color.White, modifier = Modifier.size(22.dp))
                                                }
                                            }

                                            // Visual SVG Frame Shape Overlay Pill
                                            if (showRatioAndStrip) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .align(Alignment.BottomCenter)
                                                        .padding(bottom = 6.dp)
                                                        .clip(CircleShape)
                                                        .background(Color.Black.copy(alpha = 0.52f))
                                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                                ) {
                                                    AspectRatioShapeIcon(
                                                        ratio = selectedFrameRatio,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(13.dp),
                                                        strokeWidth = 1.8.dp,
                                                        fillAlpha = 0.24f
                                                    )
                                                }
                                            }
                                        }

                                        Hig3DCapsuleButton(
                                            onClick = {
                                                if (postType == PostType.WORK && selectedWork == null && selectedPhotoUris.isNotEmpty()) {
                                                    onReopenEditorClick()
                                                } else {
                                                    onEditMediaClick()
                                                }
                                            },
                                            gradientColors = colors.btnTintedColors,
                                            contentPadding = PaddingValues(horizontal = 10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(28.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                HigIcons.Sliders(color = colors.sysBlue, modifier = Modifier.size(12.dp))
                                                Text(
                                                    text = if (postType == PostType.STORY) "Edit Story" else "Edit",
                                                    color = colors.sysBlue,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }

                                // Title (Work) + Caption Input & Counter
                                Column(
                                    verticalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = if (postType == PostType.FLASH) 112.dp else 120.dp)
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        if (postType == PostType.WORK) {
                                            Box(
                                                contentAlignment = Alignment.CenterStart,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(colors.bgFillQuaternary)
                                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                            ) {
                                                if (workTitle.isEmpty()) {
                                                    Text(
                                                        text = "Work Title (required)",
                                                        color = colors.labelTertiary,
                                                        fontSize = 14.5.sp,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }
                                                BasicTextField(
                                                    value = workTitle,
                                                    onValueChange = { if (it.length <= 120) onWorkTitleChange(it) },
                                                    singleLine = true,
                                                    cursorBrush = SolidColor(colors.sysBlue),
                                                    textStyle = TextStyle(
                                                        color = colors.labelPrimary,
                                                        fontSize = 14.5.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    ),
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                            Spacer(Modifier.height(8.dp))
                                        }

                                        Box(modifier = Modifier.fillMaxWidth()) {
                                            if (caption.isEmpty()) {
                                                Text(
                                                    text = when (postType) {
                                                        PostType.PHOTO -> "Write a caption… Use #tags or @mention"
                                                        PostType.FLASH -> "Describe your flash… Use #tags or @mention"
                                                        PostType.WORK -> "Describe concept, process & inspiration…"
                                                        PostType.STORY -> "Story subtext (optional)…"
                                                    },
                                                    color = colors.labelTertiary,
                                                    fontSize = 15.sp,
                                                    lineHeight = 21.sp
                                                )
                                            }
                                            BasicTextField(
                                                value = caption,
                                                onValueChange = { if (it.length <= 1000) onCaptionChange(it) },
                                                cursorBrush = SolidColor(colors.sysBlue),
                                                textStyle = TextStyle(
                                                    color = colors.labelPrimary,
                                                    fontSize = 15.sp,
                                                    lineHeight = 21.sp
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = if (postType == PostType.FLASH) 88.dp else 96.dp)
                                            )
                                        }
                                    }

                                    Row(
                                        horizontalArrangement = if (postType == PostType.FLASH) Arrangement.SpaceBetween else Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp)
                                    ) {
                                        if (postType == PostType.FLASH) {
                                            Text(
                                                text = "Tap preview for cover",
                                                color = colors.labelSecondary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                        Text(
                                            text = "${caption.length} / 1000",
                                            color = if (caption.length >= 920) colors.sysOrange else colors.labelSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            textAlign = TextAlign.End
                                        )
                                    }
                                }
                            }

                            // Inline @mention autocomplete from caption
                            if (captionMentionSuggestions.isNotEmpty()) {
                                HigHairlineDivider()
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Mention creator",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.labelSecondary
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(captionMentionSuggestions, key = { it.uid.ifBlank { it.username } }) { user ->
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(colors.bgFillTertiary)
                                                    .clickable { onSelectCaptionMention(user) }
                                                    .padding(start = 6.dp, end = 10.dp, top = 5.dp, bottom = 5.dp)
                                            ) {
                                                IosAvatarView(
                                                    name = user.displayName.ifBlank { user.username },
                                                    avatarUrl = user.avatarUrl,
                                                    size = 20.dp
                                                )
                                                Text(
                                                    text = "@${user.username}",
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = colors.sysBlue
                                                )
                                                if (user.verified) {
                                                    VerifiedBadge(size = 12.dp, tone = user.verifiedTone)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Flash 2-Column 3D Capsule Actions
                            if (postType == PostType.FLASH) {
                                HigHairlineDivider()
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp)
                                ) {
                                    Hig3DCapsuleButton(
                                        onClick = { onEditMediaClick() },
                                        gradientColors = colors.btnTintedColors,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            HigIcons.PhotoFrame(color = colors.sysBlue, modifier = Modifier.size(15.dp))
                                            Text("Choose Cover", color = colors.sysBlue, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                    Hig3DCapsuleButton(
                                        onClick = { onReopenEditorClick() },
                                        gradientColors = colors.btnSecondaryColors,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            HigIcons.Scissors(color = colors.labelPrimary, modifier = Modifier.size(15.dp))
                                            Text("Re-edit Video", color = colors.labelPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }

                            // Work category + Chroma Project badge row
                            if (postType == PostType.WORK) {
                                HigHairlineDivider()
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(colors.sysBlueTint)
                                            .clickable { onEditMediaClick() }
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text("$workCategory · Edit", color = colors.sysBlue, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    if (selectedWork != null) {
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(colors.sysGreen.copy(alpha = 0.16f))
                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text("Chroma Project", color = colors.sysGreen, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }

                            // Visual SVG Frame Shape Selector + Selected Photos Strip
                            if (showRatioAndStrip) {
                                val maxCount = if (postType == PostType.WORK) 4 else 10
                                val stripTitle = if (postType == PostType.WORK) {
                                    "Showcase Visuals (${selectedPhotoUris.size}/$maxCount)"
                                } else {
                                    "Selected Photos (${selectedPhotoUris.size}/$maxCount)"
                                }

                                HigHairlineDivider()

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    Text(
                                        text = "Frame Shape",
                                        color = colors.labelSecondary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    HigSegmentedControl(
                                        items = ratioChoices,
                                        selectedIndex = selectedRatioIndex,
                                        onSelect = { _, ratio ->
                                            SoundManager.playReaction()
                                            onAspectRatioChange(ratio.ratioString)
                                        },
                                        modifier = Modifier.width(196.dp),
                                        height = 38.dp
                                    ) { ratio, isSelected ->
                                        AspectRatioShapeIcon(
                                            ratio = ratio,
                                            tint = if (isSelected) colors.sysBlue else colors.labelSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                HigHairlineDivider()

                                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 10.dp)
                                    ) {
                                        Text(
                                            text = stripTitle,
                                            color = colors.sysBlue,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(text = "Tap to preview", color = colors.labelSecondary, fontSize = 11.sp)
                                    }

                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        itemsIndexed(selectedPhotoUris) { idx, uri ->
                                            val isSelected = idx == activePhotoIndex
                                            Box(
                                                modifier = Modifier
                                                    .size(58.dp)
                                                    .clip(RoundedCornerShape(11.dp))
                                                    .background(colors.bgFillTertiary)
                                                    .drawWithContent {
                                                        drawContent()
                                                        if (isSelected) {
                                                            drawRoundRect(
                                                                color = colors.sysBlue,
                                                                cornerRadius = CornerRadius(11.dp.toPx(), 11.dp.toPx()),
                                                                style = Stroke(width = 3.dp.toPx())
                                                            )
                                                        }
                                                    }
                                                    .clickable { activePhotoIndex = idx }
                                            ) {
                                                AsyncImage(
                                                    model = uri,
                                                    contentDescription = "Photo ${idx + 1}",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                                // Order Number Badge
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .align(Alignment.TopStart)
                                                        .padding(4.dp)
                                                        .size(17.dp)
                                                        .clip(CircleShape)
                                                        .background(Color.Black.copy(alpha = 0.55f))
                                                ) {
                                                    Text("${idx + 1}", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                }
                                                // Remove Button
                                                if (selectedPhotoUris.size > 1) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier
                                                            .align(Alignment.TopEnd)
                                                            .padding(4.dp)
                                                            .size(17.dp)
                                                            .clip(CircleShape)
                                                            .background(Color.Black.copy(alpha = 0.60f))
                                                            .clickable {
                                                                if (activePhotoIndex >= selectedPhotoUris.size - 1) {
                                                                    activePhotoIndex = (selectedPhotoUris.size - 2).coerceAtLeast(0)
                                                                }
                                                                onRemovePhotoAt(idx)
                                                            }
                                                    ) {
                                                        HigIcons.Close(color = Color.White, modifier = Modifier.size(9.dp))
                                                    }
                                                }
                                            }
                                        }

                                        if (selectedPhotoUris.size < maxCount) {
                                            item {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .size(58.dp)
                                                        .clip(RoundedCornerShape(11.dp))
                                                        .background(colors.bgFillTertiary)
                                                        .clickable { onAddMorePhotosClick() }
                                                ) {
                                                    HigIcons.Plus(color = colors.sysBlue, modifier = Modifier.size(22.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // SECTION 2: AUDIO & COLLABORATORS
                    item {
                        HigSectionHeader("Audio & Collaborators")
                        HigCard {
                            // Add Music Row
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onOpenMusicPicker)
                                    .padding(horizontal = 16.dp, vertical = 11.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    val cover = selectedMusic?.coverUrl
                                    if (!cover.isNullOrBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        ) {
                                            AsyncImage(
                                                model = cover,
                                                contentDescription = "Track art",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    } else {
                                        HigIconBadge(listOf(Color(0xFFFF5E7E), colors.sysPink)) {
                                            HigIcons.MusicNote(color = Color.White, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = selectedMusic?.title ?: "Add Music",
                                            color = colors.labelPrimary,
                                            fontSize = 16.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = selectedMusic?.let { "${it.artist} · ${it.startSec}s clip" }
                                                ?: "Choose from Music Library",
                                            color = if (selectedMusic != null) colors.sysPink else colors.labelSecondary,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(top = 1.dp)
                                        )
                                    }
                                }
                                if (selectedMusic != null) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(colors.bgFillTertiary)
                                            .clickable(onClick = onClearMusic)
                                    ) {
                                        HigIcons.Close(color = colors.labelSecondary, modifier = Modifier.size(10.dp))
                                    }
                                } else {
                                    HigIcons.ChevronRight(color = colors.labelTertiary, modifier = Modifier.size(16.dp))
                                }
                            }

                            if (postType != PostType.STORY) {
                                HigHairlineDivider(startIndent = 58.dp)

                                // Invite Collaborators Row
                                val collabSummary = when {
                                    invitedCollaborators.isEmpty() -> "Invite"
                                    invitedCollaborators.size == 1 -> {
                                        val first = invitedCollaborators.first()
                                        "@${first.username.ifBlank { first.displayName }}"
                                    }
                                    else -> "${invitedCollaborators.size} invited"
                                }
                                val collabSubtitle = when {
                                    invitedCollaborators.isEmpty() -> "Shares this post on both profiles"
                                    invitedCollaborators.size == 1 -> "Invited ${invitedCollaborators.first().displayName.ifBlank { invitedCollaborators.first().username }}"
                                    else -> "Shared across ${invitedCollaborators.size + 1} profiles"
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(onClick = onOpenCollabPicker)
                                        .padding(horizontal = 16.dp, vertical = 11.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        HigIconBadge(listOf(Color(0xFF409CFF), colors.sysBlue)) {
                                            HigIcons.Users(color = Color.White, modifier = Modifier.size(16.dp))
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(text = "Invite Collaborators", color = colors.labelPrimary, fontSize = 16.sp)
                                            Text(
                                                text = collabSubtitle,
                                                color = colors.labelSecondary,
                                                fontSize = 13.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(top = 1.dp)
                                            )
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = collabSummary,
                                            color = if (invitedCollaborators.isNotEmpty()) colors.sysBlue else colors.labelSecondary,
                                            fontSize = 15.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        HigIcons.ChevronRight(color = colors.labelTertiary, modifier = Modifier.size(16.dp))
                                    }
                                }

                                if (invitedCollaborators.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                                    ) {
                                        invitedCollaborators.forEach { collab ->
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(colors.bgFillTertiary)
                                                    .padding(start = 6.dp, end = 8.dp, top = 4.dp, bottom = 4.dp)
                                            ) {
                                                IosAvatarView(
                                                    name = collab.displayName.ifBlank { collab.username },
                                                    avatarUrl = collab.avatarUrl,
                                                    size = 18.dp
                                                )
                                                Text(
                                                    text = "@${collab.username.ifBlank { collab.displayName }}",
                                                    color = colors.labelPrimary,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .clip(CircleShape)
                                                        .clickable { onRemoveCollaborator(collab.uid) }
                                                ) {
                                                    HigIcons.Close(color = colors.labelSecondary, modifier = Modifier.size(9.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // SECTION 3: TAGS & MENTIONS
                    if (postType != PostType.STORY) {
                        item {
                            val suggestions = remember(postType) {
                                when (postType) {
                                    PostType.FLASH -> listOf("flash", "motion", "cinematic", "reels", "behindthescenes")
                                    PostType.WORK -> listOf("design", "3dart", "illustration", "branding", "conceptart")
                                    else -> listOf("photography", "digitalart", "studio", "color")
                                }
                            }
                            fun submitCustomTag() {
                                if (tagInput.isNotBlank()) {
                                    onAddTag(tagInput)
                                    onTagInputChange("")
                                }
                                focusManager.clearFocus()
                            }
                            fun submitCustomMention() {
                                if (mentionInput.isNotBlank()) {
                                    onAddMention(mentionInput)
                                    onMentionInputChange("")
                                }
                                focusManager.clearFocus()
                            }

                            HigSectionHeader("Tags & Mentions")
                            HigCard {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.padding(16.dp)
                                ) {
                                    // Suggested Quick Tag Pills
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(suggestions) { preset ->
                                            val added = tags.contains(preset)
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(if (added) colors.sysBlueTint else colors.bgFillQuaternary)
                                                    .clickable {
                                                        if (added) onRemoveTag(preset) else onAddTag(preset)
                                                    }
                                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = if (added) "✓ $preset" else "+$preset",
                                                    color = if (added) colors.sysBlue else colors.labelSecondary,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }
                                    }

                                    // Active Removable Tag Chips
                                    if (tags.isEmpty()) {
                                        Text(text = "No tags added yet", color = colors.labelTertiary, fontSize = 12.5.sp)
                                    } else {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            tags.forEach { tag ->
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(colors.sysBlueTint)
                                                        .padding(start = 12.dp, end = 8.dp, top = 5.dp, bottom = 5.dp)
                                                ) {
                                                    Text(
                                                        text = "#$tag",
                                                        color = colors.sysBlue,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier
                                                            .size(16.dp)
                                                            .clip(CircleShape)
                                                            .clickable { onRemoveTag(tag) }
                                                    ) {
                                                        HigIcons.Close(color = colors.sysBlue, modifier = Modifier.size(10.dp))
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Add Custom Tag Input + Circular 3D Plus Button
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        HigCapsuleTextField(
                                            value = tagInput,
                                            onValueChange = onTagInputChange,
                                            placeholder = "Add tag (#cinematic, #motion…)",
                                            onDone = { submitCustomTag() },
                                            modifier = Modifier.weight(1f)
                                        )
                                        Hig3DCapsuleButton(
                                            onClick = { submitCustomTag() },
                                            gradientColors = colors.btnPrimaryColors,
                                            elevation = 4.dp,
                                            shadowColor = colors.btnPrimaryShadow,
                                            contentPadding = PaddingValues(0.dp),
                                            modifier = Modifier.size(38.dp)
                                        ) {
                                            HigIcons.Plus(color = Color.White, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }

                                HigHairlineDivider()

                                // Tag People by @username Row
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    Text(text = "@", color = colors.sysBlue, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                                    Box(modifier = Modifier.weight(1f)) {
                                        if (mentionInput.isEmpty()) {
                                            Text(
                                                text = "Tag people by @username…",
                                                color = colors.labelTertiary,
                                                fontSize = 15.sp
                                            )
                                        }
                                        BasicTextField(
                                            value = mentionInput,
                                            onValueChange = onMentionInputChange,
                                            singleLine = true,
                                            cursorBrush = SolidColor(colors.sysBlue),
                                            textStyle = TextStyle(color = colors.labelPrimary, fontSize = 15.sp),
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                            keyboardActions = KeyboardActions(onDone = { submitCustomMention() }),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    Hig3DCapsuleButton(
                                        onClick = { submitCustomMention() },
                                        gradientColors = colors.btnTintedColors,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp),
                                        modifier = Modifier.height(28.dp)
                                    ) {
                                        Text(text = "Add", color = colors.sysBlue, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }

                                if (mentions.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                                    ) {
                                        mentions.forEach { user ->
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(colors.bgFillTertiary)
                                                    .padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
                                            ) {
                                                Text(text = "@$user", color = colors.labelPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .clip(CircleShape)
                                                        .clickable { onRemoveMention(user) }
                                                ) {
                                                    HigIcons.Close(color = colors.labelSecondary, modifier = Modifier.size(9.dp))
                                                }
                                            }
                                        }
                                    }
                                }

                                if (suggestedCreators.isNotEmpty()) {
                                    LazyRow(
                                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(suggestedCreators, key = { it.uid.ifBlank { it.username } }) { creator ->
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(colors.bgFillQuaternary)
                                                    .clickable {
                                                        onAddMention(creator.username)
                                                        onMentionInputChange("")
                                                        focusManager.clearFocus()
                                                    }
                                                    .padding(start = 6.dp, end = 10.dp, top = 5.dp, bottom = 5.dp)
                                            ) {
                                                IosAvatarView(
                                                    name = creator.displayName.ifBlank { creator.username },
                                                    avatarUrl = creator.avatarUrl,
                                                    size = 18.dp
                                                )
                                                Text("@${creator.username}", fontSize = 12.sp, color = colors.labelPrimary, fontWeight = FontWeight.Medium)
                                                if (creator.verified) {
                                                    VerifiedBadge(size = 12.dp, tone = creator.verifiedTone)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // SECTION 4: LOCATION
                    if (postType == PostType.PHOTO || postType == PostType.FLASH || postType == PostType.WORK) {
                        item {
                            HigSectionHeader("Location")
                            HigCard {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    HigIconBadge(listOf(Color(0xFF5AC8FA), colors.sysBlue)) {
                                        HigIcons.LocationPin(color = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                    Box(modifier = Modifier.weight(1f)) {
                                        if (location.isEmpty()) {
                                            Text(
                                                text = "Add location (e.g., Tokyo, Japan)",
                                                color = colors.labelTertiary,
                                                fontSize = 15.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        BasicTextField(
                                            value = location,
                                            onValueChange = { if (it.length <= 80) onLocationChange(it) },
                                            singleLine = true,
                                            cursorBrush = SolidColor(colors.sysBlue),
                                            textStyle = TextStyle(color = colors.labelPrimary, fontSize = 15.sp),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    if (location.isNotEmpty()) {
                                        Text(
                                            text = "Clear",
                                            color = colors.labelSecondary,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable { onLocationChange("") }
                                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                        )
                                    } else {
                                        Text(
                                            text = "Nearby",
                                            color = colors.sysBlue,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable { showNearbyLocationsSheet = true }
                                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // SECTION 5: AUDIENCE & SHARING
                    item {
                        val options = if (postType == PostType.STORY) {
                            listOf("Public", "Only Friends")
                        } else {
                            listOf("Public", "Followers", "Only Friends")
                        }
                        val selectedAudienceIdx = options.indexOf(audience).coerceAtLeast(0)

                        HigSectionHeader("Audience & Sharing")
                        HigCard {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "Who can view",
                                    color = colors.labelPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(bottom = 10.dp)
                                )
                                HigSegmentedControl(
                                    items = options,
                                    selectedIndex = selectedAudienceIdx,
                                    onSelect = { _, opt ->
                                        SoundManager.playReaction()
                                        onAudienceChange(opt)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { option, isSelected ->
                                    Text(
                                        text = option,
                                        color = if (isSelected) colors.labelPrimary else colors.labelSecondary,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (audience == "Only Friends") {
                                    Text(
                                        text = if (onlyFriendsCount > 0) "$onlyFriendsCount Close Friends in your circle can view this."
                                        else "Add Close Friends in Profile to share privately with your inner circle.",
                                        fontSize = 12.sp,
                                        color = colors.sysBlue,
                                        modifier = Modifier.padding(top = 8.dp)
                                    )
                                } else if (audience == "Followers") {
                                    Text(
                                        text = "Visible only to creators and members who follow you.",
                                        fontSize = 12.sp,
                                        color = colors.labelSecondary,
                                        modifier = Modifier.padding(top = 8.dp)
                                    )
                                }
                            }

                            if (postType != PostType.STORY) {
                                HigHairlineDivider()
                                HigSettingToggleRow(
                                    title = "Hide Like Count",
                                    subtitle = "Only you will see the total likes",
                                    checked = hideLikesCount,
                                    onCheckedChange = onHideLikesCountChange
                                )
                                HigHairlineDivider()
                                HigSettingToggleRow(
                                    title = "Turn Off Comments",
                                    subtitle = "Disable replies and comments on this post",
                                    checked = turnOffComments,
                                    onCheckedChange = onTurnOffCommentsChange
                                )
                                HigHairlineDivider()
                                HigSettingToggleRow(
                                    title = "Allow Remixing",
                                    subtitle = "Creators can remix this post",
                                    checked = allowRemix,
                                    onCheckedChange = onAllowRemixChange
                                )
                                if (allowRemix && postType == PostType.FLASH) {
                                    HigHairlineDivider()
                                    HigSettingToggleRow(
                                        title = "Allow Duet & Visual Remix",
                                        subtitle = "Side-by-Side, Top/Bottom, PiP & After Original",
                                        checked = allowVisualRemix,
                                        onCheckedChange = onAllowVisualRemixChange
                                    )
                                    HigHairlineDivider()
                                    HigSettingToggleRow(
                                        title = "Allow Stitch (1s–5s)",
                                        subtitle = "Others can clip a short hook before their reply",
                                        checked = allowStitchRemix,
                                        onCheckedChange = onAllowStitchRemixChange
                                    )
                                    HigHairlineDivider()
                                    HigSettingToggleRow(
                                        title = "Allow Audio Reuse",
                                        subtitle = "Creators can record new videos with this sound",
                                        checked = allowAudioRemix,
                                        onCheckedChange = onAllowAudioRemixChange
                                    )
                                }
                            }

                            if (postType == PostType.WORK || postType == PostType.PHOTO) {
                                HigHairlineDivider()
                                HigSettingToggleRow(
                                    title = "Allow Free Download",
                                    subtitle = if (postType == PostType.WORK) "Enable community asset downloads" else "Allow saving full-res image",
                                    checked = allowDownload,
                                    onCheckedChange = onAllowDownloadChange
                                )
                                HigHairlineDivider()
                                HigSettingToggleRow(
                                    title = "High Quality Upload",
                                    subtitle = "Upload crisp 2048px resolution",
                                    checked = highQuality,
                                    onCheckedChange = onHighQualityChange
                                )
                            }

                            if (postType == PostType.FLASH) {
                                HigHairlineDivider()
                                if (usedTemplateAttribution != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp)
                                    ) {
                                        HigIconBadge(listOf(Color(0xFF0066C0), Color(0xFF00D2FF))) {
                                            Icon(Lucide.Layers, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Template · ${usedTemplateAttribution.templateTitle}",
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = colors.labelPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val creatorSuffix = usedTemplateAttribution.creatorUsername
                                                .takeIf { it.isNotBlank() }
                                                ?.let { "by @$it · Auto-attributed" }
                                                ?: "Original template credit attached"
                                            Text(
                                                text = creatorSuffix,
                                                fontSize = 12.5.sp,
                                                color = colors.sysBlue,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                } else {
                                    HigSettingToggleRow(
                                        title = "Also Share as Template",
                                        subtitle = "Let creators reuse your cuts, filters, titles & audio",
                                        checked = shareAsTemplate,
                                        onCheckedChange = onShareAsTemplateChange
                                    )
                                    HigHairlineDivider()
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(onClick = onOpenTemplateSteps)
                                            .padding(horizontal = 16.dp, vertical = 12.dp)
                                    ) {
                                        HigIconBadge(listOf(Color(0xFF0066C0), Color(0xFF00D2FF))) {
                                            Icon(Lucide.Layers, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Share as Template Steps (1 → 2 → 3)",
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = colors.labelPrimary
                                            )
                                            Text(
                                                text = templateSummaryText,
                                                fontSize = 12.5.sp,
                                                color = colors.sysBlue,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Icon(
                                            imageVector = Lucide.ChevronRight,
                                            contentDescription = "Configure template steps",
                                            tint = colors.labelTertiary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            if (postType == PostType.STORY) {
                                HigHairlineDivider()
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    HigIconBadge(listOf(colors.sysOrange, Color(0xFFFF6B00))) {
                                        Icon(Lucide.Clock, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                    Column {
                                        Text("24h Fleeting Moment", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = colors.labelPrimary)
                                        Text("Disappears from profile after 24 hours.", fontSize = 12.5.sp, color = colors.labelSecondary)
                                    }
                                }
                            }
                        }
                    }
                }

                // Sticky Translucent HIG Bottom Bar
                HigBottomActionBar(
                    primaryLabel = mainActionText,
                    isVideo = postType == PostType.FLASH,
                    isPublishing = isPublishing,
                    uploadProgress = uploadProgress,
                    onDraft = onSaveDraft,
                    onPrimaryClick = onPublish
                )
            }
        }

        if (showNearbyLocationsSheet) {
            val locationSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showNearbyLocationsSheet = false },
                sheetState = locationSheetState,
                containerColor = colors.bgGrouped,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                dragHandle = {
                    Box(
                        modifier = Modifier
                            .padding(top = 12.dp, bottom = 6.dp)
                            .size(width = 36.dp, height = 4.dp)
                            .clip(CircleShape)
                            .background(colors.labelTertiary)
                    )
                }
            ) {
                val suggestedLocations = remember {
                    listOf(
                        "Tokyo, Japan",
                        "Cupertino, California",
                        "Mumbai, India",
                        "Kyoto, Japan",
                        "London, United Kingdom"
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 24.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Text(text = "Suggested Locations", color = colors.labelPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Cancel",
                            color = colors.sysBlue,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { showNearbyLocationsSheet = false }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                    HigCard {
                        suggestedLocations.forEachIndexed { idx, loc ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onLocationChange(loc)
                                        showNearbyLocationsSheet = false
                                    }
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                            ) {
                                Text(loc, color = colors.labelPrimary, fontSize = 15.sp)
                                HigIcons.LocationPin(color = colors.sysBlue, modifier = Modifier.size(16.dp))
                            }
                            if (idx < suggestedLocations.lastIndex) HigHairlineDivider()
                        }
                    }
                }
            }
        }
    }
}

/**
 * Interactive Flash Video Cover Frame Scrubber & Custom Cover Image Picker Sheet
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FlashCoverPickerBottomSheet(
    videoUri: Uri,
    trimStartMs: Long,
    trimEndMs: Long,
    initialFrameMs: Long,
    initialCustomCoverUri: Uri?,
    onApply: (Uri?, Long, Bitmap?) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalOscellionColors.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val safeStart = trimStartMs.coerceAtLeast(0L)
    val safeEnd = trimEndMs.coerceAtLeast(safeStart + 1000L)

    var selectedCustomUri by remember { mutableStateOf(initialCustomCoverUri) }
    var currentFrameMs by remember { mutableStateOf(initialFrameMs.coerceIn(safeStart, safeEnd)) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var stripFrames by remember { mutableStateOf<List<Pair<Long, Bitmap>>>(emptyList()) }

    val customCoverLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { picked ->
        if (picked != null) {
            selectedCustomUri = picked
        }
    }

    LaunchedEffect(videoUri, safeStart, safeEnd) {
        withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, videoUri)
                val count = 6
                val step = ((safeEnd - safeStart).coerceAtLeast(500L)) / (count - 1).coerceAtLeast(1)
                val thumbs = mutableListOf<Pair<Long, Bitmap>>()
                for (i in 0 until count) {
                    val t = (safeStart + step * i).coerceIn(safeStart, safeEnd)
                    val bmp = retriever.getFrameAtTime(t * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    if (bmp != null) thumbs.add(t to bmp)
                }
                stripFrames = thumbs
            } catch (_: Exception) {
            } finally {
                try { retriever.release() } catch (_: Exception) {}
            }
        }
    }

    LaunchedEffect(videoUri, currentFrameMs, selectedCustomUri) {
        if (selectedCustomUri == null) {
            previewBitmap = withContext(Dispatchers.IO) {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, videoUri)
                    retriever.getFrameAtTime(currentFrameMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST)
                } catch (_: Exception) {
                    null
                } finally {
                    try { retriever.release() } catch (_: Exception) {}
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.cardSurface,
        contentColor = colors.textMain,
        shape = RoundedCornerShape(topStart = colors.sheetCornerRadius, topEnd = colors.sheetCornerRadius)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Flash Cover",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textMain,
                    fontFamily = InterFontFamily
                )
                if (selectedCustomUri != null) {
                    TextButton(onClick = { selectedCustomUri = null }) {
                        Text("Use Video Frame", color = colors.primary, fontSize = 12.5.sp)
                    }
                }
            }

            Box(
                modifier = Modifier
                    .width(150.dp)
                    .aspectRatio(9f / 16f)
                    .clip(RoundedCornerShape(colors.cardCornerRadius))
                    .background(colors.cardSurfaceElevated)
                    .border(0.5.dp, colors.cardBorderSubtle, RoundedCornerShape(colors.cardCornerRadius)),
                contentAlignment = Alignment.Center
            ) {
                if (selectedCustomUri != null) {
                    AsyncImage(
                        model = selectedCustomUri,
                        contentDescription = "Custom Flash Cover",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (previewBitmap != null) {
                    Image(
                        bitmap = previewBitmap!!.asImageBitmap(),
                        contentDescription = "Selected Video Frame",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    CircularProgressIndicator(color = colors.primary, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                }
            }

            if (stripFrames.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(stripFrames) { (timeMs, bmp) ->
                        val isChosen = selectedCustomUri == null && kotlin.math.abs(currentFrameMs - timeMs) < 350L
                        Box(
                            modifier = Modifier
                                .size(width = 48.dp, height = 72.dp)
                                .clip(RoundedCornerShape(colors.chipCornerRadius))
                                .border(
                                    width = if (isChosen) 2.dp else 0.5.dp,
                                    color = if (isChosen) colors.primary else colors.cardBorderSubtle,
                                    shape = RoundedCornerShape(colors.chipCornerRadius)
                                )
                                .clickable {
                                    selectedCustomUri = null
                                    currentFrameMs = timeMs
                                }
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }

            Slider(
                value = currentFrameMs.toFloat(),
                onValueChange = {
                    selectedCustomUri = null
                    currentFrameMs = it.toLong().coerceIn(safeStart, safeEnd)
                },
                valueRange = safeStart.toFloat()..safeEnd.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = colors.primary,
                    activeTrackColor = colors.primary,
                    inactiveTrackColor = colors.inputBg
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        customCoverLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = RoundedCornerShape(colors.buttonCornerRadius),
                    border = BorderStroke(0.5.dp, colors.cardBorderSubtle),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = colors.inputBg,
                        contentColor = colors.textMain
                    )
                ) {
                    Icon(Lucide.ImagePlus, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Upload Photo", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }

                Button(
                    onClick = {
                        val finalBmp = if (selectedCustomUri == null) previewBitmap else null
                        onApply(selectedCustomUri, currentFrameMs, finalBmp)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = RoundedCornerShape(colors.buttonCornerRadius),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary)
                ) {
                    Text("Apply Cover", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = colors.onPrimary)
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}
