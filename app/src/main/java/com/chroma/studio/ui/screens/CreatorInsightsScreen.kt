package com.chroma.studio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.chroma.studio.data.CreatorInsightsCalculator
import com.chroma.studio.data.DiscoverRepository
import com.chroma.studio.data.FlashRepository
import com.chroma.studio.data.InsightSettingsStore
import com.chroma.studio.data.InsightSortMode
import com.chroma.studio.data.InsightTimeRange
import com.chroma.studio.model.DiscoverPost
import com.chroma.studio.model.FlashVideo
import com.chroma.studio.ui.components.AppleSettingDivider
import com.chroma.studio.ui.components.AppleSettingToggleRow
import com.chroma.studio.ui.components.AppleSettingsGroup
import com.chroma.studio.ui.components.OneUiCollapsingHeaderLayout
import com.chroma.studio.ui.theme.LocalOscellionColors
import com.composables.icons.lucide.*
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import java.util.Locale

fun formatCompactMetric(value: Long): String {
    return when {
        value >= 1_000_000L -> String.format(Locale.US, "%.1fM", value / 1_000_000.0)
        value >= 1_000L -> String.format(Locale.US, "%.1fK", value / 1_000.0)
        else -> value.toString()
    }
}

@Composable
fun CreatorInsightsScreen(
    onBack: () -> Unit,
    onOpenFlash: (String) -> Unit,
    onOpenPost: (String) -> Unit
) {
    val context = LocalContext.current
    val colors = LocalOscellionColors.current
    val isDark = colors.isDark
    val uid = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()

    var prefs by remember { mutableStateOf(InsightSettingsStore.load(context)) }
    var timeRange by remember { mutableStateOf(InsightTimeRange.ALL) }
    var sortMode by remember { mutableStateOf(InsightSortMode.VIEWS) }
    var flashes by remember { mutableStateOf<List<FlashVideo>>(emptyList()) }
    var works by remember { mutableStateOf<List<DiscoverPost>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var refreshNonce by remember { mutableStateOf(0) }

    LaunchedEffect(uid, prefs.includeArchivedInInsights, refreshNonce) {
        if (uid.isBlank()) {
            flashes = emptyList()
            works = emptyList()
            errorMessage = "Sign in to view your Creator Insights."
            isLoading = false
            return@LaunchedEffect
        }
        isLoading = true
        errorMessage = null
        try {
            val (fetchedFlashes, fetchedWorks) = coroutineScope {
                val flashesDeferred = async {
                    FlashRepository().getFlashesByUser(
                        userId = uid,
                        includeArchived = prefs.includeArchivedInInsights
                    )
                }
                val worksDeferred = async {
                    DiscoverRepository.getInstance().getWorksByUser(
                        creatorId = uid,
                        includeArchived = prefs.includeArchivedInInsights
                    )
                }
                flashesDeferred.await() to worksDeferred.await()
            }
            flashes = fetchedFlashes
            works = fetchedWorks
        } catch (t: Throwable) {
            errorMessage = t.message?.takeIf { it.isNotBlank() } ?: "Couldn't load insights right now."
        } finally {
            isLoading = false
        }
    }

    val summary = remember(flashes, works, timeRange, sortMode, prefs.includeArchivedInInsights) {
        CreatorInsightsCalculator.summarize(
            flashes = flashes,
            works = works,
            timeRange = timeRange,
            sortMode = sortMode,
            includeArchived = prefs.includeArchivedInInsights
        )
    }

    OneUiCollapsingHeaderLayout(
        title = "Creator Insights",
        subtitle = "Views, watch retention, and insight preferences",
        onBack = onBack,
        headerActions = { _ ->
            IconButton(
                onClick = { if (!isLoading) refreshNonce++ },
                modifier = Modifier.size(36.dp)
            ) {
                if (isLoading && (flashes.isNotEmpty() || works.isNotEmpty())) {
                    CircularProgressIndicator(
                        color = colors.primary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Icon(
                        imageVector = Lucide.RefreshCw,
                        contentDescription = "Refresh insights",
                        tint = colors.textMain,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    ) { _ ->
        if (isLoading && flashes.isEmpty() && works.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = colors.primary)
            }
            return@OneUiCollapsingHeaderLayout
        }

        val heroBorderColor = if (isDark) Color(0xFF0A84FF).copy(alpha = 0.28f) else Color(0xFF0A84FF).copy(alpha = 0.22f)
        val heroGradient = Brush.linearGradient(
            if (isDark) {
                listOf(Color(0xFF0A84FF).copy(alpha = 0.22f), Color(0xFF1C2333))
            } else {
                listOf(Color(0xFFEAF3FF), Color(0xFFF6F9FF))
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (errorMessage != null) {
                item(key = "error_banner") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFFFF3B30).copy(alpha = 0.12f))
                            .border(1.dp, Color(0xFFFF3B30).copy(alpha = 0.28f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = errorMessage ?: "Unable to refresh metrics",
                            color = colors.textMain,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f).padding(end = 12.dp)
                        )
                        Text(
                            text = "Retry",
                            color = Color(0xFF0A84FF),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { refreshNonce++ }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            item(key = "filters_bar") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InsightTimeRange.entries.forEach { range ->
                            InsightFilterChip(
                                label = range.label,
                                selected = timeRange == range,
                                onClick = { timeRange = range }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sort by",
                            color = colors.textMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(end = 2.dp)
                        )
                        InsightSortMode.entries.forEach { mode ->
                            InsightFilterChip(
                                label = mode.label,
                                selected = sortMode == mode,
                                onClick = { sortMode = mode }
                            )
                        }
                    }
                }
            }

            item(key = "hero_total_views") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(heroGradient)
                        .border(1.dp, heroBorderColor, RoundedCornerShape(22.dp))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Total Content Views (${timeRange.label})",
                            color = colors.textMuted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (!prefs.trackViewsAndRetention) {
                            Text(
                                text = "Tracking Paused",
                                color = Color(0xFFFF9F0A),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color(0xFFFF9F0A).copy(alpha = 0.14f))
                                    .padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = if (prefs.showViewCountsInInsights) {
                            formatCompactMetric(summary.totalViews)
                        } else {
                            "Hidden"
                        },
                        color = colors.textMain,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold
                    )
                    val breakdownText = if (prefs.showViewCountsInInsights) {
                        "Flash: ${formatCompactMetric(summary.flashViews)} · Community Works: ${formatCompactMetric(summary.workViews)} · ${summary.filteredFlashes.size} Flashes, ${summary.filteredWorks.size} Posts"
                    } else {
                        "View counts hidden by Insight Settings · ${summary.filteredFlashes.size} Flashes, ${summary.filteredWorks.size} Posts"
                    }
                    Text(
                        text = breakdownText,
                        color = colors.textMuted,
                        fontSize = 12.5.sp
                    )
                }
            }

            item(key = "kpi_grid") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        InsightKpiTile(
                            label = "Avg Watch",
                            value = "${summary.avgWatchSec}s",
                            modifier = Modifier.weight(1f)
                        )
                        InsightKpiTile(
                            label = "Completion",
                            value = String.format(Locale.US, "%.0f%%", summary.completionRatePct),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        InsightKpiTile(
                            label = "Total Likes",
                            value = formatCompactMetric(summary.totalLikes),
                            modifier = Modifier.weight(1f)
                        )
                        InsightKpiTile(
                            label = "Remixes & Shares",
                            value = "${formatCompactMetric(summary.totalRemixes)} / ${formatCompactMetric(summary.totalShares)}",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item(key = "insight_settings_group") {
                AppleSettingsGroup(
                    header = "Insight Settings",
                    footer = "Preferences apply immediately to view telemetry recording and Insight metric visibility on this device."
                ) {
                    AppleSettingToggleRow(
                        title = "Track Views & Watch Time",
                        subtitle = "Record your views, watch duration & completions across Flashes and posts",
                        icon = Lucide.Activity,
                        iconColor = Color(0xFF0A84FF),
                        checked = prefs.trackViewsAndRetention,
                        onCheckedChange = { enabled ->
                            val updated = prefs.copy(trackViewsAndRetention = enabled)
                            prefs = updated
                            InsightSettingsStore.save(context, updated)
                        }
                    )
                    AppleSettingDivider()
                    AppleSettingToggleRow(
                        title = "Show View Counts",
                        subtitle = "Display exact view metrics in Creator Insights and Flash menus",
                        icon = Lucide.Eye,
                        iconColor = Color(0xFF30D158),
                        checked = prefs.showViewCountsInInsights,
                        onCheckedChange = { visible ->
                            val updated = prefs.copy(showViewCountsInInsights = visible)
                            prefs = updated
                            InsightSettingsStore.save(context, updated)
                        }
                    )
                    AppleSettingDivider()
                    AppleSettingToggleRow(
                        title = "Include Archived Content",
                        subtitle = "Count archived Flashes and posts in analytics and top rankings",
                        icon = Lucide.ArchiveRestore,
                        iconColor = Color(0xFFFF9F0A),
                        checked = prefs.includeArchivedInInsights,
                        onCheckedChange = { includeArchived ->
                            val updated = prefs.copy(includeArchivedInInsights = includeArchived)
                            prefs = updated
                            InsightSettingsStore.save(context, updated)
                        }
                    )
                }
            }

            item(key = "section_top_flashes") {
                Text(
                    text = "Top Flash Videos (${summary.topFlashes.size})",
                    color = colors.textMain,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (summary.topFlashes.isEmpty()) {
                item(key = "empty_top_flashes") {
                    InsightEmptyStateCard(
                        text = if (timeRange == InsightTimeRange.ALL) {
                            "No Flash videos found yet. Share a Flash to unlock retention metrics."
                        } else {
                            "No Flash videos in the last ${timeRange.label.lowercase(Locale.US)}."
                        }
                    )
                }
            } else {
                items(
                    items = summary.topFlashes,
                    key = { fv -> "fv_${fv.id}" }
                ) { fv ->
                    val viewsText = if (prefs.showViewCountsInInsights) {
                        "${formatCompactMetric(fv.viewsCount)} views"
                    } else {
                        "Views hidden"
                    }
                    val archivedTag = if (fv.isArchived) " · Archived" else ""
                    InsightContentCard(
                        thumbnailUrl = fv.thumbnailUrl,
                        title = fv.caption.ifBlank { "Untitled Flash" },
                        subtitle = "$viewsText · ${formatCompactMetric(fv.likesCount.toLong())} likes · ${fv.remixCount} remixes$archivedTag",
                        trailingBadge = if (fv.duration > 0L) "${(fv.duration / 1000L).coerceAtLeast(1L)}s" else null,
                        onClick = { onOpenFlash(fv.id) }
                    )
                }
            }

            item(key = "section_top_works") {
                Text(
                    text = "Top Community Posts (${summary.topWorks.size})",
                    color = colors.textMain,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            if (summary.topWorks.isEmpty()) {
                item(key = "empty_top_works") {
                    InsightEmptyStateCard(
                        text = if (timeRange == InsightTimeRange.ALL) {
                            "No community posts found yet. Publish a post or design to track engagement."
                        } else {
                            "No community posts in the last ${timeRange.label.lowercase(Locale.US)}."
                        }
                    )
                }
            } else {
                items(
                    items = summary.topWorks,
                    key = { work -> "wk_${work.id}" }
                ) { work ->
                    val viewsText = if (prefs.showViewCountsInInsights) {
                        "${formatCompactMetric(work.viewsCount)} views"
                    } else {
                        "Views hidden"
                    }
                    val archivedTag = if (work.isArchived) " · Archived" else ""
                    InsightContentCard(
                        thumbnailUrl = work.thumbnailUrl ?: work.imageUrl.orEmpty(),
                        title = work.title.ifBlank { "Untitled Post" },
                        subtitle = "$viewsText · ${formatCompactMetric(work.likesCount.toLong())} likes · ${work.remixCount} remixes$archivedTag",
                        trailingBadge = work.postType.replaceFirstChar { it.uppercase(Locale.US) },
                        onClick = { onOpenPost(work.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun InsightFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalOscellionColors.current
    val bg = if (selected) colors.primary else colors.cardSurfaceElevated
    val fg = if (selected) Color.White else colors.textMain
    val borderColor = if (selected) colors.primary else colors.cardBorderSubtle

    Text(
        text = label,
        color = fg,
        fontSize = 12.5.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, borderColor, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp)
    )
}

@Composable
private fun InsightContentCard(
    thumbnailUrl: String,
    title: String,
    subtitle: String,
    trailingBadge: String?,
    onClick: () -> Unit
) {
    val colors = LocalOscellionColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.cardSurfaceElevated)
            .border(1.dp, colors.cardBorderSubtle, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (thumbnailUrl.isNotBlank()) {
            AsyncImage(
                model = thumbnailUrl,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.glassBg)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Lucide.ChartColumn,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                color = colors.textMain,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = colors.textMuted,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (!trailingBadge.isNullOrBlank()) {
            Text(
                text = trailingBadge,
                color = colors.textMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.glassBg)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun InsightEmptyStateCard(text: String) {
    val colors = LocalOscellionColors.current
    Text(
        text = text,
        color = colors.textMuted,
        fontSize = 13.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.cardSurfaceElevated)
            .border(1.dp, colors.cardBorderSubtle, RoundedCornerShape(16.dp))
            .padding(16.dp)
    )
}

@Composable
private fun InsightKpiTile(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = LocalOscellionColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(colors.cardSurfaceElevated)
            .border(1.dp, colors.cardBorderSubtle, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(text = label, color = colors.textMuted, fontSize = 12.sp)
        Text(
            text = value,
            color = colors.textMain,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
