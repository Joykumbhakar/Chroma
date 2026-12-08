package com.chroma.studio

import com.chroma.studio.model.SharedIncomingData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Global bus for forwarding external Android system intents (Share Target, App Widgets, Deep Links)
 * into the active HomeActivity Compose UI lifecycle, preserving pending shares across splash,
 * biometric lock, guest-to-login sign-in, and configuration changes.
 */
object AppIntentManager {
    private val _pendingShareFlow = MutableStateFlow<SharedIncomingData?>(null)
    val pendingShareFlow: StateFlow<SharedIncomingData?> = _pendingShareFlow.asStateFlow()

    private val consumedShareIds = LinkedHashSet<String>()
    private var pendingWidgetAction: String? = null

    var onIncomingShare: ((SharedIncomingData) -> Unit)? = null
    var onWidgetAction: ((String) -> Unit)? = null

    @Synchronized
    fun dispatchIncomingShare(data: SharedIncomingData) {
        if (data.id in consumedShareIds) return
        _pendingShareFlow.value = data
        onIncomingShare?.invoke(data)
    }

    @Synchronized
    fun peekPendingIncomingShare(): SharedIncomingData? = _pendingShareFlow.value

    @Synchronized
    fun consumePendingIncomingShare(shareId: String? = null): SharedIncomingData? {
        val current = _pendingShareFlow.value ?: return null
        if (shareId != null && current.id != shareId) return null
        markShareConsumedLocked(current.id)
        _pendingShareFlow.value = null
        return current
    }

    @Synchronized
    fun markShareConsumed(shareId: String?) {
        if (shareId.isNullOrBlank()) return
        markShareConsumedLocked(shareId)
        if (_pendingShareFlow.value?.id == shareId) {
            _pendingShareFlow.value = null
        }
    }

    private fun markShareConsumedLocked(id: String) {
        if (consumedShareIds.size >= 32) {
            val oldest = consumedShareIds.firstOrNull()
            if (oldest != null) consumedShareIds.remove(oldest)
        }
        consumedShareIds.add(id)
    }

    @Synchronized
    fun dispatchWidgetAction(action: String) {
        if (action.isBlank()) return
        val listener = onWidgetAction
        if (listener != null) {
            listener.invoke(action)
        } else {
            pendingWidgetAction = action
        }
    }

    @Synchronized
    fun consumePendingWidgetAction(): String? {
        val next = pendingWidgetAction
        pendingWidgetAction = null
        return next
    }
}
