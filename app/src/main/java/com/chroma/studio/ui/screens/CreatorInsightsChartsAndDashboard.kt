package com.chroma.studio.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.chroma.studio.data.ChannelBreakdownEntry
import com.chroma.studio.data.CountryBreakdownEntry
import com.chroma.studio.data.CountryFocusTab
import com.chroma.studio.data.CreatorInsightsChartCalculator
import com.chroma.studio.data.CreatorInsightsSummary
import com.chroma.studio.data.InsightChartBucket
import com.chroma.studio.data.InsightChartSeries
import com.chroma.studio.data.InsightSortMode
import com.chroma.studio.data.InsightTimeRange
import com.chroma.studio.data.InsightsTopTab
import com.chroma.studio.data.VeracityDimension
import com.chroma.studio.data.VeracityDimensionData
import com.chroma.studio.data.WorldMapHighlight
import com.chroma.studio.model.DiscoverPost
import com.chroma.studio.model.FlashVideo
import com.chroma.studio.ui.components.AppleGlassButton
import com.chroma.studio.ui.components.ApplePrimaryButton
import com.chroma.studio.ui.theme.LocalOscellionColors
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

@Immutable
internal data class InsightChartTheme(
    val primaryBlue: Color,
    val primaryBlueDeep: Color,
    val softBlueFill: Color,
    val softBlueHatch: Color,
    val barTrackBg: Color,
    val cardBg: Color,
    val cardBgSubtle: Color,
    val cardBorder: Color,
    val gridLine: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val organicStart: Color,
    val organicEnd: Color,
    val invalidOrange: Color,
    val referralGold: Color,
    val mapLand: Color,
    val mapHighlight: Color,
    val mapSecondary: Color,
    val mapOcean: Color,
    val tooltipBg: Color,
    val isDark: Boolean
)

@Composable
internal fun rememberInsightChartTheme(): InsightChartTheme {
    val colors = LocalOscellionColors.current
    val blue = colors.appleBlue
    return remember(colors.isDark, blue, colors.cardSurfaceElevated, colors.textMain, colors.textMuted) {
        if (colors.isDark) {
            InsightChartTheme(
                primaryBlue = blue,
                primaryBlueDeep = Color(0xFF005EC4),
                softBlueFill = Color(0xFF15253E),
                softBlueHatch = Color(0xFF3467B5),
                barTrackBg = Color(0xFF161A23),
                cardBg = colors.cardSurfaceElevated,
                cardBgSubtle = Color(0xFF1C1C22),
                cardBorder = Color(0xFF2D2E36),
                gridLine = Color(0xFF262A35),
                textPrimary = colors.textMain,
                textMuted = colors.textMuted,
                organicStart = Color(0xFF47A1FF),
                organicEnd = blue,
                invalidOrange = Color(0xFFEA7225),
                referralGold = Color(0xFFF3C64F),
                mapLand = Color(0xFF242B3A),
                mapHighlight = blue,
                mapSecondary = Color(0xFF2E548A),
                mapOcean = Color(0xFF0E131D),
                tooltipBg = Color(0xFF1E222E),
                isDark = true
            )
        } else {
            InsightChartTheme(
                primaryBlue = blue,
                primaryBlueDeep = Color(0xFF0051B3),
                softBlueFill = Color(0xFFEAF3FF),
                softBlueHatch = Color(0xFF8EC5FF),
                barTrackBg = Color(0xFFF3F6FC),
                cardBg = Color.White,
                cardBgSubtle = Color(0xFFF6F7FA),
                cardBorder = Color(0xFFE6E9F0),
                gridLine = Color(0xFFE6EBF3),
                textPrimary = colors.textMain,
                textMuted = colors.textMuted,
                organicStart = Color(0xFF409CFF),
                organicEnd = blue,
                invalidOrange = Color(0xFFCF6512),
                referralGold = Color(0xFFF1C144),
                mapLand = Color(0xFFE2E8F2),
                mapHighlight = blue,
                mapSecondary = Color(0xFFBAD8FF),
                mapOcean = Color(0xFFF5F8FD),
                tooltipBg = Color.White,
                isDark = false
            )
        }
    }
}

@Composable
internal fun InsightsFloatingBottomBar(
    selectedTab: InsightsTopTab,
    onSelectTab: (InsightsTopTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = rememberInsightChartTheme()
    Surface(
        modifier = modifier
            .shadow(
                elevation = if (theme.isDark) 18.dp else 14.dp,
                shape = CircleShape,
                ambientColor = theme.primaryBlue.copy(alpha = 0.22f),
                spotColor = Color.Black.copy(alpha = 0.22f)
            ),
        shape = CircleShape,
        color = if (theme.isDark) Color(0xFF14161D).copy(alpha = 0.96f) else Color.White.copy(alpha = 0.97f),
        border = BorderStroke(1.dp, theme.cardBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            InsightsTopTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val pillBg by animateColorAsState(
                    targetValue = if (isSelected) theme.primaryBlue else Color.Transparent,
                    animationSpec = tween(220),
                    label = "tabPillBg"
                )
                val pillText by animateColorAsState(
                    targetValue = if (isSelected) Color.White else theme.textMuted,
                    animationSpec = tween(220),
                    label = "tabPillText"
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(pillBg)
                        .clickable { onSelectTab(tab) }
                        .padding(horizontal = 16.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        color = pillText,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
internal fun TrafficVeracityCard(
    data: VeracityDimensionData,
    showViewCounts: Boolean,
    modifier: Modifier = Modifier
) {
    val theme = rememberInsightChartTheme()
    val animProgress = remember { Animatable(0f) }
    var selectedSegIdx by remember(data.dimension) { mutableStateOf<Int?>(null) }

    LaunchedEffect(data.dimension, data.totalCount) {
        animProgress.snapTo(0f)
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing)
        )
    }

    val segColors = remember(theme) {
        listOf(
            theme.organicEnd,
            theme.invalidOrange,
            theme.referralGold
        )
    }

    val totalDisplay = if (showViewCounts) {
        CreatorInsightsChartCalculator.formatCommaCount(data.totalCount)
    } else {
        "${CreatorInsightsChartCalculator.formatCommaCount(data.totalCount)} eng."
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = theme.cardBg,
        border = BorderStroke(1.dp, theme.cardBorder),
        shadowElevation = if (theme.isDark) 0.dp else 2.dp
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "Traffic veracity",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.textPrimary
                    )
                    Text(
                        text = "By ${data.dimension.label.lowercase()}",
                        fontSize = 12.sp,
                        color = theme.textMuted
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = theme.softBlueFill,
                    border = BorderStroke(1.dp, theme.primaryBlue.copy(alpha = 0.22f))
                ) {
                    Text(
                        text = data.deltaLabel,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = theme.primaryBlue,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 180-degree semi-circular multi-segment arc gauge with tap selection
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .pointerInput(data.segments) {
                            detectTapGestures { tapOffset ->
                                val w = size.width.toFloat()
                                val h = size.height.toFloat()
                                val strokePx = 24.dp.toPx()
                                val radius = minOf(w / 2f - strokePx, h - strokePx * 0.7f).coerceAtLeast(40f)
                                val cx = w / 2f
                                val cy = h - 10.dp.toPx()

                                val dx = tapOffset.x - cx
                                val dy = tapOffset.y - cy
                                val dist = hypot(dx, dy)
                                if (dist in (radius - strokePx)..(radius + strokePx) && dy <= 16f) {
                                    var deg = (atan2(dy, dx) * 180.0 / PI).toFloat()
                                    if (deg < 0f) deg += 360f
                                    // Semi-circle spans 180° -> 360°
                                    val sweepFromLeft = (deg - 180f).coerceIn(0f, 180f)
                                    val totalPct = data.segments.sumOf { it.valuePct }.coerceAtLeast(0.01)
                                    var accum = 0f
                                    var matched: Int? = null
                                    data.segments.forEachIndexed { idx, seg ->
                                        val segSpan = ((seg.valuePct / totalPct) * 180.0).toFloat()
                                        if (sweepFromLeft >= accum && sweepFromLeft <= accum + segSpan) {
                                            matched = idx
                                        }
                                        accum += segSpan
                                    }
                                    selectedSegIdx = if (selectedSegIdx == matched) null else matched
                                } else {
                                    selectedSegIdx = null
                                }
                            }
                        }
                ) {
                    val strokePx = 22.dp.toPx()
                    val selectedExtra = 5.dp.toPx()
                    val radius = minOf(size.width / 2f - strokePx, size.height - strokePx * 0.65f).coerceAtLeast(40f)
                    val cx = size.width / 2f
                    val cy = size.height - 10.dp.toPx()
                    val topLeft = Offset(cx - radius, cy - radius)
                    val arcSize = Size(radius * 2f, radius * 2f)

                    // Background track arc
                    drawArc(
                        color = theme.barTrackBg,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )

                    val totalPct = data.segments.sumOf { it.valuePct }
                    if (totalPct > 0.0 && data.totalCount > 0L) {
                        val gapAngle = 4f
                        val nonZeroCount = data.segments.count { it.valuePct > 0.0 }
                        val usableSweep = (180f - gapAngle * max(0, nonZeroCount - 1)).coerceAtLeast(120f)
                        var currentAngle = 180f

                        data.segments.forEachIndexed { idx, seg ->
                            if (seg.valuePct > 0.0) {
                                val targetSweep = ((seg.valuePct / totalPct) * usableSweep).toFloat()
                                val animatedSweep = (targetSweep * animProgress.value).coerceAtLeast(1f)
                                val isSel = selectedSegIdx == idx
                                val color = segColors.getOrElse(idx) { theme.primaryBlue }
                                val segBrush = if (idx == 0) {
                                    Brush.horizontalGradient(listOf(theme.organicStart, theme.organicEnd))
                                } else {
                                    Brush.linearGradient(listOf(color, color))
                                }

                                drawArc(
                                    brush = segBrush,
                                    startAngle = currentAngle,
                                    sweepAngle = animatedSweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(
                                        width = if (isSel) strokePx + selectedExtra else strokePx,
                                        cap = StrokeCap.Butt
                                    )
                                )
                                currentAngle += targetSweep + gapAngle
                            }
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(bottom = 14.dp)
                ) {
                    val activeSeg = selectedSegIdx?.let { data.segments.getOrNull(it) }
                    Text(
                        text = activeSeg?.label ?: "Total Reach",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = theme.textMuted
                    )
                    Text(
                        text = if (activeSeg != null) {
                            "${activeSeg.valuePct}%"
                        } else {
                            totalDisplay
                        },
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.textPrimary
                    )
                    if (activeSeg != null) {
                        Text(
                            text = "${CreatorInsightsChartCalculator.formatCommaCount(activeSeg.count)} (${activeSeg.deltaLabel})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = theme.primaryBlue
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                data.segments.forEachIndexed { idx, seg ->
                    val isSelected = selectedSegIdx == idx
                    val dotColor = segColors.getOrElse(idx) { theme.primaryBlue }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) theme.softBlueFill else Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedSegIdx = if (isSelected) null else idx
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                                Text(
                                    text = seg.label,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = theme.textPrimary
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "${seg.valuePct}%",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = theme.textPrimary
                                )
                                Text(
                                    text = CreatorInsightsChartCalculator.formatCompactCount(seg.count),
                                    fontSize = 12.sp,
                                    color = theme.textMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DimensionSelectorCard(
    selectedDimension: VeracityDimension,
    onSelectDimension: (VeracityDimension) -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = rememberInsightChartTheme()
    var expanded by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = theme.cardBg,
        border = BorderStroke(1.dp, theme.cardBorder),
        shadowElevation = if (theme.isDark) 0.dp else 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Select Dimension",
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = theme.textPrimary
                )
                Text(
                    text = "Slice traffic quality & distribution",
                    fontSize = 12.sp,
                    color = theme.textMuted
                )
            }

            Box {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = theme.softBlueFill,
                    border = BorderStroke(1.dp, theme.primaryBlue.copy(alpha = 0.25f)),
                    modifier = Modifier.clickable { expanded = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = selectedDimension.label,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = theme.primaryBlue
                        )
                        ChevronDownVectorIcon(color = theme.primaryBlue, modifier = Modifier.size(14.dp))
                    }
                }

                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    modifier = Modifier.background(theme.cardBg)
                ) {
                    VeracityDimension.entries.forEach { dim ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = dim.label,
                                    color = if (dim == selectedDimension) theme.primaryBlue else theme.textPrimary,
                                    fontWeight = if (dim == selectedDimension) FontWeight.SemiBold else FontWeight.Normal,
                                    fontSize = 13.5.sp
                                )
                            },
                            onClick = {
                                onSelectDimension(dim)
                                expanded = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun StripedStackedBarChart(
    series: InsightChartSeries,
    chartHeight: Dp = 200.dp,
    modifier: Modifier = Modifier
) {
    val theme = rememberInsightChartTheme()
    val density = LocalDensity.current
    var activeIndex by remember(series) {
        val peakIdx = series.buckets.indexOfFirst { it.hasHighlightDot }.takeIf { it >= 0 }
        mutableStateOf(peakIdx)
    }

    val animProgress = remember { Animatable(0f) }
    LaunchedEffect(series) {
        animProgress.snapTo(0f)
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing)
        )
    }

    Column(modifier = modifier.fillMaxWidth()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight + 28.dp)
        ) {
            val leftAxisWidth = 42.dp
            val rightAxisWidth = 42.dp
            val plotWidth = (maxWidth - leftAxisWidth - rightAxisWidth).coerceAtLeast(100.dp)
            val plotHeightPx = with(density) { chartHeight.toPx() }
            val plotWidthPx = with(density) { plotWidth.toPx() }

            // Dual Y-Axis labels + horizontal dashed/solid gridlines
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(chartHeight),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                for (rowIdx in 0 until 5) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = series.leftAxisLabels.getOrElse(rowIdx) { "0" },
                            fontSize = 10.5.sp,
                            color = theme.textMuted,
                            modifier = Modifier.width(leftAxisWidth),
                            maxLines = 1
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(1.dp)
                                .background(theme.gridLine)
                        )
                        Text(
                            text = series.rightAxisLabels.getOrElse(rowIdx) { "0" },
                            fontSize = 10.5.sp,
                            color = theme.textMuted,
                            modifier = Modifier
                                .width(rightAxisWidth)
                                .padding(start = 6.dp),
                            maxLines = 1
                        )
                    }
                }
            }

            // Bars Canvas overlay inside plot area
            Canvas(
                modifier = Modifier
                    .offset(x = leftAxisWidth)
                    .width(plotWidth)
                    .height(chartHeight)
                    .pointerInput(series.buckets) {
                        detectTapGestures { offset ->
                            val count = series.buckets.size.coerceAtLeast(1)
                            val slotW = size.width.toFloat() / count.toFloat()
                            val tappedIdx = (offset.x / slotW).toInt().coerceIn(0, count - 1)
                            activeIndex = if (activeIndex == tappedIdx) null else tappedIdx
                        }
                    }
            ) {
                val buckets = series.buckets
                if (buckets.isEmpty()) return@Canvas

                val count = buckets.size
                val slotWidth = size.width / count.toFloat()
                val barWidth = (slotWidth * 0.56f).coerceIn(18.dp.toPx(), 44.dp.toPx())
                val cornerPx = 8.dp.toPx()
                val topInset = 6.dp.toPx()
                val bottomY = size.height - 4.dp.toPx()
                val usableHeight = (bottomY - topInset).coerceAtLeast(12f)
                val stripeGapPx = 6.dp.toPx()

                buckets.forEachIndexed { idx, bucket ->
                    val centerX = slotWidth * idx + slotWidth / 2f
                    val barLeft = centerX - barWidth / 2f
                    val barRight = barLeft + barWidth

                    // Full subtle track pillar behind each bar
                    drawRoundRect(
                        color = theme.barTrackBg,
                        topLeft = Offset(barLeft, topInset),
                        size = Size(barWidth, usableHeight),
                        cornerRadius = CornerRadius(cornerPx, cornerPx)
                    )

                    val totalHeight = (usableHeight * bucket.totalFraction * animProgress.value)
                        .coerceAtLeast(if (bucket.totalFraction > 0f) 6.dp.toPx() else 0f)
                    val baseHeight = (usableHeight * bucket.baseFraction * animProgress.value)
                        .coerceAtMost(totalHeight)

                    if (totalHeight > 0f) {
                        val totalTopY = bottomY - totalHeight
                        val outerRectPath = Path().apply {
                            addRoundRect(
                                androidx.compose.ui.geometry.RoundRect(
                                    left = barLeft,
                                    top = totalTopY,
                                    right = barRight,
                                    bottom = bottomY,
                                    cornerRadius = CornerRadius(cornerPx, cornerPx)
                                )
                            )
                        }

                        // Soft blue fill + diagonal 45-degree hatch strokes for total bar
                        drawPath(path = outerRectPath, color = theme.softBlueFill)
                        clipPath(outerRectPath) {
                            var startX = barLeft - totalHeight
                            val endX = barRight + totalHeight
                            while (startX < endX) {
                                drawLine(
                                    color = theme.softBlueHatch,
                                    start = Offset(startX, bottomY),
                                    end = Offset(startX + totalHeight, totalTopY),
                                    strokeWidth = 2.dp.toPx()
                                )
                                startX += stripeGapPx
                            }
                        }

                        // Solid primary-blue rounded base bar
                        if (baseHeight > 2f) {
                            val baseTopY = bottomY - baseHeight
                            drawRoundRect(
                                color = theme.primaryBlue,
                                topLeft = Offset(barLeft, baseTopY),
                                size = Size(barWidth, baseHeight),
                                cornerRadius = CornerRadius(cornerPx, cornerPx)
                            )
                        }

                        // Highlight / active dot near peak top
                        if (bucket.hasHighlightDot || activeIndex == idx) {
                            drawCircle(
                                color = Color.White,
                                radius = 5.dp.toPx(),
                                center = Offset(centerX, totalTopY)
                            )
                            drawCircle(
                                color = theme.primaryBlue,
                                radius = 3.2.dp.toPx(),
                                center = Offset(centerX, totalTopY)
                            )
                        }
                    }
                }
            }

            // Floating tooltip above active bucket
            val tooltipIdx = activeIndex
            val activeBucket: InsightChartBucket? = tooltipIdx?.let { series.buckets.getOrNull(it) }
            if (activeBucket != null && tooltipIdx != null && !series.isEmpty) {
                val count = series.buckets.size.coerceAtLeast(1)
                val slotPx = plotWidthPx / count.toFloat()
                val barCenterPx = with(density) { leftAxisWidth.toPx() } + slotPx * tooltipIdx + slotPx / 2f
                val tooltipWidthPx = with(density) { 126.dp.toPx() }
                val totalMaxPx = with(density) { maxWidth.toPx() }
                val rawX = (barCenterPx - tooltipWidthPx / 2f)
                    .coerceIn(4f, (totalMaxPx - tooltipWidthPx - 4f).coerceAtLeast(4f))
                    .roundToInt()
                val topFracY = (1f - activeBucket.totalFraction).coerceIn(0.05f, 0.72f)
                val rawY = ((plotHeightPx * topFracY) - with(density) { 46.dp.toPx() })
                    .coerceIn(0f, (plotHeightPx - with(density) { 54.dp.toPx() }).coerceAtLeast(0f))
                    .roundToInt()

                Surface(
                    modifier = Modifier
                        .offset { IntOffset(rawX, rawY) }
                        .width(126.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = theme.tooltipBg,
                    border = BorderStroke(1.dp, theme.primaryBlue.copy(alpha = 0.28f)),
                    shadowElevation = 6.dp
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = "${activeBucket.label}: ${activeBucket.tooltipTitle}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = theme.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = activeBucket.tooltipSub,
                            fontSize = 10.sp,
                            color = theme.primaryBlue,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Bottom X-Axis Labels aligned with bucket slots
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = leftAxisWidth)
                    .width(plotWidth),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                series.buckets.forEachIndexed { idx, bucket ->
                    val isSel = activeIndex == idx
                    Text(
                        text = bucket.label,
                        fontSize = 11.sp,
                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSel) theme.primaryBlue else theme.textMuted
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Centered dual legend matching prototype
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(theme.primaryBlue)
                )
                Text(
                    text = series.primaryLegendLabel,
                    fontSize = 12.sp,
                    color = theme.textMuted,
                    fontWeight = FontWeight.Medium
                )
            }
            Spacer(modifier = Modifier.width(18.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(theme.softBlueFill)
                        .border(1.dp, theme.softBlueHatch, RoundedCornerShape(3.dp))
                )
                Text(
                    text = series.secondaryLegendLabel,
                    fontSize = 12.sp,
                    color = theme.textMuted,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
internal fun InsightsPerformanceTabContent(
    summary: CreatorInsightsSummary,
    timeRange: InsightTimeRange,
    showViewCounts: Boolean,
    trackRetention: Boolean,
    onSelectTimeRange: (InsightTimeRange) -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = rememberInsightChartTheme()
    val flashSeries = remember(summary.filteredFlashes, timeRange, showViewCounts, trackRetention) {
        CreatorInsightsChartCalculator.buildFlashPerformanceSeries(
            flashes = summary.filteredFlashes,
            timeRange = timeRange,
            showViewCounts = showViewCounts,
            trackRetention = trackRetention
        )
    }
    val postSeries = remember(summary.filteredWorks, timeRange) {
        CreatorInsightsChartCalculator.buildPostPerformanceSeries(
            works = summary.filteredWorks,
            timeRange = timeRange
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Section 1: Flash Videos Stacked Chart Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = theme.cardBg,
            border = BorderStroke(1.dp, theme.cardBorder),
            shadowElevation = if (theme.isDark) 0.dp else 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(theme.softBlueFill),
                            contentAlignment = Alignment.Center
                        ) {
                            InsightBoltVectorIcon(
                                color = theme.primaryBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Flash Videos",
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = theme.textPrimary
                            )
                            Text(
                                text = if (showViewCounts) {
                                    "${CreatorInsightsChartCalculator.formatCommaCount(summary.flashViews)} views across ${summary.filteredFlashes.size} flashes"
                                } else {
                                    "View counts hidden in Insights"
                                },
                                fontSize = 11.5.sp,
                                color = theme.textMuted
                            )
                        }
                    }

                    InsightCompactPeriodSelector(
                        selected = timeRange,
                        onSelect = onSelectTimeRange
                    )
                }

                StripedStackedBarChart(series = flashSeries, chartHeight = 196.dp)

                if (flashSeries.isEmpty) {
                    Text(
                        text = "No Flash watch activity recorded in ${timeRange.label.lowercase()} yet.",
                        fontSize = 12.sp,
                        color = theme.textMuted
                    )
                }
            }
        }

        // Section 2: Community Posts Stacked Chart Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = theme.cardBg,
            border = BorderStroke(1.dp, theme.cardBorder),
            shadowElevation = if (theme.isDark) 0.dp else 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(theme.softBlueFill),
                            contentAlignment = Alignment.Center
                        ) {
                            InsightImageFrameVectorIcon(
                                color = theme.primaryBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Community Posts",
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = theme.textPrimary
                            )
                            Text(
                                text = "${CreatorInsightsChartCalculator.formatCommaCount(postSeries.totalPrimaryCount)} likes • ${CreatorInsightsChartCalculator.formatCommaCount(postSeries.totalSecondaryCount)} remixes & shares",
                                fontSize = 11.5.sp,
                                color = theme.textMuted
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = theme.softBlueFill
                    ) {
                        Text(
                            text = "${summary.filteredWorks.size} posts",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = theme.primaryBlue,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                StripedStackedBarChart(series = postSeries, chartHeight = 196.dp)

                if (postSeries.isEmpty) {
                    Text(
                        text = "No Community Post interactions recorded in ${timeRange.label.lowercase()} yet.",
                        fontSize = 12.sp,
                        color = theme.textMuted
                    )
                }
            }
        }
    }
}

@Composable
internal fun InsightsDashboardTabContent(
    summary: CreatorInsightsSummary,
    sortMode: InsightSortMode,
    showViewCounts: Boolean,
    onSelectSortMode: (InsightSortMode) -> Unit,
    onOpenFlash: (String) -> Unit,
    onOpenPost: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = rememberInsightChartTheme()
    var contentFilter by remember { mutableStateOf("All") } // All, Flashes, Posts
    var selectedItemKey by remember { mutableStateOf<String?>(null) }
    var countryTab by remember { mutableStateOf(CountryFocusTab.ORGANIC) }
    var channelQuery by remember { mutableStateOf("") }
    var channelPage by remember { mutableIntStateOf(0) }
    var mapSubTab by remember { mutableStateOf("Map") } // Map, Highlights

    val countries = remember(summary, countryTab, showViewCounts) {
        CreatorInsightsChartCalculator.buildCountryBreakdown(summary, countryTab, showViewCounts)
    }
    val channels = remember(summary, showViewCounts) {
        CreatorInsightsChartCalculator.buildChannelBreakdown(summary, showViewCounts)
    }
    val filteredChannels = remember(channels, channelQuery) {
        if (channelQuery.isBlank()) channels
        else channels.filter {
            it.name.contains(channelQuery, ignoreCase = true) ||
                it.subtitle.contains(channelQuery, ignoreCase = true)
        }
    }
    val pageSize = 5
    val pageCount = max(1, (filteredChannels.size + pageSize - 1) / pageSize)
    val safePage = channelPage.coerceIn(0, pageCount - 1)
    val pagedChannels = filteredChannels.drop(safePage * pageSize).take(pageSize)
    val mapHighlights = remember(summary, showViewCounts) {
        CreatorInsightsChartCalculator.buildWorldMapHighlights(summary, showViewCounts)
    }

    // Unified sortable item feed from real Flashes & Works
    val combinedItems = remember(summary, contentFilter, sortMode) {
        buildList {
            if (contentFilter == "All" || contentFilter == "Flashes") {
                summary.topFlashes.forEach { add(DashboardContentItem.Flash(it)) }
            }
            if (contentFilter == "All" || contentFilter == "Posts") {
                summary.topWorks.forEach { add(DashboardContentItem.Post(it)) }
            }
        }.sortedByDescending { item ->
            when (sortMode) {
                InsightSortMode.VIEWS -> item.views
                InsightSortMode.LIKES -> item.likes
                InsightSortMode.REMIXES -> item.remixes
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Card 1: Top Content
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = theme.cardBg,
            border = BorderStroke(1.dp, theme.cardBorder),
            shadowElevation = if (theme.isDark) 0.dp else 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(theme.softBlueFill),
                            contentAlignment = Alignment.Center
                        ) {
                            InsightSparkleVectorIcon(
                                color = theme.primaryBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = "Top Content",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = theme.textPrimary
                        )
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        InsightSortMode.entries.forEach { mode ->
                            val active = mode == sortMode
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (active) theme.primaryBlue else theme.softBlueFill,
                                modifier = Modifier.clickable { onSelectSortMode(mode) }
                            ) {
                                Text(
                                    text = mode.label,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (active) Color.White else theme.primaryBlue,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                // Sub-filter pills: All / Flashes / Posts
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("All", "Flashes", "Posts").forEach { filter ->
                        val active = contentFilter == filter
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) theme.softBlueFill else theme.cardBgSubtle,
                            border = BorderStroke(
                                1.dp,
                                if (active) theme.primaryBlue.copy(alpha = 0.4f) else theme.cardBorder
                            ),
                            modifier = Modifier.clickable { contentFilter = filter }
                        ) {
                            Text(
                                text = filter,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (active) theme.primaryBlue else theme.textMuted,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                if (combinedItems.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = theme.cardBgSubtle,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "No matching content",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = theme.textPrimary
                            )
                            Text(
                                text = "Publish a Flash or Post, or enable Archived items in Insights settings.",
                                fontSize = 12.sp,
                                color = theme.textMuted
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        combinedItems.take(6).forEachIndexed { index, item ->
                            val isSelected = selectedItemKey == item.key
                            DashboardContentRowCard(
                                rank = index + 1,
                                item = item,
                                showViewCounts = showViewCounts,
                                selected = isSelected,
                                onToggleSelect = {
                                    selectedItemKey = if (isSelected) null else item.key
                                },
                                onOpen = {
                                    when (item) {
                                        is DashboardContentItem.Flash -> onOpenFlash(item.flash.id)
                                        is DashboardContentItem.Post -> onOpenPost(item.post.id)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        // Card 2: Top Countries
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = theme.cardBg,
            border = BorderStroke(1.dp, theme.cardBorder),
            shadowElevation = if (theme.isDark) 0.dp else 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(theme.softBlueFill),
                        contentAlignment = Alignment.Center
                    ) {
                        InsightGlobeVectorIcon(
                            color = theme.primaryBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Top Countries",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = theme.textPrimary
                        )
                        Text(
                            text = "Estimated regional reach share",
                            fontSize = 11.5.sp,
                            color = theme.textMuted
                        )
                    }
                }

                // Underline tabs (Organic | Invalid | Remix)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    CountryFocusTab.entries.forEach { tab ->
                        val active = tab == countryTab
                        Column(
                            modifier = Modifier.clickable { countryTab = tab },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = tab.label,
                                fontSize = 13.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) theme.primaryBlue else theme.textMuted
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .width(42.dp)
                                    .height(2.5.dp)
                                    .clip(CircleShape)
                                    .background(if (active) theme.primaryBlue else Color.Transparent)
                            )
                        }
                    }
                }

                val barColor = when (countryTab) {
                    CountryFocusTab.ORGANIC -> theme.primaryBlue
                    CountryFocusTab.INVALID -> theme.invalidOrange
                    CountryFocusTab.REMIX -> theme.referralGold
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    countries.forEach { entry ->
                        CountryProgressRow(
                            entry = entry,
                            barColor = barColor
                        )
                    }
                }
            }
        }

        // Card 3: Top Channels
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = theme.cardBg,
            border = BorderStroke(1.dp, theme.cardBorder),
            shadowElevation = if (theme.isDark) 0.dp else 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(theme.softBlueFill),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                tint = theme.primaryBlue,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Text(
                            text = "Top Channels",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = theme.textPrimary
                        )
                    }

                    Text(
                        text = "${safePage + 1} / $pageCount",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = theme.textMuted
                    )
                }

                // Channel Search Box
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = theme.cardBgSubtle,
                    border = BorderStroke(1.dp, theme.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SearchVectorIcon(color = theme.textMuted, modifier = Modifier.size(16.dp))
                        BasicTextField(
                            value = channelQuery,
                            onValueChange = {
                                channelQuery = it
                                channelPage = 0
                            },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = theme.textPrimary,
                                fontSize = 13.sp
                            ),
                            modifier = Modifier.weight(1f),
                            decorationBox = { inner ->
                                if (channelQuery.isEmpty()) {
                                    Text(
                                        text = "Filter channels...",
                                        color = theme.textMuted,
                                        fontSize = 13.sp
                                    )
                                }
                                inner()
                            }
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    pagedChannels.forEach { ch ->
                        ChannelProgressRow(channel = ch)
                    }
                }

                if (pageCount > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = theme.softBlueFill,
                            modifier = Modifier
                                .size(30.dp)
                                .clickable(enabled = safePage > 0) { channelPage = (safePage - 1).coerceAtLeast(0) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                InsightChevronHorizontalIcon(
                                    left = true,
                                    color = if (safePage > 0) theme.primaryBlue else theme.textMuted.copy(alpha = 0.4f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = theme.softBlueFill,
                            modifier = Modifier
                                .size(30.dp)
                                .clickable(enabled = safePage < pageCount - 1) {
                                    channelPage = (safePage + 1).coerceAtMost(pageCount - 1)
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                InsightChevronHorizontalIcon(
                                    left = false,
                                    color = if (safePage < pageCount - 1) theme.primaryBlue else theme.textMuted.copy(alpha = 0.4f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Card 4: Interactive World Map Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = theme.cardBg,
            border = BorderStroke(1.dp, theme.cardBorder),
            shadowElevation = if (theme.isDark) 0.dp else 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(theme.softBlueFill),
                            contentAlignment = Alignment.Center
                        ) {
                            InsightGlobeVectorIcon(
                                color = theme.primaryBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = "Global Audience Map",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = theme.textPrimary
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Map", "Highlights").forEach { tab ->
                            val active = mapSubTab == tab
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (active) theme.primaryBlue else theme.softBlueFill,
                                modifier = Modifier.clickable { mapSubTab = tab }
                            ) {
                                Text(
                                    text = tab,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (active) Color.White else theme.primaryBlue,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                if (mapSubTab == "Map") {
                    InteractiveWorldMapCanvas(highlights = mapHighlights)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        mapHighlights.forEach { hl ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = theme.cardBgSubtle,
                                border = BorderStroke(1.dp, theme.cardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        RoundedCountryFlag(code = hl.regionId)
                                        Text(
                                            text = hl.label,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = theme.textPrimary
                                        )
                                    }
                                    Text(
                                        text = "${CreatorInsightsChartCalculator.formatCommaCount(hl.count)} (${hl.sharePct}%)",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = theme.primaryBlue
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private sealed class DashboardContentItem {
    abstract val key: String
    abstract val title: String
    abstract val typeLabel: String
    abstract val thumbUrl: String
    abstract val views: Long
    abstract val likes: Long
    abstract val remixes: Long
    abstract val isArchived: Boolean

    data class Flash(val flash: FlashVideo) : DashboardContentItem() {
        override val key: String = "flash:${flash.id}"
        override val title: String = flash.caption.ifBlank { "Untitled Flash" }
        override val typeLabel: String = "Flash"
        override val thumbUrl: String = flash.thumbnailUrl
        override val views: Long = flash.viewsCount.coerceAtLeast(0L)
        override val likes: Long = flash.likesCount.coerceAtLeast(0).toLong()
        override val remixes: Long = flash.remixCount.coerceAtLeast(0).toLong()
        override val isArchived: Boolean = flash.isArchived
    }

    data class Post(val post: DiscoverPost) : DashboardContentItem() {
        override val key: String = "post:${post.id}"
        override val title: String = post.title.ifBlank { "Community Post" }
        override val typeLabel: String = "Post"
        override val thumbUrl: String = (post.imageUrl ?: post.thumbnailUrl ?: post.imageUrls.firstOrNull()).orEmpty()
        override val views: Long = post.viewsCount.coerceAtLeast(0L)
        override val likes: Long = post.likesCount.coerceAtLeast(0).toLong()
        override val remixes: Long = post.remixCount.coerceAtLeast(0).toLong()
        override val isArchived: Boolean = post.isArchived
    }
}

@Composable
private fun DashboardContentRowCard(
    rank: Int,
    item: DashboardContentItem,
    showViewCounts: Boolean,
    selected: Boolean,
    onToggleSelect: () -> Unit,
    onOpen: () -> Unit
) {
    val theme = rememberInsightChartTheme()
    val borderColor by animateColorAsState(
        targetValue = if (selected) theme.primaryBlue else theme.cardBorder,
        animationSpec = tween(180),
        label = "contentBorder"
    )
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) theme.softBlueFill.copy(alpha = 0.45f) else theme.cardBgSubtle,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleSelect)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "#$rank",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = theme.primaryBlue,
                    modifier = Modifier.width(22.dp)
                )

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(theme.softBlueFill),
                    contentAlignment = Alignment.Center
                ) {
                    if (item.thumbUrl.isNotBlank()) {
                        AsyncImage(
                            model = item.thumbUrl,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        if (item is DashboardContentItem.Flash) {
                            InsightBoltVectorIcon(
                                color = theme.primaryBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            InsightImageFrameVectorIcon(
                                color = theme.primaryBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = theme.softBlueFill
                        ) {
                            Text(
                                text = item.typeLabel,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = theme.primaryBlue,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        if (item.isArchived) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = theme.referralGold.copy(alpha = 0.22f)
                            ) {
                                Text(
                                    text = "Archived",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = theme.invalidOrange,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = item.title,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = theme.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    val metricsLine = buildString {
                        if (showViewCounts) {
                            append("${CreatorInsightsChartCalculator.formatCompactCount(item.views)} views • ")
                        }
                        append("${CreatorInsightsChartCalculator.formatCompactCount(item.likes)} likes • ")
                        append("${CreatorInsightsChartCalculator.formatCompactCount(item.remixes)} remixes")
                    }
                    Text(
                        text = metricsLine,
                        fontSize = 11.5.sp,
                        color = theme.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                InsightChevronHorizontalIcon(
                    left = false,
                    color = theme.textMuted,
                    modifier = Modifier.size(14.dp)
                )
            }

            AnimatedVisibility(
                visible = selected,
                enter = expandVertically(tween(200)) + fadeIn(tween(200)),
                exit = shrinkVertically(tween(160)) + fadeOut(tween(140))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ApplePrimaryButton(
                        text = "Open ${item.typeLabel}",
                        onClick = onOpen,
                        modifier = Modifier.weight(1f),
                        height = 38.dp,
                        cornerRadius = 11.dp
                    )
                    AppleGlassButton(
                        text = "Close",
                        onClick = onToggleSelect,
                        modifier = Modifier.width(88.dp),
                        height = 38.dp,
                        cornerRadius = 11.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun CountryProgressRow(
    entry: CountryBreakdownEntry,
    barColor: Color
) {
    val theme = rememberInsightChartTheme()
    val animatedFraction by animateFloatAsState(
        targetValue = entry.shareFraction,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "countryBar"
    )
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RoundedCountryFlag(code = entry.code)
                Text(
                    text = entry.name,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = theme.textPrimary
                )
            }
            Text(
                text = CreatorInsightsChartCalculator.formatCommaCount(entry.count),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = theme.textPrimary
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(theme.barTrackBg)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFraction.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(barColor)
            )
        }
    }
}

@Composable
private fun ChannelProgressRow(channel: ChannelBreakdownEntry) {
    val theme = rememberInsightChartTheme()
    val animatedFraction by animateFloatAsState(
        targetValue = channel.shareFraction,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "channelBar"
    )
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(theme.softBlueFill),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = channel.name.take(1).uppercase(),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.primaryBlue
                    )
                }
                Column {
                    Text(
                        text = channel.name,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = theme.textPrimary
                    )
                    Text(
                        text = channel.subtitle,
                        fontSize = 11.sp,
                        color = theme.textMuted
                    )
                }
            }

            Text(
                text = CreatorInsightsChartCalculator.formatCommaCount(channel.count),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = theme.textPrimary
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(theme.barTrackBg)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFraction.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(theme.primaryBlue)
            )
        }
    }
}

@Composable
private fun InsightCompactPeriodSelector(
    selected: InsightTimeRange,
    onSelect: (InsightTimeRange) -> Unit
) {
    val theme = rememberInsightChartTheme()
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        InsightTimeRange.entries.forEach { range ->
            val active = range == selected
            val shortLabel = when (range) {
                InsightTimeRange.DAYS_7 -> "7D"
                InsightTimeRange.DAYS_30 -> "30D"
                InsightTimeRange.ALL -> "All"
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (active) theme.primaryBlue else theme.softBlueFill,
                modifier = Modifier.clickable { onSelect(range) }
            ) {
                Text(
                    text = shortLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (active) Color.White else theme.primaryBlue,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun RoundedCountryFlag(code: String) {
    val (c1, c2, c3) = when (code) {
        "US" -> Triple(Color(0xFF1D4ED8), Color.White, Color(0xFFDC2626))
        "IN" -> Triple(Color(0xFFF97316), Color.White, Color(0xFF16A34A))
        "GB" -> Triple(Color(0xFF1E3A8A), Color(0xFFDC2626), Color.White)
        "BR" -> Triple(Color(0xFF16A34A), Color(0xFFFACC15), Color(0xFF1D4ED8))
        "DE" -> Triple(Color(0xFF111827), Color(0xFFDC2626), Color(0xFFFACC15))
        "JP" -> Triple(Color.White, Color(0xFFDC2626), Color.White)
        "CA" -> Triple(Color(0xFFDC2626), Color.White, Color(0xFFDC2626))
        else -> Triple(Color(0xFF2563EB), Color.White, Color(0xFFDC2626))
    }
    Canvas(
        modifier = Modifier
            .size(18.dp)
            .clip(CircleShape)
    ) {
        val stripeH = size.height / 3f
        drawRect(color = c1, topLeft = Offset.Zero, size = Size(size.width, stripeH))
        drawRect(color = c2, topLeft = Offset(0f, stripeH), size = Size(size.width, stripeH))
        drawRect(color = c3, topLeft = Offset(0f, stripeH * 2f), size = Size(size.width, stripeH))
        if (code == "JP") {
            drawRect(color = Color.White, size = size)
            drawCircle(color = c2, radius = size.minDimension * 0.28f)
        }
    }
}

private data class MapPolygonRegion(
    val id: String,
    val label: String,
    val points: List<Pair<Float, Float>>
)

// Simplified equirectangular regions on a 360x186 coordinate space matching prototype proportions
private val INSIGHT_WORLD_REGIONS = listOf(
    MapPolygonRegion(
        id = "CA",
        label = "Canada",
        points = listOf(
            36f to 20f, 72f to 16f, 118f to 18f, 126f to 36f, 108f to 44f, 52f to 44f, 36f to 34f
        )
    ),
    MapPolygonRegion(
        id = "US",
        label = "United States",
        points = listOf(
            52f to 44f, 114f to 44f, 118f to 58f, 96f to 68f, 72f to 66f, 54f to 60f
        )
    ),
    MapPolygonRegion(
        id = "MX",
        label = "Mexico & Central",
        points = listOf(
            62f to 64f, 84f to 68f, 94f to 84f, 84f to 86f, 66f to 76f
        )
    ),
    MapPolygonRegion(
        id = "BR",
        label = "Brazil & South America",
        points = listOf(
            98f to 88f, 124f to 88f, 146f to 104f, 134f to 132f, 112f to 154f, 104f to 148f, 98f to 114f
        )
    ),
    MapPolygonRegion(
        id = "GB",
        label = "United Kingdom",
        points = listOf(
            168f to 30f, 177f to 30f, 178f to 42f, 169f to 42f
        )
    ),
    MapPolygonRegion(
        id = "DE",
        label = "Germany & Europe",
        points = listOf(
            179f to 32f, 206f to 28f, 212f to 48f, 180f to 52f
        )
    ),
    MapPolygonRegion(
        id = "AF",
        label = "Africa",
        points = listOf(
            170f to 60f, 210f to 60f, 224f to 86f, 206f to 134f, 188f to 134f, 176f to 104f, 164f to 82f
        )
    ),
    MapPolygonRegion(
        id = "AS",
        label = "Northern & East Asia",
        points = listOf(
            214f to 20f, 326f to 20f, 332f to 56f, 294f to 72f, 240f to 62f, 216f to 46f
        )
    ),
    MapPolygonRegion(
        id = "IN",
        label = "India & South Asia",
        points = listOf(
            246f to 58f, 272f to 58f, 270f to 84f, 258f to 92f, 248f to 78f
        )
    ),
    MapPolygonRegion(
        id = "AU",
        label = "Australia",
        points = listOf(
            288f to 116f, 326f to 114f, 332f to 142f, 296f to 146f, 284f to 130f
        )
    )
)

@Composable
private fun InteractiveWorldMapCanvas(
    highlights: List<WorldMapHighlight>
) {
    val theme = rememberInsightChartTheme()
    var scale by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var selectedRegionId by remember { mutableStateOf<String?>("US") }

    val highlightMap = remember(highlights) { highlights.associateBy { it.regionId } }
    val selectedHighlight = selectedRegionId?.let { id ->
        highlightMap[id] ?: INSIGHT_WORLD_REGIONS.find { it.id == id }?.let { region ->
            WorldMapHighlight(region.id, region.label, 0L, 0, false)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(theme.mapOcean)
                .border(1.dp, theme.cardBorder, RoundedCornerShape(14.dp))
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 3f)
                            scale = newScale
                            if (newScale <= 1.01f) {
                                panX = 0f
                                panY = 0f
                            } else {
                                val maxOffset = (newScale - 1f) * 140f
                                panX = (panX + pan.x).coerceIn(-maxOffset, maxOffset)
                                panY = (panY + pan.y).coerceIn(-maxOffset, maxOffset)
                            }
                        }
                    }
                    .pointerInput(highlights) {
                        detectTapGestures { tapOffset ->
                            val w = size.width.toFloat()
                            val h = size.height.toFloat()
                            val cx = w / 2f + panX
                            val cy = h / 2f + panY
                            val mapX = (((tapOffset.x - cx) / scale + w / 2f) / w) * 360f
                            val mapY = (((tapOffset.y - cy) / scale + h / 2f) / h) * 186f
                            val hit = INSIGHT_WORLD_REGIONS.firstOrNull { region ->
                                pointInPolygon(mapX, mapY, region.points)
                            }
                            selectedRegionId = hit?.id
                        }
                    }
            ) {
                val scaleX = (size.width / 360f) * scale
                val scaleY = (size.height / 186f) * scale
                val originX = (size.width - 360f * scaleX) / 2f + panX
                val originY = (size.height - 186f * scaleY) / 2f + panY

                // Subtle latitude/longitude graticule lines
                for (gx in 1..5) {
                    val x = originX + (gx * 60f) * scaleX
                    drawLine(
                        color = theme.gridLine.copy(alpha = 0.55f),
                        start = Offset(x, originY),
                        end = Offset(x, originY + 186f * scaleY),
                        strokeWidth = 0.8.dp.toPx()
                    )
                }
                for (gy in 1..4) {
                    val y = originY + (gy * 37f) * scaleY
                    drawLine(
                        color = theme.gridLine.copy(alpha = 0.55f),
                        start = Offset(originX, y),
                        end = Offset(originX + 360f * scaleX, y),
                        strokeWidth = 0.8.dp.toPx()
                    )
                }

                // Land polygons
                INSIGHT_WORLD_REGIONS.forEach { region ->
                    val hl = highlightMap[region.id]
                    val isSel = selectedRegionId == region.id
                    val fillColor = when {
                        isSel -> theme.primaryBlue
                        hl != null && hl.count > 0L && hl.isPrimary -> theme.mapHighlight
                        hl != null && hl.count > 0L -> theme.mapSecondary
                        else -> theme.mapLand
                    }
                    val path = Path().apply {
                        region.points.forEachIndexed { i, (px, py) ->
                            val sx = originX + px * scaleX
                            val sy = originY + py * scaleY
                            if (i == 0) moveTo(sx, sy) else lineTo(sx, sy)
                        }
                        close()
                    }
                    drawPath(path = path, color = fillColor, style = Fill)
                    drawPath(
                        path = path,
                        color = if (isSel) Color.White else theme.cardBg.copy(alpha = 0.65f),
                        style = Stroke(width = if (isSel) 1.5.dp.toPx() else 0.9.dp.toPx(), join = StrokeJoin.Round)
                    )
                }
            }

            // Zoom / Reset controls top-right
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (scale > 1.05f) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = theme.cardBg.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, theme.cardBorder),
                        modifier = Modifier.clickable {
                            scale = 1f
                            panX = 0f
                            panY = 0f
                        }
                    ) {
                        Text(
                            text = "Reset",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = theme.primaryBlue,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = theme.cardBg.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, theme.cardBorder),
                    modifier = Modifier.clickable {
                        scale = (scale * 1.35f).coerceAtMost(3f)
                    }
                ) {
                    Text(
                        text = "+",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.textPrimary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                    )
                }
            }

            // Selected Region floating pill bottom-left
            if (selectedHighlight != null) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = theme.tooltipBg.copy(alpha = 0.95f),
                    border = BorderStroke(1.dp, theme.primaryBlue.copy(alpha = 0.3f)),
                    shadowElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(theme.primaryBlue)
                        )
                        Text(
                            text = "${selectedHighlight.label}: ${CreatorInsightsChartCalculator.formatCommaCount(selectedHighlight.count)} (${selectedHighlight.sharePct}%)",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = theme.textPrimary
                        )
                    }
                }
            }
        }

        Text(
            text = "Tap a highlighted region or pinch to zoom across global audience clusters.",
            fontSize = 11.5.sp,
            color = theme.textMuted
        )
    }
}

private fun pointInPolygon(x: Float, y: Float, points: List<Pair<Float, Float>>): Boolean {
    var inside = false
    var j = points.lastIndex
    for (i in points.indices) {
        val (xi, yi) = points[i]
        val (xj, yj) = points[j]
        val intersect = ((yi > y) != (yj > y)) &&
            (x < (xj - xi) * (y - yi) / ((yj - yi).takeIf { it != 0f } ?: 0.0001f) + xi)
        if (intersect) inside = !inside
        j = i
    }
    return inside
}

@Composable
private fun ChevronDownVectorIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val p = Path().apply {
            moveTo(size.width * 0.2f, size.height * 0.35f)
            lineTo(size.width * 0.5f, size.height * 0.68f)
            lineTo(size.width * 0.8f, size.height * 0.35f)
        }
        drawPath(
            path = p,
            color = color,
            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun SearchVectorIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val r = size.minDimension * 0.32f
        val c = Offset(size.width * 0.42f, size.height * 0.42f)
        drawCircle(
            color = color,
            radius = r,
            center = c,
            style = Stroke(width = 1.6.dp.toPx())
        )
        drawLine(
            color = color,
            start = Offset(c.x + r * 0.72f, c.y + r * 0.72f),
            end = Offset(size.width * 0.85f, size.height * 0.85f),
            strokeWidth = 1.8.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
internal fun InsightBoltVectorIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.56f, h * 0.08f)
            lineTo(w * 0.20f, h * 0.54f)
            lineTo(w * 0.48f, h * 0.54f)
            lineTo(w * 0.42f, h * 0.92f)
            lineTo(w * 0.80f, h * 0.44f)
            lineTo(w * 0.52f, h * 0.44f)
            close()
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
internal fun InsightImageFrameVectorIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.12f, h * 0.16f),
            size = Size(w * 0.76f, h * 0.68f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            style = Stroke(width = 1.6.dp.toPx())
        )
        drawCircle(
            color = color,
            radius = w * 0.08f,
            center = Offset(w * 0.34f, h * 0.38f)
        )
        val mountain = Path().apply {
            moveTo(w * 0.22f, h * 0.76f)
            lineTo(w * 0.48f, h * 0.50f)
            lineTo(w * 0.62f, h * 0.62f)
            lineTo(w * 0.74f, h * 0.50f)
            lineTo(w * 0.82f, h * 0.76f)
        }
        drawPath(
            path = mountain,
            color = color,
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
internal fun InsightSparkleVectorIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val path = Path().apply {
            moveTo(cx, h * 0.12f)
            quadraticBezierTo(cx, cy, w * 0.88f, cy)
            quadraticBezierTo(cx, cy, cx, h * 0.88f)
            quadraticBezierTo(cx, cy, w * 0.12f, cy)
            quadraticBezierTo(cx, cy, cx, h * 0.12f)
            close()
        }
        drawPath(path = path, color = color, style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round))
    }
}

@Composable
internal fun InsightGlobeVectorIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val r = size.minDimension * 0.38f
        val c = Offset(size.width / 2f, size.height / 2f)
        val s = 1.5.dp.toPx()
        drawCircle(color = color, radius = r, center = c, style = Stroke(width = s))
        drawLine(color = color, start = Offset(c.x - r, c.y), end = Offset(c.x + r, c.y), strokeWidth = s)
        drawOval(
            color = color,
            topLeft = Offset(c.x - r * 0.48f, c.y - r),
            size = Size(r * 0.96f, r * 2f),
            style = Stroke(width = s)
        )
    }
}

@Composable
internal fun InsightChevronHorizontalIcon(
    left: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val p = Path().apply {
            if (left) {
                moveTo(size.width * 0.65f, size.height * 0.2f)
                lineTo(size.width * 0.32f, size.height * 0.5f)
                lineTo(size.width * 0.65f, size.height * 0.8f)
            } else {
                moveTo(size.width * 0.35f, size.height * 0.2f)
                lineTo(size.width * 0.68f, size.height * 0.5f)
                lineTo(size.width * 0.35f, size.height * 0.8f)
            }
        }
        drawPath(
            path = p,
            color = color,
            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
internal fun InsightChartLineVectorIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.14f, h * 0.72f)
            lineTo(w * 0.38f, h * 0.48f)
            lineTo(w * 0.58f, h * 0.60f)
            lineTo(w * 0.86f, h * 0.24f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawCircle(color = color, radius = 2.2.dp.toPx(), center = Offset(w * 0.86f, h * 0.24f))
    }
}

@Composable
internal fun InsightEyeVectorIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.10f, h * 0.50f)
            quadraticBezierTo(w * 0.50f, h * 0.16f, w * 0.90f, h * 0.50f)
            quadraticBezierTo(w * 0.50f, h * 0.84f, w * 0.10f, h * 0.50f)
            close()
        }
        drawPath(path = path, color = color, style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round))
        drawCircle(color = color, radius = w * 0.13f, center = Offset(w * 0.50f, h * 0.50f), style = Stroke(width = 1.6.dp.toPx()))
    }
}

@Composable
internal fun InsightArchiveVectorIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val s = 1.6.dp.toPx()
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.14f, h * 0.18f),
            size = Size(w * 0.72f, h * 0.20f),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            style = Stroke(width = s)
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.20f, h * 0.38f),
            size = Size(w * 0.60f, h * 0.44f),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            style = Stroke(width = s)
        )
        drawLine(
            color = color,
            start = Offset(w * 0.40f, h * 0.56f),
            end = Offset(w * 0.60f, h * 0.56f),
            strokeWidth = s,
            cap = StrokeCap.Round
        )
    }
}

@Composable
internal fun InsightAlertVectorIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val r = size.minDimension * 0.40f
        val c = Offset(size.width / 2f, size.height / 2f)
        drawCircle(color = color, radius = r, center = c, style = Stroke(width = 1.6.dp.toPx()))
        drawLine(
            color = color,
            start = Offset(c.x, c.y - r * 0.45f),
            end = Offset(c.x, c.y + r * 0.15f),
            strokeWidth = 1.8.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(color = color, radius = 1.3.dp.toPx(), center = Offset(c.x, c.y + r * 0.45f))
    }
}
