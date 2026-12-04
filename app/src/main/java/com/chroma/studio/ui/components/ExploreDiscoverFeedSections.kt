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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.chroma.studio.data.CatalogMusicTrack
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
import com.composables.icons.lucide.UserPlus
import com.composables.icons.lucide.X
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
    nowMs: Long = System.currentTimeMillis()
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

    // 4. Trending Templates (CapCut-style multi-slot video templates)
    val templateItems = allTemplates
        .sortedWith(compareByDescending<VideoTemplateRecord> { it.useCount }.thenByDescending { it.likesCount })
        .take(12)
        .map { tpl ->
            val clipCount = maxOf(1, tpl.slotCount)
            val authorHandle = tpl.authorUsername.ifBlank { tpl.authorDisplayName.ifBlank { "studio" } }
            ExploreFeedCardItem(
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
        }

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
        val firstCategory = items.firstOrNull()?.category
        val isFlashRail = firstCategory == ExploreFeedCategory.FLASH
        val isAudioRail = firstCategory == ExploreFeedCategory.AUDIO
        val fivePxGap = with(LocalDensity.current) { 5.toDp() }
        val railListState = rememberLazyListState()
        @OptIn(ExperimentalFoundationApi::class)
        val snapFlingBehavior = if (isAudioRail) {
            rememberSnapFlingBehavior(lazyListState = railListState)
        } else {
            androidx.compose.foundation.gestures.ScrollableDefaults.flingBehavior()
        }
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

            LazyRow(
                state = railListState,
                flingBehavior = snapFlingBehavior,
                contentPadding = PaddingValues(horizontal = if (isFlashRail) 12.dp else 16.dp),
                horizontalArrangement = Arrangement.spacedBy(
                    when {
                        isFlashRail -> fivePxGap
                        isAudioRail -> 12.dp
                        else -> 10.dp
                    }
                )
            ) {
                itemsIndexed(items, key = { _, item -> item.id }) { index, cardItem ->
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
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val footerBg = if (isDark) Color(0xFF1C1C1E) else Color(0xFFF2F3F6)
    val footerInk = if (isDark) Color(0xFFF5F5F7) else Color(0xFF111111)
    val outerBorder = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
    val handleText = authorUsername.let { if (it.startsWith("@") || it.isBlank()) it else "@$it" }
        .ifBlank { "@creator" }

    Box(
        modifier = modifier
            .aspectRatio(9f / 16f)
            .clip(RectangleShape)
            .background(Brush.linearGradient(colors = gradientColors))
            .border(0.5.dp, outerBorder, RectangleShape)
            .clickable(onClick = onClick)
    ) {
        if (imageUrl.isNotBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(imageUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.08f),
                        0.45f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.78f)
                    )
                )
        )

        // Overlay Column: Title + Author row sitting right above the bottom white bar OVER the full-bleed thumbnail
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = title.ifBlank { "Untitled Flash" },
                    color = Color.White,
                    fontFamily = InterFontFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(gradientColors))
                            .border(0.8.dp, Color.White.copy(alpha = 0.65f), CircleShape),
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
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Text(
                        text = handleText,
                        color = Color.White.copy(alpha = 0.95f),
                        fontFamily = InterFontFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    if (authorVerified) {
                        VerifiedBadge(
                            size = 12.dp,
                            tone = authorVerifiedTone,
                            userId = authorId.takeIf { it.isNotBlank() }
                        )
                    }
                }
            }

            // Bottom rounded-top footer strip hovering directly OVER the bottom of the full-bleed thumbnail
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                    .background(footerBg)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = viewsLabel,
                        color = footerInk,
                        fontFamily = InterFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Lucide.Eye,
                        contentDescription = "Views",
                        tint = footerInk,
                        modifier = Modifier.size(13.dp)
                    )
                }

                Text(
                    text = durationLabel,
                    color = footerInk,
                    fontFamily = InterFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ExploreVerticalCard9x16(
    item: ExploreFeedCardItem,
    isPlaying: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    onAudioToggle: () -> Unit
) {
    val context = LocalContext.current
    val cardBorder = if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.07f)

    Box(
        modifier = Modifier
            .width(126.dp)
            .aspectRatio(9f / 16f)
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.linearGradient(colors = item.gradientColors))
            .border(0.75.dp, cardBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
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
                        0.0f to Color.Black.copy(alpha = 0.35f),
                        0.45f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.80f)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            when (item.category) {
                ExploreFeedCategory.FLASH -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DiscoverGlassPill {
                            Icon(
                                imageVector = Lucide.Play,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(9.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = item.meta,
                                color = Color.White,
                                fontFamily = InterFontFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        DiscoverGlassPill {
                            Text(
                                text = item.badge,
                                color = Color.White,
                                fontFamily = InterFontFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                ExploreFeedCategory.AUDIO -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DiscoverGlassPill {
                            if (isPlaying) {
                                DiscoverAnimatedEqualizerBars()
                            } else {
                                Icon(
                                    imageVector = Lucide.Music,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(9.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = item.badge,
                                color = Color.White,
                                fontFamily = InterFontFamily,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isPlaying) Color(0xFF007AFF)
                                    else Color.Black.copy(alpha = 0.45f)
                                )
                                .clickable(onClick = onAudioToggle),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Lucide.Pause else Lucide.Play,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                }

                ExploreFeedCategory.TEMPLATES -> {
                    DiscoverGlassPill {
                        Icon(
                            imageVector = Lucide.Layers,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(9.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = item.badge,
                            color = Color.White,
                            fontFamily = InterFontFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                ExploreFeedCategory.FOLLOWERS -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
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
                                    text = item.subtitle.removePrefix("@").take(1).uppercase(),
                                    color = Color(0xFF0066C0),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        DiscoverGlassPill {
                            Text(
                                text = item.meta,
                                color = Color.White,
                                fontFamily = InterFontFamily,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                ExploreFeedCategory.NEWEST -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(0xFF007AFF))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = item.badge,
                                color = Color.White,
                                fontFamily = InterFontFamily,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.4.sp
                            )
                        }
                        DiscoverGlassPill {
                            Text(
                                text = item.meta,
                                color = Color.White,
                                fontFamily = InterFontFamily,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = item.title,
                    color = Color.White,
                    fontFamily = InterFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (item.category == ExploreFeedCategory.AUDIO || item.category == ExploreFeedCategory.TEMPLATES) {
                        item.meta
                    } else {
                        item.subtitle
                    },
                    color = Color.White.copy(alpha = 0.85f),
                    fontFamily = InterFontFamily,
                    fontSize = 9.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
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
