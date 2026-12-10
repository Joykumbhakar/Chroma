package com.chroma.studio.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.chroma.studio.data.CatalogMusicTrack
import com.chroma.studio.data.StoryTemplateRecord
import com.chroma.studio.data.normalizeMusicStreamUrl
import com.chroma.studio.model.DiscoverPost
import com.chroma.studio.model.UserProfile
import com.chroma.studio.model.VideoTemplateRecord
import com.chroma.studio.ui.theme.ChromaIcons
import com.chroma.studio.ui.theme.InterFontFamily
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Eye
import com.composables.icons.lucide.Heart
import com.composables.icons.lucide.Layers
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Music
import com.composables.icons.lucide.Pause
import com.composables.icons.lucide.Play
import com.composables.icons.lucide.RotateCcw
import com.composables.icons.lucide.Sparkles
import com.composables.icons.lucide.UserPlus
import com.composables.icons.lucide.X
import com.composables.icons.lucide.Zap
import java.util.Locale
import kotlin.math.abs

enum class ExploreFeedCategory(val label: String) {
    FLASH("Trending Flash"),
    AUDIO("Trending Audio"),
    TEMPLATES("Templates"),
    FOLLOWERS("Following"),
    NEWEST("Newest")
}

@Immutable
data class ExploreFeedCardItem(
    val id: String,
    val category: ExploreFeedCategory,
    val title: String,
    val subtitle: String,
    val meta: String,
    val badge: String,
    val actionLabel: String,
    val imageUrl: String,
    val avatarUrl: String? = null,
    val audioUrl: String? = null,
    val gradientColors: List<Color>,
    val post: DiscoverPost? = null,
    val template: VideoTemplateRecord? = null,
    val storyTemplate: StoryTemplateRecord? = null,
    val musicTrack: CatalogMusicTrack? = null
)

@Immutable
data class ExploreDiscoverSectionsData(
    val flashItems: List<ExploreFeedCardItem>,
    val topSuggestedAccounts: List<UserProfile>,
    val audioItems: List<ExploreFeedCardItem>,
    val templateItems: List<ExploreFeedCardItem>,
    val followerItems: List<ExploreFeedCardItem>,
    val newestItems: List<ExploreFeedCardItem>,
    val bottomSuggestedAccounts: List<UserProfile>
)

private val DiscoverBlueGradients: List<List<Color>> = listOf(
    listOf(Color(0xFF0066C0), Color(0xFF007AFF)),
    listOf(Color(0xFF0F172A), Color(0xFF0066C0)),
    listOf(Color(0xFF0284C7), Color(0xFF38BDF8)),
    listOf(Color(0xFF1E3A8A), Color(0xFF007AFF)),
    listOf(Color(0xFF004C97), Color(0xFF3897F0)),
    listOf(Color(0xFF00539C), Color(0xFF60A5FA))
)

fun discoverGradientForKey(key: String): List<Color> {
    val index = abs(key.hashCode()) % DiscoverBlueGradients.size
    return DiscoverBlueGradients[index]
}

fun formatCompactMetric(count: Int): String {
    val safe = maxOf(0, count)
    return when {
        safe >= 1_000_000 -> String.format(Locale.US, "%.1fM", safe / 1_000_000f).replace(".0M", "M")
        safe >= 1_000 -> String.format(Locale.US, "%.1fK", safe / 1_000f).replace(".0K", "K")
        else -> safe.toString()
    }
}

fun formatDurationClock(totalSeconds: Int): String {
    val safe = maxOf(1, totalSeconds)
    val mins = safe / 60
    val secs = safe % 60
    return "$mins:${secs.toString().padStart(2, '0')}"
}

fun formatRelativeTimeLabel(timestampMs: Long, nowMs: Long = System.currentTimeMillis()): String {
    if (timestampMs <= 0L) return "Recent"
    val diffMs = maxOf(0L, nowMs - timestampMs)
    val minutes = diffMs / 60_000L
    val hours = diffMs / 3_600_000L
    val days = diffMs / 86_400_000L
    val weeks = days / 7L
    return when {
        minutes < 2L -> "Just now"
        minutes < 60L -> "${minutes}m ago"
        hours < 24L -> "${hours}h ago"
        days < 7L -> "${days}d ago"
        else -> "${maxOf(1L, weeks)}w ago"
    }
}

fun isDiscoverVideoPost(post: DiscoverPost): Boolean =
    post.postType.equals("video", ignoreCase = true) || !post.videoUrl.isNullOrBlank()

fun resolvePostCoverUrl(post: DiscoverPost): String =
    post.thumbnailUrl?.takeIf { it.isNotBlank() }
        ?: post.imageUrl?.takeIf { it.isNotBlank() }
        ?: post.imageUrls.firstOrNull { it.isNotBlank() }
        ?: post.workUrls.firstOrNull { it.isNotBlank() }
        ?: post.musicCoverUrl?.takeIf { it.isNotBlank() }
        ?: ""

/**
 * Splits visible suggested accounts cleanly across the Top and Bottom Discover slots.
 * When 4+ accounts exist, split roughly in half so both rails remain distinct.
 */
fun splitSuggestedAccountsForSlots(accounts: List<UserProfile>): Pair<List<UserProfile>, List<UserProfile>> {
    if (accounts.size < 4) return accounts to emptyList()
    val splitIndex = (accounts.size + 1) / 2
    return accounts.take(splitIndex) to accounts.drop(splitIndex)
}

/**
 * Pure builder mapping live app repositories into the 7 structured sections matching
 * `discover_feed_screen_jetpack_compose.kt` and `discover_feed_screen.html`.
 */
fun buildExploreDiscoverSections(
    allWorks: List<DiscoverPost>,
    trendingWorks: List<DiscoverPost>,
    catalogTracks: List<CatalogMusicTrack>,
    allTemplates: List<VideoTemplateRecord>,
    visibleSuggestedAccounts: List<UserProfile>,
    followingUserIds: Set<String>,
    nowMs: Long = System.currentTimeMillis(),
    allStoryTemplates: List<StoryTemplateRecord> = emptyList()
): ExploreDiscoverSectionsData {
    val activeWorks = allWorks.filter { !it.isTakedown && !it.isArchived }
    val prioritizedTrending = (trendingWorks + activeWorks)
        .filter { !it.isTakedown && !it.isArchived }
        .distinctBy { it.id }

    // 1. Trending Flash (vertical videos)
    val flashItems = prioritizedTrending
        .filter { isDiscoverVideoPost(it) }
        .take(12)
        .map { post ->
            val handle = post.authorUsername.ifBlank { post.authorDisplayName.ifBlank { "creator" } }
            val durationSec = if (post.musicDurationSec > 0) post.musicDurationSec else 15
            val viewsOrLikes = maxOf(post.likesCount + post.shareCount * 3 + post.downloadCount * 2, post.likesCount)
            ExploreFeedCardItem(
                id = "flash_${post.id}",
                category = ExploreFeedCategory.FLASH,
                title = post.title.ifBlank { "Flash by @$handle" },
                subtitle = "@$handle",
                meta = formatCompactMetric(viewsOrLikes),
                badge = formatDurationClock(durationSec),
                actionLabel = "Watch Flash",
                imageUrl = resolvePostCoverUrl(post),
                avatarUrl = post.authorAvatarUrl.takeIf { it.isNotBlank() },
                audioUrl = normalizeMusicStreamUrl(post.musicAudioUrl).takeIf { it.isNotBlank() },
                gradientColors = discoverGradientForKey(post.id),
                post = post
            )
        }

    // 2 & 7. Suggested Accounts (Top & Bottom compact 4:3 slots)
    val (topAccounts, bottomAccounts) = splitSuggestedAccountsForSlots(visibleSuggestedAccounts)

    // 3. Trending Audio (catalog tracks + audio attachments from community posts)
    val catalogAudioItems = catalogTracks
        .filter { it.audioUrl.isNotBlank() }
        .take(10)
        .map { track ->
            val usesLabel = "${formatCompactMetric(maxOf(1, track.useCount))} uses"
            val artistLabel = track.artist.ifBlank { "Oscellion Audio" }
            ExploreFeedCardItem(
                id = "audio_${track.id}",
                category = ExploreFeedCategory.AUDIO,
                title = track.title.ifBlank { "Untitled Audio" },
                subtitle = artistLabel,
                meta = "$artistLabel · ${formatDurationClock(track.durationSec)}",
                badge = usesLabel,
                actionLabel = "Use Audio",
                imageUrl = track.coverUrl,
                audioUrl = normalizeMusicStreamUrl(track.audioUrl),
                gradientColors = discoverGradientForKey(track.id),
                musicTrack = track
            )
        }

    val existingAudioKeys = mutableSetOf<String>()
    catalogAudioItems.forEach { item ->
        item.musicTrack?.id?.takeIf { it.isNotBlank() }?.let { existingAudioKeys.add(it) }
        item.audioUrl?.takeIf { it.isNotBlank() }?.let { existingAudioKeys.add(it) }
    }

    val postAudioFallbacks = activeWorks.asSequence()
        .filter { !it.musicAudioUrl.isNullOrBlank() }
        .mapNotNull { post ->
            val normalizedUrl = normalizeMusicStreamUrl(post.musicAudioUrl)
            if (normalizedUrl.isBlank()) return@mapNotNull null
            val trackId = post.musicTrackId?.takeIf { it.isNotBlank() } ?: "post_audio_${post.id}"
            val idAdded = existingAudioKeys.add(trackId)
            val urlAdded = existingAudioKeys.add(normalizedUrl)
            if (!idAdded || !urlAdded) return@mapNotNull null
            val track = CatalogMusicTrack(
                id = trackId,
                title = post.musicTitle?.takeIf { it.isNotBlank() } ?: post.title.ifBlank { "Original Audio" },
                artist = post.musicArtist?.takeIf { it.isNotBlank() }
                    ?: post.authorDisplayName.ifBlank { post.authorUsername.ifBlank { "Creator" } },
                album = post.musicAlbum.orEmpty(),
                coverUrl = post.musicCoverUrl?.takeIf { it.isNotBlank() } ?: resolvePostCoverUrl(post),
                audioUrl = normalizedUrl,
                durationSec = maxOf(5, post.musicDurationSec),
                bestPartStartSec = post.musicStartSec,
                bestPartEndSec = post.musicStartSec + maxOf(5, post.musicDurationSec),
                isTrending = post.isTrending,
                useCount = maxOf(1, post.remixCount + post.likesCount)
            )
            ExploreFeedCardItem(
                id = "audio_${track.id}",
                category = ExploreFeedCategory.AUDIO,
                title = track.title,
                subtitle = track.artist,
                meta = "${track.artist} · ${formatDurationClock(track.durationSec)}",
                badge = "${formatCompactMetric(track.useCount)} uses",
                actionLabel = "Use Audio",
                imageUrl = track.coverUrl,
                audioUrl = normalizedUrl,
                gradientColors = discoverGradientForKey(track.id),
                post = post,
                musicTrack = track
            )
        }
        .take(maxOf(0, 12 - catalogAudioItems.size))
        .toList()

    val audioItems = (catalogAudioItems + postAudioFallbacks).take(12)

    // 4. Trending Templates (blended community-published Video + Story templates; exclude built-ins)
    val videoTemplateCandidates = allTemplates
        .filter { !it.isBuiltIn && !it.id.startsWith("builtin_", ignoreCase = true) && it.creatorId != "system_oscellion" }
        .map { tpl ->
            val clipCount = maxOf(1, tpl.slotCount)
            val authorHandle = tpl.authorUsername.ifBlank { tpl.authorDisplayName.ifBlank { "studio" } }
            val card = ExploreFeedCardItem(
                id = "template_${tpl.id}",
                category = ExploreFeedCategory.TEMPLATES,
                title = tpl.title.ifBlank { "Video Template" },
                subtitle = "@$authorHandle",
                meta = "${formatDurationClock(tpl.totalDurationSec.toInt())} · ${formatCompactMetric(tpl.useCount)} uses",
                badge = "$clipCount ${if (clipCount == 1) "Clip" else "Clips"}",
                actionLabel = "Use Template",
                imageUrl = tpl.previewImageUrl,
                avatarUrl = tpl.authorAvatarUrl.takeIf { it.isNotBlank() },
                gradientColors = discoverGradientForKey(tpl.id),
                template = tpl
            )
            Triple(tpl.useCount, tpl.likesCount, tpl.timestamp to card)
        }

    val storyTemplateCandidates = allStoryTemplates
        .filter { !it.isBuiltIn && !it.id.startsWith("builtin_", ignoreCase = true) && it.creatorId != "system_oscellion" }
        .map { stpl ->
            val authorHandle = stpl.authorUsername.ifBlank { stpl.authorDisplayName.ifBlank { "studio" } }
            val card = ExploreFeedCardItem(
                id = "story_template_${stpl.id}",
                category = ExploreFeedCategory.TEMPLATES,
                title = stpl.title.ifBlank { "Story Template" },
                subtitle = "@$authorHandle",
                meta = "${formatCompactMetric(stpl.useCount)} uses · Story",
                badge = "Story",
                actionLabel = "Use Template",
                imageUrl = stpl.previewImageUrl,
                avatarUrl = stpl.authorAvatarUrl.takeIf { it.isNotBlank() },
                gradientColors = discoverGradientForKey(stpl.id),
                storyTemplate = stpl
            )
            Triple(stpl.useCount, stpl.likesCount, stpl.timestamp to card)
        }

    val templateItems = (videoTemplateCandidates + storyTemplateCandidates)
        .sortedWith(
            compareByDescending<Triple<Int, Int, Pair<Long, ExploreFeedCardItem>>> { it.first }
                .thenByDescending { it.second }
                .thenByDescending { it.third.first }
        )
        .take(12)
        .map { it.third.second }

    // 5. Latest Updates from people you follow
    val followerItems = activeWorks
        .filter { it.creatorId.isNotBlank() && it.creatorId in followingUserIds }
        .sortedByDescending { it.timestamp }
        .take(12)
        .map { post ->
            val handle = post.authorUsername.ifBlank { post.authorDisplayName.ifBlank { "creator" } }
            ExploreFeedCardItem(
                id = "follower_${post.id}",
                category = ExploreFeedCategory.FOLLOWERS,
                title = post.title.ifBlank { "Update from @$handle" },
                subtitle = "@$handle",
                meta = formatRelativeTimeLabel(post.timestamp, nowMs),
                badge = "FOLLOWING",
                actionLabel = if (isDiscoverVideoPost(post)) "Watch Update" else "Open Update",
                imageUrl = resolvePostCoverUrl(post),
                avatarUrl = post.authorAvatarUrl.takeIf { it.isNotBlank() },
                gradientColors = discoverGradientForKey("fol_${post.id}"),
                post = post
            )
        }

    // 6. Newest Updates across community
    val newestItems = activeWorks
        .sortedByDescending { it.timestamp }
        .take(12)
        .map { post ->
            val handle = post.authorUsername.ifBlank { post.authorDisplayName.ifBlank { "creator" } }
            ExploreFeedCardItem(
                id = "newest_${post.id}",
                category = ExploreFeedCategory.NEWEST,
                title = post.title.ifBlank { "New Creation" },
                subtitle = "@$handle",
                meta = formatRelativeTimeLabel(post.timestamp, nowMs),
                badge = "NEW",
                actionLabel = "Explore Update",
                imageUrl = resolvePostCoverUrl(post),
                avatarUrl = post.authorAvatarUrl.takeIf { it.isNotBlank() },
                gradientColors = discoverGradientForKey("new_${post.id}"),
                post = post
            )
        }

    return ExploreDiscoverSectionsData(
        flashItems = flashItems,
        topSuggestedAccounts = topAccounts,
        audioItems = audioItems,
        templateItems = templateItems,
        followerItems = followerItems,
        newestItems = newestItems,
        bottomSuggestedAccounts = bottomAccounts
    )
}

@Composable
fun ExploreDiscoverSectionHeader(
    title: String,
    icon: ImageVector,
    isDark: Boolean,
    showRestore: Boolean = false,
    actionLabel: String = "See all",
    showActionChevron: Boolean = true,
    onSeeAllClick: () -> Unit,
    onRestoreClick: () -> Unit = {}
) {
    val softBlueTint = if (isDark) Color(0xFF0066C0).copy(alpha = 0.24f) else Color(0xFFE8F2FC)
    val accentBlue = Color(0xFF007AFF)
    val primaryBlue = if (isDark) Color(0xFF38BDF8) else Color(0xFF0066C0)
    val primaryText = if (isDark) Color(0xFFF8FAFC) else Color(0xFF000000)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f, fill = false),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(softBlueTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentBlue,
                    modifier = Modifier.size(14.dp)
                )
            }

            Text(
                text = title,
                color = primaryText,
                fontFamily = InterFontFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.15).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        if (showRestore) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onRestoreClick)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Lucide.RotateCcw,
                    contentDescription = "Restore",
                    tint = primaryBlue,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Restore",
                    color = primaryBlue,
                    fontFamily = InterFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        } else if (actionLabel.isNotBlank()) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onSeeAllClick)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = actionLabel,
                    color = primaryBlue,
                    fontFamily = InterFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                if (showActionChevron) {
                    Icon(
                        imageVector = Lucide.ChevronRight,
                        contentDescription = null,
                        tint = primaryBlue,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

fun LazyListScope.exploreVerticalCardsRailSection(
    keyPrefix: String,
    title: String,
    icon: ImageVector,
    items: List<ExploreFeedCardItem>,
    playingAudioId: String?,
    isDark: Boolean,
    onSeeAllClick: () -> Unit,
    onCardClick: (ExploreFeedCardItem) -> Unit,
    onAudioToggle: (ExploreFeedCardItem) -> Unit = {}
) {
    if (items.isEmpty()) return

    item(key = "${keyPrefix}_rail_section") {
        val railListState = rememberLazyListState()
        @OptIn(ExperimentalFoundationApi::class)
        val snapFlingBehavior = rememberSnapFlingBehavior(lazyListState = railListState)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 6.dp)
        ) {
            ExploreDiscoverSectionHeader(
                title = title,
                icon = icon,
                isDark = isDark,
                onSeeAllClick = onSeeAllClick
            )
            Spacer(modifier = Modifier.height(10.dp))

            val uniqueItems = remember(items) { items.distinctBy { it.id } }
            LazyRow(
                state = railListState,
                flingBehavior = snapFlingBehavior,
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(uniqueItems, key = { _, item -> item.id }) { index, cardItem ->
                    when (cardItem.category) {
                        ExploreFeedCategory.FLASH -> {
                            ExploreFlashVideoCard(
                                title = cardItem.title,
                                authorUsername = cardItem.subtitle,
                                authorAvatarUrl = cardItem.avatarUrl,
                                authorVerified = cardItem.post?.authorVerified == true,
                                authorVerifiedTone = cardItem.post?.authorVerifiedTone,
                                authorId = cardItem.post?.creatorId.orEmpty(),
                                viewsLabel = cardItem.meta,
                                durationLabel = cardItem.badge,
                                imageUrl = cardItem.imageUrl,
                                gradientColors = cardItem.gradientColors,
                                isDark = isDark,
                                paletteIndex = index,
                                modifier = Modifier.width(126.dp),
                                onClick = { onCardClick(cardItem) }
                            )
                        }

                        ExploreFeedCategory.AUDIO -> {
                            ExploreAppleMusicCard(
                                item = cardItem,
                                paletteIndex = index,
                                isPlaying = playingAudioId == cardItem.id,
                                modifier = Modifier.width(126.dp),
                                onClick = { onCardClick(cardItem) },
                                onAudioToggle = { onAudioToggle(cardItem) }
                            )
                        }

                        else -> {
                            ExploreVerticalCard9x16(
                                item = cardItem,
                                paletteIndex = index,
                                isPlaying = false,
                                isDark = isDark,
                                onClick = { onCardClick(cardItem) },
                                onAudioToggle = { onAudioToggle(cardItem) }
                            )
                        }
                    }
                }
            }
        }
    }
}

fun LazyListScope.exploreSuggestedAccounts4x3RailSection(
    keyPrefix: String,
    accounts: List<UserProfile>,
    dismissedIds: Set<String>,
    followingUserIds: Set<String>,
    isDark: Boolean,
    hasAnyDismissed: Boolean,
    onSeeAllClick: () -> Unit,
    onRestoreClick: () -> Unit,
    onCardClick: (UserProfile) -> Unit,
    onFollowToggle: (UserProfile, Boolean) -> Unit,
    onRemoveClick: (UserProfile) -> Unit
) {
    val visibleAccounts = accounts.filter { it.uid !in dismissedIds }
    if (accounts.isEmpty() && !hasAnyDismissed) return

    item(key = "${keyPrefix}_4x3_section") {
        val surfaceMuted = if (isDark) Color(0xFF1E1E24) else Color(0xFFF8FAFC)
        val borderColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFE5E7EB)
        val primaryText = if (isDark) Color(0xFFF8FAFC) else Color(0xFF000000)
        val secondaryText = if (isDark) Color(0xFF94A3B8) else Color(0xFF6B7280)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 6.dp)
        ) {
            ExploreDiscoverSectionHeader(
                title = "Suggested Accounts",
                icon = Lucide.UserPlus,
                isDark = isDark,
                showRestore = hasAnyDismissed,
                onSeeAllClick = onSeeAllClick,
                onRestoreClick = onRestoreClick
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (visibleAccounts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(surfaceMuted)
                        .border(1.dp, borderColor, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "All suggestions hidden",
                            color = primaryText,
                            fontFamily = InterFontFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Want to see suggested accounts again?",
                            color = secondaryText,
                            fontFamily = InterFontFamily,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
                        )
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(0xFF0066C0))
                                .clickable(onClick = onRestoreClick)
                                .padding(horizontal = 14.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "Restore Accounts",
                                color = Color.White,
                                fontFamily = InterFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(accounts, key = { "${keyPrefix}_${it.uid}" }) { account ->
                        val isRemoved = account.uid in dismissedIds
                        val isFollowing = followingUserIds.contains(account.uid)
                        AnimatedVisibility(
                            visible = !isRemoved,
                            exit = fadeOut(tween(200)) + scaleOut(targetScale = 0.92f) + shrinkHorizontally()
                        ) {
                            ExploreCompactProfileCard4x3(
                                user = account,
                                isFollowing = isFollowing,
                                isDark = isDark,
                                onCardClick = { onCardClick(account) },
                                onFollowClick = { onFollowToggle(account, isFollowing) },
                                onRemoveClick = { onRemoveClick(account) }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Shared Apple-styled 9:16 card shell used across Flash, Templates, Followers, and Newest Explore rails:
 * 18.dp rounded corners, vibrant palette gradient fallback with radial specular highlight,
 * cover art + 4-stop contrast scrim, and crisp 1.dp glass rim.
 */
@Composable
private fun ExploreAppleStyledCardShell(
    imageUrl: String,
    contentDescription: String,
    paletteIndex: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    overlayContent: @Composable androidx.compose.foundation.layout.BoxScope.(AppleMusicCardPalette) -> Unit = {},
    cardContent: @Composable androidx.compose.foundation.layout.ColumnScope.(AppleMusicCardPalette) -> Unit
) {
    val context = LocalContext.current
    val palette = remember(paletteIndex) { paletteForAudioRailIndex(paletteIndex) }
    val cardShape = RoundedCornerShape(18.dp)
    val hasImage = imageUrl.isNotBlank()

    Box(
        modifier = modifier
            .aspectRatio(9f / 16f)
            .clip(cardShape)
            .clickable(onClick = onClick)
            .drawWithCache {
                val surfaceBrush = Brush.verticalGradient(
                    colors = listOf(palette.bgTop, palette.bgMid, palette.bgBottom),
                    startY = 0f,
                    endY = size.height
                )
                val specularCenter = Offset(size.width * 0.04f, size.height * 0.02f)
                val specularRadius = size.width * 0.96f
                val specularBrush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.16f),
                        Color.White.copy(alpha = 0.05f),
                        Color.Transparent
                    ),
                    center = specularCenter,
                    radius = specularRadius
                )
                val scrimStartY = size.height * 0.54f
                val scrimSize = Size(size.width, size.height - scrimStartY)
                val scrimBrush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Transparent,
                        0.45f to palette.scrimMid,
                        1.0f to palette.scrimBottom
                    ),
                    startY = scrimStartY,
                    endY = size.height
                )
                onDrawBehind {
                    drawRect(brush = surfaceBrush)
                    drawCircle(
                        brush = specularBrush,
                        radius = specularRadius,
                        center = specularCenter
                    )
                    drawRect(
                        brush = scrimBrush,
                        topLeft = Offset(0f, scrimStartY),
                        size = scrimSize
                    )
                }
            }
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.20f),
                shape = cardShape
            )
    ) {
        if (hasImage) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(imageUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.42f),
                            0.32f to Color.Transparent,
                            0.55f to Color.Black.copy(alpha = 0.14f),
                            1.0f to Color.Black.copy(alpha = 0.86f)
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(11.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            cardContent(palette)
        }

        overlayContent(palette)
    }
}

@Composable
fun ExploreFlashVideoCard(
    title: String,
    authorUsername: String,
    authorAvatarUrl: String?,
    authorVerified: Boolean,
    authorVerifiedTone: String?,
    authorId: String,
    viewsLabel: String,
    durationLabel: String,
    imageUrl: String,
    gradientColors: List<Color>,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    paletteIndex: Int = 0,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val handleText = authorUsername.let { if (it.startsWith("@") || it.isBlank()) it else "@$it" }
        .ifBlank { "@creator" }

    ExploreAppleStyledCardShell(
        imageUrl = imageUrl,
        contentDescription = title,
        paletteIndex = paletteIndex,
        modifier = modifier,
        onClick = onClick
    ) { _ ->
        // Top Row: Apple-style metric ("6 Views") + top-right duration & play pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        )
                    ) {
                        append(viewsLabel)
                    }
                    append(" ")
                    withStyle(
                        SpanStyle(
                            color = Color.White.copy(alpha = 0.82f),
                            fontWeight = FontWeight.Medium
                        )
                    ) {
                        append("Views")
                    }
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(
                    fontFamily = InterFontFamily,
                    fontSize = 10.sp,
                    letterSpacing = (-0.1).sp,
                    lineHeight = 12.sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                )
            )

            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.36f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.34f), CircleShape)
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Lucide.Play,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(8.5.dp)
                )
                Text(
                    text = durationLabel,
                    maxLines = 1,
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum",
                        color = Color.White,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    )
                )
            }
        }

        // Centerpiece fallback emblem when video has no cover image
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            if (imageUrl.isBlank()) {
                Icon(
                    imageVector = Lucide.Zap,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.90f),
                    modifier = Modifier.size(44.dp)
                )
            }
        }

        // Bottom-Left Metadata: Title + Author row matching Apple Music Card typography
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title.ifBlank { "Untitled Flash" },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(
                    fontFamily = InterFontFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 15.sp,
                    letterSpacing = (-0.28).sp,
                    color = Color.White,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(gradientColors))
                        .border(0.75.dp, Color.White.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (!authorAvatarUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(authorAvatarUrl)
                                .crossfade(true)
                                .build(),
                            contentDescription = handleText,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    } else {
                        Text(
                            text = handleText.removePrefix("@").take(1).uppercase().ifBlank { "C" },
                            color = Color.White,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Text(
                    text = handleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-0.1).sp,
                        color = Color.White.copy(alpha = 0.88f),
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    )
                )

                if (authorVerified) {
                    VerifiedBadge(
                        size = 11.dp,
                        tone = authorVerifiedTone,
                        userId = authorId.takeIf { it.isNotBlank() }
                    )
                }
            }
        }
    }
}

@Composable
private fun ExploreVerticalCard9x16(
    item: ExploreFeedCardItem,
    paletteIndex: Int,
    isPlaying: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    onAudioToggle: () -> Unit
) {
    val context = LocalContext.current

    ExploreAppleStyledCardShell(
        imageUrl = item.imageUrl,
        contentDescription = item.title,
        paletteIndex = paletteIndex,
        modifier = Modifier.width(126.dp),
        onClick = onClick,
        overlayContent = {
            // Signature top-right diagonal purple "NEW" corner ribbon for Newest Updates
            if (item.category == ExploreFeedCategory.NEWEST) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .graphicsLayer {
                            translationX = 23.dp.toPx()
                            translationY = 6.dp.toPx()
                            rotationZ = 45f
                        }
                        .width(72.dp)
                        .height(17.dp)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF9333EA), Color(0xFF7C3AED))
                            )
                        )
                ) {
                    Text(
                        text = "NEW",
                        color = Color.White,
                        style = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.7.sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        )
                    )
                }
            }
        }
    ) { _ ->
        when (item.category) {
            ExploreFeedCategory.TEMPLATES -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val clipNum = item.badge.substringBefore(" ").ifBlank { "1" }
                    val clipUnit = item.badge.substringAfter(" ", "Clips")
                    Text(
                        text = buildAnnotatedString {
                            withStyle(
                                SpanStyle(
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
                                )
                            ) {
                                append(clipNum)
                            }
                            append(" ")
                            withStyle(
                                SpanStyle(
                                    color = Color.White.copy(alpha = 0.82f),
                                    fontWeight = FontWeight.Medium
                                )
                            ) {
                                append(clipUnit)
                            }
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = 10.sp,
                            letterSpacing = (-0.1).sp,
                            lineHeight = 12.sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        )
                    )

                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.34f))
                            .border(0.75.dp, Color.White.copy(alpha = 0.34f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Lucide.Layers,
                            contentDescription = "Template",
                            tint = Color.White,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }

            ExploreFeedCategory.FOLLOWERS -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Follower avatar badge with active accent ring
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(1.5.dp, Color(0xFF007AFF), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!item.avatarUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(item.avatarUrl)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = item.subtitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        } else {
                            Text(
                                text = item.subtitle.removePrefix("@").take(1).uppercase().ifBlank { "U" },
                                color = Color(0xFF0066C0),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Text(
                        text = item.meta,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                            color = Color.White.copy(alpha = 0.90f),
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        )
                    )
                }
            }

            ExploreFeedCategory.NEWEST -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 34.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Lucide.Sparkles,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = item.meta,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                            color = Color.White.copy(alpha = 0.92f),
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        )
                    )
                }
            }

            else -> {
                Spacer(modifier = Modifier.height(1.dp))
            }
        }

        // Centerpiece fallback icon when card uses solid Apple gradient
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            if (item.imageUrl.isBlank()) {
                val centerIcon = when (item.category) {
                    ExploreFeedCategory.TEMPLATES -> Lucide.Layers
                    ExploreFeedCategory.NEWEST -> Lucide.Sparkles
                    else -> Lucide.Play
                }
                Icon(
                    imageVector = centerIcon,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.90f),
                    modifier = Modifier.size(44.dp)
                )
            }
        }

        // Bottom-Left Metadata (left-aligned, uniform Apple Music Card typography)
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = item.title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(
                    fontFamily = InterFontFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 15.sp,
                    letterSpacing = (-0.28).sp,
                    color = Color.White,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = item.subtitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-0.1).sp,
                        color = Color.White.copy(alpha = 0.88f),
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    )
                )

                val secondaryMeta = when (item.category) {
                    ExploreFeedCategory.TEMPLATES -> item.meta
                    ExploreFeedCategory.FOLLOWERS -> "Following"
                    else -> null
                }
                if (!secondaryMeta.isNullOrBlank()) {
                    Text(
                        text = "·",
                        style = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.55f),
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        )
                    )
                    Text(
                        text = secondaryMeta,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            fontFamily = InterFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = (-0.1).sp,
                            fontFeatureSettings = "tnum",
                            color = if (item.category == ExploreFeedCategory.FOLLOWERS) Color(0xFF7DD3FC) else Color.White.copy(alpha = 0.84f),
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun DiscoverGlassPill(content: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.45f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        content()
    }
}

@Composable
internal fun DiscoverAnimatedEqualizerBars() {
    val transition = rememberInfiniteTransition(label = "ExploreAudioEq")
    val barHeights = listOf(0, 150, 300, 450).map { delayMs ->
        transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = 380,
                    delayMillis = delayMs,
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "ExploreEqBar_$delayMs"
        ).value
    }

    Row(
        modifier = Modifier.height(10.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        barHeights.forEachIndexed { idx, fraction ->
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .fillMaxHeight(fraction)
                    .clip(CircleShape)
                    .background(if (idx % 2 == 0) Color(0xFF38BDF8) else Color.White)
            )
        }
    }
}

@Composable
fun ExploreVerticalCardPreviewDialog(
    item: ExploreFeedCardItem,
    isLiked: Boolean,
    isAudioPlaying: Boolean,
    onDismiss: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleAudioPlayback: () -> Unit,
    onPrimaryAction: () -> Unit
) {
    val context = LocalContext.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 300.dp)
                    .fillMaxWidth()
                    .aspectRatio(9f / 16f)
                    .clip(RoundedCornerShape(26.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(26.dp))
                    .background(Brush.linearGradient(item.gradientColors))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                if (item.imageUrl.isNotBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(item.imageUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.45f),
                                0.5f to Color.Transparent,
                                1.0f to Color.Black.copy(alpha = 0.82f)
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.22f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = item.category.label,
                                color = Color.White,
                                fontFamily = InterFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.40f))
                                .clickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Lucide.X,
                                contentDescription = "Close preview",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.20f))
                            .border(1.dp, Color.White.copy(alpha = 0.30f), CircleShape)
                            .clickable {
                                if (item.category == ExploreFeedCategory.AUDIO) {
                                    onToggleAudioPlayback()
                                } else {
                                    onPrimaryAction()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        val centerIcon = when {
                            item.category == ExploreFeedCategory.AUDIO && isAudioPlaying -> Lucide.Pause
                            item.category == ExploreFeedCategory.AUDIO -> Lucide.Music
                            item.category == ExploreFeedCategory.TEMPLATES -> Lucide.Layers
                            else -> Lucide.Play
                        }
                        Icon(
                            imageVector = centerIcon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = item.title,
                            color = Color.White,
                            fontFamily = InterFontFamily,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 22.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${item.subtitle} · ${item.meta}",
                            color = Color.White.copy(alpha = 0.85f),
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp)
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF007AFF))
                                    .clickable(onClick = onPrimaryAction),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = item.actionLabel,
                                    color = Color.White,
                                    fontFamily = InterFontFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.22f))
                                    .clickable(onClick = onToggleLike),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isLiked) ChromaIcons.HeartFilled else Lucide.Heart,
                                    contentDescription = "Like",
                                    tint = if (isLiked) Color(0xFFFF3B30) else Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
