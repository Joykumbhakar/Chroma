package com.chroma.studio.chat.ui.components

import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.foundation.lazy.rememberLazyListState
import com.chroma.studio.chat.data.HiddenChatSecurityManager
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.gestures.detectTapGestures


import com.chroma.studio.ui.components.VerifiedBadge

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import com.chroma.studio.ui.components.AppleChatGraphic
import com.chroma.studio.ui.components.AppleEmptyStateView
import com.chroma.studio.ui.components.rememberAppleGraphicAnimationState
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.chroma.studio.R
import com.chroma.studio.chat.data.ChatConversation
import com.chroma.studio.chat.data.ChatMessage
import com.chroma.studio.chat.data.Story
import com.chroma.studio.chat.data.User
import com.chroma.studio.chat.sound.SoundManager
import com.chroma.studio.ui.components.LiquidGlassCheckbox
import com.chroma.studio.chat.ui.theme.LocalChatColors
import com.chroma.studio.chat.ui.theme.StoryGradient
import com.chroma.studio.ui.components.getAvatarPresetDrawableRes
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.chroma.studio.ui.components.StoriesSection
import com.chroma.studio.model.UserStoryGroup

/**
 * Flagship Apple iOS 18 Conversations & Stories Screen.
 * Implements native SF Pro typography scale, iOS Large Title navigation,
 * native UISegmentedControl, crisp message status ticks (sent, delivered, seen),
 * and pixel-perfect search bar with inset hairline dividers.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ConversationsScreen(
    title: String = "Messages",
    navigationIcon: (@Composable () -> Unit)? = null,
    currentUser: User,
    stories: List<Story> = emptyList(),
    storyGroups: List<UserStoryGroup> = emptyList(),
    hasMyStory: Boolean = false,
    isUploadingStory: Boolean = false,
    isUploadFailed: Boolean = false,
    isLoadingStories: Boolean = false,
    onRetryUpload: (() -> Unit)? = null,
    onMyStoryClick: (() -> Unit)? = null,
    onStoryGroupClick: ((Int) -> Unit)? = null,
    chats: List<ChatConversation>,
    activeTab: String,
    onTabSelected: (String) -> Unit,
    searchQuery: String,
    onSearchQueryChanged: (String) -> Unit,
    onChatSelected: (String) -> Unit,
    onStoryClick: (Story) -> Unit,
    onAddStoryClick: () -> Unit,
    onNewMessageClick: () -> Unit,
    onOpenAppearanceSettings: () -> Unit,
    onUserProfileClick: () -> Unit = {},
    onStartCall: (ChatConversation, String) -> Unit = { _, _ -> },
    pinnedChatIds: Set<String> = emptySet(),
    lockedChatIds: Set<String> = emptySet(),
    draftsByRoom: Map<String, String> = emptyMap(),
    onPinChatToggle: (ChatConversation) -> Unit = {},
    onMuteChatToggle: (ChatConversation) -> Unit = {},
    onReadChatToggle: (ChatConversation) -> Unit = {},
    onLockChatToggle: (ChatConversation) -> Unit = {},
    onLockMultipleChatsToggle: (List<String>) -> Unit = {},
    onArchiveChat: (ChatConversation) -> Unit = {},
    onClearChatHistory: (ChatConversation) -> Unit = {},
    onExportChat: (ChatConversation) -> Unit = {},
    onDeleteChat: (ChatConversation) -> Unit = {},
    archivedChats: List<ChatConversation> = emptyList(),
    onViewStoryAnalytics: (Story) -> Unit = {},
    onDeleteStory: (Story) -> Unit = {},
    onMuteStory: (Story) -> Unit = {},
    onShareStory: (Story) -> Unit = {},
    onSwitchToOneUiLayout: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalChatColors.current
    val context = LocalContext.current

    // Hidden Chats & PIN Security State
    var hiddenChatIds by remember { mutableStateOf(HiddenChatSecurityManager.getHiddenChatIds(context)) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showVaultModal by remember { mutableStateOf(false) }
    var isPinResetOrChange by remember { mutableStateOf(false) }
    var isArchivedExpanded by remember { mutableStateOf(false) }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current

    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    // Samsung One UI Expand/Collapse Header Physics with Magnetic Auto-Snap
    val density = LocalDensity.current
    val expandedHeaderHeight = 88.dp
    val maxCollapseOffsetPx = with(density) { expandedHeaderHeight.toPx() }
    var headerCollapseOffsetPx by remember(maxCollapseOffsetPx) { mutableFloatStateOf(-maxCollapseOffsetPx) }
    var snapJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    val nestedScrollConnection = remember(maxCollapseOffsetPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: androidx.compose.ui.geometry.Offset, source: NestedScrollSource): androidx.compose.ui.geometry.Offset {
                if (source == NestedScrollSource.Drag && snapJob?.isActive == true) {
                    snapJob?.cancel()
                }
                val delta = available.y
                if (delta < 0) { // Scrolling up -> collapse header
                    val newOffset = (headerCollapseOffsetPx + delta).coerceIn(-maxCollapseOffsetPx, 0f)
                    val consumed = newOffset - headerCollapseOffsetPx
                    headerCollapseOffsetPx = newOffset
                    return androidx.compose.ui.geometry.Offset(0f, consumed)
                } else if (delta > 0 && listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0 && headerCollapseOffsetPx < 0f) {
                    val newOffset = (headerCollapseOffsetPx + delta).coerceIn(-maxCollapseOffsetPx, 0f)
                    val consumed = newOffset - headerCollapseOffsetPx
                    headerCollapseOffsetPx = newOffset
                    return androidx.compose.ui.geometry.Offset(0f, consumed)
                }
                return androidx.compose.ui.geometry.Offset.Zero
            }

            override fun onPostScroll(consumed: androidx.compose.ui.geometry.Offset, available: androidx.compose.ui.geometry.Offset, source: NestedScrollSource): androidx.compose.ui.geometry.Offset {
                if (source == NestedScrollSource.Drag && snapJob?.isActive == true) {
                    snapJob?.cancel()
                }
                val delta = available.y
                if (delta > 0) { // Scrolling down -> expand header
                    val newOffset = (headerCollapseOffsetPx + delta).coerceIn(-maxCollapseOffsetPx, 0f)
                    val consumedY = newOffset - headerCollapseOffsetPx
                    headerCollapseOffsetPx = newOffset
                    return androidx.compose.ui.geometry.Offset(0f, consumedY)
                }
                return androidx.compose.ui.geometry.Offset.Zero
            }

            override suspend fun onPreFling(available: androidx.compose.ui.unit.Velocity): androidx.compose.ui.unit.Velocity {
                val progress = if (maxCollapseOffsetPx <= 0f) 0f else (-headerCollapseOffsetPx / maxCollapseOffsetPx)
                if (available.y < -300f && progress < 0.99f && progress > 0.05f) {
                    snapJob?.cancel()
                    snapJob = coroutineScope.launch {
                        androidx.compose.animation.core.animate(
                            initialValue = headerCollapseOffsetPx,
                            targetValue = -maxCollapseOffsetPx,
                            animationSpec = androidx.compose.animation.core.spring(
                                dampingRatio = 0.86f,
                                stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
                            )
                        ) { value, _ ->
                            headerCollapseOffsetPx = value
                        }
                    }
                    return androidx.compose.ui.unit.Velocity(0f, available.y)
                }
                return androidx.compose.ui.unit.Velocity.Zero
            }

            override suspend fun onPostFling(consumed: androidx.compose.ui.unit.Velocity, available: androidx.compose.ui.unit.Velocity): androidx.compose.ui.unit.Velocity {
                val progress = if (maxCollapseOffsetPx <= 0f) 0f else (-headerCollapseOffsetPx / maxCollapseOffsetPx)
                if (progress > 0.01f && progress < 0.99f) {
                    val target = when {
                        available.y < -300f -> -maxCollapseOffsetPx
                        available.y > 300f -> 0f
                        progress >= 0.5f -> -maxCollapseOffsetPx
                        else -> 0f
                    }
                    snapJob?.cancel()
                    snapJob = coroutineScope.launch {
                        androidx.compose.animation.core.animate(
                            initialValue = headerCollapseOffsetPx,
                            targetValue = target,
                            animationSpec = androidx.compose.animation.core.spring(
                                dampingRatio = 0.86f,
                                stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow
                            )
                        ) { value, _ ->
                            headerCollapseOffsetPx = value
                        }
                    }
                }
                return androidx.compose.ui.unit.Velocity.Zero
            }
        }
    }
    val collapseFraction = (-headerCollapseOffsetPx / maxCollapseOffsetPx).coerceIn(0f, 1f)

    // Context Menu States
    var selectedChatForContextMenu by remember { mutableStateOf<ChatConversation?>(null) }
    var selectedStoryForContextMenu by remember { mutableStateOf<Story?>(null) }
    var isSelectionMode by remember { mutableStateOf(false) }
    var isSearchExpanded by remember { mutableStateOf(false) }
    val selectedChatIds = remember { mutableStateListOf<String>() }
    var chatPendingDelete by remember { mutableStateOf<ChatConversation?>(null) }
    var chatPendingClearHistory by remember { mutableStateOf<ChatConversation?>(null) }
    var storyPendingDelete by remember { mutableStateOf<Story?>(null) }
    var showDeleteSelectedChatsDialog by remember { mutableStateOf(false) }
    var showBiometricLockConfirmationDialog by remember { mutableStateOf(false) }

    // Automatically hide main bottom navigation bar when selection mode or any bottom sheet/option appears
    val hasBottomOptionsOrModals = isSelectionMode ||
        selectedChatIds.isNotEmpty() ||
        selectedChatForContextMenu != null ||
        selectedStoryForContextMenu != null ||
        showDeleteSelectedChatsDialog ||
        showBiometricLockConfirmationDialog ||
        showVaultModal ||
        showPinDialog

    LaunchedEffect(hasBottomOptionsOrModals) {
        com.chroma.studio.ChatStateManager.setBottomOptionsVisible(hasBottomOptionsOrModals)
    }

    DisposableEffect(Unit) {
        onDispose {
            com.chroma.studio.ChatStateManager.setBottomOptionsVisible(false)
        }
    }

    val totalUnread = remember(chats, hiddenChatIds) { chats.filter { it.id !in hiddenChatIds }.sumOf { it.unreadCount } }

    val filteredChats = remember(chats, activeTab, searchQuery, pinnedChatIds, hiddenChatIds, lockedChatIds) {
        val filtered = chats.filter { c ->
            if (c.id in hiddenChatIds) return@filter false
            val isLocked = c.id in lockedChatIds
            val matchTab = when (activeTab.lowercase()) {
                "unread" -> c.unreadCount > 0
                "direct" -> c.type == "direct"
                "group", "groups" -> c.type == "group"
                "locked" -> isLocked
                "calls" -> true // Handled specifically in calls view or filtered
                else -> true
            }
            val query = searchQuery.trim().lowercase()
            val matchSearch = query.isEmpty() ||
                c.name.lowercase().contains(query) ||
                (!isLocked && c.messages.any { it.text?.lowercase()?.contains(query) == true })
            matchTab && matchSearch
        }
        filtered.sortedWith(compareByDescending<ChatConversation> { it.id in pinnedChatIds })
    }

    Scaffold(
        containerColor = colors.appBg,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        colors.appBg.copy(alpha = if (collapseFraction > 0.02f) (0.84f + collapseFraction * 0.14f) else 1f)
                    )
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                if (isSelectionMode) {
                    // Pinned Top Bar for Selection Mode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Done",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textDark,
                            modifier = Modifier
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    SoundManager.playReaction()
                                    isSelectionMode = false
                                    selectedChatIds.clear()
                                }
                                .padding(vertical = 4.dp)
                        )

                        Text(
                            text = "${selectedChatIds.size} Selected",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textDark
                        )

                        Text(
                            text = if (selectedChatIds.size >= filteredChats.size.coerceAtMost(5) && selectedChatIds.isNotEmpty()) "Deselect" else "Select All",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Normal,
                            color = colors.textDark,
                            modifier = Modifier
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    SoundManager.playReaction()
                                    if (selectedChatIds.size >= filteredChats.size.coerceAtMost(5) && selectedChatIds.isNotEmpty()) {
                                        selectedChatIds.clear()
                                    } else {
                                        selectedChatIds.clear()
                                        val toTake = filteredChats.take(5).map { it.id }
                                        selectedChatIds.addAll(toTake)
                                        if (filteredChats.size > 5) {
                                            android.widget.Toast.makeText(
                                                context,
                                                "Selected top 5 chats (maximum limit is 5)",
                                                android.widget.Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                }
                                .padding(vertical = 4.dp)
                        )
                    }
                } else {
                    // ── SAMSUNG ONE UI COLLAPSIBLE & EXPANDABLE HEADER ────────────────
                    // Smoothly drives height, title position, typography size, and left-alignment beside navigation icon
                    val totalHeaderHeight = 56.dp + (expandedHeaderHeight * (1f - collapseFraction)).coerceAtLeast(0.dp)
                    val collapsedX = if (navigationIcon != null) 52.dp else 16.dp
                    val expandedX = 20.dp
                    val titleX = expandedX + (collapsedX - expandedX) * collapseFraction

                    val collapsedY = 15.dp
                    val expandedY = 56.dp + (expandedHeaderHeight * 0.36f)
                    val titleY = expandedY + (collapsedY - expandedY) * collapseFraction

                    val titleFontSize = (32f + (20f - 32f) * collapseFraction).sp
                    val titleLetterSpacing = ((-0.8f) + ((-0.2f) - (-0.8f)) * collapseFraction).sp
                    val titleFontWeight = if (collapseFraction > 0.65f) FontWeight.Bold else FontWeight.ExtraBold

                    val subtitleAlpha = (1f - collapseFraction * 2.2f).coerceIn(0f, 1f)

                    var isHeaderPressed by remember { mutableStateOf(false) }
                    val headerScale by animateFloatAsState(
                        targetValue = if (isHeaderPressed && collapseFraction < 0.35f) 0.97f else 1f,
                        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
                        label = "headerScale"
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(totalHeaderHeight)
                    ) {
                        // 1. Navigation Icon (strictly anchored at TopStart when provided)
                        if (navigationIcon != null) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .size(width = 48.dp, height = 56.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                navigationIcon()
                            }
                        }

                        // 2. Action Icons (Anchored at TopEnd) - Clean borderless icons without circle backgrounds
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .height(56.dp)
                                .padding(end = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Search Button
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        SoundManager.playReaction()
                                        isSearchExpanded = !isSearchExpanded
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                LucideSearch(tint = colors.textDark, size = 21.dp)
                            }

                            // Theme Palette Button
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        SoundManager.playReaction()
                                        onOpenAppearanceSettings()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                LucidePalette(tint = colors.textDark, size = 21.dp)
                            }

                            // Selection Mode Edit Button
                            Box(
                                modifier = Modifier
                                    .height(36.dp)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        SoundManager.playReaction()
                                        isSelectionMode = true
                                    }
                                    .padding(horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Edit",
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.iosBlue
                                )
                            }

                            // Compose New Message Button
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        SoundManager.playReaction()
                                        onNewMessageClick()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                LucideEdit(tint = colors.textDark, size = 21.dp)
                            }

                            // Current User Profile Avatar
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        SoundManager.playReaction()
                                        onUserProfileClick()
                                    }
                            ) {
                                ChatAvatar(
                                    avatarUrl = currentUser.avatar,
                                    name = currentUser.name,
                                    size = 36.dp,
                                    showOnline = true,
                                    isOnline = true
                                )
                            }
                        }

                        // 3. Centralized Interpolated Title (reused seamlessly across expanded and collapsed states)
                        Box(
                            modifier = Modifier
                                .offset(x = titleX, y = titleY)
                                .padding(end = if (collapseFraction > 0.5f) 188.dp else 16.dp)
                                .graphicsLayer {
                                    scaleX = headerScale
                                    scaleY = headerScale
                                }
                                .pointerInput(collapseFraction) {
                                    if (collapseFraction < 0.35f) {
                                        detectTapGestures(
                                            onDoubleTap = {
                                                SoundManager.playReaction()
                                                onSwitchToOneUiLayout?.invoke()
                                            },
                                            onPress = {
                                                isHeaderPressed = true
                                                tryAwaitRelease()
                                                isHeaderPressed = false
                                            },
                                            onLongPress = {
                                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                                showPinDialog = true
                                            }
                                        )
                                    } else {
                                        detectTapGestures(
                                            onTap = {
                                                coroutineScope.launch {
                                                    listState.animateScrollToItem(0)
                                                    androidx.compose.animation.core.animate(
                                                        initialValue = headerCollapseOffsetPx,
                                                        targetValue = 0f,
                                                        animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.85f, stiffness = 450f)
                                                    ) { value, _ ->
                                                        headerCollapseOffsetPx = value
                                                    }
                                                }
                                            }
                                        )
                                    }
                                }
                        ) {
                            Text(
                                text = title,
                                fontSize = titleFontSize,
                                fontWeight = titleFontWeight,
                                letterSpacing = titleLetterSpacing,
                                color = colors.textDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // 4. Expanded Subtitle / Status Row (smoothly fades on scroll)
                        if (subtitleAlpha > 0.02f) {
                            Row(
                                modifier = Modifier
                                    .offset(x = 20.dp, y = expandedY + 40.dp)
                                    .graphicsLayer { alpha = subtitleAlpha }
                                    .pointerInput(Unit) {
                                        detectTapGestures(
                                            onLongPress = {
                                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                                showPinDialog = true
                                            }
                                        )
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (totalUnread > 0) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFF0A84FF).copy(alpha = 0.12f))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = "$totalUnread unread",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0A84FF)
                                        )
                                    }
                                }

                                Text(
                                    text = "${filteredChats.size} conversations",
                                    fontSize = 13.5.sp,
                                    color = colors.textMuted,
                                    fontWeight = FontWeight.Medium
                                )

                                // Secret Vault Hint
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier.alpha(0.6f)
                                ) {
                                    Text("•", fontSize = 12.sp, color = colors.textMuted)
                                    LucideLock(tint = colors.textMuted, size = 11.dp)
                                    Text("Vault", fontSize = 11.5.sp, color = colors.textMuted)
                                }
                            }
                        }
                    }
                }

                // ── 3. Expandable Search Bar ───────────────────────────────────────────
                AnimatedVisibility(
                    visible = isSearchExpanded || searchQuery.isNotEmpty(),
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .height(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (colors.isLight) Color(0xFF767680).copy(alpha = 0.12f)
                                else Color(0xFF767680).copy(alpha = 0.24f)
                            )
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LucideSearch(tint = colors.textMuted, size = 16.dp)

                            BasicTextField(
                                value = searchQuery,
                                onValueChange = onSearchQueryChanged,
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontSize = 15.sp,
                                    color = colors.textDark,
                                    fontWeight = FontWeight.Normal
                                ),
                                cursorBrush = SolidColor(colors.iosBlue),
                                decorationBox = { innerTextField ->
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = "Search conversations...",
                                            fontSize = 15.sp,
                                            color = colors.textMuted
                                        )
                                    }
                                    innerTextField()
                                }
                            )

                            if (searchQuery.isNotEmpty()) {
                                Text(
                                    text = "✕",
                                    color = colors.textMuted,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) { onSearchQueryChanged("") }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                
                                )
                            }
                        }
                    }
                }

                // ── 4. Subtle Hairline Divider (fades in as header collapses) ───────────
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.5.dp)
                        .background(
                            colors.separator.copy(alpha = (collapseFraction * 0.88f).coerceIn(0f, 1f))
                        )
                )
            }
        },
        bottomBar = {
            if (isSelectionMode) {
                Surface(
                    color = if (colors.isLight) Color(0xFFF9F9F9).copy(alpha = 0.98f) else Color(0xFF1C1C1E).copy(alpha = 0.98f),
                    tonalElevation = 8.dp,
                    shadowElevation = 16.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        val hasSelection = selectedChatIds.isNotEmpty()

                        // 1. Read / Unread Icon Action
                        val allSelectedRead = hasSelection && selectedChatIds.all { id -> (chats.find { it.id == id }?.unreadCount ?: 0) == 0 }
                        SelectionActionButton(
                            icon = {
                                LucideCheckCheck(
                                    tint = if (hasSelection) colors.iosBlue else colors.textMuted.copy(alpha = 0.4f),
                                    size = 19.dp
                                )
                            },
                            label = if (allSelectedRead) "Unread" else "Read",
                            tint = if (hasSelection) colors.iosBlue else colors.textMuted.copy(alpha = 0.4f),
                            enabled = hasSelection,
                            onClick = {
                                selectedChatIds.forEach { id ->
                                    chats.find { it.id == id }?.let { onReadChatToggle(it) }
                                }
                                isSelectionMode = false
                                selectedChatIds.clear()
                            }
                        )

                        // 2. Mute / Unmute Icon Action
                        val allSelectedMuted = hasSelection && selectedChatIds.all { id -> chats.find { it.id == id }?.isMuted == true }
                        SelectionActionButton(
                            icon = {
                                if (allSelectedMuted) {
                                    LucideBell(
                                        tint = if (hasSelection) colors.iosBlue else colors.textMuted.copy(alpha = 0.4f),
                                        size = 19.dp
                                    )
                                } else {
                                    LucideBellOff(
                                        tint = if (hasSelection) colors.iosBlue else colors.textMuted.copy(alpha = 0.4f),
                                        size = 19.dp
                                    )
                                }
                            },
                            label = if (allSelectedMuted) "Unmute" else "Mute",
                            tint = if (hasSelection) colors.iosBlue else colors.textMuted.copy(alpha = 0.4f),
                            enabled = hasSelection,
                            onClick = {
                                selectedChatIds.forEach { id ->
                                    chats.find { it.id == id }?.let { onMuteChatToggle(it) }
                                }
                                isSelectionMode = false
                                selectedChatIds.clear()
                            }
                        )

                        // 3. Pin / Unpin Icon Action
                        val allSelectedPinned = hasSelection && selectedChatIds.all { it in pinnedChatIds }
                        SelectionActionButton(
                            icon = {
                                LucidePin(
                                    tint = if (hasSelection) colors.iosBlue else colors.textMuted.copy(alpha = 0.4f),
                                    size = 19.dp
                                )
                            },
                            label = if (allSelectedPinned) "Unpin" else "Pin",
                            tint = if (hasSelection) colors.iosBlue else colors.textMuted.copy(alpha = 0.4f),
                            enabled = hasSelection,
                            onClick = {
                                selectedChatIds.forEach { id ->
                                    chats.find { it.id == id }?.let { onPinChatToggle(it) }
                                }
                                isSelectionMode = false
                                selectedChatIds.clear()
                            }
                        )

                        // 4. Biometric Lock / Unlock Icon Action
                        val allSelectedLocked = hasSelection && selectedChatIds.all { it in lockedChatIds }
                        SelectionActionButton(
                            icon = {
                                LucideLock(
                                    tint = if (hasSelection) colors.iosBlue else colors.textMuted.copy(alpha = 0.4f),
                                    size = 19.dp
                                )
                            },
                            label = if (allSelectedLocked) "Unlock" else "Lock",
                            tint = if (hasSelection) colors.iosBlue else colors.textMuted.copy(alpha = 0.4f),
                            enabled = hasSelection,
                            onClick = {
                                if (selectedChatIds.size > 5) {
                                    android.widget.Toast.makeText(context, "Select up to 5 chats", android.widget.Toast.LENGTH_SHORT).show()
                                    return@SelectionActionButton
                                }
                                showBiometricLockConfirmationDialog = true
                            }
                        )

                        // 5. Hide into Secret Vault Icon Action
                        SelectionActionButton(
                            icon = {
                                LucideEyeOff(
                                    tint = if (hasSelection) colors.iosBlue else colors.textMuted.copy(alpha = 0.4f),
                                    size = 19.dp
                                )
                            },
                            label = "Vault",
                            tint = if (hasSelection) colors.iosBlue else colors.textMuted.copy(alpha = 0.4f),
                            enabled = hasSelection,
                            onClick = {
                                if (!HiddenChatSecurityManager.isPinSet(context)) {
                                    showPinDialog = true
                                } else {
                                    HiddenChatSecurityManager.hideMultipleChats(context, selectedChatIds)
                                    hiddenChatIds = HiddenChatSecurityManager.getHiddenChatIds(context)
                                    android.widget.Toast.makeText(context, "${selectedChatIds.size} chats moved to hidden vault 🔒", android.widget.Toast.LENGTH_SHORT).show()
                                    isSelectionMode = false
                                    selectedChatIds.clear()
                                }
                            }
                        )

                        // 6. Archive Icon Action
                        SelectionActionButton(
                            icon = {
                                LucideArchive(
                                    tint = if (hasSelection) colors.iosBlue else colors.textMuted.copy(alpha = 0.4f),
                                    size = 19.dp
                                )
                            },
                            label = "Archive",
                            tint = if (hasSelection) colors.iosBlue else colors.textMuted.copy(alpha = 0.4f),
                            enabled = hasSelection,
                            onClick = {
                                selectedChatIds.forEach { id ->
                                    chats.find { it.id == id }?.let { onArchiveChat(it) }
                                }
                                isSelectionMode = false
                                selectedChatIds.clear()
                            }
                        )

                        // 7. Delete (Red destructive Icon Action)
                        SelectionActionButton(
                            icon = {
                                LucideTrash(
                                    tint = if (hasSelection) Color(0xFFFF3B30) else Color(0xFFFF3B30).copy(alpha = 0.4f),
                                    size = 19.dp
                                )
                            },
                            label = "Delete",
                            tint = if (hasSelection) Color(0xFFFF3B30) else Color(0xFFFF3B30).copy(alpha = 0.4f),
                            enabled = hasSelection,
                            onClick = {
                                showDeleteSelectedChatsDialog = true
                            }
                        )
                    }
                }
            }
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(nestedScrollConnection)
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            // ── 1. Stories Carousel (Unified Across All Tabs) ───────────
            item(key = "conversations_stories_carousel") {
                StoriesSection(
                    stories = storyGroups,
                    isLoading = isLoadingStories,
                    hasMyStory = hasMyStory,
                    isMyStoryVerified = currentUser.isVerified,
                    isUploading = isUploadingStory,
                    isUploadFailed = isUploadFailed,
                    onRetryUpload = onRetryUpload,
                    gapColor = colors.appBg,
                    myStoryAvatarUrl = currentUser.avatar,
                    onMyStoryClick = {
                        SoundManager.playReaction()
                        if (isUploadFailed && onRetryUpload != null) {
                            onRetryUpload()
                        } else if (hasMyStory && onMyStoryClick != null) {
                            onMyStoryClick()
                        } else {
                            onAddStoryClick()
                        }
                    },
                    onAddStoryClick = {
                        SoundManager.playReaction()
                        if (isUploadFailed && onRetryUpload != null) {
                            onRetryUpload()
                        } else {
                            onAddStoryClick()
                        }
                    },
                    onStoryClick = { groupIdx ->
                        SoundManager.playReaction()
                        onStoryGroupClick?.invoke(groupIdx)
                    },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                )
            }

            // ── 3. Clean Underline Tab Navigation ──────────────────────
            item {
                UnderlineTabNavigation(
                    tabs = listOf(
                        "all" to "All",
                        "unread" to "Unread",
                        "direct" to "Direct",
                        "group" to "Groups",
                        "calls" to "Calls"
                    ),
                    selectedTab = activeTab,
                    unreadCount = remember(chats, hiddenChatIds) { chats.count { it.id !in hiddenChatIds && it.unreadCount > 0 } },
                    onTabSelected = { tab ->
                        SoundManager.playReaction()
                        onTabSelected(tab)
                    }
                )
                Spacer(Modifier.height(4.dp))
            }

            // ── 3.5 Calls List View (when Calls tab is selected) ────────
            if (activeTab == "calls") {
                item {
                    Text(
                        text = "RECENT CALLS",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textMuted,
                        letterSpacing = 0.5.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }

                items(chats.filter { it.type == "direct" }.distinctBy { it.id }, key = { "call_${it.id}" }) { chat ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                SoundManager.playReaction()
                                onChatSelected(chat.id)
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(13.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            // Avatar
                            ChatAvatar(
                                avatarUrl = chat.avatar,
                                name = chat.name,
                                size = 48.dp
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = chat.name,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textDark
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    LucidePhoneIncoming(tint = colors.success, size = 12.dp)
                                    Text(
                                        text = "Incoming • 12m 34s",
                                        fontSize = 13.sp,
                                        color = colors.textMuted
                                    )
                                }
                            }
                        }

                        // Call Action Buttons
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        SoundManager.playReaction()
                                        onStartCall(chat, "Audio Call")
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                LucidePhone(tint = colors.iosBlue, size = 18.dp)
                            }

                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        SoundManager.playReaction()
                                        onStartCall(chat, "Video Call")
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                LucideVideo(tint = colors.iosBlue, size = 18.dp)
                            }
                        }
                    }

                    HorizontalDivider(
                        color = colors.separator,
                        thickness = 0.5.dp,
                        modifier = Modifier.padding(start = 78.dp)
                    )
                }
            }

            // ── 3.6 Quick "New Group" Action (when Groups tab is selected) ──
            if (activeTab == "group") {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                SoundManager.playReaction()
                                onNewMessageClick()
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(13.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(44.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            LucideEdit(tint = colors.iosBlue, size = 24.dp)
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "New Group",
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.iosBlue
                            )
                            Text(
                                text = "Create a group with multiple contacts",
                                fontSize = 13.5.sp,
                                color = colors.textMuted
                            )
                        }
                    }

                    HorizontalDivider(
                        color = colors.separator,
                        thickness = 0.5.dp,
                        modifier = Modifier.padding(start = 78.dp)
                    )
                }
            }

            // ── 4. Chat Conversation Rows (when not in Calls tab) ──────────
            if (activeTab != "calls") {
                if (archivedChats.isNotEmpty() && activeTab.equals("all", ignoreCase = true) && searchQuery.isBlank()) {
                    item(key = "archived_folder_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { isArchivedExpanded = !isArchivedExpanded }
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(colors.iosBlue.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                LucideArchive(tint = colors.iosBlue, size = 19.dp)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Archived",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textDark
                                )
                                Text(
                                    text = if (isArchivedExpanded) "Tap to collapse" else "${archivedChats.size} archived conversation${if (archivedChats.size == 1) "" else "s"}",
                                    fontSize = 13.sp,
                                    color = colors.textMuted
                                )
                            }
                            Text(
                                text = archivedChats.size.toString(),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.iosBlue
                            )
                        }
                        HorizontalDivider(color = colors.separator, thickness = 0.5.dp, modifier = Modifier.padding(start = 76.dp))
                    }
                    if (isArchivedExpanded) {
                        items(archivedChats.distinctBy { it.id }, key = { "arch_${it.id}" }) { archChat ->
                            IosConversationListRow(
                                chat = archChat,
                                currentUserId = currentUser.id,
                                isPinned = false,
                                isLocked = archChat.id in lockedChatIds,
                                draftText = draftsByRoom[archChat.id],
                                isSelectionMode = false,
                                isSelected = false,
                                onToggleSelect = {},
                                onClick = { onChatSelected(archChat.id) },
                                onLongClick = { selectedChatForContextMenu = archChat },
                                onPinToggle = { onPinChatToggle(archChat) },
                                onMuteToggle = { onMuteChatToggle(archChat) },
                                onDelete = { chatPendingDelete = archChat }
                            )
                        }
                    }
                }
                if (filteredChats.isEmpty() && archivedChats.isEmpty()) {
                    item {
                        val chatState = rememberAppleGraphicAnimationState()
                        AppleEmptyStateView(
                            graphic = {
                                AppleChatGraphic(
                                    modifier = Modifier.size(150.dp),
                                    state = chatState,
                                    enableClickToAnimate = true
                                )
                            },
                            title = "No Conversations Found",
                            subtitle = if (searchQuery.isNotEmpty()) "No results matching “$searchQuery”." else "Start a new conversation to get connected with artists.",
                            modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 24.dp)
                        )
                    }
                } else {
                    items(filteredChats.distinctBy { it.id }, key = { it.id }) { chat ->
                        IosConversationListRow(
                            chat = chat,
                            currentUserId = currentUser.id,
                            isPinned = chat.id in pinnedChatIds,
                            isLocked = chat.id in lockedChatIds,
                            draftText = draftsByRoom[chat.id],
                            isSelectionMode = isSelectionMode,
                            isSelected = selectedChatIds.contains(chat.id),
                            onToggleSelect = {
                                if (selectedChatIds.contains(chat.id)) {
                                    selectedChatIds.remove(chat.id)
                                } else {
                                    if (selectedChatIds.size >= 5) {
                                        android.widget.Toast.makeText(
                                            context,
                                            "Maximum 5 chats can be selected for lock",
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        selectedChatIds.add(chat.id)
                                    }
                                }
                            },
                            onClick = {
                                onChatSelected(chat.id)
                            },
                            onLongClick = {
                                selectedChatForContextMenu = chat
                            },
                            onPinToggle = { onPinChatToggle(chat) },
                            onMuteToggle = { onMuteChatToggle(chat) },
                            onDelete = { chatPendingDelete = chat }
                        )
                    }
                }
            }

            // ── 5. Bottom Scroll Clearance Spacer ─────────────────────────
            item {
                Spacer(Modifier.height(84.dp))
            }
        }

        // Long-Press Context Menu for Conversation List Item
        selectedChatForContextMenu?.let { chat ->
            IosConversationContextMenuModal(
                chat = chat,
                isPinned = chat.id in pinnedChatIds,
                isLocked = chat.id in lockedChatIds,
                onDismiss = { selectedChatForContextMenu = null },
                onSelect = {
                    isSelectionMode = true
                    selectedChatIds.add(chat.id)
                },
                onPinToggle = { onPinChatToggle(chat) },
                onMuteToggle = { onMuteChatToggle(chat) },
                onReadToggle = { onReadChatToggle(chat) },
                onLockToggle = { onLockChatToggle(chat) },
                isSecretHidden = chat.id in hiddenChatIds,
                onHideToggle = {
                    if (!HiddenChatSecurityManager.isPinSet(context)) {
                        showPinDialog = true
                    } else {
                        val isCurrentlyHidden = chat.id in hiddenChatIds
                        if (isCurrentlyHidden) {
                            HiddenChatSecurityManager.unhideChat(context, chat.id)
                            android.widget.Toast.makeText(context, "${chat.name} unhidden", android.widget.Toast.LENGTH_SHORT).show()
                        } else {
                            HiddenChatSecurityManager.hideChat(context, chat.id)
                            android.widget.Toast.makeText(context, "${chat.name} hidden & locked 🔒", android.widget.Toast.LENGTH_SHORT).show()
                        }
                        hiddenChatIds = HiddenChatSecurityManager.getHiddenChatIds(context)
                    }
                },
                onArchive = { onArchiveChat(chat) },
                onClearHistory = { chatPendingClearHistory = chat },
                onExportChat = { onExportChat(chat) },
                onDeleteChat = { chatPendingDelete = chat }
            )
        }

        // Long-Press Context Menu for Story Item
        selectedStoryForContextMenu?.let { story ->
            IosStoryContextMenuModal(
                story = story,
                isMyStory = story.isMyStory,
                onDismiss = { selectedStoryForContextMenu = null },
                onViewAnalytics = { onViewStoryAnalytics(story) },
                onAddNewStory = { onAddStoryClick() },
                onMuteStories = { onMuteStory(story) },
                onShareStory = { onShareStory(story) },
                onDeleteStory = { storyPendingDelete = story }
            )
        }

        // ── Confirmation Dialogs for Deletion (Apple HIG Dialog Style) ───
        chatPendingDelete?.let { chat ->
            IosAlertDialog(
                title = "Delete Chat?",
                message = "Are you sure you want to delete this chat with \"${chat.name}\"? All message history will be removed.",
                actions = listOf(
                    IosAlertAction(
                        title = "Cancel",
                        isCancel = true,
                        onClick = { chatPendingDelete = null }
                    ),
                    IosAlertAction(
                        title = "Delete",
                        isDestructive = true,
                        onClick = {
                            val toDelete = chat
                            chatPendingDelete = null
                            onDeleteChat(toDelete)
                        }
                    )
                ),
                onDismiss = { chatPendingDelete = null }
            )
        }

        chatPendingClearHistory?.let { chat ->
            IosAlertDialog(
                title = "Clear Chat History?",
                message = "All messages in \"${chat.name}\" will be cleared from this conversation. This action cannot be undone.",
                actions = listOf(
                    IosAlertAction(
                        title = "Cancel",
                        isCancel = true,
                        onClick = { chatPendingClearHistory = null }
                    ),
                    IosAlertAction(
                        title = "Clear History",
                        isDestructive = true,
                        onClick = {
                            val toClear = chat
                            chatPendingClearHistory = null
                            onClearChatHistory(toClear)
                        }
                    )
                ),
                onDismiss = { chatPendingClearHistory = null }
            )
        }

        if (showDeleteSelectedChatsDialog) {
            val count = selectedChatIds.size
            IosAlertDialog(
                title = "Delete ${if (count == 1) "Chat" else "$count Chats"}?",
                message = "The selected ${if (count == 1) "conversation" else "conversations"} and their messages will be deleted from your device.",
                actions = listOf(
                    IosAlertAction(
                        title = "Cancel",
                        isCancel = true,
                        onClick = { showDeleteSelectedChatsDialog = false }
                    ),
                    IosAlertAction(
                        title = "Delete",
                        isDestructive = true,
                        onClick = {
                            showDeleteSelectedChatsDialog = false
                            selectedChatIds.forEach { id ->
                                chats.find { it.id == id }?.let { onDeleteChat(it) }
                            }
                            isSelectionMode = false
                            selectedChatIds.clear()
                        }
                    )
                ),
                onDismiss = { showDeleteSelectedChatsDialog = false }
            )
        }

        if (showBiometricLockConfirmationDialog) {
            val count = selectedChatIds.size
            val allSelectedLocked = selectedChatIds.isNotEmpty() && selectedChatIds.all { it in lockedChatIds }
            val title = if (allSelectedLocked) "Unlock with Biometrics?" else "Biometric Chat Lock"
            val message = if (allSelectedLocked) {
                "Are you sure you want to remove biometric lock from ${if (count == 1) "this conversation" else "$count selected conversations"}?"
            } else {
                "Are you sure you want to lock ${if (count == 1) "this conversation" else "$count selected conversations"} with Biometrics? You will need your biometric authentication to access them."
            }
            val confirmText = if (allSelectedLocked) "Unlock" else "Lock Chats"

            IosAlertDialog(
                title = title,
                message = message,
                actions = listOf(
                    IosAlertAction(
                        title = "Cancel",
                        isCancel = true,
                        onClick = { showBiometricLockConfirmationDialog = false }
                    ),
                    IosAlertAction(
                        title = confirmText,
                        isDestructive = false,
                        onClick = {
                            showBiometricLockConfirmationDialog = false
                            val toLock = selectedChatIds.toList()
                            isSelectionMode = false
                            selectedChatIds.clear()
                            onLockMultipleChatsToggle(toLock)
                        }
                    )
                ),
                onDismiss = { showBiometricLockConfirmationDialog = false }
            )
        }

        storyPendingDelete?.let { story ->
            IosAlertDialog(
                title = "Delete Story?",
                message = "Are you sure you want to delete this story? It will be removed for all viewers.",
                actions = listOf(
                    IosAlertAction(
                        title = "Cancel",
                        isCancel = true,
                        onClick = { storyPendingDelete = null }
                    ),
                    IosAlertAction(
                        title = "Delete",
                        isDestructive = true,
                        onClick = {
                            val toDelete = story
                            storyPendingDelete = null
                            onDeleteStory(toDelete)
                        }
                    )
                ),
                onDismiss = { storyPendingDelete = null }
            )
        }

        // ── HIDDEN CHATS 4-DIGIT PIN AUTHENTICATION DIALOG ──────────────
        if (showPinDialog) {
            HiddenChatsPinDialog(
                isResetOrChange = isPinResetOrChange,
                onSuccess = {
                    showPinDialog = false
                    isPinResetOrChange = false
                    showVaultModal = true
                },
                onDismiss = {
                    showPinDialog = false
                    isPinResetOrChange = false
                }
            )
        }

        // ── HIDDEN CHATS SECRET VAULT MODAL ──────────────────────────────
        if (showVaultModal) {
            HiddenChatsVaultModal(
                hiddenChatIds = hiddenChatIds,
                allChats = chats,
                onChatSelected = { chatId ->
                    showVaultModal = false
                    onChatSelected(chatId)
                },
                onUnhideChat = { chat ->
                    HiddenChatSecurityManager.unhideChat(context, chat.id)
                    hiddenChatIds = HiddenChatSecurityManager.getHiddenChatIds(context)
                    android.widget.Toast.makeText(context, "${chat.name} unhidden and restored to main chats", android.widget.Toast.LENGTH_SHORT).show()
                },
                onChangePin = {
                    isPinResetOrChange = true
                    showPinDialog = true
                },
                onDismiss = {
                    showVaultModal = false
                }
            )
        }
    }
}

// ── Supporting Apple iOS Screen Components ──────────────────────────

/**
 * Strips raw markdown tags and slash command tags for clean preview display.
 */
private fun sanitizeMessagePreview(rawText: String): String {
    if (rawText.startsWith("[POLL]:")) {
        val q = rawText.removePrefix("[POLL]:").substringBefore("|||").trim()
        return "Poll: $q"
    }
    return com.chroma.studio.data.ChatFontStyle.stripInlineFontMarkup(rawText)
        .replace(Regex("\\[([^]]+)\\]\\([^)]+\\)"), "$1") // [label](url) -> label
        .replace(Regex("[#*_~`]"), "")
        .replace(Regex("\\s+"), " ")
        .trim()
}

/**
 * Apple iOS Story Avatar with Gradient Ring or Add Button
 */
/**
 * Universal Apple iOS Avatar with crisp vector preset resolution,
 * safe fallback to default Apple avatar artwork, and zero letter monograms.
 */
@Composable
fun ChatAvatar(
    avatarUrl: String?,
    name: String,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 52.dp,
    showOnline: Boolean = false,
    isOnline: Boolean = false
) {
    com.chroma.studio.ui.components.IosAvatarView(
        name = name,
        avatarUrl = avatarUrl.orEmpty(),
        size = size,
        isOnline = showOnline && isOnline,
        modifier = modifier
    )
}

/**
 * Apple iOS Story Avatar with Gradient Ring or Add Button
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun IosStoryAvatarItem(
    avatarUrl: String,
    name: String,
    hasNewStory: Boolean,
    isMyStory: Boolean,
    seen: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {}
) {
    val colors = LocalChatColors.current

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .width(64.dp)
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    SoundManager.playReaction()
                    onLongClick()
                }
            )
    ) {
        Box(modifier = Modifier.size(56.dp)) {
            val showRing = hasNewStory
            val ringBrush = when {
                !showRing -> SolidColor(Color.Transparent)
                !seen -> Brush.sweepGradient(
                    listOf(
                        Color(0xFF0A84FF),
                        Color(0xFF5856D6),
                        Color(0xFFFF2D55),
                        Color(0xFFFF9500),
                        Color(0xFF0A84FF)
                    )
                )
                else -> Brush.linearGradient(
                    if (!colors.isLight) listOf(Color(0xFF3A3A3C), Color(0xFF2C2C2E))
                    else listOf(Color(0xFFD1D1D6), Color(0xFFC7C7CC))
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(ringBrush)
                    .padding(if (showRing) 2.5.dp else 0.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(colors.appBg)
                        .padding(if (showRing) 2.dp else 0.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(colors.surfaceSecondary),
                        contentAlignment = Alignment.Center
                    ) {
                        ChatAvatar(
                            avatarUrl = avatarUrl,
                            name = name,
                            modifier = Modifier.fillMaxSize(),
                            size = 56.dp
                        )
                    }
                }
            }

            // Plus badge for My Story
            if (isMyStory && !hasNewStory) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .align(Alignment.BottomEnd)
                        .offset(x = (-1).dp, y = (-1).dp)
                        .background(colors.appBg, RoundedCornerShape(5.dp))
                        .padding(1.5.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(colors.iosBlue),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Lucide.Plus,
                        contentDescription = "Add Story",
                        tint = Color.White,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }

        Text(
            text = name,
            fontSize = 11.5.sp,
            fontWeight = if (!seen && hasNewStory) FontWeight.SemiBold else FontWeight.Normal,
            color = if (!seen && hasNewStory) colors.textDark else colors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Clean Apple Underline Active Section Tab Navigation
 */
@Composable
private fun UnderlineTabNavigation(
    tabs: List<Pair<String, String>>,
    selectedTab: String,
    unreadCount: Int,
    onTabSelected: (String) -> Unit
) {
    val colors = LocalChatColors.current

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            tabs.forEach { (key, label) ->
                val isSelected = selectedTab == key

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            onTabSelected(key)
                        }
                        .padding(vertical = 6.dp, horizontal = 2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = label,
                            fontSize = 15.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isSelected) colors.iosBlue else colors.textMuted
                        )
                        if (key == "unread" && unreadCount > 0) {
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
                                    .clip(CircleShape)
                                    .background(colors.iosBlue)
                                    .padding(horizontal = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (unreadCount > 99) "99+" else unreadCount.toString(),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .height(2.5.dp)
                                .width(22.dp)
                                .clip(RoundedCornerShape(1.25.dp))
                                .background(colors.iosBlue)
                        )
                    } else {
                        Spacer(Modifier.height(2.5.dp))
                    }
                }
            }
        }

        HorizontalDivider(
            color = colors.separator.copy(alpha = 0.5f),
            thickness = 0.5.dp
        )
    }
}

/**
 * Pixel-Perfect Apple iOS Messages Chat List Item Row
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun IosConversationListRow(
    chat: ChatConversation,
    currentUserId: String,
    isPinned: Boolean = false,
    isLocked: Boolean = false,
    draftText: String? = null,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    onToggleSelect: () -> Unit = {},
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onPinToggle: () -> Unit = {},
    onMuteToggle: () -> Unit = {},
    onDelete: () -> Unit = {}
) {
    val colors = LocalChatColors.current
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val dragOffset = remember { Animatable(0f) }

    val pinActionWidthPx = with(density) { 80.dp.toPx() }
    val leftActionsWidthPx = with(density) { 150.dp.toPx() }

    LaunchedEffect(isSelectionMode) {
        if (isSelectionMode && dragOffset.value != 0f) {
            dragOffset.animateTo(0f, spring(dampingRatio = 0.8f))
        }
    }

    val lastMsg: ChatMessage? = chat.messages.lastOrNull()
    val isOutgoing = lastMsg != null && lastMsg.senderId == currentUserId
    val isLastMsgError = isOutgoing && lastMsg.status.equals("error", ignoreCase = true)

    val lastMsgPreview = when {
        isLocked -> "Locked conversation"
        lastMsg?.mediaType == "poll" || lastMsg?.text?.startsWith("[POLL]:") == true -> {
            val q = lastMsg.pollData?.question ?: lastMsg.text?.removePrefix("[POLL]:")?.substringBefore("|||")?.trim() ?: "Poll"
            "Poll: $q"
        }
        lastMsg?.text?.isNotBlank() == true -> sanitizeMessagePreview(lastMsg.text)
        lastMsg?.mediaType == "voice" -> "Voice Message (${lastMsg.voiceDuration}s)"
        lastMsg?.mediaType == "image" || lastMsg?.mediaType == "image_stack" -> "Photo"
        lastMsg?.mediaType == "video" -> "Video"
        lastMsg?.mediaType == "sticker" -> "Sticker"
        lastMsg?.mediaType == "flash_video" -> "Flash video"
        lastMsg?.mediaType == "music" -> lastMsg.musicTitle?.takeIf { it.isNotBlank() }?.let { "🎵 $it" } ?: "Song"
        lastMsg?.mediaType == "file" -> lastMsg.fileName?.takeIf { it.isNotBlank() } ?: "Document"
        lastMsg?.mediaType == "location" -> "Location shared"
        else -> "No messages yet"
    }

    val isUnread = chat.unreadCount > 0

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
    ) {
        // ── Background Swipe Action Buttons ─────────────────────────
        if (dragOffset.value > 0f) {
            // Pin Action Button (Revealed on Swipe Right)
            Box(
                modifier = Modifier.matchParentSize(),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(80.dp)
                        .background(Color(0xFF0A84FF))
                        .clickable {
                            SoundManager.playReaction()
                            coroutineScope.launch {
                                dragOffset.animateTo(0f, spring(dampingRatio = 0.8f))
                            }
                            onPinToggle()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        LucidePin(tint = Color.White, size = 20.dp)
                        Text(
                            text = if (isPinned) "Unpin" else "Pin",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }
        } else if (dragOffset.value < 0f) {
            // Mute and Delete Action Buttons (Revealed on Swipe Left)
            Box(
                modifier = Modifier.matchParentSize(),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(
                    modifier = Modifier.fillMaxHeight(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Mute
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(75.dp)
                            .background(Color(0xFFFF9500))
                            .clickable {
                                SoundManager.playReaction()
                                coroutineScope.launch {
                                    dragOffset.animateTo(0f, spring(dampingRatio = 0.8f))
                                }
                                onMuteToggle()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (chat.isMuted) {
                                LucideBell(tint = Color.White, size = 20.dp)
                            } else {
                                LucideBellOff(tint = Color.White, size = 20.dp)
                            }
                            Text(
                                text = if (chat.isMuted) "Unmute" else "Mute",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }

                    // Delete
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(75.dp)
                            .background(Color(0xFFFF3B30))
                            .clickable {
                                SoundManager.playReaction()
                                coroutineScope.launch {
                                    dragOffset.animateTo(0f, spring(dampingRatio = 0.8f))
                                }
                                onDelete()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            LucideTrash(tint = Color.White, size = 20.dp)
                            Text(
                                text = "Delete",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // ── Foreground Conversation Content Row ──────────────────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(dragOffset.value.roundToInt(), 0) }
                .background(colors.appBg)
                .then(
                    if (!isSelectionMode) {
                        Modifier.pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    coroutineScope.launch {
                                        val current = dragOffset.value
                                        val target = when {
                                            current > pinActionWidthPx / 2f -> pinActionWidthPx
                                            current < -leftActionsWidthPx / 2f -> -leftActionsWidthPx
                                            else -> 0f
                                        }
                                        dragOffset.animateTo(
                                            target,
                                            animationSpec = spring(
                                                dampingRatio = 0.8f,
                                                stiffness = Spring.StiffnessMediumLow
                                            )
                                        )
                                    }
                                },
                                onDragCancel = {
                                    coroutineScope.launch {
                                        dragOffset.animateTo(0f, spring(dampingRatio = 0.8f))
                                    }
                                },
                                onHorizontalDrag = { _, dragAmount ->
                                    coroutineScope.launch {
                                        val newOffset = (dragOffset.value + dragAmount).coerceIn(
                                            -(leftActionsWidthPx + 40f),
                                            pinActionWidthPx + 40f
                                        )
                                        dragOffset.snapTo(newOffset)
                                    }
                                }
                            )
                        }
                    } else Modifier
                )
                .clickable(enabled = isSelectionMode) { onToggleSelect() }
                .then(
                    if (!isSelectionMode) {
                        Modifier.combinedClickable(
                            onClick = {
                                if (dragOffset.value != 0f) {
                                    coroutineScope.launch {
                                        dragOffset.animateTo(0f, spring(dampingRatio = 0.8f))
                                    }
                                } else {
                                    onClick()
                                }
                            },
                            onLongClick = {
                                if (dragOffset.value != 0f) {
                                    coroutineScope.launch {
                                        dragOffset.animateTo(0f, spring(dampingRatio = 0.8f))
                                    }
                                } else {
                                    SoundManager.playReaction()
                                    onLongClick()
                                }
                            }
                        )
                    } else Modifier
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Selection Checkbox (Thin Box & Extended Tick)
                if (isSelectionMode) {
                    LiquidGlassCheckbox(
                        checked = isSelected,
                        onCheckedChange = { onToggleSelect() },
                        size = 22.dp,
                        checkedColor = colors.iosBlue,
                        uncheckedColor = colors.textMuted.copy(alpha = 0.5f)
                    )
                }

                // Contact Avatar with Online Indicator (Actual Avatar or Vector Preset, Zero Letters)
                ChatAvatar(
                    avatarUrl = chat.avatar,
                    name = chat.name,
                    size = 52.dp,
                    showOnline = chat.type != "group",
                    isOnline = chat.online
                )

                // Center Column: Message Content & Contact Name
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    // Contact Name, Verified Badge & Pin Icon
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = chat.name,
                            fontSize = 16.5.sp,
                            fontWeight = if (isUnread) FontWeight.SemiBold else FontWeight.Medium,
                            color = colors.textDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (chat.isVerified) {
                            VerifiedBadge(
                                size = 15.dp,
                                tone = chat.verifiedTone
                            )
                        }
                        if (isLocked) {
                            LucideLock(tint = colors.iosBlue, size = 13.dp)
                        }
                        if (isPinned) {
                            LucidePin(tint = colors.iosBlue, size = 12.dp)
                        }
                    }

                    // Snippet & Outgoing Status Checks / Media Icon or Live Typing/Recording Indicator
                    val isActivity = chat.statusText.contains("typing", ignoreCase = true) || chat.statusText.contains("recording", ignoreCase = true)
                    val isRecording = chat.statusText.contains("recording", ignoreCase = true)

                    AnimatedContent(
                        targetState = isLocked to (isActivity to chat.statusText),
                        transitionSpec = {
                            (slideInVertically(animationSpec = tween(200, easing = FastOutSlowInEasing)) { height -> height / 2 } + fadeIn(tween(200)))
                                .togetherWith(slideOutVertically(animationSpec = tween(160, easing = FastOutSlowInEasing)) { height -> -height / 2 } + fadeOut(tween(160)))
                        },
                        label = "convSnippetTransition"
                    ) { (locked, activityData) ->
                        val (active, status) = activityData
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (locked) {
                                LucideLock(tint = colors.iosBlue, size = 13.dp)
                                Text(
                                    text = "Locked conversation",
                                    fontSize = 14.sp,
                                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                    color = colors.textMuted.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else if (active) {
                                if (isRecording) {
                                    val infMic = rememberInfiniteTransition(label = "convMicPulse")
                                    val micAlpha by infMic.animateFloat(
                                        initialValue = 0.45f,
                                        targetValue = 1f,
                                        animationSpec = infiniteRepeatable(
                                            animation = tween(550, easing = LinearEasing),
                                            repeatMode = RepeatMode.Reverse
                                        ),
                                        label = "convMicAlpha"
                                    )
                                    LucideMic(tint = colors.success.copy(alpha = micAlpha), size = 14.dp)
                                } else {
                                    LucideEdit(tint = colors.success, size = 13.dp)
                                }
                                Text(
                                    text = status,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.success,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    lineHeight = 19.sp
                                )
                            } else if (!draftText.isNullOrBlank()) {
                                Text(
                                    text = "Draft:",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFF59E0B),
                                    lineHeight = 19.sp
                                )
                                Text(
                                    text = draftText.trim(),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    lineHeight = 19.sp
                                )
                            } else {
                                // Status Checkmark for Outgoing Messages
                                if (isOutgoing) {
                                    MessageStatusTick(
                                        status = lastMsg.status,
                                        isOutgoing = true,
                                        normalTint = if (colors.isLight) Color(0xFF71717A) else Color(0xFF8696A0),
                                        readTint = if (colors.isLight) Color(0xFF0A84FF) else Color(0xFF53BDEB),
                                        pendingTint = if (colors.isLight) Color(0xFF71717A) else Color(0xFF8696A0),
                                        errorTint = Color(0xFFEF4444),
                                        size = 13.dp
                                    )
                                    Spacer(Modifier.width(2.dp))
                                }

                                // Media Type Icon
                                when (lastMsg?.mediaType) {
                                    "voice" -> PhosphorWaveform(tint = if (isUnread) colors.iosBlue else colors.textMuted, size = 14.dp)
                                    "image" -> PhosphorPhotoIcon(tint = if (isUnread) colors.iosBlue else colors.textMuted, size = 14.dp)
                                    "poll" -> PhosphorPollIcon(tint = if (isUnread) colors.iosBlue else colors.textMuted, size = 14.dp)
                                }

                                Text(
                                    text = (if (chat.type == "group" && lastMsg != null && lastMsg.senderName.isNotEmpty() && !isOutgoing)
                                               "${lastMsg.senderName.split(" ").firstOrNull() ?: lastMsg.senderName}: " else "") +
                                        (if (isLastMsgError) "Not delivered • $lastMsgPreview" else lastMsgPreview),
                                    fontSize = 14.5.sp,
                                    fontWeight = if (isUnread || isLastMsgError) FontWeight.Medium else FontWeight.Normal,
                                    color = when {
                                        isLastMsgError -> Color(0xFFEF4444)
                                        isUnread -> colors.textDark
                                        lastMsgPreview == "No messages yet" -> colors.textMuted.copy(alpha = 0.75f)
                                        else -> colors.textMuted
                                    },
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    lineHeight = 19.sp
                                )
                            }
                        }
                    }
                }

                // Right Meta Column: Timestamp & Number Badge / Mute Indicator
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(start = 4.dp)
                ) {
                    val timeDisplay = lastMsg?.time?.ifBlank { "New" } ?: "New"
                    Text(
                        text = timeDisplay,
                        fontSize = 12.5.sp,
                        fontWeight = if (isUnread) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isUnread) colors.iosBlue else colors.textMuted
                    )

                    // Unread Count Badge or Muted Bell
                    if (isUnread) {
                        Box(
                            modifier = Modifier
                                .height(20.dp)
                                .widthIn(min = 20.dp)
                                .background(
                                    if (chat.isMuted) colors.textMuted else colors.iosBlue,
                                    RoundedCornerShape(10.dp)
                                )
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (chat.unreadCount > 99) "99+" else chat.unreadCount.toString(),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                style = TextStyle(
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    textAlign = TextAlign.Center
                                )
                            )
                        }
                    } else if (chat.isMuted) {
                        LucideBellOff(tint = colors.textMuted, size = 14.dp)
                    }
                }
            }

            // Apple Hairline divider indented to align exactly with contact text (78.dp start)
            HorizontalDivider(
                color = colors.separator,
                thickness = 0.5.dp,
                modifier = Modifier.padding(start = 78.dp)
            )
        }


    }
}

@Composable
private fun SelectionActionButton(
    icon: @Composable () -> Unit,
    label: String,
    tint: Color,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                SoundManager.playReaction()
                onClick()
            }
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .alpha(if (enabled) 1f else 0.38f)
    ) {
        Box(
            modifier = Modifier.size(32.dp),
            contentAlignment = Alignment.Center
        ) {
            icon()
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}
