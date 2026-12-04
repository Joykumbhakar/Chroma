package com.chroma.studio.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.chroma.studio.data.OnlineStatusManager
import com.chroma.studio.model.UserProfile
import com.chroma.studio.ui.screens.LiquidWaveBannerCanvas
import com.chroma.studio.ui.screens.OscellionProfilePalette
import com.chroma.studio.ui.theme.InterFontFamily
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.UserCheck
import com.composables.icons.lucide.UserPlus
import com.composables.icons.lucide.UserX
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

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

    LaunchedEffect(user.uid, user.online, user.showOnlineStatus) {
        OnlineStatusManager.seedProfilePresence(user)
    }
    val livePresence = OnlineStatusManager.rememberUserPresence(user.uid)
    val isUserOnline = livePresence.online && user.showOnlineStatus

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
                // ── Top Cover Banner (80.dp) using real user banner (preset drawable, custom URL, or default wave) ──
                ProfileCardBannerBackdrop(
                    bannerUrl = user.bannerUrl,
                    displayName = displayName,
                    isDark = isDark,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp)
                )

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
                    ProfileCardOnlineDot(
                        isOnline = isUserOnline,
                        ringColor = cardBg,
                        dotSize = 14.dp,
                        strokeWidth = 2.dp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = (-1).dp, y = (-1).dp)
                    )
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

/**
 * Compact 4:3 profile suggestion card (`184.dp x 138.dp`) matching
 * `discover_feed_screen_jetpack_compose.kt` & `discover_feed_screen.html`:
 * - Strict 1/3 visible top banner (`46.dp` of `138.dp`)
 * - Rounded-top surface sheet (`topStart/topEnd = 14.dp`) overlapping the banner
 * - Centered half-in / half-out circular avatar (`40.dp`) with online indicator
 * - Scalloped blue verified seal (`#007AFF`) with crisp white checkmark when verified
 * - Single-line truncated bio & hairline divider (`#E5E7EB`)
 * - Compact `Follow`/`Following` & `Remove` pills
 */
@Composable
fun ExploreCompactProfileCard4x3(
    user: UserProfile,
    isFollowing: Boolean,
    isDark: Boolean,
    onCardClick: () -> Unit,
    onFollowClick: () -> Unit,
    onRemoveClick: () -> Unit,
    modifier: Modifier = Modifier,
    cardWidth: Dp = 212.dp,
    cardHeight: Dp = 159.dp
) {
    val context = LocalContext.current
    val visibleBannerHeight = 52.dp

    val canvasColor = if (isDark) Color(0xFF17171A) else Color.White
    val hairlineBorder = if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFFE5E7EB)
    val primaryText = if (isDark) Color(0xFFF8FAFC) else Color(0xFF000000)
    val secondaryText = if (isDark) Color(0xFF94A3B8) else Color(0xFF6B7280)
    val bioText = if (isDark) Color(0xFFD1D5DB) else Color(0xFF3B3B3B)
    val primaryBlue = Color(0xFF0066C0)
    val accentBlue = Color(0xFF007AFF)
    val skyBlue = Color(0xFF3897F0)
    val softBlueTint = if (isDark) primaryBlue.copy(alpha = 0.24f) else Color(0xFFE8F2FC)
    val outlineBlue = if (isDark) Color(0xFF38BDF8) else primaryBlue

    val followBg by animateColorAsState(
        targetValue = if (isFollowing) softBlueTint else primaryBlue,
        animationSpec = tween(180),
        label = "compact4x3FollowBg"
    )
    val followContent by animateColorAsState(
        targetValue = if (isFollowing) outlineBlue else Color.White,
        animationSpec = tween(180),
        label = "compact4x3FollowContent"
    )

    val displayName = user.displayName.ifBlank { user.username.ifBlank { "Oscellion Creator" } }
    val rawUsername = user.username.ifBlank { displayName.lowercase().replace(" ", "") }
    val handle = if (rawUsername.startsWith("@")) rawUsername else "@$rawUsername"
    val bioLine = user.bio.takeIf { it.isNotBlank() }
        ?: user.role.takeIf { it.isNotBlank() }
        ?: "Creator on Oscellion"

    LaunchedEffect(user.uid, user.online, user.showOnlineStatus) {
        OnlineStatusManager.seedProfilePresence(user)
    }
    val livePresence = OnlineStatusManager.rememberUserPresence(user.uid)
    val isUserOnline = livePresence.online && user.showOnlineStatus

    Surface(
        modifier = modifier
            .then(if (cardWidth != Dp.Unspecified) Modifier.width(cardWidth) else Modifier.fillMaxWidth())
            .height(cardHeight)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onCardClick),
        shape = RoundedCornerShape(18.dp),
        color = canvasColor,
        border = BorderStroke(1.dp, hairlineBorder)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // 1. Top Banner Layer (60.dp tall so 14.dp top radius overlaps at y = 52.dp) — real user banner
            ProfileCardBannerBackdrop(
                bannerUrl = user.bannerUrl,
                displayName = displayName,
                isDark = isDark,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
            )

            // 2. Overlapping Surface Sheet (Starts strictly at y = 52.dp)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = visibleBannerHeight)
                    .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                    .background(canvasColor)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(top = 24.dp, start = 12.dp, end = 12.dp, bottom = 3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = displayName,
                            color = primaryText,
                            fontFamily = InterFontFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (user.verified) {
                            Spacer(modifier = Modifier.width(3.dp))
                            VerifiedBadge(
                                size = 14.dp,
                                tone = user.verifiedTone,
                                userId = user.uid
                            )
                        }
                    }

                    Text(
                        text = handle,
                        color = secondaryText,
                        fontFamily = InterFontFamily,
                        fontSize = 9.5.sp,
                        lineHeight = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = bioLine,
                        color = bioText,
                        fontFamily = InterFontFamily,
                        fontSize = 9.5.sp,
                        lineHeight = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 1.dp)
                    )
                }

                HorizontalDivider(
                    thickness = 1.dp,
                    color = hairlineBorder
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(canvasColor)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(26.dp)
                            .clip(CircleShape)
                            .background(followBg)
                            .clickable(onClick = onFollowClick),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isFollowing) Lucide.UserCheck else Lucide.UserPlus,
                            contentDescription = null,
                            tint = followContent,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (isFollowing) "Following" else "Follow",
                            color = followContent,
                            fontFamily = InterFontFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(26.dp)
                            .clip(CircleShape)
                            .background(canvasColor)
                            .border(1.dp, outlineBlue, CircleShape)
                            .clickable(onClick = onRemoveClick),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Lucide.UserX,
                            contentDescription = null,
                            tint = outlineBlue,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Remove",
                            color = outlineBlue,
                            fontFamily = InterFontFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }

            // 3. Centered Half-In / Half-Out Avatar (46.dp straddling y = 52.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = visibleBannerHeight - 23.dp)
                    .size(46.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(Color(0xFFE8F2FC))
                        .border(2.5.dp, canvasColor, CircleShape)
                        .padding(2.5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    IosAvatarView(
                        name = displayName,
                        avatarUrl = user.avatarUrl,
                        size = 40.dp
                    )
                }

                ProfileCardOnlineDot(
                    isOnline = isUserOnline,
                    ringColor = canvasColor,
                    dotSize = 12.dp,
                    strokeWidth = 1.5.dp,
                    modifier = Modifier.align(Alignment.BottomEnd)
                )
            }
        }
    }
}

/**
 * Renders the user's real profile banner:
 * 1. Curated preset drawable (`preset:wave_X`)
 * 2. Custom uploaded banner image URL at full crisp opacity
 * 3. Signature [LiquidWaveBannerCanvas] default backdrop when no custom banner is set
 */
@Composable
private fun ProfileCardBannerBackdrop(
    bannerUrl: String,
    displayName: String,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cleanBanner = bannerUrl.trim()
    val presetBannerRes = remember(cleanBanner) { getBannerPresetDrawableRes(cleanBanner) }
    val useCustomBanner = cleanBanner.isNotBlank() &&
        !cleanBanner.contains("midnight_glow", ignoreCase = true) &&
        !cleanBanner.contains("default_banner", ignoreCase = true)

    Box(modifier = modifier) {
        when {
            presetBannerRes != null && useCustomBanner -> {
                Image(
                    painter = painterResource(id = presetBannerRes),
                    contentDescription = "$displayName cover banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            useCustomBanner -> {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(cleanBanner)
                        .crossfade(true)
                        .build(),
                    contentDescription = "$displayName cover banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                LiquidWaveBannerCanvas(
                    isDark = isDark,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

/**
 * Live online status dot matching [OscellionProfilePalette.OnlineGreen] with a subtle pulse halo
 * and crisp cutout ring against the card surface.
 */
@Composable
private fun ProfileCardOnlineDot(
    isOnline: Boolean,
    ringColor: Color,
    dotSize: Dp,
    strokeWidth: Dp,
    modifier: Modifier = Modifier
) {
    if (!isOnline) return
    val pulseTransition = rememberInfiniteTransition(label = "cardOnlinePulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cardOnlineScale"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.75f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cardOnlineAlpha"
    )

    Box(
        modifier = modifier.size(dotSize),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(dotSize)
                .graphicsLayer {
                    scaleX = pulseScale
                    scaleY = pulseScale
                    alpha = pulseAlpha
                }
                .border(1.5.dp, OscellionProfilePalette.OnlineGreen.copy(alpha = 0.65f), CircleShape)
        )
        Box(
            modifier = Modifier
                .size(dotSize)
                .clip(CircleShape)
                .background(OscellionProfilePalette.OnlineGreen)
                .border(strokeWidth, ringColor, CircleShape)
        )
    }
}

/**
 * Custom Scalloped Verified Badge (`#007AFF` Lucide `badge-check` seal with white checkmark).
 */
@Composable
fun ScallopedVerifiedBadge(
    size: Dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val baseRadius = this.size.minDimension * 0.44f
        val scallops = 8
        val samples = 64

        val sealPath = Path()
        for (i in 0..samples) {
            val theta = (i.toFloat() / samples) * (2.0 * PI)
            val r = baseRadius * (1f + 0.13f * cos(scallops * theta).toFloat())
            val x = cx + r * cos(theta).toFloat()
            val y = cy + r * sin(theta).toFloat()
            if (i == 0) sealPath.moveTo(x, y) else sealPath.lineTo(x, y)
        }
        sealPath.close()

        drawPath(path = sealPath, color = Color(0xFF007AFF))

        val checkPath = Path().apply {
            moveTo(this@Canvas.size.width * 0.32f, this@Canvas.size.height * 0.51f)
            lineTo(this@Canvas.size.width * 0.45f, this@Canvas.size.height * 0.64f)
            lineTo(this@Canvas.size.width * 0.69f, this@Canvas.size.height * 0.37f)
        }
        drawPath(
            path = checkPath,
            color = Color.White,
            style = Stroke(
                width = this.size.minDimension * 0.12f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}
