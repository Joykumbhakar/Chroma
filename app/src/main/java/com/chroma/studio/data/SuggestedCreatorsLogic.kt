package com.chroma.studio.data

import android.content.Context
import com.chroma.studio.model.UserProfile

/**
 * Persists locally dismissed "Suggested for you" creator cards per viewer account.
 */
object DismissedSuggestionsStore {
    private const val PREFS_NAME = "oscellion_dismissed_suggestions"
    private const val KEY_PREFIX = "dismissed_"

    fun load(context: Context, viewerUid: String): Set<String> {
        return runCatching {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.getStringSet("$KEY_PREFIX${viewerUid.ifBlank { "guest" }}", emptySet())?.toSet()
                ?: emptySet()
        }.getOrDefault(emptySet())
    }

    fun dismiss(context: Context, viewerUid: String, targetUid: String) {
        if (targetUid.isBlank()) return
        runCatching {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val key = "$KEY_PREFIX${viewerUid.ifBlank { "guest" }}"
            val updated = (prefs.getStringSet(key, emptySet()) ?: emptySet()).toMutableSet()
            updated.add(targetUid)
            prefs.edit().putStringSet(key, updated).apply()
        }
    }
}

/**
 * Pure JVM ranker & filter for private-profile "Suggested for you" creator cards.
 */
object ProfileSuggestedCreatorsRanker {

    fun rank(
        candidates: List<UserProfile>,
        mutualFollowers: List<UserProfile> = emptyList(),
        viewerUid: String?,
        targetProfileUid: String,
        followingIds: Set<String> = emptySet(),
        blockedIds: Set<String> = emptySet(),
        dismissedIds: Set<String> = emptySet(),
        limit: Int = 15
    ): List<UserProfile> {
        val viewer = viewerUid?.takeIf { it.isNotBlank() }
        val excluded = HashSet<String>(followingIds.size + blockedIds.size + dismissedIds.size + 2).apply {
            if (viewer != null) add(viewer)
            if (targetProfileUid.isNotBlank()) add(targetProfileUid)
            addAll(followingIds)
            addAll(blockedIds)
            addAll(dismissedIds)
        }

        val mutualUids = mutualFollowers
            .asSequence()
            .map { it.uid }
            .filter { it.isNotBlank() }
            .toHashSet()

        return (mutualFollowers.asSequence() + candidates.asSequence())
            .filter { it.uid.isNotBlank() && it.uid !in excluded }
            .distinctBy { it.uid }
            .sortedWith(
                compareByDescending<UserProfile> { it.uid in mutualUids }
                    .thenByDescending { it.verified }
                    .thenByDescending { it.followersCount }
            )
            .take(limit.coerceAtLeast(1))
            .toList()
    }
}
