@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.chroma.studio.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.chroma.studio.chat.sound.SoundManager
import com.chroma.studio.data.SavedAccountManager
import com.chroma.studio.data.StoryTemplateRecord
import com.chroma.studio.model.VideoTemplateRecord
import com.chroma.studio.ui.components.FlatDoubleTapHeartOverlay
import com.chroma.studio.ui.components.IosAvatarView
import com.chroma.studio.ui.components.VerifiedBadge
import com.chroma.studio.ui.components.discoverGradientForKey
import com.chroma.studio.ui.components.formatCompactMetric
import com.chroma.studio.ui.components.formatRelativeTimeLabel
import com.chroma.studio.ui.components.rememberDoubleTapLikeState
import com.chroma.studio.ui.theme.ChromaIcons
import com.composables.icons.lucide.Bookmark
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.Heart
import com.composables.icons.lucide.Info
import com.composables.icons.lucide.Layers
import com.composables.icons.lucide.Lucide
import com.google.firebase.auth.FirebaseAuth
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface ExploreTemplateScrollItem {
    val id: String
    val kindKey: String
    val creatorId: String
    val authorUsername: String
    val authorDisplayName: String
    val authorAvatarUrl: String
    val authorVerified: Boolean
    val authorVerifiedTone: String?
    val title: String
    val description: String
    val previewImageUrl: String
    val overlayImageUrl: String
    val likesCount: Int
    val likedBy: List<String>
    val savedBy: List<String>
    val timestamp: Long

    data class VideoTemplate(val record: VideoTemplateRecord) : ExploreTemplateScrollItem {
        override val id: String get() = record.id
        override val kindKey: String get() = "video"
        override val creatorId: String get() = record.creatorId
        override val authorUsername: String get() = record.authorUsername
        override val authorDisplayName: String get() = record.authorDisplayName
        override val authorAvatarUrl: String get() = record.authorAvatarUrl
        override val authorVerified: Boolean get() = record.authorVerified
        override val authorVerifiedTone: String? get() = record.authorVerifiedTone
        override val title: String get() = record.title
        override val description: String get() = record.description
        override val previewImageUrl: String get() = record.previewImageUrl
        override val overlayImageUrl: String get() = ""
        override val likesCount: Int get() = record.likesCount
        override val likedBy: List<String> get() = record.likedBy
        override val savedBy: List<String> get() = record.savedBy
        override val timestamp: Long get() = record.timestamp
    }

    data class StoryTemplate(val record: StoryTemplateRecord) : ExploreTemplateScrollItem {
        override val id: String get() = record.id
        override val kindKey: String get() = "story"
        override val creatorId: String get() = record.creatorId
        override val authorUsername: String get() = record.authorUsername
        override val authorDisplayName: String get() = record.authorDisplayName
        override val authorAvatarUrl: String get() = record.authorAvatarUrl
        override val authorVerified: Boolean get() = record.authorVerified
        override val authorVerifiedTone: String? get() = record.authorVerifiedTone
        override val title: String get() = record.title
        override val description: String get() = record.prompt
        override val previewImageUrl: String get() = record.previewImageUrl
        override val overlayImageUrl: String get() = record.overlayPngUrl
        override val likesCount: Int get() = record.likesCount
        override val likedBy: List<String> get() = record.likedBy
        override val savedBy: List<String> get() = record.savedBy
        override val timestamp: Long get() = record.timestamp
    }
}

private val TemplateCtaBlueGradient = Brush.horizontalGradient(
    colors = listOf(
        Color(0xFF1A7EFF),
        Color(0xFF0064FA),
        Color(0xFF0052D6)
    )
)

@Composable
fun ExploreTemplateScrollFeedScreen(
    items: List<ExploreTemplateScrollItem>,
    initialTemplateId: String,
    storyFirst: Boolean,
    onClose: () -> Unit,
    onToggleLike: (item: ExploreTemplateScrollItem, forceLike: Boolean) -> Unit,
    onToggleSave: (item: ExploreTemplateScrollItem) -> Unit,
    onUseTemplate: (item: ExploreTemplateScrollItem) -> Unit,
    onNavigateToProfile: (userId: String) -> Unit,
    onRequireLogin: () -> Unit
) {
    val context = LocalContext.current
    val currentUserId = remember { FirebaseAuth.getInstance().currentUser?.uid }
    val initialIndex = remember(initialTemplateId, storyFirst) {
        items.indexOfFirst { it.id == initialTemplateId }.coerceAtLeast(0)
    }
    var infoTarget by remember { mutableStateOf<ExploreTemplateScrollItem?>(null) }

    BackHandler {
        if (infoTarget != null) {
            infoTarget = null
        } else {
            onClose()
        }
    }

    if (items.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No templates available",
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 14.sp
            )
        }
        return
    }

    val pagerState = rememberPagerState(
        initialPage = initialIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0)),
        pageCount = { items.size }
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            key = { page ->
                items.getOrNull(page)?.let { "${it.kindKey}_${it.id}" } ?: page
            }
        ) { page ->
            val item = items[page]
            TemplateFeedPage(
                item = item,
                currentUserId = currentUserId,
                onBack = onClose,
                onLike = { forceLike ->
                    val uid = FirebaseAuth.getInstance().currentUser?.uid
                    if (uid.isNullOrBlank() || SavedAccountManager.isGuest(context)) {
                        onRequireLogin()
                    } else {
                        SoundManager.playReaction()
                        onToggleLike(item, forceLike)
                    }
                },
                onSave = {
                    val uid = FirebaseAuth.getInstance().currentUser?.uid
                    if (uid.isNullOrBlank() || SavedAccountManager.isGuest(context)) {
                        onRequireLogin()
                    } else {
                        onToggleSave(item)
                    }
                },
                onShowInfo = {
                    infoTarget = item
                },
                onCreatorClick = {
                    if (item.creatorId.isNotBlank()) {
                        onNavigateToProfile(item.creatorId)
                    }
                },
                onUseTemplate = {
                    onUseTemplate(item)
                }
            )
        }
    }

    infoTarget?.let { target ->
        TemplateCreatorInfoDialog(
            item = target,
            onDismiss = { infoTarget = null },
            onCreatorClick = {
                infoTarget = null
                if (target.creatorId.isNotBlank()) {
                    onNavigateToProfile(target.creatorId)
                }
            }
        )
    }
}

@Composable
private fun TemplateFeedPage(
    item: ExploreTemplateScrollItem,
    currentUserId: String?,
    onBack: () -> Unit,
    onLike: (forceLike: Boolean) -> Unit,
    onSave: () -> Unit,
    onShowInfo: () -> Unit,
    onCreatorClick: () -> Unit,
    onUseTemplate: () -> Unit
) {
    val doubleTapState = rememberDoubleTapLikeState()
    var isTitleExpanded by remember(item.id) { mutableStateOf(false) }
    var hasTitleOverflow by remember(item.id) { mutableStateOf(false) }

    val isLiked = remember(item.likedBy, currentUserId) {
        currentUserId != null && item.likedBy.contains(currentUserId)
    }
    val isSaved = remember(item.savedBy, currentUserId) {
        currentUserId != null && item.savedBy.contains(currentUserId)
    }
    val likeScale by animateFloatAsState(
        targetValue = if (isLiked) 1.12f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "template_like_scale"
    )

    val creatorName = remember(item.authorDisplayName, item.authorUsername) {
        item.authorDisplayName.ifBlank { item.authorUsername.ifBlank { "Creator" } }
    }
    val creatorHandle = remember(item.authorUsername) {
        item.authorUsername.ifBlank { "creator" }
    }
    val titleText = remember(item.title) {
        item.title.trim().ifBlank { "Untitled Template" }
    }
    val extraDescription = remember(item.description, titleText) {
        val desc = item.description.trim()
        if (desc.isNotBlank() && !desc.equals(titleText, ignoreCase = true)) desc else ""
    }
    val canExpandTitle = hasTitleOverflow || extraDescription.isNotBlank()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0D))
    ) {
        // Full-bleed template visual (no top/bottom shadow scrims)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(discoverGradientForKey(item.id)))
                .pointerInput(item.id) {
                    detectTapGestures(
                        onTap = {
                            if (isTitleExpanded) {
                                isTitleExpanded = false
                            }
                        },
                        onDoubleTap = { offset ->
                            doubleTapState.trigger(offset)
                            onLike(true)
                        }
                    )
                }
        ) {
            if (item.previewImageUrl.isNotBlank()) {
                AsyncImage(
                    model = item.previewImageUrl,
                    contentDescription = titleText,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.08f),
                        radius = size.minDimension * 0.44f,
                        center = Offset(size.width * 0.82f, size.height * 0.22f)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.05f),
                        radius = size.minDimension * 0.36f,
                        center = Offset(size.width * 0.18f, size.height * 0.68f)
                    )
                }
                Icon(
                    imageVector = Lucide.Layers,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.26f),
                    modifier = Modifier
                        .size(56.dp)
                        .align(Alignment.Center)
                )
            }

            if (item.overlayImageUrl.isNotBlank()) {
                AsyncImage(
                    model = item.overlayImageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        FlatDoubleTapHeartOverlay(
            state = doubleTapState,
            modifier = Modifier.align(Alignment.Center)
        )

        // Minimal Back navigation button at top-left (no top shadow/scrim)
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(start = 14.dp, top = 10.dp)
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.34f))
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Lucide.ChevronLeft,
                contentDescription = "Back",
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }

        // Bottom content: Creator info + 1-line title + 3-button right rail + full-width Blue Gradient CTA
        // Strictly NO bottom gradient scrim/shadow.
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom
            ) {
                // Bottom-left: Avatar, Name, VerifiedBadge, @username + 1-line Title
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 14.dp)
                        .animateContentSize()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onCreatorClick)
                    ) {
                        IosAvatarView(
                            name = creatorName,
                            avatarUrl = item.authorAvatarUrl,
                            size = 38.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = creatorName,
                                    color = Color.White,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (item.authorVerified) {
                                    VerifiedBadge(
                                        size = 14.dp,
                                        tone = item.authorVerifiedTone,
                                        userId = item.creatorId.takeIf { it.isNotBlank() }
                                    )
                                }
                            }
                            Text(
                                text = "@$creatorHandle",
                                color = Color.White.copy(alpha = 0.78f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    val titleInteractionSource = remember { MutableInteractionSource() }
                    if (!isTitleExpanded) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = titleInteractionSource,
                                    indication = null
                                ) {
                                    if (canExpandTitle) {
                                        isTitleExpanded = true
                                    }
                                }
                        ) {
                            Text(
                                text = titleText,
                                color = Color.White.copy(alpha = 0.96f),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                onTextLayout = { layout ->
                                    hasTitleOverflow = layout.hasVisualOverflow
                                },
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (canExpandTitle) {
                                Text(
                                    text = if (hasTitleOverflow) "read more" else "...read more",
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    modifier = Modifier.padding(start = if (hasTitleOverflow) 2.dp else 0.dp)
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = titleInteractionSource,
                                    indication = null
                                ) {
                                    isTitleExpanded = false
                                },
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = titleText,
                                color = Color.White.copy(alpha = 0.98f),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 19.sp
                            )
                            if (extraDescription.isNotBlank()) {
                                Text(
                                    text = extraDescription,
                                    color = Color.White.copy(alpha = 0.84f),
                                    fontSize = 12.5.sp,
                                    lineHeight = 17.sp
                                )
                            }
                            Text(
                                text = "Show less",
                                color = Color.White.copy(alpha = 0.68f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Bottom-right vertical rail: ONLY Like, Save, and Info
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(bottom = 2.dp)
                ) {
                    TemplateFeedActionButton(
                        icon = if (isLiked) ChromaIcons.HeartFilled else Lucide.Heart,
                        tint = if (isLiked) Color(0xFFFF2D55) else Color.White,
                        label = formatCompactMetric(item.likesCount.coerceAtLeast(if (isLiked) 1 else 0)),
                        scale = likeScale,
                        onClick = { onLike(false) }
                    )
                    TemplateFeedActionButton(
                        icon = if (isSaved) ChromaIcons.BookmarkFilled else Lucide.Bookmark,
                        tint = if (isSaved) Color(0xFFFFD60A) else Color.White,
                        label = if (isSaved) "Saved" else "Save",
                        onClick = onSave
                    )
                    TemplateFeedActionButton(
                        icon = Lucide.Info,
                        tint = Color.White,
                        label = "Info",
                        onClick = onShowInfo
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Main "Use This Template" button: Full width, fully rounded edges, clean Blue Gradient, no shadow
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(CircleShape)
                    .background(TemplateCtaBlueGradient)
                    .clickable(onClick = onUseTemplate),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Use This Template",
                    color = Color.White,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun TemplateFeedActionButton(
    icon: ImageVector,
    tint: Color,
    label: String,
    scale: Float = 1f,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .scale(scale),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun TemplateCreatorInfoDialog(
    item: ExploreTemplateScrollItem,
    onDismiss: () -> Unit,
    onCreatorClick: () -> Unit
) {
    val creatorName = remember(item.authorDisplayName, item.authorUsername) {
        item.authorDisplayName.ifBlank { item.authorUsername.ifBlank { "Creator" } }
    }
    val creatorHandle = remember(item.authorUsername) {
        item.authorUsername.ifBlank { "creator" }
    }
    val createdExactLabel = remember(item.timestamp) {
        if (item.timestamp <= 0L) {
            "Unknown date"
        } else {
            SimpleDateFormat("MMM d, yyyy 'at' h:mm a", Locale.getDefault()).format(Date(item.timestamp))
        }
    }
    val createdRelativeLabel = remember(item.timestamp) {
        if (item.timestamp <= 0L) "" else formatRelativeTimeLabel(item.timestamp)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = true)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF16161B),
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Template Info",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )

                // Strictly Creator (Who made this template)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Created by",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .clickable(enabled = item.creatorId.isNotBlank(), onClick = onCreatorClick)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        IosAvatarView(
                            name = creatorName,
                            avatarUrl = item.authorAvatarUrl,
                            size = 40.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = creatorName,
                                    color = Color.White,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (item.authorVerified) {
                                    VerifiedBadge(
                                        size = 14.dp,
                                        tone = item.authorVerifiedTone,
                                        userId = item.creatorId.takeIf { it.isNotBlank() }
                                    )
                                }
                            }
                            Text(
                                text = "@$creatorHandle",
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Strictly Timestamp (When this template was made)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Created on",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = if (createdRelativeLabel.isNotBlank()) {
                            "$createdExactLabel ($createdRelativeLabel)"
                        } else {
                            createdExactLabel
                        },
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.1f))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Close",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
