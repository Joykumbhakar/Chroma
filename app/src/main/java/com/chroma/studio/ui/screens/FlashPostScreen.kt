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

import androidx.compose.foundation.lazy.LazyColumn

import androidx.compose.foundation.lazy.LazyRow

import androidx.compose.foundation.lazy.items

import androidx.compose.foundation.lazy.rememberLazyListState

import androidx.compose.foundation.shape.CircleShape

import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.material3.*

import androidx.compose.runtime.*

import androidx.compose.ui.Alignment

import androidx.compose.ui.Modifier

import androidx.compose.ui.draw.clip

import androidx.compose.ui.graphics.Color

import androidx.compose.ui.graphics.SolidColor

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
import com.chroma.studio.ui.components.Hig3DCapsuleButton
import com.chroma.studio.ui.components.HigBottomActionBar
import com.chroma.studio.ui.components.HigCard
import com.chroma.studio.ui.components.HigHairlineDivider
import com.chroma.studio.ui.components.HigIconBadge
import com.chroma.studio.ui.components.HigIcons
import com.chroma.studio.ui.components.HigSectionHeader
import com.chroma.studio.ui.components.HigTheme
import com.chroma.studio.ui.components.HigTopNavBar
import com.chroma.studio.ui.components.LocalHigColors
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



    HigTheme(darkTheme = colors.isDark) {
        val hig = LocalHigColors.current
        val listState = rememberLazyListState()
        val isScrolled by remember {
            derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 36 }
        }
        val durSec = ((trimEndMs - trimStartMs) / 1000L).coerceAtLeast(1L)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(hig.bgGrouped)
                .imePadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                HigTopNavBar(
                    inlineTitle = "Publish Flash Video",
                    isScrolled = isScrolled,
                    onBack = {
                        SoundManager.playTap(context)
                        onBack()
                    },
                    onDraft = {
                        SoundManager.playTap(context)
                        saveDraftLocally(showToast = true)
                    }
                )

                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    // Large Navigation Title
                    item {
                        Text(
                            text = "Publish Flash Video",
                            color = hig.labelPrimary,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.6).sp,
                            modifier = Modifier.padding(top = 6.dp, bottom = 14.dp)
                        )
                    }

                    // SECTION 1: VIDEO COVER, DESCRIPTION & 2-COLUMN 3D CAPSULES
                    item {
                        HigCard {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier.padding(16.dp)
                            ) {
                                // 3:4 Vertical Cover Preview
                                Box(
                                    modifier = Modifier
                                        .width(84.dp)
                                        .aspectRatio(3f / 4f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(hig.bgFillTertiary)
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
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Brush.verticalGradient(hig.btnPrimaryColors)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            HigIcons.FilmStrip(color = Color.White, modifier = Modifier.size(24.dp))
                                        }
                                    }

                                    // Play Badge
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.45f))
                                    ) {
                                        HigIcons.PlayTriangle(color = Color.White, modifier = Modifier.size(10.dp))
                                    }

                                    // Cover Label Bar
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                                                )
                                            )
                                            .padding(vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "Cover · ${durSec}s",
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                // Flash Video Description Input
                                Column(
                                    verticalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 112.dp)
                                ) {
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        if (caption.isEmpty()) {
                                            Text(
                                                text = "Describe your flash… Use #tags or @mention",
                                                color = hig.labelTertiary,
                                                fontSize = 15.sp,
                                                lineHeight = 21.sp
                                            )
                                        }
                                        BasicTextField(
                                            value = caption,
                                            onValueChange = { if (it.length <= 2200) caption = it },
                                            cursorBrush = SolidColor(hig.sysBlue),
                                            textStyle = TextStyle(
                                                color = hig.labelPrimary,
                                                fontSize = 15.sp,
                                                lineHeight = 21.sp
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 88.dp)
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp)
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(hig.sysBlueTint)
                                                    .clickable {
                                                        caption = if (caption.endsWith(" ") || caption.isEmpty()) "${caption}#" else "$caption #"
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                            ) {
                                                Text("#tag", color = hig.sysBlue, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(hig.sysBlueTint)
                                                    .clickable {
                                                        caption = if (caption.endsWith(" ") || caption.isEmpty()) "${caption}@" else "$caption @"
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                            ) {
                                                Text("@user", color = hig.sysBlue, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                        Text(
                                            text = "${caption.length} / 2200",
                                            color = hig.labelSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }

                            if (mentionSuggestions.isNotEmpty()) {
                                HigHairlineDivider()
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(mentionSuggestions) { user ->
                                        Row(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(hig.bgFillTertiary)
                                                .clickable {
                                                    val lastAt = caption.lastIndexOf('@')
                                                    if (lastAt >= 0) {
                                                        val before = caption.substring(0, lastAt)
                                                        caption = "$before@${user.username} "
                                                    }
                                                    mentionSuggestions = emptyList()
                                                }
                                                .padding(start = 5.dp, end = 10.dp, top = 5.dp, bottom = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(modifier = Modifier.size(22.dp).clip(CircleShape).background(hig.sysBlue)) {
                                                if (user.avatarUrl.isNotBlank()) {
                                                    AsyncImage(
                                                        model = user.avatarUrl,
                                                        contentDescription = null,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                            }
                                            Text("@${user.username}", color = hig.labelPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                            if (user.verified) {
                                                VerifiedBadge(size = 12.dp, tone = user.verifiedTone)
                                            }
                                        }
                                    }
                                }
                            }

                            HigHairlineDivider()

                            // 2-Column 3D Capsule Actions
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                            ) {
                                Hig3DCapsuleButton(
                                    onClick = { showThumbnailPicker = !showThumbnailPicker },
                                    gradientColors = hig.btnTintedColors,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        HigIcons.PhotoFrame(color = hig.sysBlue, modifier = Modifier.size(15.dp))
                                        Text("Choose Cover", color = hig.sysBlue, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                Hig3DCapsuleButton(
                                    onClick = {
                                        SoundManager.playTap(context)
                                        onBack()
                                    },
                                    gradientColors = hig.btnSecondaryColors,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        HigIcons.Scissors(color = hig.labelPrimary, modifier = Modifier.size(15.dp))
                                        Text("Re-edit Video", color = hig.labelPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }

                    // Parsed Tags & Mentions Section
                    if (hashtags.isNotEmpty() || mentions.isNotEmpty()) {
                        item {
                            HigSectionHeader("Tags & Mentions")
                            HigCard {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(16.dp)
                                ) {
                                    if (hashtags.isNotEmpty()) {
                                        Text("Hashtags", color = hig.labelSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            hashtags.forEach { tag ->
                                                Text(
                                                    "#$tag",
                                                    color = hig.sysBlue,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(hig.sysBlueTint)
                                                        .padding(horizontal = 12.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (mentions.isNotEmpty()) {
                                        if (hashtags.isNotEmpty()) HigHairlineDivider(startIndent = 0.dp)
                                        Text("Tagged People", color = hig.labelSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            mentions.forEach { username ->
                                                Text(
                                                    "@$username",
                                                    color = hig.labelPrimary,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(hig.bgFillTertiary)
                                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // SECTION 2: AUDIO, COLLABORATORS & DETAILS
                    item {
                        HigSectionHeader("Audio & Details")
                        HigCard {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showMusicPickerSheet = true }
                                    .padding(horizontal = 16.dp, vertical = 11.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    val musicCover = selectedMusic?.coverUrl
                                    if (!musicCover.isNullOrBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        ) {
                                            AsyncImage(
                                                model = musicCover,
                                                contentDescription = "Track art",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    } else {
                                        HigIconBadge(listOf(Color(0xFFFF5E7E), hig.sysPink)) {
                                            HigIcons.MusicNote(color = Color.White, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = selectedMusic?.title ?: "Add Music",
                                            color = hig.labelPrimary,
                                            fontSize = 16.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = selectedMusic?.let { "${it.artist} · ${it.durationSec}s clip" }
                                                ?: "Choose from Music Library",
                                            color = if (selectedMusic != null) hig.sysPink else hig.labelSecondary,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(top = 1.dp)
                                        )
                                    }
                                }
                                if (selectedMusic != null) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(hig.bgFillTertiary)
                                            .clickable { selectedMusic = null }
                                    ) {
                                        HigIcons.Close(color = hig.labelSecondary, modifier = Modifier.size(10.dp))
                                    }
                                } else {
                                    HigIcons.ChevronRight(color = hig.labelTertiary, modifier = Modifier.size(16.dp))
                                }
                            }

                            HigHairlineDivider(startIndent = 58.dp)

                            val collabSummary = when {
                                invitedCollaborators.isEmpty() -> "Invite"
                                invitedCollaborators.size == 1 -> "@${invitedCollaborators.first().username.ifBlank { invitedCollaborators.first().displayName }}"
                                else -> "${invitedCollaborators.size} invited"
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showCollabPickerSheet = true }
                                    .padding(horizontal = 16.dp, vertical = 11.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    HigIconBadge(listOf(Color(0xFF409CFF), hig.sysBlue)) {
                                        HigIcons.Users(color = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Invite Collaborators", color = hig.labelPrimary, fontSize = 16.sp)
                                        Text(
                                            text = "Shares this post on both profiles",
                                            color = hig.labelSecondary,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = collabSummary,
                                        color = if (invitedCollaborators.isNotEmpty()) hig.sysBlue else hig.labelSecondary,
                                        fontSize = 15.sp
                                    )
                                    HigIcons.ChevronRight(color = hig.labelTertiary, modifier = Modifier.size(16.dp))
                                }
                            }

                            HigHairlineDivider(startIndent = 58.dp)
                            InfoRow(icon = Lucide.Film, title = "Flash Video", subtitle = "Visible on Community & Flash Feed", badge = "Shorts")
                            HigHairlineDivider(startIndent = 58.dp)
                            InfoRow(icon = Lucide.Clock, title = "Duration", subtitle = "Video playtime", badge = "${durSec}s")
                            HigHairlineDivider(startIndent = 58.dp)
                            InfoRow(icon = Lucide.Globe, title = "Audience", subtitle = "Visible to everyone", badge = "Public")
                        }
                    }
                }

                HigBottomActionBar(
                    primaryLabel = "Post Flash",
                    isVideo = true,
                    onDraft = {
                        SoundManager.playTap(context)
                        saveDraftLocally(showToast = true)
                    },
                    onPrimaryClick = {
                        SoundManager.playTap(context)
                        executePostToCommunity()
                    }
                )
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
    val hig = LocalHigColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f, fill = false)
        ) {
            HigIconBadge(listOf(Color(0xFF409CFF), hig.sysBlue)) {
                Icon(icon, null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
            Column {
                Text(title, color = hig.labelPrimary, fontSize = 16.sp)
                Text(subtitle, color = hig.labelSecondary, fontSize = 13.sp)
            }
        }

        if (badge != null) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(hig.bgFillTertiary)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = badge,
                    color = hig.labelSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
