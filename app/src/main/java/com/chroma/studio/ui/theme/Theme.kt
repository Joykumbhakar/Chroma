package com.chroma.studio.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import com.chroma.studio.ui.components.LocalSliderScrubbingState
import com.chroma.studio.ui.components.SliderScrubbingState
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

val LocalOscellionColors = compositionLocalOf { LightPalette }

/**
 * body { transition: background-color 0.4s ease; } -> animate every color swap the
 * same way the CSS custom properties cross-fade when `.dark` is toggled on <body>.
 */
@Composable
fun OscellionTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    val target = if (darkTheme) DarkPalette else LightPalette
    val animSpec = tween<androidx.compose.ui.graphics.Color>(durationMillis = 400)

    val animated = OscellionPalette(
        bg = animateColorAsState(target.bg, animSpec, label = "bg").value,
        gridLine = animateColorAsState(target.gridLine, animSpec, label = "grid").value,
        glassBg = animateColorAsState(target.glassBg, animSpec, label = "glassBg").value,
        glassBgHover = animateColorAsState(target.glassBgHover, animSpec, label = "glassBgHover").value,
        glassBorder = animateColorAsState(target.glassBorder, animSpec, label = "glassBorder").value,
        primary = animateColorAsState(target.primary, animSpec, label = "primary").value,
        primaryHover = animateColorAsState(target.primaryHover, animSpec, label = "primaryHover").value,
        onPrimary = target.onPrimary,
        textMain = animateColorAsState(target.textMain, animSpec, label = "textMain").value,
        textMuted = animateColorAsState(target.textMuted, animSpec, label = "textMuted").value,
        success = target.success,
        error = target.error,
        warning = target.warning,
        isDark = darkTheme,
        primaryDark = target.primaryDark,
        colorControlActive = target.colorControlActive,
        onlineStatus = animateColorAsState(target.onlineStatus, animSpec, label = "online").value,
        offlineStatus = animateColorAsState(target.offlineStatus, animSpec, label = "offline").value,
        statusRingBorder = animateColorAsState(target.statusRingBorder, animSpec, label = "statusRing").value,
        cardSurface = animateColorAsState(target.cardSurface, animSpec, label = "cardSurface").value,
        cardSurfaceElevated = animateColorAsState(target.cardSurfaceElevated, animSpec, label = "cardElevated").value,
        cardBorder = animateColorAsState(target.cardBorder, animSpec, label = "cardBorder").value,
        cardBorderSubtle = animateColorAsState(target.cardBorderSubtle, animSpec, label = "cardBorderSubtle").value,
        cardCornerRadius = target.cardCornerRadius,
        buttonCornerRadius = target.buttonCornerRadius,
        chipCornerRadius = target.chipCornerRadius,
        pillCornerRadius = target.pillCornerRadius,
        sheetCornerRadius = target.sheetCornerRadius,
        inputBg = animateColorAsState(target.inputBg, animSpec, label = "inputBg").value,
        inputBorder = animateColorAsState(target.inputBorder, animSpec, label = "inputBorder").value,
        avatarBorder = animateColorAsState(target.avatarBorder, animSpec, label = "avatarBorder").value
    )

    val materialColorScheme = if (darkTheme) {
        androidx.compose.material3.darkColorScheme(
            primary = animated.primary,
            onPrimary = animated.onPrimary,
            background = animated.bg,
            surface = animated.bg,
            onBackground = animated.textMain,
            onSurface = animated.textMain,
            secondary = animated.primary,
            tertiary = animated.primary
        )
    } else {
        androidx.compose.material3.lightColorScheme(
            primary = animated.primary,
            onPrimary = animated.onPrimary,
            background = animated.bg,
            surface = animated.bg,
            onBackground = animated.textMain,
            onSurface = animated.textMain,
            secondary = animated.primary,
            tertiary = animated.primary
        )
    }

    val view = androidx.compose.ui.platform.LocalView.current
    if (!view.isInEditMode) {
        androidx.compose.runtime.DisposableEffect(view, darkTheme) {
            val window = (view.context as? android.app.Activity)?.window
            if (window != null) {
                window.statusBarColor = android.graphics.Color.TRANSPARENT
                window.navigationBarColor = android.graphics.Color.TRANSPARENT
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    window.isNavigationBarContrastEnforced = false
                    window.isStatusBarContrastEnforced = false
                }
                androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
                val insetsController = androidx.core.view.WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = !darkTheme
                insetsController.isAppearanceLightNavigationBars = !darkTheme
            }
            onDispose {}
        }
    }

    val sliderScrubbingState = remember { SliderScrubbingState() }
    CompositionLocalProvider(
        LocalOscellionColors provides animated,
        LocalSliderScrubbingState provides sliderScrubbingState
    ) {
        androidx.compose.material3.MaterialTheme(
            colorScheme = materialColorScheme,
            shapes = androidx.compose.material3.MaterialTheme.shapes.copy(
                extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(24.dp)
            )
        ) {
            content()
        }
    }
}

// --font: 'Inter' ; --mono: 'JetBrains Mono'
// Drop matching .ttf files into res/font/ as inter_*.ttf / jetbrains_mono_*.ttf and
// wire them up here to get pixel-identical typography. Falls back to system sans/mono.
val InterFontFamily = FontFamily.SansSerif
val MonoFontFamily = FontFamily.Monospace

val TheSignatureFontFamily = FontFamily(
    Font(com.chroma.studio.R.font.thesignature, FontWeight.Normal),
    Font(com.chroma.studio.R.font.thesignature, FontWeight.Bold)
)
