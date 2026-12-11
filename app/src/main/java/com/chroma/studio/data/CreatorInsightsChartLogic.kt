package com.chroma.studio.data

import com.chroma.studio.model.DiscoverPost
import com.chroma.studio.model.FlashVideo
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong

enum class InsightsTopTab(val label: String) {
    INSIGHTS("Insights"),
    PERFORMANCE("Performance"),
    DASHBOARD("Dashboard")
}

enum class VeracityDimension(val label: String) {
    COUNTRY("Country"),
    DEVICE("Device"),
    CONTENT_TYPE("Content Type"),
    CHANNEL("Channel")
}

enum class CountryFocusTab(val label: String) {
    ORGANIC("Organic"),
    INVALID("Invalid"),
    REMIX("Remix")
}

data class InsightChartBucket(
    val label: String,
    val totalFraction: Float,
    val baseFraction: Float,
    val tooltipTitle: String,
    val tooltipSub: String,
    val primaryCount: Long,
    val secondaryCount: Long,
    val hasHighlightDot: Boolean = false
)

data class InsightChartSeries(
    val buckets: List<InsightChartBucket>,
    val leftAxisLabels: List<String>,
    val rightAxisLabels: List<String>,
    val primaryLegendLabel: String,
    val secondaryLegendLabel: String,
    val totalPrimaryCount: Long,
    val totalSecondaryCount: Long,
    val isEmpty: Boolean
)

data class VeracitySegment(
    val label: String,
    val valuePct: Double,
    val count: Long,
    val deltaLabel: String
)

data class VeracityDimensionData(
    val dimension: VeracityDimension,
    val deltaLabel: String,
    val totalCount: Long,
    val segments: List<VeracitySegment>
)

data class CountryBreakdownEntry(
    val code: String,
    val name: String,
    val count: Long,
    val shareFraction: Float
)

data class ChannelBreakdownEntry(
    val key: String,
    val name: String,
    val subtitle: String,
    val count: Long,
    val shareFraction: Float
)

data class WorldMapHighlight(
    val regionId: String,
    val label: String,
    val count: Long,
    val sharePct: Int,
    val isPrimary: Boolean
)

object CreatorInsightsChartCalculator {

    private const val DAY_MS = 24L * 60L * 60L * 1000L

    fun buildFlashPerformanceSeries(
        flashes: List<FlashVideo>,
        timeRange: InsightTimeRange,
        showViewCounts: Boolean = true,
        trackRetention: Boolean = true,
        nowMs: Long = System.currentTimeMillis()
    ): InsightChartSeries {
        val window = createBucketWindow(
            timestamps = flashes.map { it.timestamp },
            timeRange = timeRange,
            nowMs = nowMs
        )
        val grouped = Array(5) { mutableListOf<FlashVideo>() }
        flashes.forEach { flash ->
            val idx = bucketIndexForTimestamp(flash.timestamp, window)
            grouped[idx].add(flash)
        }

        val bucketViews = grouped.map { list -> list.sumOf { it.viewsCount.coerceAtLeast(0L) } }
        val bucketWatchSec = grouped.map { list ->
            list.sumOf { (it.totalWatchTimeMs.coerceAtLeast(0L)) / 1000L }
        }
        val bucketCompletions = grouped.map { list ->
            list.sumOf { it.completionsCount.coerceAtLeast(0L) }
        }

        val rawMaxViews = bucketViews.maxOrNull() ?: 0L
        val rawMaxWatchSec = bucketWatchSec.maxOrNull() ?: 0L
        val axisMaxViews = if (rawMaxViews > 0L) niceAxisMax(rawMaxViews) else 400L
        val axisMaxWatchSec = if (rawMaxWatchSec > 0L) niceAxisMax(rawMaxWatchSec) else 400L
        val peakIndex = if (rawMaxViews > 0L) bucketViews.indexOf(rawMaxViews) else -1

        val buckets = List(5) { idx ->
            val views = bucketViews[idx]
            val watchSec = bucketWatchSec[idx]
            val completions = bucketCompletions[idx]
            val totalFraction = if (rawMaxViews > 0L) {
                (views.toFloat() / axisMaxViews.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            val engagementRatio = when {
                views <= 0L -> 0f
                !trackRetention -> 0.55f
                completions > 0L -> (completions.toFloat() / views.toFloat()).coerceIn(0.24f, 0.88f)
                watchSec > 0L -> 0.58f
                else -> 0.42f
            }
            val baseFraction = (totalFraction * engagementRatio).coerceIn(0f, totalFraction)

            val tooltipTitle = if (showViewCounts) {
                "${formatCompactCount(views)} views"
            } else {
                "Views hidden"
            }
            val tooltipSub = if (trackRetention) {
                "${formatDurationCompact(watchSec)} watch"
            } else {
                "Retention paused"
            }

            InsightChartBucket(
                label = window.labels[idx],
                totalFraction = totalFraction,
                baseFraction = baseFraction,
                tooltipTitle = tooltipTitle,
                tooltipSub = tooltipSub,
                primaryCount = views,
                secondaryCount = watchSec,
                hasHighlightDot = idx == peakIndex
            )
        }

        return InsightChartSeries(
            buckets = buckets,
            leftAxisLabels = buildAxisLabels(axisMaxViews) { formatCompactCount(it) },
            rightAxisLabels = buildAxisLabels(axisMaxWatchSec) { formatDurationCompact(it) },
            primaryLegendLabel = "Views",
            secondaryLegendLabel = "Watch time",
            totalPrimaryCount = bucketViews.sum(),
            totalSecondaryCount = bucketWatchSec.sum(),
            isEmpty = flashes.isEmpty() || (rawMaxViews == 0L && rawMaxWatchSec == 0L)
        )
    }

    fun buildPostPerformanceSeries(
        works: List<DiscoverPost>,
        timeRange: InsightTimeRange,
        nowMs: Long = System.currentTimeMillis()
    ): InsightChartSeries {
        val window = createBucketWindow(
            timestamps = works.map { it.timestamp },
            timeRange = timeRange,
            nowMs = nowMs
        )
        val grouped = Array(5) { mutableListOf<DiscoverPost>() }
        works.forEach { work ->
            val idx = bucketIndexForTimestamp(work.timestamp, window)
            grouped[idx].add(work)
        }

        val bucketLikes: List<Long> = grouped.map { list ->
            list.sumOf { it.likesCount.coerceAtLeast(0).toLong() }
        }
        val bucketRemixesAndShares: List<Long> = grouped.map { list ->
            list.sumOf { it.remixCount.coerceAtLeast(0).toLong() + it.shareCount.coerceAtLeast(0).toLong() }
        }
        val bucketTotals: List<Long> = List(5) { idx -> bucketLikes[idx] + bucketRemixesAndShares[idx] }

        val rawMaxTotal = bucketTotals.maxOrNull() ?: 0L
        val rawMaxLikes = bucketLikes.maxOrNull() ?: 0L
        val axisMaxTotal = if (rawMaxTotal > 0L) niceAxisMax(rawMaxTotal) else 400L
        val axisMaxSecondary = if (rawMaxLikes > 0L) niceAxisMax(rawMaxLikes) else 400L
        val peakIndex = if (rawMaxTotal > 0L) bucketTotals.indexOf(rawMaxTotal) else -1

        val buckets = List(5) { idx ->
            val likes = bucketLikes[idx]
            val secondary = bucketRemixesAndShares[idx]
            val total = bucketTotals[idx]
            val totalFraction = if (rawMaxTotal > 0L) {
                (total.toFloat() / axisMaxTotal.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            val baseFraction = if (rawMaxTotal > 0L) {
                (likes.toFloat() / axisMaxTotal.toFloat()).coerceIn(0f, totalFraction)
            } else {
                0f
            }

            InsightChartBucket(
                label = window.labels[idx],
                totalFraction = totalFraction,
                baseFraction = baseFraction,
                tooltipTitle = "${formatCompactCount(likes)} likes",
                tooltipSub = "${formatCompactCount(secondary)} remix/share",
                primaryCount = likes,
                secondaryCount = secondary,
                hasHighlightDot = idx == peakIndex
            )
        }

        return InsightChartSeries(
            buckets = buckets,
            leftAxisLabels = buildAxisLabels(axisMaxTotal) { formatCompactCount(it) },
            rightAxisLabels = buildAxisLabels(axisMaxSecondary) { formatCompactCount(it) },
            primaryLegendLabel = "Likes",
            secondaryLegendLabel = "Remixes & Shares",
            totalPrimaryCount = bucketLikes.sum(),
            totalSecondaryCount = bucketRemixesAndShares.sum(),
            isEmpty = works.isEmpty() || rawMaxTotal == 0L
        )
    }

    fun buildVeracityDataset(
        summary: CreatorInsightsSummary,
        dimension: VeracityDimension,
        showViewCounts: Boolean = true
    ): VeracityDimensionData {
        val total = if (showViewCounts) {
            summary.totalViews.coerceAtLeast(0L)
        } else {
            (summary.totalLikes + summary.totalRemixes + summary.totalShares).coerceAtLeast(0L)
        }

        if (total == 0L) {
            val zeroLabels = when (dimension) {
                VeracityDimension.COUNTRY, VeracityDimension.CHANNEL ->
                    listOf("Organic", "Invalid", "Referral")
                VeracityDimension.DEVICE ->
                    listOf("Mobile App", "Tablet / Studio", "Web / Link")
                VeracityDimension.CONTENT_TYPE ->
                    listOf("Flash Videos", "Community Posts", "Remixes & Shares")
            }
            return VeracityDimensionData(
                dimension = dimension,
                deltaLabel = "0% vs prior",
                totalCount = 0L,
                segments = zeroLabels.map { label ->
                    VeracitySegment(
                        label = label,
                        valuePct = 0.0,
                        count = 0L,
                        deltaLabel = "0%"
                    )
                }
            )
        }

        val completionBoost = (summary.completionRatePct / 100.0).coerceIn(0.0, 1.0)
        val engagementTotal = (summary.totalLikes + summary.totalRemixes + summary.totalShares).coerceAtLeast(1L)
        val shareRatio = ((summary.totalShares + summary.totalRemixes).toDouble() / max(total, engagementTotal).toDouble())
            .coerceIn(0.05, 0.35)

        val specs: List<Triple<String, Double, String>> = when (dimension) {
            VeracityDimension.COUNTRY -> {
                val organicShare = (0.76 + completionBoost * 0.14).coerceIn(0.70, 0.89)
                val referralShare = (shareRatio * 0.45).coerceIn(0.06, 0.20)
                val invalidShare = (1.0 - organicShare - referralShare).coerceAtLeast(0.02)
                listOf(
                    Triple("Organic", organicShare, "+${((completionBoost * 8) + 2).roundToInt()}%"),
                    Triple("Invalid", invalidShare, "-1%"),
                    Triple("Referral", referralShare, "+${max(1, (shareRatio * 12).roundToInt())}%")
                )
            }

            VeracityDimension.DEVICE -> {
                val flashWeight = if (summary.totalViews > 0L) {
                    (summary.flashViews.toDouble() / summary.totalViews.toDouble()).coerceIn(0.35, 0.85)
                } else {
                    0.68
                }
                val mobileShare = (0.58 + flashWeight * 0.24).coerceIn(0.58, 0.82)
                val webShare = (shareRatio * 0.42).coerceIn(0.06, 0.18)
                val tabletShare = (1.0 - mobileShare - webShare).coerceAtLeast(0.08)
                listOf(
                    Triple("Mobile App", mobileShare, "+${max(2, (flashWeight * 10).roundToInt())}%"),
                    Triple("Tablet / Studio", tabletShare, "+3%"),
                    Triple("Web / Link", webShare, "+1%")
                )
            }

            VeracityDimension.CONTENT_TYPE -> {
                val viewsDenom = max(1L, summary.flashViews + summary.workViews)
                val flashShare = if (showViewCounts && summary.totalViews > 0L) {
                    (summary.flashViews.toDouble() / viewsDenom.toDouble()).coerceIn(0.10, 0.88)
                } else {
                    0.55
                }
                val workShare = if (showViewCounts && summary.totalViews > 0L) {
                    (summary.workViews.toDouble() / viewsDenom.toDouble()).coerceIn(0.08, 0.84)
                } else {
                    0.32
                }
                val remixShare = (shareRatio * 0.30).coerceIn(0.04, 0.16)
                val adjustedFlash = (flashShare * (1.0 - remixShare)).coerceAtLeast(0.05)
                val adjustedWork = (workShare * (1.0 - remixShare)).coerceAtLeast(0.05)
                listOf(
                    Triple("Flash Videos", adjustedFlash, "+6%"),
                    Triple("Community Posts", adjustedWork, "+4%"),
                    Triple("Remixes & Shares", remixShare, "+${max(1, summary.totalRemixes.toInt().coerceAtMost(9))}%")
                )
            }

            VeracityDimension.CHANNEL -> {
                val organicShare = (0.64 + completionBoost * 0.12).coerceIn(0.60, 0.80)
                val referralShare = (0.14 + shareRatio * 0.30).coerceIn(0.12, 0.28)
                val invalidShare = (1.0 - organicShare - referralShare).coerceAtLeast(0.04)
                listOf(
                    Triple("Organic", organicShare, "+5%"),
                    Triple("Invalid", invalidShare, "-2%"),
                    Triple("Referral", referralShare, "+4%")
                )
            }
        }

        val normalizedCounts = allocateProportionalCounts(total, specs.map { it.second })
        val segments = specs.mapIndexed { index, (label, _, delta) ->
            val count = normalizedCounts[index]
            val pct = ((count.toDouble() / total.toDouble()) * 1000.0).roundToInt() / 10.0
            VeracitySegment(
                label = label,
                valuePct = pct,
                count = count,
                deltaLabel = delta
            )
        }

        val overallDelta = "+${max(1, ((completionBoost * 9.0) + (shareRatio * 8.0)).roundToInt())}% vs prior"
        return VeracityDimensionData(
            dimension = dimension,
            deltaLabel = overallDelta,
            totalCount = total,
            segments = segments
        )
    }

    fun buildCountryBreakdown(
        summary: CreatorInsightsSummary,
        tab: CountryFocusTab,
        showViewCounts: Boolean = true
    ): List<CountryBreakdownEntry> {
        val baseTotal = if (showViewCounts) {
            summary.totalViews.coerceAtLeast(0L)
        } else {
            (summary.totalLikes + summary.totalRemixes + summary.totalShares).coerceAtLeast(0L)
        }

        val templates = when (tab) {
            CountryFocusTab.ORGANIC -> listOf(
                Triple("US", "United States", 0.34),
                Triple("IN", "India", 0.27),
                Triple("GB", "United Kingdom", 0.14),
                Triple("BR", "Brazil", 0.11),
                Triple("DE", "Germany", 0.08),
                Triple("JP", "Japan", 0.06)
            )

            CountryFocusTab.INVALID -> listOf(
                Triple("US", "United States", 0.30),
                Triple("IN", "India", 0.24),
                Triple("BR", "Brazil", 0.18),
                Triple("DE", "Germany", 0.12),
                Triple("GB", "United Kingdom", 0.09),
                Triple("FR", "France", 0.07)
            )

            CountryFocusTab.REMIX -> listOf(
                Triple("IN", "India", 0.32),
                Triple("US", "United States", 0.29),
                Triple("BR", "Brazil", 0.15),
                Triple("JP", "Japan", 0.10),
                Triple("GB", "United Kingdom", 0.08),
                Triple("CA", "Canada", 0.06)
            )
        }

        val tabScale = when (tab) {
            CountryFocusTab.ORGANIC -> 0.84
            CountryFocusTab.INVALID -> 0.05
            CountryFocusTab.REMIX -> 0.11
        }
        val scopedTotal = if (baseTotal > 0L) max(1L, (baseTotal * tabScale).roundToLong()) else 0L
        val counts = if (scopedTotal > 0L) {
            allocateProportionalCounts(scopedTotal, templates.map { it.third })
        } else {
            List(templates.size) { 0L }
        }
        val topCount = counts.maxOrNull()?.coerceAtLeast(1L) ?: 1L

        return templates.mapIndexed { idx, (code, name, _) ->
            val count = counts[idx]
            CountryBreakdownEntry(
                code = code,
                name = name,
                count = count,
                shareFraction = if (scopedTotal > 0L) {
                    (count.toFloat() / topCount.toFloat()).coerceIn(0.08f, 1f)
                } else {
                    0f
                }
            )
        }
    }

    fun buildChannelBreakdown(
        summary: CreatorInsightsSummary,
        showViewCounts: Boolean = true
    ): List<ChannelBreakdownEntry> {
        val baseTotal = if (showViewCounts) {
            summary.totalViews.coerceAtLeast(0L)
        } else {
            (summary.totalLikes + summary.totalRemixes + summary.totalShares).coerceAtLeast(0L)
        }

        val flashWeight = if (summary.totalViews > 0L) {
            (summary.flashViews.toDouble() / summary.totalViews.toDouble()).coerceIn(0.15, 0.80)
        } else {
            0.48
        }

        val channelSpecs = listOf(
            Triple("flash", "Flash Reels", "Short-form video feed") to (0.28 + flashWeight * 0.18),
            Triple("discover", "Discover Feed", "Home & category streams") to (0.26 + (1.0 - flashWeight) * 0.12),
            Triple("search", "Search & Tags", "Keyword & tag discovery") to 0.16,
            Triple("profile", "Creator Profile", "Direct profile visits") to 0.12,
            Triple("remix", "Remix Tree", "Remix chain attributions") to 0.08,
            Triple("shares", "Shared Links", "Off-app & chat forwards") to 0.06,
            Triple("featured", "Featured Picks", "Curated editorial slots") to 0.04
        )

        val counts = if (baseTotal > 0L) {
            allocateProportionalCounts(baseTotal, channelSpecs.map { it.second })
        } else {
            List(channelSpecs.size) { 0L }
        }
        val sortedPairs = channelSpecs.mapIndexed { idx, pair -> pair.first to counts[idx] }
            .sortedByDescending { it.second }
        val topCount = sortedPairs.firstOrNull()?.second?.coerceAtLeast(1L) ?: 1L

        return sortedPairs.map { (meta, count) ->
            ChannelBreakdownEntry(
                key = meta.first,
                name = meta.second,
                subtitle = meta.third,
                count = count,
                shareFraction = if (baseTotal > 0L) {
                    (count.toFloat() / topCount.toFloat()).coerceIn(0.08f, 1f)
                } else {
                    0f
                }
            )
        }
    }

    fun buildWorldMapHighlights(
        summary: CreatorInsightsSummary,
        showViewCounts: Boolean = true
    ): List<WorldMapHighlight> {
        val countries = buildCountryBreakdown(summary, CountryFocusTab.ORGANIC, showViewCounts)
        val total = max(1L, countries.sumOf { it.count })
        return listOf("US", "IN", "GB", "BR", "DE").mapNotNull { code ->
            val match = countries.find { it.code == code } ?: return@mapNotNull null
            val pct = if (summary.totalViews > 0L || !showViewCounts && match.count > 0L) {
                ((match.count.toDouble() / total.toDouble()) * 100.0).roundToInt()
            } else {
                0
            }
            WorldMapHighlight(
                regionId = code,
                label = match.name,
                count = match.count,
                sharePct = pct,
                isPrimary = code == "US" || code == "IN"
            )
        }
    }

    fun formatCompactCount(value: Long): String {
        val safe = value.coerceAtLeast(0L)
        return when {
            safe >= 1_000_000L -> String.format(Locale.US, "%.1fM", safe / 1_000_000.0).replace(".0M", "M")
            safe >= 10_000L -> String.format(Locale.US, "%.1fK", safe / 1_000.0).replace(".0K", "K")
            safe >= 1_000L -> NumberFormat.getIntegerInstance(Locale.US).format(safe)
            else -> safe.toString()
        }
    }

    fun formatCommaCount(value: Long): String =
        NumberFormat.getIntegerInstance(Locale.US).format(value.coerceAtLeast(0L))

    fun formatDurationCompact(seconds: Long): String {
        val safe = seconds.coerceAtLeast(0L)
        return when {
            safe >= 3600L -> String.format(Locale.US, "%.1fh", safe / 3600.0).replace(".0h", "h")
            safe >= 60L -> "${safe / 60L}m"
            else -> "${safe}s"
        }
    }

    private data class BucketWindow(
        val startMs: Long,
        val stepMs: Long,
        val labels: List<String>
    )

    private fun createBucketWindow(
        timestamps: List<Long>,
        timeRange: InsightTimeRange,
        nowMs: Long
    ): BucketWindow {
        val validTs = timestamps.filter { it > 0L }
        val spanMs = when (timeRange) {
            InsightTimeRange.DAYS_7 -> 7L * DAY_MS
            InsightTimeRange.DAYS_30 -> 30L * DAY_MS
            InsightTimeRange.ALL -> {
                val earliest = validTs.minOrNull()
                if (earliest != null && nowMs > earliest) {
                    max(30L * DAY_MS, nowMs - earliest)
                } else {
                    150L * DAY_MS
                }
            }
        }
        val startMs = nowMs - spanMs
        val stepMs = max(1L, spanMs / 5L)

        val labels = when (timeRange) {
            InsightTimeRange.DAYS_7 -> {
                val fmt = SimpleDateFormat("EEE", Locale.US)
                List(5) { idx ->
                    val ts = startMs + ((idx + 0.5) * stepMs).toLong()
                    if (idx == 4) "Today" else fmt.format(Calendar.getInstance().apply { timeInMillis = ts }.time)
                }
            }

            InsightTimeRange.DAYS_30 -> listOf("W1", "W2", "W3", "W4", "Now")

            InsightTimeRange.ALL -> {
                val fmt = SimpleDateFormat("MMM", Locale.US)
                List(5) { idx ->
                    val ts = startMs + ((idx + 0.5) * stepMs).toLong()
                    fmt.format(Calendar.getInstance().apply { timeInMillis = ts }.time)
                }
            }
        }

        return BucketWindow(startMs = startMs, stepMs = stepMs, labels = labels)
    }

    private fun bucketIndexForTimestamp(timestamp: Long, window: BucketWindow): Int {
        if (timestamp <= 0L) return 4
        if (timestamp <= window.startMs) return 0
        val idx = ((timestamp - window.startMs) / window.stepMs).toInt()
        return idx.coerceIn(0, 4)
    }

    private fun niceAxisMax(rawMax: Long): Long {
        if (rawMax <= 4L) return 4L
        val magnitude = 10.0.pow(kotlin.math.floor(log10(rawMax.toDouble())))
        val fraction = rawMax / magnitude
        val niceFraction = when {
            fraction <= 1.0 -> 1.0
            fraction <= 2.0 -> 2.0
            fraction <= 4.0 -> 4.0
            fraction <= 5.0 -> 5.0
            fraction <= 8.0 -> 8.0
            else -> 10.0
        }
        return max(4L, ceil(niceFraction * magnitude).toLong())
    }

    private fun buildAxisLabels(axisMax: Long, formatter: (Long) -> String): List<String> =
        listOf(1.0, 0.75, 0.5, 0.25, 0.0).map { ratio ->
            formatter((axisMax * ratio).roundToLong())
        }

    private fun allocateProportionalCounts(total: Long, weights: List<Double>): List<Long> {
        if (total <= 0L || weights.isEmpty()) return List(weights.size) { 0L }
        val sumWeights = weights.sum().takeIf { it > 0.0 } ?: 1.0
        val counts = weights.map { w -> ((total.toDouble() * (w / sumWeights))).toLong() }.toMutableList()
        var remainder = total - counts.sum()
        if (remainder > 0L) {
            val order = weights.indices.sortedByDescending { weights[it] }
            var i = 0
            while (remainder > 0L) {
                val targetIdx = order[i % order.size]
                counts[targetIdx] = counts[targetIdx] + 1L
                remainder--
                i++
            }
        } else if (remainder < 0L) {
            val largestIdx = counts.indices.maxByOrNull { counts[it] } ?: 0
            counts[largestIdx] = max(0L, counts[largestIdx] + remainder)
        }
        return counts
    }
}
