package com.chroma.studio.data

import com.chroma.studio.model.DiscoverPost
import com.chroma.studio.model.FlashVideo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CreatorInsightsLogicTest {

    private val nowMs = 1_700_000_000_000L
    private val dayMs = 86_400_000L

    @Test
    fun summarize_deduplicatesCrossPostedFlashesFromWorks() {
        val flash1 = FlashVideo(
            id = "f1",
            caption = "Flash 1",
            viewsCount = 120L,
            totalWatchTimeMs = 480_000L, // 4s avg
            completionsCount = 60L,      // 50%
            likesCount = 15,
            remixCount = 3,
            shareCount = 4,
            timestamp = nowMs - 2 * dayMs
        )
        // Cross-posted representation returned by DiscoverRepository.getWorksByUser
        val duplicateFlashAsWork = DiscoverPost(
            id = "f1",
            title = "Flash 1",
            postType = "flash",
            viewsCount = 120L,
            likesCount = 15,
            remixCount = 3,
            shareCount = 4,
            timestamp = nowMs - 2 * dayMs
        )
        val regularWork = DiscoverPost(
            id = "w1",
            title = "Artwork 1",
            postType = "work",
            viewsCount = 80L,
            likesCount = 10,
            remixCount = 2,
            shareCount = 1,
            timestamp = nowMs - 2 * dayMs
        )

        val summary = CreatorInsightsCalculator.summarize(
            flashes = listOf(flash1, flash1),
            works = listOf(duplicateFlashAsWork, regularWork, regularWork),
            nowMs = nowMs
        )

        assertEquals(200L, summary.totalViews)
        assertEquals(120L, summary.flashViews)
        assertEquals(80L, summary.workViews)
        assertEquals(4L, summary.avgWatchSec)
        assertEquals(50.0, summary.completionRatePct, 0.01)
        assertEquals(25L, summary.totalLikes)
        assertEquals(5L, summary.totalRemixes)
        assertEquals(5L, summary.totalShares)
        assertEquals(listOf("f1"), summary.topFlashes.map { it.id })
        assertEquals(listOf("w1"), summary.topWorks.map { it.id })
    }

    @Test
    fun summarize_respectsTimeRangeArchivedAndTakedownFlags() {
        val recentFlash = FlashVideo(
            id = "recent",
            viewsCount = 50L,
            timestamp = nowMs - 3 * dayMs
        )
        val oldFlash = FlashVideo(
            id = "old",
            viewsCount = 200L,
            timestamp = nowMs - 20 * dayMs
        )
        val archivedFlash = FlashVideo(
            id = "arch",
            viewsCount = 90L,
            isArchived = true,
            timestamp = nowMs - 1 * dayMs
        )
        val takenDownWork = DiscoverPost(
            id = "td",
            viewsCount = 500L,
            isTakedown = true,
            timestamp = nowMs - 1 * dayMs
        )

        val sevenDaysExcluded = CreatorInsightsCalculator.summarize(
            flashes = listOf(recentFlash, oldFlash, archivedFlash),
            works = listOf(takenDownWork),
            timeRange = InsightTimeRange.DAYS_7,
            includeArchived = false,
            nowMs = nowMs
        )
        assertEquals(50L, sevenDaysExcluded.totalViews)
        assertEquals(listOf("recent"), sevenDaysExcluded.topFlashes.map { it.id })
        assertTrue(sevenDaysExcluded.topWorks.isEmpty())

        val thirtyDaysWithArchived = CreatorInsightsCalculator.summarize(
            flashes = listOf(recentFlash, oldFlash, archivedFlash),
            works = listOf(takenDownWork),
            timeRange = InsightTimeRange.DAYS_30,
            includeArchived = true,
            nowMs = nowMs
        )
        assertEquals(340L, thirtyDaysWithArchived.totalViews)
        assertEquals(3, thirtyDaysWithArchived.filteredFlashes.size)
        assertEquals(1, thirtyDaysWithArchived.archivedCount)
        assertTrue(thirtyDaysWithArchived.filteredWorks.isEmpty())
    }

    @Test
    fun summarize_handlesZeroViewsWithoutDivideByZeroAndClampsCompletion() {
        val zeroFlash = FlashVideo(
            id = "z1",
            viewsCount = 0L,
            totalWatchTimeMs = 10_000L,
            completionsCount = 2L,
            timestamp = nowMs
        )
        val zeroSummary = CreatorInsightsCalculator.summarize(
            flashes = listOf(zeroFlash),
            works = emptyList(),
            nowMs = nowMs
        )
        assertEquals(0L, zeroSummary.avgWatchSec)
        assertEquals(0.0, zeroSummary.completionRatePct, 0.001)

        val clampedFlash = FlashVideo(
            id = "c1",
            viewsCount = 10L,
            totalWatchTimeMs = 35_000L,
            completionsCount = 25L,
            timestamp = nowMs
        )
        val clampedSummary = CreatorInsightsCalculator.summarize(
            flashes = listOf(clampedFlash),
            works = emptyList(),
            nowMs = nowMs
        )
        assertEquals(3L, clampedSummary.avgWatchSec)
        assertEquals(100.0, clampedSummary.completionRatePct, 0.001)
    }

    @Test
    fun summarize_sortsTopListsBySelectedSortMode() {
        val highViews = FlashVideo(id = "v", viewsCount = 500L, likesCount = 5, remixCount = 1, timestamp = nowMs)
        val highLikes = FlashVideo(id = "l", viewsCount = 100L, likesCount = 80, remixCount = 2, timestamp = nowMs)
        val highRemixes = FlashVideo(id = "r", viewsCount = 50L, likesCount = 10, remixCount = 19, timestamp = nowMs)

        val byViews = CreatorInsightsCalculator.summarize(
            flashes = listOf(highLikes, highRemixes, highViews),
            works = emptyList(),
            sortMode = InsightSortMode.VIEWS,
            nowMs = nowMs
        )
        assertEquals(listOf("v", "l", "r"), byViews.topFlashes.map { it.id })

        val byLikes = CreatorInsightsCalculator.summarize(
            flashes = listOf(highLikes, highRemixes, highViews),
            works = emptyList(),
            sortMode = InsightSortMode.LIKES,
            nowMs = nowMs
        )
        assertEquals(listOf("l", "r", "v"), byLikes.topFlashes.map { it.id })

        val byRemixes = CreatorInsightsCalculator.summarize(
            flashes = listOf(highLikes, highRemixes, highViews),
            works = emptyList(),
            sortMode = InsightSortMode.REMIXES,
            nowMs = nowMs
        )
        assertEquals(listOf("r", "l", "v"), byRemixes.topFlashes.map { it.id })
    }
}
