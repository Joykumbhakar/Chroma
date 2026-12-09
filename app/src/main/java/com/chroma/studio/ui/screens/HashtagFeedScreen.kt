package com.chroma.studio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.chroma.studio.data.DiscoverRepository
import com.chroma.studio.data.FlashRepository
import com.chroma.studio.data.SafetyBlockManager
import com.chroma.studio.model.DiscoverPost
import com.chroma.studio.model.FlashVideo
import com.chroma.studio.ui.components.OneUiCollapsingHeaderLayout
import com.chroma.studio.ui.components.ToastManager
import com.chroma.studio.ui.theme.LocalOscellionColors
import com.composables.icons.lucide.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

@Composable
fun HashtagFeedScreen(
    rawTag: String,
    onBack: () -> Unit,
    onOpenFlash: (String) -> Unit,
    onOpenPost: (String) -> Unit,
    onCreateWithTag: (String) -> Unit
) {
    val cleanTag = remember(rawTag) { rawTag.trim().removePrefix("#").lowercase() }
    val colors = LocalOscellionColors.current
    val scope = rememberCoroutineScope()
    val uid = FirebaseAuth.getInstance().currentUser?.uid
    val db = remember { FirebaseFirestore.getInstance() }

    var flashes by remember { mutableStateOf<List<FlashVideo>>(emptyList()) }
    var works by remember { mutableStateOf<List<DiscoverPost>>(emptyList()) }
    var isFollowingTag by remember { mutableStateOf(false) }
    var activeFilter by remember { mutableStateOf("all") } // "all" | "flash" | "posts"
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(cleanTag, uid) {
        if (cleanTag.isBlank()) {
            isLoading = false
            return@LaunchedEffect
        }
        isLoading = true
        withContext(Dispatchers.IO) {
            if (!uid.isNullOrBlank()) {
                val uDoc = runCatching { db.collection("users").document(uid).get().await() }.getOrNull()
                val followed = (uDoc?.get("followedHashtags") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
                isFollowingTag = followed.any { it.equals(cleanTag, ignoreCase = true) }
            }
            val loadedFlashes = runCatching {
                FlashRepository().getFlashFeed(limit = 60L).filter { fv ->
                    !SafetyBlockManager.isHiddenInFeed(fv.creatorId, uid) &&
                        (fv.hashtags.any { it.removePrefix("#").equals(cleanTag, ignoreCase = true) } ||
                            fv.caption.contains("#$cleanTag", ignoreCase = true))
                }
            }.getOrDefault(emptyList())

            val loadedWorks = runCatching {
                DiscoverRepository.getInstance().getRecentWorks(limit = 60L).filter { post ->
                    !SafetyBlockManager.isHiddenInFeed(post.creatorId, uid) &&
                        (post.tags.any { it.removePrefix("#").equals(cleanTag, ignoreCase = true) } ||
                            post.title.contains("#$cleanTag", ignoreCase = true) ||
                            post.description.contains("#$cleanTag", ignoreCase = true))
                }
            }.getOrDefault(emptyList())

            flashes = loadedFlashes
            works = loadedWorks
        }
        isLoading = false
    }

    OneUiCollapsingHeaderLayout(
        title = "#$cleanTag",
        subtitle = "${flashes.size + works.size} creations",
        onBack = onBack
    ) { _ ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(span = { GridItemSpan(3) }) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isFollowingTag) colors.glassBg else Color(0xFF0A84FF))
                                .clickable {
                                    val currentUid = uid ?: return@clickable
                                    val targetFollow = !isFollowingTag
                                    isFollowingTag = targetFollow
                                    scope.launch(Dispatchers.IO) {
                                        val op = if (targetFollow) FieldValue.arrayUnion(cleanTag) else FieldValue.arrayRemove(cleanTag)
                                        runCatching { db.collection("users").document(currentUid).update("followedHashtags", op).await() }
                                        withContext(Dispatchers.Main) {
                                            ToastManager.showToast(if (targetFollow) "Following #$cleanTag" else "Unfollowed #$cleanTag")
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isFollowingTag) "Following Tag" else "Follow #$cleanTag",
                                color = if (isFollowingTag) colors.textMain else Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.glassBg)
                                .border(0.5.dp, colors.cardBorderSubtle, RoundedCornerShape(10.dp))
                                .clickable { onCreateWithTag(cleanTag) },
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Lucide.Plus, null, tint = colors.textMain, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Create", color = colors.textMain, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("all" to "All", "flash" to "Flashes (${flashes.size})", "posts" to "Posts (${works.size})").forEach { (key, label) ->
                            val selected = activeFilter == key
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) Color(0xFF0A84FF) else colors.glassBg,
                                modifier = Modifier.clickable { activeFilter = key }
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) Color.White else colors.textMain,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (isLoading) {
                item(span = { GridItemSpan(3) }) {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colors.primary)
                    }
                }
            } else {
                if (activeFilter != "posts") {
                    items(flashes, key = { "fv_${it.id}" }) { fv ->
                        Box(
                            modifier = Modifier
                                .aspectRatio(9f / 14f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.glassBg)
                                .clickable { onOpenFlash(fv.id) }
                        ) {
                            AsyncImage(
                                model = fv.thumbnailUrl.ifBlank { fv.videoUrl },
                                contentDescription = fv.caption,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(6.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.Black.copy(alpha = 0.55f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Lucide.Play, null, tint = Color.White, modifier = Modifier.size(10.dp))
                                Text("${maxOf(fv.viewsCount, fv.likesCount.toLong())}", color = Color.White, fontSize = 10.sp)
                            }
                        }
                    }
                }

                if (activeFilter != "flash") {
                    items(works, key = { "wk_${it.id}" }) { work ->
                        Box(
                            modifier = Modifier
                                .aspectRatio(9f / 14f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.glassBg)
                                .clickable { onOpenPost(work.id) }
                        ) {
                            AsyncImage(
                                model = work.thumbnailUrl ?: work.imageUrl,
                                contentDescription = work.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Text(
                                text = work.title,
                                color = Color.White,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .background(Color.Black.copy(alpha = 0.45f))
                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
