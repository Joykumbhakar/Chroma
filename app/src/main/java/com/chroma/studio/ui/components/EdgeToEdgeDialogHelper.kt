package com.chroma.studio.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.view.ViewParent
import android.view.Window
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

/**
 * Configures an Activity window for true seamless edge-to-edge rendering.
 * Contrast enforcement (forced translucent gray scrims on API 29+) is explicitly
 * disabled AFTER [enableEdgeToEdge] because `SystemBarStyle.auto` otherwise resets
 * `isNavigationBarContrastEnforced = true` internally.
 */
fun ComponentActivity.setupUnifiedEdgeToEdge(
    isDark: Boolean,
    alwaysDarkBars: Boolean = false
) {
    val barStyle = if (alwaysDarkBars) {
        SystemBarStyle.dark(Color.TRANSPARENT)
    } else {
        SystemBarStyle.auto(
            lightScrim = Color.TRANSPARENT,
            darkScrim = Color.TRANSPARENT,
            detectDarkMode = { isDark }
        )
    }
    enableEdgeToEdge(
        statusBarStyle = barStyle,
        navigationBarStyle = barStyle
    )
    applyPostEdgeToEdgeWindowFlags(
        window = window,
        lightStatusBars = !alwaysDarkBars && !isDark,
        lightNavigationBars = !alwaysDarkBars && !isDark
    )
}

internal fun applyPostEdgeToEdgeWindowFlags(
    window: Window,
    lightStatusBars: Boolean,
    lightNavigationBars: Boolean
) {
    WindowCompat.setDecorFitsSystemWindows(window, false)
    @Suppress("DEPRECATION")
    window.statusBarColor = Color.TRANSPARENT
    @Suppress("DEPRECATION")
    window.navigationBarColor = Color.TRANSPARENT
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        window.isNavigationBarContrastEnforced = false
        window.isStatusBarContrastEnforced = false
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        window.attributes = window.attributes.apply {
            layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
    }
    WindowInsetsControllerCompat(window, window.decorView).apply {
        isAppearanceLightStatusBars = lightStatusBars
        isAppearanceLightNavigationBars = lightNavigationBars
    }
}

enum class SystemBarLayer {
    THEME,
    SCREEN,
    MODAL,
    SECURITY_OR_SPLASH
}

private data class SystemBarEntry(
    val key: Any,
    val layer: SystemBarLayer,
    val seq: Int,
    val lightStatusBars: Boolean?,
    val lightNavigationBars: Boolean?
)

/**
 * Deterministic, conflict-free coordinator for OS-level Status Bar and Navigation Bar
 * icon contrast across nested themes, pager tabs, screens, and full-screen overlays.
 */
class SystemBarsController {
    private val entries = mutableStateListOf<SystemBarEntry>()
    private var nextSeq by mutableIntStateOf(0)

    internal fun upsert(
        key: Any,
        layer: SystemBarLayer,
        lightStatusBars: Boolean?,
        lightNavigationBars: Boolean?
    ) {
        val idx = entries.indexOfFirst { it.key === key }
        if (idx >= 0) {
            val cur = entries[idx]
            if (cur.layer != layer ||
                cur.lightStatusBars != lightStatusBars ||
                cur.lightNavigationBars != lightNavigationBars
            ) {
                entries[idx] = cur.copy(
                    layer = layer,
                    lightStatusBars = lightStatusBars,
                    lightNavigationBars = lightNavigationBars
                )
            }
        } else {
            entries.add(
                SystemBarEntry(
                    key = key,
                    layer = layer,
                    seq = nextSeq++,
                    lightStatusBars = lightStatusBars,
                    lightNavigationBars = lightNavigationBars
                )
            )
        }
    }

    internal fun remove(key: Any) {
        entries.removeAll { it.key === key }
    }

    internal fun resolveTopSpec(): Pair<Boolean?, Boolean?> {
        val sorted = entries.sortedWith(
            compareByDescending<SystemBarEntry> { it.layer.ordinal }.thenByDescending { it.seq }
        )
        val status = sorted.firstNotNullOfOrNull { it.lightStatusBars }
        val nav = sorted.firstNotNullOfOrNull { it.lightNavigationBars }
        return status to nav
    }
}

val LocalSystemBarsController = compositionLocalOf<SystemBarsController?> { null }

/**
 * Hosts and applies the active [SystemBarsController] state to the Activity window.
 */
@Composable
fun BindSystemBarsController(
    controller: SystemBarsController,
    defaultLightStatusBars: Boolean,
    defaultLightNavigationBars: Boolean
) {
    val view = LocalView.current
    val themeKey = remember { Any() }

    SideEffect {
        controller.upsert(
            key = themeKey,
            layer = SystemBarLayer.THEME,
            lightStatusBars = defaultLightStatusBars,
            lightNavigationBars = defaultLightNavigationBars
        )
    }

    DisposableEffect(controller) {
        onDispose { controller.remove(themeKey) }
    }

    val resolved = controller.resolveTopSpec()
    val lightStatus = resolved.first ?: defaultLightStatusBars
    val lightNav = resolved.second ?: defaultLightNavigationBars

    if (!view.isInEditMode) {
        LaunchedEffect(view, lightStatus, lightNav) {
            val window = view.context.findHostActivity()?.window ?: return@LaunchedEffect
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isNavigationBarContrastEnforced = false
                window.isStatusBarContrastEnforced = false
            }
            WindowInsetsControllerCompat(window, window.decorView).apply {
                isAppearanceLightStatusBars = lightStatus
                isAppearanceLightNavigationBars = lightNav
            }
        }
    }
}

/**
 * Declaratively overrides OS status bar and navigation bar icon contrast while [enabled] is true
 * and this composable is in the tree. Automatically restores the underlying screen's bar style
 * when disposed or disabled. Passing `null` for either parameter inherits from lower layers.
 */
@Composable
fun OverrideSystemBars(
    lightStatusBars: Boolean?,
    lightNavigationBars: Boolean? = lightStatusBars,
    layer: SystemBarLayer = SystemBarLayer.SCREEN,
    enabled: Boolean = true
) {
    val controller = LocalSystemBarsController.current
    val view = LocalView.current
    val key = remember { Any() }

    if (controller != null) {
        SideEffect {
            if (enabled) {
                controller.upsert(
                    key = key,
                    layer = layer,
                    lightStatusBars = lightStatusBars,
                    lightNavigationBars = lightNavigationBars
                )
            } else {
                controller.remove(key)
            }
        }
        DisposableEffect(controller) {
            onDispose { controller.remove(key) }
        }
    } else if (!view.isInEditMode && enabled) {
        DisposableEffect(view, lightStatusBars, lightNavigationBars) {
            val window = view.context.findHostActivity()?.window
            val insetsController = window?.let { WindowInsetsControllerCompat(it, it.decorView) }
            val prevStatus = insetsController?.isAppearanceLightStatusBars
            val prevNav = insetsController?.isAppearanceLightNavigationBars
            if (lightStatusBars != null) insetsController?.isAppearanceLightStatusBars = lightStatusBars
            if (lightNavigationBars != null) insetsController?.isAppearanceLightNavigationBars = lightNavigationBars
            onDispose {
                if (lightStatusBars != null && prevStatus != null) insetsController?.isAppearanceLightStatusBars = prevStatus
                if (lightNavigationBars != null && prevNav != null) insetsController?.isAppearanceLightNavigationBars = prevNav
            }
        }
    }
}

private fun findDialogWindow(view: View): Window? {
    var parent: ViewParent? = view.parent
    while (parent != null) {
        if (parent is DialogWindowProvider) {
            return parent.window
        }
        parent = (parent as? View)?.parent ?: parent.parent
    }
    return null
}

private fun applyEdgeToEdgeToWindow(
    view: View,
    lightStatusBars: Boolean?,
    lightNavigationBars: Boolean,
    systemBarColorArgb: Int? = null,
    clearPlatformDim: Boolean = false
) {
    val dialogWindow = findDialogWindow(view)

    val cutoutMode = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R ->
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.P ->
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        else -> 0
    }

    if (dialogWindow != null) {
        WindowCompat.setDecorFitsSystemWindows(dialogWindow, false)
        val resolvedBarColor = systemBarColorArgb ?: Color.TRANSPARENT
        dialogWindow.setBackgroundDrawable(ColorDrawable(resolvedBarColor))
        if (systemBarColorArgb != null || clearPlatformDim) {
            dialogWindow.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            dialogWindow.setDimAmount(0f)
        }
        dialogWindow.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        @Suppress("DEPRECATION")
        dialogWindow.clearFlags(
            WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS or
                WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION
        )
        dialogWindow.addFlags(
            WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        )
        dialogWindow.attributes = dialogWindow.attributes.apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = cutoutMode
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                fitInsetsTypes = 0
                fitInsetsSides = 0
            }
        }
        dialogWindow.decorView.requestApplyInsets()
        @Suppress("DEPRECATION")
        dialogWindow.statusBarColor = resolvedBarColor
        @Suppress("DEPRECATION")
        dialogWindow.navigationBarColor = resolvedBarColor
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            dialogWindow.isNavigationBarContrastEnforced = false
            dialogWindow.isStatusBarContrastEnforced = false
        }
        WindowInsetsControllerCompat(dialogWindow, dialogWindow.decorView).apply {
            if (lightStatusBars != null) {
                isAppearanceLightStatusBars = lightStatusBars
            }
            isAppearanceLightNavigationBars = lightNavigationBars
        }
        return
    }

    // Material3 ModalBottomSheet / Popup windows attached directly via WindowManager
    val rootView = view.rootView
    val params = rootView.layoutParams as? WindowManager.LayoutParams
    if (params != null && params.type != WindowManager.LayoutParams.TYPE_BASE_APPLICATION) {
        var changed = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && params.layoutInDisplayCutoutMode != cutoutMode) {
            params.layoutInDisplayCutoutMode = cutoutMode
            changed = true
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && (params.fitInsetsTypes != 0 || params.fitInsetsSides != 0)) {
            params.fitInsetsTypes = 0
            params.fitInsetsSides = 0
            changed = true
        }
        val desiredFlags = params.flags or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        if (params.flags != desiredFlags) {
            params.flags = desiredFlags
            changed = true
        }
        if (changed && rootView.isAttachedToWindow) {
            try {
                val wm = view.context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
                wm?.updateViewLayout(rootView, params)
            } catch (_: Throwable) {}
        }
    }

    view.context.findHostActivity()?.window?.let { activityWindow ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            activityWindow.isNavigationBarContrastEnforced = false
            activityWindow.isStatusBarContrastEnforced = false
        }
        WindowInsetsControllerCompat(activityWindow, activityWindow.decorView).apply {
            if (lightStatusBars != null) {
                isAppearanceLightStatusBars = lightStatusBars
            }
            isAppearanceLightNavigationBars = lightNavigationBars
        }
    }
}

/**
 * Configures the hosting Dialog / ModalBottomSheet / Popup window for true edge-to-edge rendering
 * across both status bar (including display cutout / notch) and navigation bar, with transparent
 * system bars and icon contrast matching [isDark] (or explicit [lightStatusBars] / [lightNavigationBars]).
 *
 * For bottom sheets (`isBottomSheet = true`), [lightStatusBars] defaults to `null` so the status bar
 * keeps the underlying host screen's icon contrast while the navigation bar adapts to the sheet surface.
 */
@Composable
fun ConfigureDialogEdgeToEdge(
    isDark: Boolean,
    systemBarColor: ComposeColor? = null,
    isBottomSheet: Boolean = false,
    lightStatusBars: Boolean? = if (isBottomSheet) null else !isDark,
    lightNavigationBars: Boolean = !isDark,
    clearPlatformDim: Boolean = false
) {
    val view = LocalView.current
    val barColorArgb = systemBarColor?.toArgb()

    // For Popup-backed ModalBottomSheet, register navigation bar override in SystemBarsController too
    val controller = LocalSystemBarsController.current
    val hasDialogParent = remember(view) { findDialogWindow(view) != null }
    if (!hasDialogParent && controller != null) {
        OverrideSystemBars(
            lightStatusBars = lightStatusBars,
            lightNavigationBars = lightNavigationBars,
            layer = SystemBarLayer.MODAL
        )
    }

    SideEffect {
        applyEdgeToEdgeToWindow(
            view = view,
            lightStatusBars = lightStatusBars,
            lightNavigationBars = lightNavigationBars,
            systemBarColorArgb = barColorArgb,
            clearPlatformDim = clearPlatformDim
        )
    }

    DisposableEffect(view, lightStatusBars, lightNavigationBars, barColorArgb, clearPlatformDim) {
        val activityWindow = view.context.findHostActivity()?.window
        val hostController = activityWindow?.let {
            WindowInsetsControllerCompat(it, it.decorView)
        }
        val prevLightStatus = hostController?.isAppearanceLightStatusBars
        val prevLightNav = hostController?.isAppearanceLightNavigationBars

        applyEdgeToEdgeToWindow(
            view = view,
            lightStatusBars = lightStatusBars,
            lightNavigationBars = lightNavigationBars,
            systemBarColorArgb = barColorArgb,
            clearPlatformDim = clearPlatformDim
        )
        view.post {
            if (view.isAttachedToWindow) {
                applyEdgeToEdgeToWindow(
                    view = view,
                    lightStatusBars = lightStatusBars,
                    lightNavigationBars = lightNavigationBars,
                    systemBarColorArgb = barColorArgb,
                    clearPlatformDim = clearPlatformDim
                )
            }
        }

        val listener = object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                applyEdgeToEdgeToWindow(
                    view = v,
                    lightStatusBars = lightStatusBars,
                    lightNavigationBars = lightNavigationBars,
                    systemBarColorArgb = barColorArgb,
                    clearPlatformDim = clearPlatformDim
                )
                v.post {
                    applyEdgeToEdgeToWindow(
                        view = v,
                        lightStatusBars = lightStatusBars,
                        lightNavigationBars = lightNavigationBars,
                        systemBarColorArgb = barColorArgb,
                        clearPlatformDim = clearPlatformDim
                    )
                }
            }

            override fun onViewDetachedFromWindow(v: View) = Unit
        }
        view.addOnAttachStateChangeListener(listener)

        onDispose {
            view.removeOnAttachStateChangeListener(listener)
            if (!hasDialogParent && hostController != null) {
                if (lightStatusBars != null && prevLightStatus != null) {
                    hostController.isAppearanceLightStatusBars = prevLightStatus
                }
                if (prevLightNav != null) {
                    hostController.isAppearanceLightNavigationBars = prevLightNav
                }
            }
        }
    }
}
