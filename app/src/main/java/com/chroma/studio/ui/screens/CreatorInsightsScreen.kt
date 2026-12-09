package com.chroma.studio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.chroma.studio.data.DiscoverRepository
import com.chroma.studio.data.FlashRepository
import com.chroma.studio.model.DiscoverPost
import com.chroma.studio.model.FlashVideo
import com.chroma.studio.ui.components.OneUiCollapsingHeaderLayout
import com.chroma.studio.ui.theme.LocalOscellionColors
import com.composables.icons.lucide.*
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

private fun formatCompactMetric(value: Long): String {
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
    val colors = LocalOscellionColors.current
    val uid = FirebaseAuth.getInstance().currentUser?.uid
    var flashes by remember { mutableStateOf<List<FlashVideo>>(emptyList()) }
    var works by remember { mutableStateOf<List<DiscoverPost>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(uid) {
        if (uid.isNullOrBlank()) {
            isLoading = false
            return@LaunchedEffect
        }
        isLoading = true
        withContext(Dispatchers.IO) {
            flashes = runCatching { FlashRepository().getFlashesByUser(uid) }.getOrDefault(emptyList())
            works = runCatching { DiscoverRepository.getInstance().getWorksByUser(uid) }.getOrDefault(emptyList())
        }
        isLoading = false
    }

    val totalFlashViews = remember(flashes) { flashes.sumOf { it.viewsCount } }
    val totalWorkViews = remember(works) { works.sumOf { it.viewsCount } }
    val totalViews = totalFlashViews + totalWorkViews
    val totalWatchTimeMs = remember(flashes) { flashes.sumOf { it.totalWatchTimeMs } }
    val avgWatchSec = if (totalFlashViews > 0L) (totalWatchTimeMs / totalFlashViews) / 1000L else 0L
    val totalCompletions = remember(flashes) { flashes.sumOf { it.completionsCount } }
    val completionRatePct = if (totalFlashViews > 0L) ((totalCompletions * 100.0) / totalFlashViews).coerceIn(0.0, 100.0) else 0.0
    val totalLikes = remember(flashes, works) { flashes.sumOf { it.likesCount.toLong() } + works.sumOf { it.likesCount.toLong() } }
    val totalRemixes = remember(flashes, works) { flashes.sumOf { it.remixCount.toLong() } + works.sumOf { it.remixCount.toLong() } }
    val totalShares = remember(flashes, works) { flashes.sumOf { it.shareCount.toLong() } + works.sumOf { it.shareCount.toLong() } }

    OneUiCollapsingHeaderLayout(
        title = "Creator Insights",
        subtitle = "Views, watch retention & remix reach",
        onBack = onBack
    ) { _ ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (isLoading) {
                item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colors.primary)
                    }
                }
            } else {
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF0A84FF).copy(alpha = 0.22f), Color(0xFF5E5CE6).copy(alpha = 0.16f))
                                )
                            )
                    ) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text("Account Performance", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = colors.textMain)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                InsightKpiTile("Total Views", formatCompactMetric(totalViews), Modifier.weight(1f), colors.textMain, colors.textMuted)
                                InsightKpiTile("Avg Watch", "${avgWatchSec}s", Modifier.weight(1f), colors.textMain, colors.textMuted)
                                InsightKpiTile("Completion", "${String.format(Locale.US, "%.0f", completionRatePct)}%", Modifier.weight(1f), colors.textMain, colors.textMuted)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                InsightKpiTile("Total Likes", formatCompactMetric(totalLikes), Modifier.weight(1f), colors.textMain, colors.textMuted)
                                InsightKpiTile("Remixes", formatCompactMetric(totalRemixes), Modifier.weight(1f), colors.textMain, colors.textMuted)
                                InsightKpiTile("Shares", formatCompactMetric(totalShares), Modifier.weight(1f), colors.textMain, colors.textMuted)
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "Top Flash Videos (${flashes.size})",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textMuted
                    )
                }

                if (flashes.isEmpty()) {
                    item {
                        Text("Publish a Flash video to view per-reel analytics.", fontSize = 13.5.sp, color = colors.textMuted)
                    }
                } else {
                    items(flashes.sortedByDescending { it.viewsCount + it.likesCount }.take(15), key = { it.id }) { fv ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = colors.glassBg,
                            modifier = Modifier.fillMaxWidth().clickable { onOpenFlash(fv.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AsyncImage(
                                    model = fv.thumbnailUrl.ifBlank { fv.videoUrl },
                                    contentDescription = fv.caption,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(54.dp).clip(RoundedCornerShape(12.dp)).background(Color.Black.copy(alpha = 0.25f))
                                )
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = fv.caption.ifBlank { "Untitled Flash" },
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textMain,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${formatCompactMetric(fv.viewsCount)} views · ${fv.likesCount} likes · ${fv.remixCount} remixes",
                                        fontSize = 12.sp,
                                        color = colors.textMuted
                                    )
                                }
                                Icon(Lucide.ChevronRight, null, tint = colors.textMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "Top Community Posts (${works.size})",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textMuted,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }

                items(works.sortedByDescending { it.viewsCount + it.likesCount }.take(15), key = { it.id }) { work ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.glassBg,
                        modifier = Modifier.fillMaxWidth().clickable { onOpenPost(work.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AsyncImage(
                                model = work.thumbnailUrl ?: work.imageUrl,
                                contentDescription = work.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(54.dp).clip(RoundedCornerShape(12.dp)).background(Color.Black.copy(alpha = 0.2f))
                            )
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = work.title.ifBlank { "Untitled Creation" },
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textMain,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${formatCompactMetric(work.viewsCount)} views · ${work.likesCount} likes · ${work.effectiveCommentsCount} comments",
                                    fontSize = 12.sp,
                                    color = colors.textMuted
                                )
                            }
                            Icon(Lucide.ChevronRight, null, tint = colors.textMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun InsightKpiTile(
    label: String,
    value: String,
    modifier: Modifier,
    titleColor: Color,
    subColor: Color
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.08f),
        modifier = modifier
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = titleColor)
            Text(label, fontSize = 11.5.sp, color = subColor)
        }
    }
}
