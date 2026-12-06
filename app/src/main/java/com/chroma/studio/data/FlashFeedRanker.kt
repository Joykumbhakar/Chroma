package com.chroma.studio.data

import com.chroma.studio.model.FlashVideo
import kotlin.math.exp
import kotlin.math.ln

/**
 * Runtime discovery & personalization signals used by [FlashFeedRanker] so every session and
 * pull-to-refresh surfaces fresh, unseen, and varied Flash videos rather than a frozen list.
 */
data class FlashFeedRankingSignals(
    val followingUserIds: Set<String> = emptySet(),
    val preferredHashtags: Set<String> = emptySet(),
    val preferredTemplateIds: Set<String> = emptySet(),
    val seenFlashIds: Set<String> = emptySet(),
    val currentUserId: String? = null,
    val nowMs: Long = System.currentTimeMillis(),
    val refreshSeed: Long = 0L,
    val previousFirstId: String? = null,
    val recentOpenerIds: List<String> = emptyList()
)

/**
 * Pure-JVM short-video discovery ranker balancing:
 * - Unseen-video priority (+1,000 tier gap)
 * - Creator diversity spacing across adjacent Flashes
 * - Exponential freshness decay & logarithmic engagement quality
 * - Creator/hashtag/template affinity
 * - High-variance refresh seed jitter + opener rotation guarantee on refresh
 */
object FlashFeedRanker {

    private const val ONE_HOUR_MS = 3_600_000.0
    private const val OWN_FRESH_PIN_WINDOW_MS = 5 * 60_000L
    private const val OWN_PIN_BONUS = 10_000.0
    private const val UNSEEN_TIER_BONUS = 1_000.0
    private const val DIVERSITY_LOOKAHEAD = 5

    fun rank(
        candidates: List<FlashVideo>,
        signals: FlashFeedRankingSignals
    ): List<FlashVideo> {
        if (candidates.size <= 1) return candidates.distinctBy { it.id }

        val normalizedTags = signals.preferredHashtags
            .map { it.trim().removePrefix("#").lowercase() }
            .filter { it.isNotEmpty() }
            .toSet()

        val preScored = candidates
            .distinctBy { it.id }
            .map { video ->
                val pinned = isOwnFreshPin(video, signals)
                val seen = !pinned && signals.seenFlashIds.contains(video.id)
                Triple(video, pinned, seen)
            }
        val allSeenMode = preScored.none { (_, pinned, seen) -> !pinned && !seen }

        val scored = preScored
            .map { (video, pinned, seen) ->
                val score = computeScore(video, signals, normalizedTags, pinned, seen, allSeenMode)
                ScoredFlash(video = video, isPinned = pinned, isSeen = seen, score = score)
            }
            .sortedWith(
                compareByDescending<ScoredFlash> { it.score }
                    .thenByDescending { it.video.timestamp }
            )

        val diversified = CommunityFeedRanker.diversifyByCreator(
            sortedItems = scored,
            itemId = { it.video },
            creatorId = { it.video.creatorId },
            isPinned = { it.isPinned },
            isSeen = { it.isSeen },
            lookahead = DIVERSITY_LOOKAHEAD
        )

        return rotateOpenerIfRepeated(diversified, signals)
    }

    /**
     * Derives normalized affinity hashtags from Flash videos the viewer has liked or saved.
     */
    fun extractPreferredHashtags(
        videos: List<FlashVideo>,
        likedIds: Set<String>,
        currentUserId: String? = null,
        maxTags: Int = 24
    ): Set<String> {
        if (videos.isEmpty()) return emptySet()
        val tagWeights = HashMap<String, Int>()
        for (video in videos) {
            val isLiked = video.id in likedIds || (!currentUserId.isNullOrBlank() && video.likedBy.contains(currentUserId))
            val isSaved = !currentUserId.isNullOrBlank() && video.savedBy.contains(currentUserId)
            val weight = when {
                isSaved && isLiked -> 3
                isSaved -> 2
                isLiked -> 1
                else -> 0
            }
            if (weight == 0) continue
            for (raw in video.hashtags) {
                val clean = raw.trim().removePrefix("#").lowercase()
                if (clean.isNotEmpty()) {
                    tagWeights[clean] = (tagWeights[clean] ?: 0) + weight
                }
            }
        }
        return tagWeights.entries
            .sortedByDescending { it.value }
            .take(maxTags)
            .map { it.key }
            .toSet()
    }

    fun extractPreferredTemplateIds(
        videos: List<FlashVideo>,
        likedIds: Set<String>,
        currentUserId: String? = null
    ): Set<String> {
        if (videos.isEmpty()) return emptySet()
        return videos.mapNotNull { video ->
            val tpl = video.templateId?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val interacted = video.id in likedIds ||
                (!currentUserId.isNullOrBlank() && (video.likedBy.contains(currentUserId) || video.savedBy.contains(currentUserId)))
            if (interacted) tpl else null
        }.toSet()
    }

    private fun isOwnFreshPin(video: FlashVideo, signals: FlashFeedRankingSignals): Boolean {
        if (video.id.startsWith("temp_")) return true
        val uid = signals.currentUserId?.takeIf { it.isNotBlank() } ?: return false
        return video.creatorId == uid && (signals.nowMs - video.timestamp) in 0L..OWN_FRESH_PIN_WINDOW_MS
    }

    private fun computeScore(
        video: FlashVideo,
        signals: FlashFeedRankingSignals,
        preferredTags: Set<String>,
        isPinned: Boolean,
        isSeen: Boolean,
        allSeenMode: Boolean
    ): Double {
        if (isPinned) {
            return OWN_PIN_BONUS + (video.timestamp / 1_000_000_000_000.0)
        }

        val staticDamping = if (allSeenMode) 0.55 else 1.0
        val ageHours = (signals.nowMs - video.timestamp).coerceAtLeast(0L) / ONE_HOUR_MS
        val freshnessScore = 26.0 * exp(-ageHours / 48.0) * staticDamping

        val weightedEngagement = (
            video.likesCount * 1.2 +
                video.commentCount * 2.4 +
                video.remixCount * 3.2 +
                video.saveCount * 2.0 +
                (if (video.isFeatured) 8.0 else 0.0)
            ).coerceAtLeast(0.0)
        val engagementScore = ln(1.0 + weightedEngagement) * 4.8 * staticDamping

        val followingBoost = if (video.creatorId.isNotBlank() && signals.followingUserIds.contains(video.creatorId)) {
            14.0
        } else {
            0.0
        }

        val tagMatches = if (preferredTags.isEmpty()) 0 else {
            video.hashtags.count { raw ->
                preferredTags.contains(raw.trim().removePrefix("#").lowercase())
            }
        }
        val tagBoost = (tagMatches * 4.5).coerceAtMost(13.5)

        val templateBoost = if (!video.templateId.isNullOrBlank() && signals.preferredTemplateIds.contains(video.templateId)) {
            6.5
        } else {
            0.0
        }
        val trendingLift = if (video.isTrending && !video.trendingExcluded) 5.0 else 0.0
        val unseenBoost = if (!isSeen) UNSEEN_TIER_BONUS else 0.0

        // Widen jitter when all items are already seen so repeated refreshes produce fresh mixes
        val jitterWeight = if (allSeenMode) 56.0 else 28.0
        val jitter = CommunityFeedRanker.deterministicJitter(video.id, signals.refreshSeed) * jitterWeight

        return unseenBoost + freshnessScore + engagementScore + followingBoost + tagBoost + templateBoost + trendingLift + jitter
    }

    /**
     * When the viewer explicitly refreshes, ensure the #1 Flash rotates away from recently
     * shown openers so repeated refreshes never ping-pong A -> B -> A.
     */
    private fun rotateOpenerIfRepeated(
        ranked: List<FlashVideo>,
        signals: FlashFeedRankingSignals
    ): List<FlashVideo> {
        val blocked = LinkedHashSet<String>().apply {
            signals.previousFirstId?.takeIf { it.isNotBlank() }?.let { add(it) }
            signals.recentOpenerIds.filterTo(this) { it.isNotBlank() }
        }
        if (blocked.isEmpty() || ranked.size < 2) return ranked
        val first = ranked.first()
        if (first.id !in blocked || isOwnFreshPin(first, signals)) return ranked

        val firstSeen = signals.seenFlashIds.contains(first.id)
        val swapIdx = (1 until ranked.size).firstOrNull { idx ->
            val cand = ranked[idx]
            !isOwnFreshPin(cand, signals) &&
                signals.seenFlashIds.contains(cand.id) == firstSeen &&
                cand.id !in blocked
        } ?: (1 until ranked.size).firstOrNull { idx ->
            val cand = ranked[idx]
            !isOwnFreshPin(cand, signals) && cand.id !in blocked
        } ?: (1 until ranked.size).firstOrNull { idx ->
            ranked[idx].id != first.id && !isOwnFreshPin(ranked[idx], signals)
        } ?: return ranked

        val mutable = ranked.toMutableList()
        val promoted = mutable.removeAt(swapIdx)
        mutable.add(0, promoted)
        return mutable
    }

    private data class ScoredFlash(
        val video: FlashVideo,
        val isPinned: Boolean,
        val isSeen: Boolean,
        val score: Double
    )
}
