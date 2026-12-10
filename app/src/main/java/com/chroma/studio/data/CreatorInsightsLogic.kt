package com.chroma.studio.data

import android.content.Context
import com.chroma.studio.model.DiscoverPost
import com.chroma.studio.model.FlashVideo

enum class InsightTimeRange(val label: String, val days: Int) {
    DAYS_7("7 Days", 7),
    DAYS_30("30 Days", 30),
    ALL("All Time", 0)
}

enum class InsightSortMode(val label: String) {
    VIEWS("Views"),
    LIKES("Likes"),
    REMIXES("Remixes")
}

data class InsightPreferences(
    val trackViewsAndRetention: Boolean = true,
    val showViewCountsInInsights: Boolean = true,
    val includeArchivedInInsights: Boolean = false
)

data class CreatorInsightsSummary(
    val totalViews: Long = 0L,
    val flashViews: Long = 0L,
    val workViews: Long = 0L,
    val avgWatchSec: Long = 0L,
    val completionRatePct: Double = 0.0,
    val totalLikes: Long = 0L,
    val totalRemixes: Long = 0L,
    val totalShares: Long = 0L,
    val filteredFlashes: List<FlashVideo> = emptyList(),
    val filteredWorks: List<DiscoverPost> = emptyList(),
    val topFlashes: List<FlashVideo> = emptyList(),
    val topWorks: List<DiscoverPost> = emptyList(),
    val archivedCount: Int = 0
)

object InsightSettingsStore {
    private const val PREFS_NAME = "oscellion_insights_prefs"
    private const val KEY_TRACK_VIEWS = "track_views_retention"
    private const val KEY_SHOW_COUNTS = "show_view_counts_insights"
    private const val KEY_INCLUDE_ARCHIVED = "include_archived_insights"

    fun load(context: Context): InsightPreferences {
        return runCatching {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            InsightPreferences(
                trackViewsAndRetention = prefs.getBoolean(KEY_TRACK_VIEWS, true),
                showViewCountsInInsights = prefs.getBoolean(KEY_SHOW_COUNTS, true),
                includeArchivedInInsights = prefs.getBoolean(KEY_INCLUDE_ARCHIVED, false)
            )
        }.getOrDefault(InsightPreferences())
    }

    fun isTrackingEnabled(context: Context): Boolean = load(context).trackViewsAndRetention

    fun save(context: Context, preferences: InsightPreferences) {
        runCatching {
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_TRACK_VIEWS, preferences.trackViewsAndRetention)
                .putBoolean(KEY_SHOW_COUNTS, preferences.showViewCountsInInsights)
                .putBoolean(KEY_INCLUDE_ARCHIVED, preferences.includeArchivedInInsights)
                .apply()
        }
    }
}

/**
 * Pure JVM analytics aggregator for Creator Insights.
 * Deduplicates cross-posted Flashes returned inside Community Works so totals and top lists
 * never double-count Flash videos.
 */
object CreatorInsightsCalculator {

    private const val MILLIS_PER_DAY = 86_400_000L

    fun summarize(
        flashes: List<FlashVideo>,
        works: List<DiscoverPost>,
        timeRange: InsightTimeRange = InsightTimeRange.ALL,
        sortMode: InsightSortMode = InsightSortMode.VIEWS,
        includeArchived: Boolean = false,
        nowMs: Long = System.currentTimeMillis(),
        topLimit: Int = 15
    ): CreatorInsightsSummary {
        val cutoffMs = if (timeRange.days > 0) nowMs - timeRange.days * MILLIS_PER_DAY else Long.MIN_VALUE

        val scopedFlashes = flashes
            .asSequence()
            .filter { it.id.isNotBlank() && !it.isTakedown }
            .filter { includeArchived || !it.isArchived }
            .filter { it.timestamp == 0L || it.timestamp >= cutoffMs }
            .distinctBy { it.id }
            .toList()

        val flashIds = scopedFlashes.mapTo(HashSet(scopedFlashes.size)) { it.id }

        // DiscoverRepository.getWorksByUser merges flash_videos into DiscoverPost; exclude them here
        // so Flash metrics are never counted twice across both sections.
        val scopedWorks = works
            .asSequence()
            .filter { it.id.isNotBlank() && !it.isTakedown }
            .filter { it.id !in flashIds }
            .filter { includeArchived || !it.isArchived }
            .filter { it.timestamp == 0L || it.timestamp >= cutoffMs }
            .distinctBy { it.id }
            .toList()

        val flashViews = scopedFlashes.sumOf { it.viewsCount.coerceAtLeast(0L) }
        val workViews = scopedWorks.sumOf { it.viewsCount.coerceAtLeast(0L) }
        val totalViews = flashViews + workViews
        val totalWatchTimeMs = scopedFlashes.sumOf { it.totalWatchTimeMs.coerceAtLeast(0L) }
        val avgWatchSec = if (flashViews > 0L) (totalWatchTimeMs / flashViews) / 1000L else 0L
        val totalCompletions = scopedFlashes.sumOf { it.completionsCount.coerceAtLeast(0L) }
        val completionRatePct = if (flashViews > 0L) {
            ((totalCompletions * 100.0) / flashViews).coerceIn(0.0, 100.0)
        } else {
            0.0
        }

        val totalLikes = scopedFlashes.sumOf { it.likesCount.coerceAtLeast(0).toLong() } +
            scopedWorks.sumOf { it.likesCount.coerceAtLeast(0).toLong() }
        val totalRemixes = scopedFlashes.sumOf { it.remixCount.coerceAtLeast(0).toLong() } +
            scopedWorks.sumOf { it.remixCount.coerceAtLeast(0).toLong() }
        val totalShares = scopedFlashes.sumOf { it.shareCount.coerceAtLeast(0).toLong() } +
            scopedWorks.sumOf { it.shareCount.coerceAtLeast(0).toLong() }

        val topFlashes = when (sortMode) {
            InsightSortMode.VIEWS -> scopedFlashes.sortedByDescending { it.viewsCount }
            InsightSortMode.LIKES -> scopedFlashes.sortedByDescending { it.likesCount }
            InsightSortMode.REMIXES -> scopedFlashes.sortedByDescending { it.remixCount }
        }.take(topLimit)

        val topWorks = when (sortMode) {
            InsightSortMode.VIEWS -> scopedWorks.sortedByDescending { it.viewsCount }
            InsightSortMode.LIKES -> scopedWorks.sortedByDescending { it.likesCount }
            InsightSortMode.REMIXES -> scopedWorks.sortedByDescending { it.remixCount }
        }.take(topLimit)

        val archivedCount = scopedFlashes.count { it.isArchived } + scopedWorks.count { it.isArchived }

        return CreatorInsightsSummary(
            totalViews = totalViews,
            flashViews = flashViews,
            workViews = workViews,
            avgWatchSec = avgWatchSec,
            completionRatePct = completionRatePct,
            totalLikes = totalLikes,
            totalRemixes = totalRemixes,
            totalShares = totalShares,
            filteredFlashes = scopedFlashes,
            filteredWorks = scopedWorks,
            topFlashes = topFlashes,
            topWorks = topWorks,
            archivedCount = archivedCount
        )
    }
}
