package com.chroma.studio.ui.components

import androidx.compose.runtime.Composable
import com.chroma.studio.ui.theme.ChromaIcons
import com.composables.icons.lucide.*
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

object ToastManager {
    data class ToastData(
        val message: String,
        val actionLabel: String? = null,
        val onAction: (() -> Unit)? = null,
        val durationMs: Long = 3000L
    )

    private val _toasts = MutableSharedFlow<ToastData>(extraBufferCapacity = 5)
    val toasts = _toasts.asSharedFlow()

    fun showToast(message: String, actionLabel: String? = null, durationMs: Long = 3000L, onAction: (() -> Unit)? = null) {
        val icon = when {
            message.contains("copied", ignoreCase = true) -> Lucide.Copy
            message.contains("deleted", ignoreCase = true) || message.contains("removed", ignoreCase = true) -> Lucide.Trash2
            message.contains("error", ignoreCase = true) || message.contains("failed", ignoreCase = true) -> Lucide.Info
            message.contains("saved", ignoreCase = true) ||
                message.contains("updated", ignoreCase = true) ||
                message.contains("success", ignoreCase = true) -> Lucide.Check
            message.contains("latest", ignoreCase = true) ||
                message.contains("up to date", ignoreCase = true) ||
                message.contains("installed", ignoreCase = true) ||
                message.contains("verified", ignoreCase = true) -> Lucide.ShieldCheck
            message.contains("like", ignoreCase = true) -> ChromaIcons.HeartFilled
            message.contains("follow", ignoreCase = true) -> Lucide.UserCheck
            message.contains("banner", ignoreCase = true) -> Lucide.Image
            message.contains("avatar", ignoreCase = true) -> Lucide.User
            else -> Lucide.Sparkles
        }

        _toasts.tryEmit(ToastData(message, actionLabel, onAction, durationMs))

        // Surface local user action feedback in the unified Dynamic Island status HUD
        DynamicIslandManager.showStatus(
            title = message,
            icon = icon,
            actionLabel = actionLabel,
            durationMs = durationMs,
            onAction = onAction
        )
    }
}

/**
 * ChromaToastHost is replaced by IosDynamicIslandHost for unified Apple iOS Dynamic Island notifications.
 */
@Composable
fun ChromaToastHost() {
    // Replaced by IosDynamicIslandHost for all toast and status notifications
}
