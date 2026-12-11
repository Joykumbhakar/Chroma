package com.chroma.studio.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.ShieldAlert
import com.composables.icons.lucide.Users
import kotlin.math.abs

fun Modifier.spatialCard(
    cornerRadius: Dp = 12.dp,
    elevation: Dp = 0.dp,
    borderAlpha: Float = 0f
) = composed {
    val colors = com.chroma.studio.ui.theme.LocalOscellionColors.current
    this
        .clip(RoundedCornerShape(cornerRadius))
        .background(colors.cardSurface)
}

/** Shared spring-scaled clickable container without Material ripple clutter. */
@Composable
fun HigPressable(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    pressedScale: Float = 0.96f,
    content: @Composable BoxScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val isPressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "higPressableScale"
    )
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
fun AuroraBackground() {
    val infiniteTransition = rememberInfiniteTransition(label = "aurora")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(30000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aurora_rotation"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF2F3F8)) // soft space-bg
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationZ = rotation
                    scaleX = 1.4f
                    scaleY = 1.4f
                }
                .blur(70.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                .drawWithCache {
                    onDrawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0x220A84FF), Color.Transparent),
                                center = Offset(size.width * 0.3f, size.height * 0.2f),
                                radius = size.width * 0.6f
                            )
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0x18FF2D55), Color.Transparent),
                                center = Offset(size.width * 0.8f, size.height * 0.35f),
                                radius = size.width * 0.5f
                            )
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0x1C5E5CE6), Color.Transparent),
                                center = Offset(size.width * 0.2f, size.height * 0.8f),
                                radius = size.width * 0.55f
                            )
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0x1830D158), Color.Transparent),
                                center = Offset(size.width * 0.75f, size.height * 0.75f),
                                radius = size.width * 0.45f
                            )
                        )
                    }
                }
        )
    }
}

val IosAvatarGradients = listOf(
    listOf(Color(0xFFE2E5E9), Color(0xFF9BA2AE)), // Classic Mac
    listOf(Color(0xFF7B7B81), Color(0xFF505054)), // Space Gray
    listOf(Color(0xFF242D3D), Color(0xFF11161F)), // Midnight
    listOf(Color(0xFF1E3A8A), Color(0xFF172554)), // Corporate Navy
    listOf(Color(0xFF475569), Color(0xFF1E293B)), // Slate Blue
    listOf(Color(0xFF166534), Color(0xFF14532D)), // Executive Forest
    listOf(Color(0xFF7F1D1D), Color(0xFF450A0A)), // Burgundy Board
    listOf(Color(0xFF0F2B48), Color(0xFF081829)), // Deep Navy
    listOf(Color(0xFF0F766E), Color(0xFF042F2E)), // Teal Pro
    listOf(Color(0xFF3F3F46), Color(0xFF18181B)), // Charcoal
    listOf(Color(0xFF9A3412), Color(0xFF431407)), // Bronze Exec
    listOf(Color(0xFF64748B), Color(0xFF334155)), // Steel Grey
    listOf(Color(0xFF2563EB), Color(0xFF1E3A8A)), // Royal Blue
    listOf(Color(0xFF059669), Color(0xFF064E3B)), // Emerald Focus
    listOf(Color(0xFFBE123C), Color(0xFF881337)), // Crimson Velvet
    listOf(Color(0xFF1D4ED8), Color(0xFF1E3A8A)), // Cobalt Dark
    listOf(Color(0xFF451A03), Color(0xFF291002)), // Dark Mocha
    listOf(Color(0xFF0369A1), Color(0xFF082F49)), // Ocean Depth
    listOf(Color(0xFF312E81), Color(0xFF1E1B4B)), // Sapphire Night
    listOf(Color(0xFFB45309), Color(0xFF78350F))  // Gold Standard
)

fun getInitials(name: String): String {
    val clean = name.trim()
    if (clean.isBlank()) return "?"
    val parts = clean.split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.size >= 2 -> "${parts[0].take(1)}${parts[1].take(1)}".uppercase()
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "?"
    }
}

fun getAvatarGradient(key: String): List<Color> {
    val idx = abs(key.hashCode()) % IosAvatarGradients.size
    return IosAvatarGradients[idx]
}

private fun isUnreachableLocalAvatarPath(rawUrl: String): Boolean {
    if (rawUrl.isBlank()) return false
    val lower = rawUrl.lowercase()
    val isLocalPath = lower.startsWith("file://") ||
        lower.startsWith("/data/") ||
        lower.startsWith("/storage/")
    if (!isLocalPath) return false
    return try {
        val parsedPath = if (lower.startsWith("file://")) {
            android.net.Uri.parse(rawUrl).path
        } else {
            rawUrl
        }
        parsedPath.isNullOrBlank() || !java.io.File(parsedPath).exists()
    } catch (_: Exception) {
        true
    }
}

@Composable
fun IosAvatarView(
    name: String,
    avatarUrl: String,
    size: Dp = 52.dp,
    isGroup: Boolean = false,
    isOnline: Boolean = false,
    gender: String? = null,
    statusRingColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val cleanUrl = remember(avatarUrl) { avatarUrl.trim() }
    val gradient = remember(name, cleanUrl) { getAvatarGradient(name.ifBlank { cleanUrl }) }
    val presetAvatarRes = remember(cleanUrl) { getAvatarPresetDrawableRes(cleanUrl) }
    val isUnreachableLocal = remember(cleanUrl) { isUnreachableLocalAvatarPath(cleanUrl) }
    val isPlaceholder = cleanUrl.isBlank() ||
        cleanUrl.equals("default", ignoreCase = true) ||
        cleanUrl.equals("null", ignoreCase = true) ||
        cleanUrl.contains("default_avatar") ||
        isUnreachableLocal
    var remoteLoadFailed by remember(cleanUrl) { mutableStateOf(false) }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        if (presetAvatarRes != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = presetAvatarRes),
                    contentDescription = name.ifBlank { "Avatar" },
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
        } else if (!isPlaceholder && !remoteLoadFailed) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                // Base background gradient while image loads
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(gradient))
                )

                // Custom user profile image from URL, Gallery, Camera, or Supabase
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(cleanUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    onSuccess = { remoteLoadFailed = false },
                    onError = { remoteLoadFailed = true }
                )
            }
        } else if (isGroup) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(gradient)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Lucide.Users,
                    contentDescription = "Group",
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(size * 0.20f)
                )
            }
        } else {
            androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize().clip(CircleShape)) {
                val canvasSize = this.size
                // Background Gradient
                drawRect(brush = Brush.verticalGradient(gradient))
                
                // Silhouette Gradient (White to subtle gray)
                val silhouetteBrush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFFFFFFF), Color(0xFFD5D9E0))
                )

                val headRadius = canvasSize.height * 0.185f
                val headCenter = Offset(canvasSize.width * 0.5f, canvasSize.height * 0.322f)
                val bodyRadius = canvasSize.height * 0.488f
                val bodyCenter = Offset(canvasSize.width * 0.5f, canvasSize.height * 1.035f)

                // Draw Drop Shadows using Native Canvas
                drawIntoCanvas { canvas ->
                    val paintAmbient = androidx.compose.ui.graphics.Paint().apply {
                        color = Color.Black.copy(alpha = 0.10f)
                    }
                    val frameworkPaintAmbient = paintAmbient.asFrameworkPaint()
                    // stdDeviation=24 in 512px viewbox -> 24/512 = 0.0468
                    val blurAmbient = (canvasSize.minDimension * 0.0468f).coerceAtLeast(1f)
                    frameworkPaintAmbient.maskFilter = android.graphics.BlurMaskFilter(blurAmbient, android.graphics.BlurMaskFilter.Blur.NORMAL)

                    val paintDirect = androidx.compose.ui.graphics.Paint().apply {
                        color = Color.Black.copy(alpha = 0.12f)
                    }
                    val frameworkPaintDirect = paintDirect.asFrameworkPaint()
                    // stdDeviation=6 in 512px viewbox -> 6/512 = 0.0117
                    val blurDirect = (canvasSize.minDimension * 0.0117f).coerceAtLeast(1f)
                    frameworkPaintDirect.maskFilter = android.graphics.BlurMaskFilter(blurDirect, android.graphics.BlurMaskFilter.Blur.NORMAL)

                    // Ambient shadow (dy=16 -> 16/512 = 0.03125)
                    val dyAmbient = canvasSize.height * 0.03125f
                    canvas.nativeCanvas.drawCircle(headCenter.x, headCenter.y + dyAmbient, headRadius, frameworkPaintAmbient)
                    canvas.nativeCanvas.drawCircle(bodyCenter.x, bodyCenter.y + dyAmbient, bodyRadius, frameworkPaintAmbient)

                    // Direct contact shadow (dy=4 -> 4/512 = 0.0078)
                    val dyDirect = canvasSize.height * 0.0078f
                    canvas.nativeCanvas.drawCircle(headCenter.x, headCenter.y + dyDirect, headRadius, frameworkPaintDirect)
                    canvas.nativeCanvas.drawCircle(bodyCenter.x, bodyCenter.y + dyDirect, bodyRadius, frameworkPaintDirect)
                }

                // Head
                drawCircle(brush = silhouetteBrush, radius = headRadius, center = headCenter)
                // Body
                drawCircle(brush = silhouetteBrush, radius = bodyRadius, center = bodyCenter)
                
                // Inner Border
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.White.copy(alpha = 0.7f), Color.Black.copy(alpha = 0.2f))
                    ),
                    radius = canvasSize.minDimension / 2f - 1.dp.toPx(),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
                )
            }
        }

        // Universal Atomic Online Status Dot with Live Pulse
        if (!isGroup && isOnline) {
            val colors = com.chroma.studio.ui.theme.LocalOscellionColors.current
            val dotSize = (size.value * 0.25f).coerceIn(10f, 20f).dp
            val rimOffset = ((dotSize.value / 2f) - (size.value * 0.146f)).coerceIn(-5f, 0f).dp
            OnlineStatusDot(
                isOnline = true,
                size = dotSize,
                showPulse = true,
                ringColor = statusRingColor ?: colors.statusRingBorder,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = rimOffset, y = rimOffset)
            )
        }
    }
}

/**
 * Unified Apple Status / Story Avatar Ring brushes and colors.
 * - Default Normal User (Unseen): Plain solid Blue color ring
 * - Verified User (Unseen): Golden ring
 * - Close / Only Friend (Unseen): Green ring
 * - Seen / Viewed: Neutral Apple System Gray ring
 */
val AppleStatusSolidBlue = Color(0xFF0A84FF) // Apple System Blue (plain solid Blue)
val AppleStatusCloseFriendGreen = Color(0xFF00C853) // Vivid Emerald Green (matches OnlyFriendEmerald)

val AppleStatusGoldGradient = listOf(
    Color(0xFFFFD700), // Pure Gold
    Color(0xFFFFA000), // Warm Amber Gold
    Color(0xFFFFC107), // Bright Gold
    Color(0xFFFFE082), // Shimmer Highlight
    Color(0xFFFFD700)  // Seamless Gold Loop
)

val AppleStatusOnlyFriendGradient = listOf(
    Color(0xFF00E676), // Bright Spring Neon Green
    Color(0xFF10B981), // Emerald
    Color(0xFF059669), // Deep Mint Green
    Color(0xFF34C759), // Apple Green
    Color(0xFF00E676)  // Loop to Neon Green
)

val AppleStatusVibrantGradient = listOf(
    Color(0xFFFF2D55), // Hot Rose / Coral
    Color(0xFF007AFF), // Brand Cobalt
    Color(0xFF0A84FF), // Apple Blue
    Color(0xFF00C6FF), // Bright Cyan
    Color(0xFFFF9500), // Amber
    Color(0xFFFF2D55)  // Loop to Hot Rose
)

val AppleStatusBlueGradient = listOf(
    Color(0xFF0A84FF), // Apple System Blue
    Color(0xFF00C6FF)  // Simple Sky Blue
)

val AppleStatusSeenGrayDark = listOf(Color(0xFF3A3A3C), Color(0xFF2C2C2E))
val AppleStatusSeenGrayLight = listOf(Color(0xFFD1D1D6), Color(0xFFC7C7CC))

fun getAppleStatusRingBrush(
    hasStatus: Boolean,
    isSeen: Boolean,
    isDark: Boolean,
    isOnlyFriend: Boolean = false,
    isVerified: Boolean = false,
    isPro: Boolean = false
): Brush {
    val isGoldenCreator = isVerified || isPro
    return when {
        !hasStatus -> Brush.linearGradient(
            if (isDark) listOf(Color(0xFF2C2C2E), Color(0xFF1C1C1E))
            else listOf(Color(0xFFE5E5EA), Color(0xFFF2F2F7))
        )
        isSeen -> Brush.linearGradient(
            if (isDark) AppleStatusSeenGrayDark
            else AppleStatusSeenGrayLight
        )
        // 1. Pro / Verified creator stories: Luminous Golden ring
        isGoldenCreator -> Brush.sweepGradient(AppleStatusGoldGradient)
        // 2. Close / Only Friend stories: Green ring
        isOnlyFriend -> SolidColor(AppleStatusCloseFriendGreen)
        // 3. Default normal user stories: Plain solid Blue color ring
        else -> SolidColor(AppleStatusSolidBlue)
    }
}

/**
 * Standard reusable Apple Status / Story Avatar with Segmented Arcs,
 * Plain Solid Blue (Normal), Golden Ring (Verified / Pro), Green Ring (Only Friend), Gray (Seen),
 * real-time upload ring animations, upload skeleton/progress states, and error retry states.
 */
@Composable
fun AppleStatusAvatar(
    name: String,
    avatarUrl: String,
    modifier: Modifier = Modifier,
    size: Dp = 68.dp,
    avatarSize: Dp = 56.dp,
    hasStatus: Boolean = false,
    storyCount: Int = 1,
    isSeen: Boolean = false,
    isOnlyFriend: Boolean = false,
    isVerified: Boolean = false,
    isPro: Boolean = false,
    isOnline: Boolean = false,
    isUploading: Boolean = false,
    isUploadFailed: Boolean = false,
    showAddBadge: Boolean = false,
    gender: String? = null,
    isGroup: Boolean = false,
    isDark: Boolean = false,
    gapColor: Color = if (isDark) Color(0xFF121212) else Color.White,
    onAddBadgeClick: (() -> Unit)? = null
) {
    val ringBrush = remember(hasStatus, isSeen, isDark, isOnlyFriend, isVerified, isUploading, isUploadFailed) {
        when {
            isUploadFailed -> Brush.linearGradient(
                listOf(Color(0xFFFF3B30), Color(0xFFFF453A), Color(0xFFFF3B30))
            )
            isUploading -> Brush.sweepGradient(
                listOf(
                    Color(0xFF0A84FF),
                    Color(0xFF007AFF),
                    Color(0xFF38BDF8),
                    Color(0xFF0052B4),
                    Color(0xFF0A84FF)
                )
            )
            hasStatus -> getAppleStatusRingBrush(
                hasStatus = true,
                isSeen = isSeen,
                isDark = isDark,
                isOnlyFriend = isOnlyFriend,
                isVerified = isVerified,
                isPro = isPro
            )
            else -> null
        }
    }

    val rotationAngle by if (isUploading) {
        val infiniteTransition = rememberInfiniteTransition(label = "story_ring_anim")
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(1200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "rotation_angle"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    val shouldShowRing = (hasStatus && ringBrush != null) || isUploading || isUploadFailed

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        if (shouldShowRing && ringBrush != null) {
            // Segmented / continuous glowing ring Canvas
            Canvas(
                modifier = Modifier
                    .size(size)
                    .graphicsLayer {
                        if (isUploading) rotationZ = rotationAngle
                    }
            ) {
                val strokeWidthPx = 2.5.dp.toPx()
                val paddingPx = strokeWidthPx / 2f
                val arcSize = Size(this.size.width - strokeWidthPx, this.size.height - strokeWidthPx)
                val topLeft = Offset(paddingPx, paddingPx)

                if (storyCount <= 1 || isUploading || isUploadFailed) {
                    drawArc(
                        brush = ringBrush,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
                    )
                } else {
                    val safeCount = storyCount.coerceIn(2, 20)
                    val gapAngle = if (safeCount <= 4) 8f else if (safeCount <= 8) 6f else 4f
                    val sweepAngle = (360f - (safeCount * gapAngle)) / safeCount

                    for (i in 0 until safeCount) {
                        val startAngle = -90f + i * (sweepAngle + gapAngle) + (gapAngle / 2f)
                        drawArc(
                            brush = ringBrush,
                            startAngle = startAngle,
                            sweepAngle = sweepAngle,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
                        )
                    }
                }
            }

            // Avatar clipped with gap border
            Box(
                modifier = Modifier
                    .size(avatarSize + 4.dp)
                    .clip(CircleShape)
                    .background(gapColor),
                contentAlignment = Alignment.Center
            ) {
                IosAvatarView(
                    name = name,
                    avatarUrl = avatarUrl,
                    size = avatarSize,
                    gender = gender,
                    isGroup = isGroup
                )

                // When uploading: animated skeleton shimmer overlay with spinner
                if (isUploading) {
                    Box(
                        modifier = Modifier
                            .size(avatarSize)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            strokeWidth = 2.2.dp,
                            color = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else if (isUploadFailed) {
                    // When failed: subtle warning tint overlay with alert icon
                    Box(
                        modifier = Modifier
                            .size(avatarSize)
                            .clip(CircleShape)
                            .background(Color(0xFFFF3B30).copy(alpha = 0.40f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Lucide.ShieldAlert,
                            contentDescription = "Upload Failed",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        } else {
            // No status active
            Box(
                modifier = Modifier
                    .size(avatarSize + 4.dp)
                    .clip(CircleShape)
                    .background(gapColor)
                    .then(
                        if (showAddBadge) {
                            Modifier.border(
                                1.5.dp,
                                if (isDark) Color.White.copy(alpha = 0.12f) else Color(0xFF0A84FF).copy(alpha = 0.22f),
                                CircleShape
                            )
                        } else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                IosAvatarView(
                    name = name,
                    avatarUrl = avatarUrl,
                    size = avatarSize,
                    gender = gender,
                    isGroup = isGroup
                )
            }
        }

        // Bottom-end badge indicators
        if (isUploadFailed) {
            // Error Retry Badge
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .align(Alignment.BottomEnd)
                    .offset(x = 0.dp, y = 0.dp)
                    .shadow(elevation = 3.dp, shape = CircleShape, spotColor = Color(0xFFFF3B30).copy(alpha = 0.5f))
                    .background(gapColor, CircleShape)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color(0xFFFF3B30), Color(0xFFD70015))))
                    .then(
                        if (onAddBadgeClick != null) {
                            Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onAddBadgeClick() }
                        } else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Retry Upload",
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
            }
        } else if (isUploading) {
            // Uploading indicator badge
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .align(Alignment.BottomEnd)
                    .offset(x = 0.dp, y = 0.dp)
                    .shadow(elevation = 2.dp, shape = CircleShape, spotColor = Color(0xFF0A84FF).copy(alpha = 0.4f))
                    .background(gapColor, CircleShape)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color(0xFF0A84FF), Color(0xFF0051D5)))),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    strokeWidth = 1.8.dp,
                    color = Color.White,
                    modifier = Modifier.size(11.dp)
                )
            }
        } else if (showAddBadge) {
            // Add (+) badge at bottom-end with clean gap border - full unclipped
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .align(Alignment.BottomEnd)
                    .offset(x = 0.dp, y = 0.dp)
                    .shadow(elevation = 2.dp, shape = CircleShape, spotColor = Color.Black.copy(alpha = 0.28f))
                    .background(gapColor, CircleShape)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF0A84FF), Color(0xFF0051D5))
                        )
                    )
                    .then(
                        if (onAddBadgeClick != null) {
                            Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onAddBadgeClick() }
                        } else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Lucide.Plus,
                    contentDescription = "Add Story",
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
            }
        } else if (isOnline) {
            val dotSize = (size.value * 0.24f).coerceIn(11f, 18f).dp
            val rimOffset = ((dotSize.value / 2f) - (size.value * 0.146f)).coerceIn(-5f, 0f).dp
            OnlineStatusDot(
                isOnline = true,
                size = dotSize,
                showPulse = true,
                ringColor = gapColor,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = rimOffset, y = rimOffset)
            )
        }
    }
}


@Composable
fun IosSegmentedControl(
    items: List<String>,
    selectedIndex: Int,
    onItemSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    counts: List<Int>? = null,
    icons: List<androidx.compose.ui.graphics.vector.ImageVector?>? = null
) {
    val shape = RoundedCornerShape(10.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .shadow(2.dp, shape, ambientColor = Color.Black.copy(0.04f), spotColor = Color.Black.copy(0.04f))
            .clip(shape)
            .background(Color(0x24767680)) // iOS standard translucent fill
            .border(0.75.dp, Color.White.copy(alpha = 0.4f), shape)
            .padding(2.5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, title ->
                val isSelected = selectedIndex == index
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) Color(0xFF1C1C1E) else Color(0xFF8E8E93),
                    label = "text_color"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(7.dp))
                        .then(
                            if (isSelected) {
                                Modifier
                                    .shadow(3.dp, RoundedCornerShape(7.dp), spotColor = Color.Black.copy(0.08f))
                                    .background(Color.White, RoundedCornerShape(7.dp))
                            } else {
                                Modifier.background(Color.Transparent)
                            }
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onItemSelected(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        val icon = icons?.getOrNull(index)
                        if (icon != null) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (index == 2) Color(0xFFFF2D55) else textColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                        }
                        Text(
                            text = title,
                            color = textColor,
                            fontSize = 12.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                        val count = counts?.getOrNull(index) ?: 0
                        if (count > 0) {
                            Spacer(Modifier.width(4.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(if (isSelected) Color(0xFF0A84FF) else Color(0x308E8E93))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = count.toString(),
                                    color = if (isSelected) Color.White else Color(0xFF8E8E93),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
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
fun ProfileSeamlessTabBar(
    icons: List<ImageVector>,
    selectedIndex: Int,
    onItemSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    selectedColor: Color = Color(0xFF007AFF),
    unselectedColor: Color = Color(0xFF8E8E93)
) {
    val tabCount = icons.size
    val safeIndex = if (tabCount > 0) selectedIndex.coerceIn(0, tabCount - 1) else 0
    val animatedIndex by animateFloatAsState(
        targetValue = safeIndex.toFloat(),
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "tab_indicator_anim"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .drawBehind {
                val strokeWidth = 0.5.dp.toPx()
                val dividerColor = Color(0xFF8E8E93).copy(alpha = 0.18f)
                drawLine(
                    color = dividerColor,
                    start = Offset(0f, strokeWidth / 2f),
                    end = Offset(size.width, strokeWidth / 2f),
                    strokeWidth = strokeWidth
                )
                drawLine(
                    color = dividerColor,
                    start = Offset(0f, size.height - strokeWidth / 2f),
                    end = Offset(size.width, size.height - strokeWidth / 2f),
                    strokeWidth = strokeWidth
                )
            }
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            icons.forEachIndexed { index, icon ->
                val isSelected = safeIndex == index
                val iconColor by animateColorAsState(
                    targetValue = if (isSelected) selectedColor else unselectedColor,
                    animationSpec = tween(160, easing = FastOutSlowInEasing),
                    label = "tab_icon_color"
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.04f else 1.0f,
                    animationSpec = tween(160, easing = FastOutSlowInEasing),
                    label = "tab_icon_scale"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onItemSelected(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier
                            .size(20.dp)
                            .graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            }
                    )
                }
            }
        }

        if (tabCount > 0) {
            // Smooth iOS sliding active underline indicator
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val tabWidth = maxWidth / tabCount
                val indicatorWidth = tabWidth * 0.42f
                val indicatorOffset = (tabWidth * animatedIndex) + ((tabWidth - indicatorWidth) / 2f)

                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(indicatorWidth)
                        .height(2.dp)
                        .align(Alignment.BottomStart)
                        .clip(RoundedCornerShape(topStart = 1.dp, topEnd = 1.dp))
                        .background(selectedColor)
                )
            }
        }
    }
}

@Composable
fun IosIconSegmentedControl(
    icons: List<androidx.compose.ui.graphics.vector.ImageVector>,
    selectedIndex: Int,
    onItemSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    selectedColor: Color = Color(0xFF0A84FF),
    unselectedColor: Color = Color(0xFF8E8E93)
) {
    ProfileSeamlessTabBar(
        icons = icons,
        selectedIndex = selectedIndex,
        onItemSelected = onItemSelected,
        modifier = modifier,
        selectedColor = selectedColor,
        unselectedColor = unselectedColor
    )
}

@Composable
fun VoiceWaveform(isRecording: Boolean) {
    if (!isRecording) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.height(24.dp)
        ) {
            repeat(5) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF30D158), Color(0xFF0A84FF))
                            )
                        )
                )
            }
        }
        return
    }
    val infiniteTransition = rememberInfiniteTransition(label = "waveform")
    val targetHeights = remember {
        List(5) { (10..24).random().toFloat() }
    }
    val heights = List(5) { index ->
        val delay = index * 100
        infiniteTransition.animateFloat(
            initialValue = 4f,
            targetValue = targetHeights[index],
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 400 + delay, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "bar_$index"
        )
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier.height(24.dp)
    ) {
        heights.forEach { height ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(height.value.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF30D158), Color(0xFF0A84FF))
                        )
                    )
            )
        }
    }
}

/**
 * When any slider knob in the editor is being clicked/scrubbed, this modifier smoothly dims
 * or hides surrounding background chrome, cards, divs, and toolbars down to targetAlpha (default 0f),
 * keeping the media canvas (video/photo) completely unobstructed and visible.
 */
@Composable
fun Modifier.editorChromeFadeOnScrub(
    targetAlpha: Float = 0f,
    durationMs: Int = 180
): Modifier {
    val scrubbingState = LocalSliderScrubbingState.current
    val alpha by animateFloatAsState(
        targetValue = if (scrubbingState.isScrubbing) targetAlpha else 1f,
        animationSpec = tween(durationMillis = durationMs),
        label = "chromeFadeOnScrub"
    )
    return this.graphicsLayer {
        this.alpha = alpha
    }
}

/**
 * When any slider knob in the editor is being clicked/scrubbed, this modifier smoothly transitions
 * the background color to transparent (or custom target color), allowing the user to see the
 * live preview underneath without panels blocking the view.
 */
@Composable
fun Modifier.editorBackgroundFadeOnScrub(
    defaultColor: Color,
    targetColor: Color = Color.Transparent,
    shape: androidx.compose.ui.graphics.Shape = androidx.compose.ui.graphics.RectangleShape,
    durationMs: Int = 180
): Modifier {
    val scrubbingState = LocalSliderScrubbingState.current
    val animatedColor by animateColorAsState(
        targetValue = if (scrubbingState.isScrubbing) targetColor else defaultColor,
        animationSpec = tween(durationMillis = durationMs),
        label = "bgFadeOnScrub"
    )
    return this.background(animatedColor, shape)
}

/**
 * Zero-layout-shift Live Peek container for any active slider row/block.
 *
 * - Keeps padding 100% constant between idle and scrubbing states so the slider track never
 *   shrinks or shifts under the user's finger (eliminating mid-touch value jumps).
 * - Smoothly fades in a micro-beveled gradient pill behind THIS slider when active.
 * - Smoothly fades this entire slider block to 0f alpha when a DIFFERENT slider is active.
 */
@Composable
fun Modifier.focusSliderContainer(
    sliderId: String,
    isDark: Boolean,
    cornerRadius: Dp = 14.dp,
    horizontalPadding: Dp = 10.dp,
    verticalPadding: Dp = 5.dp,
    durationMs: Int = 180
): Modifier {
    val scrubbingState = LocalSliderScrubbingState.current
    val isThisActive = scrubbingState.isScrubbing && scrubbingState.activeId == sliderId
    val isOtherActive = scrubbingState.isScrubbing && scrubbingState.activeId != sliderId

    val contentAlpha by animateFloatAsState(
        targetValue = if (isOtherActive) 0f else 1f,
        animationSpec = tween(durationMillis = durationMs),
        label = "focusSliderContentAlpha"
    )
    val pillAlpha by animateFloatAsState(
        targetValue = if (isThisActive) 1f else 0f,
        animationSpec = tween(durationMillis = durationMs),
        label = "focusSliderPillAlpha"
    )

    val topBg = if (isDark) Color(0xEE1E2433) else Color(0xF5FFFFFF)
    val bottomBg = if (isDark) Color(0xEE131722) else Color(0xF2F3F6FA)
    val topBevel = if (isDark) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.92f)
    val bottomBevel = if (isDark) Color.Black.copy(alpha = 0.45f) else Color.Black.copy(alpha = 0.14f)

    return this
        .graphicsLayer { alpha = contentAlpha }
        .drawBehind {
            if (pillAlpha > 0.01f) {
                val radiusPx = cornerRadius.toPx()
                val cr = androidx.compose.ui.geometry.CornerRadius(radiusPx, radiusPx)
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            topBg.copy(alpha = topBg.alpha * pillAlpha),
                            bottomBg.copy(alpha = bottomBg.alpha * pillAlpha)
                        )
                    ),
                    cornerRadius = cr
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            topBevel.copy(alpha = topBevel.alpha * pillAlpha),
                            bottomBevel.copy(alpha = bottomBevel.alpha * pillAlpha)
                        )
                    ),
                    cornerRadius = cr,
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }
        .padding(horizontal = horizontalPadding, vertical = verticalPadding)
}
