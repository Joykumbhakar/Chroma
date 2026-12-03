package com.chroma.studio.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.chroma.studio.model.UserProfile
import com.chroma.studio.ui.theme.InterFontFamily
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.UserCheck
import com.composables.icons.lucide.UserPlus
import com.composables.icons.lucide.UserX

/**
 * Compact profile suggestion card matching `profile_card.html` for Explore & Search "Accounts suggestions".
 */
@Composable
fun ExploreProfileSuggestionCard(
    user: UserProfile,
    isFollowing: Boolean,
    isDark: Boolean,
    onCardClick: () -> Unit,
    onFollowClick: () -> Unit,
    onRemoveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardBg = if (isDark) Color(0xFF17171A) else Color.White
    val borderColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFE5E7EB)
    val primaryText = if (isDark) Color(0xFFF8FAFC) else Color(0xFF000000)
    val handleTextColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF6B7280)
    val bioTextColor = if (isDark) Color(0xFFD1D5DB) else Color(0xFF3B3B3B)
    val cobaltBlue = Color(0xFF0066C0)
    val outlineAccent = if (isDark) Color(0xFF38BDF8) else cobaltBlue

    val followContainerColor by animateColorAsState(
        targetValue = when {
            isFollowing && isDark -> cobaltBlue.copy(alpha = 0.24f)
            isFollowing -> Color(0xFFE8F2FC)
            else -> cobaltBlue
        },
        animationSpec = tween(180),
        label = "suggestionFollowBg"
    )
    val followContentColor by animateColorAsState(
        targetValue = when {
            isFollowing && isDark -> Color(0xFF60A5FA)
            isFollowing -> cobaltBlue
            else -> Color.White
        },
        animationSpec = tween(180),
        label = "suggestionFollowFg"
    )

    val displayName = user.displayName.ifBlank { user.username.ifBlank { "Oscellion Creator" } }
    val handle = "@${user.username.ifBlank { displayName.lowercase().replace(" ", "") }}"
    val bioLine = user.bio.takeIf { it.isNotBlank() }
        ?: user.role.takeIf { it.isNotBlank() }
        ?: "Creator on Oscellion"

    val cardShape = RoundedCornerShape(26.dp)

    Surface(
        modifier = modifier
            .width(284.dp)
            .clip(cardShape)
            .clickable(onClick = onCardClick),
        shape = cardShape,
        color = cardBg,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.fillMaxWidth()) {
                // ── Top Cover Banner (80.dp) with Decorative Geometric Circles ──
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xFF0066C0),
                                    Color(0xFF007AFF),
                                    Color(0xFF3897F0)
                                )
                            )
                        )
                ) {
                    if (user.bannerUrl.isNotBlank()) {
                        AsyncImage(
                            model = user.bannerUrl,
                            contentDescription = "$displayName cover banner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(0.85f)
                        )
                    }
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Top-right and bottom-left subtle translucent decorative circles
                        drawCircle(
                            color = Color.White.copy(alpha = 0.10f),
                            radius = 56.dp.toPx(),
                            center = Offset(size.width - 24.dp.toPx(), 24.dp.toPx())
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.10f),
                            radius = 48.dp.toPx(),
                            center = Offset(72.dp.toPx(), size.height + 8.dp.toPx())
                        )
                    }
                }

                // ── Rounded Content Surface overlapping Banner by 16.dp ──
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 64.dp)
                        .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                        .background(cardBg)
                        .padding(start = 20.dp, end = 20.dp, top = 44.dp, bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = displayName,
                            fontFamily = InterFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.5.sp,
                            letterSpacing = (-0.25).sp,
                            color = primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (user.verified) {
                            Spacer(modifier = Modifier.width(4.dp))
                            VerifiedBadge(
                                size = 18.dp,
                                tone = user.verifiedTone,
                                userId = user.uid
                            )
                        }
                    }

                    Text(
                        text = handle,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 12.sp,
                        color = handleTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )

                    Text(
                        text = bioLine,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 12.sp,
                        color = bioTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                    )
                }

                // ── Centered Avatar Straddling Banner/Card Seam (50% / 50%) ──
                Box(
                    modifier = Modifier
                        .padding(top = 28.dp)
                        .size(72.dp)
                        .align(Alignment.TopCenter)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(Color(0xFFE8F2FC))
                            .border(4.dp, cardBg, CircleShape)
                            .padding(4.dp)
                    ) {
                        IosAvatarView(
                            name = displayName,
                            avatarUrl = user.avatarUrl,
                            size = 64.dp
                        )
                    }
                    if (user.online) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .offset(x = (-2).dp, y = (-2).dp)
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF22C55E))
                                .border(2.dp, cardBg, CircleShape)
                        )
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.fillMaxWidth(),
                thickness = 1.dp,
                color = borderColor
            )

            // ── 2-Column Follow / Remove Action Row ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SuggestionCardActionPill(
                    label = if (isFollowing) "Following" else "Follow",
                    icon = if (isFollowing) Lucide.UserCheck else Lucide.UserPlus,
                    containerColor = followContainerColor,
                    contentColor = followContentColor,
                    borderStroke = null,
                    modifier = Modifier.weight(1f),
                    onClick = onFollowClick
                )
                SuggestionCardActionPill(
                    label = "Remove",
                    icon = Lucide.UserX,
                    containerColor = cardBg,
                    contentColor = outlineAccent,
                    borderStroke = BorderStroke(1.5.dp, outlineAccent),
                    modifier = Modifier.weight(1f),
                    onClick = onRemoveClick
                )
            }
        }
    }
}

@Composable
private fun SuggestionCardActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    containerColor: Color,
    contentColor: Color,
    borderStroke: BorderStroke?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "suggestionPillScale"
    )
    Surface(
        modifier = modifier
            .height(34.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        shape = CircleShape,
        color = containerColor,
        border = borderStroke,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.5.sp,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
