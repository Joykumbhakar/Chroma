package com.chroma.studio.ui.components

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import coil.request.CachePolicy
import coil.size.Scale
import coil.size.Size
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import com.chroma.studio.chat.media.GalleryMediaItem
import com.chroma.studio.chat.media.MediaStoreHelper
import com.chroma.studio.chat.sound.SoundManager
import com.chroma.studio.ui.screens.OscellionPrimaryGradientButton
import com.chroma.studio.ui.screens.OscellionSecondaryPillButton
import com.chroma.studio.ui.theme.LocalOscellionColors
import com.chroma.studio.ui.theme.ChromaIcons
import com.composables.icons.lucide.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Filter for media types in Oscellion Gallery
 */
enum class GalleryMediaTypeFilter(val label: String) {
    ALL("All"),
    PHOTOS("Photos"),
    VIDEOS("Videos")
}

/**
 * Sort options for media items
 */
enum class GallerySortOrder(val label: String) {
    NEWEST("Newest"),
    OLDEST("Oldest"),
    DURATION("Duration"),
    NAME("Name")
}

/**
 * Presentation mode for Oscellion Gallery
 */
enum class GalleryLayoutMode {
    FULL_SCREEN,
    BOTTOM_SHEET
}

/**
 * View modes matching Samsung Native One UI Gallery:
 * - PICTURES: Chronological timeline view with date headers and group selection
 * - ALBUMS: 2-column squircle cards grid of media buckets/folders
 */
enum class GalleryViewMode(val label: String) {
    PICTURES("Pictures"),
    ALBUMS("Albums")
}

/**
 * Date-grouped timeline chunk for Samsung One UI chronological gallery
 */
data class GalleryDateGroup(
    val title: String,
    val dateKey: String,
    val items: List<GalleryMediaItem>
)

/**
 * Album card information for Samsung One UI Albums view
 */
data class GalleryAlbumInfo(
    val name: String,
    val count: Int,
    val coverUri: Uri?,
    val isVideoOnly: Boolean = false,
    val previewUris: List<Uri> = emptyList()
)

/**
 * Groups media items chronologically by date:
 * - "Today"
 * - "Yesterday"
 * - "EEE, MMM d" (for this year, e.g. "Wed, Oct 28")
 * - "MMM d, yyyy" (for earlier years)
 */
fun groupMediaByDate(items: List<GalleryMediaItem>): List<GalleryDateGroup> {
    if (items.isEmpty()) return emptyList()
    val calNow = Calendar.getInstance()
    val nowYear = calNow.get(Calendar.YEAR)
    val nowDayOfYear = calNow.get(Calendar.DAY_OF_YEAR)

    val itemCal = Calendar.getInstance()
    val dayFormat = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
    val yearFormat = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
    val keyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    val grouped = linkedMapOf<String, Pair<String, MutableList<GalleryMediaItem>>>()

    for (item in items) {
        val millis = if (item.dateAdded < 100000000000L) item.dateAdded * 1000L else item.dateAdded
        itemCal.timeInMillis = millis
        val itemYear = itemCal.get(Calendar.YEAR)
        val itemDayOfYear = itemCal.get(Calendar.DAY_OF_YEAR)

        val key = keyFormat.format(itemCal.time)
        val title = when {
            itemYear == nowYear && itemDayOfYear == nowDayOfYear -> "Today"
            itemYear == nowYear && itemDayOfYear == nowDayOfYear - 1 -> "Yesterday"
            itemYear == nowYear -> dayFormat.format(itemCal.time)
            else -> yearFormat.format(itemCal.time)
        }

        val entry = grouped.getOrPut(key) { Pair(title, mutableListOf()) }
        entry.second.add(item)
    }

    return grouped.map { (key, pair) ->
        GalleryDateGroup(
            title = pair.first,
            dateKey = key,
            items = pair.second
        )
    }
}

/**
 * Unified, Fixed Oscellion Gallery Layout powered by Samsung One UI 7.0:
 * - Pictures vs Albums segmented view modes with 2-column squircle album covers.
 * - Chronological date timeline grouping with sticky headers and 1-tap "Select day" group toggles.
 * - Dynamic pinch-to-zoom grid density scaling (2, 3, 4, 5 columns) with instant haptic ticks.
 * - Drag-to-select with smooth auto-scroll and 120Hz performance.
 * - One UI 7 Floating Now Bar selection dock with mini thumbnail strip and Brand Blue (#0A84FF) Confirm button.
 * - Full Lightbox viewer with slide-up Samsung Details (ⓘ) sheet showing EXIF/resolution/storage path.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OscellionGalleryLayout(
    layoutMode: GalleryLayoutMode = GalleryLayoutMode.FULL_SCREEN,
    title: String = "Gallery",
    badgeText: String = "Oscellion",
    initialSelectedUris: List<Uri> = emptyList(),
    maxSelection: Int = 10,
    allowedMediaFilter: GalleryMediaTypeFilter = GalleryMediaTypeFilter.ALL,
    lockMediaFilter: Boolean = false,
    submitLabel: String? = null,
    showCameraTile: Boolean = true,
    showCaptionInput: Boolean = false,
    showViewOnceToggle: Boolean = false,
    isViewOnce: Boolean = false,
    onToggleViewOnce: (() -> Unit)? = null,
    singleTapImmediate: Boolean = (maxSelection == 1 && !showCaptionInput),
    showAlbumsTab: Boolean = true,
    showHeader: Boolean = true,
    externalSelectedUris: List<Uri>? = null,
    onMediaItemClickOverride: ((GalleryMediaItem) -> Unit)? = null,
    onSystemPickerUriOverride: ((Uri) -> Unit)? = null,
    topSlotBar: (@Composable () -> Unit)? = null,
    customBottomBar: (@Composable () -> Unit)? = null,
    onSelectionChanged: ((List<Uri>) -> Unit)? = null,
    onVideoSelected: ((Uri) -> Unit)? = null,
    onPhotosSelected: ((List<Uri>) -> Unit)? = null,
    onSendMediaWithCaption: ((List<Uri>, String?) -> Unit)? = null,
    onEditMediaWithCaption: ((List<Uri>, Int, String?) -> Unit)? = null,
    onLaunchCamera: (() -> Unit)? = null,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalOscellionColors.current

    // Permission state
    var hasPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED
            } else {
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasPermission = results.values.any { it }
    }

    // Multi-selection state
    val selectedUris = remember { mutableStateListOf<Uri>().apply { addAll(initialSelectedUris) } }
    val activeSelectedUris: List<Uri> = externalSelectedUris ?: selectedUris
    LaunchedEffect(maxSelection) {
        if (selectedUris.size > maxSelection) {
            val trimmed = selectedUris.take(maxSelection.coerceAtLeast(1))
            selectedUris.clear()
            selectedUris.addAll(trimmed)
            onSelectionChanged?.invoke(selectedUris.toList())
        }
    }
    var captionText by remember { mutableStateOf("") }

    // Direct native System PhotoPicker fallback (zero permission barrier)
    val singleSystemPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            SoundManager.playTap(context)
            onSystemPickerUriOverride?.let { overrideHandler ->
                overrideHandler(uri)
                return@rememberLauncherForActivityResult
            }
            val mime = context.contentResolver.getType(uri) ?: ""
            if (onVideoSelected != null && mime.startsWith("video/")) {
                onVideoSelected(uri)
                return@rememberLauncherForActivityResult
            }
            selectedUris.clear()
            selectedUris.add(uri)
            onSelectionChanged?.invoke(listOf(uri))
            if (onSendMediaWithCaption != null) {
                onSendMediaWithCaption(listOf(uri), null)
                onClose()
            } else {
                onPhotosSelected?.invoke(listOf(uri))
            }
        }
    }

    val systemPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxSelection.coerceAtLeast(2))
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            SoundManager.playTap(context)
            if (maxSelection == 1 && onVideoSelected != null && uris.size == 1) {
                val mime = context.contentResolver.getType(uris.first()) ?: ""
                if (mime.startsWith("video/")) {
                    onVideoSelected(uris.first())
                    return@rememberLauncherForActivityResult
                }
            }
            selectedUris.clear()
            selectedUris.addAll(uris.take(maxSelection))
            onSelectionChanged?.invoke(selectedUris.toList())
            if (onSendMediaWithCaption != null) {
                onSendMediaWithCaption(uris.take(maxSelection), null)
                onClose()
            } else {
                onPhotosSelected?.invoke(uris.take(maxSelection))
            }
        }
    }

    // Camera launcher fallback if onLaunchCamera not provided
    val cameraCaptureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            SoundManager.playReaction()
        }
    }

    // Media states
    var allMedia by remember { mutableStateOf<List<GalleryMediaItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }

    // Samsung One UI View Mode state (Pictures vs Albums)
    var viewMode by remember { mutableStateOf(GalleryViewMode.PICTURES) }

    // Controls state
    var mediaTypeFilter by remember { mutableStateOf(allowedMediaFilter) }
    var selectedAlbum by remember { mutableStateOf("All") }
    var selectedCategory by remember { mutableStateOf("All") }
    LaunchedEffect(allowedMediaFilter) {
        mediaTypeFilter = allowedMediaFilter
        selectedCategory = when (allowedMediaFilter) {
            GalleryMediaTypeFilter.PHOTOS -> "Photos"
            GalleryMediaTypeFilter.VIDEOS -> "Videos"
            GalleryMediaTypeFilter.ALL -> "All"
        }
    }
    var sortOrder by remember { mutableStateOf(GallerySortOrder.NEWEST) }
    var gridColumns by remember { mutableIntStateOf(3) } // Supports 2, 3, 4, 5 columns
    var isSearchVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    // Modern Lightbox multi-item swipe & zoom state
    var lightboxInitialIndex by remember { mutableIntStateOf(0) }
    var showLightbox by remember { mutableStateOf(false) }
    var lightboxMediaList by remember { mutableStateOf<List<GalleryMediaItem>>(emptyList()) }

    // Load media from MediaStore
    LaunchedEffect(hasPermission) {
        if (hasPermission) {
            isLoading = true
            allMedia = withContext(Dispatchers.IO) {
                MediaStoreHelper.loadDeviceMedia(context, maxCount = 5000)
            }
            isLoading = false
        }
    }

    // Samsung One UI Albums List with cover photos and counts
    val albumsList: List<GalleryAlbumInfo> = remember(allMedia) {
        val map = linkedMapOf<String, MutableList<GalleryMediaItem>>()
        allMedia.forEach { item ->
            val bucket = item.bucketName.ifBlank { "Other" }
            map.getOrPut(bucket) { mutableListOf() }.add(item)
        }
        map.map { (name, items) ->
            GalleryAlbumInfo(
                name = name,
                count = items.size,
                coverUri = items.firstOrNull()?.uri,
                isVideoOnly = items.all { it.isVideo },
                previewUris = items.take(4).map { it.uri }
            )
        }.sortedByDescending { it.count }
    }

    // Distinct albums list with counts for dropdown
    val albumsWithCounts = remember(allMedia) {
        val counts = mutableMapOf<String, Int>()
        counts["All"] = allMedia.size
        allMedia.forEach { item ->
            val bucket = item.bucketName.ifBlank { "Other" }
            counts[bucket] = (counts[bucket] ?: 0) + 1
        }
        counts.toList().sortedByDescending { if (it.first == "All") Int.MAX_VALUE else it.second }
    }

    // Filtered & sorted media list
    val filteredMedia = remember(allMedia, mediaTypeFilter, selectedAlbum, sortOrder, searchQuery) {
        var list = allMedia

        // 1. Media Type Filter
        list = when (mediaTypeFilter) {
            GalleryMediaTypeFilter.ALL -> list
            GalleryMediaTypeFilter.PHOTOS -> list.filter { !it.isVideo }
            GalleryMediaTypeFilter.VIDEOS -> list.filter { it.isVideo }
        }

        // 2. Album Filter
        if (selectedAlbum != "All") {
            list = list.filter { it.bucketName.equals(selectedAlbum, ignoreCase = true) }
        }

        // 3. Search Query Filter
        if (searchQuery.isNotBlank()) {
            val q = searchQuery.trim().lowercase()
            list = list.filter {
                it.name.lowercase().contains(q) || it.bucketName.lowercase().contains(q)
            }
        }

        // 4. Sort Order
        when (sortOrder) {
            GallerySortOrder.NEWEST -> list.sortedByDescending { it.dateAdded }
            GallerySortOrder.OLDEST -> list.sortedBy { it.dateAdded }
            GallerySortOrder.DURATION -> list.sortedByDescending { it.durationMs }
            GallerySortOrder.NAME -> list.sortedBy { it.name.lowercase() }
        }
    }

    // Chronologically grouped media list for Samsung One UI timeline
    val dateGroups = remember(filteredMedia) {
        groupMediaByDate(filteredMedia)
    }

    fun handleCategorySelect(cat: String) {
        selectedCategory = cat
        when (cat) {
            "All" -> {
                selectedAlbum = "All"
                mediaTypeFilter = GalleryMediaTypeFilter.ALL
            }
            "Camera" -> {
                val cameraAlbum = albumsWithCounts.firstOrNull {
                    it.first.contains("Camera", ignoreCase = true) || it.first.contains("DCIM", ignoreCase = true)
                }?.first ?: "Camera"
                selectedAlbum = cameraAlbum
                mediaTypeFilter = GalleryMediaTypeFilter.ALL
            }
            "Screenshots" -> {
                val ssAlbum = albumsWithCounts.firstOrNull {
                    it.first.contains("Screenshot", ignoreCase = true)
                }?.first ?: "Screenshots"
                selectedAlbum = ssAlbum
                mediaTypeFilter = GalleryMediaTypeFilter.ALL
            }
            "Videos" -> {
                selectedAlbum = "All"
                mediaTypeFilter = GalleryMediaTypeFilter.VIDEOS
            }
            "Photos" -> {
                selectedAlbum = "All"
                mediaTypeFilter = GalleryMediaTypeFilter.PHOTOS
            }
            "Downloads" -> {
                val dlAlbum = albumsWithCounts.firstOrNull {
                    it.first.contains("Download", ignoreCase = true)
                }?.first ?: "Download"
                selectedAlbum = dlAlbum
                mediaTypeFilter = GalleryMediaTypeFilter.ALL
            }
        }
    }

    fun handleOpenSystemPicker() {
        val visualType = when (if (lockMediaFilter) allowedMediaFilter else mediaTypeFilter) {
            GalleryMediaTypeFilter.PHOTOS -> ActivityResultContracts.PickVisualMedia.ImageOnly
            GalleryMediaTypeFilter.VIDEOS -> ActivityResultContracts.PickVisualMedia.VideoOnly
            GalleryMediaTypeFilter.ALL -> ActivityResultContracts.PickVisualMedia.ImageAndVideo
        }
        val req = PickVisualMediaRequest(visualType)
        if (maxSelection == 1) {
            singleSystemPickerLauncher.launch(req)
        } else {
            systemPickerLauncher.launch(req)
        }
    }

    fun handleMediaClick(item: GalleryMediaItem) {
        SoundManager.playPop()
        onMediaItemClickOverride?.let { overrideHandler ->
            overrideHandler(item)
            return
        }
        if (singleTapImmediate) {
            if (item.isVideo && onVideoSelected != null) {
                onVideoSelected(item.uri)
            } else if (onSendMediaWithCaption != null) {
                onSendMediaWithCaption(listOf(item.uri), captionText.ifBlank { null })
                onClose()
            } else {
                selectedUris.clear()
                selectedUris.add(item.uri)
                onSelectionChanged?.invoke(listOf(item.uri))
                onPhotosSelected?.invoke(listOf(item.uri))
            }
            return
        }
        if (maxSelection == 1 && item.isVideo && onVideoSelected != null && selectedUris.isEmpty()) {
            onVideoSelected(item.uri)
        } else {
            if (selectedUris.contains(item.uri)) {
                selectedUris.remove(item.uri)
            } else if (selectedUris.size < maxSelection) {
                selectedUris.add(item.uri)
            }
            onSelectionChanged?.invoke(selectedUris.toList())
        }
    }

    fun handleSelectAll() {
        SoundManager.playTap(context)
        val remaining = maxSelection - selectedUris.size
        if (remaining > 0) {
            val toAdd = filteredMedia
                .map { it.uri }
                .filter { !selectedUris.contains(it) }
                .take(remaining)
            selectedUris.addAll(toAdd)
            onSelectionChanged?.invoke(selectedUris.toList())
        }
    }

    // Layout Wrapper: Modal sheet or Fullscreen
    if (layoutMode == GalleryLayoutMode.BOTTOM_SHEET) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onClose() },
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.92f)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .background(colors.bg)
                    .border(0.5.dp, colors.glassBorder, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .navigationBarsPadding()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {}
            ) {
                // Drag handle pill
                Box(
                    modifier = Modifier
                        .padding(top = 10.dp, bottom = 6.dp)
                        .size(width = 38.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(colors.textMuted.copy(alpha = 0.35f))
                        .align(Alignment.CenterHorizontally)
                )

                // Header & Controls
                GalleryTopBar(
                    title = title,
                    badgeText = if (activeSelectedUris.isNotEmpty()) "${activeSelectedUris.size}/$maxSelection" else "${filteredMedia.size}",
                    isBottomSheet = true,
                    isSearchVisible = isSearchVisible,
                    onToggleSearch = { isSearchVisible = !isSearchVisible },
                    onOpenSystemPicker = { handleOpenSystemPicker() },
                    onClose = onClose
                )

                // Samsung One UI Segmented Tabs: Pictures vs Albums
                if (showAlbumsTab) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        GallerySegmentedTabs(
                            selectedMode = viewMode,
                            onModeChange = {
                                SoundManager.playTap(context)
                                viewMode = it
                            }
                        )
                    }
                }

                // Active Album Filter pill if user drilled down into a specific album
                if (viewMode == GalleryViewMode.PICTURES && selectedAlbum != "All") {
                    GalleryActiveAlbumChip(
                        albumName = selectedAlbum,
                        onClear = {
                            SoundManager.playTap(context)
                            selectedAlbum = "All"
                        }
                    )
                }

                if (topSlotBar != null) {
                    topSlotBar()
                }

                if (viewMode == GalleryViewMode.ALBUMS) {
                    GalleryAlbumsGrid(
                        albums = albumsList,
                        onSelectAlbum = { albumName ->
                            selectedAlbum = albumName
                            viewMode = GalleryViewMode.PICTURES
                        }
                    )
                } else {
                    GalleryMainBody(
                        hasPermission = hasPermission,
                        isLoading = isLoading,
                        mediaItems = filteredMedia,
                        dateGroups = dateGroups,
                        selectedUris = activeSelectedUris,
                        maxSelection = maxSelection,
                        gridColumns = gridColumns,
                        selectedAlbum = selectedAlbum,
                        selectedCategory = selectedCategory,
                        onCategorySelected = { handleCategorySelect(it) },
                        albumsWithCounts = albumsWithCounts,
                        mediaTypeFilter = mediaTypeFilter,
                        lockMediaFilter = lockMediaFilter,
                        submitLabel = submitLabel,
                        sortOrder = sortOrder,
                        isSearchVisible = isSearchVisible,
                        searchQuery = searchQuery,
                        showCameraTile = showCameraTile && selectedAlbum == "All" && searchQuery.isBlank(),
                        showCaptionInput = showCaptionInput,
                        showViewOnceToggle = showViewOnceToggle,
                        isViewOnce = isViewOnce,
                        onToggleViewOnce = onToggleViewOnce,
                        captionText = captionText,
                        dragSelectEnabled = (onMediaItemClickOverride == null),
                        customBottomBar = customBottomBar,
                        onCaptionChange = { captionText = it },
                        onAlbumChange = { selectedAlbum = it },
                        onTypeFilterChange = { if (!lockMediaFilter) mediaTypeFilter = it },
                        onSortOrderChange = { sortOrder = it },
                        onToggleColumns = {
                            gridColumns = when (gridColumns) {
                                2 -> 3
                                3 -> 4
                                4 -> 5
                                else -> 2
                            }
                        },
                        onSetColumns = { gridColumns = it.coerceIn(2, 5) },
                        onSearchQueryChange = { searchQuery = it },
                        onToggleSearch = null,
                        onLaunchCamera = {
                            SoundManager.playTap(context)
                            if (onLaunchCamera != null) {
                                onLaunchCamera()
                            } else {
                                val (_, uri) = MediaStoreHelper.createTempImageUri(context)
                                cameraCaptureLauncher.launch(uri)
                            }
                        },
                        onUpdateSelectedUris = { newUris: List<Uri> ->
                            selectedUris.clear()
                            selectedUris.addAll(newUris)
                            onSelectionChanged?.invoke(selectedUris.toList())
                        },
                        onMediaClick = { item -> handleMediaClick(item) },
                        onMediaLongClick = { item ->
                            SoundManager.playPop()
                            if (!selectedUris.contains(item.uri) && selectedUris.size < maxSelection) {
                                selectedUris.add(item.uri)
                                onSelectionChanged?.invoke(selectedUris.toList())
                            }
                        },
                        onQuickPreview = { item ->
                            SoundManager.playReaction()
                            val idx = filteredMedia.indexOf(item).coerceAtLeast(0)
                            lightboxInitialIndex = idx
                            lightboxMediaList = filteredMedia
                            showLightbox = true
                        },
                        onSelectAll = { handleSelectAll() },
                        onClearSelection = {
                            SoundManager.playTap(context)
                            selectedUris.clear()
                            onSelectionChanged?.invoke(emptyList())
                        },
                        onRemoveUri = { uri ->
                            SoundManager.playTap(context)
                            selectedUris.remove(uri)
                            onSelectionChanged?.invoke(selectedUris.toList())
                        },
                        onSubmitSelection = {
                            SoundManager.playSend(context)
                            if (onSendMediaWithCaption != null) {
                                onSendMediaWithCaption(selectedUris.toList(), captionText.ifBlank { null })
                                onClose()
                            } else {
                                onPhotosSelected?.invoke(selectedUris.toList())
                            }
                        },
                        onRequestPermission = {
                            val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
                            } else {
                                arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
                            }
                            permissionLauncher.launch(perms)
                        },
                        onOpenSystemPicker = { handleOpenSystemPicker() }
                    )
                }
            }
        }
    } else {
        // Full screen presentation
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.bg)
        ) {
            if (showHeader) {
                // Fullscreen Screen Header with Reachability & Clean Flat Icons
                ChromaScreenHeader(
                    title = title,
                    badgeText = if (selectedUris.isNotEmpty()) "${selectedUris.size}/$maxSelection" else badgeText.ifBlank { null },
                    showBackButton = true,
                    circularBackButton = false,
                    onBack = onClose,
                    actions = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            // System Picker Icon Button
                            IconButton(
                                onClick = {
                                    SoundManager.playTap(context)
                                    handleOpenSystemPicker()
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Lucide.FolderOpen,
                                    contentDescription = "System",
                                    tint = colors.textMain,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            // Search Icon Button
                            IconButton(
                                onClick = {
                                    SoundManager.playTap(context)
                                    isSearchVisible = !isSearchVisible
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Lucide.Search,
                                    contentDescription = "Search",
                                    tint = if (isSearchVisible) Color(0xFF0381FE) else colors.textMain,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                )
            }

            // Samsung One UI Segmented Switcher (Pictures vs Albums)
            if (showAlbumsTab && showHeader) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GallerySegmentedTabs(
                        selectedMode = viewMode,
                        onModeChange = {
                            SoundManager.playTap(context)
                            viewMode = it
                        }
                    )
                }
            }

            // Active Album Filter chip
            if (viewMode == GalleryViewMode.PICTURES && selectedAlbum != "All") {
                GalleryActiveAlbumChip(
                    albumName = selectedAlbum,
                    onClear = {
                        SoundManager.playTap(context)
                        selectedAlbum = "All"
                    }
                )
            }

            if (topSlotBar != null) {
                topSlotBar()
            }

            if (viewMode == GalleryViewMode.ALBUMS) {
                GalleryAlbumsGrid(
                    albums = albumsList,
                    onSelectAlbum = { albumName ->
                        selectedAlbum = albumName
                        viewMode = GalleryViewMode.PICTURES
                    }
                )
            } else {
                GalleryMainBody(
                    hasPermission = hasPermission,
                    isLoading = isLoading,
                    mediaItems = filteredMedia,
                    dateGroups = dateGroups,
                    selectedUris = activeSelectedUris,
                    maxSelection = maxSelection,
                    gridColumns = gridColumns,
                    selectedAlbum = selectedAlbum,
                    selectedCategory = selectedCategory,
                    onCategorySelected = { handleCategorySelect(it) },
                    albumsWithCounts = albumsWithCounts,
                    mediaTypeFilter = mediaTypeFilter,
                    lockMediaFilter = lockMediaFilter,
                    submitLabel = submitLabel,
                    sortOrder = sortOrder,
                    isSearchVisible = isSearchVisible,
                    searchQuery = searchQuery,
                    showCameraTile = showCameraTile && selectedAlbum == "All" && searchQuery.isBlank(),
                    showCaptionInput = showCaptionInput,
                    showViewOnceToggle = showViewOnceToggle,
                    isViewOnce = isViewOnce,
                    onToggleViewOnce = onToggleViewOnce,
                    captionText = captionText,
                    dragSelectEnabled = (onMediaItemClickOverride == null),
                    customBottomBar = customBottomBar,
                    onCaptionChange = { captionText = it },
                    onAlbumChange = { selectedAlbum = it },
                    onTypeFilterChange = { if (!lockMediaFilter) mediaTypeFilter = it },
                    onSortOrderChange = { sortOrder = it },
                    onToggleColumns = {
                        gridColumns = when (gridColumns) {
                            2 -> 3
                            3 -> 4
                            4 -> 5
                            else -> 2
                        }
                    },
                    onSetColumns = { gridColumns = it.coerceIn(2, 5) },
                    onSearchQueryChange = { searchQuery = it },
                    onToggleSearch = if (!showHeader) { { isSearchVisible = !isSearchVisible } } else null,
                    onLaunchCamera = {
                        SoundManager.playTap(context)
                        if (onLaunchCamera != null) {
                            onLaunchCamera()
                        } else {
                            val (_, uri) = MediaStoreHelper.createTempImageUri(context)
                            cameraCaptureLauncher.launch(uri)
                        }
                    },
                    onUpdateSelectedUris = { newUris: List<Uri> ->
                        selectedUris.clear()
                        selectedUris.addAll(newUris)
                        onSelectionChanged?.invoke(selectedUris.toList())
                    },
                    onMediaClick = { item -> handleMediaClick(item) },
                    onMediaLongClick = { item ->
                        SoundManager.playPop()
                        if (!selectedUris.contains(item.uri) && selectedUris.size < maxSelection) {
                            selectedUris.add(item.uri)
                            onSelectionChanged?.invoke(selectedUris.toList())
                        }
                    },
                    onQuickPreview = { item ->
                        SoundManager.playReaction()
                        val idx = filteredMedia.indexOf(item).coerceAtLeast(0)
                        lightboxInitialIndex = idx
                        lightboxMediaList = filteredMedia
                        showLightbox = true
                    },
                    onSelectAll = { handleSelectAll() },
                    onClearSelection = {
                        SoundManager.playTap(context)
                        selectedUris.clear()
                        onSelectionChanged?.invoke(emptyList())
                    },
                    onRemoveUri = { uri ->
                        SoundManager.playTap(context)
                        selectedUris.remove(uri)
                        onSelectionChanged?.invoke(selectedUris.toList())
                    },
                    onSubmitSelection = {
                        SoundManager.playSend(context)
                        if (onSendMediaWithCaption != null) {
                            onSendMediaWithCaption(selectedUris.toList(), captionText.ifBlank { null })
                            onClose()
                        } else {
                            onPhotosSelected?.invoke(selectedUris.toList())
                        }
                    },
                    onEditSelection = if (onEditMediaWithCaption != null) { { idx -> onEditMediaWithCaption(selectedUris.toList(), idx, captionText.ifBlank { null }) } } else null,
                    onRequestPermission = {
                        val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
                        } else {
                            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
                        }
                        permissionLauncher.launch(perms)
                    },
                    onOpenSystemPicker = { handleOpenSystemPicker() }
                )
            }
        }
    }

    // Modern Lightbox Multi-Item Swipe & Zoom Dialog with Samsung One UI Details Sheet
    if (showLightbox && lightboxMediaList.isNotEmpty()) {
        GalleryLightboxDialog(
            mediaList = lightboxMediaList,
            initialIndex = lightboxInitialIndex,
            selectedUris = activeSelectedUris,
            maxSelection = maxSelection,
            onToggleSelect = { item ->
                SoundManager.playPop()
                if (onMediaItemClickOverride != null) {
                    onMediaItemClickOverride(item)
                } else {
                    if (selectedUris.contains(item.uri)) {
                        selectedUris.remove(item.uri)
                    } else if (selectedUris.size < maxSelection) {
                        selectedUris.add(item.uri)
                    }
                }
            },
            onDirectSelect = { item ->
                SoundManager.playSend(context)
                if (onMediaItemClickOverride != null) {
                    onMediaItemClickOverride(item)
                    showLightbox = false
                } else if (maxSelection == 1 && item.isVideo && onVideoSelected != null) {
                    onVideoSelected(item.uri)
                } else {
                    if (!selectedUris.contains(item.uri)) {
                        selectedUris.add(item.uri)
                    }
                    if (onSendMediaWithCaption != null) {
                        onSendMediaWithCaption(selectedUris.toList(), captionText.ifBlank { null })
                        showLightbox = false
                        onClose()
                    } else {
                        showLightbox = false
                        onPhotosSelected?.invoke(selectedUris.toList())
                    }
                }
            },
            onDismiss = { showLightbox = false }
        )
    }
}

/**
 * Top bar for bottom-sheet mode
 */
@Composable
private fun GalleryTopBar(
    title: String,
    badgeText: String,
    isBottomSheet: Boolean,
    isSearchVisible: Boolean,
    onToggleSearch: () -> Unit,
    onOpenSystemPicker: () -> Unit,
    onClose: () -> Unit
) {
    val colors = LocalOscellionColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f, fill = false)
        ) {
            Text(
                text = title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textMain,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (badgeText.isNotBlank()) {
                val isSelectionBadge = badgeText.contains("/")
                Surface(
                    shape = CircleShape,
                    color = if (isSelectionBadge) Color(0xFF0381FE).copy(alpha = 0.16f) else colors.glassBg,
                    border = BorderStroke(
                        0.5.dp,
                        if (isSelectionBadge) Color(0xFF0381FE).copy(alpha = 0.45f) else colors.glassBorder
                    )
                ) {
                    Text(
                        text = badgeText,
                        maxLines = 1,
                        softWrap = false,
                        style = TextStyle(
                            fontSize = 11.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                            color = if (isSelectionBadge) Color(0xFF0381FE) else colors.textMuted,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // System Picker pill button
            GalleryExploreIconPill(
                icon = Lucide.FolderOpen,
                contentDescription = "System Picker",
                onClick = onOpenSystemPicker
            )

            // Search toggle pill button
            GalleryExploreIconPill(
                icon = Lucide.Search,
                contentDescription = "Search",
                active = isSearchVisible,
                onClick = onToggleSearch
            )

            // Close button
            GalleryExploreIconPill(
                icon = Lucide.X,
                contentDescription = "Close",
                onClick = onClose
            )
        }
    }
}

/**
 * Samsung One UI Segmented Switcher: [ Pictures | Albums ]
 */
@Composable
private fun GallerySegmentedTabs(
    selectedMode: GalleryViewMode,
    onModeChange: (GalleryViewMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalOscellionColors.current
    Surface(
        modifier = modifier.clip(CircleShape),
        color = if (colors.isDark) Color(0xFF222226) else Color(0xFFF3F5F8),
        shape = CircleShape
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GalleryViewMode.values().forEach { mode ->
                val isSelected = mode == selectedMode
                val bgAnim by animateColorAsState(
                    targetValue = if (isSelected) Color(0xFF0381FE) else Color.Transparent,
                    animationSpec = tween(180),
                    label = "tabBg"
                )
                val textAnim by animateColorAsState(
                    targetValue = if (isSelected) Color.White else colors.textMuted,
                    animationSpec = tween(180),
                    label = "tabText"
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(bgAnim)
                        .clickable { onModeChange(mode) }
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode.label,
                        color = textAnim,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

/**
 * Active Album Clear Filter Chip
 */
@Composable
private fun GalleryActiveAlbumChip(
    albumName: String,
    onClear: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = if (LocalOscellionColors.current.isDark) Color(0xFF007AFF) else Color(0xFF0066C0),
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
                .height(30.dp)
                .padding(horizontal = 12.dp)
        ) {
            Icon(
                Lucide.Folder,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(12.5.dp)
            )
            Text(
                text = albumName,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
            Icon(
                Lucide.X,
                contentDescription = "Clear",
                tint = Color.White,
                modifier = Modifier
                    .size(13.dp)
                    .clip(CircleShape)
                    .clickable { onClear() }
            )
        }
    }
}

/**
 * Samsung One UI Date Group Header with 1-tap "Select day" group checkmark
 */
@Composable
private fun GalleryDateGroupHeader(
    group: GalleryDateGroup,
    selectedCountInGroup: Int,
    totalCountInGroup: Int,
    onToggleSelectGroup: (Boolean) -> Unit
) {
    val colors = LocalOscellionColors.current
    val allSelected = selectedCountInGroup == totalCountInGroup && totalCountInGroup > 0
    val someSelected = selectedCountInGroup > 0 && !allSelected

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = group.title,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textMain
            )
            Text(
                text = "${group.items.size} ${if (group.items.size == 1) "item" else "items"}",
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                color = colors.textMuted
            )
        }

        // Clean borderless 1-tap "Select day" control (highlights in blue when selected)
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(
                    when {
                        allSelected -> Color(0xFF0064FA)
                        someSelected -> Color(0xFF0064FA).copy(alpha = 0.2f)
                        else -> if (colors.isDark) Color(0xFF222226) else Color(0xFFF3F5F8)
                    }
                )
                .clickable {
                    onToggleSelectGroup(!allSelected)
                },
            contentAlignment = Alignment.Center
        ) {
            if (allSelected) {
                Icon(
                    Lucide.Check,
                    contentDescription = "Select day",
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
            } else if (someSelected) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0064FA))
                )
            } else {
                Icon(
                    Lucide.Check,
                    contentDescription = "Select day",
                    tint = colors.textMuted.copy(alpha = 0.55f),
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

/**
 * Samsung One UI Albums Grid View (2-column squircle cards with cover, count badge, and titles)
 */
@Composable
private fun GalleryAlbumsGrid(
    albums: List<GalleryAlbumInfo>,
    onSelectAlbum: (String) -> Unit
) {
    val colors = LocalOscellionColors.current
    val context = LocalContext.current

    if (albums.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text("No albums found", color = colors.textMuted, fontSize = 14.sp)
        }
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(
            start = 12.dp,
            end = 12.dp,
            top = 10.dp,
            bottom = 16.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(
            items = albums,
            key = { it.name }
        ) { album ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable {
                        SoundManager.playTap(context)
                        onSelectAlbum(album.name)
                    }
            ) {
                // Cover preview card (2x2 Collage when >= 4 items, crisp single cover otherwise)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.glassBg)
                        .border(0.5.dp, colors.glassBorder, RoundedCornerShape(20.dp))
                ) {
                    if (album.previewUris.size >= 4) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                for (i in 0..1) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(album.previewUris[i])
                                            .size(Size(180, 180))
                                            .scale(Scale.FILL)
                                            .crossfade(false)
                                            .allowHardware(true)
                                            .build(),
                                        contentDescription = album.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                for (i in 2..3) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(album.previewUris[i])
                                            .size(Size(180, 180))
                                            .scale(Scale.FILL)
                                            .crossfade(false)
                                            .allowHardware(true)
                                            .build(),
                                        contentDescription = album.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    )
                                }
                            }
                        }
                    } else if (album.coverUri != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(album.coverUri)
                                .size(Size(320, 320))
                                .scale(Scale.FILL)
                                .crossfade(false)
                                .allowHardware(true)
                                .build(),
                            contentDescription = album.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Lucide.Folder,
                                contentDescription = null,
                                tint = colors.textMuted,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }

                    // Bottom gradient scrim for count readability
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.42f))
                                )
                            )
                    )

                    // Count Badge
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Black.copy(alpha = 0.68f),
                        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.16f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            if (album.isVideoOnly) {
                                Icon(
                                    Lucide.Video,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(10.dp)
                                )
                            }
                            Text(
                                text = "${album.count}",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                // Album title and subtitle
                Text(
                    text = album.name,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textMain,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Text(
                    text = "${album.count} ${if (album.count == 1) "item" else "items"}",
                    fontSize = 12.sp,
                    color = colors.textMuted,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }
}

/**
 * Main scrollable body containing dropdown toolbars, quick category chips, search, and the 120Hz-optimized grid
 */
@Composable
private fun GalleryMainBody(
    hasPermission: Boolean,
    isLoading: Boolean,
    mediaItems: List<GalleryMediaItem>,
    dateGroups: List<GalleryDateGroup>,
    selectedUris: List<Uri>,
    maxSelection: Int,
    gridColumns: Int,
    selectedAlbum: String,
    selectedCategory: String = "All",
    onCategorySelected: (String) -> Unit = {},
    albumsWithCounts: List<Pair<String, Int>>,
    mediaTypeFilter: GalleryMediaTypeFilter,
    lockMediaFilter: Boolean = false,
    submitLabel: String? = null,
    sortOrder: GallerySortOrder,
    isSearchVisible: Boolean,
    searchQuery: String,
    onToggleSearch: (() -> Unit)? = null,
    showCameraTile: Boolean,
    showCaptionInput: Boolean,
    showViewOnceToggle: Boolean = false,
    isViewOnce: Boolean = false,
    onToggleViewOnce: (() -> Unit)? = null,
    captionText: String,
    dragSelectEnabled: Boolean = true,
    customBottomBar: (@Composable () -> Unit)? = null,
    onCaptionChange: (String) -> Unit,
    onAlbumChange: (String) -> Unit,
    onTypeFilterChange: (GalleryMediaTypeFilter) -> Unit,
    onSortOrderChange: (GallerySortOrder) -> Unit,
    onToggleColumns: () -> Unit,
    onSetColumns: (Int) -> Unit = {},
    onSearchQueryChange: (String) -> Unit,
    onLaunchCamera: () -> Unit,
    onUpdateSelectedUris: (List<Uri>) -> Unit = {},
    onMediaClick: (GalleryMediaItem) -> Unit,
    onMediaLongClick: (GalleryMediaItem) -> Unit,
    onQuickPreview: (GalleryMediaItem) -> Unit,
    onSelectAll: (() -> Unit)? = null,
    onClearSelection: () -> Unit,
    onRemoveUri: (Uri) -> Unit,
    onSubmitSelection: () -> Unit,
    onEditSelection: ((Int) -> Unit)? = null,
    onRequestPermission: () -> Unit,
    onOpenSystemPicker: () -> Unit
) {
    val colors = LocalOscellionColors.current
    val context = LocalContext.current

    if (!hasPermission) {
        GalleryPermissionCard(
            onRequest = onRequestPermission,
            onOpenSystemPicker = onOpenSystemPicker
        )
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Dropdown Controls Toolbar
            GalleryControlsBar(
                selectedAlbum = selectedAlbum,
                albumsWithCounts = albumsWithCounts,
                mediaTypeFilter = mediaTypeFilter,
                lockMediaFilter = lockMediaFilter,
                sortOrder = sortOrder,
                gridColumns = gridColumns,
                isSearchVisible = isSearchVisible,
                onToggleSearch = onToggleSearch,
                onOpenSystemPicker = onOpenSystemPicker,
                onAlbumChange = onAlbumChange,
                onTypeFilterChange = onTypeFilterChange,
                onSortOrderChange = onSortOrderChange,
                onToggleColumns = onToggleColumns
            )

            // Quick Category Filter Chips (usage-aware)
            GalleryQuickCategoryChips(
                selectedCategory = selectedCategory,
                lockedFilter = if (lockMediaFilter) mediaTypeFilter else null,
                onCategorySelected = onCategorySelected
            )

            // Animated Expandable Search Input
            AnimatedVisibility(
                visible = isSearchVisible,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                GallerySearchInputRow(
                    query = searchQuery,
                    onQueryChange = onSearchQueryChange
                )
            }

            Spacer(Modifier.height(4.dp))

            // Shimmer Skeleton Loading Grid / Empty / Grid
            if (isLoading) {
                val skeletonTransition = rememberInfiniteTransition(label = "gallerySkeleton")
                val skeletonAlpha by skeletonTransition.animateFloat(
                    initialValue = 0.28f,
                    targetValue = 0.62f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(780, easing = EaseInOutSine),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "gallerySkeletonAlpha"
                )
                LazyVerticalGrid(
                    columns = GridCells.Fixed(gridColumns),
                    userScrollEnabled = false,
                    contentPadding = PaddingValues(0.dp),
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    items(gridColumns * 5) { idx ->
                        val alphaMul = if (idx % 2 == 0) skeletonAlpha else skeletonAlpha * 0.72f
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .background(colors.glassBg.copy(alpha = alphaMul))
                        )
                    }
                }
            } else if (mediaItems.isEmpty() && !showCameraTile) {
                GalleryEmptyState(
                    onOpenSystemPicker = onOpenSystemPicker
                )
            } else {
                val gridState = rememberLazyGridState()
                var dragAnchorIndex by remember { mutableStateOf<Int?>(null) }
                var dragInitialSelectedUris by remember { mutableStateOf<Set<Uri>>(emptySet()) }
                var dragIsSelecting by remember { mutableStateOf(true) }
                val haptic = LocalHapticFeedback.current
                val coroutineScope = rememberCoroutineScope()

                // 120Hz Floating Month/Year Date Scrubber
                val firstVisibleIndex by remember { derivedStateOf { gridState.firstVisibleItemIndex } }
                val visibleMonthYear by remember(mediaItems) {
                    derivedStateOf {
                        val actualIdx = if (showCameraTile) firstVisibleIndex - 1 else firstVisibleIndex
                        val item = mediaItems.getOrNull(actualIdx.coerceIn(0, (mediaItems.size - 1).coerceAtLeast(0)))
                        item?.monthYearKey ?: ""
                    }
                }

                val useDateGrouping = sortOrder == GallerySortOrder.NEWEST || sortOrder == GallerySortOrder.OLDEST

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(gridColumns),
                        state = gridState,
                        contentPadding = PaddingValues(
                            start = 0.dp,
                            end = 0.dp,
                            top = 0.dp,
                            bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                                if (selectedUris.isNotEmpty() || customBottomBar != null) 148.dp else 92.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(0.dp),
                        verticalArrangement = Arrangement.spacedBy(0.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(gridColumns) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    var cumulativeZoom = 1f
                                    var didTrigger = false
                                    do {
                                        val event = awaitPointerEvent()
                                        val pressedCount = event.changes.count { it.pressed }
                                        if (pressedCount >= 2 && !didTrigger) {
                                            val zoomChange = event.calculateZoom()
                                            cumulativeZoom *= zoomChange
                                            val resolved = resolvePinchGridColumns(gridColumns, cumulativeZoom)
                                            if (resolved != gridColumns) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onSetColumns(resolved)
                                                didTrigger = true
                                            }
                                            event.changes.forEach { it.consume() }
                                        }
                                    } while (event.changes.any { it.pressed })
                                }
                            }
                            .then(
                                if (!dragSelectEnabled) Modifier
                                else Modifier.pointerInput(mediaItems, showCameraTile, maxSelection) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { offset ->
                                        val hitItem = gridState.layoutInfo.visibleItemsInfo.find { info ->
                                            offset.x >= info.offset.x && offset.x <= info.offset.x + info.size.width &&
                                            offset.y >= info.offset.y && offset.y <= info.offset.y + info.size.height
                                        }
                                        if (hitItem != null) {
                                            val hitKey = hitItem.key.toString()
                                            val hitUriStr = hitKey.removePrefix("item_")
                                            val mediaIdx = mediaItems.indexOfFirst { it.uri.toString() == hitUriStr }
                                            if (mediaIdx != -1) {
                                                val item = mediaItems[mediaIdx]
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                SoundManager.playPop()
                                                dragAnchorIndex = mediaIdx
                                                dragInitialSelectedUris = selectedUris.toSet()
                                                dragIsSelecting = !selectedUris.contains(item.uri)

                                                val newSelection = if (dragIsSelecting) {
                                                    if (selectedUris.size < maxSelection && !selectedUris.contains(item.uri)) {
                                                        selectedUris + item.uri
                                                    } else {
                                                        selectedUris.toList()
                                                    }
                                                } else {
                                                    selectedUris - item.uri
                                                }
                                                onUpdateSelectedUris(newSelection)
                                            }
                                        }
                                    },
                                    onDragEnd = { dragAnchorIndex = null },
                                    onDragCancel = { dragAnchorIndex = null },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val anchor = dragAnchorIndex ?: return@detectDragGesturesAfterLongPress
                                        val offset = change.position

                                        // Auto-scroll near viewport edges
                                        val viewportHeight = gridState.layoutInfo.viewportSize.height.toFloat()
                                        if (viewportHeight > 0f) {
                                            if (offset.y < 90f && gridState.canScrollBackward) {
                                                coroutineScope.launch { gridState.scrollBy(-30f) }
                                            } else if (offset.y > viewportHeight - 110f && gridState.canScrollForward) {
                                                coroutineScope.launch { gridState.scrollBy(30f) }
                                            }
                                        }

                                        val hitItem = gridState.layoutInfo.visibleItemsInfo.find { info ->
                                            offset.x >= info.offset.x && offset.x <= info.offset.x + info.size.width &&
                                            offset.y >= info.offset.y && offset.y <= info.offset.y + info.size.height
                                        }
                                        if (hitItem != null) {
                                            val hitKey = hitItem.key.toString()
                                            val hitUriStr = hitKey.removePrefix("item_")
                                            val currentIndex = mediaItems.indexOfFirst { it.uri.toString() == hitUriStr }
                                            if (currentIndex != -1) {
                                                val minIdx = minOf(anchor, currentIndex).coerceAtLeast(0)
                                                val maxIdx = maxOf(anchor, currentIndex).coerceAtMost(mediaItems.size - 1)
                                                val draggedUris = (minIdx..maxIdx).mapNotNull { mediaItems.getOrNull(it)?.uri }

                                                val newSet = LinkedHashSet(dragInitialSelectedUris)
                                                if (dragIsSelecting) {
                                                    for (uri in draggedUris) {
                                                        if (newSet.size < maxSelection) {
                                                            newSet.add(uri)
                                                        }
                                                    }
                                                } else {
                                                    newSet.removeAll(draggedUris.toSet())
                                                }

                                                 val newSelection = newSet.toList()
                                                 if (newSelection != selectedUris) {
                                                     haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                     onUpdateSelectedUris(newSelection)
                                                 }
                                             }
                                         }
                                     }
                                 )
                                }
                            )
                    ) {
                        // Chronological Date Timeline Grouping
                        if (useDateGrouping) {
                            if (dateGroups.isEmpty() && showCameraTile) {
                                item(key = "camera_tile", contentType = "camera") {
                                    GalleryCameraTile(onClick = onLaunchCamera)
                                }
                            }
                            dateGroups.forEachIndexed { groupIdx, group ->
                                // Date Group Header spanning full row with 1-tap "Select day" group toggle
                                item(
                                    key = "header_${group.dateKey}",
                                    span = { GridItemSpan(gridColumns) },
                                    contentType = "date_header"
                                ) {
                                    val groupSelectedCount = group.items.count { selectedUris.contains(it.uri) }
                                    GalleryDateGroupHeader(
                                        group = group,
                                        selectedCountInGroup = groupSelectedCount,
                                        totalCountInGroup = group.items.size,
                                        onToggleSelectGroup = { shouldSelect ->
                                            SoundManager.playTap(context)
                                            if (shouldSelect) {
                                                val remaining = maxSelection - selectedUris.size
                                                val toAdd = group.items
                                                    .map { it.uri }
                                                    .filter { !selectedUris.contains(it) }
                                                    .take(remaining)
                                                onUpdateSelectedUris(selectedUris + toAdd)
                                            } else {
                                                val groupUris = group.items.map { it.uri }.toSet()
                                                onUpdateSelectedUris(selectedUris.filter { !groupUris.contains(it) })
                                            }
                                        }
                                    )
                                }

                                // Place Camera tile inside the first date group row so there is zero blank gap next to it
                                if (groupIdx == 0 && showCameraTile) {
                                    item(key = "camera_tile", contentType = "camera") {
                                        GalleryCameraTile(onClick = onLaunchCamera)
                                    }
                                }

                                // Media items inside this date group
                                items(
                                    items = group.items,
                                    key = { "item_${it.uri}" },
                                    contentType = { if (it.isVideo) "video" else "photo" }
                                ) { item ->
                                    val isSelected = selectedUris.contains(item.uri)
                                    val selectionIndex = if (isSelected) selectedUris.indexOf(item.uri) + 1 else null

                                    GalleryMediaCard(
                                        item = item,
                                        isSelected = isSelected,
                                        selectionIndex = selectionIndex,
                                        hasAnySelection = selectedUris.isNotEmpty(),
                                        gridColumns = gridColumns,
                                        onClick = { onMediaClick(item) },
                                        onLongClick = { onMediaLongClick(item) },
                                        onQuickPreview = { onQuickPreview(item) }
                                    )
                                }
                            }
                        } else {
                            // Live Camera Tile (flat sort modes)
                            if (showCameraTile) {
                                item(key = "camera_tile", contentType = "camera") {
                                    GalleryCameraTile(onClick = onLaunchCamera)
                                }
                            }
                            // Flat list when sorted by Name or Duration
                            items(
                                items = mediaItems,
                                key = { "item_${it.uri}" },
                                contentType = { if (it.isVideo) "video" else "photo" }
                            ) { item ->
                                val isSelected = selectedUris.contains(item.uri)
                                val selectionIndex = if (isSelected) selectedUris.indexOf(item.uri) + 1 else null

                                GalleryMediaCard(
                                    item = item,
                                    isSelected = isSelected,
                                    selectionIndex = selectionIndex,
                                    hasAnySelection = selectedUris.isNotEmpty(),
                                    gridColumns = gridColumns,
                                    onClick = { onMediaClick(item) },
                                    onLongClick = { onMediaLongClick(item) },
                                    onQuickPreview = { onQuickPreview(item) }
                                )
                            }
                        }
                    }

                    val gridTimelineLabels = remember(mediaItems, dateGroups, useDateGrouping, showCameraTile) {
                        val labels = ArrayList<String>(mediaItems.size + dateGroups.size + 2)
                        if (useDateGrouping) {
                            if (dateGroups.isEmpty() && showCameraTile) labels.add("Recent")
                            dateGroups.forEachIndexed { grpIdx, grp ->
                                val grpLabel = grp.title.ifBlank { grp.items.firstOrNull()?.monthYearKey ?: "" }
                                labels.add(grpLabel)
                                if (grpIdx == 0 && showCameraTile) labels.add(grpLabel)
                                grp.items.forEach { item ->
                                    labels.add(item.monthYearKey.ifBlank { grpLabel })
                                }
                            }
                        } else {
                            if (showCameraTile) labels.add("Recent")
                            mediaItems.forEach { item ->
                                labels.add(item.monthYearKey.ifBlank { item.name })
                            }
                        }
                        labels
                    }

                    var isSideScrubbing by remember { mutableStateOf(false) }

                    // 120Hz Floating Month/Year Date Scrubber (hidden during active side drag to avoid duplicate pill)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = gridState.isScrollInProgress && !isSideScrubbing && visibleMonthYear.isNotBlank(),
                        enter = fadeIn(animationSpec = tween(100)) + scaleIn(initialScale = 0.88f),
                        exit = fadeOut(animationSpec = tween(250)) + scaleOut(targetScale = 0.88f),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(9999.dp),
                            color = Color.Black.copy(alpha = 0.65f),
                            shadowElevation = 6.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.5.dp)
                            ) {
                                Icon(
                                    Lucide.Calendar,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = visibleMonthYear,
                                    color = Color.White,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    val gridGroupSizes = remember(dateGroups) { dateGroups.map { it.items.size } }

                    // Smooth Right-Edge Fast-Scroller Side Slider
                    GallerySideFastScroller(
                        gridState = gridState,
                        timelineLabels = gridTimelineLabels,
                        groupSizes = gridGroupSizes,
                        totalMediaCount = mediaItems.size,
                        useDateGrouping = useDateGrouping,
                        showCameraTile = showCameraTile,
                        gridColumns = gridColumns,
                        bottomClearanceDp = if (selectedUris.isNotEmpty() || customBottomBar != null) 128 else 14,
                        onScrubStateChange = { isSideScrubbing = it },
                        modifier = Modifier.align(Alignment.CenterEnd)
                    )
                }
            }
        }

        if (customBottomBar != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                customBottomBar()
            }
        } else {
            // Samsung One UI 7 Floating Now Bar / Selection Dock (at Bottom)
            AnimatedVisibility(
                visible = selectedUris.isNotEmpty(),
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
            ) {
                GalleryFloatingSelectionDock(
                    selectedUris = selectedUris,
                    maxSelection = maxSelection,
                    showCaptionInput = showCaptionInput,
                    showViewOnceToggle = showViewOnceToggle,
                    isViewOnce = isViewOnce,
                    onToggleViewOnce = onToggleViewOnce,
                    captionText = captionText,
                    onCaptionChange = onCaptionChange,
                    onSelectAll = onSelectAll,
                    onClear = onClearSelection,
                    onRemoveUri = onRemoveUri,
                    onThumbnailClick = onEditSelection,
                    submitLabel = submitLabel,
                    onEdit = if (onEditSelection != null) { { onEditSelection(0) } } else null,
                    onSubmit = onSubmitSelection
                )
            }
        }
    }
}

/**
 * Modern 1-Tap Quick Category Filter Chips Bar
 */
/**
 * Shared Explore-tab capsule pill matching SearchScreen category chips (30.dp CircleShape).
 */
@Composable
private fun GalleryExploreCapsulePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    leadingIcon: ImageVector? = null,
    trailingChevron: Boolean = false
) {
    val colors = LocalOscellionColors.current
    val isDark = colors.isDark
    val chipBorder = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFE5E7EB)
    val activeChipBlue = if (isDark) Color(0xFF007AFF) else Color(0xFF0066C0)
    val inactiveChipBg = if (isDark) Color(0xFF222226) else Color(0xFFF8FAFC)
    val iconTintInactive = if (isDark) Color(0xFF38BDF8) else Color(0xFF007AFF)

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "explorePillScale"
    )

    Box(
        modifier = Modifier
            .scale(scale)
            .height(30.dp)
            .clip(CircleShape)
            .background(if (selected) activeChipBlue else inactiveChipBg)
            .then(
                if (!selected) Modifier.border(1.dp, chipBorder, CircleShape) else Modifier
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = if (trailingChevron) 10.dp else 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected) Color.White else iconTintInactive,
                    modifier = Modifier.size(12.5.dp)
                )
            }
            Text(
                text = label,
                color = if (selected) Color.White else colors.textMain,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (trailingChevron) {
                Icon(
                    imageVector = Lucide.ChevronDown,
                    contentDescription = null,
                    tint = if (selected) Color.White.copy(alpha = 0.9f) else colors.textMuted,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

/**
 * Shared 30.dp circular icon pill matching Explore tab's pill styling.
 */
@Composable
private fun GalleryExploreIconPill(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean = false,
    onClick: () -> Unit
) {
    val colors = LocalOscellionColors.current
    val isDark = colors.isDark
    val chipBorder = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFE5E7EB)
    val activeChipBlue = if (isDark) Color(0xFF007AFF) else Color(0xFF0066C0)
    val inactiveChipBg = if (isDark) Color(0xFF222226) else Color(0xFFF8FAFC)
    val iconTintInactive = if (isDark) Color(0xFF38BDF8) else Color(0xFF007AFF)

    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(if (active) activeChipBlue else inactiveChipBg)
            .then(
                if (!active) Modifier.border(1.dp, chipBorder, CircleShape) else Modifier
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) Color.White else iconTintInactive,
            modifier = Modifier.size(14.dp)
        )
    }
}

@Composable
private fun GalleryQuickCategoryChips(
    selectedCategory: String,
    lockedFilter: GalleryMediaTypeFilter? = null,
    onCategorySelected: (String) -> Unit
) {
    val categories = remember(lockedFilter) {
        when (lockedFilter) {
            GalleryMediaTypeFilter.PHOTOS -> listOf(
                "All" to Lucide.Layers,
                "Camera" to Lucide.Camera,
                "Screenshots" to Lucide.Smartphone,
                "Downloads" to Lucide.Download
            )
            GalleryMediaTypeFilter.VIDEOS -> listOf(
                "Videos" to Lucide.Film,
                "Camera" to Lucide.Camera,
                "Downloads" to Lucide.Download
            )
            else -> listOf(
                "All" to Lucide.Layers,
                "Camera" to Lucide.Camera,
                "Screenshots" to Lucide.Smartphone,
                "Videos" to Lucide.Film,
                "Photos" to Lucide.Image,
                "Downloads" to Lucide.Download
            )
        }
    }

    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        contentPadding = PaddingValues(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        items(categories) { (name, icon) ->
            GalleryExploreCapsulePill(
                label = name,
                selected = selectedCategory == name,
                leadingIcon = icon,
                onClick = { onCategorySelected(name) }
            )
        }
    }
}

/**
 * Clean Dropdown Controls Toolbar with Grid Density and Sort Selectors
 */
@Composable
private fun GalleryControlsBar(
    selectedAlbum: String,
    albumsWithCounts: List<Pair<String, Int>>,
    mediaTypeFilter: GalleryMediaTypeFilter,
    lockMediaFilter: Boolean = false,
    sortOrder: GallerySortOrder,
    gridColumns: Int,
    isSearchVisible: Boolean = false,
    onToggleSearch: (() -> Unit)? = null,
    onOpenSystemPicker: (() -> Unit)? = null,
    onAlbumChange: (String) -> Unit,
    onTypeFilterChange: (GalleryMediaTypeFilter) -> Unit,
    onSortOrderChange: (GallerySortOrder) -> Unit,
    onToggleColumns: () -> Unit
) {
    val context = LocalContext.current
    var albumMenuExpanded by remember { mutableStateOf(false) }
    var filterMenuExpanded by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 1. Album Dropdown Capsule
        Box {
            GalleryExploreCapsulePill(
                label = selectedAlbum.take(12),
                selected = selectedAlbum != "All",
                leadingIcon = Lucide.Folder,
                trailingChevron = true,
                onClick = { albumMenuExpanded = true }
            )

            IosDropdownMenu(
                expanded = albumMenuExpanded,
                onDismissRequest = { albumMenuExpanded = false },
                alignment = Alignment.TopStart,
                minWidth = 200.dp,
                maxWidth = 250.dp
            ) {
                albumsWithCounts.forEachIndexed { idx, (album, count) ->
                    val isSelected = album == selectedAlbum
                    IosDropdownMenuItem(
                        text = album,
                        icon = if (isSelected) Lucide.FolderOpen else Lucide.Folder,
                        badgeText = "$count",
                        isSelected = isSelected,
                        onClick = {
                            onAlbumChange(album)
                            albumMenuExpanded = false
                        }
                    )
                    if (idx < albumsWithCounts.lastIndex) {
                        IosDropdownMenuDivider()
                    }
                }
            }
        }

        // 2. Media Type Filter Capsule
        if (!lockMediaFilter) {
            Box {
                val filterIcon = when (mediaTypeFilter) {
                    GalleryMediaTypeFilter.ALL -> Lucide.Layers
                    GalleryMediaTypeFilter.PHOTOS -> Lucide.Image
                    GalleryMediaTypeFilter.VIDEOS -> Lucide.Film
                }
                GalleryExploreCapsulePill(
                    label = mediaTypeFilter.label,
                    selected = mediaTypeFilter != GalleryMediaTypeFilter.ALL,
                    leadingIcon = filterIcon,
                    trailingChevron = true,
                    onClick = { filterMenuExpanded = true }
                )

                IosDropdownMenu(
                    expanded = filterMenuExpanded,
                    onDismissRequest = { filterMenuExpanded = false },
                    alignment = Alignment.TopStart,
                    minWidth = 176.dp
                ) {
                    val filters = GalleryMediaTypeFilter.values()
                    filters.forEachIndexed { idx, filter ->
                        val isSelected = filter == mediaTypeFilter
                        val icon = when (filter) {
                            GalleryMediaTypeFilter.ALL -> Lucide.Layers
                            GalleryMediaTypeFilter.PHOTOS -> Lucide.Image
                            GalleryMediaTypeFilter.VIDEOS -> Lucide.Film
                        }
                        IosDropdownMenuItem(
                            text = filter.label,
                            icon = icon,
                            isSelected = isSelected,
                            onClick = {
                                onTypeFilterChange(filter)
                                filterMenuExpanded = false
                            }
                        )
                        if (idx < filters.lastIndex) {
                            IosDropdownMenuDivider()
                        }
                    }
                }
            }
        }

        // 3. Sort Order Dropdown Capsule
        Box {
            GalleryExploreCapsulePill(
                label = sortOrder.label,
                selected = sortOrder != GallerySortOrder.NEWEST,
                leadingIcon = Lucide.ArrowUpDown,
                onClick = { sortMenuExpanded = true }
            )

            IosDropdownMenu(
                expanded = sortMenuExpanded,
                onDismissRequest = { sortMenuExpanded = false },
                minWidth = 180.dp
            ) {
                val sortList = GallerySortOrder.values()
                sortList.forEachIndexed { idx, sort ->
                    val isSelected = sort == sortOrder
                    val icon = when (sort) {
                        GallerySortOrder.NEWEST -> Lucide.Calendar
                        GallerySortOrder.OLDEST -> Lucide.Clock
                        GallerySortOrder.DURATION -> Lucide.Play
                        GallerySortOrder.NAME -> Lucide.FileText
                    }
                    IosDropdownMenuItem(
                        text = sort.label,
                        icon = icon,
                        isSelected = isSelected,
                        onClick = {
                            onSortOrderChange(sort)
                            sortMenuExpanded = false
                        }
                    )
                    if (idx < sortList.lastIndex) {
                        IosDropdownMenuDivider()
                    }
                }
            }
        }

        // 4. Grid Density Capsule
        GalleryExploreCapsulePill(
            label = "${gridColumns}×",
            selected = false,
            leadingIcon = when (gridColumns) {
                2 -> Lucide.Columns2
                3 -> Lucide.Grid3x3
                else -> Lucide.LayoutGrid
            },
            onClick = {
                SoundManager.playTap(context)
                onToggleColumns()
            }
        )

        // 5. Search & System Picker Icon Capsules (when header is hidden)
        if (onToggleSearch != null) {
            GalleryExploreIconPill(
                icon = Lucide.Search,
                contentDescription = "Search",
                active = isSearchVisible,
                onClick = {
                    SoundManager.playTap(context)
                    onToggleSearch()
                }
            )

            if (onOpenSystemPicker != null) {
                GalleryExploreIconPill(
                    icon = Lucide.FolderOpen,
                    contentDescription = "System Picker",
                    onClick = {
                        SoundManager.playTap(context)
                        onOpenSystemPicker()
                    }
                )
            }
        }
    }
}

/**
 * Expandable search bar
 */
@Composable
private fun GallerySearchInputRow(
    query: String,
    onQueryChange: (String) -> Unit
) {
    val colors = LocalOscellionColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .clip(CircleShape)
            .background(if (colors.isDark) Color(0xFF222226) else Color(0xFFF8FAFC))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            Lucide.Search,
            contentDescription = null,
            tint = colors.textMuted,
            modifier = Modifier.size(14.dp)
        )
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            cursorBrush = SolidColor(Color(0xFF0381FE)),
            textStyle = TextStyle(
                fontSize = 13.sp,
                color = colors.textMain
            ),
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                if (query.isEmpty()) {
                    Text(
                        "Search media by name or folder...",
                        fontSize = 13.sp,
                        color = colors.textMuted
                    )
                }
                inner()
            }
        )
        if (query.isNotEmpty()) {
            IconButton(
                onClick = { onQueryChange("") },
                modifier = Modifier.size(16.dp)
            ) {
                Icon(
                    Lucide.X,
                    contentDescription = "Clear",
                    tint = colors.textMuted,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

/**
 * Camera tile slot at position 0 in the media grid
 */
@Composable
private fun GalleryCameraTile(
    onClick: () -> Unit
) {
    val colors = LocalOscellionColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "cameraTileScale"
    )

    Box(
        modifier = Modifier
            .scale(scale)
            .aspectRatio(1f)
            .background(if (colors.isDark) Color(0xFF1A1D24) else Color(0xFFF3F5F8))
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0064FA).copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Lucide.Camera,
                    contentDescription = "Camera",
                    tint = Color(0xFF0064FA),
                    modifier = Modifier.size(17.dp)
                )
            }
            Text(
                text = "Camera",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.textMain
            )
        }
    }
}

private val GALLERY_THUMB_SIZE = Size(240, 240)

/**
 * Media card for each photo/video thumbnail in a clean, gap-free & borderless grid.
 * Adds an animated selection gap, rounded corner, and blue border ONLY when selected.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GalleryMediaCard(
    item: GalleryMediaItem,
    isSelected: Boolean,
    selectionIndex: Int?,
    hasAnySelection: Boolean,
    gridColumns: Int = 3,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onQuickPreview: () -> Unit
) {
    val context = LocalContext.current
    val thumbDim = if (gridColumns <= 2) 320 else 240
    val selectedCorner = galleryCellCornerRadiusDp(gridColumns).dp

    // Zero-latency hardware-accelerated image request
    val imageRequest = remember(item.uri, item.isVideo, thumbDim) {
        ImageRequest.Builder(context)
            .data(item.uri)
            .size(Size(thumbDim, thumbDim))
            .scale(Scale.FILL)
            .apply {
                if (item.isVideo) {
                    videoFrameMillis(1000L)
                }
            }
            .crossfade(false)
            .allowRgb565(true)
            .allowHardware(true)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .memoryCacheKey("thumb_${thumbDim}_${item.uri}")
            .diskCacheKey("thumb_${item.uri}")
            .build()
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "thumbScale"
    )
    // Gap and border appear strictly when selected
    val selectionGap by animateDpAsState(
        targetValue = if (isSelected) 4.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "thumbGap"
    )
    val cardCorner by animateDpAsState(
        targetValue = if (isSelected) selectedCorner else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "thumbCorner"
    )
    val cardShape = RoundedCornerShape(cardCorner)

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .scale(scale)
            .padding(selectionGap)
            .clip(cardShape)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .then(
                if (isSelected) {
                    Modifier.border(
                        width = 2.5.dp,
                        color = Color(0xFF0064FA),
                        shape = cardShape
                    )
                } else {
                    Modifier
                }
            )
    ) {
        AsyncImage(
            model = imageRequest,
            contentDescription = item.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Video Duration Indicator (Border-less glass pill)
        if (item.isVideo) {
            val durationText = formatGalleryDuration(item.durationMs)

            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(5.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.62f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    Lucide.Play,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(9.dp)
                )
                Text(
                    text = durationText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }
        }

        // Quick Lightbox / Zoom Preview Trigger (borderless subtle pill)
        if (gridColumns <= 4) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(5.dp)
                    .size(21.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(onClick = onQuickPreview),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Lucide.Eye,
                    contentDescription = "Preview",
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(11.dp)
                )
            }
        }

        // Selection Badge: UserProfile accent blue with ordered number
        if (isSelected) {
            // Subtle blue tint wash over selected image
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0064FA).copy(alpha = 0.16f))
            )

            // Numbered badge
            val badgeMinSize = if (gridColumns >= 5) 20.dp else 22.dp
            val badgeFontSize = if (gridColumns >= 5) 10.sp else 11.sp
            if (selectionIndex != null) {
                GallerySelectionOrderBadge(
                    orderNumber = selectionIndex,
                    minSize = badgeMinSize,
                    fontSize = badgeFontSize,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(if (gridColumns >= 5) 4.dp else 5.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(if (gridColumns >= 5) 4.dp else 5.dp)
                        .size(badgeMinSize)
                        .clip(CircleShape)
                        .background(Color(0xFF0064FA))
                        .border(1.5.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Lucide.Check,
                        contentDescription = "Selected",
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        } else if (hasAnySelection) {
            // Borderless subtle unselected target circle during active multi-select mode
            val badgeMinSize = if (gridColumns >= 5) 18.dp else 20.dp
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(if (gridColumns >= 5) 4.dp else 5.dp)
                    .size(badgeMinSize)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.28f))
            )
        }
    }
}

/**
 * Samsung One UI 7 Floating Multi-Select Action Dock at the bottom
 */
@Composable
private fun GalleryFloatingSelectionDock(
    selectedUris: List<Uri>,
    maxSelection: Int,
    showCaptionInput: Boolean,
    showViewOnceToggle: Boolean = false,
    isViewOnce: Boolean = false,
    onToggleViewOnce: (() -> Unit)? = null,
    captionText: String,
    dragSelectEnabled: Boolean = true,
    customBottomBar: (@Composable () -> Unit)? = null,
    onCaptionChange: (String) -> Unit,
    onSelectAll: (() -> Unit)? = null,
    onClear: () -> Unit,
    onRemoveUri: (Uri) -> Unit,
    submitLabel: String? = null,
    onThumbnailClick: ((Int) -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    onSubmit: () -> Unit
) {
    val colors = LocalOscellionColors.current

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .shadow(18.dp, RoundedCornerShape(24.dp), spotColor = Color.Black.copy(alpha = 0.28f)),
        shape = RoundedCornerShape(24.dp),
        color = if (colors.isDark) Color(0xF517171A) else Color(0xF8FFFFFF)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top Row: Count Badge, Select All, Clear Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Lucide.Check,
                        contentDescription = null,
                        tint = Color(0xFF0381FE),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "${selectedUris.size}/$maxSelection selected",
                        style = TextStyle(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                            color = colors.textMain
                        )
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (onSelectAll != null && selectedUris.size < maxSelection) {
                        Text(
                            text = "Select All",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF0381FE),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onSelectAll() }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    IconButton(
                        onClick = onClear,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            Lucide.Trash2,
                            contentDescription = "Clear",
                            tint = colors.textMuted,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            // Thumbnail Strip with ordered badges and single-tap remove X
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                itemsIndexed(selectedUris) { index, uri ->
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onThumbnailClick?.invoke(index) ?: onEdit?.invoke() }
                    ) {
                        val context = LocalContext.current
                        val dockThumbRequest = remember(uri) {
                            ImageRequest.Builder(context)
                                .data(uri)
                                .size(Size(120, 120))
                                .scale(Scale.FILL)
                                .crossfade(false)
                                .allowRgb565(true)
                                .allowHardware(true)
                                .memoryCacheKey("dock_${uri}")
                                .build()
                        }
                        AsyncImage(
                            model = dockThumbRequest,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Order number badge on top-start
                        GallerySelectionOrderBadge(
                            orderNumber = index + 1,
                            minSize = 17.dp,
                            fontSize = 9.5.sp,
                            borderWidth = 1.dp,
                            borderColor = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(2.dp)
                        )

                        // Remove X button on top-end
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(2.dp)
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.65f))
                                .clickable { onRemoveUri(uri) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Lucide.X,
                                contentDescription = "Remove",
                                tint = Color.White,
                                modifier = Modifier.size(9.dp)
                            )
                        }
                    }
                }
            }

            // Optional Caption Input (borderless soft pill)
            if (showCaptionInput) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(if (colors.isDark) Color(0xFF222226) else Color(0xFFF4F7FD))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BasicTextField(
                        value = captionText,
                        onValueChange = onCaptionChange,
                        singleLine = true,
                        cursorBrush = SolidColor(Color(0xFF0381FE)),
                        textStyle = TextStyle(fontSize = 12.5.sp, color = colors.textMain),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (captionText.isEmpty()) {
                                Text(
                                    "Write a caption...",
                                    fontSize = 12.5.sp,
                                    color = colors.textMuted
                                )
                            }
                            inner()
                        }
                    )
                    if (captionText.isNotEmpty()) {
                        IconButton(
                            onClick = { onCaptionChange("") },
                            modifier = Modifier.size(16.dp)
                        ) {
                            Icon(Lucide.X, null, tint = colors.textMuted, modifier = Modifier.size(10.dp))
                        }
                    }
                    if (showViewOnceToggle && onToggleViewOnce != null) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (isViewOnce) Color(0xFF0381FE) else Color.Transparent)
                                .border(
                                    width = if (isViewOnce) 1.5.dp else 1.25.dp,
                                    color = if (isViewOnce) Color(0xFF0381FE) else colors.textMuted.copy(alpha = 0.6f),
                                    shape = CircleShape
                                )
                                .clickable { onToggleViewOnce() }
                                .padding(horizontal = if (isViewOnce) 9.dp else 0.dp)
                                .height(26.dp)
                                .widthIn(min = 26.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "1",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isViewOnce) Color.White else colors.textMuted
                                )
                                if (isViewOnce) {
                                    Text(
                                        text = "View once",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Action Buttons matching UserProfileScreen buttons
            if (onEdit != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OscellionSecondaryPillButton(
                        onClick = onEdit,
                        isDark = colors.isDark,
                        height = 43.dp,
                        modifier = Modifier.weight(0.38f)
                    ) {
                        Icon(
                            imageVector = Lucide.Sparkles,
                            contentDescription = "Edit",
                            tint = Color(0xFF0064FA),
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Edit",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textMain
                        )
                    }

                    OscellionPrimaryGradientButton(
                        onClick = onSubmit,
                        height = 43.dp,
                        modifier = Modifier.weight(0.62f)
                    ) {
                        Icon(
                            Lucide.Send,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = submitLabel?.let { "$it (${selectedUris.size})" } ?: if (showCaptionInput) "Send (${selectedUris.size})" else "Confirm (${selectedUris.size})",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            } else {
                OscellionPrimaryGradientButton(
                    onClick = onSubmit,
                    height = 43.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        Lucide.Send,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = submitLabel?.let { "$it (${selectedUris.size})" } ?: if (showCaptionInput) "Send (${selectedUris.size})" else "Confirm (${selectedUris.size})",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

/**
 * Slide-Up Samsung Media Details Sheet in Lightbox
 */
@Composable
private fun SamsungMediaDetailsSheet(
    item: GalleryMediaItem,
    onDismiss: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
        color = Color(0xFF1E1E22).copy(alpha = 0.98f),
        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.15f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Drag handle pill
            Box(
                modifier = Modifier
                    .size(width = 38.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.35f))
                    .align(Alignment.CenterHorizontally)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Details",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(
                        Lucide.X,
                        contentDescription = "Close",
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // File Name
            Column {
                Text(
                    "FILE NAME",
                    fontSize = 10.5.sp,
                    color = Color.White.copy(alpha = 0.45f),
                    fontWeight = FontWeight.Bold
                )
                Text(
                    item.name,
                    fontSize = 13.5.sp,
                    color = Color.White,
                    fontWeight = FontWeight.Medium
                )
            }

            // Date & Time
            Column {
                Text(
                    "DATE & TIME",
                    fontSize = 10.5.sp,
                    color = Color.White.copy(alpha = 0.45f),
                    fontWeight = FontWeight.Bold
                )
                Text(
                    item.formattedDate,
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }

            // Resolution, Megapixels & Size Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (item.width > 0 && item.height > 0) {
                    val mp = (item.width.toLong() * item.height.toLong()) / 1_000_000.0
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "RESOLUTION",
                            fontSize = 10.5.sp,
                            color = Color.White.copy(alpha = 0.45f),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${item.width} × ${item.height} (${"%.1f MP".format(mp)})",
                            fontSize = 13.sp,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "FILE SIZE",
                        fontSize = 10.5.sp,
                        color = Color.White.copy(alpha = 0.45f),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        item.formattedSize,
                        fontSize = 13.sp,
                        color = Color(0xFF0381FE),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Storage Path
            Column {
                Text(
                    "STORAGE LOCATION",
                    fontSize = 10.5.sp,
                    color = Color.White.copy(alpha = 0.45f),
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Device Storage > ${item.bucketName.ifBlank { "Pictures" }}",
                    fontSize = 12.5.sp,
                    color = Color.White.copy(alpha = 0.7f)
                )
            }

            // Format
            Column {
                Text(
                    "FORMAT",
                    fontSize = 10.5.sp,
                    color = Color.White.copy(alpha = 0.45f),
                    fontWeight = FontWeight.Bold
                )
                Text(
                    if (item.isVideo) "Video / MP4" else item.mimeType.substringAfterLast("/").uppercase(),
                    fontSize = 12.5.sp,
                    color = Color.White.copy(alpha = 0.7f)
                )
            }

            Spacer(Modifier.height(6.dp))
        }
    }
}

/**
 * Modern Lightbox Multi-Item Swipe & Zoom Dialog with Details (ⓘ) sheet and Favorite heart
 */
@OptIn(ExperimentalFoundationApi::class)
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
private fun GalleryLightboxDialog(
    mediaList: List<GalleryMediaItem>,
    initialIndex: Int,
    selectedUris: List<Uri>,
    maxSelection: Int,
    onToggleSelect: (GalleryMediaItem) -> Unit,
    onDirectSelect: (GalleryMediaItem) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val pagerState = rememberPagerState(
        initialPage = initialIndex.coerceIn(0, (mediaList.size - 1).coerceAtLeast(0))
    ) { mediaList.size }

    var showInfoSheet by remember { mutableStateOf(false) }
    val favoriteUris = remember { mutableStateListOf<Uri>() }
    val currentItem = mediaList.getOrNull(pagerState.currentPage)
    val isFavorite = currentItem != null && favoriteUris.contains(currentItem.uri)

    // Inline Lightbox Video Playback
    var activeVideoUri by remember { mutableStateOf<Uri?>(null) }
    var isLightboxVideoPlaying by remember { mutableStateOf(false) }
    val lightboxPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                lightboxPlayer.stop()
                lightboxPlayer.release()
            }
        }
    }
    LaunchedEffect(pagerState.currentPage) {
        if (activeVideoUri != currentItem?.uri) {
            runCatching { lightboxPlayer.pause() }
            activeVideoUri = null
            isLightboxVideoPlaying = false
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        ConfigureDialogEdgeToEdge(isDark = true)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.96f))
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header: Index, Title, Favorite, Info, Share, Close
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "${pagerState.currentPage + 1} of ${mediaList.size}",
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = currentItem?.name ?: "Media",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Favorite Heart toggle (per item)
                        IconButton(
                            onClick = {
                                SoundManager.playTap(context)
                                currentItem?.uri?.let { favUri ->
                                    if (favoriteUris.contains(favUri)) {
                                        favoriteUris.remove(favUri)
                                    } else {
                                        favoriteUris.add(favUri)
                                    }
                                }
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                if (isFavorite) ChromaIcons.HeartFilled else Lucide.Heart,
                                contentDescription = "Favorite",
                                tint = if (isFavorite) Color(0xFFFF2D55) else Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        // Info Button (toggles Samsung Details sheet)
                        IconButton(
                            onClick = { showInfoSheet = !showInfoSheet },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Lucide.Info,
                                contentDescription = "Info",
                                tint = if (showInfoSheet) Color(0xFF0381FE) else Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        // Share Button
                        IconButton(
                            onClick = {
                                currentItem?.let { item ->
                                    coroutineScope.launch {
                                        MediaStoreHelper.shareMedia(context, item.uri.toString())
                                    }
                                }
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Lucide.Share2,
                                contentDescription = "Share",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // Close Button
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Lucide.X,
                                contentDescription = "Close",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // HorizontalPager for swipeable full-screen browsing
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) { page ->
                    val item = mediaList.getOrNull(page)
                    if (item != null) {
                        var zoomScale by remember { mutableFloatStateOf(1f) }
                        var zoomOffset by remember { mutableStateOf(Offset.Zero) }

                        val transformableState = rememberTransformableState { zoomChange, offsetChange, _ ->
                            zoomScale = (zoomScale * zoomChange).coerceIn(1f, 4.5f)
                            if (zoomScale > 1f) {
                                zoomOffset += offsetChange
                            } else {
                                zoomOffset = Offset.Zero
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onDoubleTap = {
                                            zoomScale = if (zoomScale > 1.2f) 1f else 2.5f
                                            zoomOffset = Offset.Zero
                                        }
                                    )
                                }
                                .transformable(state = transformableState),
                            contentAlignment = Alignment.Center
                        ) {
                            val isPlayingThisVideo = item.isVideo && activeVideoUri == item.uri && isLightboxVideoPlaying
                            if (item.isVideo && activeVideoUri == item.uri) {
                                AndroidView(
                                    factory = { ctx ->
                                        AspectRatioFrameLayout(ctx).apply {
                                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                            val tv = android.view.TextureView(ctx)
                                            addView(tv)
                                            tag = tv
                                        }
                                    },
                                    update = { frame ->
                                        val tv = frame.tag as? android.view.TextureView
                                        if (item.width > 0 && item.height > 0) {
                                            frame.setAspectRatio(item.width.toFloat() / item.height.toFloat())
                                        }
                                        if (tv != null) {
                                            lightboxPlayer.setVideoTextureView(tv)
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clickable {
                                            if (lightboxPlayer.isPlaying) {
                                                lightboxPlayer.pause()
                                                isLightboxVideoPlaying = false
                                            } else {
                                                lightboxPlayer.play()
                                                isLightboxVideoPlaying = true
                                            }
                                        }
                                )
                            } else {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(item.uri)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = item.name,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = zoomScale
                                            scaleY = zoomScale
                                            translationX = zoomOffset.x
                                            translationY = zoomOffset.y
                                        }
                                )
                            }

                            if (item.isVideo && !isPlayingThisVideo) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.62f))
                                        .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                        .clickable {
                                            SoundManager.playTap(context)
                                            if (activeVideoUri != item.uri) {
                                                activeVideoUri = item.uri
                                                lightboxPlayer.setMediaItem(MediaItem.fromUri(item.uri))
                                                lightboxPlayer.prepare()
                                            }
                                            lightboxPlayer.playWhenReady = true
                                            lightboxPlayer.play()
                                            isLightboxVideoPlaying = true
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Lucide.Play,
                                        contentDescription = "Play Video",
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Slide-Up Samsung Media Details Sheet
                AnimatedVisibility(
                    visible = showInfoSheet && currentItem != null,
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                ) {
                    currentItem?.let { item ->
                        SamsungMediaDetailsSheet(
                            item = item,
                            onDismiss = { showInfoSheet = false }
                        )
                    }
                }

                // Bottom Thumbnail Scrubber Strip
                if (mediaList.size > 1) {
                    val scrubberListState = rememberLazyListState()
                    LaunchedEffect(pagerState.currentPage) {
                        scrubberListState.animateScrollToItem(
                            (pagerState.currentPage - 2).coerceAtLeast(0)
                        )
                    }

                    LazyRow(
                        state = scrubberListState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp)
                    ) {
                        itemsIndexed(mediaList) { idx, thumbItem ->
                            val isCurrent = idx == pagerState.currentPage
                            val isItemSel = selectedUris.contains(thumbItem.uri)
                            Box(
                                modifier = Modifier
                                    .size(if (isCurrent) 44.dp else 36.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .border(
                                        width = if (isCurrent) 2.dp else if (isItemSel) 1.dp else 0.dp,
                                        color = if (isCurrent) Color(0xFF0381FE) else if (isItemSel) Color(0xFF34C759) else Color.Transparent,
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .clickable {
                                        coroutineScope.launch {
                                            pagerState.animateScrollToPage(idx)
                                        }
                                    }
                            ) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(thumbItem.uri)
                                        .size(Size(100, 100))
                                        .crossfade(false)
                                        .allowRgb565(true)
                                        .build(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (isItemSel) {
                                    val thumbOrder = selectedUris.indexOf(thumbItem.uri) + 1
                                    if (thumbOrder > 0) {
                                        GallerySelectionOrderBadge(
                                            orderNumber = thumbOrder,
                                            minSize = 16.dp,
                                            fontSize = 9.sp,
                                            borderWidth = 1.dp,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Action Row
                currentItem?.let { item ->
                    val isSelected = selectedUris.contains(item.uri)
                    val selectedOrder = if (isSelected) selectedUris.indexOf(item.uri) + 1 else 0
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { onToggleSelect(item) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSelected) Color(0xFF0381FE) else Color.White.copy(alpha = 0.2f)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(40.dp)
                        ) {
                            Icon(
                                Lucide.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isSelected && selectedOrder > 0) "Selected #$selectedOrder" else if (isSelected) "Selected" else "Select",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        }

                        Button(
                            onClick = { onDirectSelect(item) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0381FE)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(40.dp)
                        ) {
                            Icon(
                                Lucide.ArrowRight,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Next",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Shared numbered count badge used on gallery grid thumbnails, selection dock strips, and lightboxes.
 */
@Composable
internal fun GallerySelectionOrderBadge(
    orderNumber: Int,
    modifier: Modifier = Modifier,
    minSize: Dp = 22.dp,
    fontSize: TextUnit = 11.sp,
    borderWidth: Dp = 1.5.dp,
    badgeColor: Color = Color(0xFF0381FE),
    borderColor: Color = Color.White
) {
    val isMultiDigit = orderNumber >= 10
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = minSize, minHeight = minSize)
            .clip(CircleShape)
            .background(badgeColor)
            .border(borderWidth, borderColor, CircleShape)
            .padding(horizontal = if (isMultiDigit) 5.dp else 0.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "$orderNumber",
            color = Color.White,
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.Center,
            style = TextStyle(
                fontSize = fontSize,
                lineHeight = fontSize,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            )
        )
    }
}

/**
 * Concise permission card
 */
@Composable
private fun GalleryPermissionCard(
    onRequest: () -> Unit,
    onOpenSystemPicker: () -> Unit
) {
    val colors = LocalOscellionColors.current

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(32.dp)
        ) {
            Icon(
                Lucide.ShieldCheck,
                contentDescription = null,
                tint = Color(0xFF0381FE),
                modifier = Modifier.size(44.dp)
            )

            Text(
                text = "Media Access",
                color = colors.textMain,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Grant access to browse library",
                color = colors.textMuted,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(4.dp))

            OscellionPrimaryGradientButton(
                onClick = onRequest,
                height = 43.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Allow Access",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp
                )
            }

            OscellionSecondaryPillButton(
                onClick = onOpenSystemPicker,
                isDark = colors.isDark,
                height = 43.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    Lucide.FolderOpen,
                    contentDescription = null,
                    tint = Color(0xFF0064FA),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "System",
                    color = colors.textMain,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
            }
        }
    }
}

/**
 * Empty state component
 */
@Composable
private fun GalleryEmptyState(
    onOpenSystemPicker: () -> Unit
) {
    val colors = LocalOscellionColors.current

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(32.dp)
        ) {
            Icon(
                Lucide.Image,
                contentDescription = null,
                tint = colors.textMuted,
                modifier = Modifier.size(44.dp)
            )

            Text(
                text = "No Media",
                color = colors.textMain,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Try changing filters",
                color = colors.textMuted,
                fontSize = 12.5.sp
            )

            Spacer(Modifier.height(6.dp))

            OscellionSecondaryPillButton(
                onClick = onOpenSystemPicker,
                isDark = colors.isDark,
                height = 43.dp,
                modifier = Modifier.widthIn(min = 140.dp)
            ) {
                Icon(
                    Lucide.FolderOpen,
                    contentDescription = null,
                    tint = Color(0xFF0064FA),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "System",
                    color = colors.textMain,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}


/**
 * Right-Edge Smooth 120Hz Fast-Scroller Side Slider with Sub-Pixel Row Interpolation & Date Tooltip.
 * Lets users glide across thousands of photos & videos smoothly in a single swipe without row jumping.
 */
@Composable
private fun GallerySideFastScroller(
    gridState: LazyGridState,
    timelineLabels: List<String>,
    groupSizes: List<Int>,
    totalMediaCount: Int,
    useDateGrouping: Boolean,
    showCameraTile: Boolean,
    gridColumns: Int,
    bottomClearanceDp: Int,
    onScrubStateChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val totalCount = gridState.layoutInfo.totalItemsCount.coerceAtLeast(timelineLabels.size)
    if (totalCount <= gridColumns * 2) return

    val colors = LocalOscellionColors.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    var trackHeightPx by remember { mutableIntStateOf(0) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    var lastHapticLabel by remember { mutableStateOf("") }
    var showFullThumb by remember { mutableStateOf(true) }

    val layoutInfo = gridState.layoutInfo
    val viewportWidthPx = layoutInfo.viewportSize.width.toFloat().coerceAtLeast(300f)
    val viewportHeightPx = layoutInfo.viewportSize.height.toFloat().coerceAtLeast(trackHeightPx.toFloat().coerceAtLeast(400f))
    val gridSidePaddingPx = with(density) { 8.dp.toPx() }
    val gridSpacingPx = with(density) { 3.dp.toPx() }
    val mediaRowHeightPx = remember(viewportWidthPx, gridColumns, gridSidePaddingPx, gridSpacingPx) {
        val cols = gridColumns.coerceAtLeast(1)
        val cellSize = ((viewportWidthPx - gridSidePaddingPx - (gridSpacingPx * (cols - 1))) / cols).coerceAtLeast(40f)
        cellSize + gridSpacingPx
    }
    var measuredHeaderHeightPx by remember { mutableFloatStateOf(with(density) { 52.dp.toPx() }) }
    LaunchedEffect(layoutInfo.visibleItemsInfo, isScrubbing) {
        if (!isScrubbing) {
            val hdr = layoutInfo.visibleItemsInfo.firstOrNull { it.key.toString().startsWith("header_") }
            if (hdr != null && hdr.size.height > 0) {
                measuredHeaderHeightPx = hdr.size.height.toFloat() + gridSpacingPx
            }
        }
    }

    val topPaddingPx = with(density) { 4.dp.toPx() }
    val bottomPaddingPx = with(density) { (bottomClearanceDp + 12).dp.toPx() }

    val virtualLayout = remember(
        groupSizes,
        totalMediaCount,
        useDateGrouping,
        showCameraTile,
        gridColumns,
        mediaRowHeightPx,
        measuredHeaderHeightPx,
        viewportHeightPx,
        topPaddingPx,
        bottomPaddingPx
    ) {
        buildGalleryVirtualLayout(
            groupSizes = groupSizes,
            totalMediaCount = totalMediaCount,
            useDateGrouping = useDateGrouping,
            showCameraTile = showCameraTile,
            gridColumns = gridColumns,
            mediaRowHeightPx = mediaRowHeightPx,
            headerRowHeightPx = measuredHeaderHeightPx,
            viewportHeightPx = viewportHeightPx,
            topPaddingPx = topPaddingPx,
            bottomPaddingPx = bottomPaddingPx
        )
    }

    if (virtualLayout.maxScrollPx <= 1f) return

    val scrollFraction by remember(virtualLayout) {
        derivedStateOf {
            virtualLayout.computeScrollFraction(
                firstVisibleItemIndex = gridState.firstVisibleItemIndex,
                firstVisibleItemScrollOffset = gridState.firstVisibleItemScrollOffset
            )
        }
    }

    LaunchedEffect(gridState.isScrollInProgress, isScrubbing) {
        if (gridState.isScrollInProgress || isScrubbing) {
            showFullThumb = true
        } else {
            delay(1100L)
            showFullThumb = false
        }
    }

    // Drive grid scroll cleanly once per display frame (120Hz/60Hz) instead of launching per-move coroutines
    LaunchedEffect(isScrubbing, virtualLayout) {
        if (!isScrubbing) return@LaunchedEffect
        var lastItemIndex = -1
        var lastScrollOffset = -1
        while (isScrubbing) {
            withFrameNanos {
                // Synchronized frame tick
            }
            val target = virtualLayout.resolveTargetForFraction(scrubFraction)
            if (target.itemIndex != lastItemIndex || target.scrollOffsetPx != lastScrollOffset) {
                lastItemIndex = target.itemIndex
                lastScrollOffset = target.scrollOffsetPx
                gridState.scrollToItem(target.itemIndex, target.scrollOffsetPx)
            }
        }
    }

    val minThumbPx = with(density) { 42.dp.toPx() }
    val maxThumbPx = with(density) { 82.dp.toPx() }
    val thumbHeightPx = if (trackHeightPx > 0 && virtualLayout.totalContentHeightPx > 0f) {
        (trackHeightPx.toFloat() * (viewportHeightPx / virtualLayout.totalContentHeightPx))
            .coerceIn(minThumbPx, maxThumbPx)
    } else {
        minThumbPx
    }
    val travelPx = (trackHeightPx.toFloat() - thumbHeightPx).coerceAtLeast(1f)

    val latestTravelPx by rememberUpdatedState(travelPx)
    val latestThumbHeightPx by rememberUpdatedState(thumbHeightPx)
    val latestScrollFraction by rememberUpdatedState(scrollFraction)
    val latestTimelineLabels by rememberUpdatedState(timelineLabels)

    val activeFraction by remember {
        derivedStateOf { if (isScrubbing) scrubFraction else scrollFraction }
    }
    val currentItemIdx by remember(totalCount, timelineLabels) {
        derivedStateOf {
            (activeFraction * (totalCount - 1).coerceAtLeast(0))
                .roundToInt()
                .coerceIn(0, (timelineLabels.size - 1).coerceAtLeast(0))
        }
    }
    val activeDateLabel = timelineLabels.getOrNull(currentItemIdx).orEmpty()

    val handleWidth by animateDpAsState(
        targetValue = when {
            isScrubbing -> 24.dp
            showFullThumb -> 14.dp
            else -> 7.dp
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "sliderWidth"
    )
    val trackAlpha by animateFloatAsState(
        targetValue = if (isScrubbing) 0.35f else if (showFullThumb) 0.16f else 0.06f,
        animationSpec = tween(200),
        label = "sliderTrackAlpha"
    )
    val thumbAlpha by animateFloatAsState(
        targetValue = if (isScrubbing || showFullThumb) 1f else 0.58f,
        animationSpec = tween(220),
        label = "sliderThumbAlpha"
    )

    Box(
        modifier = modifier
            .fillMaxHeight()
            .padding(top = 8.dp, bottom = bottomClearanceDp.dp, end = 2.dp)
    ) {
        // Right-edge touch strip (keyed on Unit so layout updates mid-drag NEVER cancel active gesture)
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(38.dp)
                .onSizeChanged { trackHeightPx = it.height }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        val startTravel = latestTravelPx
                        val thumbH = latestThumbHeightPx
                        val currentThumbTop = latestScrollFraction * startTravel
                        val grabOffset = computeGalleryThumbGrabOffsetPx(
                            pointerY = down.position.y,
                            currentThumbTopPx = currentThumbTop,
                            thumbHeightPx = thumbH
                        )

                        isScrubbing = true
                        showFullThumb = true
                        onScrubStateChange(true)

                        fun updateFromY(yPx: Float) {
                            val frac = computeGalleryTrackFraction(
                                pointerY = yPx,
                                grabOffsetPx = grabOffset,
                                travelPx = latestTravelPx
                            )
                            scrubFraction = frac
                            val labels = latestTimelineLabels
                            if (labels.isNotEmpty()) {
                                val labelIdx = (frac * (labels.size - 1))
                                    .roundToInt()
                                    .coerceIn(0, labels.lastIndex)
                                val lbl = labels[labelIdx]
                                if (lbl.isNotBlank() && lbl != lastHapticLabel) {
                                    lastHapticLabel = lbl
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        }

                        updateFromY(down.position.y)

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            if (change.position != change.previousPosition) {
                                change.consume()
                                updateFromY(change.position.y)
                            }
                        }

                        isScrubbing = false
                        onScrubStateChange(false)
                    }
                }
        ) {
            // Subtle vertical track rail
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 3.dp)
                    .fillMaxHeight()
                    .width(if (isScrubbing) 5.dp else 3.dp)
                    .clip(CircleShape)
                    .background(colors.textMain.copy(alpha = trackAlpha))
            )

            // Draggable Thumb Pill (positioned directly in graphicsLayer for zero-recomposition 120Hz glide)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .graphicsLayer {
                        translationY = activeFraction * travelPx
                        alpha = thumbAlpha
                    }
                    .padding(end = 2.dp)
                    .width(handleWidth)
                    .height(with(density) { thumbHeightPx.toDp() })
                    .shadow(if (isScrubbing) 10.dp else 2.dp, CircleShape)
                    .clip(CircleShape)
                    .background(
                        if (isScrubbing) Color(0xFF0381FE)
                        else if (colors.isDark) Color(0xFFE5E5EA)
                        else Color(0xFF3A3A3C)
                    )
                    .border(
                        width = if (isScrubbing) 1.dp else 0.5.dp,
                        color = Color.White.copy(alpha = if (isScrubbing) 0.55f else 0.25f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isScrubbing || showFullThumb) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        repeat(3) {
                            Box(
                                modifier = Modifier
                                    .size(width = if (isScrubbing) 10.dp else 6.dp, height = 1.5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isScrubbing) Color.White
                                        else if (colors.isDark) Color(0xFF1C1C1E)
                                        else Color.White
                                    )
                            )
                        }
                    }
                }
            }
        }

        // Floating Date + Index Callout Bubble next to thumb while dragging
        AnimatedVisibility(
            visible = isScrubbing && activeDateLabel.isNotBlank(),
            enter = fadeIn(tween(80)) + scaleIn(initialScale = 0.86f),
            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.86f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .graphicsLayer {
                    translationY = ((activeFraction * travelPx) - 4f).coerceAtLeast(0f)
                }
                .padding(end = 38.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (colors.isDark) Color(0xF21C1C1E) else Color(0xF5FFFFFF),
                border = BorderStroke(0.75.dp, Color(0xFF0381FE).copy(alpha = 0.4f)),
                shadowElevation = 10.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Lucide.Calendar,
                        contentDescription = null,
                        tint = Color(0xFF0381FE),
                        modifier = Modifier.size(13.dp)
                    )
                    Column {
                        Text(
                            text = activeDateLabel,
                            color = colors.textMain,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${currentItemIdx + 1} / $totalCount",
                            color = colors.textMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

/**
 * Drop-in Dialog Presentation of the Unified Enhanced Oscellion Gallery.
 * Ideal for replacing raw OS pickers across Editors, Profile Settings, Stickers, Wallpapers, and Stories.
 */
@Composable
fun OscellionGalleryModal(
    isOpen: Boolean,
    title: String = "Choose Media",
    allowedMediaFilter: GalleryMediaTypeFilter = GalleryMediaTypeFilter.PHOTOS,
    lockMediaFilter: Boolean = (allowedMediaFilter != GalleryMediaTypeFilter.ALL),
    maxSelection: Int = 1,
    showCameraTile: Boolean = false,
    showCaptionInput: Boolean = false,
    singleTapImmediate: Boolean = (maxSelection == 1 && !showCaptionInput),
    showAlbumsTab: Boolean = true,
    submitLabel: String? = null,
    layoutMode: GalleryLayoutMode = GalleryLayoutMode.BOTTOM_SHEET,
    externalSelectedUris: List<Uri>? = null,
    onMediaItemClickOverride: ((GalleryMediaItem) -> Unit)? = null,
    onSystemPickerUriOverride: ((Uri) -> Unit)? = null,
    topSlotBar: (@Composable () -> Unit)? = null,
    customBottomBar: (@Composable () -> Unit)? = null,
    onLaunchCamera: (() -> Unit)? = null,
    onMediaSelected: (List<Uri>, String?) -> Unit,
    onDismiss: () -> Unit
) {
    if (!isOpen) return

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        ConfigureDialogEdgeToEdge(isDark = LocalOscellionColors.current.isDark)
        BackHandler { onDismiss() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (layoutMode == GalleryLayoutMode.BOTTOM_SHEET) Color.Transparent
                    else LocalOscellionColors.current.bg
                )
        ) {
            OscellionGalleryLayout(
                layoutMode = layoutMode,
                title = title,
                badgeText = "",
                maxSelection = maxSelection,
                allowedMediaFilter = allowedMediaFilter,
                lockMediaFilter = lockMediaFilter,
                singleTapImmediate = singleTapImmediate,
                submitLabel = submitLabel,
                showCameraTile = showCameraTile,
                showCaptionInput = showCaptionInput,
                showAlbumsTab = showAlbumsTab,
                externalSelectedUris = externalSelectedUris,
                onMediaItemClickOverride = onMediaItemClickOverride,
                onSystemPickerUriOverride = onSystemPickerUriOverride,
                topSlotBar = topSlotBar,
                customBottomBar = customBottomBar,
                onVideoSelected = { uri ->
                    onMediaSelected(listOf(uri), null)
                    onDismiss()
                },
                onPhotosSelected = { uris ->
                    if (uris.isNotEmpty()) {
                        onMediaSelected(uris, null)
                        onDismiss()
                    }
                },
                onSendMediaWithCaption = { uris, caption ->
                    if (uris.isNotEmpty()) {
                        onMediaSelected(uris, caption)
                        onDismiss()
                    }
                },
                onLaunchCamera = onLaunchCamera,
                onClose = onDismiss
            )
        }
    }
}

class OscellionGalleryLauncher(private val onOpen: () -> Unit) {
    operator fun invoke() = onOpen()
    fun launch() = onOpen()
    fun launch(@Suppress("UNUSED_PARAMETER") input: String) = onOpen()
    fun launch(@Suppress("UNUSED_PARAMETER") request: PickVisualMediaRequest) = onOpen()
}

/**
 * Ergonomic hook returning [OscellionGalleryLauncher] for picking a single image or video
 * using the enhanced Oscellion Gallery (with side fast-scroller & album tabs).
 */
@Composable
fun rememberOscellionMediaPicker(
    title: String = "Choose Photo",
    mediaFilter: GalleryMediaTypeFilter = GalleryMediaTypeFilter.PHOTOS,
    showCameraTile: Boolean = false,
    showAlbumsTab: Boolean = true,
    lockMediaFilter: Boolean = (mediaFilter != GalleryMediaTypeFilter.ALL),
    layoutMode: GalleryLayoutMode = GalleryLayoutMode.BOTTOM_SHEET,
    onLaunchCamera: (() -> Unit)? = null,
    onMediaPicked: (Uri) -> Unit
): OscellionGalleryLauncher {
    var isOpen by remember { mutableStateOf(false) }

    OscellionGalleryModal(
        isOpen = isOpen,
        title = title,
        allowedMediaFilter = mediaFilter,
        lockMediaFilter = lockMediaFilter,
        maxSelection = 1,
        singleTapImmediate = true,
        showCameraTile = showCameraTile,
        showCaptionInput = false,
        showAlbumsTab = showAlbumsTab,
        layoutMode = layoutMode,
        onLaunchCamera = onLaunchCamera,
        onMediaSelected = { uris, _ ->
            uris.firstOrNull()?.let(onMediaPicked)
        },
        onDismiss = { isOpen = false }
    )

    return remember { OscellionGalleryLauncher { isOpen = true } }
}

/**
 * Ergonomic hook returning [OscellionGalleryLauncher] for multi-selecting photos/videos
 * using the enhanced Oscellion Gallery (with side fast-scroller & selection dock).
 */
@Composable
fun rememberOscellionMultiMediaPicker(
    title: String = "Import Media",
    mediaFilter: GalleryMediaTypeFilter = GalleryMediaTypeFilter.ALL,
    maxSelection: Int = 20,
    showCameraTile: Boolean = false,
    showAlbumsTab: Boolean = true,
    showCaptionInput: Boolean = false,
    lockMediaFilter: Boolean = (mediaFilter != GalleryMediaTypeFilter.ALL),
    submitLabel: String? = "Import",
    layoutMode: GalleryLayoutMode = GalleryLayoutMode.BOTTOM_SHEET,
    onMediaPicked: (List<Uri>, String?) -> Unit
): OscellionGalleryLauncher {
    var isOpen by remember { mutableStateOf(false) }

    OscellionGalleryModal(
        isOpen = isOpen,
        title = title,
        allowedMediaFilter = mediaFilter,
        lockMediaFilter = lockMediaFilter,
        maxSelection = maxSelection,
        singleTapImmediate = false,
        showCameraTile = showCameraTile,
        showCaptionInput = showCaptionInput,
        showAlbumsTab = showAlbumsTab,
        submitLabel = submitLabel,
        layoutMode = layoutMode,
        onMediaSelected = { uris, caption ->
            if (uris.isNotEmpty()) {
                onMediaPicked(uris, caption)
            }
        },
        onDismiss = { isOpen = false }
    )

    return remember { OscellionGalleryLauncher { isOpen = true } }
}
