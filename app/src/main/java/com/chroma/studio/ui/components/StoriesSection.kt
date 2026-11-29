package com.chroma.studio.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chroma.studio.model.Story
import com.chroma.studio.model.UserStoryGroup
import com.chroma.studio.ui.theme.LocalOscellionColors
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus

@Composable
fun StoriesSection(
    stories: List<UserStoryGroup>,
    isLoading: Boolean,
    onAddStoryClick: () -> Unit = {},
    isCurrentUser: Boolean = true,
    hasMyStory: Boolean = false,
    myStoryAvatarUrl: String = "",
    myStoryGender: String? = null,
    myStoriesList: List<Story> = emptyList(),
    isMyStoryVerified: Boolean = false,
    isUploading: Boolean = false,
    isUploadFailed: Boolean = false,
    onRetryUpload: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
    gapColor: Color? = null,
    onMyStoryClick: (() -> Unit)? = null,
    onStoryClick: ((groupIndex: Int) -> Unit)? = null
) {
    val colors = LocalOscellionColors.current
    val isDark = colors.isDark
    val effectiveGapColor = gapColor ?: (if (isDark) Color(0xFF161A22) else Color.White)

    val storyShimmerBrush = if (isLoading) {
        val shimmerTransition = rememberInfiniteTransition(label = "story_shimmer")
        val shimmerTranslate by shimmerTransition.animateFloat(
            initialValue = -250f,
            targetValue = 850f,
            animationSpec = infiniteRepeatable(
                animation = tween(1200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "story_shimmer_translate"
        )
        Brush.linearGradient(
            colors = if (isDark) {
                listOf(Color(0xFF1E2028), Color(0xFF2F323D), Color(0xFF1E2028))
            } else {
                listOf(Color(0xFFE5E9F0), Color(0xFFF4F7FB), Color(0xFFE5E9F0))
            },
            start = Offset(shimmerTranslate, 0f),
            end = Offset(shimmerTranslate + 250f, 100f)
        )
    } else {
        androidx.compose.ui.graphics.SolidColor(Color.Transparent)
    }

    LazyRow(
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        // "Your story" / "My Story"
        if (isCurrentUser) {
            item(key = "my_story") {
                if (isLoading) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(74.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(storyShimmerBrush)
                        )
                        Spacer(Modifier.height(5.dp))
                        Box(
                            modifier = Modifier
                                .width(48.dp)
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(storyShimmerBrush)
                        )
                    }
                } else {
                    val myStoryInteractionSource = remember { MutableInteractionSource() }
                    val isMyStoryPressed by myStoryInteractionSource.collectIsPressedAsState()
                    val myStoryScale by animateFloatAsState(
                        targetValue = if (isMyStoryPressed) 0.92f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "my_story_scale"
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(74.dp)
                            .graphicsLayer {
                                scaleX = myStoryScale
                                scaleY = myStoryScale
                            }
                            .clickable(
                                interactionSource = myStoryInteractionSource,
                                indication = null
                            ) {
                                if (isUploadFailed && onRetryUpload != null) {
                                    onRetryUpload()
                                } else if (hasMyStory && onMyStoryClick != null) {
                                    onMyStoryClick()
                                } else {
                                    onAddStoryClick()
                                }
                            }
                    ) {
                        val hasOnlyFriendStory = myStoriesList.any { it.audienceType == "only_friends" }
                        val optimisticStory = myStoriesList.firstOrNull()
                        val effectiveAvatar = if (optimisticStory != null && optimisticStory.mediaUrl.isNotBlank() && !optimisticStory.mediaUrl.startsWith("text:") && !optimisticStory.mediaUrl.startsWith("markdown://")) {
                            optimisticStory.mediaUrl
                        } else {
                            myStoryAvatarUrl
                        }
                        AppleStatusAvatar(
                            name = "You",
                            avatarUrl = effectiveAvatar,
                            size = 68.dp,
                            avatarSize = 56.dp,
                            hasStatus = hasMyStory,
                            storyCount = myStoriesList.size.coerceAtLeast(1),
                            isSeen = false,
                            isOnlyFriend = hasOnlyFriendStory,
                            isVerified = isMyStoryVerified,
                            isUploading = isUploading,
                            isUploadFailed = isUploadFailed,
                            showAddBadge = true,
                            gender = myStoryGender,
                            isDark = isDark,
                            gapColor = effectiveGapColor,
                            onAddBadgeClick = {
                                if (isUploadFailed && onRetryUpload != null) {
                                    onRetryUpload()
                                } else {
                                    onAddStoryClick()
                                }
                            }
                        )

                        Spacer(modifier = Modifier.height(5.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (isUploading) {
                                androidx.compose.material3.CircularProgressIndicator(
                                    strokeWidth = 1.6.dp,
                                    color = Color(0xFF0381FE),
                                    modifier = Modifier.size(9.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                            }
                            Text(
                                text = when {
                                    isUploading -> "Sending..."
                                    isUploadFailed -> "Failed • Retry"
                                    else -> "Your story"
                                },
                                color = when {
                                    isUploading -> Color(0xFF0381FE)
                                    isUploadFailed -> Color(0xFFFF3B30)
                                    hasMyStory -> colors.textMain
                                    else -> colors.textMain.copy(alpha = 0.82f)
                                },
                                fontSize = 11.5.sp,
                                fontWeight = if (isUploading || isUploadFailed || hasMyStory) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        // Friends' / Active Users' Stories
        if (isLoading) {
            items(5) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(74.dp)) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(storyShimmerBrush)
                    )
                    Spacer(Modifier.height(5.dp))
                    Box(
                        modifier = Modifier
                            .width(48.dp)
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(storyShimmerBrush)
                    )
                }
            }
        } else {
            items(stories.size, key = { stories[it].userProfile.uid.ifBlank { "story_group_$it" } }) { index ->
                val storyGroup = stories[index]
                val profile = storyGroup.userProfile
                val displayName = profile.displayName.ifBlank { "User" }
                val firstName = displayName.split(Regex("\\s+")).firstOrNull() ?: displayName
                val avatarUrl = profile.avatarUrl
                val isSeen = storyGroup.allSeen
                val presence = com.chroma.studio.data.OnlineStatusManager.rememberUserPresence(profile.uid)
                val isOnline = presence.online && profile.showOnlineStatus
                val hasStories = storyGroup.stories.isNotEmpty()

                val itemInteractionSource = remember { MutableInteractionSource() }
                val isItemPressed by itemInteractionSource.collectIsPressedAsState()
                val itemScale by animateFloatAsState(
                    targetValue = if (isItemPressed) 0.92f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "story_item_scale"
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(74.dp)
                        .graphicsLayer {
                            scaleX = itemScale
                            scaleY = itemScale
                        }
                        .clickable(
                            interactionSource = itemInteractionSource,
                            indication = null
                        ) { onStoryClick?.invoke(index) }
                ) {
                    val hasOnlyFriendStory = storyGroup.stories.any { it.audienceType == "only_friends" }
                    val isVerified = profile.verified
                    AppleStatusAvatar(
                        name = displayName,
                        avatarUrl = avatarUrl,
                        size = 68.dp,
                        avatarSize = 56.dp,
                        hasStatus = hasStories,
                        storyCount = storyGroup.stories.size,
                        isSeen = isSeen,
                        isOnlyFriend = hasOnlyFriendStory,
                        isVerified = isVerified,
                        isPro = profile.isPro,
                        isOnline = isOnline,
                        showAddBadge = false,
                        gender = profile.gender,
                        isDark = isDark,
                        gapColor = effectiveGapColor
                    )

                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = firstName,
                        color = if (!isSeen && hasStories) colors.textMain else colors.textMain.copy(alpha = 0.62f),
                        fontSize = 11.5.sp,
                        fontWeight = if (!isSeen && hasStories) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
