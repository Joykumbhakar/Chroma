package com.chroma.studio.chat.ui.components

import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.foundation.*
import androidx.compose.material3.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.ui.window.*
import androidx.compose.foundation.gestures.*
import androidx.compose.animation.core.*
import androidx.compose.animation.animateColorAsState
import kotlin.math.roundToInt
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import com.chroma.studio.ui.theme.InterFontFamily
import dev.chrisbanes.haze.hazeChild
import dev.chrisbanes.haze.HazeState

@Composable
fun LiquidGlassKnob(
    width: androidx.compose.ui.unit.Dp,
    height: androidx.compose.ui.unit.Dp,
    scale: Float,
    baseAlpha: Float,
    hazeState: dev.chrisbanes.haze.HazeState? = null,
    modifier: Modifier = Modifier,
    isToggleKnob: Boolean = false
) {
    com.chroma.studio.ui.components.LiquidGlassKnob(
        width = width,
        height = height,
        scale = scale,
        baseAlpha = baseAlpha,
        hazeState = hazeState,
        modifier = modifier,
        isToggleKnob = isToggleKnob
    )
}

@Composable
fun AppleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    activeTrackColor: Color = Color.Unspecified,
    inactiveTrackColor: Color = Color.Unspecified,
    hazeState: dev.chrisbanes.haze.HazeState? = null
) {
    com.chroma.studio.ui.components.AppleSwitch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        activeTrackColor = activeTrackColor,
        inactiveTrackColor = inactiveTrackColor,
        hazeState = hazeState
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppleSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    modifier: Modifier = Modifier,
    steps: Int = 0,
    hazeState: dev.chrisbanes.haze.HazeState? = null,
    gradientColors: List<Color>? = null,
    trackHeight: Dp = 6.dp
) {
    com.chroma.studio.ui.components.AppleSlider(
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        modifier = modifier,
        steps = steps,
        hazeState = hazeState,
        gradientColors = gradientColors,
        trackHeight = trackHeight
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppleJellySlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (() -> Unit)? = null,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    activeColor: Color = Color(0xFF0A84FF),
    inactiveColor: Color = Color.Unspecified,
    modifier: Modifier = Modifier
) {
    com.chroma.studio.ui.components.AppleJellySlider(
        value = value,
        onValueChange = onValueChange,
        onValueChangeFinished = onValueChangeFinished,
        valueRange = valueRange,
        activeColor = activeColor,
        inactiveColor = inactiveColor,
        modifier = modifier
    )
}

@Composable
fun LiquidGlassSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier
) {
    AppleSwitch(
        checked = checked,
        onCheckedChange = { onCheckedChange?.invoke(it) },
        modifier = modifier
    )
}

@Composable
fun LiquidJellySlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0
) {
    AppleJellySlider(
        value = value,
        onValueChange = onValueChange,
        valueRange = valueRange,
        modifier = modifier
    )
}

@Composable
fun AppleDialog(
    title: String,
    message: String,
    primaryButtonText: String,
    onPrimaryClick: () -> Unit,
    primaryIsDestructive: Boolean = false,
    secondaryButtonText: String? = null,
    onSecondaryClick: (() -> Unit)? = null,
    layout: String = "horizontal",
    onDismiss: () -> Unit,
    customContent: @Composable (() -> Unit)? = null
) {
    com.chroma.studio.ui.components.AppleDialog(
        title = title,
        message = message,
        primaryButtonText = primaryButtonText,
        onPrimaryClick = onPrimaryClick,
        primaryIsDestructive = primaryIsDestructive,
        secondaryButtonText = secondaryButtonText,
        onSecondaryClick = onSecondaryClick,
        layout = layout,
        onDismiss = onDismiss,
        customContent = customContent
    )
}

@Composable
fun JasicaGraphicalDialogPanel(hazeState: dev.chrisbanes.haze.HazeState? = null, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
    ) {
        val baseModifier = Modifier
            .fillMaxWidth()
            .then(if (hazeState != null) Modifier.clip(RoundedCornerShape(24.dp)).hazeChild(state = hazeState, shape = RoundedCornerShape(24.dp)) else Modifier)
            .background(if (hazeState != null) Color.Transparent else Color(0xE61C1C1E))
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(24.dp))
        Box(modifier = baseModifier) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                content()
            }
        }
    }
}
