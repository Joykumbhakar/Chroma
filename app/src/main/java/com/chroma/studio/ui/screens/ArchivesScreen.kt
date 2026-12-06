package com.chroma.studio.ui.screens

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.chroma.studio.model.DiscoverPost
import com.chroma.studio.ui.components.ConfigureDialogEdgeToEdge
import com.chroma.studio.ui.components.IosAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.chroma.studio.data.FlashRepository
import com.chroma.studio.data.StoryRepository
import com.chroma.studio.data.WorkRepository
import com.chroma.studio.model.FlashVideo
import com.chroma.studio.model.Story
import com.chroma.studio.ui.components.OneUiCollapsingHeaderLayout
import com.chroma.studio.ui.components.OscellionLoadingSpinner
import com.chroma.studio.ui.components.ToastManager
import com.chroma.studio.ui.graphics3d.Apple3DGraphicIcon
import com.chroma.studio.ui.graphics3d.Apple3DGraphicId
import com.chroma.studio.ui.theme.LocalOscellionColors
import com.chroma.studio.viewmodel.DiscoverViewModel
import com.composables.icons.lucide.ArchiveRestore
import com.composables.icons.lucide.Film
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Play
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.X
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArchivesScreen(
    userId: String,
    discoverVm: DiscoverViewModel,
    repository: WorkRepository,
    onBack: () -> Unit,
    onRequireLogin: () -> Unit,
    onOpenProfile: (String) -> Unit = {},
    onOpenPost: (String) -> Unit = {},
    onOpenFlash: (String) -> Unit = {},
    onDownloadWork: (DiscoverPost) -> Unit = {},
    onRemixWork: (DiscoverPost) -> Unit = {}
) {
    val colors = LocalOscellionColors.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val archivedWorks by discoverVm.archivedWorks.collectAsState()
    val isWorksLoading by discoverVm.isLoading.collectAsState()
    val likedWorkIds by discoverVm.likedWorkIds.collectAsState()
    val currentUserId = FirebaseAuth.getInstance().currentUser?.uid

    val flashRepo = remember { FlashRepository() }
    val storyRepo = remember { StoryRepository() }
    val videoTemplateRepo = remember { com.chroma.studio.data.VideoTemplateRepository.getInstance() }
    val storyTemplateRepo = remember { com.chroma.studio.data.StoryTemplateRepository.getInstance() }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Works, 1 = Flashes, 2 = Stories, 3 = Templates
    var archivedFlashes by remember { mutableStateOf<List<FlashVideo>>(emptyList()) }
    var isFlashesLoading by remember { mutableStateOf(false) }

    var archivedStories by remember { mutableStateOf<List<Story>>(emptyList()) }
    var isStoriesLoading by remember { mutableStateOf(false) }

    var userVideoTemplates by remember { mutableStateOf<List<com.chroma.studio.model.VideoTemplateRecord>>(emptyList()) }
    var savedVideoTemplates by remember { mutableStateOf<List<com.chroma.studio.model.VideoTemplateRecord>>(emptyList()) }
    var userStoryTemplates by remember { mutableStateOf<List<com.chroma.studio.data.StoryTemplateRecord>>(emptyList()) }
    var isTemplatesLoading by remember { mutableStateOf(false) }
    var pendingDeleteVideoTemplate by remember { mutableStateOf<com.chroma.studio.model.VideoTemplateRecord?>(null) }
    var pendingDeleteStoryTemplate by remember { mutableStateOf<com.chroma.studio.data.StoryTemplateRecord?>(null) }

    var previewStory by remember { mutableStateOf<Story?>(null) }
    var pendingDeleteStory by remember { mutableStateOf<Story?>(null) }
    var pendingDeleteFlash by remember { mutableStateOf<FlashVideo?>(null) }

    LaunchedEffect(userId) {
        discoverVm.loadArchivedWorks(userId)
        isFlashesLoading = true
        archivedFlashes = runCatching { flashRepo.getArchivedFlashesByUser(userId) }.getOrDefault(emptyList())
        isFlashesLoading = false

        isStoriesLoading = true
        archivedStories = runCatching { storyRepo.fetchUserStoryArchive(userId) }.getOrDefault(emptyList())
        isStoriesLoading = false

        isTemplatesLoading = true
        userVideoTemplates = runCatching { videoTemplateRepo.loadUserTemplates(userId) }.getOrDefault(emptyList())
        savedVideoTemplates = runCatching { videoTemplateRepo.loadSavedTemplates(userId) }.getOrDefault(emptyList())
        userStoryTemplates = runCatching { storyTemplateRepo.loadUserStoryTemplates(userId) }.getOrDefault(emptyList())
        isTemplatesLoading = false
    }

    val templatesCount = (userVideoTemplates.map { it.id } + savedVideoTemplates.map { it.id }).distinct().size + userStoryTemplates.size
    val totalCount = archivedWorks.size + archivedFlashes.size + archivedStories.size + templatesCount

    OneUiCollapsingHeaderLayout(
        title = "Archives",
        subtitle = "$totalCount archived & template items",
        onBack = onBack
    ) { _ ->
        Column(modifier = Modifier.fillMaxSize()) {
            // Apple HIG Sliding Segmented Control
            ArchiveSegmentedControl(
                selectedIndex = selectedTab,
                counts = listOf(archivedWorks.size, archivedFlashes.size, archivedStories.size, templatesCount),
                onSelect = { selectedTab = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "archive_tab_content",
                modifier = Modifier.weight(1f)
            ) { tab ->
                when (tab) {
                    0 -> {
                        if (isWorksLoading && archivedWorks.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                OscellionLoadingSpinner(
                                    modifier = Modifier.align(Alignment.Center),
                                    color = colors.primary
                                )
                            }
                        } else if (archivedWorks.isEmpty()) {
                            ArchiveEmptyState(
                                title = "No Archived Works",
                                subtitle = "Posts and studio works you archive stay privately stored here."
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(vertical = 8.dp)
                            ) {
                                items(archivedWorks, key = { it.id }) { work ->
                                    FeedPostCard(
                                        work = work,
                                        isLiked = likedWorkIds.contains(work.id),
                                        repository = repository,
                                        onRequireLogin = onRequireLogin,
                                        onLikeClick = {
                                            if (currentUserId != null) discoverVm.toggleLike(work.id, currentUserId)
                                            else onRequireLogin()
                                        },
                                        onForceLike = {
                                            if (currentUserId != null) discoverVm.toggleLike(work.id, currentUserId, forceLike = true)
                                            else onRequireLogin()
                                        },
                                        onAuthorClick = { uid -> onOpenProfile(uid) },
                                        onDownloadClick = {
                                            if (currentUserId != null) {
                                                discoverVm.trackDownload(work.id)
                                                onDownloadWork(work)
                                            } else {
                                                onRequireLogin()
                                            }
                                        },
                                        onRemixWork = {
                                            if (currentUserId != null) {
                                                discoverVm.trackRemix(work.id)
                                                onRemixWork(work)
                                            } else {
                                                onRequireLogin()
                                            }
                                        },
                                        onRemixClick = {
                                            if (currentUserId != null) {
                                                discoverVm.trackRemix(work.id)
                                                onRemixWork(work)
                                            } else {
                                                onRequireLogin()
                                            }
                                        },
                                        onDeleteWork = { workId -> discoverVm.deleteWork(workId) },
                                        onArchiveWork = { workId ->
                                            discoverVm.unarchiveWork(workId, userId)
                                            ToastManager.showToast("Restored to profile")
                                        },
                                        onEditWork = { workId, title, desc -> discoverVm.updateWork(workId, title, desc) },
                                        onNavigateToOriginal = { _, _ -> onOpenPost(work.id) }
                                    )
                                }
                            }
                        }
                    }

                    1 -> {
                        if (isFlashesLoading && archivedFlashes.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                OscellionLoadingSpinner(
                                    modifier = Modifier.align(Alignment.Center),
                                    color = colors.primary
                                )
                            }
                        } else if (archivedFlashes.isEmpty()) {
                            ArchiveEmptyState(
                                title = "No Archived Flashes",
                                subtitle = "Short Flash clips you archive can be restored or removed anytime."
                            )
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                contentPadding = PaddingValues(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(archivedFlashes, key = { it.id }) { flash ->
                                    ArchivedFlashCard(
                                        flash = flash,
                                        onOpen = { onOpenFlash(flash.id) },
                                        onRestore = {
                                            scope.launch {
                                                val ok = flashRepo.archiveFlash(flash.id, false)
                                                if (ok) {
                                                    archivedFlashes = archivedFlashes.filterNot { it.id == flash.id }
                                                    ToastManager.showToast("Flash restored")
                                                } else {
                                                    ToastManager.showToast("Could not restore Flash")
                                                }
                                            }
                                        },
                                        onDelete = { pendingDeleteFlash = flash }
                                    )
                                }
                            }
                        }
                    }

                    2 -> {
                        if (isStoriesLoading && archivedStories.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                OscellionLoadingSpinner(
                                    modifier = Modifier.align(Alignment.Center),
                                    color = colors.primary
                                )
                            }
                        } else if (archivedStories.isEmpty()) {
                            ArchiveEmptyState(
                                title = "No Archived Stories",
                                subtitle = "Expired stories from your timeline appear automatically in this vault."
                            )
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(3),
                                contentPadding = PaddingValues(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(archivedStories, key = { it.id }) { story ->
                                    ArchivedStoryTile(
                                        story = story,
                                        onClick = { previewStory = story }
                                    )
                                }
                            }
                        }
                    }
                    3 -> {
                        val mergedVideoTemplates = remember(userVideoTemplates, savedVideoTemplates) {
                            (userVideoTemplates + savedVideoTemplates).distinctBy { it.id }
                        }
                        if (isTemplatesLoading && mergedVideoTemplates.isEmpty() && userStoryTemplates.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                OscellionLoadingSpinner(
                                    modifier = Modifier.align(Alignment.Center),
                                    color = colors.primary
                                )
                            }
                        } else if (mergedVideoTemplates.isEmpty() && userStoryTemplates.isEmpty()) {
                            ArchiveEmptyState(
                                title = "No Templates Yet",
                                subtitle = "Templates you publish or save will appear here for quick reuse or management."
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(mergedVideoTemplates, key = { "arch_vtpl_${it.id}" }) { tpl ->
                                    val isOwned = tpl.creatorId == currentUserId
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(colors.cardSurface)
                                            .border(0.75.dp, colors.cardBorderSubtle, RoundedCornerShape(16.dp))
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(width = 48.dp, height = 72.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(colors.inputBg)
                                        ) {
                                            if (tpl.previewImageUrl.isNotBlank()) {
                                                AsyncImage(
                                                    model = tpl.previewImageUrl,
                                                    contentDescription = tpl.title,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(tpl.title, color = colors.textMain, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("Video Template · ${tpl.slotCount} clips · ${tpl.useCount} uses", color = colors.textMuted, fontSize = 11.5.sp)
                                            if (tpl.creatorId == "local_creator") {
                                                Text("Local draft", color = colors.primary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                        if (isOwned) {
                                            IconButton(onClick = { pendingDeleteVideoTemplate = tpl }) {
                                                Icon(Lucide.Trash2, contentDescription = "Delete template", tint = Color(0xFFFF3B30), modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                                items(userStoryTemplates, key = { "arch_stpl_${it.id}" }) { stpl ->
                                    val isOwned = stpl.creatorId == currentUserId
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(colors.cardSurface)
                                            .border(0.75.dp, colors.cardBorderSubtle, RoundedCornerShape(16.dp))
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(width = 48.dp, height = 72.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(colors.inputBg)
                                        ) {
                                            if (stpl.previewImageUrl.isNotBlank()) {
                                                AsyncImage(
                                                    model = stpl.previewImageUrl,
                                                    contentDescription = stpl.title,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(stpl.title, color = colors.textMain, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("Story Template · ${stpl.category} · ${stpl.useCount} uses", color = colors.textMuted, fontSize = 11.5.sp)
                                        }
                                        if (isOwned) {
                                            IconButton(onClick = { pendingDeleteStoryTemplate = stpl }) {
                                                Icon(Lucide.Trash2, contentDescription = "Delete story template", tint = Color(0xFFFF3B30), modifier = Modifier.size(18.dp))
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
    }

    // Story Preview Modal
    previewStory?.let { story ->
        Dialog(onDismissRequest = { previewStory = null }) {
            ConfigureDialogEdgeToEdge(isDark = colors.isDark)
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.cardSurfaceElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(0.75.dp, colors.cardBorderSubtle, RoundedCornerShape(24.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = DateFormat.format("MMM d, yyyy · h:mm a", Date(story.timestamp)).toString(),
                            color = colors.textMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        IconButton(onClick = { previewStory = null }, modifier = Modifier.size(32.dp)) {
                            Icon(Lucide.X, contentDescription = "Close", tint = colors.textMain, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(9f / 14f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF1C1C22), Color(0xFF2C2C35))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (story.mediaUrl.isNotBlank()) {
                            AsyncImage(
                                model = story.mediaUrl,
                                contentDescription = "Archived Story",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        if (story.textContent.isNotBlank()) {
                            Text(
                                text = story.textContent,
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .padding(16.dp)
                                    .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(0xFFFF3B30).copy(alpha = 0.14f))
                                .clickable {
                                    pendingDeleteStory = story
                                    previewStory = null
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Lucide.Trash2,
                                contentDescription = null,
                                tint = Color(0xFFFF3B30),
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Delete Story",
                                color = Color(0xFFFF3B30),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDeleteVideoTemplate?.let { tpl ->
        IosAlertDialog(
            title = "Delete Video Template?",
            message = "\"${tpl.title}\" will be removed permanently.",
            confirmText = "Delete",
            onConfirm = {
                val targetId = tpl.id
                pendingDeleteVideoTemplate = null
                scope.launch {
                    videoTemplateRepo.deleteTemplate(context, targetId).onSuccess {
                        userVideoTemplates = userVideoTemplates.filterNot { it.id == targetId }
                        savedVideoTemplates = savedVideoTemplates.filterNot { it.id == targetId }
                        ToastManager.showToast("Template deleted")
                    }.onFailure { err ->
                        ToastManager.showToast(err.message ?: "Failed to delete template")
                    }
                }
            },
            dismissText = "Cancel",
            onDismiss = { pendingDeleteVideoTemplate = null },
            isDestructive = true
        )
    }

    pendingDeleteStoryTemplate?.let { stpl ->
        IosAlertDialog(
            title = "Delete Story Template?",
            message = "\"${stpl.title}\" will be removed permanently.",
            confirmText = "Delete",
            onConfirm = {
                val targetId = stpl.id
                pendingDeleteStoryTemplate = null
                scope.launch {
                    storyTemplateRepo.deleteStoryTemplate(context, targetId).onSuccess {
                        userStoryTemplates = userStoryTemplates.filterNot { it.id == targetId }
                        ToastManager.showToast("Story template deleted")
                    }.onFailure { err ->
                        ToastManager.showToast(err.message ?: "Failed to delete story template")
                    }
                }
            },
            dismissText = "Cancel",
            onDismiss = { pendingDeleteStoryTemplate = null },
            isDestructive = true
        )
    }

    pendingDeleteStory?.let { story ->
        IosAlertDialog(
            title = "Delete Archived Story?",
            message = "This permanently removes the story from your archive.",
            confirmText = "Delete",
            onConfirm = {
                val targetId = story.id
                pendingDeleteStory = null
                scope.launch {
                    runCatching { storyRepo.deleteStory(targetId) }
                    archivedStories = archivedStories.filterNot { it.id == targetId }
                    ToastManager.showToast("Story deleted")
                }
            },
            dismissText = "Cancel",
            onDismiss = { pendingDeleteStory = null },
            isDestructive = true
        )
    }

    pendingDeleteFlash?.let { flash ->
        IosAlertDialog(
            title = "Delete Flash?",
            message = "This permanently deletes the archived Flash video.",
            confirmText = "Delete",
            onConfirm = {
                val targetId = flash.id
                pendingDeleteFlash = null
                scope.launch {
                    val ok = flashRepo.deleteFlash(targetId)
                    if (ok) {
                        archivedFlashes = archivedFlashes.filterNot { it.id == targetId }
                        ToastManager.showToast("Flash deleted")
                    }
                }
            },
            dismissText = "Cancel",
            onDismiss = { pendingDeleteFlash = null },
            isDestructive = true
        )
    }
}

@Composable
private fun ArchiveSegmentedControl(
    selectedIndex: Int,
    counts: List<Int>,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalOscellionColors.current
    val labels = listOf("Works", "Flashes", "Stories", "Templates")

    BoxWithConstraints(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.inputBg)
            .padding(3.dp)
    ) {
        val segmentWidth = maxWidth / labels.size
        val thumbOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "archive_segment_thumb"
        )

        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .shadow(2.dp, RoundedCornerShape(11.dp), spotColor = Color.Black.copy(alpha = 0.10f))
                .clip(RoundedCornerShape(11.dp))
                .background(colors.cardSurfaceElevated)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            labels.forEachIndexed { idx, label ->
                val isSelected = idx == selectedIndex
                val count = counts.getOrElse(idx) { 0 }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(11.dp))
                        .clickable { onSelect(idx) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (count > 0) "$label · $count" else label,
                        color = if (isSelected) colors.textMain else colors.textMuted,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ArchivedFlashCard(
    flash: FlashVideo,
    onOpen: () -> Unit,
    onRestore: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalOscellionColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.cardSurface)
            .border(0.75.dp, colors.cardBorderSubtle, RoundedCornerShape(18.dp))
            .clickable(onClick = onOpen)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(9f / 12f)
                .background(colors.inputBg)
        ) {
            if (flash.thumbnailUrl.isNotBlank()) {
                AsyncImage(
                    model = flash.thumbnailUrl,
                    contentDescription = flash.caption.ifBlank { "Archived Flash" },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Lucide.Film,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier
                        .size(28.dp)
                        .align(Alignment.Center)
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.48f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Lucide.Play,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
            }
        }

        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = flash.caption.ifBlank { "Untitled Flash" },
                color = colors.textMain,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.primary.copy(alpha = 0.12f))
                        .clickable(onClick = onRestore)
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Lucide.ArchiveRestore,
                        contentDescription = "Restore",
                        tint = colors.primary,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Restore",
                        color = colors.primary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Lucide.Trash2,
                        contentDescription = "Delete",
                        tint = Color(0xFFFF3B30),
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ArchivedStoryTile(
    story: Story,
    onClick: () -> Unit
) {
    val colors = LocalOscellionColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(9f / 15f)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    listOf(colors.inputBg, colors.cardSurface)
                )
            )
            .border(0.75.dp, colors.cardBorderSubtle, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        if (story.mediaUrl.isNotBlank()) {
            AsyncImage(
                model = story.mediaUrl,
                contentDescription = "Archived Story",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (story.textContent.isNotBlank()) {
            Text(
                text = story.textContent,
                color = colors.textMain,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(8.dp)
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(6.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.Black.copy(alpha = 0.56f))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(
                text = DateFormat.format("MMM d", Date(story.timestamp)).toString(),
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun ArchiveEmptyState(
    title: String,
    subtitle: String
) {
    val colors = LocalOscellionColors.current
    var isIconOpen by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Apple3DGraphicIcon(
                id = Apple3DGraphicId.ARCHIVE_BOX,
                isOpen = isIconOpen,
                onClick = { isIconOpen = !isIconOpen },
                modifier = Modifier.size(110.dp)
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = title,
                color = colors.textMain,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                color = colors.textMuted,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}
