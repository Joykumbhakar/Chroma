package com.chroma.studio.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import com.composables.icons.lucide.FileText
import com.composables.icons.lucide.Film
import com.composables.icons.lucide.ImagePlus
import com.composables.icons.lucide.Link
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.MessageCircle
import com.composables.icons.lucide.Music
import com.composables.icons.lucide.Sparkles
import com.composables.icons.lucide.Timer
import com.composables.icons.lucide.TriangleAlert
import com.composables.icons.lucide.Users
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.chroma.studio.chat.data.getFileBadgeVisual
import com.chroma.studio.chat.media.ChatMediaLimiter
import com.chroma.studio.data.IncomingShareParser
import com.chroma.studio.model.ChatRoom
import com.chroma.studio.model.SharedIncomingData
import com.chroma.studio.model.SharedItemKind
import com.chroma.studio.model.SharedMediaItem
import com.chroma.studio.model.UserProfile
import com.chroma.studio.ui.theme.LocalOscellionColors

typealias SharedTargetAction = com.chroma.studio.model.SharedTargetAction

private data class ResolvedRecipient(
    val room: ChatRoom,
    val displayName: String,
    val subtitle: String,
    val avatarUrl: String,
    val isVerified: Boolean,
    val verifiedTone: String?,
    val isOnline: Boolean
)

/**
 * Rich edge-to-edge modal sheet shown when the user shares content into Oscellion from the
 * Android system Share Sheet or a Direct Share contact shortcut.
 */
@Composable
fun OscellionIncomingShareSheet(
    sharedData: SharedIncomingData,
    recentChats: List<ChatRoom> = emptyList(),
    userProfiles: Map<String, UserProfile> = emptyMap(),
    currentUserId: String = "",
    onSendToChats: (roomIds: List<String>, caption: String, viewOnce: Boolean) -> Unit,
    onSelectAction: (SharedTargetAction) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalOscellionColors.current
    val screenHeightDp = LocalConfiguration.current.screenHeightDp

    val resolvedRecipients = remember(recentChats, userProfiles, currentUserId) {
        recentChats
            .filter { it.id.isNotBlank() }
            .sortedByDescending { it.lastMessageTime }
            .map { room ->
                val peerUid = if (!room.isGroup) {
                    room.participants.firstOrNull { it != currentUserId }
                } else {
                    null
                }
                val peerProfile = peerUid?.let { userProfiles[it] }
                val roomTitle = room.name.orEmpty().trim()
                val title = when {
                    room.isGroup -> roomTitle.ifBlank { "Group Chat" }
                    peerProfile != null && peerProfile.displayName.isNotBlank() -> peerProfile.displayName
                    roomTitle.isNotBlank() -> roomTitle
                    else -> "Oscellion Chat"
                }
                val subtitle = when {
                    room.isGroup -> "${room.participants.size.coerceAtLeast(1)} members"
                    peerProfile != null && peerProfile.username.isNotBlank() -> "@${peerProfile.username}"
                    else -> "Direct message"
                }
                ResolvedRecipient(
                    room = room,
                    displayName = title,
                    subtitle = subtitle,
                    avatarUrl = if (room.isGroup) {
                        room.avatarUrl.orEmpty()
                    } else {
                        peerProfile?.avatarUrl?.takeIf { it.isNotBlank() } ?: room.avatarUrl.orEmpty()
                    },
                    isVerified = !room.isGroup && (peerProfile?.verified == true),
                    verifiedTone = peerProfile?.verifiedTone,
                    isOnline = !room.isGroup && (peerProfile?.online == true)
                )
            }
    }

    var searchQuery by rememberSaveable(sharedData.id) { mutableStateOf("") }
    var caption by rememberSaveable(sharedData.id) {
        mutableStateOf(if (sharedData.hasUris) sharedData.text.orEmpty() else "")
    }
    var viewOnce by rememberSaveable(sharedData.id) { mutableStateOf(false) }
    var selectedRoomIds by remember(sharedData.id) {
        val preselected = sharedData.directShareRoomId
            ?.takeIf { targetId -> resolvedRecipients.any { it.room.id == targetId } }
        mutableStateOf(if (preselected != null) setOf(preselected) else emptySet())
    }

    val filteredRecipients = remember(resolvedRecipients, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) {
            resolvedRecipients
        } else {
            resolvedRecipients.filter {
                it.displayName.lowercase().contains(q) || it.subtitle.lowercase().contains(q)
            }
        }
    }

    val normalizedItems = remember(sharedData.id) {
        if (sharedData.items.isNotEmpty()) {
            sharedData.items
        } else {
            sharedData.uris.map { uri ->
                val kind = IncomingShareParser.classifyShareMimeAndExtension(
                    mimeType = sharedData.mimeType,
                    fileNameOrPath = uri.lastPathSegment ?: uri.toString()
                )
                val ext = IncomingShareParser.extractExtension(uri.lastPathSegment)
                SharedMediaItem(
                    uri = uri,
                    originalUri = uri,
                    displayName = IncomingShareParser.sanitizeSharedFileName(
                        rawName = uri.lastPathSegment,
                        fallbackExt = ext.ifBlank { "bin" }
                    ),
                    mimeType = sharedData.mimeType ?: "*/*",
                    extension = ext,
                    kind = kind
                )
            }
        }
    }

    val canToggleViewOnce = normalizedItems.size == 1 &&
        (normalizedItems.first().kind == SharedItemKind.IMAGE ||
            normalizedItems.first().kind == SharedItemKind.VIDEO)

    val supportedActions = remember(sharedData.id) {
        IncomingShareParser.resolveSupportedShareActions(sharedData)
            .filter { it != SharedTargetAction.CHAT_MESSAGE }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        ConfigureDialogEdgeToEdge(
            isDark = colors.isDark,
            isBottomSheet = true
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.56f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = (screenHeightDp * 0.90f).dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = colors.cardSurfaceElevated,
                tonalElevation = 0.dp,
                shadowElevation = 18.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .imePadding()
                        .navigationBarsPadding()
                        .padding(bottom = 16.dp)
                ) {
                    // Drag handle
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, bottom = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(38.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(colors.textMuted.copy(alpha = 0.35f))
                        )
                    }

                    // Header row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Share to Oscellion",
                                color = colors.textMain,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            val countSummary = buildShareSummaryLabel(sharedData, normalizedItems)
                            if (countSummary.isNotBlank()) {
                                Text(
                                    text = countSummary,
                                    color = colors.textMuted,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(colors.cardSurface)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss share sheet",
                                tint = colors.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Scrollable body
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Oversized warning banner if any files were filtered
                        AnimatedVisibility(visible = sharedData.rejectedOversizedCount > 0) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.warning.copy(alpha = 0.14f))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Lucide.TriangleAlert,
                                    contentDescription = null,
                                    tint = colors.warning,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "${sharedData.rejectedOversizedCount} item(s) exceeded the 100 MB limit and were skipped.",
                                    color = colors.textMain,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }

                        // Rich contextual preview
                        ShareContentPreviewSection(
                            sharedData = sharedData,
                            items = normalizedItems
                        )

                        // Quick Send to Chats section
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.cardSurface)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Send to Chats",
                                    color = colors.textMain,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (selectedRoomIds.isNotEmpty()) {
                                    Text(
                                        text = "${selectedRoomIds.size} selected",
                                        color = colors.primary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            if (resolvedRecipients.isNotEmpty()) {
                                // Search field
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(colors.inputBg)
                                        .padding(horizontal = 12.dp, vertical = 9.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = null,
                                            tint = colors.textMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Box(modifier = Modifier.weight(1f)) {
                                            if (searchQuery.isEmpty()) {
                                                Text(
                                                    text = "Search people or groups",
                                                    color = colors.textMuted,
                                                    fontSize = 14.sp
                                                )
                                            }
                                            BasicTextField(
                                                value = searchQuery,
                                                onValueChange = { searchQuery = it },
                                                singleLine = true,
                                                textStyle = TextStyle(
                                                    color = colors.textMain,
                                                    fontSize = 14.sp
                                                ),
                                                cursorBrush = SolidColor(colors.primary),
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                        if (searchQuery.isNotEmpty()) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Clear search",
                                                tint = colors.textMuted,
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clickable { searchQuery = "" }
                                            )
                                        }
                                    }
                                }

                                // Horizontal recipient strip
                                if (filteredRecipients.isEmpty()) {
                                    Text(
                                        text = "No matching conversations",
                                        color = colors.textMuted,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                } else {
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        contentPadding = PaddingValues(vertical = 2.dp)
                                    ) {
                                        items(
                                            items = filteredRecipients,
                                            key = { it.room.id }
                                        ) { recipient ->
                                            val isSelected = recipient.room.id in selectedRoomIds
                                            RecipientChipItem(
                                                recipient = recipient,
                                                isSelected = isSelected,
                                                onToggle = {
                                                    selectedRoomIds = if (isSelected) {
                                                        selectedRoomIds - recipient.room.id
                                                    } else {
                                                        selectedRoomIds + recipient.room.id
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }

                                // Inline caption / comment input
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(colors.inputBg)
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    if (caption.isEmpty()) {
                                        Text(
                                            text = if (sharedData.hasUris) {
                                                "Add a caption (optional)..."
                                            } else {
                                                "Add a note (optional)..."
                                            },
                                            color = colors.textMuted,
                                            fontSize = 14.sp
                                        )
                                    }
                                    BasicTextField(
                                        value = caption,
                                        onValueChange = { caption = it },
                                        maxLines = 3,
                                        textStyle = TextStyle(
                                            color = colors.textMain,
                                            fontSize = 14.sp
                                        ),
                                        cursorBrush = SolidColor(colors.primary),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                // Action bar: optional View Once + Send button
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (canToggleViewOnce) {
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    if (viewOnce) {
                                                        colors.primary.copy(alpha = 0.16f)
                                                    } else {
                                                        colors.inputBg
                                                    }
                                                )
                                                .border(
                                                    width = 1.dp,
                                                    color = if (viewOnce) colors.primary else Color.Transparent,
                                                    shape = RoundedCornerShape(10.dp)
                                                )
                                                .clickable { viewOnce = !viewOnce }
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Lucide.Timer,
                                                contentDescription = "Toggle View Once",
                                                tint = if (viewOnce) colors.primary else colors.textMuted,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "Once",
                                                color = if (viewOnce) colors.primary else colors.textMuted,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            if (selectedRoomIds.isNotEmpty()) {
                                                onSendToChats(
                                                    selectedRoomIds.toList(),
                                                    caption,
                                                    viewOnce
                                                )
                                            }
                                        },
                                        enabled = selectedRoomIds.isNotEmpty(),
                                        shape = RoundedCornerShape(11.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.primary,
                                            contentColor = colors.onPrimary,
                                            disabledContainerColor = colors.inputBg,
                                            disabledContentColor = colors.textMuted
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Send,
                                            contentDescription = null,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = when {
                                                selectedRoomIds.isEmpty() -> "Select a chat to send"
                                                selectedRoomIds.size == 1 -> "Send to 1 Chat"
                                                else -> "Send to ${selectedRoomIds.size} Chats"
                                            },
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            } else {
                                ShareActionTile(
                                    icon = Lucide.MessageCircle,
                                    title = "Open Chats",
                                    subtitle = "Pick a conversation in Messages",
                                    accentColor = colors.primary,
                                    onClick = { onSelectAction(SharedTargetAction.CHAT_MESSAGE) }
                                )
                            }
                        }

                        // Other Oscellion destinations based on content capabilities
                        if (supportedActions.isNotEmpty() || resolvedRecipients.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colors.cardSurface)
                            ) {
                                Text(
                                    text = "More Destinations",
                                    color = colors.textMuted,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(start = 14.dp, top = 12.dp, bottom = 4.dp)
                                )

                                supportedActions.forEachIndexed { index, action ->
                                    if (index > 0) {
                                        HorizontalDivider(
                                            color = colors.cardBorderSubtle,
                                            modifier = Modifier.padding(horizontal = 14.dp)
                                        )
                                    }
                                    when (action) {
                                        SharedTargetAction.STORY_EDITOR -> {
                                            ShareActionTile(
                                                icon = Lucide.Sparkles,
                                                title = "Share to Story",
                                                subtitle = if (sharedData.hasImages) {
                                                    "Customize and post to your 24h Story"
                                                } else {
                                                    "Turn this text or link into a Story status"
                                                },
                                                accentColor = Color(0xFFFF9F0A),
                                                onClick = { onSelectAction(SharedTargetAction.STORY_EDITOR) }
                                            )
                                        }
                                        SharedTargetAction.POST_CREATION -> {
                                            ShareActionTile(
                                                icon = Lucide.ImagePlus,
                                                title = if (sharedData.hasVideos && !sharedData.hasImages) {
                                                    "Upload to Flash"
                                                } else {
                                                    "Create Post"
                                                },
                                                subtitle = if (sharedData.hasVideos && !sharedData.hasImages) {
                                                    "Share video to the Flash feed"
                                                } else {
                                                    "Post to your feed, Flash, or Gallery"
                                                },
                                                accentColor = Color(0xFF0A84FF),
                                                onClick = { onSelectAction(SharedTargetAction.POST_CREATION) }
                                            )
                                        }
                                        SharedTargetAction.VIDEO_EDITOR -> {
                                            ShareActionTile(
                                                icon = Lucide.Film,
                                                title = "Open in Video Editor",
                                                subtitle = "Trim clips, add filters & soundtrack",
                                                accentColor = Color(0xFFBF5AF2),
                                                onClick = { onSelectAction(SharedTargetAction.VIDEO_EDITOR) }
                                            )
                                        }
                                        SharedTargetAction.AUDIO_STUDIO -> {
                                            ShareActionTile(
                                                icon = Lucide.Music,
                                                title = "Open in Music Studio",
                                                subtitle = "Preview waveform & trim shared audio",
                                                accentColor = Color(0xFFFF375F),
                                                onClick = { onSelectAction(SharedTargetAction.AUDIO_STUDIO) }
                                            )
                                        }
                                        SharedTargetAction.CHAT_MESSAGE -> Unit
                                    }
                                }

                                if (resolvedRecipients.isNotEmpty()) {
                                    HorizontalDivider(
                                        color = colors.cardBorderSubtle,
                                        modifier = Modifier.padding(horizontal = 14.dp)
                                    )
                                    ShareActionTile(
                                        icon = Lucide.MessageCircle,
                                        title = "Browse All Chats",
                                        subtitle = "Jump directly to the Messages tab",
                                        accentColor = colors.textMuted,
                                        onClick = { onSelectAction(SharedTargetAction.CHAT_MESSAGE) }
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

@Composable
private fun ShareContentPreviewSection(
    sharedData: SharedIncomingData,
    items: List<SharedMediaItem>
) {
    val colors = LocalOscellionColors.current
    val context = LocalContext.current

    when {
        items.isEmpty() && sharedData.hasText -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.cardSurface)
                    .padding(14.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    val isUrl = sharedData.text?.contains("http", ignoreCase = true) == true
                    Icon(
                        imageVector = if (isUrl) Lucide.Link else Lucide.FileText,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    if (!sharedData.subject.isNullOrBlank()) {
                        Text(
                            text = sharedData.subject,
                            color = colors.textMain,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                    }
                    Text(
                        text = sharedData.text.orEmpty(),
                        color = colors.textMain,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        items.size == 1 -> {
            val single = items.first()
            when (single.kind) {
                SharedItemKind.IMAGE, SharedItemKind.VIDEO -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.cardSurface)
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.inputBg),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(single.uri)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = single.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (single.kind == SharedItemKind.VIDEO) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.62f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = single.displayName.ifBlank {
                                    if (single.kind == SharedItemKind.VIDEO) "Shared Video" else "Shared Photo"
                                },
                                color = colors.textMain,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            val meta = buildList {
                                add(if (single.kind == SharedItemKind.VIDEO) "Video" else "Photo")
                                if (single.extension.isNotBlank()) add(single.extension.uppercase())
                                if (single.sizeBytes > 0L) add(ChatMediaLimiter.formatFileSize(single.sizeBytes))
                            }.joinToString(" • ")
                            Text(
                                text = meta,
                                color = colors.textMuted,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                SharedItemKind.AUDIO, SharedItemKind.DOCUMENT -> {
                    DocumentOrAudioPreviewCard(item = single)
                }
            }
        }

        items.size > 1 -> {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(
                    items = items,
                    key = { "${it.uri}_${it.displayName}" }
                ) { item ->
                    when (item.kind) {
                        SharedItemKind.IMAGE, SharedItemKind.VIDEO -> {
                            Box(
                                modifier = Modifier
                                    .size(width = 88.dp, height = 104.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.cardSurface)
                            ) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(item.uri)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = item.displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (item.kind == SharedItemKind.VIDEO) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.62f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        SharedItemKind.AUDIO, SharedItemKind.DOCUMENT -> {
                            val badge = getFileBadgeVisual(item.extension.ifBlank { item.displayName })
                            val accent = Color(badge.accentColorHex)
                            Column(
                                modifier = Modifier
                                    .width(116.dp)
                                    .height(104.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.cardSurface)
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(accent.copy(alpha = 0.16f))
                                        .padding(horizontal = 7.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = if (item.kind == SharedItemKind.AUDIO) "AUDIO" else badge.extensionLabel,
                                        color = accent,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Column {
                                    Text(
                                        text = item.displayName.ifBlank { "File" },
                                        color = colors.textMain,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (item.sizeBytes > 0L) {
                                        Text(
                                            text = ChatMediaLimiter.formatFileSize(item.sizeBytes),
                                            color = colors.textMuted,
                                            fontSize = 10.sp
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
private fun DocumentOrAudioPreviewCard(item: SharedMediaItem) {
    val colors = LocalOscellionColors.current
    val badge = getFileBadgeVisual(item.extension.ifBlank { item.displayName })
    val accent = if (item.kind == SharedItemKind.AUDIO) Color(0xFFFF375F) else Color(badge.accentColorHex)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.cardSurface)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            if (item.kind == SharedItemKind.AUDIO) {
                Icon(
                    imageVector = Lucide.Music,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(24.dp)
                )
            } else {
                Text(
                    text = badge.extensionLabel,
                    color = accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.displayName.ifBlank { "Shared File" },
                color = colors.textMain,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            val subtitle = buildList {
                add(if (item.kind == SharedItemKind.AUDIO) "Audio Track" else badge.typeDescription)
                if (item.sizeBytes > 0L) add(ChatMediaLimiter.formatFileSize(item.sizeBytes))
            }.joinToString(" • ")
            Text(
                text = subtitle,
                color = colors.textMuted,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun RecipientChipItem(
    recipient: ResolvedRecipient,
    isSelected: Boolean,
    onToggle: () -> Unit
) {
    val colors = LocalOscellionColors.current
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .width(68.dp)
            .clickable(onClick = onToggle),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(56.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .border(
                        width = if (isSelected) 2.5.dp else 1.dp,
                        color = if (isSelected) colors.primary else colors.cardBorderSubtle,
                        shape = CircleShape
                    )
                    .padding(if (isSelected) 2.dp else 0.dp)
                    .clip(CircleShape)
                    .background(colors.inputBg),
                contentAlignment = Alignment.Center
            ) {
                if (recipient.avatarUrl.isNotBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(recipient.avatarUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = recipient.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (recipient.room.isGroup) {
                    Icon(
                        imageVector = Lucide.Users,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Text(
                        text = recipient.displayName.take(1).uppercase(),
                        color = colors.textMain,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(colors.primary)
                        .border(2.dp, colors.cardSurface, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = colors.onPrimary,
                        modifier = Modifier.size(12.dp)
                    )
                }
            } else if (recipient.isOnline) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(13.dp)
                        .clip(CircleShape)
                        .background(colors.onlineStatus)
                        .border(2.dp, colors.cardSurface, CircleShape)
                )
            }
        }

        Spacer(modifier = Modifier.height(5.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = recipient.displayName,
                color = if (isSelected) colors.primary else colors.textMain,
                fontSize = 11.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (recipient.isVerified) {
                Spacer(modifier = Modifier.width(2.dp))
                VerifiedBadge(
                    size = 11.dp,
                    tone = recipient.verifiedTone
                )
            }
        }
    }
}

@Composable
private fun ShareActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    val colors = LocalOscellionColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accentColor.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(20.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = colors.textMain,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = colors.textMuted,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            tint = colors.textMuted,
            modifier = Modifier.size(16.dp)
        )
    }
}

private fun buildShareSummaryLabel(
    sharedData: SharedIncomingData,
    items: List<SharedMediaItem>
): String {
    if (items.isEmpty()) {
        return if (sharedData.hasText) "Shared text / link" else ""
    }
    if (items.size == 1) {
        val single = items.first()
        val typeLabel = when (single.kind) {
            SharedItemKind.IMAGE -> "Photo"
            SharedItemKind.VIDEO -> "Video"
            SharedItemKind.AUDIO -> "Audio"
            SharedItemKind.DOCUMENT -> "File"
        }
        return if (single.sizeBytes > 0L) {
            "$typeLabel • ${ChatMediaLimiter.formatFileSize(single.sizeBytes)}"
        } else {
            typeLabel
        }
    }
    val totalBytes = items.sumOf { it.sizeBytes.coerceAtLeast(0L) }
    return if (totalBytes > 0L) {
        "${items.size} items • ${ChatMediaLimiter.formatFileSize(totalBytes)}"
    } else {
        "${items.size} items"
    }
}
