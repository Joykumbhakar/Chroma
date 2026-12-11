package com.chroma.studio.data

import com.chroma.studio.model.DiscoverPost
import com.chroma.studio.model.FlashVideo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CreatorInsightsChartLogicTest {

    @Test
    fun buildFlashPerformanceSeries_distributesAcrossBucketsAndTracksPeak() {
        val now = 1_700_000_000_000L
        val day = 24L * 60L * 60L * 1000L
        val flashes = listOf(
            FlashVideo(
                id = "f1",
                caption = "Older Flash",
                viewsCount = 120L,
                totalWatchTimeMs = 240_000L,
                completionsCount = 60L,
                timestamp = now - (6L * day)
            ),
            FlashVideo(
                id = "f2",
                caption = "Peak Flash",
                viewsCount = 480L,
                totalWatchTimeMs = 960_000L,
                completionsCount = 300L,
                timestamp = now - (1L * day)
            )
        )

        val series = CreatorInsightsChartCalculator.buildFlashPerformanceSeries(
            flashes = flashes,
            timeRange = InsightTimeRange.DAYS_7,
            showViewCounts = true,
            trackRetention = true,
            nowMs = now
        )

        assertEquals(5, series.buckets.size)
        assertFalse(series.isEmpty)
        assertEquals(600L, series.totalPrimaryCount)
        assertEquals(1_200L, series.totalSecondaryCount)
        assertEquals(1, series.buckets.count { it.hasHighlightDot })
        assertTrue(series.buckets.any { it.primaryCount == 480L && it.hasHighlightDot })
    }

    @Test
    fun buildPostPerformanceSeries_handlesZeroActivityCleanly() {
        val series = CreatorInsightsChartCalculator.buildPostPerformanceSeries(
            works = emptyList(),
            timeRange = InsightTimeRange.DAYS_30,
            nowMs = 1_700_000_000_000L
        )

        assertEquals(5, series.buckets.size)
        assertTrue(series.isEmpty)
        assertEquals(0L, series.totalPrimaryCount)
        assertTrue(series.buckets.all { it.totalFraction == 0f && it.baseFraction == 0f })
    }

    @Test
    fun buildVeracityDataset_segmentsSumExactlyToTotalCount() {
        val summary = CreatorInsightsSummary(
            totalViews = 1_237L,
            flashViews = 900L,
            workViews = 337L,
            avgWatchSec = 14L,
            completionRatePct = 62.0,
            totalLikes = 210L,
            totalRemixes = 18L,
            totalShares = 29L
        )

        VeracityDimension.entries.forEach { dimension ->
            val data = CreatorInsightsChartCalculator.buildVeracityDataset(
                summary = summary,
                dimension = dimension,
                showViewCounts = true
            )
            assertEquals(1_237L, data.totalCount)
            assertEquals(3, data.segments.size)
            assertEquals(1_237L, data.segments.sumOf { it.count })
        }
    }

    @Test
    fun buildCountryAndChannelBreakdown_scalesZerosAndPositiveCountsAccurately() {
        val emptySummary = CreatorInsightsSummary()
        val zeroCountries = CreatorInsightsChartCalculator.buildCountryBreakdown(
            summary = emptySummary,
            tab = CountryFocusTab.ORGANIC
        )
        assertTrue(zeroCountries.all { it.count == 0L && it.shareFraction == 0f })

        val activeSummary = CreatorInsightsSummary(
            totalViews = 1_000L,
            flashViews = 700L,
            workViews = 300L
        )
        val countries = CreatorInsightsChartCalculator.buildCountryBreakdown(
            summary = activeSummary,
            tab = CountryFocusTab.ORGANIC
        )
        assertEquals(840L, countries.sumOf { it.count })

        val channels = CreatorInsightsChartCalculator.buildChannelBreakdown(summary = activeSummary)
        assertEquals(1_000L, channels.sumOf { it.count })
    }
}
