@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.chroma.studio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.chroma.studio.chat.sound.SoundManager
import com.chroma.studio.model.UserProfile
import com.chroma.studio.ui.components.VerifiedBadge
import com.chroma.studio.ui.theme.LocalOscellionColors
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.X

@Composable
fun PrivateSuggestedCreatorsSection(
    suggestions: List<UserProfile>,
    mutualIds: Set<String>,
    followingIds: Set<String>,
    requestedIds: Set<String>,
    onOpenProfile: (String) -> Unit,
    onToggleFollow: (UserProfile) -> Unit,
    onDismissSuggestion: (String) -> Unit,
    onSeeAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalOscellionColors.current
    val safeSuggestions = suggestions.distinctBy { it.uid }
    if (safeSuggestions.isEmpty()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Suggested for you",
                color = colors.textMain,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "See all",
                color = if (colors.isDark) Color(0xFF0A84FF) else Color(0xFF0064FA),
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        SoundManager.playReaction()
                        onSeeAll()
                    }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(
                items = safeSuggestions.take(12),
                key = { creator -> "sugg_${creator.uid}" }
            ) { creator ->
                val isFollowing = followingIds.contains(creator.uid)
                val isRequested = requestedIds.contains(creator.uid)
                SuggestedCreatorCard(
                    creator = creator,
                    isMutual = mutualIds.contains(creator.uid),
                    isFollowing = isFollowing,
                    isRequested = isRequested,
                    onClick = { onOpenProfile(creator.uid) },
                    onToggleFollow = { onToggleFollow(creator) },
                    onDismiss = { onDismissSuggestion(creator.uid) }
                )
            }
        }
    }
}

@Composable
private fun SuggestedCreatorCard(
    creator: UserProfile,
    isMutual: Boolean,
    isFollowing: Boolean,
    isRequested: Boolean,
    onClick: () -> Unit,
    onToggleFollow: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalOscellionColors.current
    val isDark = colors.isDark
    val cardBg = if (isDark) Color(0xFF1C1E26) else Color.White
    val borderColor = if (isDark) Color(0xFF2A2D38) else Color(0xFFE6EAF2)

    Box(
        modifier = Modifier
            .width(150.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable {
                SoundManager.playReaction()
                onClick()
            }
            .padding(12.dp)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(24.dp)
                .clip(CircleShape)
                .clickable {
                    SoundManager.playReaction()
                    onDismiss()
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Lucide.X,
                contentDescription = "Dismiss suggestion",
                tint = colors.textMuted,
                modifier = Modifier.size(14.dp)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SuggestedCreatorAvatar(
                avatarUrl = creator.avatarUrl,
                fallbackName = creator.displayName.ifBlank { creator.username },
                size = 66.dp
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = creator.username.ifBlank { creator.displayName }.ifBlank { "creator" },
                    color = colors.textMain,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (creator.verified) {
                    Spacer(Modifier.width(4.dp))
                    VerifiedBadge(
                        size = 13.dp,
                        tone = creator.verifiedTone,
                        userId = creator.uid,
                        showGlow = false
                    )
                }
            }

            Text(
                text = if (isMutual) {
                    "Mutual connection"
                } else {
                    creator.displayName.ifBlank { "Oscellion Creator" }
                },
                color = colors.textMuted,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(2.dp))

            SuggestedFollowPillButton(
                isFollowing = isFollowing,
                isRequested = isRequested,
                onClick = onToggleFollow,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun SuggestedCreatorsSeeAllSheet(
    suggestions: List<UserProfile>,
    mutualIds: Set<String>,
    followingIds: Set<String>,
    requestedIds: Set<String>,
    onOpenProfile: (String) -> Unit,
    onToggleFollow: (UserProfile) -> Unit,
    onDismissSuggestion: (String) -> Unit,
    onDismissSheet: () -> Unit
) {
    val colors = LocalOscellionColors.current
    val isDark = colors.isDark
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val safeSuggestions = suggestions.distinctBy { it.uid }

    ModalBottomSheet(
        onDismissRequest = onDismissSheet,
        sheetState = sheetState,
        containerColor = if (isDark) Color(0xFF14161D) else Color(0xFFF7F8FB),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Suggested for you",
                    color = colors.textMain,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Done",
                    color = if (isDark) Color(0xFF0A84FF) else Color(0xFF0064FA),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onDismissSheet() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            HorizontalDivider(color = colors.cardBorderSubtle, thickness = 0.5.dp)

            if (safeSuggestions.isEmpty()) {
                Text(
                    text = "No more suggestions right now.",
                    color = colors.textMuted,
                    fontSize = 13.5.sp,
                    modifier = Modifier.padding(24.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 480.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = safeSuggestions,
                        key = { creator -> "sugg_all_${creator.uid}" }
                    ) { creator ->
                        val isFollowing = followingIds.contains(creator.uid)
                        val isRequested = requestedIds.contains(creator.uid)
                        val rowBg = if (isDark) Color(0xFF1C1E26) else Color.White
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(rowBg)
                                .border(1.dp, colors.cardBorderSubtle, RoundedCornerShape(16.dp))
                                .clickable {
                                    onDismissSheet()
                                    onOpenProfile(creator.uid)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SuggestedCreatorAvatar(
                                avatarUrl = creator.avatarUrl,
                                fallbackName = creator.displayName.ifBlank { creator.username },
                                size = 44.dp
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = creator.username.ifBlank { creator.displayName }.ifBlank { "creator" },
                                        color = colors.textMain,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (creator.verified) {
                                        Spacer(Modifier.width(4.dp))
                                        VerifiedBadge(
                                            size = 13.dp,
                                            tone = creator.verifiedTone,
                                            userId = creator.uid,
                                            showGlow = false
                                        )
                                    }
                                }
                                Text(
                                    text = if (mutualIds.contains(creator.uid)) {
                                        "Mutual connection"
                                    } else {
                                        creator.displayName.ifBlank { "Oscellion Creator" }
                                    },
                                    color = colors.textMuted,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            SuggestedFollowPillButton(
                                isFollowing = isFollowing,
                                isRequested = isRequested,
                                onClick = { onToggleFollow(creator) },
                                modifier = Modifier.widthIn(min = 86.dp)
                            )

                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        SoundManager.playReaction()
                                        onDismissSuggestion(creator.uid)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Lucide.X,
                                    contentDescription = "Dismiss",
                                    tint = colors.textMuted,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SuggestedCreatorAvatar(
    avatarUrl: String,
    fallbackName: String,
    size: Dp
) {
    val colors = LocalOscellionColors.current
    if (avatarUrl.isNotBlank()) {
        AsyncImage(
            model = avatarUrl,
            contentDescription = fallbackName,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(colors.glassBg)
                .border(0.75.dp, colors.cardBorderSubtle, CircleShape)
        )
    } else {
        val initial = fallbackName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "O"
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(colors.primary.copy(alpha = 0.14f))
                .border(0.75.dp, colors.cardBorderSubtle, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initial,
                color = colors.primary,
                fontSize = (size.value * 0.36f).sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun SuggestedFollowPillButton(
    isFollowing: Boolean,
    isRequested: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalOscellionColors.current
    val isDark = colors.isDark
    val activeBlue = if (isDark) Color(0xFF0A84FF) else Color(0xFF0064FA)
    val mutedBg = if (isDark) Color(0xFF282B36) else Color(0xFFE9EDF4)
    val label = when {
        isFollowing -> "Following"
        isRequested -> "Requested"
        else -> "Follow"
    }
    val bg = if (isFollowing || isRequested) mutedBg else activeBlue
    val fg = if (isFollowing || isRequested) colors.textMain else Color.White

    Box(
        modifier = modifier
            .height(32.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .clickable {
                SoundManager.playReaction()
                onClick()
            }
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}
