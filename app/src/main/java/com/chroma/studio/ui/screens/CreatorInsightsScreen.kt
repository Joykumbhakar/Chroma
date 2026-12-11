package com.chroma.studio.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chroma.studio.data.CreatorInsightsCalculator
import com.chroma.studio.data.CreatorInsightsChartCalculator
import com.chroma.studio.data.CreatorInsightsSummary
import com.chroma.studio.data.DiscoverRepository
import com.chroma.studio.data.FlashRepository
import com.chroma.studio.data.InsightPreferences
import com.chroma.studio.data.InsightSettingsStore
import com.chroma.studio.data.InsightSortMode
import com.chroma.studio.data.InsightTimeRange
import com.chroma.studio.data.InsightsTopTab
import com.chroma.studio.data.VeracityDimension
import com.chroma.studio.model.DiscoverPost
import com.chroma.studio.model.FlashVideo
import com.chroma.studio.ui.components.AppleGlassButton
import com.chroma.studio.ui.components.ApplePrimaryButton
import com.chroma.studio.ui.components.AppleSwitch
import com.chroma.studio.ui.components.OneUiCollapsingHeaderLayout
import com.chroma.studio.ui.theme.LocalOscellionColors
import com.google.firebase.auth.FirebaseAuth
import java.util.Locale
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

@Composable
fun CreatorInsightsScreen(
    onBack: () -> Unit,
    onOpenFlash: (String) -> Unit,
    onOpenPost: (String) -> Unit
) {
    val context = LocalContext.current
    val colors = LocalOscellionColors.current
    val currentUid = remember { FirebaseAuth.getInstance().currentUser?.uid.orEmpty() }

    var activeTab by remember { mutableStateOf(InsightsTopTab.INSIGHTS) }
    var selectedRange by remember { mutableStateOf(InsightTimeRange.DAYS_30) }
    var sortMode by remember { mutableStateOf(InsightSortMode.VIEWS) }
    var selectedDimension by remember { mutableStateOf(VeracityDimension.COUNTRY) }
    var prefs by remember { mutableStateOf(InsightSettingsStore.load(context)) }

    var flashes by remember { mutableStateOf<List<FlashVideo>>(emptyList()) }
    var works by remember { mutableStateOf<List<DiscoverPost>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var refreshTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(currentUid, refreshTrigger) {
        if (currentUid.isBlank()) {
            isLoading = false
            errorMessage = "Sign in to load your creator insights."
            return@LaunchedEffect
        }
        isLoading = true
        errorMessage = null
        try {
            val flashRepo = FlashRepository()
            val discoverRepo = DiscoverRepository.getInstance()
            coroutineScope {
                val flashesDeferred = async { flashRepo.getFlashesByUser(currentUid, includeArchived = true) }
                val worksDeferred = async { discoverRepo.getWorksByUser(currentUid, includeArchived = true) }
                flashes = flashesDeferred.await()
                works = worksDeferred.await()
            }
        } catch (t: Throwable) {
            if (t is kotlinx.coroutines.CancellationException) throw t
            errorMessage = t.message?.takeIf { it.isNotBlank() }
                ?: "Unable to load insights right now."
        } finally {
            isLoading = false
        }
    }

    val summary = remember(flashes, works, selectedRange, sortMode, prefs.includeArchivedInInsights) {
        CreatorInsightsCalculator.summarize(
            flashes = flashes,
            works = works,
            timeRange = selectedRange,
            sortMode = sortMode,
            includeArchived = prefs.includeArchivedInInsights
        )
    }

    val veracityData = remember(summary, selectedDimension, prefs.showViewCountsInInsights) {
        CreatorInsightsChartCalculator.buildVeracityDataset(
            summary = summary,
            dimension = selectedDimension,
            showViewCounts = prefs.showViewCountsInInsights
        )
    }

    val updatePrefs: (InsightPreferences) -> Unit = { updated ->
        prefs = updated
        InsightSettingsStore.save(context, updated)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "refreshSpin")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        OneUiCollapsingHeaderLayout(
            title = "Insights",
            subtitle = "Reach, views & audience intelligence",
            onBack = onBack,
            headerActions = {
                Surface(
                    shape = CircleShape,
                    color = if (colors.isDark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7),
                    modifier = Modifier.size(38.dp)
                ) {
                    IconButton(
                        onClick = { if (!isLoading) refreshTrigger++ },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = colors.appleBlue
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh insights",
                                tint = colors.textMain,
                                modifier = Modifier
                                    .size(20.dp)
                                    .rotate(if (isLoading) spinAngle else 0f)
                            )
                        }
                    }
                }
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                InsightSlidingSegmentedBar(
                    selectedRange = selectedRange,
                    onSelectRange = { selectedRange = it },
                    accentBlue = colors.appleBlue,
                    isDark = colors.isDark
                )

                if (errorMessage != null) {
                    InsightErrorBanner(
                        message = errorMessage ?: "Unable to load insights.",
                        onRetry = { refreshTrigger++ }
                    )
                }

                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = {
                        fadeIn(tween(200)) togetherWith fadeOut(tween(150))
                    },
                    label = "insightsTabSwitch"
                ) { tab ->
                    when (tab) {
                        InsightsTopTab.INSIGHTS -> {
                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                InsightHeroSummaryCard(
                                    summary = summary,
                                    prefs = prefs,
                                    accentBlue = colors.appleBlue,
                                    isDark = colors.isDark
                                )

                                TrafficVeracityCard(
                                    data = veracityData,
                                    showViewCounts = prefs.showViewCountsInInsights
                                )

                                DimensionSelectorCard(
                                    selectedDimension = selectedDimension,
                                    onSelectDimension = { selectedDimension = it }
                                )

                                InsightSettingsGroupCard(
                                    prefs = prefs,
                                    archivedCount = summary.archivedCount,
                                    accentBlue = colors.appleBlue,
                                    onUpdatePrefs = updatePrefs
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ApplePrimaryButton(
                                        text = "Performance Charts",
                                        onClick = { activeTab = InsightsTopTab.PERFORMANCE },
                                        modifier = Modifier.weight(1f),
                                        height = 44.dp,
                                        cornerRadius = 14.dp
                                    )
                                    AppleGlassButton(
                                        text = "Top Dashboard",
                                        onClick = { activeTab = InsightsTopTab.DASHBOARD },
                                        modifier = Modifier.weight(1f),
                                        height = 44.dp,
                                        cornerRadius = 14.dp
                                    )
                                }
                            }
                        }

                        InsightsTopTab.PERFORMANCE -> {
                            InsightsPerformanceTabContent(
                                summary = summary,
                                timeRange = selectedRange,
                                showViewCounts = prefs.showViewCountsInInsights,
                                trackRetention = prefs.trackViewsAndRetention,
                                onSelectTimeRange = { selectedRange = it }
                            )
                        }

                        InsightsTopTab.DASHBOARD -> {
                            InsightsDashboardTabContent(
                                summary = summary,
                                sortMode = sortMode,
                                showViewCounts = prefs.showViewCountsInInsights,
                                onSelectSortMode = { sortMode = it },
                                onOpenFlash = onOpenFlash,
                                onOpenPost = onOpenPost
                            )
                        }
                    }
                }

                // Bottom breathing room above floating pill bar
                Spacer(modifier = Modifier.height(88.dp))
            }
        }

        InsightsFloatingBottomBar(
            selectedTab = activeTab,
            onSelectTab = { activeTab = it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        )
    }
}

@Composable
private fun InsightSlidingSegmentedBar(
    selectedRange: InsightTimeRange,
    onSelectRange: (InsightTimeRange) -> Unit,
    accentBlue: Color,
    isDark: Boolean
) {
    val entries = InsightTimeRange.entries
    val selectedIndex = entries.indexOf(selectedRange).coerceAtLeast(0)
    val trackColor = if (isDark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)
    val borderColor = if (isDark) Color(0xFF2C2C2E) else Color(0xFFE5E7EB)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = trackColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp)
        ) {
            val segWidth = maxWidth / entries.size
            val offsetX by animateDpAsState(
                targetValue = segWidth * selectedIndex,
                animationSpec = spring(dampingRatio = 0.82f, stiffness = 420f),
                label = "segSlider"
            )

            Box(
                modifier = Modifier
                    .offset(x = offsetX)
                    .width(segWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(11.dp))
                    .background(accentBlue)
            )

            Row(modifier = Modifier.fillMaxSize()) {
                entries.forEach { range ->
                    val isSelected = range == selectedRange
                    val textColor by animateColorAsState(
                        targetValue = if (isSelected) Color.White else if (isDark) Color(0xFFD1D5DB) else Color(0xFF4B5563),
                        animationSpec = tween(180),
                        label = "segText"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(11.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelectRange(range) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = range.label,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = textColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightHeroSummaryCard(
    summary: CreatorInsightsSummary,
    prefs: InsightPreferences,
    accentBlue: Color,
    isDark: Boolean
) {
    val cardBg = if (isDark) Color(0xFF141822) else Color.White
    val borderColor = if (isDark) Color(0xFF283044) else Color(0xFFE5EAF2)
    val mutedColor = if (isDark) Color(0xFF9CA3AF) else Color(0xFF6B7280)
    val mainTextColor = if (isDark) Color.White else Color(0xFF111827)
    val dividerColor = if (isDark) Color(0xFF2A3142) else Color(0xFFE5E7EB)
    val badgeBg = if (isDark) Color(0xFF162742) else Color(0xFFEBF4FF)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = if (isDark) 0.dp else 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(accentBlue.copy(alpha = 0.2f), accentBlue.copy(alpha = 0.08f))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        InsightChartLineVectorIcon(
                            color = accentBlue,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Text(
                        text = "Total Content Views",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = mainTextColor
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeBg
                ) {
                    Text(
                        text = "${summary.filteredFlashes.size} Flashes • ${summary.filteredWorks.size} Posts",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accentBlue,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Prototype two-column split hero layout with vertical hairline divider
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1.1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (prefs.showViewCountsInInsights) {
                            CreatorInsightsChartCalculator.formatCommaCount(summary.totalViews)
                        } else {
                            "Hidden"
                        },
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = mainTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    val watchText = if (!prefs.trackViewsAndRetention) {
                        "Watch tracking paused"
                    } else {
                        "Avg watch ${summary.avgWatchSec}s • ${
                            String.format(Locale.US, "%.0f%%", summary.completionRatePct)
                        } done"
                    }
                    Text(
                        text = watchText,
                        fontSize = 12.sp,
                        color = mutedColor
                    )
                }

                Box(
                    modifier = Modifier
                        .padding(horizontal = 14.dp)
                        .width(1.dp)
                        .height(54.dp)
                        .background(dividerColor)
                )

                Column(
                    modifier = Modifier.weight(0.9f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "Total Likes",
                            fontSize = 11.5.sp,
                            color = mutedColor
                        )
                        Text(
                            text = CreatorInsightsChartCalculator.formatCommaCount(summary.totalLikes),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentBlue
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "Remixes & Shares",
                            fontSize = 11.5.sp,
                            color = mutedColor
                        )
                        Text(
                            text = CreatorInsightsChartCalculator.formatCommaCount(
                                summary.totalRemixes + summary.totalShares
                            ),
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = mainTextColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightSettingsGroupCard(
    prefs: InsightPreferences,
    archivedCount: Int,
    accentBlue: Color,
    onUpdatePrefs: (InsightPreferences) -> Unit
) {
    val colors = LocalOscellionColors.current
    val cardBg = colors.cardSurfaceElevated
    val borderColor = if (colors.isDark) Color(0xFF2D2E36) else Color(0xFFE6E9F0)
    val dividerColor = if (colors.isDark) Color(0xFF262A35) else Color(0xFFEFF2F7)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = if (colors.isDark) 0.dp else 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Insights Settings",
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textMain,
                modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 6.dp)
            )

            InsightSwitchRow(
                title = "Track Views & Retention",
                subtitle = "Record watch duration and completion metrics",
                checked = prefs.trackViewsAndRetention,
                accentBlue = accentBlue,
                onCheckedChange = { checked ->
                    onUpdatePrefs(prefs.copy(trackViewsAndRetention = checked))
                },
                iconContent = {
                    InsightChartLineVectorIcon(
                        color = accentBlue,
                        modifier = Modifier.size(18.dp)
                    )
                }
            )

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 18.dp),
                color = dividerColor
            )

            InsightSwitchRow(
                title = "Show View Counts in Insights",
                subtitle = "Display numerical reach across charts & cards",
                checked = prefs.showViewCountsInInsights,
                accentBlue = accentBlue,
                onCheckedChange = { checked ->
                    onUpdatePrefs(prefs.copy(showViewCountsInInsights = checked))
                },
                iconContent = {
                    InsightEyeVectorIcon(
                        color = accentBlue,
                        modifier = Modifier.size(18.dp)
                    )
                }
            )

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 18.dp),
                color = dividerColor
            )

            val archivedSub = if (archivedCount > 0) {
                "Include $archivedCount archived item${if (archivedCount == 1) "" else "s"} in totals"
            } else {
                "Include archived Flashes and Community Posts"
            }
            InsightSwitchRow(
                title = "Include Archived Items",
                subtitle = archivedSub,
                checked = prefs.includeArchivedInInsights,
                accentBlue = accentBlue,
                onCheckedChange = { checked ->
                    onUpdatePrefs(prefs.copy(includeArchivedInInsights = checked))
                },
                iconContent = {
                    InsightArchiveVectorIcon(
                        color = accentBlue,
                        modifier = Modifier.size(18.dp)
                    )
                }
            )
        }
    }
}

@Composable
private fun InsightSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accentBlue: Color,
    onCheckedChange: (Boolean) -> Unit,
    iconContent: @Composable () -> Unit
) {
    val colors = LocalOscellionColors.current
    val badgeBg = if (colors.isDark) Color(0xFF15253E) else Color(0xFFEAF3FF)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(badgeBg),
            contentAlignment = Alignment.Center
        ) {
            iconContent()
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.textMain
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = colors.textMuted
            )
        }

        AppleSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            activeTrackColor = accentBlue
        )
    }
}

@Composable
private fun InsightErrorBanner(
    message: String,
    onRetry: () -> Unit
) {
    val colors = LocalOscellionColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.error.copy(alpha = if (colors.isDark) 0.16f else 0.10f),
        border = BorderStroke(1.dp, colors.error.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            InsightAlertVectorIcon(
                color = colors.error,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = message,
                fontSize = 12.5.sp,
                color = colors.textMain,
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = colors.error,
                modifier = Modifier.clickable(onClick = onRetry)
            ) {
                Text(
                    text = "Retry",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}
