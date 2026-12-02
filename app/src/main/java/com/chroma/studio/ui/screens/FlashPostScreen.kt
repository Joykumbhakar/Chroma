package com.chroma.studio.ui.screens

import com.chroma.studio.chat.sound.SoundManager

import com.chroma.studio.ui.theme.InterFontFamily

import androidx.compose.ui.graphics.Brush

import androidx.compose.ui.draw.shadow

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow

import androidx.compose.foundation.text.BasicTextField



import com.chroma.studio.ui.components.VerifiedBadge



import android.graphics.Bitmap

import android.net.Uri

import android.widget.Toast

import androidx.compose.animation.*

import androidx.compose.foundation.*

import androidx.compose.foundation.layout.*

import androidx.compose.foundation.lazy.LazyRow

import androidx.compose.foundation.lazy.items

import androidx.compose.foundation.shape.CircleShape

import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.material3.*

import androidx.compose.runtime.*

import androidx.compose.ui.Alignment

import androidx.compose.ui.Modifier

import androidx.compose.ui.draw.clip

import androidx.compose.ui.graphics.Color

import androidx.compose.ui.graphics.asImageBitmap

import androidx.compose.ui.layout.ContentScale

import androidx.compose.ui.platform.LocalContext

import androidx.compose.ui.text.SpanStyle

import androidx.compose.ui.text.buildAnnotatedString

import androidx.compose.ui.text.font.FontWeight

import androidx.compose.ui.text.withStyle

import androidx.compose.ui.unit.dp

import androidx.compose.ui.unit.sp

import coil.compose.AsyncImage

import com.chroma.studio.data.DiscoverRepository

import com.chroma.studio.data.DraftPostRepository

import com.chroma.studio.data.FlashUploadManager

import com.chroma.studio.model.CreatorPostDraft

import com.chroma.studio.model.UserProfile

import com.chroma.studio.ui.components.ChromaHeaderActionButton
import com.chroma.studio.ui.components.LiquidGlassPrimaryButton
import com.chroma.studio.ui.components.LiquidGlassSecondaryButton

import com.chroma.studio.ui.components.ChromaScreenHeader
import com.chroma.studio.ui.components.OneUiGlassCard

import com.chroma.studio.ui.theme.LocalOscellionColors

import com.chroma.studio.viewmodel.FlashViewModel

import com.composables.icons.lucide.*

import kotlinx.coroutines.Dispatchers

import kotlinx.coroutines.delay

import kotlinx.coroutines.launch

import kotlinx.coroutines.withContext

import java.util.UUID

import com.chroma.studio.model.DiscoverPost

import com.chroma.studio.model.FlashVideo

import com.chroma.studio.viewmodel.DiscoverViewModel



data class FlashPostParams(
    val flashVm: FlashViewModel,
    val discoverViewModel: DiscoverViewModel? = null,
    val videoUri: Uri,
    val thumbnailBitmap: Bitmap?,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 0L,
    val filterName: String = "",
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val saturation: Float = 1f,
    val hue: Float = 0f,
    val mediaType: com.chroma.studio.model.FlashMediaType = com.chroma.studio.model.FlashMediaType.VIDEO,
    val photoUris: List<Uri> = emptyList(),
    val durationPerSlideMs: Long = 3000L,
    val remixedFromPostId: String? = null,
    val remixedFromAuthorUsername: String? = null,
    val musicTrack: com.chroma.studio.data.AttachedMusicSelection? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlashPostScreen(
    params: FlashPostParams,
    onSuccess: () -> Unit,
    onBack: () -> Unit
) {
    val flashVm = params.flashVm
    val discoverViewModel = params.discoverViewModel
    val videoUri = params.videoUri
    val thumbnailBitmap = params.thumbnailBitmap
    val trimStartMs = params.trimStartMs
    val trimEndMs = params.trimEndMs
    val filterName = params.filterName
    val brightness = params.brightness
    val contrast = params.contrast
    val saturation = params.saturation
    val hue = params.hue
    val mediaType = params.mediaType
    val photoUris = params.photoUris
    val durationPerSlideMs = params.durationPerSlideMs
    val remixedFromPostId = params.remixedFromPostId
    val remixedFromAuthorUsername = params.remixedFromAuthorUsername

    val context = LocalContext.current

    val colors = LocalOscellionColors.current

    val draftRepo = remember { DraftPostRepository(context) }

    val effectiveDiscoverVm: DiscoverViewModel = discoverViewModel

        ?: androidx.lifecycle.viewmodel.compose.viewModel()



    // Caption state

    var caption by remember { mutableStateOf(if (remixedFromAuthorUsername != null) "Remix of @$remixedFromAuthorUsername " else "") }



    // Parsed hashtags and mentions

    val hashtags by remember(caption) {

        derivedStateOf {

            Regex("""#(\w+)""").findAll(caption).map { it.groupValues[1] }.toList()

        }

    }

    val mentions by remember(caption) {

        derivedStateOf {

            Regex("""@(\w+)""").findAll(caption).map { it.groupValues[1] }.toList()

        }

    }



    // User search for mentions

    var mentionSearchQuery by remember { mutableStateOf("") }

    var mentionSuggestions by remember { mutableStateOf<List<UserProfile>>(emptyList()) }

    val discoverRepo = remember { DiscoverRepository() }

    var myUserProfile by remember { mutableStateOf<UserProfile?>(null) }
    var invitedCollaborators by remember { mutableStateOf(emptyList<com.chroma.studio.model.CollabParticipant>()) }
    var showCollabPickerSheet by remember { mutableStateOf(false) }
    var selectedMusic by remember {
        mutableStateOf(params.musicTrack ?: com.chroma.studio.data.PendingMusicHandoff.peek())
    }
    var showMusicPickerSheet by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
        if (!uid.isNullOrBlank()) {
            myUserProfile = discoverRepo.getUserProfile(uid)
        }
    }



    LaunchedEffect(caption) {

        val lastAt = caption.lastIndexOf('@')

        if (lastAt >= 0) {

            val partial = caption.substring(lastAt + 1).takeWhile { it.isLetterOrDigit() || it == '_' }

            if (partial.length >= 2) {

                mentionSearchQuery = partial

                delay(300)

                val results = withContext(Dispatchers.IO) {

                    try {

                        discoverRepo.searchUsersByUsername(partial)

                    } catch (e: Exception) { emptyList() }

                }

                mentionSuggestions = results

            } else {

                mentionSuggestions = emptyList()

            }

        } else {

            mentionSuggestions = emptyList()

        }

    }



    // Current thumbnail

    var currentThumbnail by remember { mutableStateOf(thumbnailBitmap) }

    var showThumbnailPicker by remember { mutableStateOf(false) }

    LaunchedEffect(videoUri, mediaType) {
        if (currentThumbnail == null && mediaType == com.chroma.studio.model.FlashMediaType.VIDEO) {
            withContext(Dispatchers.IO) {
                try {
                    val retriever = android.media.MediaMetadataRetriever()
                    if (videoUri.scheme == "file") {
                        retriever.setDataSource(videoUri.path)
                    } else {
                        retriever.setDataSource(context, videoUri)
                    }
                    val frame = retriever.getFrameAtTime(trimStartMs * 1000L, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        ?: retriever.getFrameAtTime()
                    retriever.release()
                    if (frame != null) {
                        withContext(Dispatchers.Main) {
                            currentThumbnail = frame
                        }
                    }
                } catch (e: Exception) {
                    android.util.Log.w("FlashPostScreen", "Could not extract video thumbnail", e)
                }
            }
        }
    }



    // Helper to persist draft locally

    fun saveDraftLocally(showToast: Boolean = false): String {

        val draftId = UUID.randomUUID().toString()

        val draft = CreatorPostDraft(

            id = draftId,

            title = if (caption.isNotBlank()) caption.take(40) else "New Flash Video",

            description = caption,

            mode = "flash",

            aspectRatio = "9:16",

            videoUri = videoUri.toString(),

            flashTrimStartMs = trimStartMs,

            flashTrimEndMs = trimEndMs,

            hashtags = hashtags,
            mentions = mentions,
            collaborators = invitedCollaborators
        )

        draftRepo.saveDraft(draft)

        if (showToast) {

            Toast.makeText(context, "Draft saved successfully", Toast.LENGTH_SHORT).show()

        }

        return draftId

    }



    // Executes background post and immediately redirects to Community tab (Instagram UX)

    fun executePostToCommunity() {

        val savedDraftId = saveDraftLocally(showToast = false)



        val currentUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser

        val uid = currentUser?.uid ?: "local_user"

        val rawName = myUserProfile?.displayName?.takeIf { it.isNotBlank() }
            ?: currentUser?.displayName?.ifBlank { null }
            ?: "Creator"

        val authorUsername = myUserProfile?.username?.takeIf { it.isNotBlank() }
            ?: rawName.lowercase().replace(" ", ".")

        val avatarUrl = myUserProfile?.avatarUrl?.takeIf { it.isNotBlank() }
            ?: currentUser?.photoUrl?.toString()
            ?: ""

        val isVerified = myUserProfile?.verified == true
        val verifiedTone = myUserProfile?.verifiedTone

        val tempPostId = "temp_post_${System.currentTimeMillis()}"

        val tempFlashId = "temp_flash_${System.currentTimeMillis()}"



        val optimisticPost = DiscoverPost(

            id = tempPostId,

            creatorId = uid,

            authorUsername = authorUsername,

            authorDisplayName = rawName,

            authorAvatarUrl = avatarUrl,

            authorVerified = isVerified,

            authorVerifiedTone = verifiedTone,

            title = if (caption.isNotBlank()) caption.take(40) else "New Flash Video",

            description = caption,

            aspectRatio = "9:16",

            postType = "video",

            videoUrl = videoUri.toString(),

            thumbnailUrl = "",

            tags = hashtags,

            mentions = mentions,

            timestamp = System.currentTimeMillis()

        )

        effectiveDiscoverVm.addOptimisticPost(optimisticPost)



        val optimisticFlash = FlashVideo(

            id = tempFlashId,

            creatorId = uid,

            authorUsername = authorUsername,

            authorDisplayName = rawName,

            authorAvatarUrl = avatarUrl,

            authorVerified = isVerified,

            authorVerifiedTone = verifiedTone,

            caption = caption,

            videoUrl = videoUri.toString(),

            thumbnailUrl = "",

            hashtags = hashtags,

            mentions = mentions,

            timestamp = System.currentTimeMillis()

        )

        flashVm.addOptimisticFlash(optimisticFlash)



        fun startPublish() {

            FlashUploadManager.startUpload(

                thumbnailBitmap = currentThumbnail,

                title = if (caption.isNotBlank()) caption else "New Flash Video",

                statusText = "Posting video to Community…",

                draftId = savedDraftId,

                retryAction = { startPublish() }

            )



            flashVm.publishFlash(

                context = context,

                mediaUri = videoUri,

                mediaType = mediaType,

                trimStartMs = trimStartMs,

                trimEndMs = trimEndMs,

                thumbnailBitmap = currentThumbnail,

                caption = caption,

                hashtags = hashtags,

                mentions = mentions,

                filterName = filterName,

                brightness = brightness,

                contrast = contrast,

                saturation = saturation,

                hue = hue,

                imageUris = photoUris,

                durationPerSlideMs = durationPerSlideMs,

                remixedFromPostId = remixedFromPostId,

                remixedFromAuthorUsername = remixedFromAuthorUsername,
            collaborators = invitedCollaborators,
            musicTrack = selectedMusic,
            onSuccess = {

                    com.chroma.studio.data.PendingMusicHandoff.consume()
                    draftRepo.deleteDraft(savedDraftId)

                    FlashUploadManager.setSuccess("Posted! 🎉")

                    effectiveDiscoverVm.removeOptimisticPost(tempPostId)

                    flashVm.removeOptimisticFlash(tempFlashId)

                    effectiveDiscoverVm.loadWorks(isRefresh = true)

                    flashVm.loadFeed(isRefresh = true)

                },

                onError = { err ->

                    effectiveDiscoverVm.removeOptimisticPost(tempPostId)

                    flashVm.removeOptimisticFlash(tempFlashId)

                    FlashUploadManager.setFailed(err) { startPublish() }

                }

            )

        }



        // Trigger upload

        startPublish()



        // Immediate Instagram-style redirection to Community tab

        onSuccess()

    }



    val isDark = colors.isDark
    val screenBg = if (isDark) Color(0xFF080808) else Color(0xFFFAFAFA)
    val cardBg = if (isDark) Color(0xFF17171A) else Color(0xFFFFFFFF)
    val textMain = if (isDark) Color(0xFFFAFAFA) else Color(0xFF000000)
    val textMuted = if (isDark) Color(0xFF8E8E93) else Color(0xFF71717A)
    val inputBg = if (isDark) Color(0x15FFFFFF) else Color(0x0A000000)
    val inputBorder = if (isDark) Color(0x22FFFFFF) else Color(0x18000000)
    val cardDivider = if (isDark) Color(0x14FFFFFF) else Color(0x0A000000)
    val chipUnselectedBg = if (isDark) Color(0x10FFFFFF) else Color(0x06000000)
    val chipSelectedBg = Color(0xFF0381FE).copy(alpha = if (isDark) 0.22f else 0.12f)
    val chipSelectedText = if (isDark) Color(0xFF3E91FF) else Color(0xFF0072DE)
    val blueGradient = Brush.horizontalGradient(listOf(Color(0xFF0381FE), Color(0xFF0072DE)))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(screenBg)
    ) {
        // ── LoginScreen Top Navigation Bar ───────────────────────────────────
        val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(screenBg)
                .padding(top = statusBarTop + 8.dp, bottom = 8.dp, start = 16.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = {
                    SoundManager.playTap(context)
                    onBack()
                },
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = Lucide.ChevronLeft,
                    contentDescription = "Back",
                    tint = textMain,
                    modifier = Modifier.size(24.dp)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Borderless Draft Pill matching CupertinoSecondaryButton
                Box(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(CircleShape)
                        .background(cardBg)
                        .clickable {
                            SoundManager.playTap(context)
                            saveDraftLocally(showToast = true)
                        }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Draft",
                        color = textMain,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.2).sp,
                        fontFamily = InterFontFamily
                    )
                }

                // Borderless Post Pill matching CupertinoPrimaryButton
                Box(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(CircleShape)
                        .background(blueGradient)
                        .clickable {
                            SoundManager.playTap(context)
                            executePostToCommunity()
                        }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Lucide.Send,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Post",
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.2).sp,
                            fontFamily = InterFontFamily
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Centered Header matching LoginScreen
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 4.dp)
            ) {
                Text(
                    text = "Publish Flash Video",
                    color = textMain,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.6).sp,
                    textAlign = TextAlign.Center,
                    fontFamily = InterFontFamily
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Add a caption, sound, collaborators and share to Flash.",
                    color = textMuted,
                    fontSize = 13.5.sp,
                    textAlign = TextAlign.Center,
                    letterSpacing = (-0.2).sp,
                    lineHeight = 18.sp,
                    fontFamily = InterFontFamily
                )
            }

            // ── Hero Media Preview + Caption Input 26dp OneUiGlassCard ─────────
            OneUiGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 26.dp,
                backgroundColor = cardBg,
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    // Thumbnail
                    Box(
                        modifier = Modifier
                            .size(92.dp, 132.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(inputBg)
                            .border(0.5.dp, inputBorder, RoundedCornerShape(16.dp))
                            .clickable { showThumbnailPicker = !showThumbnailPicker }
                    ) {
                        if (currentThumbnail != null) {
                            Image(
                                bitmap = currentThumbnail!!.asImageBitmap(),
                                contentDescription = "Thumbnail",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(Lucide.Film, null, tint = textMuted, modifier = Modifier.size(28.dp))
                            }
                        }

                        // Duration overlay badge
                        val durSec = ((trimEndMs - trimStartMs) / 1000L).coerceAtLeast(1L)
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(6.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black.copy(alpha = 0.70f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("${durSec}s", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }

                        // Edit pencil overlay
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(24.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black.copy(alpha = 0.60f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Lucide.Pencil, null, tint = Color.White, modifier = Modifier.size(11.dp))
                        }
                    }

                    // Caption Input Area styled matching CupertinoTextField
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(132.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(inputBg)
                            .border(1.dp, inputBorder, RoundedCornerShape(16.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        BasicTextField(
                            value = caption,
                            onValueChange = { if (it.length <= 2200) caption = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            textStyle = TextStyle(
                                color = textMain,
                                fontSize = 14.5.sp,
                                fontFamily = InterFontFamily
                            ),
                            decorationBox = { innerTextField ->
                                if (caption.isEmpty()) {
                                    Text(
                                        text = "Write a caption, add #hashtags or @mention creators...",
                                        color = textMuted.copy(alpha = 0.65f),
                                        fontSize = 13.5.sp,
                                        lineHeight = 18.sp,
                                        fontFamily = InterFontFamily
                                    )
                                }
                                innerTextField()
                            }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(chipSelectedBg)
                                        .clickable {
                                            caption = if (caption.endsWith(" ") || caption.isEmpty()) "${caption}#" else "$caption #"
                                        }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text("#tag", color = chipSelectedText, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFontFamily)
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(chipSelectedBg)
                                        .clickable {
                                            caption = if (caption.endsWith(" ") || caption.isEmpty()) "${caption}@" else "$caption @"
                                        }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text("@user", color = chipSelectedText, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFontFamily)
                                }
                            }

                            Text(
                                text = "${caption.length}/2200",
                                color = textMuted,
                                fontSize = 11.sp,
                                fontFamily = InterFontFamily
                            )
                        }
                    }
                }
            }

            // ── Mention suggestions ──────────────────────────────────────────
            if (mentionSuggestions.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(mentionSuggestions) { user ->
                        Surface(
                            onClick = {
                                val lastAt = caption.lastIndexOf('@')
                                if (lastAt >= 0) {
                                    val before = caption.substring(0, lastAt)
                                    caption = "$before@${user.username} "
                                }
                                mentionSuggestions = emptyList()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = chipUnselectedBg
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(modifier = Modifier.size(22.dp).clip(CircleShape).background(Color(0xFF0381FE))) {
                                    if (user.avatarUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = user.avatarUrl,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                                Text("@${user.username}", color = textMain, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFontFamily)
                                if (user.verified) {
                                    VerifiedBadge(
                                        size = 12.dp,
                                        tone = user.verifiedTone
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ── Parsed tags preview inside 26dp OneUiGlassCard ───────────────
            if (hashtags.isNotEmpty() || mentions.isNotEmpty()) {
                OneUiGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 26.dp,
                    backgroundColor = cardBg,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (hashtags.isNotEmpty()) {
                            Text("Hashtags", color = textMuted, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFontFamily)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                hashtags.forEach { tag ->
                                    Text(
                                        "#$tag",
                                        color = chipSelectedText,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = InterFontFamily,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(chipSelectedBg)
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        if (mentions.isNotEmpty()) {
                            if (hashtags.isNotEmpty()) {
                                HorizontalDivider(color = cardDivider, thickness = 0.5.dp)
                            }
                            Text("Tagged People", color = textMuted, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, fontFamily = InterFontFamily)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                mentions.forEach { username ->
                                    Text(
                                        "@$username",
                                        color = chipSelectedText,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = InterFontFamily,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(chipSelectedBg)
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ── 26dp OneUiGlassCard Settings Group ───────────────────────────
            OneUiGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 26.dp,
                backgroundColor = cardBg,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    InfoRow(icon = Lucide.Film, title = "Flash Video", subtitle = "Visible on Community & Flash Feed", badge = "Shorts")
                    HorizontalDivider(color = cardDivider, thickness = 0.5.dp)
                    InfoRow(icon = Lucide.Clock, title = "Duration", subtitle = "Video playtime", badge = "${((trimEndMs - trimStartMs) / 1000L).coerceAtLeast(1L)}s")
                    HorizontalDivider(color = cardDivider, thickness = 0.5.dp)
                    InfoRow(icon = Lucide.Globe, title = "Audience", subtitle = "Visible to everyone", badge = "Public")
                    HorizontalDivider(color = cardDivider, thickness = 0.5.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showMusicPickerSheet = true }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFFFA2D48).copy(alpha = if (isDark) 0.18f else 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                val musicCover = selectedMusic?.coverUrl
                                if (!musicCover.isNullOrBlank()) {
                                    coil.compose.AsyncImage(
                                        model = musicCover,
                                        contentDescription = "Track art",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = Lucide.Music,
                                        contentDescription = "Music",
                                        tint = Color(0xFFFA2D48),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedMusic?.title ?: "Add Music",
                                    color = textMain,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = (-0.2).sp,
                                    fontFamily = InterFontFamily,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = selectedMusic?.let { "${it.artist} · ${it.durationSec}s clip" }
                                        ?: "Pick track from Music Library",
                                    color = textMuted,
                                    fontSize = 12.5.sp,
                                    fontFamily = InterFontFamily,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (selectedMusic != null) {
                            IconButton(
                                onClick = { selectedMusic = null },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Lucide.X,
                                    contentDescription = "Clear music",
                                    tint = textMuted,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Lucide.ChevronRight,
                                contentDescription = null,
                                tint = textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    HorizontalDivider(color = cardDivider, thickness = 0.5.dp)
                    com.chroma.studio.ui.components.CollabInviteActionRow(
                        selectedCollaborators = invitedCollaborators,
                        onClick = { showCollabPickerSheet = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (showMusicPickerSheet) {
                com.chroma.studio.ui.components.StoryMusicPickerModal(
                    isOpen = true,
                    initialTrackId = selectedMusic?.trackId,
                    headerTitle = "Add Music",
                    onDismiss = { showMusicPickerSheet = false },
                    onClipConfirmed = { picked ->
                        selectedMusic = picked
                        showMusicPickerSheet = false
                    }
                )
            }

            if (showCollabPickerSheet) {
                com.chroma.studio.ui.components.CollabPickerModalSheet(
                    currentUserUid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid.orEmpty(),
                    initialSelection = invitedCollaborators,
                    repository = discoverRepo,
                    onDone = { picked ->
                        invitedCollaborators = picked
                        showCollabPickerSheet = false
                    },
                    onDismiss = { showCollabPickerSheet = false }
                )
            }

            Spacer(Modifier.height(4.dp))

            // Primary & Secondary Pill Actions matching LoginScreen
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CupertinoPrimaryButton(
                    onClick = {
                        SoundManager.playTap(context)
                        executePostToCommunity()
                    }
                ) {
                    Icon(
                        imageVector = Lucide.Send,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Post Flash Video",
                        color = Color.White,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.3).sp,
                        fontFamily = InterFontFamily
                    )
                }

                CupertinoSecondaryButton(
                    onClick = {
                        SoundManager.playTap(context)
                        saveDraftLocally(showToast = true)
                    }
                ) {
                    Icon(
                        imageVector = Lucide.Save,
                        contentDescription = null,
                        tint = textMain,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Save as Draft",
                        color = textMain,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.2).sp,
                        fontFamily = InterFontFamily
                    )
                }
            }

            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun InfoRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    badge: String? = null
) {
    val colors = LocalOscellionColors.current
    val isDark = colors.isDark
    val textMain = if (isDark) Color(0xFFFAFAFA) else Color(0xFF000000)
    val textMuted = if (isDark) Color(0xFF8E8E93) else Color(0xFF71717A)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f, fill = false)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0381FE).copy(alpha = if (isDark) 0.18f else 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = Color(0xFF0381FE), modifier = Modifier.size(18.dp))
            }
            Column {
                Text(
                    title,
                    color = textMain,
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.sp,
                    letterSpacing = (-0.2).sp,
                    fontFamily = InterFontFamily
                )
                Text(
                    subtitle,
                    color = textMuted,
                    fontSize = 12.5.sp,
                    fontFamily = InterFontFamily
                )
            }
        }

        if (badge != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isDark) Color(0x10FFFFFF) else Color(0x06000000))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = badge,
                    color = textMain,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = InterFontFamily
                )
            }
        }
    }
}
