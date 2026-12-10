package com.chroma.studio.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.chroma.studio.chat.sound.SoundManager
import com.chroma.studio.data.CreatorInsightsCalculator
import com.chroma.studio.data.CreatorInsightsSummary
import com.chroma.studio.data.DiscoverRepository
import com.chroma.studio.data.FlashRepository
import com.chroma.studio.data.InsightPreferences
import com.chroma.studio.data.InsightSettingsStore
import com.chroma.studio.data.InsightSortMode
import com.chroma.studio.data.InsightTimeRange
import com.chroma.studio.model.DiscoverPost
import com.chroma.studio.model.FlashVideo
import com.chroma.studio.ui.components.AppleSwitch
import com.chroma.studio.ui.components.OneUiCollapsingHeaderLayout
import com.chroma.studio.ui.theme.LocalOscellionColors
import com.composables.icons.lucide.*
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

fun formatCompactMetric(value: Long): String {
    return when {
        value >= 1_000_000L -> String.format(Locale.US, "%.1fM", value / 1_000_000.0)
        value >= 1_000L -> String.format(Locale.US, "%.1fK", value / 1_000.0)
        else -> value.toString()
    }
}

private fun formatInsightHeroCount(value: Long): String {
    return if (value >= 1_000_000L) {
        formatCompactMetric(value)
    } else {
        NumberFormat.getIntegerInstance(Locale.US).format(value.coerceAtLeast(0L))
    }
}

private val StageshowEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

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
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Color(0xFF262933) else Color(0xFFE5E5EA))
                    .clickable(enabled = !isLoading) {
                        SoundManager.playReaction()
                        refreshNonce++
                    },
                contentAlignment = Alignment.Center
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
                        modifier = Modifier.size(16.dp)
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

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (errorMessage != null) {
                item(key = "error_banner") {
                    InsightErrorBanner(
                        message = errorMessage ?: "Unable to refresh metrics",
                        onRetry = { refreshNonce++ }
                    )
                }
            }

            item(key = "timeframe_segmented") {
                InsightSlidingSegmentedBar(
                    options = InsightTimeRange.entries,
                    selected = timeRange,
                    labelFor = { it.label },
                    onSelect = { selectedRange ->
                        SoundManager.playReaction()
                        timeRange = selectedRange
                    }
                )
            }

            item(key = "hero_total_views") {
                InsightHeroSummaryCard(
                    summary = summary,
                    prefs = prefs,
                    isDark = isDark
                )
            }

            item(key = "insight_settings_group") {
                InsightSettingsGroupCard(
                    prefs = prefs,
                    archivedCount = summary.archivedCount,
                    isDark = isDark,
                    onUpdatePrefs = { updated ->
                        prefs = updated
                        InsightSettingsStore.save(context, updated)
                    }
                )
            }

            item(key = "engagement_summary") {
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

            item(key = "sort_bar") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Top Content",
                        color = colors.textMain,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    InsightCompactSortPills(
                        selected = sortMode,
                        isDark = isDark,
                        onSelect = { mode ->
                            SoundManager.playReaction()
                            sortMode = mode
                        }
                    )
                }
            }

            item(key = "section_top_flashes") {
                Text(
                    text = "Flash Videos (${summary.topFlashes.size})",
                    color = colors.textMuted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 4.dp)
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
                    text = "Community Posts (${summary.topWorks.size})",
                    color = colors.textMuted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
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

private enum class HeroBadgeTone { LIVE, ARCHIVED, HIDDEN, PAUSED }

@Composable
private fun InsightHeroSummaryCard(
    summary: CreatorInsightsSummary,
    prefs: InsightPreferences,
    isDark: Boolean
) {
    val colors = LocalOscellionColors.current
    val heroGradient = Brush.linearGradient(
        if (isDark) {
            listOf(Color(0xFF16233A), Color(0xFF171C26))
        } else {
            listOf(Color(0xFFEAF3FF), Color(0xFFF7FAFF))
        }
    )
    val heroBorder = if (isDark) Color(0xFF253654) else Color(0xFFCFE0FC)

    val badgeMode = when {
        !prefs.trackViewsAndRetention -> HeroBadgeTone.PAUSED
        !prefs.showViewCountsInInsights -> HeroBadgeTone.HIDDEN
        prefs.includeArchivedInInsights -> HeroBadgeTone.ARCHIVED
        else -> HeroBadgeTone.LIVE
    }
    val archivedBadgeLabel = if (summary.archivedCount > 0) {
        "+${summary.archivedCount} archived"
    } else {
        "Archived included"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(heroGradient)
            .border(1.dp, heroBorder, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Total Content Views",
                color = colors.textMuted,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            AnimatedContent(
                targetState = badgeMode to archivedBadgeLabel,
                transitionSpec = {
                    (fadeIn(tween(220)) togetherWith fadeOut(tween(180)))
                },
                label = "hero_status_pill"
            ) { (mode, archLabel) ->
                val (bg, fg, dotText) = when (mode) {
                    HeroBadgeTone.PAUSED -> Triple(
                        if (isDark) Color(0xFF302210) else Color(0xFFFFF3E0),
                        if (isDark) Color(0xFFFF9F0A) else Color(0xFFC26700),
                        "Tracking paused"
                    )
                    HeroBadgeTone.HIDDEN -> Triple(
                        if (isDark) Color(0xFF302210) else Color(0xFFFFF3E0),
                        if (isDark) Color(0xFFFF9F0A) else Color(0xFFC26700),
                        "Counts hidden"
                    )
                    HeroBadgeTone.ARCHIVED -> Triple(
                        if (isDark) Color(0xFF132C1D) else Color(0xFFE6F8EC),
                        if (isDark) Color(0xFF30D158) else Color(0xFF15803D),
                        archLabel
                    )
                    HeroBadgeTone.LIVE -> Triple(
                        if (isDark) Color(0xFF172842) else Color(0xFFE7F0FF),
                        if (isDark) Color(0xFF3B96FF) else Color(0xFF0064FA),
                        "Live tracking"
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(bg)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(fg)
                    )
                    Text(
                        text = dotText,
                        color = fg,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        val heroValueKey = if (prefs.showViewCountsInInsights) {
            formatInsightHeroCount(summary.totalViews)
        } else {
            "Hidden"
        }
        AnimatedContent(
            targetState = heroValueKey,
            transitionSpec = {
                (slideInVertically(tween(340, easing = StageshowEase)) { it / 3 } + fadeIn(tween(260))) togetherWith
                    (slideOutVertically(tween(220)) { -it / 3 } + fadeOut(tween(180)))
            },
            label = "hero_count_roll"
        ) { displayValue ->
            Text(
                text = displayValue,
                style = TextStyle(
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.8).sp,
                    fontFeatureSettings = "tnum",
                    color = if (displayValue == "Hidden") colors.textMuted else colors.textMain
                )
            )
        }

        Row(
            modifier = Modifier.padding(top = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            InsightHeroSubStat(label = "Avg Watch", value = "${summary.avgWatchSec}s")
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(13.dp)
                    .background(if (isDark) Color(0xFF2C2F3A) else Color(0xFFD8DCE3))
            )
            InsightHeroSubStat(
                label = "Completion",
                value = "${summary.completionRatePct.roundToInt()}%"
            )
        }
    }
}

@Composable
private fun InsightHeroSubStat(label: String, value: String) {
    val colors = LocalOscellionColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            color = colors.textMuted,
            fontSize = 13.5.sp
        )
        Text(
            text = value,
            style = TextStyle(
                color = colors.textMain,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            )
        )
    }
}

@Composable
private fun InsightSettingsGroupCard(
    prefs: InsightPreferences,
    archivedCount: Int,
    isDark: Boolean,
    onUpdatePrefs: (InsightPreferences) -> Unit
) {
    val colors = LocalOscellionColors.current
    val cardBg = if (isDark) Color(0xFF1C1E26) else Color.White
    val borderColor = if (isDark) Color(0xFF282B36) else Color(0xFFE6EAF2)
    val dividerColor = if (isDark) Color(0xFF2C2F3A) else Color(0xFFEAECEF)
    val accentBlue = if (isDark) Color(0xFF0A84FF) else Color(0xFF0064FA)

    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(
            text = "Insight Settings",
            color = colors.textMuted,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 12.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(cardBg)
                .border(1.dp, borderColor, RoundedCornerShape(18.dp))
        ) {
            InsightSettingsToggleRow(
                icon = Lucide.Activity,
                tileBg = if (isDark) Color(0xFF172842) else Color(0xFFE7F0FF),
                tileFg = if (isDark) Color(0xFF3B96FF) else Color(0xFF0064FA),
                title = "Track Views & Watch Time",
                subtitle = if (prefs.trackViewsAndRetention) {
                    "Record dwell & completions"
                } else {
                    "View & retention recording paused"
                },
                checked = prefs.trackViewsAndRetention,
                activeTrackColor = accentBlue,
                onCheckedChange = { enabled ->
                    onUpdatePrefs(prefs.copy(trackViewsAndRetention = enabled))
                }
            )
            HorizontalDivider(
                color = dividerColor,
                thickness = 0.5.dp,
                modifier = Modifier.padding(start = 58.dp)
            )
            InsightSettingsToggleRow(
                icon = Lucide.Eye,
                tileBg = if (isDark) Color(0xFF132C1D) else Color(0xFFE6F8EC),
                tileFg = if (isDark) Color(0xFF30D158) else Color(0xFF15803D),
                title = "Show View Counts",
                subtitle = if (prefs.showViewCountsInInsights) {
                    "Visible in Insights & Flash menus"
                } else {
                    "Hidden across Insights & menus"
                },
                checked = prefs.showViewCountsInInsights,
                activeTrackColor = accentBlue,
                onCheckedChange = { visible ->
                    onUpdatePrefs(prefs.copy(showViewCountsInInsights = visible))
                }
            )
            HorizontalDivider(
                color = dividerColor,
                thickness = 0.5.dp,
                modifier = Modifier.padding(start = 58.dp)
            )
            InsightSettingsToggleRow(
                icon = Lucide.ArchiveRestore,
                tileBg = if (isDark) Color(0xFF302210) else Color(0xFFFFF3E0),
                tileFg = if (isDark) Color(0xFFFF9F0A) else Color(0xFFC26700),
                title = "Include Archived Content",
                subtitle = when {
                    !prefs.includeArchivedInInsights -> "Exclude archived Flashes & posts"
                    archivedCount > 0 -> "+$archivedCount archived items included"
                    else -> "Archived Flashes & posts included"
                },
                checked = prefs.includeArchivedInInsights,
                activeTrackColor = accentBlue,
                onCheckedChange = { includeArchived ->
                    onUpdatePrefs(prefs.copy(includeArchivedInInsights = includeArchived))
                }
            )
        }
    }
}

@Composable
private fun InsightSettingsToggleRow(
    icon: ImageVector,
    tileBg: Color,
    tileFg: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    activeTrackColor: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalOscellionColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                SoundManager.playReaction()
                onCheckedChange(!checked)
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(tileBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tileFg,
                modifier = Modifier.size(16.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                color = colors.textMain,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            AnimatedContent(
                targetState = subtitle,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                label = "setting_row_subtitle"
            ) { currentSub ->
                Text(
                    text = currentSub,
                    color = colors.textMuted,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        AppleSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            activeTrackColor = activeTrackColor
        )
    }
}

@Composable
private fun <T> InsightSlidingSegmentedBar(
    options: List<T>,
    selected: T,
    labelFor: (T) -> String,
    onSelect: (T) -> Unit
) {
    val colors = LocalOscellionColors.current
    val isDark = colors.isDark
    val trackBg = if (isDark) Color(0xFF1C1E26) else Color(0xFFE5E7EB)
    val thumbBg = if (isDark) Color(0xFF2B2F3C) else Color.White
    val selectedIndex = options.indexOf(selected).coerceAtLeast(0)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(trackBg)
            .padding(2.dp)
    ) {
        val segmentWidth = maxWidth / options.size.coerceAtLeast(1)
        val thumbOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = tween(durationMillis = 300, easing = StageshowEase),
            label = "segmented_thumb_offset"
        )

        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .width(segmentWidth)
                .height(32.dp)
                .then(
                    if (!isDark) {
                        Modifier.shadow(2.dp, RoundedCornerShape(8.dp), clip = false)
                    } else {
                        Modifier
                    }
                )
                .clip(RoundedCornerShape(8.dp))
                .background(thumbBg)
        )

        Row(modifier = Modifier.fillMaxWidth()) {
            options.forEach { option ->
                val isSelected = option == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelect(option) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = labelFor(option),
                        color = if (isSelected) colors.textMain else colors.textMuted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun InsightCompactSortPills(
    selected: InsightSortMode,
    isDark: Boolean,
    onSelect: (InsightSortMode) -> Unit
) {
    val colors = LocalOscellionColors.current
    val trackBg = if (isDark) Color(0xFF1C1E26) else Color(0xFFE5E7EB)
    val thumbBg = if (isDark) Color(0xFF2B2F3C) else Color.White

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(trackBg)
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        InsightSortMode.entries.forEach { mode ->
            val isSelected = mode == selected
            Text(
                text = mode.label,
                color = if (isSelected) colors.textMain else colors.textMuted,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (isSelected) thumbBg else Color.Transparent)
                    .clickable { onSelect(mode) }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
private fun InsightErrorBanner(message: String, onRetry: () -> Unit) {
    val colors = LocalOscellionColors.current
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
            text = message,
            color = colors.textMain,
            fontSize = 13.sp,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        )
        Text(
            text = "Retry",
            color = Color(0xFF0A84FF),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onRetry)
                .padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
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
    val cardBg = if (colors.isDark) Color(0xFF1C1E26) else Color.White
    val borderColor = if (colors.isDark) Color(0xFF282B36) else Color(0xFFE6EAF2)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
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
                    .size(52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.glassBg)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Lucide.ChartColumn,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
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
                    .background(if (colors.isDark) Color(0xFF262933) else Color(0xFFF2F4F8))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun InsightEmptyStateCard(text: String) {
    val colors = LocalOscellionColors.current
    val cardBg = if (colors.isDark) Color(0xFF1C1E26) else Color.White
    val borderColor = if (colors.isDark) Color(0xFF282B36) else Color(0xFFE6EAF2)
    Text(
        text = text,
        color = colors.textMuted,
        fontSize = 13.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .padding(16.dp)
    )
}

@Composable
private fun InsightKpiTile(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = LocalOscellionColors.current
    val cardBg = if (colors.isDark) Color(0xFF1C1E26) else Color.White
    val borderColor = if (colors.isDark) Color(0xFF282B36) else Color(0xFFE6EAF2)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(text = label, color = colors.textMuted, fontSize = 12.sp)
        Text(
            text = value,
            style = TextStyle(
                color = colors.textMain,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            )
        )
    }
}
