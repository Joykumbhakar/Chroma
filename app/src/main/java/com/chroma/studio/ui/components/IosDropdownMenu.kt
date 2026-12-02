package com.chroma.studio.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.chroma.studio.chat.sound.SoundManager
import com.chroma.studio.ui.theme.InterFontFamily
import com.chroma.studio.ui.theme.LocalOscellionColors
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Lucide

/**
 * Pure geometry helpers for iOS-style UIMenu origin & spacing.
 */
object IosMenuPlacementHelpers {
    fun resolveTransformOrigin(alignment: Alignment): TransformOrigin = when (alignment) {
        Alignment.TopStart, Alignment.CenterStart -> TransformOrigin(0.08f, 0f)
        Alignment.BottomStart -> TransformOrigin(0.08f, 1f)
        Alignment.BottomEnd -> TransformOrigin(0.92f, 1f)
        Alignment.TopCenter -> TransformOrigin(0.5f, 0f)
        Alignment.BottomCenter -> TransformOrigin(0.5f, 1f)
        else -> TransformOrigin(0.92f, 0f)
    }
}

/**
 * Authentic iOS 17/18 frosted UIMenu popover container.
 * Uses anchored [Popup] with spring scale + fade choreography, hairline rim border,
 * and automatic dark/light Apple HIG surfaces.
 */
@Composable
fun IosDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    alignment: Alignment = Alignment.TopEnd,
    offset: DpOffset = DpOffset(0.dp, 6.dp),
    minWidth: Dp = 204.dp,
    maxWidth: Dp = 264.dp,
    maxHeight: Dp = 380.dp,
    darkOverride: Boolean? = null,
    transformOrigin: TransformOrigin = IosMenuPlacementHelpers.resolveTransformOrigin(alignment),
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalOscellionColors.current
    val isDark = darkOverride ?: colors.isDark
    val density = LocalDensity.current
    val visibleState = remember { MutableTransitionState(false) }

    LaunchedEffect(expanded) {
        visibleState.targetState = expanded
    }

    if (visibleState.currentState || visibleState.targetState) {
        val menuShape = RoundedCornerShape(14.dp)
        val menuBg = if (isDark) Color(0xF2252528) else Color(0xF7FFFFFF)
        val rimBorder = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
        val offsetXPx = with(density) { offset.x.roundToPx() }
        val offsetYPx = with(density) { offset.y.roundToPx() }

        Popup(
            alignment = alignment,
            offset = IntOffset(offsetXPx, offsetYPx),
            onDismissRequest = onDismissRequest,
            properties = PopupProperties(focusable = true, clippingEnabled = true)
        ) {
            AnimatedVisibility(
                visibleState = visibleState,
                enter = scaleIn(
                    initialScale = 0.78f,
                    transformOrigin = transformOrigin,
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = 540f
                    )
                ) + fadeIn(tween(130)),
                exit = scaleOut(
                    targetScale = 0.86f,
                    transformOrigin = transformOrigin,
                    animationSpec = tween(120)
                ) + fadeOut(tween(110))
            ) {
                Surface(
                    shape = menuShape,
                    color = menuBg,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    border = BorderStroke(0.5.dp, rimBorder),
                    modifier = modifier
                        .padding(vertical = 2.dp)
                        .widthIn(min = minWidth, max = maxWidth)
                        .heightIn(max = maxHeight)
                        .shadow(
                            elevation = 24.dp,
                            shape = menuShape,
                            ambientColor = Color.Black.copy(alpha = if (isDark) 0.55f else 0.18f),
                            spotColor = Color.Black.copy(alpha = if (isDark) 0.50f else 0.14f)
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        content = content
                    )
                }
            }
        }
    }
}

/**
 * Single iOS-style UIMenu row with label on the left, optional subtitle/badge/selection mark,
 * press-state highlight, and monochrome or destructive icon aligned on the trailing edge.
 */
@Composable
fun IosDropdownMenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconContent: (@Composable () -> Unit)? = null,
    subtitle: String? = null,
    badgeText: String? = null,
    isSelected: Boolean = false,
    isDestructive: Boolean = false,
    enabled: Boolean = true,
    accentColor: Color = Color(0xFF0A84FF),
    darkOverride: Boolean? = null,
    playSound: Boolean = true
) {
    val colors = LocalOscellionColors.current
    val isDark = darkOverride ?: colors.isDark
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val baseInk = if (isDark) Color(0xFFF5F5F7) else Color(0xFF111113)
    val mutedInk = if (isDark) Color(0xFF98989F) else Color(0xFF6E6E73)
    val destructiveRed = if (isDark) Color(0xFFFF453A) else Color(0xFFFF3B30)

    val textColor = when {
        !enabled -> mutedInk.copy(alpha = 0.52f)
        isDestructive -> destructiveRed
        isSelected -> accentColor
        else -> baseInk
    }

    val iconTint = when {
        !enabled -> mutedInk.copy(alpha = 0.52f)
        isDestructive -> destructiveRed
        isSelected -> accentColor
        else -> baseInk.copy(alpha = 0.90f)
    }

    val rowBg = if (isPressed && enabled) {
        if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.06f)
    } else {
        Color.Transparent
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(rowBg)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled
            ) {
                if (playSound) SoundManager.playReaction()
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 11.5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSelected && icon == null && iconContent == null) {
                Icon(
                    imageVector = Lucide.Check,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .size(15.dp)
                )
            }
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    text = text,
                    color = textColor,
                    fontSize = 15.sp,
                    fontWeight = if (isSelected || isDestructive) FontWeight.Medium else FontWeight.Normal,
                    fontFamily = InterFontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(letterSpacing = (-0.2).sp, lineHeight = 19.sp)
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = mutedInk,
                        fontSize = 11.5.sp,
                        fontFamily = InterFontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!badgeText.isNullOrBlank()) {
                Text(
                    text = badgeText,
                    color = if (isSelected) accentColor else mutedInk,
                    fontSize = 12.5.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    fontFamily = InterFontFamily
                )
            }
            if (icon != null || iconContent != null) {
                if (isSelected && badgeText == null) {
                    Icon(
                        imageVector = Lucide.Check,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(15.dp)
                    )
                }
                if (iconContent != null) {
                    iconContent()
                } else if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

/**
 * 0.5dp Apple hairline divider between rows inside [IosDropdownMenu].
 */
@Composable
fun IosDropdownMenuDivider(darkOverride: Boolean? = null) {
    val isDark = darkOverride ?: LocalOscellionColors.current.isDark
    val dividerColor = if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f)
    HorizontalDivider(thickness = 0.5.dp, color = dividerColor)
}

/**
 * 6dp Apple UIMenu structural section separator before destructive or secondary groups.
 */
@Composable
fun IosDropdownSectionGap(darkOverride: Boolean? = null) {
    val isDark = darkOverride ?: LocalOscellionColors.current.isDark
    val gapBg = if (isDark) Color.Black.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.055f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .background(gapBg)
    )
}

/**
 * Subtle uppercase/quiet section title inside [IosDropdownMenu].
 */
@Composable
fun IosDropdownSectionHeader(
    title: String,
    darkOverride: Boolean? = null
) {
    val isDark = darkOverride ?: LocalOscellionColors.current.isDark
    val headerColor = if (isDark) Color(0xFF8E8E93) else Color(0xFF6E6E73)
    Text(
        text = title,
        color = headerColor,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.SemiBold,
        fontFamily = InterFontFamily,
        letterSpacing = 0.3.sp,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp)
    )
}
