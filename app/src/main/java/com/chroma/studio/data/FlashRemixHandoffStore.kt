package com.chroma.studio.data

import com.chroma.studio.model.FlashRemixConfig

/**
 * Thread-safe singleton handoff passing an active [FlashRemixConfig] cleanly from Flash Feed /
 * Entry Sheet -> Remix Camera -> FinalCutPro Video Editor -> Post Creation without leaking across
 * unrelated creation flows.
 */
object FlashRemixHandoffStore {
    @Volatile
    private var pendingConfig: FlashRemixConfig? = null

    @Volatile
    private var latchedBackStackEntryId: String? = null

    @Synchronized
    fun set(config: FlashRemixConfig?) {
        pendingConfig = config
        latchedBackStackEntryId = null
    }

    @Synchronized
    fun peek(): FlashRemixConfig? = pendingConfig

    /**
     * Latches ownership to a specific Compose `NavBackStackEntry.id` so recompositions inside
     * the editor keep the same remix config until consumed or cleared.
     */
    @Synchronized
    fun peekForEntry(entryId: String): FlashRemixConfig? {
        val cfg = pendingConfig ?: return null
        if (latchedBackStackEntryId == null || latchedBackStackEntryId == entryId) {
            latchedBackStackEntryId = entryId
            return cfg
        }
        return cfg
    }

    @Synchronized
    fun update(transform: (FlashRemixConfig) -> FlashRemixConfig) {
        pendingConfig = pendingConfig?.let(transform)
    }

    @Synchronized
    fun clear() {
        pendingConfig = null
        latchedBackStackEntryId = null
    }
}
