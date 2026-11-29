package com.chroma.studio.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeDefaults
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild

/**
 * Shared backdrop blur state connecting a [backdropBlurSource] container
 * with foreground [backdropBlurCardEffect] / [FrostedGlassCard] surfaces.
 */
@Stable
class BackdropBlurState internal constructor(
    internal val hazeState: HazeState
)

@Composable
fun rememberBackdropBlurState(): BackdropBlurState {
    val hazeState = remember { HazeState() }
    return remember(hazeState) { BackdropBlurState(hazeState) }
}

fun Modifier.backdropBlurSource(state: BackdropBlurState): Modifier =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        this.haze(state = state.hazeState)
    } else {
        this
    }

fun Modifier.backdropBlurCardEffect(
    state: BackdropBlurState,
    shape: Shape = RoundedCornerShape(24.dp),
    blurRadius: Dp = 20.dp,
    @Suppress("UNUSED_PARAMETER") downscaleFactor: Float = 0.5f,
    enableLiveBlur: Boolean = true,
    tintColor: Color = Color(0x33FFFFFF),
    fallbackTintColor: Color = Color(0xD91E2230),
    borderBrush: Brush? = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.45f),
            Color.White.copy(alpha = 0.12f),
            Color.White.copy(alpha = 0.25f)
        )
    ),
    borderWidth: Dp = 1.dp
): Modifier = composed {
    val isRealBlurSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && enableLiveBlur
    val hazeStyle = remember(blurRadius, fallbackTintColor) {
        HazeDefaults.style(
            backgroundColor = fallbackTintColor,
            blurRadius = blurRadius,
            noiseFactor = 0f
        )
    }

    this
        .then(
            if (isRealBlurSupported) {
                Modifier
                    .hazeChild(
                        state = state.hazeState,
                        shape = shape,
                        style = hazeStyle
                    )
                    .background(tintColor, shape)
            } else {
                Modifier
                    .clip(shape)
                    .background(fallbackTintColor, shape)
            }
        )
        .then(
            if (borderBrush != null && borderWidth > 0.dp) {
                Modifier.border(width = borderWidth, brush = borderBrush, shape = shape)
            } else {
                Modifier
            }
        )
}

@Composable
fun FrostedGlassCard(
    blurState: BackdropBlurState,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    blurRadius: Dp = 20.dp,
    downscaleFactor: Float = 0.5f,
    tintColor: Color = Color(0xFF141824).copy(alpha = 0.38f),
    fallbackTintColor: Color = Color(0xFF161B29).copy(alpha = 0.88f),
    borderWidth: Dp = 1.dp,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val glassBorderBrush = remember {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.42f),
                Color.White.copy(alpha = 0.10f),
                Color.White.copy(alpha = 0.22f)
            )
        )
    }

    Box(
        modifier = modifier
            .backdropBlurCardEffect(
                state = blurState,
                shape = shape,
                blurRadius = blurRadius,
                downscaleFactor = downscaleFactor,
                tintColor = tintColor,
                fallbackTintColor = fallbackTintColor,
                borderBrush = glassBorderBrush,
                borderWidth = borderWidth
            )
            .padding(contentPadding),
        content = content
    )
}
