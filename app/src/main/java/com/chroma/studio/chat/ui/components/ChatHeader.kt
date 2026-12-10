package com.chroma.studio.chat.ui.components

import com.chroma.studio.ui.components.VerifiedBadge

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import coil.compose.AsyncImage
import com.chroma.studio.ui.components.IosAvatarView
import com.chroma.studio.chat.data.AccentColorType
import com.chroma.studio.chat.data.ChatConversation
import com.chroma.studio.chat.sound.SoundManager
import com.chroma.studio.chat.ui.theme.LocalChatColors
import com.chroma.studio.ui.components.AiWaveSphereIcon
import com.chroma.studio.ui.components.IosDropdownMenu
import com.chroma.studio.ui.components.IosDropdownMenuDivider
import com.chroma.studio.ui.components.IosDropdownMenuItem
import com.chroma.studio.ui.components.IosDropdownSectionGap
import com.chroma.studio.ui.components.IosDropdownSectionHeader

@Composable
fun ChatHeader(
    activeChat: ChatConversation,
    unreadBadgeCount: Int,
    isSearchOpen: Boolean,
    searchInsideQuery: String,
    searchMatchCount: Int,
    currentSearchIndex: Int = 0,
    onNextSearchMatch: () -> Unit = {},
    onPrevSearchMatch: () -> Unit = {},
    isCallActive: Boolean,
    callType: String,
    callDurationSec: Int,
    onBackClick: () -> Unit,
    onProfileClick: () -> Unit,
    onSearchToggle: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onAudioCallClick: () -> Unit,
    onVideoCallClick: () -> Unit,
    onAppearanceToggle: () -> Unit,
    onAccentCycle: () -> Unit,
    onWallpaperCycle: () -> Unit,
    onOpenAppearanceSettings: () -> Unit = {},
    onOpenSharedGallery: () -> Unit = {},
    onSelectMessagesClick: () -> Unit = {},
    onCreatePollClick: () -> Unit,
    onMuteToggle: () -> Unit,
    onExportTranscript: () -> Unit,
    onClearChat: () -> Unit,
    onBlockUser: () -> Unit,
    onUnpinMessage: () -> Unit,
    onEndCall: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalChatColors.current
    var showMenu by remember { mutableStateOf(false) }

    Surface(
        color = colors.headerBg,
        shadowElevation = 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {

            // ── Main Navigation Bar ──────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Left: Back + Profile
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    // Back button
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onBackClick() }
                            .padding(horizontal = 4.dp, vertical = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(0.dp)
                        ) {
                            Icon(Lucide.ChevronLeft, contentDescription = "Back", tint = colors.textDark, modifier = Modifier.size(28.dp))
                            if (unreadBadgeCount > 0) {
                                Text(
                                    text = unreadBadgeCount.toString(),
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = colors.textDark,
                                    modifier = Modifier.offset(x = (-4).dp)
                                )
                            }
                        }
                    }

                    // Profile trigger
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onProfileClick() }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Avatar with online pulsing indicator
                        Box(
                            modifier = Modifier.size(40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            IosAvatarView(
                                name = activeChat.name,
                                avatarUrl = activeChat.avatar,
                                size = 40.dp,
                                isGroup = activeChat.type == "group",
                                isOnline = activeChat.online,
                                statusRingColor = colors.headerBg
                            )
                        }

                        // Name + status
                        Column(
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = activeChat.name,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (activeChat.isVerified) {
                                    VerifiedBadge(
                                        size = 16.dp,
                                        tone = activeChat.verifiedTone
                                    )
                                }
                                if (activeChat.isMuted) {
                                    LucideBellOff(tint = colors.textMuted, size = 13.dp)
                                }
                            }
                            val isActivity = activeChat.statusText.contains("typing", ignoreCase = true) || activeChat.statusText.contains("recording", ignoreCase = true)
                            val isRecording = activeChat.statusText.contains("recording", ignoreCase = true)
                            val headerStatusText = when {
                                activeChat.isBlocked -> "Blocked"
                                isActivity -> activeChat.statusText
                                activeChat.online -> "online"
                                activeChat.statusText.isNotBlank() -> activeChat.statusText
                                else -> "Offline"
                            }
                            val headerStatusColor = when {
                                activeChat.isBlocked -> colors.textMuted
                                isActivity -> colors.success
                                activeChat.online -> colors.success
                                else -> colors.textMuted
                            }

                            AnimatedContent(
                                targetState = Triple(headerStatusText, headerStatusColor, isRecording),
                                transitionSpec = {
                                    (slideInVertically(animationSpec = tween(220, easing = FastOutSlowInEasing)) { height -> height / 2 } + fadeIn(tween(220)))
                                        .togetherWith(slideOutVertically(animationSpec = tween(180, easing = FastOutSlowInEasing)) { height -> -height / 2 } + fadeOut(tween(180)))
                                },
                                label = "headerStatusAnim"
                            ) { (statusText, statusColor, isRec) ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                                ) {
                                    if (isRec) {
                                        val infMic = rememberInfiniteTransition(label = "headerMicPulse")
                                        val micAlpha by infMic.animateFloat(
                                            initialValue = 0.45f,
                                            targetValue = 1f,
                                            animationSpec = infiniteRepeatable(
                                                animation = tween(550, easing = LinearEasing),
                                                repeatMode = RepeatMode.Reverse
                                            ),
                                            label = "micAlpha"
                                        )
                                        LucideMic(tint = statusColor.copy(alpha = micAlpha), size = 12.dp)
                                    }
                                    Text(
                                        text = statusText,
                                        fontSize = 12.sp,
                                        lineHeight = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = statusColor,
                                        fontWeight = if (activeChat.online || isActivity) FontWeight.Medium else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }

                // Right: Actions
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy((-2).dp)
                ) {
                    // Search
                    IconButton(onClick = onSearchToggle, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Lucide.Search,
                            contentDescription = "Search",
                            tint = colors.textDark,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    var showGroupCallUnavailableDialog by remember { mutableStateOf(false) }
                    if (showGroupCallUnavailableDialog) {
                        com.chroma.studio.ui.components.IosAlertDialog(
                            title = "Feature isn't available at this time",
                            message = "Group audio and video calling is not available at this time. Please use 1-to-1 direct calls.",
                            confirmText = "Try again later",
                            onConfirm = { showGroupCallUnavailableDialog = false },
                            dismissText = null,
                            onDismiss = { showGroupCallUnavailableDialog = false }
                        )
                    }

                    // Audio call
                    IconButton(
                        onClick = {
                            if (activeChat.isGroup) {
                                showGroupCallUnavailableDialog = true
                            } else {
                                onAudioCallClick()
                            }
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Lucide.Phone,
                            contentDescription = "Call",
                            tint = if (activeChat.isGroup) colors.textDark.copy(alpha = 0.4f) else colors.textDark,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    // Video call
                    IconButton(
                        onClick = {
                            if (activeChat.isGroup) {
                                showGroupCallUnavailableDialog = true
                            } else {
                                onVideoCallClick()
                            }
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Lucide.Video,
                            contentDescription = "Video",
                            tint = if (activeChat.isGroup) colors.textDark.copy(alpha = 0.4f) else colors.textDark,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Overflow menu
                    Box {
                        IconButton(
                            onClick = { showMenu = !showMenu },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Lucide.EllipsisVertical,
                                contentDescription = "More Options",
                                tint = colors.textDark,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IosDropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            minWidth = 236.dp,
                            maxWidth = 264.dp,
                            darkOverride = !colors.isLight
                        ) {
                            val isGroup = activeChat.type == "group"

                            IosDropdownSectionHeader(
                                title = if (isGroup) "GROUP" else "CONTACT",
                                darkOverride = !colors.isLight
                            )
                            IosDropdownMenuItem(
                                text = if (isGroup) "Group Info" else "Contact Info",
                                icon = Lucide.Info,
                                darkOverride = !colors.isLight,
                                onClick = { showMenu = false; onProfileClick() }
                            )
                            IosDropdownMenuDivider(darkOverride = !colors.isLight)
                            IosDropdownMenuItem(
                                text = "Mute Notifications",
                                icon = if (activeChat.isMuted) Lucide.Bell else Lucide.BellOff,
                                badgeText = if (activeChat.isMuted) "On" else "Off",
                                isSelected = activeChat.isMuted,
                                accentColor = colors.iosBlue,
                                darkOverride = !colors.isLight,
                                onClick = { showMenu = false; onMuteToggle() }
                            )

                            IosDropdownSectionGap(darkOverride = !colors.isLight)
                            IosDropdownSectionHeader(
                                title = "APPEARANCE",
                                darkOverride = !colors.isLight
                            )
                            IosDropdownMenuItem(
                                text = "Chat Themes",
                                iconContent = { AiWaveSphereIcon(modifier = Modifier.size(16.dp)) },
                                darkOverride = !colors.isLight,
                                onClick = {
                                    showMenu = false
                                    onOpenAppearanceSettings()
                                }
                            )
                            IosDropdownMenuDivider(darkOverride = !colors.isLight)
                            IosDropdownMenuItem(
                                text = "Color Mode",
                                icon = Lucide.Moon,
                                badgeText = if (colors.isLight) "Light" else "Dark",
                                darkOverride = !colors.isLight,
                                onClick = { showMenu = false; onAppearanceToggle() }
                            )

                            IosDropdownSectionGap(darkOverride = !colors.isLight)
                            IosDropdownSectionHeader(
                                title = "CHAT & MEDIA",
                                darkOverride = !colors.isLight
                            )
                            IosDropdownMenuItem(
                                text = "Media, Links & Docs",
                                icon = Lucide.Image,
                                darkOverride = !colors.isLight,
                                onClick = { showMenu = false; onOpenSharedGallery() }
                            )
                            IosDropdownMenuDivider(darkOverride = !colors.isLight)
                            IosDropdownMenuItem(
                                text = "Select Messages",
                                icon = Lucide.CheckCheck,
                                darkOverride = !colors.isLight,
                                onClick = { showMenu = false; onSelectMessagesClick() }
                            )
                            IosDropdownMenuDivider(darkOverride = !colors.isLight)
                            IosDropdownMenuItem(
                                text = "Create Poll",
                                icon = Lucide.ChartColumn,
                                darkOverride = !colors.isLight,
                                onClick = { showMenu = false; onCreatePollClick() }
                            )
                            IosDropdownMenuDivider(darkOverride = !colors.isLight)
                            IosDropdownMenuItem(
                                text = "Export Transcript",
                                icon = Lucide.Download,
                                darkOverride = !colors.isLight,
                                onClick = { showMenu = false; onExportTranscript() }
                            )
                            IosDropdownMenuDivider(darkOverride = !colors.isLight)
                            IosDropdownMenuItem(
                                text = "Clear Chat",
                                icon = Lucide.Trash2,
                                darkOverride = !colors.isLight,
                                onClick = { showMenu = false; onClearChat() }
                            )

                            IosDropdownSectionGap(darkOverride = !colors.isLight)
                            IosDropdownMenuItem(
                                text = if (isGroup) "Leave Group"
                                else (if (activeChat.isBlocked) "Unblock Contact" else "Block Contact"),
                                icon = Lucide.Ban,
                                isDestructive = true,
                                darkOverride = !colors.isLight,
                                onClick = { showMenu = false; onBlockUser() }
                            )
                        }
                    }
                }
            }

            // ── Pinned Message Banner ──────────────────────────────────
            AnimatedVisibility(
                visible = activeChat.pinnedMessage != null,
                enter = expandVertically(
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(animationSpec = tween(200)),
                exit = shrinkVertically(animationSpec = tween(150)) + fadeOut(animationSpec = tween(150))
            ) {
                if (activeChat.pinnedMessage != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surfaceSecondary)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(24.dp)
                                    .background(colors.iosBlue, RoundedCornerShape(2.dp))
                            )
                            Column {
                                Text(
                                    text = "Pinned Message",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.iosBlue,
                                    lineHeight = 13.sp
                                )
                                Text(
                                    text = activeChat.pinnedMessage,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = colors.textDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clickable { onUnpinMessage() },
                            contentAlignment = Alignment.Center
                        ) {
                            PhosphorCloseX(tint = colors.textMuted, size = 12.dp)
                        }
                    }
                }
            }

            // ── In-Chat Search Bar ──────────────────────────────────
            AnimatedVisibility(
                visible = isSearchOpen,
                enter = expandVertically(
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(animationSpec = tween(200)),
                exit = shrinkVertically(animationSpec = tween(150)) + fadeOut(animationSpec = tween(150))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceSecondary)
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PhosphorMagnifyingGlass(tint = colors.textMuted, size = 15.dp)
                    BasicTextField(
                        value = searchInsideQuery,
                        onValueChange = onSearchQueryChange,
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        cursorBrush = SolidColor(colors.iosBlue),
                        textStyle = TextStyle(
                            fontSize = 15.sp,
                            color = colors.textDark,
                            fontWeight = FontWeight.Normal
                        ),
                        decorationBox = { inner ->
                            if (searchInsideQuery.isEmpty()) {
                                Text(
                                    "Search in Conversation",
                                    fontSize = 15.sp,
                                    color = colors.textMuted
                                )
                            }
                            inner()
                        }
                    )
                    if (searchInsideQuery.isNotEmpty()) {
                        val indicatorText = if (searchMatchCount > 0) {
                            "$currentSearchIndex of $searchMatchCount"
                        } else {
                            "No results"
                        }
                        Text(
                            text = indicatorText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (searchMatchCount > 0) colors.iosBlue else colors.textMuted
                        )

                        if (searchMatchCount > 0) {
                            // Prev Match Button (▲)
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .clickable { onPrevSearchMatch() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Lucide.ChevronUp,
                                    contentDescription = "Previous match",
                                    tint = colors.textDark,
                                    modifier = Modifier.size(17.dp)
                                )
                            }

                            // Next Match Button (▼)
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .clickable { onNextSearchMatch() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Lucide.ChevronDown,
                                    contentDescription = "Next match",
                                    tint = colors.textDark,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .clickable { onSearchToggle() },
                        contentAlignment = Alignment.Center
                    ) {
                        PhosphorCloseX(tint = colors.textMuted, size = 12.dp)
                    }
                }
            }

            // ── Active Call Banner ──────────────────────────────────
            AnimatedVisibility(visible = isCallActive) {
                val min = callDurationSec / 60
                val sec = callDurationSec % 60
                val durationStr = "$min:${sec.toString().padStart(2, '0')}"

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF34C759))
                        .padding(horizontal = 16.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BlinkingDot(Color.White)
                        Text(
                            text = "$callType · ${activeChat.name}",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Text(
                            text = durationStr,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                    Button(
                        onClick = onEndCall,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White.copy(alpha = 0.25f)
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 5.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Text(
                            "End",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            // ── Hairline Bottom Separator ──────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.5.dp)
                    .background(colors.separator)
            )
        }
    }
}

// Private MenuDivider and AppleMenuItem removed — ChatHeader now uses shared IosDropdownMenu system.

