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
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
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

private fun applyEdgeToEdgeToWindow(view: View, isDark: Boolean, systemBarColorArgb: Int? = null) {
    var parent: ViewParent? = view.parent
    var dialogWindow: android.view.Window? = null
    while (parent != null) {
        if (parent is DialogWindowProvider) {
            dialogWindow = parent.window
            break
        }
        parent = (parent as? View)?.parent ?: parent.parent
    }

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
        if (systemBarColorArgb != null) {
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
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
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
            isAppearanceLightStatusBars = !isDark
            isAppearanceLightNavigationBars = !isDark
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
            isAppearanceLightNavigationBars = !isDark
        }
    }
}

/**
 * Configures the hosting Dialog / ModalBottomSheet / Popup window for true edge-to-edge rendering
 * across both status bar (including display cutout / notch) and navigation bar, with transparent
 * system bars and icon contrast matching [isDark].
 */
@Composable
fun ConfigureDialogEdgeToEdge(
    isDark: Boolean,
    systemBarColor: ComposeColor? = null
) {
    val view = LocalView.current
    val barColorArgb = systemBarColor?.toArgb()

    SideEffect {
        applyEdgeToEdgeToWindow(view, isDark, barColorArgb)
    }

    DisposableEffect(view, isDark, barColorArgb) {
        val activityWindow = view.context.findHostActivity()?.window
        val hostController = activityWindow?.let {
            WindowInsetsControllerCompat(it, it.decorView)
        }
        val prevLightNav = hostController?.isAppearanceLightNavigationBars

        applyEdgeToEdgeToWindow(view, isDark, barColorArgb)
        view.post {
            if (view.isAttachedToWindow) {
                applyEdgeToEdgeToWindow(view, isDark, barColorArgb)
            }
        }

        val listener = object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                applyEdgeToEdgeToWindow(v, isDark, barColorArgb)
                v.post { applyEdgeToEdgeToWindow(v, isDark, barColorArgb) }
            }

            override fun onViewDetachedFromWindow(v: View) = Unit
        }
        view.addOnAttachStateChangeListener(listener)

        onDispose {
            view.removeOnAttachStateChangeListener(listener)
            // Restore host activity nav bar contrast if a popup sheet modified it
            var hasDialogParent = false
            var p: ViewParent? = view.parent
            while (p != null) {
                if (p is DialogWindowProvider) {
                    hasDialogParent = true
                    break
                }
                p = (p as? View)?.parent ?: p.parent
            }
            if (!hasDialogParent && prevLightNav != null) {
                hostController.isAppearanceLightNavigationBars = prevLightNav
            }
        }
    }
}
