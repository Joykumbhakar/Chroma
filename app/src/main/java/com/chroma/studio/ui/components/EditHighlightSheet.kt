package com.chroma.studio.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.chroma.studio.model.StoryHighlight
import com.chroma.studio.ui.theme.LocalOscellionColors
import com.chroma.studio.viewmodel.StoryViewModel
import com.composables.icons.lucide.Camera
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Image
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Sparkles
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.X
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditHighlightSheet(
    highlight: StoryHighlight,
    storyViewModel: StoryViewModel,
    onDismiss: () -> Unit,
    onHighlightUpdated: () -> Unit = {},
    onHighlightDeleted: () -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val oscellionColors = LocalOscellionColors.current
    val isDark = oscellionColors.isDark

    val brandBlue = Color(0xFF0A84FF)
    val sheetBg = if (isDark) Color(0xFF0E1015) else Color(0xFFFFFFFF)
    val surfaceElevated = if (isDark) Color(0xFF171A21) else Color(0xFFF3F5F9)
    val inkPrimary = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val inkMuted = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
    val hairline = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF0F172A).copy(alpha = 0.08f)

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val currentUid = remember { FirebaseAuth.getInstance().currentUser?.uid ?: "" }
    val archiveStories by storyViewModel.storyArchive.collectAsState()

    var highlightTitle by remember { mutableStateOf(highlight.title) }
    var selectedCoverUrl by remember { mutableStateOf(highlight.coverUrl) }
    val activeStoryIds = remember { mutableStateListOf<String>().apply { addAll(highlight.storyIds) } }
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Selected, 1: Archive
    var showCoverPicker by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    LaunchedEffect(currentUid) {
        if (currentUid.isNotBlank()) {
            storyViewModel.loadStoryArchive(currentUid)
        }
    }

    val archiveMap = remember(archiveStories) { archiveStories.associateBy { it.id } }
    val selectedStories = remember(activeStoryIds.toList(), archiveMap) {
        activeStoryIds.mapNotNull { archiveMap[it] }
    }
    val coverCandidates = remember(selectedStories, archiveStories) {
        (selectedStories + archiveStories)
            .distinctBy { it.id }
            .filter { it.mediaUrl.isNotBlank() && it.mediaUrl != "text:story" }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Color.White.copy(alpha = 0.24f) else Color(0xFFCBD5E1))
            )
        },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        windowInsets = WindowInsets(0.dp)
    ) {
        ConfigureDialogEdgeToEdge(isDark = isDark, isBottomSheet = true)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .padding(horizontal = 18.dp)
                .navigationBarsPadding()
        ) {
            // Top Navigation Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(surfaceElevated)
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Lucide.X,
                        contentDescription = "Cancel",
                        tint = inkPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Edit Highlight",
                        color = inkPrimary,
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.2).sp
                    )
                    Text(
                        text = "${activeStoryIds.size} ${if (activeStoryIds.size == 1) "story" else "stories"}",
                        color = inkMuted,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                val canSave = !isSaving && activeStoryIds.isNotEmpty()
                val saveBg by animateColorAsState(
                    targetValue = if (canSave) brandBlue else surfaceElevated,
                    animationSpec = tween(180),
                    label = "saveBtnBg"
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(saveBg)
                        .clickable(enabled = canSave) {
                            val title = highlightTitle.trim().ifBlank { "Highlights" }
                            val resolvedCover = selectedCoverUrl.ifBlank {
                                coverCandidates.firstOrNull()?.mediaUrl.orEmpty()
                            }
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            isSaving = true
                            storyViewModel.updateHighlight(
                                highlightId = highlight.id,
                                title = title,
                                coverUrl = resolvedCover,
                                storyIds = activeStoryIds.toList()
                            ) { success ->
                                isSaving = false
                                if (success) {
                                    ToastManager.showToast("Highlight updated ✨")
                                    onHighlightUpdated()
                                    coroutineScope.launch {
                                        delay(180)
                                        onDismiss()
                                    }
                                } else {
                                    ToastManager.showToast("Failed to update highlight")
                                }
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(15.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = "Save",
                            color = if (canSave) Color.White else inkMuted,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Cover Preview + Title Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(surfaceElevated)
                    .border(0.75.dp, hairline, RoundedCornerShape(20.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showCoverPicker = !showCoverPicker
                    }
                ) {
                    Box(
                        modifier = Modifier.size(68.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .border(
                                    width = 2.dp,
                                    brush = Brush.linearGradient(
                                        listOf(brandBlue, Color(0xFF38BDF8))
                                    ),
                                    shape = CircleShape
                                )
                                .padding(3.dp)
                                .clip(CircleShape)
                                .background(if (isDark) Color(0xFF222631) else Color(0xFFE2E8F0)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selectedCoverUrl.isNotBlank()) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(selectedCoverUrl)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = "Highlight Cover",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Lucide.Image,
                                    contentDescription = null,
                                    tint = inkMuted,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(brandBlue)
                                .border(2.dp, surfaceElevated, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Lucide.Camera,
                                contentDescription = "Change Cover",
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    Text(
                        text = if (showCoverPicker) "Hide Covers" else "Edit Cover",
                        color = brandBlue,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "TITLE",
                            color = inkMuted,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        )
                        Text(
                            text = "${highlightTitle.length}/24",
                            color = inkMuted.copy(alpha = 0.75f),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(Modifier.height(6.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(sheetBg)
                            .border(1.dp, hairline, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 11.dp)
                    ) {
                        if (highlightTitle.isEmpty()) {
                            Text(
                                text = "Highlight name...",
                                color = inkMuted.copy(alpha = 0.6f),
                                fontSize = 15.sp
                            )
                        }
                        BasicTextField(
                            value = highlightTitle,
                            onValueChange = { highlightTitle = it.take(24) },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = inkPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            cursorBrush = SolidColor(brandBlue),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Expandable Cover Picker Strip
            AnimatedVisibility(
                visible = showCoverPicker && coverCandidates.isNotEmpty(),
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                ) {
                    Text(
                        text = "Choose Cover Photo",
                        color = inkMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp)
                    ) {
                        items(coverCandidates, key = { "cover_${it.id}" }) { storyItem ->
                            val isCurrentCover = selectedCoverUrl == storyItem.mediaUrl
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(
                                        width = if (isCurrentCover) 2.5.dp else 1.dp,
                                        color = if (isCurrentCover) brandBlue else hairline,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedCoverUrl = storyItem.mediaUrl
                                    }
                            ) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(storyItem.mediaUrl)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (isCurrentCover) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(4.dp)
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(brandBlue),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Lucide.Check,
                                            contentDescription = "Selected Cover",
                                            tint = Color.White,
                                            modifier = Modifier.size(10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Pill Segmented Control: "Selected (N)" vs "Stories / Archive"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(surfaceElevated)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    0 to "Selected (${activeStoryIds.size})",
                    1 to "Archive (${archiveStories.size})"
                ).forEach { (tabIdx, label) ->
                    val isTabSelected = selectedTab == tabIdx
                    val tabBg by animateColorAsState(
                        targetValue = if (isTabSelected) sheetBg else Color.Transparent,
                        animationSpec = tween(180),
                        label = "highlightTabBg"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(tabBg)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedTab = tabIdx
                            }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = 13.sp,
                            fontWeight = if (isTabSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isTabSelected) inkPrimary else inkMuted
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Stories Grid
            val storiesForGrid = if (selectedTab == 0) selectedStories else archiveStories

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (storiesForGrid.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(surfaceElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Lucide.Sparkles,
                                contentDescription = null,
                                tint = inkMuted,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = if (selectedTab == 0) "No stories selected" else "Your story archive is empty",
                            color = inkPrimary,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (selectedTab == 0) "Switch to Archive to add stories to this highlight." else "Posted stories are automatically saved here.",
                            color = inkMuted,
                            fontSize = 12.5.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(bottom = 14.dp)
                    ) {
                        items(storiesForGrid, key = { it.id }) { storyItem ->
                            val selectedIndex = activeStoryIds.indexOf(storyItem.id)
                            val isSelected = selectedIndex >= 0
                            val isCurrentCover = storyItem.mediaUrl.isNotBlank() && selectedCoverUrl == storyItem.mediaUrl
                            val tileScale by animateFloatAsState(
                                targetValue = if (isSelected) 0.97f else 1f,
                                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                                label = "storyTileScale"
                            )

                            Box(
                                modifier = Modifier
                                    .aspectRatio(0.70f)
                                    .scale(tileScale)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(surfaceElevated)
                                    .border(
                                        width = if (isSelected) 2.dp else 0.5.dp,
                                        color = if (isSelected) brandBlue else hairline,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (isSelected) {
                                            activeStoryIds.remove(storyItem.id)
                                        } else {
                                            activeStoryIds.add(storyItem.id)
                                            if (selectedCoverUrl.isBlank() && storyItem.mediaUrl.isNotBlank() && storyItem.mediaUrl != "text:story") {
                                                selectedCoverUrl = storyItem.mediaUrl
                                            }
                                        }
                                    }
                            ) {
                                if (storyItem.mediaUrl.isNotBlank() && storyItem.mediaUrl != "text:story") {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(storyItem.mediaUrl)
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(Color(0xFF0284C7), Color(0xFF4F46E5))
                                                )
                                            )
                                            .padding(8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = storyItem.textContent.ifBlank { "Text Story" },
                                            color = Color.White,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            textAlign = TextAlign.Center,
                                            maxLines = 4,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                // Top-right order / check badge
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .size(23.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) brandBlue
                                            else Color.Black.copy(alpha = 0.40f)
                                        )
                                        .border(
                                            width = 1.25.dp,
                                            color = Color.White.copy(alpha = if (isSelected) 1f else 0.75f),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Text(
                                            text = "${selectedIndex + 1}",
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                // Cover pill badge if this story is the highlight cover
                                if (isCurrentCover) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(6.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.68f))
                                            .padding(horizontal = 7.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = "Cover",
                                            color = Color.White,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = hairline, thickness = 0.75.dp)

            Spacer(Modifier.height(10.dp))

            // Destructive Delete Highlight Action Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFFF453A).copy(alpha = if (isDark) 0.14f else 0.09f))
                    .border(
                        width = 0.75.dp,
                        color = Color(0xFFFF453A).copy(alpha = 0.25f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        showDeleteConfirmDialog = true
                    }
                    .padding(vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Lucide.Trash2,
                    contentDescription = "Delete",
                    tint = Color(0xFFFF453A),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Delete Highlight",
                    color = Color(0xFFFF453A),
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(Modifier.height(10.dp))

            if (showDeleteConfirmDialog) {
                IosAlertDialog(
                    title = "Delete Highlight?",
                    message = "This will remove the highlight from your profile. All stories will still remain saved in your archive.",
                    confirmText = "Delete",
                    isDestructive = true,
                    onConfirm = {
                        showDeleteConfirmDialog = false
                        storyViewModel.deleteHighlight(highlight.id) { success ->
                            if (success) {
                                ToastManager.showToast("Highlight deleted")
                                onHighlightDeleted()
                                onDismiss()
                            } else {
                                ToastManager.showToast("Failed to delete highlight")
                            }
                        }
                    },
                    dismissText = "Cancel",
                    onDismiss = { showDeleteConfirmDialog = false }
                )
            }
        }
    }
}
