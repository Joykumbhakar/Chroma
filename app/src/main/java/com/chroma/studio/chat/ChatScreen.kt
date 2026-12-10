package com.chroma.studio.chat

import com.chroma.studio.R
import com.chroma.studio.chat.util.findActivity
import com.chroma.studio.webrtc.CallState



import androidx.compose.animation.*

import androidx.compose.animation.core.*

import androidx.compose.foundation.background

import androidx.compose.foundation.border

import androidx.compose.foundation.clickable

import com.chroma.studio.ui.components.AppleChatGraphic

import com.chroma.studio.ui.components.AppleEmptyStateView
import com.chroma.studio.ui.components.studioBevel

import com.chroma.studio.ui.components.rememberAppleGraphicAnimationState

import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.*

import androidx.compose.foundation.lazy.LazyColumn

import androidx.compose.foundation.lazy.itemsIndexed

import androidx.compose.foundation.lazy.rememberLazyListState

import androidx.compose.foundation.shape.CircleShape

import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.ui.layout.ContentScale

import androidx.compose.material3.*

import androidx.compose.runtime.*

import androidx.compose.ui.Alignment

import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex

import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur

import androidx.compose.ui.draw.shadow

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush

import androidx.compose.ui.graphics.TransformOrigin

import androidx.compose.ui.hapticfeedback.HapticFeedbackType

import androidx.compose.ui.platform.LocalClipboardManager

import androidx.compose.ui.platform.LocalHapticFeedback

import androidx.compose.ui.text.AnnotatedString

import androidx.compose.ui.text.font.FontWeight

import androidx.compose.ui.unit.dp

import androidx.compose.ui.unit.sp

import android.net.Uri

import androidx.activity.compose.BackHandler

import androidx.activity.compose.rememberLauncherForActivityResult

import androidx.activity.result.PickVisualMediaRequest

import androidx.activity.result.contract.ActivityResultContracts

import coil.compose.AsyncImage
import com.composables.icons.lucide.Clock
import com.composables.icons.lucide.Lucide

import com.chroma.studio.chat.data.*

import com.chroma.studio.chat.media.*
import com.chroma.studio.chat.media.ChatMediaLimiter

import com.chroma.studio.chat.sound.SoundManager

import com.chroma.studio.chat.ui.components.*

import com.chroma.studio.ui.components.StoryCreationBottomSheet
import com.chroma.studio.ui.components.ShareStoryAudienceSheet
import com.chroma.studio.ui.components.OnlyFriendsManagementSheet

import com.chroma.studio.ui.screens.StoryViewerScreen
import com.chroma.studio.ui.screens.PostStudioScreen
import com.chroma.studio.sticker.StickerItem
import com.chroma.studio.sticker.StickerPickerSheet
import com.chroma.studio.sticker.StickerStudioModal

import com.chroma.studio.viewmodel.StoryViewModel

import com.chroma.studio.chat.ui.theme.ChatWallpaperBackground

import com.chroma.studio.chat.ui.theme.LocalChatColors

import com.chroma.studio.chat.util.PermissionHelper

import kotlinx.coroutines.delay

import kotlinx.coroutines.launch

import kotlinx.coroutines.Dispatchers

import java.text.SimpleDateFormat

import java.util.*



@OptIn(ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)

@Composable

fun ChatScreen(

    onAppearanceToggle: () -> Unit = {},

    onAccentCycle: () -> Unit = {},

    accentColor: AccentColorType = AccentColorType.BLUE,

    chatViewModel: com.chroma.studio.viewmodel.ChatViewModel? = null,

    storyViewModel: com.chroma.studio.viewmodel.StoryViewModel? = null,

    initialRoomId: String? = null,

    roomId: String? = null,

    onNavigateBack: (() -> Unit)? = null,

    onBack: (() -> Unit)? = null,

    onNavigateToUserProfile: ((String) -> Unit)? = null,

    onNavigateToProfile: ((String) -> Unit)? = null,

    onNavigateToCreateStory: ((android.net.Uri?) -> Unit)? = null,

    onNavigateToGroupInfo: ((String) -> Unit)? = null,

    onNavigateToFlashFeed: ((String) -> Unit)? = null,

    onInsideChatChange: ((Boolean) -> Unit)? = null

) {

    val context = androidx.compose.ui.platform.LocalContext.current

    val settingsManager = remember { SettingsManager.getInstance(context) }

    var isDarkMode by remember { mutableStateOf(settingsManager.isDarkMode) }

    var currentAccent by remember { mutableStateOf(settingsManager.accentColor) }

    val appIsDark = com.chroma.studio.ui.theme.LocalOscellionColors.current.isDark
    LaunchedEffect(appIsDark) {
        if (isDarkMode != appIsDark) {
            isDarkMode = appIsDark
            settingsManager.isDarkMode = appIsDark
        }
    }

    com.chroma.studio.chat.ui.theme.ChatAppTheme(

        darkTheme = isDarkMode,

        accentColor = currentAccent

    ) {

        ChatScreenContent(

            onAppearanceToggle = {

                isDarkMode = !isDarkMode

                settingsManager.isDarkMode = isDarkMode
                context.getSharedPreferences("app_prefs", android.content.Context.MODE_PRIVATE).edit().putBoolean("is_dark_mode", isDarkMode).apply()

                onAppearanceToggle()

            },

            onAccentCycle = {

                val accents = AccentColorType.entries

                val nextIndex = (accents.indexOf(currentAccent) + 1) % accents.size

                currentAccent = accents[nextIndex]

                settingsManager.accentColor = currentAccent

                onAccentCycle()

            },

            onSelectAccent = { newAccent ->

                currentAccent = newAccent

                settingsManager.accentColor = newAccent

                onAccentCycle()

            },

            accentColor = currentAccent,

            chatViewModel = chatViewModel,

            storyViewModel = storyViewModel,

            initialRoomId = initialRoomId,

            roomId = roomId,

            onNavigateBack = onNavigateBack,

            onBack = onBack,

            onNavigateToUserProfile = onNavigateToUserProfile,

            onNavigateToProfile = onNavigateToProfile,

            onNavigateToCreateStory = onNavigateToCreateStory,

            onNavigateToGroupInfo = onNavigateToGroupInfo,

            onInsideChatChange = onInsideChatChange

        )

    }

}



@OptIn(ExperimentalLayoutApi::class)

@Composable

private fun ChatScreenContent(

    onAppearanceToggle: () -> Unit = {},

    onAccentCycle: () -> Unit = {},

    onSelectAccent: (AccentColorType) -> Unit = {},

    accentColor: AccentColorType = AccentColorType.BLUE,

    chatViewModel: com.chroma.studio.viewmodel.ChatViewModel? = null,

    storyViewModel: com.chroma.studio.viewmodel.StoryViewModel? = null,

    initialRoomId: String? = null,

    roomId: String? = null,

    onNavigateBack: (() -> Unit)? = null,

    onBack: (() -> Unit)? = null,

    onNavigateToUserProfile: ((String) -> Unit)? = null,

    onNavigateToProfile: ((String) -> Unit)? = null,

    onNavigateToCreateStory: ((android.net.Uri?) -> Unit)? = null,

    onNavigateToGroupInfo: ((String) -> Unit)? = null,

    onNavigateToFlashFeed: ((String) -> Unit)? = null,

    onInsideChatChange: ((Boolean) -> Unit)? = null

) {

    val colors = LocalChatColors.current

    val haptic = LocalHapticFeedback.current

    val coroutineScope = rememberCoroutineScope()

    val context = androidx.compose.ui.platform.LocalContext.current

    val settingsManager = remember { SettingsManager.getInstance(context) }

    val effectiveRoomId = initialRoomId ?: roomId

    var activeChatId by remember { mutableStateOf(effectiveRoomId ?: "") }

    var isInsideChat by remember { mutableStateOf(effectiveRoomId != null) }

    var activeTab by remember { mutableStateOf("all") }

    var sidebarSearchQuery by remember { mutableStateOf("") }



    val listState = rememberLazyListState()

    val clipboardManager = LocalClipboardManager.current



    var authUserState by remember { mutableStateOf(com.google.firebase.auth.FirebaseAuth.getInstance().currentUser) }
    DisposableEffect(Unit) {
        val auth = com.google.firebase.auth.FirebaseAuth.getInstance()
        val listener = com.google.firebase.auth.FirebaseAuth.AuthStateListener { a ->
            authUserState = a.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }
    val currentFirebaseUser = authUserState

    val currentUid = currentFirebaseUser?.uid ?: ""



    val userProfiles by (chatViewModel?.userProfiles?.collectAsState() ?: remember { mutableStateOf(emptyMap()) })

    val currentProfile = if (currentFirebaseUser != null) userProfiles[currentFirebaseUser.uid] else null



    var currentUser by remember(currentProfile, currentFirebaseUser) {

        mutableStateOf(

            if (currentFirebaseUser != null) {

                ChatAdapters.toUser(currentProfile, currentUid)

            } else {

                User(

                    id = currentUid,

                    name = "User",

                    username = "@user",

                    avatar = "",

                    status = "Online"

                )

            }

        )

    }



    val effectiveStoryVm = storyViewModel ?: androidx.lifecycle.viewmodel.compose.viewModel<StoryViewModel>()

    val storyGroups by effectiveStoryVm.storyGroups.collectAsState()

    val myStories by effectiveStoryVm.myStories.collectAsState()

    val likedStoryIds by effectiveStoryVm.likedStoryIds.collectAsState()

    val isUploadingStory by effectiveStoryVm.isUploading.collectAsState()
    val failedStoryUpload by effectiveStoryVm.failedStoryUpload.collectAsState()

    var showStoryViewer by remember { mutableStateOf(false) }

    var showStoryCreationSheet by remember { mutableStateOf(false) }

    var showStoryGalleryPicker by remember { mutableStateOf(false) }

    var editingStoryImageUri by remember { mutableStateOf<Uri?>(null) }
    var pendingUploadStoryUri by remember { mutableStateOf<Uri?>(null) }
    var showShareStoryAudienceSheet by remember { mutableStateOf(false) }
    var showOnlyFriendsManagementSheet by remember { mutableStateOf(false) }
    var isStickerPickerOpen by remember { mutableStateOf(false) }
    var isStickerStudioOpen by remember { mutableStateOf(false) }
    var isFlashVideoPickerOpen by remember { mutableStateOf(false) }
    var isMusicPickerOpen by remember { mutableStateOf(false) }
    var isLocationPickerOpen by remember { mutableStateOf(false) }
    var isScheduleMessageDialogOpen by remember { mutableStateOf(false) }
    var editingChatPhotoUris by remember { mutableStateOf<List<Uri>?>(null) }
    var editingChatPhotoInitialIndex by remember { mutableIntStateOf(0) }
    var editingChatCaption by remember { mutableStateOf<String?>(null) }

    var storyViewerInitialIndex by remember { mutableIntStateOf(0) }
    var storyViewerInitialStoryId by remember { mutableStateOf<String?>(null) }
    var storyViewerStandaloneGroup by remember { mutableStateOf<com.chroma.studio.model.UserStoryGroup?>(null) }



    val storyMediaPicker = com.chroma.studio.ui.components.rememberOscellionMediaPicker(
        title = "Choose Story Photo",
        mediaFilter = com.chroma.studio.ui.components.GalleryMediaTypeFilter.PHOTOS,
        showAlbumsTab = true
    ) { uri ->
        if (onNavigateToCreateStory != null) {
            onNavigateToCreateStory.invoke(uri)
        } else {
            editingStoryImageUri = uri
        }
    }

    LaunchedEffect(Unit) {

        effectiveStoryVm.loadStories()

    }



    var stories by remember { mutableStateOf<List<Story>>(emptyList()) }

    LaunchedEffect(storyGroups) {

        stories = ChatAdapters.toStoriesList(storyGroups, currentUid)

    }



    val allRecentRooms by (chatViewModel?.recentChats?.collectAsState() ?: remember { mutableStateOf(emptyList()) })
    // Defense-in-depth: never render rooms that do not belong to the currently logged-in account
    val recentRooms = remember(allRecentRooms, currentUid) {
        if (currentUid.isBlank()) emptyList()
        else allRecentRooms.filter { currentUid in it.participants }
    }
    val allArchivedRooms by (chatViewModel?.archivedChats?.collectAsState() ?: remember { mutableStateOf(emptyList()) })
    val archivedRooms = remember(allArchivedRooms, currentUid) {
        if (currentUid.isBlank()) emptyList()
        else allArchivedRooms.filter { currentUid in it.participants }
    }

    val isOtherOnline by (chatViewModel?.isOtherUserOnline?.collectAsState() ?: remember { mutableStateOf(false) })

    val otherLastSeen by (chatViewModel?.otherUserLastSeen?.collectAsState() ?: remember { mutableStateOf(null) })

    val onlineUsersPresence by (chatViewModel?.onlineUsersPresence?.collectAsState() ?: remember { mutableStateOf(emptyMap()) })

    val typingStatuses by (chatViewModel?.typingStatuses?.collectAsState() ?: remember { mutableStateOf(emptyMap()) })

    val mutedChatIds by (chatViewModel?.mutedChatIds?.collectAsState() ?: remember { mutableStateOf(emptySet()) })
    val blockedUserIds by (chatViewModel?.blockedUserIds?.collectAsState() ?: remember { mutableStateOf(emptySet()) })

    // Ensure chats are actively observed and UI resets cleanly whenever the logged-in account changes
    LaunchedEffect(currentUid) {
        if (effectiveRoomId == null) {
            isInsideChat = false
            activeChatId = ""
        }
        if (currentUid.isNotBlank()) {
            chatViewModel?.reloadForUser(currentUid)
        } else {
            chatViewModel?.resetForLogout()
        }
    }



    LaunchedEffect(effectiveRoomId) {
        if (!effectiveRoomId.isNullOrBlank()) {
            activeChatId = effectiveRoomId
            isInsideChat = true
            chatViewModel?.openChat(effectiveRoomId)
        }
    }

    LaunchedEffect(isInsideChat, activeChatId) {
        if (isInsideChat && !activeChatId.isNullOrBlank()) {
            com.chroma.studio.ui.components.DynamicIslandManager.currentlyActiveRoomId = activeChatId
            chatViewModel?.openChat(activeChatId)

            val currentRoom = recentRooms.find { it.id == activeChatId }
            val resolvedOtherUid = currentRoom?.participants?.firstOrNull { it != currentUid }
                ?: if (!activeChatId.startsWith("group_")) {
                    if (activeChatId.startsWith("direct_")) {
                        activeChatId.removePrefix("direct_").takeIf { it.isNotBlank() && it != currentUid }
                    } else if (activeChatId.contains("_")) {
                        activeChatId.split("_").firstOrNull { it != currentUid }
                    } else {
                        activeChatId.takeIf { it != currentUid }
                    }
                } else null

            com.chroma.studio.ChatStateManager.setActiveChat(
                recipientId = resolvedOtherUid,
                roomId = activeChatId
            )

            if (resolvedOtherUid != null) {
                chatViewModel?.observeUserOnlineStatus(resolvedOtherUid)
            }
            chatViewModel?.observeRoomTyping(activeChatId)
        } else if (effectiveRoomId == null &&
            (activeChatId.isBlank() ||
                com.chroma.studio.ui.components.DynamicIslandManager.currentlyActiveRoomId == activeChatId)
        ) {
            com.chroma.studio.ui.components.DynamicIslandManager.currentlyActiveRoomId = null
        }
    }

    DisposableEffect(effectiveRoomId) {
        onDispose {
            if (effectiveRoomId != null) {
                chatViewModel?.closeChat()
                if (com.chroma.studio.ui.components.DynamicIslandManager.currentlyActiveRoomId == effectiveRoomId) {
                    com.chroma.studio.ui.components.DynamicIslandManager.currentlyActiveRoomId = null
                }
            }
            try { AudioPlayerManager.stop() } catch (_: Exception) {}
            try { AudioRecorderManager.cancelRecording() } catch (_: Exception) {}
        }
    }



    val activeRoom = remember(recentRooms, activeChatId) {

        recentRooms.find { it.id == activeChatId }

    }

    val otherUid = remember(activeRoom, currentUid, activeChatId) {

        if (activeRoom != null && !activeRoom.isGroup) {

            activeRoom.participants.firstOrNull { it != currentUid }

        } else if (!activeChatId.startsWith("group_")) {

            if (activeChatId.contains("_")) {
                activeChatId.split("_").firstOrNull { it != currentUid }
            } else {
                activeChatId.removePrefix("direct_").takeIf { it != currentUid }
            }

        } else null

    }

    val activeRoomPresence = remember(onlineUsersPresence, otherUid) {

        if (otherUid != null) onlineUsersPresence[otherUid] else null

    }

    val otherUserProfileForRoom = remember(otherUid, userProfiles) { otherUid?.let { userProfiles[it] } }
    val canShowOtherPresence = otherUserProfileForRoom?.showOnlineStatus != false
    val isActiveOnline = canShowOtherPresence && (isOtherOnline || (activeRoomPresence?.online == true))

    val activeLastSeen = if (canShowOtherPresence) {
        otherLastSeen?.takeIf { it > 0L }
            ?: activeRoomPresence?.lastOnline?.takeIf { it > 0L }
            ?: otherUserProfileForRoom?.lastSeen?.takeIf { it > 0L }
    } else null

    val activeRoomTyping = remember(typingStatuses, activeChatId, otherUid) {
        val current = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid ?: ""
        val normalized = com.chroma.studio.data.OnlineStatusManager.normalizeRoomId(activeChatId, current, otherUid)
        typingStatuses[activeChatId] ?: typingStatuses[normalized] ?: emptyMap()
    }







    val outboxStatuses by (chatViewModel?.outboxRoomStatuses?.collectAsState() ?: remember { mutableStateOf(emptyMap()) })

    val activeChatBase = remember(activeRoom, activeChatId, currentUid, userProfiles, isActiveOnline, activeLastSeen, activeRoomTyping, mutedChatIds, outboxStatuses) {

        if (activeRoom != null) {

            ChatAdapters.toChatConversation(

                room = activeRoom,

                currentUid = currentUid,

                userProfiles = userProfiles,

                isOnline = isActiveOnline,

                lastSeenTime = activeLastSeen,

                typingMap = activeRoomTyping,

                localOutboxStatus = outboxStatuses[activeRoom.id]

            ).copy(
                isMuted = mutedChatIds.contains(activeRoom.id),
                isBlocked = !activeRoom.isGroup && otherUid != null && blockedUserIds.contains(otherUid)
            )

        } else {

            val resolvedTargetUid = otherUid ?: activeChatId.removePrefix("direct_")
            val otherProfile = userProfiles[resolvedTargetUid]
            val resolvedName = otherProfile?.displayName?.ifBlank { otherProfile.username } ?: ""
            val otherTyping = activeRoomTyping.filterKeys { it != currentUid }
            val fallbackStatusText = if (otherTyping.isNotEmpty()) {
                val firstActivity = otherTyping.values.firstOrNull()
                if (firstActivity == "recording") "recording audio..." else "typing..."
            } else {
                when {
                    isActiveOnline -> "online"
                    activeLastSeen != null && activeLastSeen > 0 -> {
                        com.chroma.studio.data.OnlineStatusManager.formatWhatsAppLastSeen(activeLastSeen)
                    }
                    else -> "Offline"
                }
            }

            ChatConversation(
                id = activeChatId,
                name = resolvedName,
                type = "direct",
                avatar = otherProfile?.avatarUrl ?: "",
                online = isActiveOnline,
                statusText = fallbackStatusText,
                phone = "",
                bio = otherProfile?.bio ?: "",
                unreadCount = 0,
                pinnedMessage = null,
                isMuted = mutedChatIds.contains(activeChatId),
                isBlocked = blockedUserIds.contains(resolvedTargetUid),
                isVerified = otherProfile?.verified == true,
                verifiedTone = otherProfile?.verifiedTone,
                otherUserId = resolvedTargetUid.takeIf { it.isNotBlank() },
                participantUids = listOfNotNull(
                    currentUid.takeIf { it.isNotBlank() },
                    resolvedTargetUid.takeIf { it.isNotBlank() }
                ),
                messages = emptyList()
            )

        }

    }



    val baseConversationList = remember(
        recentRooms,
        userProfiles,
        onlineUsersPresence,
        typingStatuses,
        mutedChatIds,
        blockedUserIds,
        outboxStatuses,
        currentUid
    ) {
        mapRoomsToConversations(
            rooms = recentRooms,
            currentUid = currentUid,
            userProfiles = userProfiles,
            onlineUsersPresence = onlineUsersPresence,
            typingStatuses = typingStatuses,
            mutedChatIds = mutedChatIds,
            blockedUserIds = blockedUserIds,
            outboxStatuses = outboxStatuses,
            forceArchived = false
        )
    }

    val archivedConversations = remember(
        archivedRooms,
        userProfiles,
        onlineUsersPresence,
        typingStatuses,
        mutedChatIds,
        blockedUserIds,
        outboxStatuses,
        currentUid
    ) {
        mapRoomsToConversations(
            rooms = archivedRooms,
            currentUid = currentUid,
            userProfiles = userProfiles,
            onlineUsersPresence = onlineUsersPresence,
            typingStatuses = typingStatuses,
            mutedChatIds = mutedChatIds,
            blockedUserIds = blockedUserIds,
            outboxStatuses = outboxStatuses,
            forceArchived = true
        )
    }

    var chats by remember(baseConversationList, isInsideChat, activeChatBase) {
        mutableStateOf(
            if (isInsideChat) {
                if (baseConversationList.any { it.id == activeChatBase.id }) {
                    baseConversationList.map { if (it.id == activeChatBase.id) activeChatBase else it }
                } else {
                    listOf(activeChatBase)
                }
            } else {
                baseConversationList
            }
        )
    }



    // Server Messages

    val locallyOpenedViewOnceIds = remember(currentUid, activeChatId) { mutableStateMapOf<String, Long>() }

    val rawMessages by (chatViewModel?.currentMessages?.collectAsState() ?: remember { mutableStateOf(emptyList()) })

    val liveMessages = remember(rawMessages, userProfiles, currentUid, isOtherOnline, isActiveOnline, activeRoom?.participants, activeRoom?.isGroup, locallyOpenedViewOnceIds.size) {

        if (rawMessages.isNotEmpty()) {

            val rawMap = rawMessages.associateBy { it.id }
            val groupMembers = if (activeRoom?.isGroup == true) activeRoom.participants else emptyList()

            rawMessages.reversed().map { msg ->

                val uiMsg = ChatAdapters.toDisplayMessage(
                    msg = msg,
                    currentUid = currentUid,
                    userProfiles = userProfiles,
                    allMessagesMap = rawMap,
                    isOtherOnline = isActiveOnline,
                    groupParticipants = groupMembers
                )
                val localOpenedTs = locallyOpenedViewOnceIds[uiMsg.id]
                if (uiMsg.viewOnce && currentUid.isNotBlank() && uiMsg.senderId != currentUid && localOpenedTs != null && !uiMsg.viewedOnceBy.containsKey(currentUid)) {
                    uiMsg.copy(
                        viewedOnceBy = uiMsg.viewedOnceBy + (currentUid to localOpenedTs),
                        text = null
                    )
                } else {
                    uiMsg
                }

            }

        } else null

    }



    // Windowed Viewport Pagination (Only load showing parts messages & files to avoid overload crashing)

    var visibleMessageCount by remember(activeChatId) { mutableIntStateOf(25) }

    var previousMessageCount by remember(activeChatId) { mutableIntStateOf(0) }

    var isInitialScrollDone by remember(activeChatId) { mutableStateOf(false) }

    var lastBottomMessageId by remember(activeChatId) { mutableStateOf<String?>(null) }

    var highlightedMessageId by remember(activeChatId) { mutableStateOf<String?>(null) }



    val localChatMessages = remember(chats, activeChatId) {

        chats.find { it.id == activeChatId }?.messages ?: emptyList()

    }



    val allMessages = remember(liveMessages, isInsideChat, localChatMessages, activeChatBase.messages) {

        val rawList = if (liveMessages != null && isInsideChat && chatViewModel != null) {

            val serverIds = liveMessages.map { it.id }.toSet()

            val pendingLocal = localChatMessages.filter { it.id !in serverIds && !it.id.startsWith("last_") }

            (liveMessages + pendingLocal).distinctBy { it.id }

        } else if (localChatMessages.isNotEmpty()) {

            localChatMessages.filter { !it.id.startsWith("last_") }.distinctBy { it.id }

        } else {

            activeChatBase.messages.filter { !it.id.startsWith("last_") }.distinctBy { it.id }

        }

        groupContinuousMediaMessages(rawList).distinctBy { it.id }

    }



    // Only slice the latest `visibleMessageCount` messages for rendering

    val displayedMessages = remember(allMessages, visibleMessageCount) {

        if (allMessages.size <= visibleMessageCount) allMessages

        else allMessages.takeLast(visibleMessageCount)

    }



    val activeChat = remember(activeChatBase, displayedMessages) {

        activeChatBase.copy(messages = displayedMessages)

    }

    val draftsByRoom by (chatViewModel?.draftsByRoom?.collectAsState() ?: remember { mutableStateOf(emptyMap()) })
    var isUnreadBannerDismissed by remember(activeChatId) { mutableStateOf(false) }
    val unreadMessageThreshold = remember(activeChatId, isUnreadBannerDismissed) {
        if (isUnreadBannerDismissed) 0 else activeChatBase.unreadCount
    }



    // Scroll-up trigger to load older messages seamlessly (visual top sits at tail of reverseLayout = true)

    val shouldLoadOlderMessages by remember {

        derivedStateOf {

            if (!isInsideChat || !isInitialScrollDone) return@derivedStateOf false

            val info = listState.layoutInfo
            val lastVisibleIdx = info.visibleItemsInfo.lastOrNull()?.index ?: 0

            com.chroma.studio.chat.ui.components.ChatMessageListCoordinates.shouldLoadOlderMessages(
                lastVisibleIndex = lastVisibleIdx,
                totalItemsCount = info.totalItemsCount,
                totalMessagesCount = allMessages.size,
                visibleMessagesCount = visibleMessageCount,
                hasViewModel = chatViewModel != null
            )

        }

    }



    LaunchedEffect(shouldLoadOlderMessages) {

        if (shouldLoadOlderMessages) {

            if (visibleMessageCount < allMessages.size) {

                // With reverseLayout = true, appending older items to tail leaves bottom scroll untouched (zero jump).
                visibleMessageCount = (visibleMessageCount + 25).coerceAtMost(allMessages.size)

            } else {

                chatViewModel?.loadMoreMessages()

            }

        }

    }



    // Screen State

    var isProfileSettingsOpen by remember { mutableStateOf(false) }



    // Wallpaper & Appearance Styles (Persisted via SharedPreferences)

    var currentWallpaper by remember { mutableStateOf(settingsManager.wallpaperType) }

    var currentWallpaperDimming by remember { mutableFloatStateOf(settingsManager.wallpaperDimming) }

    var currentCustomWallpaperUri by remember { mutableStateOf(settingsManager.customWallpaperUri) }

    var isWallpaperPickerOpen by remember { mutableStateOf(false) }

    var currentBubbleStyle by remember { mutableStateOf(settingsManager.bubbleStyle) }

    var currentGlobeStyle by remember { mutableStateOf(settingsManager.globeStyle) }

    var currentCustomCorners by remember { mutableStateOf(settingsManager.customCorners) }

    var currentAnimationStyle by remember { mutableStateOf(settingsManager.animationStyle) }

    var isAppearanceModalOpen by remember { mutableStateOf(false) }
    var appearanceInitialSubScreen by remember { mutableStateOf(AppearanceSubScreen.MAIN) }



    // Instant bottom snap on open (ALWAYS snaps to the latest/last message instead of the first message)

    // Smooth scroll ONLY on newly received/sent messages at the bottom

    LaunchedEffect(activeChatId, isInsideChat) {

        if (isInsideChat) {

            isInitialScrollDone = false

            previousMessageCount = 0

            lastBottomMessageId = null

        }

    }



    LaunchedEffect(activeChat.messages, isInsideChat) {

        if (isInsideChat && activeChat.messages.isNotEmpty()) {

            val currentLatestId = activeChat.messages.lastOrNull()?.id

            val sizeDiff = activeChat.messages.size - previousMessageCount

            val isNearBottom = listState.firstVisibleItemIndex <= 3



            try {

                if (!isInitialScrollDone) {

                    // Under reverseLayout = true, index 0 is anchored flush above the input bar.

                    listState.scrollToItem(0)

                    isInitialScrollDone = true

                    lastBottomMessageId = currentLatestId

                } else if (currentLatestId != null && currentLatestId != lastBottomMessageId) {

                    // Auto-scroll ONLY when a genuinely new latest message arrives at the bottom

                    val lastMsg = activeChat.messages.last()

                    val isOutgoing = lastMsg.senderId == currentUser.id



                    if (isOutgoing || isNearBottom || sizeDiff > 1 && !listState.canScrollBackward) {

                        if (listState.firstVisibleItemIndex > 12) {

                            listState.scrollToItem(6)

                        }

                        listState.animateScrollToItem(0)

                    }

                    lastBottomMessageId = currentLatestId

                }

            } catch (e: Exception) {

                // Safeguard against any layout race condition during rapid compose measurement

            }

            previousMessageCount = activeChat.messages.size

        }

    }



    val imeVisible = WindowInsets.isImeVisible

    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val isListDragged by listState.interactionSource.collectIsDraggedAsState()

    LaunchedEffect(isListDragged) {
        if (isListDragged && imeVisible) {
            keyboardController?.hide()
            focusManager.clearFocus()
        }
    }



    // In-Chat Search

    var isSearchInsideOpen by remember { mutableStateOf(false) }

    var searchInsideQuery by remember { mutableStateOf("") }

    var currentSearchMatchIndex by remember { mutableStateOf(0) }

    var searchHighlightedMessageId by remember { mutableStateOf<String?>(null) }



    // Input & Reply & Edit

    var inputText by remember(activeChatId) {
        mutableStateOf(chatViewModel?.getDraft(activeChatId).orEmpty())
    }

    var activeReplyQuote by remember(activeChatId) { mutableStateOf<ReplyQuote?>(null) }

    var editingMessageId by remember(activeChatId) { mutableStateOf<String?>(null) }

    var editingOriginalText by remember(activeChatId) { mutableStateOf<String?>(null) }



    // Long-Press & Pinning & Forward States

    var pinnedChatIds by remember { mutableStateOf(setOf<String>()) }

    var starredMessageIds by remember { mutableStateOf(setOf<String>()) }

    var selectedMessageForContextMenu by remember { mutableStateOf<ChatMessage?>(null) }

    var selectedMessageForInfo by remember { mutableStateOf<ChatMessage?>(null) }

    var messageToForward by remember { mutableStateOf<ChatMessage?>(null) }
    val chatSecurityPrefs = remember {
        context.getSharedPreferences("chroma_chat_security_prefs", android.content.Context.MODE_PRIVATE)
    }
    var lockedChatIds by remember {
        mutableStateOf<Set<String>>(
            chatSecurityPrefs.getStringSet("locked_chat_ids", emptySet())?.toSet() ?: emptySet()
        )
    }
    var unlockedChatSessionIds by remember(currentUid) { mutableStateOf<Set<String>>(emptySet()) }

    // Keep prefs in sync if ProfileSettingsScreen updates locked chats
    DisposableEffect(chatSecurityPrefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { prefs, key ->
            when (key) {
                "locked_chat_ids" -> {
                    lockedChatIds = prefs.getStringSet("locked_chat_ids", emptySet())?.toSet() ?: emptySet()
                }
            }
        }
        chatSecurityPrefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { chatSecurityPrefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    // Re-lock all unlocked conversations when app moves to background,
    // and mark visible incoming messages as read only when returning to foreground on an active chat.
    val chatLifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    DisposableEffect(chatLifecycleOwner, isInsideChat, activeChatId) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP && !com.chroma.studio.chat.util.BiometricHelper.isPromptShowing) {
                unlockedChatSessionIds = emptySet()
            } else if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME && isInsideChat && !activeChatId.isNullOrBlank()) {
                chatViewModel?.markActiveRoomReadIfVisible(activeChatId)
            }
        }
        chatLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { chatLifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var activePollForDetails by remember { mutableStateOf<PollData?>(null) }

    var isEmojiReactionPickerOpen by remember { mutableStateOf(false) }

    var messageForEmojiPicker by remember { mutableStateOf<ChatMessage?>(null) }

    val selectedMessageIds = remember(activeChatId) { mutableStateListOf<String>() }

    var explicitSelectionMode by remember(activeChatId) { mutableStateOf(false) }

    val isMessageSelectionMode = explicitSelectionMode || selectedMessageIds.isNotEmpty()

    fun clearMessageSelection() {
        selectedMessageIds.clear()
        explicitSelectionMode = false
    }

    var isSharedGalleryOpen by remember { mutableStateOf(false) }



    // Apple iOS Popup Dialog States

    var showClearChatDialog by remember { mutableStateOf(false) }

    var showBlockUserDialog by remember { mutableStateOf(false) }

    var showReportUserDialog by remember { mutableStateOf(false) }

    var messagePendingReport by remember { mutableStateOf<ChatMessage?>(null) }



    // Island Notifications & Dynamic Island HUD System

    var islandNotification by remember { mutableStateOf<IslandNotification?>(null) }



    fun showIsland(title: String, subtitle: String? = null, type: IslandType = IslandType.SUCCESS) {

        val notif = IslandNotification(title = title, subtitle = subtitle, type = type)

        islandNotification = notif

        coroutineScope.launch {

            delay(2800)

            if (islandNotification == notif) islandNotification = null

        }

    }



    fun showToast(msg: String) {

        // Suppress toasts for routine actions (sends, likes, reactions) to keep the experience calm and clean

        if (msg == "Message sent" || msg == "Liked" || msg.startsWith("Reacted") || msg.startsWith("Photo sent") || msg.startsWith("Voice note sent") || msg.startsWith("Voice recording canceled") || msg.startsWith("Interactive poll posted") || msg.startsWith("Replying to") || msg.contains("Reply", ignoreCase = true)) {

            return

        }

        val islandType = when {

            msg.contains("fail", ignoreCase = true) || msg.contains("error", ignoreCase = true) || msg.contains("deleted", ignoreCase = true) -> IslandType.ERROR

            msg.contains("block", ignoreCase = true) || msg.contains("warn", ignoreCase = true) || msg.contains("mute", ignoreCase = true) -> IslandType.WARNING

            msg.contains("copied", ignoreCase = true) || msg.contains("pinned", ignoreCase = true) || msg.contains("saved", ignoreCase = true) -> IslandType.SUCCESS

            else -> IslandType.INFO

        }

        showIsland(title = msg, type = islandType)

    }

    fun persistLockedChats(next: Set<String>) {
        lockedChatIds = next
        chatSecurityPrefs.edit().putStringSet("locked_chat_ids", HashSet(next)).apply()
    }

    fun runBiometricProtected(
        title: String,
        subtitle: String,
        onSuccess: () -> Unit
    ) {
        val activity = context.findActivity()
        if (activity == null) {
            showToast("Biometric authentication unavailable on this screen")
            return
        }
        if (com.chroma.studio.chat.util.BiometricHelper.isPromptShowing) return
        com.chroma.studio.chat.util.BiometricHelper.authenticate(
            activity = activity,
            title = title,
            subtitle = subtitle,
            onSuccess = onSuccess,
            onCancel = { /* User cancelled — leave lock state unchanged */ },
            onError = { err -> showToast(err) }
        )
    }

    fun toggleLockForChats(chatIds: List<String>, singleChatName: String? = null) {
        if (chatIds.isEmpty()) return
        val idSet = chatIds.toSet()
        val allLocked = idSet.all { it in lockedChatIds }
        if (allLocked) {
            val title = if (singleChatName != null) "Unlock $singleChatName" else "Unlock Chats"
            runBiometricProtected(
                title = title,
                subtitle = "Verify your identity to remove chat lock"
            ) {
                persistLockedChats(lockedChatIds - idSet)
                unlockedChatSessionIds = unlockedChatSessionIds - idSet
                showToast(
                    if (singleChatName != null) "Biometric lock removed from $singleChatName"
                    else "Biometric lock removed from ${chatIds.size} chat(s)"
                )
            }
        } else {
            val title = if (singleChatName != null) "Lock $singleChatName" else "Biometric Chat Lock"
            runBiometricProtected(
                title = title,
                subtitle = "Verify your identity to lock ${if (chatIds.size == 1) "this chat" else "${chatIds.size} chats"}"
            ) {
                persistLockedChats(lockedChatIds + idSet)
                unlockedChatSessionIds = unlockedChatSessionIds - idSet
                showToast(
                    if (singleChatName != null) "$singleChatName locked with Biometrics"
                    else "${chatIds.size} chat(s) locked with Biometrics"
                )
            }
        }
    }

    fun requireUnlockIfLocked(
        chat: ChatConversation,
        actionLabel: String,
        onAuthorized: () -> Unit
    ) {
        if (chat.id !in lockedChatIds) {
            onAuthorized()
            return
        }
        runBiometricProtected(
            title = "Unlock ${chat.name}",
            subtitle = "Verify your identity to $actionLabel",
            onSuccess = onAuthorized
        )
    }



    // Real Audio Recorder & Amplitude Engine

    var isVoiceRecording by remember { mutableStateOf(false) }

    val recorderDuration by AudioRecorderManager.durationSec.collectAsState()

    val recorderAmplitude by AudioRecorderManager.currentAmplitude.collectAsState()

    var voiceStatusText by remember { mutableStateOf("Listening...") }



    // Speech Recognition & Dictation Engine

    var isDictating by remember { mutableStateOf(false) }

    val dictationRms by SpeechRecognitionManager.speechRms.collectAsState()



    // Permission & Media State

    var permissionToExplain by remember { mutableStateOf<PermissionRequestType?>(null) }

    var isGalleryPickerOpen by remember { mutableStateOf(false) }

    var isFileManagerOpen by remember { mutableStateOf(false) }

    var isIosCameraOpen by remember { mutableStateOf(false) }

    var pendingCameraPhotoUri by remember { mutableStateOf<Uri?>(null) }



    fun sendCapturedPhoto(uri: Uri, caption: String?, viewOnce: Boolean = false) {
        val replyQuoteSnapshot = activeReplyQuote
        val photoMsg = ChatMessage(
            id = "m_${System.currentTimeMillis()}",
            senderId = currentUser.id,
            senderName = currentUser.name,
            mediaType = "image",
            localUri = uri.toString(),
            mediaUrl = uri.toString(),
            text = caption?.takeIf { it.isNotBlank() },
            time = getCurrentTimeFormatted(),
            status = "pending",
            replyTo = replyQuoteSnapshot,
            viewOnce = viewOnce
        )
        activeReplyQuote = null
        if (chatViewModel == null || activeChatId.startsWith("mock_")) {
            chats = chats.map { if (it.id == activeChatId) it.copy(messages = it.messages + photoMsg) else it }
        } else {
            chatViewModel.sendMediaUri(
                context = context,
                uri = uri,
                caption = caption ?: "",
                replyToMessageId = replyQuoteSnapshot?.messageId,
                explicitMessageType = "image",
                viewOnce = viewOnce
            )
        }
        SoundManager.playSend()
        showToast(if (viewOnce) "Sending view once photo…" else "Sending photo…")
    }

    fun sendStickerMessage(sticker: StickerItem) {
        val replyQuoteSnapshot = activeReplyQuote
        val sMsg = ChatMessage(
            id = "m_${System.currentTimeMillis()}",
            senderId = currentUser.id,
            senderName = currentUser.name,
            mediaType = "sticker",
            localUri = sticker.uri,
            mediaUrl = sticker.uri,
            text = null,
            time = getCurrentTimeFormatted(),
            status = "pending",
            replyTo = replyQuoteSnapshot
        )
        if (chatViewModel == null || activeChatId.startsWith("mock_")) {
            chats = chats.map { if (it.id == activeChatId) it.copy(messages = it.messages + sMsg) else it }
        }
        activeReplyQuote = null
        coroutineScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val u = Uri.parse(sticker.uri)
                val bytes = context.contentResolver.openInputStream(u)?.use { it.readBytes() }
                if (bytes != null && chatViewModel != null && !activeChatId.startsWith("mock_")) {
                    chatViewModel.sendMediaMessage(bytes, "png", "", replyToMessageId = replyQuoteSnapshot?.messageId, localPreviewUri = sticker.uri, explicitMessageType = "sticker")
                }
            } catch (e: Exception) {
                android.util.Log.e("ChatScreen", "Failed to upload sticker", e)
            }
        }
        SoundManager.playSend()
        showToast("Sticker sent ✨")
    }

    fun sendCapturedVideo(uri: Uri, caption: String?, viewOnce: Boolean = false) {
        val replyQuoteSnapshot = activeReplyQuote
        val videoMsg = ChatMessage(
            id = "m_${System.currentTimeMillis()}",
            senderId = currentUser.id,
            senderName = currentUser.name,
            mediaType = "video",
            localUri = uri.toString(),
            mediaUrl = uri.toString(),
            text = caption?.takeIf { it.isNotBlank() },
            time = getCurrentTimeFormatted(),
            status = "pending",
            replyTo = replyQuoteSnapshot,
            viewOnce = viewOnce
        )
        activeReplyQuote = null
        if (chatViewModel == null || activeChatId.startsWith("mock_")) {
            chats = chats.map { if (it.id == activeChatId) it.copy(messages = it.messages + videoMsg) else it }
        } else {
            chatViewModel.sendMediaUri(
                context = context,
                uri = uri,
                caption = caption ?: "",
                replyToMessageId = replyQuoteSnapshot?.messageId,
                explicitMessageType = "video",
                viewOnce = viewOnce
            )
        }
        SoundManager.playSend()
        showToast(if (viewOnce) "Sending view once video…" else "Sending video…")
    }



    val audioPermissionLauncher = rememberLauncherForActivityResult(

        ActivityResultContracts.RequestPermission()

    ) { isGranted ->

        if (isGranted) {

            val started = AudioRecorderManager.startRecording(context)

            if (started) {

                isVoiceRecording = true

                if (chatViewModel != null && !activeChatId.startsWith("mock_")) {

                    chatViewModel.setRecordingStatus(true, roomIdOverride = activeChatId)

                }

                SoundManager.playReaction()

            }

        } else {

            showIsland("Microphone access needed", null, IslandType.WARNING)

        }

    }



    val cameraPermissionLauncher = rememberLauncherForActivityResult(

        ActivityResultContracts.RequestPermission()

    ) { isGranted ->

        if (isGranted) {

            isIosCameraOpen = true

        } else {

            showIsland("Camera access needed", null, IslandType.WARNING)

        }

    }



    var pendingPlayPhotoPickerUris by remember { mutableStateOf<List<Uri>?>(null) }

    val playPhotoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            pendingPlayPhotoPickerUris = uris
        }
    }

    val mediaPermissionLauncher = rememberLauncherForActivityResult(

        ActivityResultContracts.RequestMultiplePermissions()

    ) { map ->

        if (map.values.any { it }) {

            isGalleryPickerOpen = true

        } else {

            showIsland("Photo library access needed", null, IslandType.WARNING)

        }

    }



    val speechPermissionLauncher = rememberLauncherForActivityResult(

        ActivityResultContracts.RequestPermission()

    ) { isGranted ->

        if (isGranted) {

            isDictating = true

            SpeechRecognitionManager.startListening(

                context = context,

                onLivePartial = { inputText = it },

                onFinalResult = {

                    inputText = it

                    isDictating = false

                    SoundManager.playReaction()

                }

            )

        } else {

            showIsland("Microphone access needed for dictation", null, IslandType.WARNING)

        }

    }



    fun startVoiceRecording() {

        if (PermissionHelper.hasAudioPermission(context)) {

            val started = AudioRecorderManager.startRecording(context)

            if (started) {

                isVoiceRecording = true

                if (chatViewModel != null && !activeChatId.startsWith("mock_")) {

                    chatViewModel.setRecordingStatus(true, roomIdOverride = activeChatId)

                }

                SoundManager.playReaction()

            }

        } else {

            audioPermissionLauncher.launch(PermissionHelper.RECORD_AUDIO_PERMISSION)

        }

    }



    fun finishVoiceRecording() {

        val recResult = AudioRecorderManager.stopRecording()

        if (chatViewModel != null && !activeChatId.startsWith("mock_")) {

            chatViewModel.setRecordingStatus(false, roomIdOverride = activeChatId)

        }

        val duration = recResult?.durationSeconds ?: if (recorderDuration < 2) 3 else recorderDuration

        val replyQuoteSnapshot = activeReplyQuote

        val newVoiceMsg = ChatMessage(

            id = "m_${System.currentTimeMillis()}",

            senderId = currentUser.id,

            senderName = currentUser.name,

            mediaType = "voice",

            localUri = recResult?.file?.absolutePath,

            voiceDuration = duration,

            waveformSamples = recResult?.waveformSamples ?: emptyList(),

            text = "",

            time = getCurrentTimeFormatted(),

            status = "pending",

            replyTo = replyQuoteSnapshot

        )

        if (chatViewModel == null || activeChatId.startsWith("mock_")) {

            chats = chats.map { if (it.id == activeChatId) it.copy(messages = it.messages + newVoiceMsg) else it }

        }

        isVoiceRecording = false

        activeReplyQuote = null

        SoundManager.playSend()

        showToast("Voice note sent ✨")



        if (recResult?.file != null && recResult.file.exists() && chatViewModel != null && !activeChatId.startsWith("mock_")) {

            try {

                val audioBytes = recResult.file.readBytes()

                chatViewModel.sendAudioMessage(audioBytes, duration, replyToMessageId = replyQuoteSnapshot?.messageId, localAudioPath = recResult.file.absolutePath)

            } catch (e: Exception) {}

        }

    }



    fun cancelVoiceRecording() {

        AudioRecorderManager.cancelRecording()

        if (chatViewModel != null && !activeChatId.startsWith("mock_")) {

            chatViewModel.setRecordingStatus(false, roomIdOverride = activeChatId)

        }

        isVoiceRecording = false

        showToast("Voice recording canceled")

    }



    fun launchCamera() {

        if (PermissionHelper.hasCameraPermission(context)) {

            isIosCameraOpen = true

        } else {

            cameraPermissionLauncher.launch(PermissionHelper.CAMERA_PERMISSION)

        }

    }



    fun launchGallery() {

        if (PermissionHelper.usesSystemPhotoPicker()) {

            playPhotoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
            )

        } else if (PermissionHelper.hasMediaPermission(context)) {

            isGalleryPickerOpen = true

        } else {

            mediaPermissionLauncher.launch(PermissionHelper.getMediaPermissions())

        }

    }



    fun toggleDictation() {

        if (isDictating) {

            SpeechRecognitionManager.stopListening()

            isDictating = false

        } else {

            if (PermissionHelper.hasAudioPermission(context)) {

                isDictating = true

                SpeechRecognitionManager.startListening(

                    context = context,

                    onLivePartial = { inputText = it },

                    onFinalResult = {

                        inputText = it

                        isDictating = false

                        SoundManager.playReaction()

                    }

                )

            } else {

                permissionToExplain = PermissionRequestType.SPEECH

            }

        }

    }



    // Calling State
    var isCallBannerActive by remember { mutableStateOf(false) }
    var isFullCallModalOpen by remember { mutableStateOf(false) }
    var activeCallType by remember { mutableStateOf("Audio Call") }
    var callDurationSeconds by remember { mutableIntStateOf(0) }

    val defaultCallState = remember { kotlinx.coroutines.flow.MutableStateFlow(CallState.IDLE) }
    val rtcCallState by (chatViewModel?.callState ?: defaultCallState).collectAsState()
    val defaultDuration = remember { kotlinx.coroutines.flow.MutableStateFlow(0) }
    val rtcDuration by (chatViewModel?.callDurationSec ?: defaultDuration).collectAsState()

    LaunchedEffect(rtcCallState) {
        when (rtcCallState) {
            CallState.CALLING, CallState.ACTIVE -> {
                val activeCall = chatViewModel?.activeCall?.value
                if (activeCall != null) {
                    activeCallType = if (activeCall.isVideo) "Video Call" else "Audio Call"
                }
                // Full-screen Apple Call UI is hosted globally in HomeActivity for both incoming & outgoing calls
                isCallBannerActive = false
                isFullCallModalOpen = false
            }
            CallState.ENDED, CallState.IDLE -> {
                isCallBannerActive = false
                isFullCallModalOpen = false
            }
            else -> {}
        }
    }
    LaunchedEffect(rtcDuration) {
        if (rtcDuration > 0) {
            callDurationSeconds = rtcDuration
        }
    }
    LaunchedEffect(currentUid) {
        if (currentUid.isNotBlank()) {
            chatViewModel?.initializeCallManager(context)
        }
    }

    val callActions = com.chroma.studio.chat.ui.components.rememberChatCallActions(
        context = context,
        chatViewModel = chatViewModel,
        currentUid = currentUid,
        activeChatId = activeChatId,
        showToast = { showToast(it) },
        showIsland = { title, desc, type -> showIsland(title, desc, type) },
        onCallUiOpened = { callType ->
            activeCallType = callType
            isCallBannerActive = false
            isFullCallModalOpen = false
            callDurationSeconds = 0
        }
    )

    val pendingNotifCallBack by com.chroma.studio.ChatStateManager.pendingCallBack.collectAsState()
    LaunchedEffect(pendingNotifCallBack, activeChatId, activeChatBase.id, currentUid) {
        val req = pendingNotifCallBack ?: return@LaunchedEffect
        val matchesRoom = req.roomId.isBlank() || activeChatId == req.roomId || activeChatBase.id == req.roomId
        if (!matchesRoom || currentUid.isBlank()) return@LaunchedEffect
        com.chroma.studio.ChatStateManager.consumeNotificationCallBack() ?: return@LaunchedEffect
        val resolvedPeerId = req.peerId.ifBlank {
            activeChatBase.otherUserId
                ?: activeChatBase.participantUids.firstOrNull { it != currentUid }
                ?: req.roomId.split("_").firstOrNull { it.isNotBlank() && it != currentUid }
                ?: ""
        }
        val targetChat = if (activeChatBase.id == req.roomId && (!activeChatBase.otherUserId.isNullOrBlank() || resolvedPeerId.isNotBlank())) {
            if (activeChatBase.otherUserId.isNullOrBlank()) activeChatBase.copy(otherUserId = resolvedPeerId) else activeChatBase
        } else {
            val profile = if (resolvedPeerId.isNotBlank()) chatViewModel?.getUserProfile(resolvedPeerId) else null
            activeChatBase.copy(
                id = req.roomId.ifBlank { activeChatId },
                otherUserId = resolvedPeerId.ifBlank { null },
                participantUids = listOfNotNull(
                    currentUid.takeIf { it.isNotBlank() },
                    resolvedPeerId.takeIf { it.isNotBlank() }
                ),
                name = profile?.displayName?.ifBlank { null } ?: activeChatBase.name,
                avatar = profile?.avatarUrl?.ifBlank { null } ?: activeChatBase.avatar
            )
        }
        callActions.startCall(targetChat, req.isVideo)
    }



    // Modals

    var isContactDrawerOpen by remember { mutableStateOf(false) }

    var activeStoryViewer by remember { mutableStateOf<Story?>(null) }

    var isStoryEditorOpen by remember { mutableStateOf(false) }

    var isStoryAnalyticsOpen by remember { mutableStateOf(false) }

    var storyForAnalytics by remember { mutableStateOf<Story?>(null) }

    var isNewMessageModalOpen by remember { mutableStateOf(false) }

    var isCreateGroupModalOpen by remember { mutableStateOf(false) }

    var isPollCreatorOpen by remember { mutableStateOf(false) }

    var previewLightboxImage by remember { mutableStateOf<String?>(null) }

    var previewLightboxList by remember { mutableStateOf<List<String>>(emptyList()) }

    var previewLightboxIndex by remember { mutableIntStateOf(0) }

    var activeViewOnceMessage by remember { mutableStateOf<ChatMessage?>(null) }

    var sendAsViewOnce by remember { mutableStateOf(false) }

    var messagePendingDelete by remember { mutableStateOf<ChatMessage?>(null) }

    var showDeleteSelectedMessagesConfirm by remember { mutableStateOf(false) }



    val shouldHideBottomNav = isInsideChat ||

        isAppearanceModalOpen ||

        isProfileSettingsOpen ||

        activeStoryViewer != null ||

        isStoryEditorOpen ||

        isWallpaperPickerOpen ||

        isSharedGalleryOpen ||

        isStoryAnalyticsOpen ||

        isContactDrawerOpen ||

        isFullCallModalOpen ||
        showStoryCreationSheet ||
        showStoryGalleryPicker ||
        editingStoryImageUri != null ||
        showShareStoryAudienceSheet ||
        showOnlyFriendsManagementSheet ||
        isStickerPickerOpen ||
        isStickerStudioOpen ||
        isFlashVideoPickerOpen ||
        isMusicPickerOpen ||
        isLocationPickerOpen ||
        isScheduleMessageDialogOpen ||
        showStoryViewer ||
        editingChatPhotoUris != null ||
        isGalleryPickerOpen ||
        previewLightboxImage != null



    LaunchedEffect(shouldHideBottomNav) {

        onInsideChatChange?.invoke(shouldHideBottomNav)

    }



    // Typing Simulation State

    var isTyping by remember { mutableStateOf(false) }



    // Call Timer Loop

    LaunchedEffect(isCallBannerActive) {

        if (isCallBannerActive) {

            callDurationSeconds = 0

            while (isCallBannerActive) {

                delay(1000)

                callDurationSeconds++

            }

        }

    }







    // Send Message Handler

    fun handleSendMessage() {

        val trimmed = inputText.trim().take(MAX_MESSAGE_CHARACTERS)

        if (trimmed.isEmpty()) return

        if (activeChat.type == "group") {
            if (activeChat.participantUids.isNotEmpty() && !activeChat.participantUids.contains(currentUser.id)) {
                showToast("You are no longer a participant in this group")
                return
            }
            val isUserAdmin = activeChat.admins.contains(currentUser.id) || activeChat.members?.any { it.id == currentUser.id && it.role.contains("Admin", ignoreCase = true) } == true
            if (activeChat.onlyAdminsCanPost && !isUserAdmin) {
                showToast("Only admins can send messages to this group")
                return
            }
        }

        if (activeChat.isBlocked) {

            showToast("Cannot send message to blocked contact")

            return

        }



        if (editingMessageId != null) {

            val eId = editingMessageId!!

            if (chatViewModel != null && !activeChatId.startsWith("mock_")) {

                chatViewModel.editMessage(eId, trimmed)

            } else {

                chats = chats.map { c ->

                    if (c.id == activeChatId) {

                        c.copy(

                            messages = c.messages.map { m ->

                                if (m.id == eId) m.copy(text = trimmed, isEdited = true) else m

                            }

                        )

                    } else c

                }

            }

            editingMessageId = null
            editingOriginalText = null

            inputText = chatViewModel?.getDraft(activeChatId).orEmpty()

            activeReplyQuote = null

            showToast("Message updated")

            return

        }



        val newMsg = ChatMessage(

            id = "m_${System.currentTimeMillis()}",

            senderId = currentUser.id,

            senderName = currentUser.name,

            text = trimmed,

            time = getCurrentTimeFormatted(),

            status = "pending",

            replyTo = activeReplyQuote,

            fontStyle = null

        )



        if (chatViewModel == null || activeChatId.startsWith("mock_")) {

            chats = chats.map { c ->

                if (c.id == activeChatId) c.copy(messages = c.messages + newMsg) else c

            }

        }



        if (chatViewModel != null && !activeChatId.startsWith("mock_")) {

            chatViewModel.setTypingStatus(false)

        }



        val isTargetBlocked = activeChat.isBlocked || (activeChat.otherUserId != null && activeChat.otherUserId in blockedUserIds)
        if (isTargetBlocked) {
            showToast("Cannot send message to blocked contact")
            return
        }

        val replyMessageId = activeReplyQuote?.messageId

        if (chatViewModel != null && !activeChatId.startsWith("mock_")) {

            chatViewModel.sendMessage(trimmed, replyToMessageId = replyMessageId, fontStyle = null)

        }



        inputText = ""
        if (chatViewModel != null && !activeChatId.startsWith("mock_")) {
            chatViewModel.saveDraft(activeChatId, "")
        }

        activeReplyQuote = null

        SoundManager.playSend()

        showToast("Message sent")



        coroutineScope.launch {
            kotlinx.coroutines.delay(24)
            if (listState.firstVisibleItemIndex > 12) {
                listState.scrollToItem(6)
            }
            listState.animateScrollToItem(0)
        }

    }



    val isAnyModalOrSubscreenOpen = messagePendingDelete != null ||
        showDeleteSelectedMessagesConfirm ||
        isNewMessageModalOpen ||

        isMessageSelectionMode ||

        previewLightboxImage != null ||

        activeStoryViewer != null ||

        isStoryEditorOpen ||

        isStoryAnalyticsOpen ||

        isAppearanceModalOpen ||

        isProfileSettingsOpen ||

        isWallpaperPickerOpen ||

        isSharedGalleryOpen ||

        isContactDrawerOpen ||

        isFullCallModalOpen ||
        showStoryCreationSheet ||
        showStoryGalleryPicker ||
        editingStoryImageUri != null ||
        showShareStoryAudienceSheet ||
        showOnlyFriendsManagementSheet ||
        showStoryViewer ||
        editingChatPhotoUris != null ||
        isGalleryPickerOpen ||
        isInsideChat ||

        effectiveRoomId != null



    BackHandler(enabled = isAnyModalOrSubscreenOpen) {
        when {
            showDeleteSelectedMessagesConfirm -> showDeleteSelectedMessagesConfirm = false
            messagePendingDelete != null -> messagePendingDelete = null
            showOnlyFriendsManagementSheet -> showOnlyFriendsManagementSheet = false
            isStickerStudioOpen -> isStickerStudioOpen = false
            isStickerPickerOpen -> isStickerPickerOpen = false
            isFlashVideoPickerOpen -> isFlashVideoPickerOpen = false
            isMusicPickerOpen -> isMusicPickerOpen = false
            isLocationPickerOpen -> isLocationPickerOpen = false
            isScheduleMessageDialogOpen -> isScheduleMessageDialogOpen = false
            showShareStoryAudienceSheet -> showShareStoryAudienceSheet = false
            editingStoryImageUri != null -> editingStoryImageUri = null
            showStoryGalleryPicker -> showStoryGalleryPicker = false
            showStoryCreationSheet -> showStoryCreationSheet = false
            showStoryViewer -> showStoryViewer = false
            editingChatPhotoUris != null -> {
                editingChatPhotoUris = null
                isGalleryPickerOpen = true
            }
            isGalleryPickerOpen -> isGalleryPickerOpen = false
            isNewMessageModalOpen -> isNewMessageModalOpen = false

            activeViewOnceMessage != null -> activeViewOnceMessage = null

            previewLightboxImage != null -> previewLightboxImage = null

            isMessageSelectionMode -> clearMessageSelection()

            activeStoryViewer != null -> activeStoryViewer = null

            isStoryEditorOpen -> isStoryEditorOpen = false

            isStoryAnalyticsOpen -> isStoryAnalyticsOpen = false

            isWallpaperPickerOpen -> isWallpaperPickerOpen = false

            isAppearanceModalOpen -> isAppearanceModalOpen = false

            isProfileSettingsOpen -> isProfileSettingsOpen = false

            isSharedGalleryOpen -> isSharedGalleryOpen = false

            isContactDrawerOpen -> isContactDrawerOpen = false

            isFullCallModalOpen -> isFullCallModalOpen = false

            isInsideChat -> {
                unlockedChatSessionIds = unlockedChatSessionIds - activeChatId
                isInsideChat = false

                if (chatViewModel != null) {

                    chatViewModel.setTypingStatus(false)

                    chatViewModel.setRecordingStatus(false)

                    chatViewModel.closeChat()

                }

                if (effectiveRoomId != null) {

                    onNavigateBack?.invoke() ?: onBack?.invoke()

                }

            }

            effectiveRoomId != null -> {

                onNavigateBack?.invoke() ?: onBack?.invoke()

            }

        }

    }



    Box(modifier = Modifier.fillMaxSize()) {

        // 1. Root Screen: Standalone Apple iOS Conversations & Stories Screen

        // 1. Root Screen: Samsung One UI Collapsing Header / Classic Conversations List
        if (effectiveRoomId == null) {
            ChatConversationsListHost(
                currentUser = currentUser,
                currentUid = currentUid,
                stories = stories,
                storyGroups = storyGroups,
                myStories = myStories,
                isUploadingStory = isUploadingStory,
                isUploadFailed = failedStoryUpload != null,
                effectiveStoryVm = effectiveStoryVm,
                chats = chats,
                archivedConversations = archivedConversations,
                recentRooms = recentRooms,
                activeTab = activeTab,
                sidebarSearchQuery = sidebarSearchQuery,
                lockedChatIds = lockedChatIds,
                pinnedChatIds = pinnedChatIds,
                unlockedChatSessionIds = unlockedChatSessionIds,
                draftsByRoom = draftsByRoom,
                chatViewModel = chatViewModel,
                callActions = callActions,
                onChatsChange = { chats = it },
                onStoriesChange = { stories = it },
                onTabSelected = { activeTab = it },
                onSearchQueryChanged = { sidebarSearchQuery = it },
                onPinnedChatIdsChange = { pinnedChatIds = it },
                onUnlockedChatSessionIdsChange = { unlockedChatSessionIds = it },
                onPersistLockedChats = { persistLockedChats(it) },
                onToggleLockForChats = { chatIds, singleChatName -> toggleLockForChats(chatIds, singleChatName) },
                onRequireUnlockIfLocked = { chat, actionLabel, onAuthorized -> requireUnlockIfLocked(chat, actionLabel, onAuthorized) },
                onOpenRoom = { chatId ->
                    activeChatId = chatId
                    isInitialScrollDone = false
                    isInsideChat = true
                },
                onOpenStoryViewer = { idx ->
                    storyViewerInitialIndex = idx
                    showStoryViewer = true
                },
                onOpenStoryCreation = { showStoryCreationSheet = true },
                onOpenStoryAnalytics = { st ->
                    storyForAnalytics = st
                    isStoryAnalyticsOpen = true
                },
                onOpenNewMessage = { isNewMessageModalOpen = true },
                onOpenCreateGroup = { isCreateGroupModalOpen = true },
                onOpenAppearanceMain = {
                    appearanceInitialSubScreen = AppearanceSubScreen.MAIN
                    isAppearanceModalOpen = true
                },
                onNavigateToUserProfile = onNavigateToUserProfile,
                onNavigateToProfile = onNavigateToProfile,
                onOpenProfileSettings = { isProfileSettingsOpen = true },
                onToast = { showToast(it) }
            )
        }

        // 1.5 Fullscreen Apple iOS Profile & Settings Screen (Native iOS Slide Transition)

        AnimatedVisibility(

            visible = isProfileSettingsOpen,

            enter = slideInHorizontally(

                initialOffsetX = { it },

                animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow)

            ) + fadeIn(animationSpec = tween(180)),

            exit = slideOutHorizontally(

                targetOffsetX = { it },

                animationSpec = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMedium)

            ) + fadeOut(animationSpec = tween(150)),

            modifier = Modifier.fillMaxSize()

        ) {

            ProfileSettingsScreen(

                currentUser = currentUser,

                onUpdateUser = { updatedUser ->

                    currentUser = updatedUser

                    if (currentFirebaseUser != null) {
                        val firestore = com.google.firebase.firestore.FirebaseFirestore.getInstance()
                        firestore.collection("users").document(currentFirebaseUser.uid).set(
                            mapOf(
                                "uid" to currentFirebaseUser.uid,
                                "displayName" to updatedUser.name,
                                "bio" to updatedUser.status,
                                "avatarUrl" to updatedUser.avatar,
                                "bannerUrl" to updatedUser.banner,
                                "updatedAt" to System.currentTimeMillis()
                            ),
                            com.google.firebase.firestore.SetOptions.merge()
                        )
                    }

                },

                chats = chats,

                onUnblockChat = { chatId ->

                    chats = chats.map { if (it.id == chatId) it.copy(isBlocked = false) else it }

                },

                currentWallpaper = currentWallpaper,

                currentWallpaperDimming = currentWallpaperDimming,

                currentBubbleStyle = currentBubbleStyle,

                currentGlobeStyle = currentGlobeStyle,

                currentCustomCorners = currentCustomCorners,

                currentAnimationStyle = currentAnimationStyle,

                accentColor = accentColor,

                onAppearanceToggle = onAppearanceToggle,

                onAccentCycle = onAccentCycle,

                onSelectAccent = { acc ->

                    settingsManager.accentColor = acc

                },

                onOpenWallpaperPicker = { isWallpaperPickerOpen = true },

                onOpenAppearanceSettings = {
                    appearanceInitialSubScreen = AppearanceSubScreen.MAIN
                    isAppearanceModalOpen = true
                },

                onClose = { isProfileSettingsOpen = false },

                onShowToast = { showToast(it) }

            )

        }



        // 2. Active Chat Conversation Screen (Native iOS Slide Transition)

        AnimatedVisibility(

            visible = isInsideChat,

            enter = if (effectiveRoomId != null) fadeIn(animationSpec = tween(150)) else (slideInHorizontally(

                initialOffsetX = { it },

                animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)

            ) + fadeIn(animationSpec = tween(180))),

            exit = slideOutHorizontally(

                targetOffsetX = { it },

                animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMedium)

            ) + fadeOut(animationSpec = tween(150)),

            modifier = Modifier.fillMaxSize()

        ) {

            Box(modifier = Modifier.fillMaxSize()) {

                // Background Wallpaper Canvas

                ChatWallpaperBackground(

                    wallpaperType = currentWallpaper,

                    dimmingAlpha = currentWallpaperDimming,

                    customUri = currentCustomWallpaperUri

                )




                // -- Biometric lock state (declared here so overlay can reference them) --
                val isCurrentChatLocked = activeChatId in lockedChatIds && activeChatId !in unlockedChatSessionIds

                // Guard: only auto-prompt once per locked entry to avoid repeated dialogs
                var biometricAutoPrompted by remember(activeChatId, isCurrentChatLocked) { mutableStateOf(false) }

                LaunchedEffect(activeChatId, isCurrentChatLocked) {
                    if (isCurrentChatLocked && !biometricAutoPrompted) {
                        biometricAutoPrompted = true
                        kotlinx.coroutines.delay(180)
                        val activity = context.findActivity()
                        if (activity != null && !com.chroma.studio.chat.util.BiometricHelper.isPromptShowing) {
                            com.chroma.studio.chat.util.BiometricHelper.authenticate(
                                activity = activity,
                                title = "Unlock ${activeChat.name}",
                                subtitle = "Verify your identity to view this locked conversation",
                                onSuccess = {
                                    unlockedChatSessionIds = unlockedChatSessionIds + activeChatId
                                },
                                onCancel = {
                                    // User dismissed prompt — keep privacy shield up
                                },
                                onError = { err ->
                                    showToast(err)
                                }
                            )
                        }
                    }
                }

                if (!isCurrentChatLocked) {
                Column(

                    modifier = Modifier

                        .fillMaxSize()

                        .imePadding()

                ) {

                    // 1. Chat Header / Selection Header

                    val totalUnread = chats.filter { it.id != activeChatId }.sumOf { it.unreadCount }

                    val matchingMessageIds = remember(allMessages, searchInsideQuery) {
                        if (searchInsideQuery.isBlank()) emptyList()
                        else allMessages.filter { it.text?.contains(searchInsideQuery, ignoreCase = true) == true }.map { it.id }
                    }
                    val searchMatches = matchingMessageIds.size

                    LaunchedEffect(searchInsideQuery, matchingMessageIds) {
                        if (matchingMessageIds.isNotEmpty()) {
                            val targetIdx = (matchingMessageIds.size - 1).coerceAtLeast(0)
                            currentSearchMatchIndex = targetIdx
                            val targetMsgId = matchingMessageIds[targetIdx]
                            val listIndex = activeChat.messages.indexOfFirst { it.id == targetMsgId }
                            if (listIndex != -1) {
                                val hasBottomActivitySlot = activeChat.messages.isNotEmpty()
                                val lazyIdx = com.chroma.studio.chat.ui.components.ChatMessageListCoordinates.chronologicalToLazyIndex(
                                    chronIndex = listIndex,
                                    messageCount = activeChat.messages.size,
                                    hasBottomActivitySlot = hasBottomActivitySlot
                                )
                                listState.animateScrollToItem(lazyIdx)
                                searchHighlightedMessageId = targetMsgId
                            } else {
                                val fullIdx = allMessages.indexOfFirst { it.id == targetMsgId }
                                if (fullIdx != -1) {
                                    visibleMessageCount = (allMessages.size - fullIdx + 15).coerceAtLeast(visibleMessageCount)
                                }
                            }
                        } else {
                            currentSearchMatchIndex = 0
                            searchHighlightedMessageId = null
                        }
                    }

                    val scrollToMatch: (Int) -> Unit = { targetIdx ->
                        if (matchingMessageIds.isNotEmpty()) {
                            val boundedIdx = targetIdx.coerceIn(0, matchingMessageIds.lastIndex)
                            currentSearchMatchIndex = boundedIdx
                            val targetMsgId = matchingMessageIds[boundedIdx]
                            coroutineScope.launch {
                                val listIndex = activeChat.messages.indexOfFirst { it.id == targetMsgId }
                                if (listIndex != -1) {
                                    val lazyIdx = com.chroma.studio.chat.ui.components.ChatMessageListCoordinates.chronologicalToLazyIndex(
                                        chronIndex = listIndex,
                                        messageCount = activeChat.messages.size,
                                        hasBottomActivitySlot = activeChat.messages.isNotEmpty()
                                    )
                                    listState.animateScrollToItem(lazyIdx)
                                    searchHighlightedMessageId = targetMsgId
                                } else {
                                    val fullIdx = allMessages.indexOfFirst { it.id == targetMsgId }
                                    if (fullIdx != -1) {
                                        visibleMessageCount = (allMessages.size - fullIdx + 15).coerceAtLeast(visibleMessageCount)
                                        delay(60L)
                                        val updatedListIdx = activeChat.messages.indexOfFirst { it.id == targetMsgId }
                                        if (updatedListIdx != -1) {
                                            val lazyIdx = com.chroma.studio.chat.ui.components.ChatMessageListCoordinates.chronologicalToLazyIndex(
                                                chronIndex = updatedListIdx,
                                                messageCount = activeChat.messages.size,
                                                hasBottomActivitySlot = activeChat.messages.isNotEmpty()
                                            )
                                            listState.animateScrollToItem(lazyIdx)
                                            searchHighlightedMessageId = targetMsgId
                                        }
                                    }
                                }
                            }
                        }
                    }



                    AnimatedContent(

                        targetState = isMessageSelectionMode,

                        transitionSpec = {

                            (slideInVertically(

                                initialOffsetY = { -it },

                                animationSpec = spring(dampingRatio = 0.8f, stiffness = 450f)

                            ) + fadeIn(animationSpec = tween(180))).togetherWith(

                                slideOutVertically(

                                    targetOffsetY = { -it },

                                    animationSpec = spring(dampingRatio = 0.8f, stiffness = 450f)

                                ) + fadeOut(animationSpec = tween(150))

                            )

                        },

                        label = "HeaderSelectionAnim"

                    ) { selectionActive ->

                        if (selectionActive) {

                            Row(

                                modifier = Modifier

                                    .fillMaxWidth()

                                    .background(colors.headerBg)

                                    .windowInsetsPadding(WindowInsets.statusBars)

                                    .padding(horizontal = 16.dp, vertical = 10.dp),

                                verticalAlignment = Alignment.CenterVertically,

                                horizontalArrangement = Arrangement.SpaceBetween

                            ) {

                                Text(

                                    text = "Done",

                                    fontSize = 17.sp,

                                    fontWeight = FontWeight.SemiBold,

                                    color = colors.iosBlue,

                                    modifier = Modifier

                                        .clickable {

                                            SoundManager.playReaction()

                                            clearMessageSelection()

                                        }

                                        .padding(4.dp)

                                )



                                Text(

                                    text = if (selectedMessageIds.isEmpty()) "Select Messages" else "${selectedMessageIds.size} Selected",

                                    fontSize = 17.sp,

                                    fontWeight = FontWeight.Bold,

                                    color = colors.textDark

                                )



                                val allDisplayedSelected = activeChat.messages.isNotEmpty() && selectedMessageIds.size == activeChat.messages.size
                                Text(

                                    text = if (allDisplayedSelected) "Deselect" else "Select All",

                                    fontSize = 16.sp,

                                    fontWeight = FontWeight.Normal,

                                    color = if (activeChat.messages.isEmpty()) colors.textMuted.copy(alpha = 0.5f) else colors.iosBlue,

                                    modifier = Modifier

                                        .clickable(enabled = activeChat.messages.isNotEmpty()) {

                                            SoundManager.playReaction()

                                            if (allDisplayedSelected) {

                                                selectedMessageIds.clear()

                                            } else {

                                                selectedMessageIds.clear()

                                                selectedMessageIds.addAll(activeChat.messages.map { it.id })

                                            }

                                        }

                                        .padding(4.dp)

                                )

                            }

                        } else {

                            ChatHeader(

                                activeChat = activeChat,

                                unreadBadgeCount = totalUnread,

                                isSearchOpen = isSearchInsideOpen,

                                searchInsideQuery = searchInsideQuery,

                                searchMatchCount = searchMatches,

                                currentSearchIndex = if (matchingMessageIds.isEmpty()) 0 else (currentSearchMatchIndex + 1),

                                onNextSearchMatch = {
                                    if (matchingMessageIds.isNotEmpty()) {
                                        val next = if (currentSearchMatchIndex >= matchingMessageIds.lastIndex) 0 else currentSearchMatchIndex + 1
                                        scrollToMatch(next)
                                    }
                                },

                                onPrevSearchMatch = {
                                    if (matchingMessageIds.isNotEmpty()) {
                                        val prev = if (currentSearchMatchIndex <= 0) matchingMessageIds.lastIndex else currentSearchMatchIndex - 1
                                        scrollToMatch(prev)
                                    }
                                },

                                isCallActive = isCallBannerActive,

                                callType = activeCallType,

                                callDurationSec = callDurationSeconds,

                                onBackClick = {
                                    unlockedChatSessionIds = unlockedChatSessionIds - activeChatId
                                    isInsideChat = false

                                    if (chatViewModel != null) {

                                        chatViewModel.setTypingStatus(false)

                                        chatViewModel.setRecordingStatus(false)

                                        chatViewModel.closeChat()

                                    }

                                    if (effectiveRoomId != null) {

                                        onNavigateBack?.invoke() ?: onBack?.invoke()

                                    }

                                },

                                onProfileClick = {
                                    if (activeChat.type == "group" && onNavigateToGroupInfo != null) {
                                        onNavigateToGroupInfo.invoke(activeChatId)
                                    } else {
                                        isContactDrawerOpen = true
                                    }
                                },

                                onSearchToggle = {

                                    isSearchInsideOpen = !isSearchInsideOpen

                                    if (!isSearchInsideOpen) {
                                        searchInsideQuery = ""
                                        searchHighlightedMessageId = null
                                    }

                                },

                                onSearchQueryChange = { searchInsideQuery = it },

                                onAudioCallClick = {
                                    callActions.startAudioCall(activeChat)
                                },
                                onVideoCallClick = {
                                    callActions.startVideoCall(activeChat)
                                },

                                onAppearanceToggle = onAppearanceToggle,

                                onAccentCycle = onAccentCycle,

                                onWallpaperCycle = {

                                    isWallpaperPickerOpen = true

                                },

                                onOpenAppearanceSettings = {

                                    appearanceInitialSubScreen = AppearanceSubScreen.THEME_WALLPAPERS

                                    isAppearanceModalOpen = true

                                },

                                onOpenSharedGallery = {

                                    isSharedGalleryOpen = true

                                },

                                onSelectMessagesClick = {
                                    selectedMessageIds.clear()
                                    explicitSelectionMode = true
                                },

                                onCreatePollClick = { isPollCreatorOpen = true },

                                onMuteToggle = {

                                    val nextMuted = !activeChat.isMuted

                                    chats = chats.map { if (it.id == activeChatId) it.copy(isMuted = nextMuted) else it }

                                    if (chatViewModel != null && !activeChatId.startsWith("mock_")) {

                                        chatViewModel.muteChat(activeChatId, nextMuted)

                                    }

                                    showToast(if (nextMuted) "Notifications muted" else "Notifications unmuted")

                                },

                                onExportTranscript = {
                                    try {
                                        val transcript = buildString {
                                            appendLine("--- ChromaStudio Chat Transcript: ${activeChat.name} ---")
                                            appendLine("Exported: ${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date())}")
                                            appendLine()
                                            allMessages.forEach { m ->
                                                val content = m.text ?: m.fileName ?: if (m.mediaType == "voice") "[Voice Note]" else "[Media Attachment]"
                                                appendLine("[${m.time}] ${m.senderName}: $content")
                                            }
                                        }
                                        val exportDir = java.io.File(context.cacheDir, "transcripts").apply { if (!exists()) mkdirs() }
                                        val safeName = activeChat.name.replace("[^a-zA-Z0-9]".toRegex(), "_")
                                        val exportFile = java.io.File(exportDir, "chat_${safeName}_${System.currentTimeMillis()}.txt").apply {
                                            writeText(transcript)
                                        }
                                        val contentUri = androidx.core.content.FileProvider.getUriForFile(
                                            context,
                                            "${context.packageName}.provider",
                                            exportFile
                                        )
                                        val sendIntent = android.content.Intent().apply {
                                            action = android.content.Intent.ACTION_SEND
                                            putExtra(android.content.Intent.EXTRA_STREAM, contentUri)
                                            putExtra(android.content.Intent.EXTRA_TEXT, transcript)
                                            type = "text/plain"
                                            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(android.content.Intent.createChooser(sendIntent, "Export chat with ${activeChat.name}"))
                                        showToast("Exporting transcript for ${activeChat.name}")
                                    } catch (e: Exception) {
                                        showToast("Exporting transcript for ${activeChat.name}")
                                    }
                                },

                                onClearChat = {

                                    showClearChatDialog = true

                                },

                                onBlockUser = {

                                    showBlockUserDialog = true

                                },

                                onUnpinMessage = {
                                    chats = chats.map { if (it.id == activeChatId) it.copy(pinnedMessage = null, pinnedMessageId = null) else it }
                                    if (chatViewModel != null && !activeChatId.startsWith("mock_")) {
                                        chatViewModel.unpinMessage(activeChatId)
                                    }
                                    showToast("Message unpinned")
                                },

                                onEndCall = {

                                    isCallBannerActive = false

                                    isFullCallModalOpen = false

                                    showToast("Call ended")

                                }

                            )

                        }

                    }



                    val rememberedBubbleConfig = remember(currentBubbleStyle, currentCustomCorners, currentAnimationStyle) {

                        MessageBubbleConfig(

                            bubbleStyle = currentBubbleStyle,

                            customCornerConfig = currentCustomCorners,

                            animationStyle = currentAnimationStyle

                        )

                    }



                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                            ActiveChatMessageStream(
                        modifier = Modifier.fillMaxSize(),
                        listState = listState,
                        activeChat = activeChat,
                        allMessages = allMessages,
                        visibleMessageCount = visibleMessageCount,
                        currentUser = currentUser,
                        currentUid = currentUid,
                        unreadMessageThreshold = unreadMessageThreshold,
                        typingStatuses = typingStatuses,
                        isTyping = isTyping,
                        isVoiceRecording = isVoiceRecording,
                        isMessageSelectionMode = isMessageSelectionMode,
                        selectedMessageIds = selectedMessageIds,
                        starredMessageIds = starredMessageIds,
                        searchInsideQuery = searchInsideQuery,
                        activeChatId = activeChatId,
                        chatViewModel = chatViewModel,
                        coroutineScope = coroutineScope,
                        haptic = haptic,
                        clipboardManager = clipboardManager,
                        showToast = ::showToast,
                        bubbleConfig = rememberedBubbleConfig,
                        highlightedMessageId = searchHighlightedMessageId,
                        onChatsUpdate = { transform -> chats = transform(chats) },
                        onSelectContextMenuMessage = { msg -> selectedMessageForContextMenu = msg },
                        onStartReply = { msg ->
                            val replySnippet = when {
                                msg.isViewOnceMedia() -> if (msg.mediaType == "video") "1 Video" else "1 Photo"
                                msg.mediaType == "voice" -> "🎤 Voice message"
                                msg.mediaType == "image" || msg.mediaType == "image_stack" -> "📷 Photo"
                                msg.mediaType == "video" -> "🎥 Video"
                                msg.mediaType == "file" || msg.mediaType == "file_stack" -> "📄 ${msg.fileName ?: "Document"}"
                                msg.mediaType == "poll" -> "📊 ${msg.pollData?.question ?: "Poll"}"
                                !msg.text.isNullOrBlank() -> com.chroma.studio.data.ChatFontStyle.stripInlineFontMarkup(msg.text)
                                else -> "Attachment"
                            }
                            activeReplyQuote = ReplyQuote(
                                author = msg.senderName,
                                text = replySnippet,
                                messageId = msg.id,
                                mediaType = msg.mediaType
                            )
                            // Reply banner shown in input bar, suppress toast
                        },
                        onStartEdit = { msg ->
                            editingMessageId = msg.id
                            editingOriginalText = msg.text ?: ""
                            inputText = msg.text ?: ""
                            activeReplyQuote = null
                        },
                        onPinMessage = { msg ->
                            val pinText = msg.text ?: msg.fileName ?: "Attachment"
                            chats = chats.map { if (it.id == activeChatId) it.copy(pinnedMessage = pinText, pinnedMessageId = msg.id) else it }
                            if (chatViewModel != null && !activeChatId.startsWith("mock_")) {
                                chatViewModel.pinMessage(activeChatId, msg.id, pinText)
                            }
                            showToast("Message pinned")
                        },
                        onDeleteMessagePending = { msg ->
                            selectedMessageForContextMenu = null
                            messagePendingDelete = msg
                        },
                        onImageClick = { imgUrl ->
                            previewLightboxImage = imgUrl
                            previewLightboxList = listOf(imgUrl)
                            previewLightboxIndex = 0
                        },
                        onImageStackClick = { urls, idx ->
                            previewLightboxList = urls
                            previewLightboxImage = urls.getOrElse(idx) { urls.firstOrNull() }
                            previewLightboxIndex = idx
                        },
                        onViewOnceClick = { msg ->
                            val effectiveUid = currentUid.ifBlank { currentUser.id }
                            val isOutgoingMsg = effectiveUid.isNotBlank() && msg.senderId == effectiveUid
                            val isOpenedLocally = locallyOpenedViewOnceIds.containsKey(msg.id) ||
                                (effectiveUid.isNotBlank() && com.chroma.studio.chat.data.ChatLocalCacheManager.isViewOnceOpenedLocally(
                                    context = context,
                                    messageId = msg.id,
                                    userId = effectiveUid
                                ))
                            when {
                                isOutgoingMsg -> {
                                    showToast("For privacy, view once media can't be viewed after sending")
                                }
                                activeViewOnceMessage != null -> {
                                    // Prevent rapid double-tap from opening the same message twice
                                }
                                isOpenedLocally || msg.isViewOnceOpenedFor(effectiveUid, isOutgoing = false) -> {
                                    showToast("This view once media has already been opened")
                                }
                                (msg.mediaUrl ?: msg.localUri).isNullOrBlank() -> {
                                    showToast("This view once media is unavailable")
                                }
                                else -> {
                                    val now = System.currentTimeMillis()
                                    locallyOpenedViewOnceIds[msg.id] = now
                                    if (chatViewModel == null || activeChatId.startsWith("mock_")) {
                                        chats = chats.map { c ->
                                            if (c.id == activeChatId) {
                                                c.copy(messages = c.messages.map { m ->
                                                    if (m.id == msg.id) {
                                                        m.copy(
                                                            viewedOnceBy = m.viewedOnceBy + (effectiveUid to now),
                                                            status = "read"
                                                        )
                                                    } else m
                                                })
                                            } else c
                                        }
                                    } else {
                                        chatViewModel.markViewOnceOpened(msg.id)
                                    }
                                    activeViewOnceMessage = msg
                                }
                            }
                        },
                        onViewPollVotes = { poll ->
                            activePollForDetails = poll
                        },
                        onNavigateToProfile = onNavigateToProfile,
                        onExpandVisibleCount = { count ->
                            visibleMessageCount = count
                        },
                        onReachedBottom = { isUnreadBannerDismissed = true },
                        onStoryClick = { clickedStoryId, _ ->
                            if (clickedStoryId.isNullOrBlank()) {
                                showToast("This story has expired or is no longer available")
                            } else {
                                val inMyStories = myStories.find { it.id == clickedStoryId }
                                if (inMyStories != null) {
                                    val now = System.currentTimeMillis()
                                    val isAlive = com.chroma.studio.data.StoryRepository.isStoryActiveInFeed(inMyStories, now)
                                    if (!isAlive) {
                                        showToast("This story has expired")
                                    } else {
                                        storyViewerInitialStoryId = clickedStoryId
                                        storyViewerInitialIndex = -1
                                        showStoryViewer = true
                                    }
                                } else {
                                    val groupIdx = storyGroups.indexOfFirst { g -> g.stories.any { it.id == clickedStoryId } }
                                    if (groupIdx >= 0) {
                                        val group = storyGroups[groupIdx]
                                        val s = group.stories.first { it.id == clickedStoryId }
                                        val now = System.currentTimeMillis()
                                        val isAlive = com.chroma.studio.data.StoryRepository.isStoryActiveInFeed(s, now)
                                        if (!isAlive) {
                                            showToast("This story has expired")
                                        } else {
                                            storyViewerInitialStoryId = clickedStoryId
                                            storyViewerInitialIndex = groupIdx
                                            showStoryViewer = true
                                        }
                                    } else {
                                        coroutineScope.launch {
                                            val pair = effectiveStoryVm.fetchStoryGroupForStory(clickedStoryId)
                                            if (pair != null) {
                                                storyViewerStandaloneGroup = pair.first
                                                storyViewerInitialStoryId = clickedStoryId
                                                storyViewerInitialIndex = 0
                                                showStoryViewer = true
                                            } else {
                                                showToast("This story has expired")
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        onFlashVideoClick = onNavigateToFlashFeed
                    )
                    }

                // 3. Bottom Frosted Input Bar / Batch Selection Actions Bar
                if (!isCurrentChatLocked) {

                    AnimatedContent(

                        targetState = isMessageSelectionMode,

                        transitionSpec = {

                            (slideInVertically(

                                initialOffsetY = { it },

                                animationSpec = spring(dampingRatio = 0.8f, stiffness = 450f)

                            ) + fadeIn(animationSpec = tween(180))).togetherWith(

                                slideOutVertically(

                                    targetOffsetY = { it },

                                    animationSpec = spring(dampingRatio = 0.8f, stiffness = 450f)

                                ) + fadeOut(animationSpec = tween(150))

                            )

                        },

                        label = "BottomBarSelectionAnim"

                    ) { selectionActive ->

                        if (selectionActive) {
                            val hasSelected = selectedMessageIds.isNotEmpty()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(colors.headerBg)
                                    .windowInsetsPadding(WindowInsets.navigationBars)
                                    .padding(horizontal = 24.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                // Delete
                                IconButton(
                                    enabled = hasSelected,
                                    onClick = {
                                        SoundManager.playReaction()
                                        showDeleteSelectedMessagesConfirm = true
                                    }
                                ) {
                                    LucideTrash(
                                        tint = Color(0xFFFF3B30).copy(alpha = if (hasSelected) 1f else 0.35f),
                                        size = 22.dp
                                    )
                                }

                                // Star
                                IconButton(
                                    enabled = hasSelected,
                                    onClick = {
                                        SoundManager.playReaction()
                                        val allStarred = selectedMessageIds.all { it in starredMessageIds }
                                        starredMessageIds = if (allStarred) {
                                            starredMessageIds - selectedMessageIds.toSet()
                                        } else {
                                            starredMessageIds + selectedMessageIds.toSet()
                                        }
                                        showToast(if (allStarred) "Unstarred" else "Starred")
                                        clearMessageSelection()
                                    }
                                ) {
                                    LucideStar(
                                        tint = colors.iosBlue.copy(alpha = if (hasSelected) 1f else 0.35f),
                                        size = 22.dp
                                    )
                                }



                                // Copy
                                IconButton(
                                    enabled = hasSelected,
                                    onClick = {
                                        SoundManager.playReaction()
                                        val selectedMsgs = activeChat.messages.filter { it.id in selectedMessageIds }
                                        val text = selectedMsgs.mapNotNull {
                                            it.text?.let { raw -> com.chroma.studio.data.ChatFontStyle.stripInlineFontMarkup(raw) }
                                        }.joinToString("\n")
                                        if (text.isNotEmpty()) {
                                            clipboardManager.setText(AnnotatedString(text))
                                            showToast("${selectedMessageIds.size} messages copied")
                                        }
                                        clearMessageSelection()
                                    }
                                ) {
                                    LucideCopy(
                                        tint = colors.iosBlue.copy(alpha = if (hasSelected) 1f else 0.35f),
                                        size = 22.dp
                                    )
                                }

                                // Forward
                                IconButton(
                                    enabled = hasSelected,
                                    onClick = {
                                        SoundManager.playReaction()
                                        val firstMsg = activeChat.messages.find { it.id in selectedMessageIds }
                                        if (firstMsg != null) {
                                            messageToForward = firstMsg
                                        }
                                        clearMessageSelection()
                                    }
                                ) {
                                    LucideShare(
                                        tint = colors.iosBlue.copy(alpha = if (hasSelected) 1f else 0.35f),
                                        size = 22.dp
                                    )
                                }

                            }

                        } else {
                            val isLeftGroup = activeChat.type == "group" && activeChat.participantUids.isNotEmpty() && !activeChat.participantUids.contains(currentUser.id)
                            val isUserAdmin = activeChat.admins.contains(currentUser.id) || activeChat.members?.any { it.id == currentUser.id && it.role.contains("Admin", ignoreCase = true) } == true
                            val isRestrictedToAdmins = activeChat.type == "group" && activeChat.onlyAdminsCanPost && !isUserAdmin

                            if (isLeftGroup) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .windowInsetsPadding(WindowInsets.navigationBars)
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                        .studioBevel(cornerRadius = 14.dp, borderWidth = 0.5.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(colors.cardBg)
                                        .border(0.5.dp, colors.borderSubtle, RoundedCornerShape(14.dp))
                                        .padding(14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        LucideLock(tint = colors.textMuted, size = 16.dp)
                                        Text(
                                            text = "You can't send messages because you're no longer in this group",
                                            color = colors.textMuted,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            } else if (isRestrictedToAdmins) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .windowInsetsPadding(WindowInsets.navigationBars)
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                        .studioBevel(cornerRadius = 14.dp, borderWidth = 0.5.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(colors.cardBg)
                                        .border(0.5.dp, colors.borderSubtle, RoundedCornerShape(14.dp))
                                        .padding(14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        LucideShieldCheck(tint = colors.iosBlue, size = 16.dp)
                                        Text(
                                            text = "Only group admins can send messages to this conversation",
                                            color = colors.textMuted,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            } else {
                                ChatInputBar(

                                    inputText = inputText,

                                    onInputTextChange = {

                                        inputText = it

                                        if (chatViewModel != null && !activeChatId.startsWith("mock_")) {
                                            if (editingMessageId == null) {
                                                chatViewModel.saveDraft(activeChatId, it)
                                            }
                                            chatViewModel.onTextInputChanged(it, roomIdOverride = activeChatId)

                                        }

                                    },

                                    replyQuote = activeReplyQuote,

                                    onCancelReply = { activeReplyQuote = null },

                                    editingPreviewText = editingOriginalText,

                                    onCancelEdit = {
                                        editingMessageId = null
                                        editingOriginalText = null
                                        inputText = chatViewModel?.getDraft(activeChatId).orEmpty()
                                    },

                                    isBlocked = activeChat.isBlocked,

                                    onCameraClick = { launchCamera() },

                                    onPhotoClick = { launchGallery() },                                onFileClick = {

                                        isFileManagerOpen = true

                                    },

                                    onPollClick = { isPollCreatorOpen = true },
                                    onStickerClick = { isStickerPickerOpen = true },
                                    onFlashVideoClick = { isFlashVideoPickerOpen = true },
                                    onMusicClick = { isMusicPickerOpen = true },
                                    onLocationClick = { isLocationPickerOpen = true },

                                    onVoiceClick = { startVoiceRecording() },

                                    onSendClick = { handleSendMessage() },

                                    onScheduleSendClick = {
                                        if (inputText.trim().isNotEmpty()) {
                                            isScheduleMessageDialogOpen = true
                                        }
                                    },

                                    onDictateClick = { toggleDictation() },

                                    isDictating = isDictating,

                                    dictationRms = dictationRms

                                )
                            }

                        }

                    }

                }
            }
                } // end if (!isCurrentChatLocked)

                // Full-screen Biometric Privacy Shield (covers header + messages)
                if (isCurrentChatLocked) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(100f)
                    ) {
                        com.chroma.studio.ui.components.OscellionLockScreen(
                            titleText = "Unlock ${activeChat.name}",
                            onBack = onBack,
                            onUnlockSuccess = {
                                unlockedChatSessionIds = unlockedChatSessionIds + activeChatId
                            }
                        )
                    }
                }



                // 4. Voice Recording Floating 3D Globe Card with Organic Squeeze In/Out Animation
                com.chroma.studio.chat.ui.components.SqueezeVoiceBubbleWrapper(
                    visible = isVoiceRecording && !imeVisible,
                    transformOrigin = TransformOrigin(0.5f, 1f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(bottom = 8.dp)
                ) {

                    VoiceRecorderCard(

                        recordingDurationSec = recorderDuration,

                        statusText = voiceStatusText,

                        globeStyle = currentGlobeStyle,

                        onCancel = { cancelVoiceRecording() },

                        onTranscribe = {

                            voiceStatusText = "Transcribing..."

                            coroutineScope.launch {

                                delay(400)

                                val recResult = AudioRecorderManager.stopRecording()

                                isVoiceRecording = false

                                if (recResult != null) {

                                    inputText = "Hey Bholanath, the smart automation nodes are communicating cleanly!"

                                    showToast("Voice transcribed to text ✨")

                                }

                            }

                        },

                        onSend = { finishVoiceRecording() }

                    )

                }

            }

        }



        // Fullscreen iOS Contact Info View
        ChatContactDrawerOverlayHost(
            visible = isContactDrawerOpen,
            activeChat = activeChat,
            activeChatId = activeChatId,
            chats = chats,
            lockedChatIds = lockedChatIds,
            chatViewModel = chatViewModel,
            callActions = callActions,
            onDismiss = { isContactDrawerOpen = false },
            onChatsChange = { chats = it },
            onActiveChatIdChange = { activeChatId = it },
            onExitChat = { isInsideChat = false },
            onOpenSearchInside = { isSearchInsideOpen = true },
            onToggleLockChat = { toggleLockForChats(listOf(activeChatId), activeChat.name) },
            onReportUser = { showReportUserDialog = true },
            onBlockUser = { showBlockUserDialog = true },
            onImageClick = { previewLightboxImage = it },
            onToast = { showToast(it) }
        )



        // Fullscreen Story Viewer (Unified StoryViewerScreen)

        if (showStoryViewer && (storyGroups.isNotEmpty() || myStories.isNotEmpty() || storyViewerStandaloneGroup != null)) {

            val myProfile = remember(currentUser) {

                com.chroma.studio.model.UserProfile(

                    uid = currentUser.id,

                    displayName = currentUser.name,

                    avatarUrl = currentUser.avatar

                )

            }

            val combinedStoryGroups = remember(storyGroups, storyViewerStandaloneGroup) {
                if (storyViewerStandaloneGroup != null && storyGroups.none { it.userId == storyViewerStandaloneGroup?.userId }) {
                    listOf(storyViewerStandaloneGroup!!) + storyGroups
                } else {
                    storyGroups
                }
            }

            StoryViewerScreen(

                storyGroups = combinedStoryGroups,

                initialGroupIndex = storyViewerInitialIndex,

                currentUserId = currentUid,

                storyViewModel = effectiveStoryVm,

                likedStoryIds = likedStoryIds,

                myStories = myStories,

                currentUserProfile = myProfile,

                onClose = {
                    showStoryViewer = false
                    storyViewerInitialStoryId = null
                    storyViewerStandaloneGroup = null
                },

                onAuthorClick = { authorId ->

                    showStoryViewer = false
                    storyViewerInitialStoryId = null
                    storyViewerStandaloneGroup = null

                    if (onNavigateToUserProfile != null) {

                        onNavigateToUserProfile.invoke(authorId)

                    } else if (onNavigateToProfile != null) {

                        onNavigateToProfile.invoke(authorId)

                    }

                },

                onReplySend = { authorId, replyMsg, storyId, storyThumbnailUrl ->

                    if (chatViewModel != null && authorId.isNotBlank() && authorId != currentUid) {

                        val roomId = if (currentUid < authorId) "${currentUid}_${authorId}" else "${authorId}_${currentUid}"

                        chatViewModel.openChat(roomId)

                        chatViewModel.sendStoryReply(
                            roomId = roomId,
                            text = replyMsg,
                            storyId = storyId,
                            storyThumbnailUrl = storyThumbnailUrl
                        )

                    }

                },

                initialStoryId = storyViewerInitialStoryId

            )

        }



        // Story Creation Options Bottom Sheet

        if (showStoryCreationSheet) {

            StoryCreationBottomSheet(

                onDismissRequest = { showStoryCreationSheet = false },

                onChooseFromGallery = {

                    showStoryCreationSheet = false

                    showStoryGalleryPicker = true

                },

                onTextStory = {
                    showStoryCreationSheet = false
                    if (onNavigateToCreateStory != null) {
                        onNavigateToCreateStory.invoke(null)
                    } else {

                        isStoryEditorOpen = true

                    }

                }

            )

        }



        // 1.6 Fullscreen Apple iOS Appearance & Styles Screen
        ChatAppearanceOverlayHost(
            visible = isAppearanceModalOpen,
            currentBubbleStyle = currentBubbleStyle,
            onBubbleStyleChange = { currentBubbleStyle = it },
            currentGlobeStyle = currentGlobeStyle,
            onGlobeStyleChange = { currentGlobeStyle = it },
            accentColor = accentColor,
            currentCustomCorners = currentCustomCorners,
            onCustomCornersChange = { currentCustomCorners = it },
            currentAnimationStyle = currentAnimationStyle,
            onAnimationStyleChange = { currentAnimationStyle = it },
            settingsManager = settingsManager,
            onAppearanceToggle = onAppearanceToggle,
            onAccentCycle = onAccentCycle,
            onSelectAccent = onSelectAccent,
            onOpenWallpaperPicker = { isWallpaperPickerOpen = true },
            onClose = { isAppearanceModalOpen = false },
            initialSubScreen = appearanceInitialSubScreen,
            onToast = { showToast(it) }
        )



        // Fullscreen Story Editor Modal

        AnimatedVisibility(

            visible = isStoryEditorOpen,

            enter = slideInVertically(initialOffsetY = { it }, animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)) + fadeIn(),

            exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(180)) + fadeOut()

        ) {

            StoryEditorModal(

                currentUser = currentUser,

                storyViewModel = effectiveStoryVm,

                onDismiss = { isStoryEditorOpen = false },

                onPublishStory = { newStory ->

                    stories = listOf(newStory) + stories.filter { !it.isMyStory }

                    isStoryEditorOpen = false

                    SoundManager.playSend()

                    showToast("Your Story published! ✨")

                    chatViewModel?.refreshStories()

                    effectiveStoryVm.loadStories()

                }

            )

        }



        // Story Analytics Modal (Bottom Sheet for Story Creator)

        AnimatedVisibility(

            visible = isStoryAnalyticsOpen && storyForAnalytics != null,

            enter = slideInVertically(initialOffsetY = { it }, animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)) + fadeIn(),

            exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(180)) + fadeOut()

        ) {

            storyForAnalytics?.let { st ->

                StoryAnalyticsModal(

                    story = st,

                    onClose = { isStoryAnalyticsOpen = false },

                    onDeleteStory = { storyId ->

                        stories = stories.filter { it.id != storyId }

                        isStoryAnalyticsOpen = false

                        activeStoryViewer = null

                        showToast("Story deleted")

                    }

                )

            }

        }

        // Call Overlays (Fullscreen Call Modal & Incoming Call Overlay)
        com.chroma.studio.chat.ui.components.ChatCallOverlays(
            context = context,
            chatViewModel = chatViewModel,
            activeChat = activeChat,
            activeCallType = activeCallType,
            isFullCallModalOpen = isFullCallModalOpen,
            callDurationSeconds = callDurationSeconds,
            onCallUiOpened = { callType ->
                activeCallType = callType
                isCallBannerActive = true
                isFullCallModalOpen = true
                callDurationSeconds = 0
            },
            onMinimize = {
                isFullCallModalOpen = false
                isCallBannerActive = true
            },
            onHangup = {
                isCallBannerActive = false
                isFullCallModalOpen = false
                chatViewModel?.endCall()
                showToast("Call ended")
            },
            showToast = { showToast(it) }
        )



        ChatPollAndLightboxOverlayHost(
            isPollCreatorOpen = isPollCreatorOpen,
            onDismissPollCreator = { isPollCreatorOpen = false },
            previewLightboxImage = previewLightboxImage,
            previewLightboxList = previewLightboxList,
            previewLightboxIndex = previewLightboxIndex,
            onDismissLightbox = {
                previewLightboxImage = null
                previewLightboxList = emptyList()
                previewLightboxIndex = 0
            },
            activeChat = activeChat,
            activeChatId = activeChatId,
            currentUser = currentUser,
            activeReplyQuote = activeReplyQuote,
            onClearReplyQuote = { activeReplyQuote = null },
            chats = chats,
            onChatsChange = { chats = it },
            chatViewModel = chatViewModel,
            onToast = { showToast(it) }
        )

        activeViewOnceMessage?.let { voMsg ->
            ViewOnceMediaViewerModal(
                message = voMsg,
                onMarkViewed = {
                    val effectiveUid = currentUid.ifBlank { currentUser.id }
                    val now = System.currentTimeMillis()
                    if (!locallyOpenedViewOnceIds.containsKey(voMsg.id)) {
                        locallyOpenedViewOnceIds[voMsg.id] = now
                    }
                    if (chatViewModel == null || activeChatId.startsWith("mock_")) {
                        chats = chats.map { c ->
                            if (c.id == activeChatId) {
                                c.copy(messages = c.messages.map { m ->
                                    if (m.id == voMsg.id) {
                                        m.copy(
                                            viewedOnceBy = m.viewedOnceBy + (effectiveUid to (m.viewedOnceBy[effectiveUid] ?: now)),
                                            status = "read"
                                        )
                                    } else m
                                })
                            } else c
                        }
                    } else {
                        chatViewModel.markViewOnceOpened(voMsg.id)
                    }
                },
                onClose = {
                    activeViewOnceMessage = null
                }
            )
        }



        ChatDeleteAndWallpaperOverlaysHost(
            messagePendingDelete = messagePendingDelete,
            onDismissDeleteMessage = { messagePendingDelete = null },
            showDeleteSelectedMessagesConfirm = showDeleteSelectedMessagesConfirm,
            onDismissDeleteSelected = { showDeleteSelectedMessagesConfirm = false },
            selectedMessageIds = selectedMessageIds,
            onClearSelection = { clearMessageSelection() },
            isWallpaperPickerOpen = isWallpaperPickerOpen,
            onDismissWallpaper = { isWallpaperPickerOpen = false },
            currentUser = currentUser,
            currentUid = currentUid,
            activeChatId = activeChatId,
            chats = chats,
            onChatsChange = { chats = it },
            allMessages = allMessages,
            chatViewModel = chatViewModel,
            currentWallpaper = currentWallpaper,
            onWallpaperChange = { currentWallpaper = it },
            currentWallpaperDimming = currentWallpaperDimming,
            onWallpaperDimmingChange = { currentWallpaperDimming = it },
            currentCustomWallpaperUri = currentCustomWallpaperUri,
            onCustomWallpaperUriChange = { currentCustomWallpaperUri = it },
            settingsManager = settingsManager,
            onToast = { showToast(it) }
        )



        // Story Gallery Picker Modal

        if (showStoryGalleryPicker) {

            CustomGalleryPickerModal(

                title = "Choose Story Photo",

                maxSelection = 1,

                allowedMediaFilter = com.chroma.studio.ui.components.GalleryMediaTypeFilter.PHOTOS,

                showCaptionInput = false,

                showAlbumsTab = true,

                lockMediaFilter = true,

                singleTapImmediate = true,

                onDismiss = { showStoryGalleryPicker = false },

                onLaunchCamera = {

                    showStoryGalleryPicker = false

                    launchCamera()

                },

                onRequestMediaPermission = {

                    mediaPermissionLauncher.launch(PermissionHelper.getMediaPermissions())

                },

                onSendMedia = { uris, _ ->
                    showStoryGalleryPicker = false
                    val pickedUri = uris.firstOrNull()
                    if (pickedUri != null) {
                        if (onNavigateToCreateStory != null) {
                            onNavigateToCreateStory.invoke(pickedUri)
                        } else {
                            editingStoryImageUri = pickedUri
                        }
                    }
                }

            )

        }

        // Story Image Editor (Apple HIG Story Studio)
        if (editingStoryImageUri != null) {
            val onlyFriends by effectiveStoryVm.onlyFriendsIds.collectAsState()
            com.chroma.studio.ui.storystudio.StoryStudioScreen(
                initialPhotoUri = editingStoryImageUri,
                onNavigateBack = {
                    editingStoryImageUri = null
                },
                onPublishStory = { renderedSlides, audience ->
                    val isCloseFriends = audience == com.chroma.studio.ui.storystudio.StoryAudience.CLOSE_FRIENDS
                    val audienceType = if (isCloseFriends) "only_friends" else "public"
                    val customIds = if (isCloseFriends) onlyFriends else emptyList()
                    effectiveStoryVm.uploadStories(
                        context = context,
                        uris = renderedSlides.map { it.uri },
                        audienceType = audienceType,
                        customAudienceIds = customIds,
                        textFormats = renderedSlides.map { it.interactiveFormatJson }
                    )
                    editingStoryImageUri = null
                    com.chroma.studio.ui.components.ToastManager.showToast(
                        if (isCloseFriends) "Shared with Close Friends!" else "Sharing your story..."
                    )
                }
            )
        }

        if (showShareStoryAudienceSheet && pendingUploadStoryUri != null) {
            val onlyFriends by effectiveStoryVm.onlyFriendsIds.collectAsState()
            ShareStoryAudienceSheet(
                onDismissRequest = { showShareStoryAudienceSheet = false },
                onSharePublic = {
                    showShareStoryAudienceSheet = false
                    val uri = pendingUploadStoryUri ?: return@ShareStoryAudienceSheet
                    pendingUploadStoryUri = null
                    editingStoryImageUri = null
                    effectiveStoryVm.uploadStory(context, uri, audienceType = "public")
                    com.chroma.studio.ui.components.ToastManager.showToast("Sharing your story... 🌟")
                },
                onShareOnlyFriends = {
                    showShareStoryAudienceSheet = false
                    val uri = pendingUploadStoryUri ?: return@ShareStoryAudienceSheet
                    pendingUploadStoryUri = null
                    editingStoryImageUri = null
                    effectiveStoryVm.uploadStory(context, uri, audienceType = "only_friends", customAudienceIds = onlyFriends)
                    com.chroma.studio.ui.components.ToastManager.showToast("Shared with Only Friend! ⭐")
                },
                onSharePublicWithHighlight = { saveAsHighlight, highlightTitle ->
                    showShareStoryAudienceSheet = false
                    val uri = pendingUploadStoryUri ?: return@ShareStoryAudienceSheet
                    pendingUploadStoryUri = null
                    editingStoryImageUri = null
                    effectiveStoryVm.uploadStory(
                        context = context,
                        uri = uri,
                        audienceType = "public",
                        isHighlight = saveAsHighlight,
                        highlightTitle = highlightTitle
                    )
                    if (saveAsHighlight) {
                        com.chroma.studio.ui.components.ToastManager.showToast("Story saved as Highlight! Lives forever ✨")
                    } else {
                        com.chroma.studio.ui.components.ToastManager.showToast("Sharing your story... 🌟")
                    }
                },
                onShareOnlyFriendsWithHighlight = { saveAsHighlight, highlightTitle ->
                    showShareStoryAudienceSheet = false
                    val uri = pendingUploadStoryUri ?: return@ShareStoryAudienceSheet
                    pendingUploadStoryUri = null
                    editingStoryImageUri = null
                    effectiveStoryVm.uploadStory(
                        context = context,
                        uri = uri,
                        audienceType = "only_friends",
                        customAudienceIds = onlyFriends,
                        isHighlight = saveAsHighlight,
                        highlightTitle = highlightTitle
                    )
                    if (saveAsHighlight) {
                        com.chroma.studio.ui.components.ToastManager.showToast("Shared & saved to Highlights! ⭐✨")
                    } else {
                        com.chroma.studio.ui.components.ToastManager.showToast("Shared with Only Friend! ⭐")
                    }
                },
                onEditOnlyFriends = { showOnlyFriendsManagementSheet = true },
                onlyFriendsCount = onlyFriends.size
            )
        }

        ChatAttachmentAndScheduleModals(
            isStickerPickerOpen = isStickerPickerOpen,
            onDismissStickerPicker = { isStickerPickerOpen = false },
            onOpenStickerStudio = { isStickerStudioOpen = true },
            isStickerStudioOpen = isStickerStudioOpen,
            onDismissStickerStudio = { isStickerStudioOpen = false },
            onStickerSelected = { sendStickerMessage(it) },
            isFlashVideoPickerOpen = isFlashVideoPickerOpen,
            onDismissFlashVideoPicker = { isFlashVideoPickerOpen = false },
            onFlashVideoSelected = { selectedFlash ->
                if (chatViewModel != null && !activeChatId.startsWith("mock_")) {
                    chatViewModel.sendFlashVideo(activeChatId, selectedFlash)
                }
            },
            isMusicPickerOpen = isMusicPickerOpen,
            onDismissMusicPicker = { isMusicPickerOpen = false },
            onMusicSelected = { selection ->
                isMusicPickerOpen = false
                if (chatViewModel != null && !activeChatId.startsWith("mock_")) {
                    chatViewModel.sendMusicTrack(activeChatId, selection)
                } else {
                    showToast("Shared ${selection.title} · ${selection.artist}")
                }
            },
            isLocationPickerOpen = isLocationPickerOpen,
            onDismissLocationPicker = { isLocationPickerOpen = false },
            activeChatId = activeChatId,
            onSendLocation = { lat, lng, finalLabel ->
                isLocationPickerOpen = false
                if (chatViewModel != null && !activeChatId.startsWith("mock_")) {
                    chatViewModel.sendLocationMessage(
                        roomId = activeChatId,
                        lat = lat,
                        lng = lng,
                        label = finalLabel
                    )
                } else {
                    showToast("Shared pin: $finalLabel")
                }
            },
            isScheduleMessageDialogOpen = isScheduleMessageDialogOpen,
            onDismissScheduleDialog = { isScheduleMessageDialogOpen = false },
            draftPreview = inputText.trim(),
            onScheduleConfirmed = { sendAt, formattedTime ->
                val textToSchedule = inputText.trim()
                isScheduleMessageDialogOpen = false
                if (textToSchedule.isNotBlank() && chatViewModel != null && !activeChatId.startsWith("mock_")) {
                    inputText = ""
                    chatViewModel.saveDraft(activeChatId, "")
                    chatViewModel.scheduleMessage(activeChatId, textToSchedule, sendAt) {
                        showToast("Scheduled for $formattedTime")
                    }
                }
            }
        )

        if (showOnlyFriendsManagementSheet) {
            OnlyFriendsManagementSheet(
                storyViewModel = effectiveStoryVm,
                onDismissRequest = { showOnlyFriendsManagementSheet = false }
            )
        }



        // Centralized Chat Media Dispatcher (handles single or batch image_stack with validation and compression)
        val dispatchChatMedia: (List<Uri>, String?, Boolean) -> Unit = sendMediaLabel@{ uris, caption, isViewOnce ->
            val replyQuoteSnapshot = activeReplyQuote

            // 1. Enforce 100 MB video size limit
            val oversizedVideo = uris.firstOrNull { ChatMediaLimiter.isVideoUri(context, it) && ChatMediaLimiter.getMediaSizeBytes(context, it) > ChatMediaLimiter.MAX_VIDEO_SIZE_BYTES }
            if (oversizedVideo != null) {
                val size = ChatMediaLimiter.getMediaSizeBytes(context, oversizedVideo)
                showToast("Video exceeds 100 MB limit (${ChatMediaLimiter.formatFileSize(size)}). Please choose a smaller video.")
                return@sendMediaLabel
            }

            // 2. Enforce 100 MB photos batch size limit
            val totalPhotoBytes = uris.filter { !ChatMediaLimiter.isVideoUri(context, it) }.sumOf { ChatMediaLimiter.getMediaSizeBytes(context, it) }
            if (totalPhotoBytes > ChatMediaLimiter.MAX_PHOTOS_BATCH_SIZE_BYTES) {
                showToast("Photos batch exceeds 100 MB limit (${ChatMediaLimiter.formatFileSize(totalPhotoBytes)}). Please select fewer photos.")
                return@sendMediaLabel
            }

            if (uris.size > 1 && isViewOnce) {
                for (uri in uris) {
                    val isVideo = ChatMediaLimiter.isVideoUri(context, uri)
                    if (chatViewModel == null || activeChatId.startsWith("mock_")) {
                        val voMsg = ChatMessage(
                            id = "m_${System.currentTimeMillis()}_${uris.indexOf(uri)}",
                            senderId = currentUser.id,
                            senderName = currentUser.name,
                            mediaType = if (isVideo) "video" else "image",
                            localUri = uri.toString(),
                            mediaUrl = uri.toString(),
                            text = caption?.takeIf { it.isNotBlank() },
                            time = getCurrentTimeFormatted(),
                            status = "sent",
                            replyTo = replyQuoteSnapshot,
                            viewOnce = true
                        )
                        chats = chats.map { if (it.id == activeChatId) it.copy(messages = it.messages + voMsg) else it }
                    } else {
                        chatViewModel.sendMediaUri(
                            context = context,
                            uri = uri,
                            caption = caption ?: "",
                            replyToMessageId = replyQuoteSnapshot?.messageId,
                            explicitMessageType = if (isVideo) "video" else "image",
                            viewOnce = true
                        )
                    }
                }
                SoundManager.playSend()
                showToast("Sending ${uris.size} view once items…")
            } else if (uris.size > 1) {
                val newMediaMsg = ChatMessage(
                    id = "m_${System.currentTimeMillis()}",
                    senderId = currentUser.id,
                    senderName = currentUser.name,
                    mediaType = "image_stack",
                    mediaUrls = uris.map { it.toString() },
                    mediaUrl = uris.first().toString(),
                    text = caption?.takeIf { it.isNotBlank() },
                    time = getCurrentTimeFormatted(),
                    status = "sent",
                    replyTo = replyQuoteSnapshot
                )

                if (chatViewModel == null || activeChatId.startsWith("mock_")) {
                    chats = chats.map { if (it.id == activeChatId) it.copy(messages = it.messages + newMediaMsg) else it }
                } else {
                    for (uri in uris) {
                        val isVideo = ChatMediaLimiter.isVideoUri(context, uri)
                        chatViewModel.sendMediaUri(
                            context = context,
                            uri = uri,
                            caption = caption ?: "",
                            replyToMessageId = replyQuoteSnapshot?.messageId,
                            explicitMessageType = if (isVideo) "video" else "image"
                        )
                    }
                }

                SoundManager.playSend()
                showToast("Sending ${uris.size} items…")
            } else if (uris.isNotEmpty()) {
                val uri = uris.first()
                val isVideo = ChatMediaLimiter.isVideoUri(context, uri)
                val newMediaMsg = ChatMessage(
                    id = "m_${System.currentTimeMillis()}",
                    senderId = currentUser.id,
                    senderName = currentUser.name,
                    mediaType = if (isVideo) "video" else "image",
                    localUri = uri.toString(),
                    mediaUrl = uri.toString(),
                    mediaUrls = listOf(uri.toString()),
                    text = caption?.takeIf { it.isNotBlank() },
                    time = getCurrentTimeFormatted(),
                    status = "sent",
                    replyTo = replyQuoteSnapshot,
                    viewOnce = isViewOnce
                )

                if (chatViewModel == null || activeChatId.startsWith("mock_")) {
                    chats = chats.map { if (it.id == activeChatId) it.copy(messages = it.messages + newMediaMsg) else it }
                } else {
                    chatViewModel.sendMediaUri(
                        context = context,
                        uri = uri,
                        caption = caption ?: "",
                        replyToMessageId = replyQuoteSnapshot?.messageId,
                        explicitMessageType = if (isVideo) "video" else "image",
                        viewOnce = isViewOnce
                    )
                }

                SoundManager.playSend()
                showToast(
                    when {
                        isViewOnce && isVideo -> "Sending view once video…"
                        isViewOnce -> "Sending view once photo…"
                        isVideo -> "Sending video…"
                        else -> "Sending photo…"
                    }
                )
            }

            activeReplyQuote = null
            sendAsViewOnce = false
            isGalleryPickerOpen = false
        }

        LaunchedEffect(pendingPlayPhotoPickerUris) {
            val uris = pendingPlayPhotoPickerUris ?: return@LaunchedEffect
            pendingPlayPhotoPickerUris = null
            dispatchChatMedia(uris, "", sendAsViewOnce)
        }

        // Custom In-App Gallery Picker Modal
        if (isGalleryPickerOpen) {
            CustomGalleryPickerModal(
                onDismiss = {
                    sendAsViewOnce = false
                    isGalleryPickerOpen = false
                },
                onLaunchCamera = {
                    isGalleryPickerOpen = false
                    launchCamera()
                },
                onRequestMediaPermission = {
                    mediaPermissionLauncher.launch(PermissionHelper.getMediaPermissions())
                },
                showViewOnceToggle = true,
                isViewOnce = sendAsViewOnce,
                onToggleViewOnce = { sendAsViewOnce = !sendAsViewOnce },
                onSendMedia = { uris, caption ->
                    dispatchChatMedia(uris, caption, sendAsViewOnce)
                },
                onEditMedia = { uris, startIndex, caption ->
                    isGalleryPickerOpen = false
                    editingChatPhotoUris = uris
                    editingChatPhotoInitialIndex = startIndex
                    editingChatCaption = caption
                }
            )
        }

        // Dedicated Multi-Photo Editor for Chat (Swipe left/right, edit, and send)
        if (editingChatPhotoUris != null && editingChatPhotoUris!!.isNotEmpty()) {
            val chatEditorUris = editingChatPhotoUris!!
            val initialIdx = editingChatPhotoInitialIndex.coerceIn(0, chatEditorUris.size - 1)
            PostStudioScreen(
                initialPhotoUri = chatEditorUris[initialIdx],
                initialPhotoUris = chatEditorUris,
                initialIndex = initialIdx,
                exportButtonLabel = "Send",
                onExportSuccess = { singleEditedUri ->
                    val urisToSend = listOf(singleEditedUri)
                    val caption = editingChatCaption
                    val viewOnce = sendAsViewOnce
                    editingChatPhotoUris = null
                    editingChatCaption = null
                    dispatchChatMedia(urisToSend, caption, viewOnce)
                },
                onExportAllSuccess = { allEditedUris ->
                    val urisToSend = allEditedUris
                    val caption = editingChatCaption
                    val viewOnce = sendAsViewOnce
                    editingChatPhotoUris = null
                    editingChatCaption = null
                    dispatchChatMedia(urisToSend, caption, viewOnce)
                },
                onBack = {
                    editingChatPhotoUris = null
                    isGalleryPickerOpen = true
                }
            )
        }

        // Authentic Apple iOS In-App Camera Screen (CameraX viewfinder, concentric shutter, zoom capsule, mode strip, photo review)

        if (isIosCameraOpen) {

            IosCameraScreen(

                onDismiss = {
                    sendAsViewOnce = false
                    isIosCameraOpen = false
                },

                showViewOnceToggle = true,

                isViewOnce = sendAsViewOnce,

                onToggleViewOnce = { sendAsViewOnce = !sendAsViewOnce },

                onPhotoCaptured = { uri, caption ->

                    val viewOnce = sendAsViewOnce
                    sendAsViewOnce = false
                    isIosCameraOpen = false

                    sendCapturedPhoto(uri, caption, viewOnce = viewOnce)

                },

                onVideoCaptured = { uri, caption ->

                    val viewOnce = sendAsViewOnce
                    sendAsViewOnce = false
                    isIosCameraOpen = false

                    sendCapturedVideo(uri, caption, viewOnce = viewOnce)

                }

            )

        }



        // Custom Inbuilt File Manager Modal

        if (isFileManagerOpen) {

            CustomFileManagerModal(
                onDismiss = { isFileManagerOpen = false },
                onSendFiles = { files, caption ->
                    val replyQuoteSnapshot = activeReplyQuote
                    if (chatViewModel != null && !activeChatId.startsWith("mock_")) {
                        chatViewModel.sendFileItems(
                            context = context,
                            files = files,
                            caption = caption,
                            replyToMessageId = replyQuoteSnapshot?.messageId
                        )
                        SoundManager.playSend()
                        showToast(
                            if (files.size > 1) "Sending ${files.size} files…"
                            else "Sending ${files.firstOrNull()?.name ?: "file"}…"
                        )
                    } else if (files.size > 1) {
                        val newFileMsg = ChatMessage(
                            id = "m_${System.currentTimeMillis()}",
                            senderId = currentUser.id,
                            senderName = currentUser.name,
                            mediaType = "file_stack",
                            fileItems = files,
                            text = caption.takeIf { it.isNotBlank() } ?: "${files.size} documents attached",
                            time = getCurrentTimeFormatted(),
                            status = "sent",
                            replyTo = replyQuoteSnapshot
                        )
                        chats = chats.map { if (it.id == activeChatId) it.copy(messages = it.messages + newFileMsg) else it }
                        SoundManager.playSend()
                        showToast("${files.size} files sent ✨")
                    } else if (files.isNotEmpty()) {
                        val file = files.first()
                        val newFileMsg = ChatMessage(
                            id = "m_${System.currentTimeMillis()}",
                            senderId = currentUser.id,
                            senderName = currentUser.name,
                            mediaType = "file",
                            fileName = file.name,
                            fileSize = file.size,
                            localUri = file.uri,
                            fileItems = listOf(file),
                            text = caption.takeIf { it.isNotBlank() },
                            time = getCurrentTimeFormatted(),
                            status = "sent",
                            replyTo = replyQuoteSnapshot
                        )
                        chats = chats.map { if (it.id == activeChatId) it.copy(messages = it.messages + newFileMsg) else it }
                        SoundManager.playSend()
                        showToast("File sent ✨")
                    }
                    activeReplyQuote = null
                    isFileManagerOpen = false
                }
            )

        }



        ChatNewChatAndGroupOverlayHost(
            isNewMessageModalOpen = isNewMessageModalOpen,
            onDismissNewMessage = { isNewMessageModalOpen = false },
            isCreateGroupModalOpen = isCreateGroupModalOpen,
            onDismissCreateGroup = { isCreateGroupModalOpen = false },
            onOpenCreateGroup = {
                isNewMessageModalOpen = false
                isCreateGroupModalOpen = true
            },
            userProfiles = userProfiles,
            currentUid = currentUid,
            currentUser = currentUser,
            chats = chats,
            onChatsChange = { chats = it },
            chatViewModel = chatViewModel,
            onOpenRoom = { roomId ->
                activeChatId = roomId
                isInsideChat = true
            },
            onToast = { showToast(it) }
        )



        // Apple / Liquid System Permission Explanation Dialog

        permissionToExplain?.let { permType ->

            PermissionExplanationModal(

                type = permType,

                onDismiss = { permissionToExplain = null },

                onGrant = {

                    permissionToExplain = null

                    when (permType) {

                        PermissionRequestType.MICROPHONE -> audioPermissionLauncher.launch(PermissionHelper.RECORD_AUDIO_PERMISSION)

                        PermissionRequestType.CAMERA -> cameraPermissionLauncher.launch(PermissionHelper.CAMERA_PERMISSION)

                        PermissionRequestType.GALLERY -> mediaPermissionLauncher.launch(PermissionHelper.getMediaPermissions())

                        PermissionRequestType.SPEECH -> speechPermissionLauncher.launch(PermissionHelper.RECORD_AUDIO_PERMISSION)
                        PermissionRequestType.MUSIC -> mediaPermissionLauncher.launch(PermissionHelper.getAudioPermissions())

                    }

                },

                onOpenSettings = {

                    permissionToExplain = null

                    PermissionHelper.openAppSettings(context)

                }

            )

        }



        // Apple iOS Alert Dialog: Clear Chat

        if (showClearChatDialog) {

            IosAlertDialog(

                title = "Clear Conversation?",

                message = "All messages in this chat will be permanently cleared from this device. This action cannot be undone.",

                actions = listOf(

                    IosAlertAction(

                        title = "Cancel",

                        isCancel = true,

                        onClick = { showClearChatDialog = false }

                    ),

                    IosAlertAction(

                        title = "Clear Chat",

                        isDestructive = true,

                        onClick = {

                            chats = chats.map { if (it.id == activeChatId) it.copy(messages = emptyList(), pinnedMessage = null) else it }

                            if (chatViewModel != null && !activeChatId.startsWith("mock_")) {

                                chatViewModel.clearChatHistory(activeChatId)

                            }

                            showClearChatDialog = false

                            showToast("Conversation cleared")

                        }

                    )

                ),

                onDismiss = { showClearChatDialog = false }

            )

        }



        // Apple iOS Alert Dialog: Block / Unblock Contact

        // Apple iOS Alert Dialog: Block Contact OR Leave Group

        if (showBlockUserDialog) {

            val isGroupChat = activeChat.type == "group"

            val isCurrentlyBlocked = activeChat.isBlocked || (activeChat.otherUserId != null && activeChat.otherUserId in blockedUserIds)



            if (isGroupChat) {

                IosAlertDialog(

                    title = "Leave \"${activeChat.name}\"?",

                    message = "Are you sure you want to leave this group? You will no longer receive messages or updates.",

                    actions = listOf(

                        IosAlertAction(

                            title = "Cancel",

                            isCancel = true,

                            onClick = { showBlockUserDialog = false }

                        ),

                        IosAlertAction(

                            title = "Leave Group",

                            isDestructive = true,

                            onClick = {

                                showBlockUserDialog = false

                                isInsideChat = false

                                chats = chats.filter { it.id != activeChatId }

                                if (chatViewModel != null && !activeChatId.startsWith("mock_")) {

                                    chatViewModel.leaveGroup(activeChatId)

                                    chatViewModel.closeChat()

                                }

                                SoundManager.playReaction()

                                showToast("You left \"${activeChat.name}\"")

                            }

                        )

                    ),

                    onDismiss = { showBlockUserDialog = false }

                )

            } else {

                IosAlertDialog(

                    title = if (isCurrentlyBlocked) "Unblock ${activeChat.name}?" else "Block ${activeChat.name}?",

                    message = if (isCurrentlyBlocked) {

                        "Unblocking will allow ${activeChat.name} to send you messages and call you again."

                    } else {

                        "Blocked contacts will no longer be able to call you or send you messages."

                    },

                    actions = listOf(

                        IosAlertAction(

                            title = "Cancel",

                            isCancel = true,

                            onClick = { showBlockUserDialog = false }

                        ),

                        IosAlertAction(

                            title = if (isCurrentlyBlocked) "Unblock" else "Block",

                            isDestructive = !isCurrentlyBlocked,

                            isDefault = isCurrentlyBlocked,

                            onClick = {
                                val nextBlocked = !isCurrentlyBlocked
                                chats = chats.map { if (it.id == activeChatId) it.copy(isBlocked = nextBlocked) else it }
                                val targetUid = activeChat.otherUserId ?: activeChat.participantUids.firstOrNull { it != currentUid }
                                if (targetUid != null && chatViewModel != null) {
                                    chatViewModel.toggleBlockUser(targetUid, nextBlocked)
                                }
                                showBlockUserDialog = false
                                showToast(if (nextBlocked) "${activeChat.name} blocked" else "${activeChat.name} unblocked")
                            }

                        )

                    ),

                    onDismiss = { showBlockUserDialog = false }

                )

            }

        }



        // Apple iOS Alert Dialog: Report User

        if (showReportUserDialog) {

            IosAlertDialog(

                title = "Report ${activeChat.name}?",

                message = "The last 5 messages from this chat will be forwarded to support. No one in this conversation will be notified.",

                actions = listOf(

                    IosAlertAction(

                        title = "Cancel",

                        isCancel = true,

                        onClick = { showReportUserDialog = false }

                    ),

                    IosAlertAction(
                        title = "Report Contact",
                        isDestructive = true,
                        onClick = {
                            val targetUid = activeChat.otherUserId ?: activeChat.participantUids.firstOrNull { it != currentUid }
                            val last5Snippets = allMessages.takeLast(5).map { m ->
                                "[${m.senderName}]: ${m.text ?: m.fileName ?: m.mediaType ?: "Media"}"
                            }
                            if (targetUid != null && chatViewModel != null) {
                                chatViewModel.reportUser(
                                    reportedUserId = targetUid,
                                    roomId = activeChatId,
                                    reason = "Inappropriate chat behavior",
                                    snippetMessages = last5Snippets
                                )
                            }
                            showReportUserDialog = false
                            showToast("Report submitted for review")
                        }
                    )

                ),

                onDismiss = { showReportUserDialog = false }

            )

        }

        messagePendingReport?.let { targetMsg ->
            ChatMessageReportDialog(
                targetMsg = targetMsg,
                activeChatId = activeChatId,
                onDismiss = { messagePendingReport = null },
                onToast = { showToast(it) }
            )
        }



        // Apple iOS Message Long-Press Context Menu

        ChatContextAndSharedGalleryHost(
            selectedMessageForContextMenu = selectedMessageForContextMenu,
            onDismissContextMenu = { selectedMessageForContextMenu = null },
            isSharedGalleryOpen = isSharedGalleryOpen,
            onDismissSharedGallery = { isSharedGalleryOpen = false },
            activeChat = activeChat,
            activeChatId = activeChatId,
            currentUser = currentUser,
            starredMessageIds = starredMessageIds,
            onStarredIdsChange = { starredMessageIds = it },
            chats = chats,
            onChatsChange = { chats = it },
            selectedMessageIds = selectedMessageIds,
            chatViewModel = chatViewModel,
            onSelectForReply = { activeReplyQuote = it },
            onStartEdit = { msg ->
                editingMessageId = msg.id
                editingOriginalText = msg.text ?: ""
                inputText = msg.text ?: ""
                activeReplyQuote = null
            },
            onForwardMsg = { messageToForward = it },
            onInfoMsg = { selectedMessageForInfo = it },
            currentUid = currentUid,
            onEmojiPickerMsg = { msg ->
                messageForEmojiPicker = msg
                isEmojiReactionPickerOpen = true
            },
            onReportMsg = { messagePendingReport = it },
            onDeleteMsg = {
                selectedMessageForContextMenu = null
                messagePendingDelete = it
            },
            onSwitchToDirectRoom = { activeChatId = it },
            onToast = { showToast(it) }
        )



        ChatForwardReactionAndPollModals(
            isEmojiReactionPickerOpen = isEmojiReactionPickerOpen,
            messageForEmojiPicker = messageForEmojiPicker,
            onDismissEmojiPicker = {
                isEmojiReactionPickerOpen = false
                messageForEmojiPicker = null
            },
            onEmojiReactionSelected = { targetMsg, emoji ->
                chats = chats.map { c ->
                    if (c.id == activeChatId) {
                        c.copy(
                            messages = c.messages.map { m ->
                                if (m.id == targetMsg.id) toggleOrUpdateReaction(m, emoji) else m
                            }
                        )
                    } else c
                }
                if (chatViewModel != null && !activeChatId.startsWith("mock_")) {
                    chatViewModel.toggleReaction(targetMsg.id, emoji)
                }
                SoundManager.playReaction()
                showToast("Reacted $emoji")
                isEmojiReactionPickerOpen = false
                messageForEmojiPicker = null
            },
            selectedMessageForInfo = selectedMessageForInfo,
            onDismissMessageInfo = { selectedMessageForInfo = null },
            activeChat = activeChat,
            userProfiles = userProfiles,
            currentUid = currentUid,
            currentUser = currentUser,
            messageToForward = messageToForward,
            onDismissForward = { messageToForward = null },
            allChats = chats,
            onForwardToChat = { msg, targetChat ->
                val newFwdMsg = msg.copy(
                    id = "fwd_${System.currentTimeMillis()}",
                    senderId = currentUser.id,
                    senderName = currentUser.name,
                    time = getCurrentTimeFormatted(),
                    status = "sent"
                )
                chats = chats.map { c ->
                    if (c.id == targetChat.id) c.copy(messages = c.messages + newFwdMsg) else c
                }
                if (chatViewModel != null && !targetChat.id.startsWith("mock_")) {
                    chatViewModel.forwardMessage(
                        message = com.chroma.studio.model.ChatMessage(
                            text = msg.text ?: "",
                            senderId = currentUser.id,
                            imageUrl = msg.mediaUrl,
                            mediaUrl = msg.mediaUrl,
                            mediaType = msg.mediaType,
                            isForwarded = true
                        ),
                        targetRoomId = targetChat.id
                    )
                }
                showToast("Forwarded to ${targetChat.name}")
            },
            activePollForDetails = activePollForDetails,
            onDismissPollDetails = { activePollForDetails = null },
            onClosePoll = { poll ->
                activePollForDetails = poll.copy(isClosed = true)
                if (chatViewModel != null && !activeChatId.startsWith("mock_")) {
                    chatViewModel.closePoll(poll.id)
                }
                chats = chats.map { c ->
                    if (c.id == activeChatId) {
                        c.copy(
                            messages = c.messages.map { m ->
                                if (m.id == poll.id && m.pollData != null) {
                                    m.copy(pollData = m.pollData.copy(isClosed = true))
                                } else m
                            }
                        )
                    } else c
                }
                showToast("Poll closed. Voting ended.")
            }
        )



        // Shared gallery now rendered inside ChatContextAndSharedGalleryHost



        // Dynamic Island HUD System (Routes Toasts, Notifications, Calls, Recording, Hardware Alerts)

        DynamicNotchIsland(

            notification = islandNotification,

            isCallActive = isCallBannerActive,

            callDurationSec = callDurationSeconds,

            callContactName = activeChat.name,

            callAvatarUrl = activeChat.avatar,

            isRecording = isVoiceRecording && imeVisible,

            recordingDurationSec = recorderDuration,

            globeStyle = currentGlobeStyle,

            onGlobeStyleChange = { gStyle ->

                currentGlobeStyle = gStyle

                settingsManager.globeStyle = gStyle

                showToast("Voice Globe set to ${gStyle.title}")

            },

            onIslandClick = {

                if (isCallBannerActive) {

                    isFullCallModalOpen = true

                }

            },

            onEndCall = {
                isCallBannerActive = false
                isFullCallModalOpen = false
                chatViewModel?.endCall()
                showToast("Call ended")
            },

            onStopRecording = { finishVoiceRecording() },

            onCancelRecording = { cancelVoiceRecording() },

            onDismissNotification = {

                islandNotification = null

            },

            modifier = Modifier.align(Alignment.TopCenter)

        )
    }

}



internal fun groupContinuousMediaMessages(messages: List<ChatMessage>): List<ChatMessage> {

    if (messages.size <= 1) return messages

    val result = ArrayList<ChatMessage>(messages.size)

    var i = 0

    while (i < messages.size) {

        val current = messages[i]

        val isMedia = isStackableMedia(current)

        if (isMedia) {

            val group = mutableListOf(current)

            var j = i + 1

            while (j < messages.size) {

                val next = messages[j]

                val nextIsMedia = isStackableMedia(next)

                if (nextIsMedia && next.senderId == current.senderId) {

                    group.add(next)

                    j++

                } else {

                    break

                }

            }

            if (group.size > 1) {

                val allUrls = mutableListOf<String>()

                group.forEach { msg ->

                    if (msg.mediaUrls.isNotEmpty()) {

                        allUrls.addAll(msg.mediaUrls)

                    } else if (!msg.mediaUrl.isNullOrBlank()) {

                        allUrls.add(msg.mediaUrl)

                    } else if (!msg.localUri.isNullOrBlank()) {

                        allUrls.add(msg.localUri)

                    }

                }

                val lastMsg = group.last()

                val mergedText = group.mapNotNull { it.text?.takeIf { t -> t.isNotBlank() } }

                    .distinct()

                    .joinToString("\n")

                    .takeIf { it.isNotBlank() }

                val mergedReactions = mutableMapOf<String, Int>()

                group.forEach { msg ->

                    msg.reactions.forEach { (emoji, count) ->

                        mergedReactions[emoji] = (mergedReactions[emoji] ?: 0) + count

                    }

                }

                val mergedMsg = lastMsg.copy(

                    id = lastMsg.id,

                    mediaType = "image_stack",

                    mediaUrls = allUrls.distinct(),

                    mediaUrl = allUrls.firstOrNull(),

                    text = mergedText,

                    reactions = mergedReactions,

                    userReaction = group.firstNotNullOfOrNull { it.userReaction },

                    stackedMessageIds = group.flatMap { it.expandedMessageIds() }.distinct()

                )

                result.add(mergedMsg)

                i = j

            } else {

                result.add(current)

                i++

            }

        } else {

            result.add(current)

            i++

        }

    }

    return result

}



private fun isStackableMedia(msg: ChatMessage): Boolean {

    if (msg.viewOnce) return false

    return msg.mediaType in listOf("image", "image_stack") ||

        (msg.mediaType == null && (!msg.mediaUrl.isNullOrBlank() || !msg.localUri.isNullOrBlank() || msg.mediaUrls.isNotEmpty()))

}

private fun mapRoomsToConversations(
    rooms: List<com.chroma.studio.model.ChatRoom>,
    currentUid: String,
    userProfiles: Map<String, com.chroma.studio.model.UserProfile>,
    onlineUsersPresence: Map<String, com.chroma.studio.data.UserPresence>,
    typingStatuses: Map<String, Map<String, String>>,
    mutedChatIds: Set<String>,
    blockedUserIds: Set<String>,
    outboxStatuses: Map<String, com.chroma.studio.chat.data.OutboxRoomStatus>,
    forceArchived: Boolean
): List<ChatConversation> {
    return rooms.map { room ->
        val oUid = if (!room.isGroup) room.participants.firstOrNull { it != currentUid } else null
        val oProfile = oUid?.let { userProfiles[it] }
        val allowO = room.isGroup || (oProfile?.showOnlineStatus != false)
        val presence = if (oUid != null) onlineUsersPresence[oUid] else null
        val isOnline = allowO && !room.isGroup && (presence?.online == true)
        val lastSeenTime = if (allowO) (presence?.lastOnline ?: oProfile?.lastSeen) else null
        val normalizedId = com.chroma.studio.data.OnlineStatusManager.normalizeRoomId(room.id, currentUid, oUid)
        val roomTyping = typingStatuses[room.id] ?: typingStatuses[normalizedId] ?: emptyMap()
        ChatAdapters.toChatConversation(
            room = room,
            currentUid = currentUid,
            userProfiles = userProfiles,
            isOnline = isOnline,
            lastSeenTime = lastSeenTime,
            typingMap = roomTyping,
            localOutboxStatus = outboxStatuses[room.id]
        ).copy(
            isMuted = mutedChatIds.contains(room.id),
            isBlocked = !room.isGroup && oUid != null && blockedUserIds.contains(oUid),
            isArchived = if (forceArchived) true else room.archivedBy.contains(currentUid)
        )
    }
}

@Composable
private fun ChatLocationPickerDialog(
    activeChatId: String,
    onDismiss: () -> Unit,
    onSendLocation: (Double, Double, String) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val colors = LocalChatColors.current
    val locManager = context.getSystemService(android.content.Context.LOCATION_SERVICE) as? android.location.LocationManager
    val hasLocPerm = androidx.core.content.ContextCompat.checkSelfPermission(
        context, android.Manifest.permission.ACCESS_FINE_LOCATION
    ) == android.content.pm.PackageManager.PERMISSION_GRANTED ||
        androidx.core.content.ContextCompat.checkSelfPermission(
            context, android.Manifest.permission.ACCESS_COARSE_LOCATION
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
    val lastGps = if (hasLocPerm && locManager != null) {
        runCatching {
            locManager.getLastKnownLocation(android.location.LocationManager.GPS_PROVIDER)
                ?: locManager.getLastKnownLocation(android.location.LocationManager.NETWORK_PROVIDER)
        }.getOrNull()
    } else null

    var customLabel by remember(activeChatId) { mutableStateOf(if (lastGps != null) "Current Location" else "") }
    val resolvedLat = remember(activeChatId, lastGps) { lastGps?.latitude ?: 37.7749 }
    val resolvedLng = remember(activeChatId, lastGps) { lastGps?.longitude ?: -122.4194 }

    com.chroma.studio.ui.components.AppleDialog(
        title = "Share Location",
        message = if (lastGps != null) {
            String.format(java.util.Locale.US, "GPS Ready: %.4f, %.4f", resolvedLat, resolvedLng)
        } else {
            "Enter a place, landmark, or address to drop a pin in chat."
        },
        primaryButtonText = "Send Pin",
        onPrimaryClick = { onSendLocation(resolvedLat, resolvedLng, customLabel.trim().ifBlank { "Shared Location" }) },
        secondaryButtonText = "Cancel",
        onSecondaryClick = onDismiss,
        onDismiss = onDismiss,
        customContent = {
            OutlinedTextField(
                value = customLabel,
                onValueChange = { customLabel = it },
                singleLine = true,
                label = { Text("Place or label") },
                placeholder = { Text("e.g., Central Park, New York") },
                modifier = Modifier.fillMaxWidth()
            )
        }
    )
}

@Composable
private fun ChatScheduleMessageDialog(
    draftPreview: String,
    onDismiss: () -> Unit,
    onSchedule: (Long, String) -> Unit
) {
    val colors = LocalChatColors.current
    val nowMs = remember { System.currentTimeMillis() }
    val presets = remember(nowMs) {
        listOf(
            "In 15 minutes" to (nowMs + 15L * 60_000L),
            "In 1 hour" to (nowMs + 60L * 60_000L),
            "In 3 hours" to (nowMs + 3L * 60L * 60_000L),
            "Tomorrow (24h)" to (nowMs + 24L * 60L * 60_000L)
        )
    }
    var selectedPresetIdx by remember { mutableIntStateOf(0) }
    val timeFmt = remember { java.text.SimpleDateFormat("EEE, h:mm a", java.util.Locale.getDefault()) }

    com.chroma.studio.ui.components.AppleDialog(
        title = "Schedule Message",
        message = "Send \"${draftPreview.take(60)}\":",
        primaryButtonText = "Schedule",
        onPrimaryClick = {
            val sendAt = presets[selectedPresetIdx].second
            onSchedule(sendAt, timeFmt.format(java.util.Date(sendAt)))
        },
        secondaryButtonText = "Cancel",
        onSecondaryClick = onDismiss,
        onDismiss = onDismiss,
        customContent = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                presets.forEachIndexed { idx, (label, ts) ->
                    val selected = selectedPresetIdx == idx
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) colors.iosBlue.copy(alpha = 0.14f) else colors.cardBg)
                            .clickable { selectedPresetIdx = idx }
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.textDark)
                        Text(timeFmt.format(java.util.Date(ts)), fontSize = 11.sp, color = colors.iosBlue)
                    }
                }
            }
        }
    )
}

private fun getCurrentTimeFormatted(): String {
    return SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
}

private fun toggleOrUpdateReaction(msg: ChatMessage, emoji: String): ChatMessage {
    val prevReaction = msg.userReaction
    val currentReactions = msg.reactions.toMutableMap()
    if (prevReaction == emoji) {
        val count = (currentReactions[emoji] ?: 1) - 1
        if (count <= 0) currentReactions.remove(emoji) else currentReactions[emoji] = count
        return msg.copy(reactions = currentReactions.filterValues { it > 0 }, userReaction = null)
    } else {
        if (prevReaction != null) {
            val prevCount = (currentReactions[prevReaction] ?: 1) - 1
            if (prevCount <= 0) currentReactions.remove(prevReaction) else currentReactions[prevReaction] = prevCount
        }
        val newCount = (currentReactions[emoji] ?: 0) + 1
        currentReactions[emoji] = newCount
        return msg.copy(reactions = currentReactions.filterValues { it > 0 }, userReaction = emoji)
    }
}

@Composable
private fun ChatAttachmentAndScheduleModals(
    isStickerPickerOpen: Boolean,
    onDismissStickerPicker: () -> Unit,
    onOpenStickerStudio: () -> Unit,
    isStickerStudioOpen: Boolean,
    onDismissStickerStudio: () -> Unit,
    onStickerSelected: (StickerItem) -> Unit,
    isFlashVideoPickerOpen: Boolean,
    onDismissFlashVideoPicker: () -> Unit,
    onFlashVideoSelected: (com.chroma.studio.model.FlashVideo) -> Unit,
    isMusicPickerOpen: Boolean,
    onDismissMusicPicker: () -> Unit,
    onMusicSelected: (com.chroma.studio.data.AttachedMusicSelection) -> Unit,
    isLocationPickerOpen: Boolean,
    onDismissLocationPicker: () -> Unit,
    activeChatId: String,
    onSendLocation: (Double, Double, String) -> Unit,
    isScheduleMessageDialogOpen: Boolean,
    onDismissScheduleDialog: () -> Unit,
    draftPreview: String,
    onScheduleConfirmed: (Long, String) -> Unit
) {
    if (isStickerPickerOpen) {
        StickerPickerSheet(
            isOpen = true,
            onDismiss = onDismissStickerPicker,
            onStickerSelected = onStickerSelected,
            onCreateCustomSticker = onOpenStickerStudio
        )
    }
    if (isStickerStudioOpen) {
        StickerStudioModal(
            isOpen = true,
            onDismiss = onDismissStickerStudio,
            onStickerCreated = onStickerSelected
        )
    }
    if (isFlashVideoPickerOpen) {
        FlashVideoPickerSheet(
            onDismissRequest = onDismissFlashVideoPicker,
            onFlashVideoSelected = onFlashVideoSelected
        )
    }
    if (isMusicPickerOpen) {
        com.chroma.studio.ui.components.StoryMusicPickerModal(
            isOpen = true,
            headerTitle = "Share Music",
            onDismiss = onDismissMusicPicker,
            onClipConfirmed = onMusicSelected
        )
    }
    if (isLocationPickerOpen) {
        ChatLocationPickerDialog(
            activeChatId = activeChatId,
            onDismiss = onDismissLocationPicker,
            onSendLocation = onSendLocation
        )
    }
    if (isScheduleMessageDialogOpen) {
        ChatScheduleMessageDialog(
            draftPreview = draftPreview,
            onDismiss = onDismissScheduleDialog,
            onSchedule = onScheduleConfirmed
        )
    }
}

@Composable
private fun ChatForwardReactionAndPollModals(
    isEmojiReactionPickerOpen: Boolean,
    messageForEmojiPicker: ChatMessage?,
    onDismissEmojiPicker: () -> Unit,
    onEmojiReactionSelected: (ChatMessage, String) -> Unit,
    selectedMessageForInfo: ChatMessage?,
    onDismissMessageInfo: () -> Unit,
    activeChat: ChatConversation,
    userProfiles: Map<String, com.chroma.studio.model.UserProfile>,
    currentUid: String,
    currentUser: User,
    messageToForward: ChatMessage?,
    onDismissForward: () -> Unit,
    allChats: List<ChatConversation>,
    onForwardToChat: (ChatMessage, ChatConversation) -> Unit,
    activePollForDetails: PollData?,
    onDismissPollDetails: () -> Unit,
    onClosePoll: (PollData) -> Unit
) {
    if (isEmojiReactionPickerOpen && messageForEmojiPicker != null) {
        EmojiReactionPickerModal(
            onDismiss = onDismissEmojiPicker,
            onSelectEmoji = { emoji -> onEmojiReactionSelected(messageForEmojiPicker, emoji) }
        )
    }
    selectedMessageForInfo?.let { msg ->
        IosMessageInfoModal(
            message = msg,
            isOutgoing = msg.senderId == currentUser.id,
            chat = activeChat,
            userProfiles = userProfiles,
            currentUid = currentUid,
            onDismiss = onDismissMessageInfo
        )
    }
    messageToForward?.let { msg ->
        IosForwardMessageModal(
            chats = allChats,
            onDismiss = onDismissForward,
            onSelectChat = { targetChat -> onForwardToChat(msg, targetChat) }
        )
    }
    activePollForDetails?.let { poll ->
        IosPollDetailsModal(
            poll = poll,
            currentUser = currentUser,
            onClosePoll = if (!poll.isClosed) {
                { onClosePoll(poll) }
            } else null,
            onDismiss = onDismissPollDetails
        )
    }
}

@Composable
private fun ChatContactDrawerOverlayHost(
    visible: Boolean,
    activeChat: ChatConversation,
    activeChatId: String,
    chats: List<ChatConversation>,
    lockedChatIds: Set<String>,
    chatViewModel: com.chroma.studio.viewmodel.ChatViewModel?,
    callActions: com.chroma.studio.chat.ui.components.ChatCallActions,
    onDismiss: () -> Unit,
    onChatsChange: (List<ChatConversation>) -> Unit,
    onActiveChatIdChange: (String) -> Unit,
    onExitChat: () -> Unit,
    onOpenSearchInside: () -> Unit,
    onToggleLockChat: () -> Unit,
    onReportUser: () -> Unit,
    onBlockUser: () -> Unit,
    onImageClick: (String) -> Unit,
    onToast: (String) -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInHorizontally(
            initialOffsetX = { it },
            animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow)
        ) + fadeIn(animationSpec = tween(220)),
        exit = slideOutHorizontally(
            targetOffsetX = { it },
            animationSpec = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMedium)
        ) + fadeOut(animationSpec = tween(180)),
        modifier = Modifier.fillMaxSize()
    ) {
        ContactInfoDrawer(
            chat = activeChat,
            onClose = onDismiss,
            onAudioCall = {
                onDismiss()
                callActions.startAudioCall(activeChat)
            },
            onVideoCall = {
                onDismiss()
                callActions.startVideoCall(activeChat)
            },
            onSearchMessages = {
                onDismiss()
                onOpenSearchInside()
            },
            onMailClick = { onToast("Mail composer opened for ${activeChat.name}") },
            onSendMessage = onDismiss,
            onShareProfile = { onToast("Profile link copied for ${activeChat.name}") },
            onAddToFavorites = {
                chatViewModel?.toggleFavorite(activeChatId, true)
                onToast("Added ${activeChat.name} to Favorites")
            },
            onMuteNotifications = {
                val nextMuted = !activeChat.isMuted
                onChatsChange(chats.map { if (it.id == activeChatId) it.copy(isMuted = nextMuted) else it })
                chatViewModel?.muteChat(activeChatId, nextMuted)
                onToast(if (nextMuted) "Notifications muted" else "Notifications unmuted")
            },
            isChatLocked = activeChatId in lockedChatIds,
            onToggleLockChat = {
                val wasLocked = activeChatId in lockedChatIds
                onToggleLockChat()
                if (!wasLocked) onDismiss()
            },
            onReportUser = onReportUser,
            onBlockUser = onBlockUser,
            onUpdateGroupAvatar = { newIcon ->
                onChatsChange(chats.map { if (it.id == activeChatId) it.copy(avatar = newIcon) else it })
                chatViewModel?.updateGroupImage(activeChatId, newIcon)
                onToast("Group icon updated successfully")
            },
            onUpdateGroupBanner = { newBanner ->
                onChatsChange(chats.map { if (it.id == activeChatId) it.copy(banner = newBanner) else it })
                chatViewModel?.updateGroupImage(activeChatId, newBanner)
                onToast("Group cover updated successfully")
            },
            onUpdateGroupName = { newName ->
                onChatsChange(chats.map { if (it.id == activeChatId) it.copy(name = newName) else it })
                chatViewModel?.updateGroupName(activeChatId, newName)
                onToast("Group subject updated to $newName")
            },
            onUpdateGroupBio = { newBio ->
                onChatsChange(chats.map { if (it.id == activeChatId) it.copy(bio = newBio) else it })
                chatViewModel?.updateGroupDescription(activeChatId, newBio)
                onToast("Group description updated")
            },
            onAddGroupMembers = { newMembers ->
                onChatsChange(chats.map { if (it.id == activeChatId) it.copy(members = (it.members ?: emptyList()) + newMembers) else it })
                chatViewModel?.addParticipants(activeChatId, newMembers.map { it.id })
                onToast("Added ${newMembers.size} participants")
            },
            onToggleMemberAdmin = { member ->
                val isAdmin = member.role.contains("Admin", ignoreCase = true)
                onChatsChange(
                    chats.map { c ->
                        if (c.id == activeChatId) {
                            c.copy(
                                members = c.members?.map { m ->
                                    if (m.name == member.name) m.copy(role = if (isAdmin) "Member" else "Group Admin") else m
                                }
                            )
                        } else c
                    }
                )
                if (isAdmin) chatViewModel?.demoteAdmin(activeChatId, member.id)
                else chatViewModel?.makeAdmin(activeChatId, member.id)
                onToast("Updated permissions for ${member.name}")
            },
            onRemoveGroupMember = { member ->
                onChatsChange(
                    chats.map { c ->
                        if (c.id == activeChatId) c.copy(members = c.members?.filter { it.name != member.name }) else c
                    }
                )
                chatViewModel?.removeParticipant(activeChatId, member.id)
                onToast("Removed ${member.name} from group")
            },
            onDirectMessageMember = { member ->
                val existingDirect = chats.firstOrNull { it.name.equals(member.name, ignoreCase = true) && it.type != "group" }
                if (existingDirect != null) {
                    onActiveChatIdChange(existingDirect.id)
                    onDismiss()
                    onToast("Opened chat with ${member.name}")
                } else {
                    chatViewModel?.startChat(member.id) { roomId ->
                        onActiveChatIdChange(roomId)
                        chatViewModel.openChat(roomId)
                        onDismiss()
                        onToast("Opened chat with ${member.name}")
                    }
                }
            },
            onLeaveGroup = {
                onChatsChange(chats.filter { it.id != activeChatId })
                chatViewModel?.leaveGroup(activeChatId)
                chatViewModel?.closeChat()
                onDismiss()
                onExitChat()
                onToast("You left the group")
            },
            onImageClick = onImageClick,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun ChatAppearanceOverlayHost(
    visible: Boolean,
    currentBubbleStyle: BubbleStyleType,
    onBubbleStyleChange: (BubbleStyleType) -> Unit,
    currentGlobeStyle: VoiceGlobeStyleType,
    onGlobeStyleChange: (VoiceGlobeStyleType) -> Unit,
    accentColor: AccentColorType,
    currentCustomCorners: CustomCornerConfig,
    onCustomCornersChange: (CustomCornerConfig) -> Unit,
    currentAnimationStyle: BubbleAnimationStyle,
    onAnimationStyleChange: (BubbleAnimationStyle) -> Unit,
    settingsManager: SettingsManager,
    onAppearanceToggle: () -> Unit,
    onAccentCycle: () -> Unit,
    onSelectAccent: (AccentColorType) -> Unit,
    onOpenWallpaperPicker: () -> Unit,
    onClose: () -> Unit,
    initialSubScreen: AppearanceSubScreen,
    onToast: (String) -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInHorizontally(
            initialOffsetX = { it },
            animationSpec = spring(dampingRatio = 0.90f, stiffness = Spring.StiffnessMedium)
        ) + fadeIn(animationSpec = tween(140)),
        exit = slideOutHorizontally(
            targetOffsetX = { it },
            animationSpec = spring(dampingRatio = 0.92f, stiffness = Spring.StiffnessMedium)
        ) + fadeOut(animationSpec = tween(120)),
        modifier = Modifier.fillMaxSize().zIndex(15f)
    ) {
        AppearanceSettingsScreen(
            currentBubbleStyle = currentBubbleStyle,
            currentGlobeStyle = currentGlobeStyle,
            accentColor = accentColor,
            currentCustomCorners = currentCustomCorners,
            onUpdateCustomCorners = {
                onCustomCornersChange(it)
                settingsManager.customCorners = it
            },
            currentAnimationStyle = currentAnimationStyle,
            onSelectAnimationStyle = { anim ->
                onAnimationStyleChange(anim)
                settingsManager.animationStyle = anim
                SoundManager.playReaction()
                onToast("Animation set to ${anim.title}")
            },
            onSelectBubbleStyle = { style ->
                onBubbleStyleChange(style)
                settingsManager.bubbleStyle = style
                SoundManager.playReaction()
                onToast("Bubble style set to ${style.title}")
            },
            onSelectGlobeStyle = { gStyle ->
                onGlobeStyleChange(gStyle)
                settingsManager.globeStyle = gStyle
                SoundManager.playReaction()
                onToast("Voice Globe set to ${gStyle.title}")
            },
            onToggleAppearance = onAppearanceToggle,
            onAccentCycle = onAccentCycle,
            onSelectAccent = onSelectAccent,
            onOpenWallpaperPicker = onOpenWallpaperPicker,
            onClose = onClose,
            initialSubScreen = initialSubScreen
        )
    }
}

@Composable
private fun ChatDeleteAndWallpaperOverlaysHost(
    messagePendingDelete: ChatMessage?,
    onDismissDeleteMessage: () -> Unit,
    showDeleteSelectedMessagesConfirm: Boolean,
    onDismissDeleteSelected: () -> Unit,
    selectedMessageIds: MutableList<String>,
    onClearSelection: () -> Unit,
    isWallpaperPickerOpen: Boolean,
    onDismissWallpaper: () -> Unit,
    currentUser: User,
    currentUid: String,
    activeChatId: String,
    chats: List<ChatConversation>,
    onChatsChange: (List<ChatConversation>) -> Unit,
    allMessages: List<ChatMessage>,
    chatViewModel: com.chroma.studio.viewmodel.ChatViewModel?,
    currentWallpaper: WallpaperType,
    onWallpaperChange: (WallpaperType) -> Unit,
    currentWallpaperDimming: Float,
    onWallpaperDimmingChange: (Float) -> Unit,
    currentCustomWallpaperUri: String?,
    onCustomWallpaperUriChange: (String?) -> Unit,
    settingsManager: SettingsManager,
    onToast: (String) -> Unit
) {
    val currentUserIds = remember(currentUser.id, currentUid) {
        setOfNotNull(
            currentUser.id.takeIf { it.isNotBlank() },
            currentUid.takeIf { it.isNotBlank() }
        )
    }

    if (messagePendingDelete != null) {
        val isOutgoing = com.chroma.studio.chat.data.MessageDeletionLogic.isMessageOwnedBy(
            senderId = messagePendingDelete.senderId,
            currentUserIds = currentUserIds
        )
        DeleteMessageModal(
            isOutgoing = isOutgoing,
            onDeleteForMe = {
                val targetUiId = messagePendingDelete.id
                val expandedIds = messagePendingDelete.expandedMessageIds()
                val expandedSet = expandedIds.toSet()
                onChatsChange(
                    chats.map { c ->
                        if (c.id == activeChatId) {
                            c.copy(messages = c.messages.filter { it.id != targetUiId && it.id !in expandedSet })
                        } else c
                    }
                )
                if (chatViewModel != null && !activeChatId.startsWith("mock_")) {
                    chatViewModel.deleteMessagesForMe(expandedIds, activeChatId)
                }
                onDismissDeleteMessage()
                onToast("Message deleted for me")
            },
            onDeleteForAll = {
                val targetUiId = messagePendingDelete.id
                val expandedIds = messagePendingDelete.expandedMessageIds()
                val expandedSet = expandedIds.toSet()
                onChatsChange(
                    chats.map { c ->
                        if (c.id == activeChatId) {
                            c.copy(messages = c.messages.filter { it.id != targetUiId && it.id !in expandedSet })
                        } else c
                    }
                )
                if (chatViewModel != null && !activeChatId.startsWith("mock_")) {
                    chatViewModel.deleteMessagesForEveryone(expandedIds, activeChatId)
                }
                onDismissDeleteMessage()
                onToast("Message deleted for everyone")
            },
            onDismiss = onDismissDeleteMessage
        )
    }
    if (showDeleteSelectedMessagesConfirm && selectedMessageIds.isNotEmpty()) {
        val plan = remember(allMessages, selectedMessageIds.toList(), currentUserIds) {
            com.chroma.studio.chat.data.MessageDeletionLogic.buildMultiSelectDeletionPlan(
                messages = allMessages,
                selectedIds = selectedMessageIds.toList(),
                currentUserIds = currentUserIds
            )
        }
        val selectedUiIdSet = selectedMessageIds.toSet()
        val allExpandedSet = plan.allExpandedIds.toSet()
        val removeLocallyFromChats = {
            onChatsChange(
                chats.map { c ->
                    if (c.id == activeChatId) {
                        c.copy(messages = c.messages.filter { it.id !in selectedUiIdSet && it.id !in allExpandedSet })
                    } else c
                }
            )
        }
        DeleteSelectedMessagesModal(
            plan = plan,
            onDeleteAllForEveryone = {
                onDismissDeleteSelected()
                removeLocallyFromChats()
                if (chatViewModel != null && !activeChatId.startsWith("mock_")) {
                    chatViewModel.deleteMessagesForEveryone(plan.allExpandedIds, activeChatId)
                }
                onToast(
                    if (plan.selectedUiCount == 1) "Message deleted for everyone"
                    else "${plan.selectedUiCount} messages deleted for everyone"
                )
                onClearSelection()
            },
            onDeleteMixedMineForEveryone = {
                onDismissDeleteSelected()
                removeLocallyFromChats()
                if (chatViewModel != null && !activeChatId.startsWith("mock_")) {
                    chatViewModel.deleteMessagesMixed(
                        ownMessageIds = plan.ownExpandedIds,
                        otherMessageIds = plan.otherExpandedIds,
                        roomIdOverride = activeChatId
                    )
                }
                onToast(
                    "${plan.ownUiCount} deleted for everyone, ${plan.otherUiCount} deleted for me"
                )
                onClearSelection()
            },
            onDeleteAllForMe = {
                onDismissDeleteSelected()
                removeLocallyFromChats()
                if (chatViewModel != null && !activeChatId.startsWith("mock_")) {
                    chatViewModel.deleteMessagesForMe(plan.allExpandedIds, activeChatId)
                }
                onToast(
                    if (plan.selectedUiCount == 1) "Message deleted for me"
                    else "${plan.selectedUiCount} messages deleted for me"
                )
                onClearSelection()
            },
            onDismiss = onDismissDeleteSelected
        )
    }
    AnimatedVisibility(
        visible = isWallpaperPickerOpen,
        enter = slideInVertically(initialOffsetY = { it }, animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(180)) + fadeOut()
    ) {
        com.chroma.studio.chat.ui.components.ChatWallpaperGalleryModal(
            currentWallpaper = currentWallpaper,
            currentDimmingAlpha = currentWallpaperDimming,
            currentCustomUri = currentCustomWallpaperUri,
            settingsManager = settingsManager,
            onSelectWallpaper = { wp, dim, customUri ->
                onWallpaperChange(wp)
                onWallpaperDimmingChange(dim)
                onCustomWallpaperUriChange(customUri)
                settingsManager.wallpaperType = wp
                settingsManager.wallpaperDimming = dim
                settingsManager.customWallpaperUri = customUri
                onDismissWallpaper()
                SoundManager.playSend()
                onToast("Wallpaper set to ${wp.title}")
            },
            onClose = onDismissWallpaper
        )
    }
}

@Composable
private fun ChatPollAndLightboxOverlayHost(
    isPollCreatorOpen: Boolean,
    onDismissPollCreator: () -> Unit,
    previewLightboxImage: String?,
    previewLightboxList: List<String>,
    previewLightboxIndex: Int,
    onDismissLightbox: () -> Unit,
    activeChat: ChatConversation,
    activeChatId: String,
    currentUser: User,
    activeReplyQuote: ReplyQuote?,
    onClearReplyQuote: () -> Unit,
    chats: List<ChatConversation>,
    onChatsChange: (List<ChatConversation>) -> Unit,
    chatViewModel: com.chroma.studio.viewmodel.ChatViewModel?,
    onToast: (String) -> Unit
) {
    AnimatedVisibility(
        visible = isPollCreatorOpen,
        enter = fadeIn(animationSpec = tween(180)) + scaleIn(initialScale = 0.9f, animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)),
        exit = fadeOut(animationSpec = tween(140)) + scaleOut(targetScale = 0.9f, animationSpec = tween(140))
    ) {
        PollCreatorModal(
            onDismiss = onDismissPollCreator,
            onPostPoll = { question, options, isAnon, allowMult ->
                val replyQuoteSnapshot = activeReplyQuote
                val pollMsg = ChatMessage(
                    id = "m_${System.currentTimeMillis()}",
                    senderId = currentUser.id,
                    senderName = currentUser.name,
                    mediaType = "poll",
                    pollData = PollData(
                        question = question,
                        options = options.map { PollOption(text = it, votes = 0) },
                        isAnonymous = isAnon,
                        allowMultipleAnswers = allowMult,
                        creatorName = currentUser.name
                    ),
                    text = "",
                    time = getCurrentTimeFormatted(),
                    status = "sent",
                    replyTo = replyQuoteSnapshot
                )
                onChatsChange(chats.map { if (it.id == activeChatId) it.copy(messages = it.messages + pollMsg) else it })
                if (chatViewModel != null && !activeChatId.startsWith("mock_")) {
                    val metaFlags = "anon=$isAnon;mult=$allowMult;closed=false"
                    val pollPayload = "[POLL]:$question|||${options.joinToString(";;;")}|||$metaFlags"
                    chatViewModel.sendMessage(pollPayload, replyToMessageId = replyQuoteSnapshot?.messageId)
                }
                onClearReplyQuote()
                SoundManager.playSend()
                onToast("Interactive poll posted ✨")
            }
        )
    }

    AnimatedVisibility(
        visible = previewLightboxImage != null || previewLightboxList.isNotEmpty(),
        enter = scaleIn(initialScale = 0.88f, animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)) + fadeIn(animationSpec = tween(200)),
        exit = scaleOut(targetScale = 0.88f, animationSpec = tween(160)) + fadeOut(animationSpec = tween(160))
    ) {
        val list = if (previewLightboxList.isNotEmpty()) previewLightboxList else listOfNotNull(previewLightboxImage)
        LightboxModal(
            imageUrl = previewLightboxImage,
            imageUrls = list,
            initialIndex = previewLightboxIndex,
            senderName = activeChat.name,
            subtitle = "Yesterday",
            onClose = onDismissLightbox
        )
    }
}

@Composable
private fun ChatNewChatAndGroupOverlayHost(
    isNewMessageModalOpen: Boolean,
    onDismissNewMessage: () -> Unit,
    isCreateGroupModalOpen: Boolean,
    onDismissCreateGroup: () -> Unit,
    onOpenCreateGroup: () -> Unit,
    userProfiles: Map<String, com.chroma.studio.model.UserProfile>,
    currentUid: String,
    currentUser: User,
    chats: List<ChatConversation>,
    onChatsChange: (List<ChatConversation>) -> Unit,
    chatViewModel: com.chroma.studio.viewmodel.ChatViewModel?,
    onOpenRoom: (String) -> Unit,
    onToast: (String) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    if (isNewMessageModalOpen) {
        val contactCandidates = remember(userProfiles, currentUid) {
            userProfiles.values
                .filter { it.uid.isNotBlank() && it.uid != currentUid }
                .map { prof ->
                    com.chroma.studio.chat.ui.components.GroupContact(
                        id = prof.uid,
                        name = prof.displayName.ifBlank { prof.username.ifBlank { "User" } },
                        role = if (prof.bio.isNotBlank()) prof.bio else "@${prof.username}",
                        avatar = prof.avatarUrl,
                        status = if (prof.online) "Online" else "Active on Oscellion",
                        isVerified = prof.verified,
                        verifiedTone = prof.verifiedTone
                    )
                }
        }
        com.chroma.studio.chat.ui.components.NewDirectChatModal(
            currentUser = currentUser,
            availableContacts = contactCandidates,
            onDismiss = onDismissNewMessage,
            onSelectUser = { targetUserId ->
                onDismissNewMessage()
                if (chatViewModel != null) {
                    chatViewModel.startChat(targetUserId) { roomId ->
                        chatViewModel.openChat(roomId)
                        onOpenRoom(roomId)
                    }
                } else {
                    onOpenRoom("direct_$targetUserId")
                }
            },
            onOpenCreateGroup = onOpenCreateGroup
        )
    }

    if (isCreateGroupModalOpen) {
        val contactCandidates = remember(userProfiles, currentUid) {
            userProfiles.values
                .filter { it.uid.isNotBlank() && it.uid != currentUid }
                .map { prof ->
                    com.chroma.studio.chat.ui.components.GroupContact(
                        id = prof.uid,
                        name = prof.displayName.ifBlank { prof.username.ifBlank { "User" } },
                        role = if (prof.bio.isNotBlank()) prof.bio else "@${prof.username}",
                        avatar = prof.avatarUrl,
                        status = if (prof.online) "Online" else "Active on Oscellion",
                        isVerified = prof.verified,
                        verifiedTone = prof.verifiedTone
                    )
                }
        }
        CreateGroupModal(
            currentUser = currentUser,
            availableContacts = contactCandidates,
            onDismiss = onDismissCreateGroup,
            onDirectMessage = { contact ->
                onDismissCreateGroup()
                if (chatViewModel != null) {
                    chatViewModel.startChat(contact.id) { roomId ->
                        chatViewModel.openChat(roomId)
                        onOpenRoom(roomId)
                    }
                }
            },
            onCreateGroup = { config ->
                val newGroupId = "group_${System.currentTimeMillis()}"
                val currentTime = getCurrentTimeFormatted()
                val groupName = config.groupName
                val welcomeText = config.welcomeMessage.trim().takeIf { it.isNotBlank() }?.let { "👋 Welcome to $groupName! $it" }
                    ?: "👋 Welcome to $groupName! Group created"
                val allAdminIds = (listOf(currentUser.id) + config.coAdminIds).distinct()
                val newGroupChat = ChatConversation(
                    id = newGroupId,
                    name = groupName,
                    type = "group",
                    avatar = config.groupAvatar,
                    online = true,
                    statusText = "${config.members.size} members",
                    phone = "Group Chat",
                    bio = config.groupDescription.ifBlank { "Group created" },
                    unreadCount = 0,
                    pinnedMessage = null,
                    isMuted = false,
                    isBlocked = false,
                    members = config.members,
                    participantUids = config.members.map { it.id },
                    admins = allAdminIds,
                    onlyAdminsCanPost = config.onlyAdminsCanPost,
                    disappearingHours = config.disappearingHours,
                    inviteCode = config.inviteCode,
                    isPublicGroup = config.isPublicGroup,
                    editInfoAdminsOnly = config.editInfoAdminsOnly,
                    messages = listOf(
                        ChatMessage(
                            id = "msg_init_${System.currentTimeMillis()}",
                            senderId = currentUser.id,
                            senderName = currentUser.name,
                            text = welcomeText,
                            time = currentTime,
                            status = "read"
                        )
                    )
                )
                onChatsChange(listOf(newGroupChat) + chats)
                onDismissCreateGroup()
                SoundManager.playSend()
                onToast("Group \"$groupName\" created")
                if (chatViewModel != null) {
                    chatViewModel.createGroupFromConfig(
                        context = context,
                        config = config,
                        preGeneratedRoomId = newGroupId
                    ) { generatedRoomId ->
                        onOpenRoom(generatedRoomId)
                    }
                } else {
                    onOpenRoom(newGroupId)
                }
            }
        )
    }
}

@Composable
private fun ChatConversationsListHost(
    currentUser: User,
    currentUid: String,
    stories: List<Story>,
    storyGroups: List<com.chroma.studio.model.UserStoryGroup>,
    myStories: List<com.chroma.studio.model.Story>,
    isUploadingStory: Boolean,
    isUploadFailed: Boolean,
    effectiveStoryVm: com.chroma.studio.viewmodel.StoryViewModel,
    chats: List<ChatConversation>,
    archivedConversations: List<ChatConversation>,
    recentRooms: List<com.chroma.studio.model.ChatRoom>,
    activeTab: String,
    sidebarSearchQuery: String,
    lockedChatIds: Set<String>,
    pinnedChatIds: Set<String>,
    unlockedChatSessionIds: Set<String>,
    draftsByRoom: Map<String, String>,
    chatViewModel: com.chroma.studio.viewmodel.ChatViewModel?,
    callActions: com.chroma.studio.chat.ui.components.ChatCallActions,
    onChatsChange: (List<ChatConversation>) -> Unit,
    onStoriesChange: (List<Story>) -> Unit,
    onTabSelected: (String) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onPinnedChatIdsChange: (Set<String>) -> Unit,
    onUnlockedChatSessionIdsChange: (Set<String>) -> Unit,
    onPersistLockedChats: (Set<String>) -> Unit,
    onToggleLockForChats: (List<String>, String?) -> Unit,
    onRequireUnlockIfLocked: (ChatConversation, String, () -> Unit) -> Unit,
    onOpenRoom: (String) -> Unit,
    onOpenStoryViewer: (Int) -> Unit,
    onOpenStoryCreation: () -> Unit,
    onOpenStoryAnalytics: (Story) -> Unit,
    onOpenNewMessage: () -> Unit,
    onOpenCreateGroup: () -> Unit,
    onOpenAppearanceMain: () -> Unit,
    onNavigateToUserProfile: ((String) -> Unit)?,
    onNavigateToProfile: ((String) -> Unit)?,
    onOpenProfileSettings: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val chatUiPrefs = remember { context.getSharedPreferences("chat_ui_preferences", android.content.Context.MODE_PRIVATE) }
    var useOneUiHeaderMode by remember {
        mutableStateOf(chatUiPrefs.getBoolean("one_ui_header_mode", true))
    }
    var oneUiGradientStyle by remember {
        val savedName = chatUiPrefs.getString("one_ui_gradient_style", OneUiGradientStyle.GALAXY_AI.name)
        mutableStateOf(try { OneUiGradientStyle.valueOf(savedName ?: "GALAXY_AI") } catch (_: Exception) { OneUiGradientStyle.GALAXY_AI })
    }
    val handleLockMultipleChats: (List<String>) -> Unit = { chatIds ->
        onToggleLockForChats(
            chatIds,
            if (chatIds.size == 1) chats.find { it.id == chatIds.first() }?.name else null
        )
    }

    val commonOpenChat: (String) -> Unit = { chatId ->
        onChatsChange(chats.map { if (it.id == chatId) it.copy(unreadCount = 0) else it })
        onOpenRoom(chatId)
        chatViewModel?.openChat(chatId)
        val targetRoom = recentRooms.find { it.id == chatId }
        if (targetRoom != null && !targetRoom.isGroup) {
            val targetUid = targetRoom.participants.firstOrNull { it != currentUid }
            if (targetUid != null) chatViewModel?.observeUserOnlineStatus(targetUid)
        }
    }
    val commonArchiveChat: (ChatConversation) -> Unit = { chat ->
        val nextArchived = !chat.isArchived
        if (nextArchived) onChatsChange(chats.filter { it.id != chat.id })
        chatViewModel?.archiveChat(chat.id, nextArchived)
        onToast(if (nextArchived) "Chat archived" else "Chat moved back to Inbox")
    }

    if (useOneUiHeaderMode) {
        OneUiCollapsingConversationsScreen(
            title = "Messages",
            currentUser = currentUser,
            stories = stories,
            storyGroups = storyGroups,
            myStories = myStories,
            hasMyStory = myStories.isNotEmpty(),
            isUploadingStory = isUploadingStory,
            isUploadFailed = isUploadFailed,
            onRetryUpload = { effectiveStoryVm.retryFailedUpload(context) },
            chats = chats,
            activeTab = activeTab,
            onTabSelected = onTabSelected,
            searchQuery = sidebarSearchQuery,
            onSearchQueryChanged = onSearchQueryChanged,
            gradientStyle = oneUiGradientStyle,
            onCycleGradientStyle = {
                val styles = OneUiGradientStyle.entries
                val next = styles[(styles.indexOf(oneUiGradientStyle) + 1) % styles.size]
                oneUiGradientStyle = next
                chatUiPrefs.edit().putString("one_ui_gradient_style", next.name).apply()
                SoundManager.playReaction()
            },
            onSwitchToClassicLayout = {
                useOneUiHeaderMode = false
                chatUiPrefs.edit().putBoolean("one_ui_header_mode", false).apply()
                onToast("Switched to Classic Messages layout")
            },
            onMyStoryClick = { if (myStories.isNotEmpty()) onOpenStoryViewer(-1) else onOpenStoryCreation() },
            onAddStoryClick = onOpenStoryCreation,
            onStoryClick = { story ->
                val idx = storyGroups.indexOfFirst { it.userId == story.authorId }
                onOpenStoryViewer(if (idx >= 0) idx else 0)
            },
            onStoryGroupClick = onOpenStoryViewer,
            onChatSelected = commonOpenChat,
            onNewMessageClick = onOpenNewMessage,
            onCreateGroupClick = onOpenCreateGroup,
            onOpenAppearanceSettings = onOpenAppearanceMain,
            onUserProfileClick = {
                when {
                    onNavigateToUserProfile != null -> onNavigateToUserProfile.invoke(currentUser.id)
                    onNavigateToProfile != null -> onNavigateToProfile.invoke(currentUser.id)
                    else -> onOpenProfileSettings()
                }
            },
            onStartCall = { chat, callType ->
                onOpenRoom(chat.id)
                callActions.startCall(chat, callType.contains("Video", ignoreCase = true))
            },
            lockedChatIds = lockedChatIds,
            pinnedChatIds = pinnedChatIds,
            onPinChatToggle = { chat ->
                val isPinned = chat.id in pinnedChatIds
                onPinnedChatIdsChange(if (isPinned) pinnedChatIds - chat.id else pinnedChatIds + chat.id)
                chatViewModel?.toggleFavorite(chat.id, !isPinned)
                onToast(if (isPinned) "Chat unpinned" else "Chat pinned to top")
            },
            onMuteChatToggle = { chat ->
                val nextMuted = !chat.isMuted
                onChatsChange(chats.map { if (it.id == chat.id) it.copy(isMuted = nextMuted) else it })
                chatViewModel?.muteChat(chat.id, nextMuted)
                onToast(if (nextMuted) "Notifications muted" else "Notifications unmuted")
            },
            onReadChatToggle = { chat ->
                val wasUnread = chat.unreadCount > 0
                onChatsChange(chats.map { if (it.id == chat.id) it.copy(unreadCount = if (wasUnread) 0 else 1) else it })
                if (wasUnread) chatViewModel?.markMultipleAsRead(listOf(chat.id)) else chatViewModel?.markMultipleAsUnread(listOf(chat.id))
                onToast(if (wasUnread) "Marked as read" else "Marked as unread")
            },
            onLockChatToggle = { chat -> onToggleLockForChats(listOf(chat.id), chat.name) },
            onLockMultipleChatsToggle = handleLockMultipleChats,
            onArchiveChat = commonArchiveChat,
            archivedChats = archivedConversations,
            onClearChatHistory = { chat ->
                onRequireUnlockIfLocked(chat, "clear chat history") {
                    onChatsChange(chats.map { if (it.id == chat.id) it.copy(messages = emptyList()) else it })
                    chatViewModel?.clearChatHistory(chat.id)
                    onToast("Chat history cleared")
                }
            },
            onExportChat = { chat ->
                onRequireUnlockIfLocked(chat, "export chat transcript") {
                    runCatching {
                        val transcript = buildString {
                            appendLine("--- Oscellion Chat Transcript: ${chat.name} ---")
                            appendLine("Exported: ${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date())}")
                            appendLine()
                            chat.messages.forEach { m -> appendLine("[${m.time}] ${m.senderName}: ${m.text}") }
                        }
                        val sendIntent = android.content.Intent().apply {
                            action = android.content.Intent.ACTION_SEND
                            putExtra(android.content.Intent.EXTRA_TEXT, transcript)
                            type = "text/plain"
                        }
                        context.startActivity(android.content.Intent.createChooser(sendIntent, "Export chat with ${chat.name}"))
                        onToast("Exporting transcript for ${chat.name}")
                    }.onFailure { onToast("Exported transcript for ${chat.name}") }
                }
            },
            onDeleteChat = { chat ->
                onRequireUnlockIfLocked(chat, "delete locked chat") {
                    onPersistLockedChats(lockedChatIds - chat.id)
                    onUnlockedChatSessionIdsChange(unlockedChatSessionIds - chat.id)
                    onChatsChange(chats.filter { it.id != chat.id })
                    chatViewModel?.deleteChat(chat.id)
                    onToast("Chat deleted")
                }
            }
        )
    } else {
        ConversationsScreen(
            currentUser = currentUser,
            stories = stories,
            storyGroups = storyGroups,
            hasMyStory = myStories.isNotEmpty(),
            isUploadingStory = isUploadingStory,
            isUploadFailed = isUploadFailed,
            onRetryUpload = { effectiveStoryVm.retryFailedUpload(context) },
            onMyStoryClick = { if (myStories.isNotEmpty()) onOpenStoryViewer(-1) else onOpenStoryCreation() },
            onStoryGroupClick = onOpenStoryViewer,
            chats = chats,
            activeTab = activeTab,
            onTabSelected = onTabSelected,
            searchQuery = sidebarSearchQuery,
            onSearchQueryChanged = onSearchQueryChanged,
            onChatSelected = commonOpenChat,
            onStoryClick = { story ->
                val idx = storyGroups.indexOfFirst { it.userId == story.authorId }
                onOpenStoryViewer(if (idx >= 0) idx else 0)
            },
            onAddStoryClick = onOpenStoryCreation,
            onNewMessageClick = onOpenNewMessage,
            onOpenAppearanceSettings = onOpenAppearanceMain,
            onUserProfileClick = {
                when {
                    onNavigateToUserProfile != null -> onNavigateToUserProfile.invoke(currentUser.id)
                    onNavigateToProfile != null -> onNavigateToProfile.invoke(currentUser.id)
                    else -> onOpenProfileSettings()
                }
            },
            onStartCall = { chat, callType ->
                onOpenRoom(chat.id)
                callActions.startCall(chat, callType.contains("Video", ignoreCase = true))
            },
            lockedChatIds = lockedChatIds,
            pinnedChatIds = pinnedChatIds,
            draftsByRoom = draftsByRoom,
            onPinChatToggle = { chat ->
                val isPinned = chat.id in pinnedChatIds
                onPinnedChatIdsChange(if (isPinned) pinnedChatIds - chat.id else pinnedChatIds + chat.id)
                chatViewModel?.toggleFavorite(chat.id, !isPinned)
                onToast(if (isPinned) "Chat unpinned" else "Chat pinned to top")
            },
            onMuteChatToggle = { chat ->
                val nextMuted = !chat.isMuted
                onChatsChange(chats.map { if (it.id == chat.id) it.copy(isMuted = nextMuted) else it })
                chatViewModel?.muteChat(chat.id, nextMuted)
                onToast(if (nextMuted) "Notifications muted" else "Notifications unmuted")
            },
            onReadChatToggle = { chat ->
                val wasUnread = chat.unreadCount > 0
                onChatsChange(chats.map { if (it.id == chat.id) it.copy(unreadCount = if (wasUnread) 0 else 1) else it })
                if (wasUnread) chatViewModel?.markMultipleAsRead(listOf(chat.id)) else chatViewModel?.markMultipleAsUnread(listOf(chat.id))
                onToast(if (wasUnread) "Marked as read" else "Marked as unread")
            },
            onLockChatToggle = { chat -> onToggleLockForChats(listOf(chat.id), chat.name) },
            onLockMultipleChatsToggle = handleLockMultipleChats,
            onArchiveChat = commonArchiveChat,
            archivedChats = archivedConversations,
            onClearChatHistory = { chat ->
                onRequireUnlockIfLocked(chat, "clear chat history") {
                    onChatsChange(chats.map { if (it.id == chat.id) it.copy(messages = emptyList()) else it })
                    chatViewModel?.clearChatHistory(chat.id)
                    onToast("Chat history cleared")
                }
            },
            onExportChat = { chat ->
                onRequireUnlockIfLocked(chat, "export chat transcript") {
                    runCatching {
                        val transcript = buildString {
                            appendLine("--- Oscellion Chat Transcript: ${chat.name} ---")
                            appendLine("Exported: ${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date())}")
                            appendLine()
                            chat.messages.forEach { m -> appendLine("[${m.time}] ${m.senderName}: ${m.text}") }
                        }
                        val sendIntent = android.content.Intent().apply {
                            action = android.content.Intent.ACTION_SEND
                            putExtra(android.content.Intent.EXTRA_TEXT, transcript)
                            type = "text/plain"
                        }
                        context.startActivity(android.content.Intent.createChooser(sendIntent, "Export chat with ${chat.name}"))
                        onToast("Exporting transcript for ${chat.name}")
                    }.onFailure { onToast("Exported transcript for ${chat.name}") }
                }
            },
            onDeleteChat = { chat ->
                onRequireUnlockIfLocked(chat, "delete locked chat") {
                    onPersistLockedChats(lockedChatIds - chat.id)
                    onUnlockedChatSessionIdsChange(unlockedChatSessionIds - chat.id)
                    onChatsChange(chats.filter { it.id != chat.id })
                    chatViewModel?.deleteChat(chat.id)
                    onToast("Chat deleted")
                }
            },
            onViewStoryAnalytics = onOpenStoryAnalytics,
            onDeleteStory = { story ->
                onStoriesChange(stories.filter { it.id != story.id })
                effectiveStoryVm.deleteStory(story.id)
                onToast("Story deleted")
            },
            onMuteStory = { story -> onToast("Muted stories from ${story.authorName}") },
            onShareStory = { story: Story ->
                runCatching {
                    val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                    val clip = android.content.ClipData.newPlainText("Story Link", "https://oscellion.vercel.app/story/${story.id}")
                    clipboard?.setPrimaryClip(clip)
                    onToast("Story link copied to clipboard")
                }.onFailure { onToast("Story link copied") }
            },
            onSwitchToOneUiLayout = {
                useOneUiHeaderMode = true
                chatUiPrefs.edit().putBoolean("one_ui_header_mode", true).apply()
                onToast("Switched to Large Title Header")
            }
        )
    }
}

@Composable
private fun ChatContextAndSharedGalleryHost(
    selectedMessageForContextMenu: ChatMessage?,
    onDismissContextMenu: () -> Unit,
    isSharedGalleryOpen: Boolean,
    onDismissSharedGallery: () -> Unit,
    activeChat: ChatConversation,
    activeChatId: String,
    currentUser: User,
    starredMessageIds: Set<String>,
    onStarredIdsChange: (Set<String>) -> Unit,
    chats: List<ChatConversation>,
    onChatsChange: (List<ChatConversation>) -> Unit,
    selectedMessageIds: MutableList<String>,
    chatViewModel: com.chroma.studio.viewmodel.ChatViewModel?,
    onSelectForReply: (ReplyQuote) -> Unit,
    onStartEdit: (ChatMessage) -> Unit,
    onForwardMsg: (ChatMessage) -> Unit,
    onInfoMsg: (ChatMessage) -> Unit,
    currentUid: String = "",
    onEmojiPickerMsg: (ChatMessage) -> Unit,
    onReportMsg: (ChatMessage) -> Unit,
    onDeleteMsg: (ChatMessage) -> Unit,
    onSwitchToDirectRoom: (String) -> Unit,
    onToast: (String) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()

    selectedMessageForContextMenu?.let { msg ->
        val isOutgoing = com.chroma.studio.chat.data.MessageDeletionLogic.isMessageOwnedBy(
            senderId = msg.senderId,
            currentUserIds = setOfNotNull(
                currentUser.id.takeIf { it.isNotBlank() },
                currentUid.takeIf { it.isNotBlank() }
            )
        )
        val isPinned = activeChat.pinnedMessage == (msg.text ?: msg.fileName ?: "Attachment")
        val isStarred = msg.id in starredMessageIds
        IosMessageContextMenuModal(
            message = msg,
            isOutgoing = isOutgoing,
            isPinned = isPinned,
            isStarred = isStarred,
            onDismiss = onDismissContextMenu,
            onSelect = {
                if (!selectedMessageIds.contains(msg.id)) {
                    selectedMessageIds.add(msg.id)
                }
                onDismissContextMenu()
            },
            onReaction = { emoji ->
                onChatsChange(
                    chats.map { c ->
                        if (c.id == activeChatId) c.copy(messages = c.messages.map { m -> if (m.id == msg.id) toggleOrUpdateReaction(m, emoji) else m })
                        else c
                    }
                )
                if (chatViewModel != null && !activeChatId.startsWith("mock_")) chatViewModel.toggleReaction(msg.id, emoji)
                SoundManager.playReaction()
                onToast("Reacted $emoji")
            },
            onReply = {
                val replySnippet = when {
                    msg.isViewOnceMedia() -> if (msg.mediaType == "video") "1 Video" else "1 Photo"
                    msg.mediaType == "voice" -> "🎤 Voice message"
                    msg.mediaType == "image" || msg.mediaType == "image_stack" -> "📷 Photo"
                    msg.mediaType == "video" -> "🎥 Video"
                    msg.mediaType == "file" || msg.mediaType == "file_stack" -> "📄 ${msg.fileName ?: "Document"}"
                    msg.mediaType == "poll" -> "📊 ${msg.pollData?.question ?: "Poll"}"
                    !msg.text.isNullOrBlank() -> com.chroma.studio.data.ChatFontStyle.stripInlineFontMarkup(msg.text)
                    else -> "Attachment"
                }
                onSelectForReply(
                    ReplyQuote(author = msg.senderName, text = replySnippet, messageId = msg.id, mediaType = msg.mediaType)
                )
            },
            onCopy = {
                clipboardManager.setText(
                    AnnotatedString(
                        msg.text?.let { com.chroma.studio.data.ChatFontStyle.stripInlineFontMarkup(it) } ?: msg.mediaUrl ?: "Voice Message"
                    )
                )
                onToast("Copied to clipboard")
            },
            onEdit = { onStartEdit(msg) },
            onPin = {
                val newPinText = if (isPinned) null else (msg.text ?: msg.fileName ?: "Attachment")
                onChatsChange(chats.map { if (it.id == activeChatId) it.copy(pinnedMessage = newPinText, pinnedMessageId = if (isPinned) null else msg.id) else it })
                if (chatViewModel != null && !activeChatId.startsWith("mock_")) {
                    if (isPinned) chatViewModel.unpinMessage(activeChatId) else chatViewModel.pinMessage(activeChatId, msg.id, newPinText ?: "")
                }
                onToast(if (isPinned) "Message unpinned" else "Message pinned to top")
            },
            onForward = { onForwardMsg(msg) },
            onStar = {
                onStarredIdsChange(if (isStarred) starredMessageIds - msg.id else starredMessageIds + msg.id)
                onToast(if (isStarred) "Removed from Starred" else "Message Starred")
            },
            onTranscribe = {
                val audioUrl = msg.mediaUrl ?: msg.localUri
                if (!audioUrl.isNullOrBlank()) {
                    onToast("Transcribing voice note...")
                    coroutineScope.launch {
                        val transcription = com.chroma.studio.ai.AIGenerator.transcribeAudio(context, audioUrl)
                        onChatsChange(
                            chats.map { c ->
                                if (c.id == activeChatId) c.copy(messages = c.messages.map { m -> if (m.id == msg.id) m.copy(transcription = transcription) else m })
                                else c
                            }
                        )
                        onToast("Audio transcribed")
                    }
                } else onToast("No audio file available to transcribe")
            },
            onSaveMedia = {
                val mediaUrl = msg.mediaUrl ?: msg.localUri
                if (!mediaUrl.isNullOrBlank()) coroutineScope.launch { com.chroma.studio.chat.media.MediaStoreHelper.saveMediaToGallery(context, mediaUrl) }
                else onToast("No media file available to save")
            },
            onInfo = { onInfoMsg(msg) },
            onOpenEmojiPicker = { onEmojiPickerMsg(msg) },
            onReport = if (!isOutgoing) ({ onReportMsg(msg) }) else null,
            onDelete = { onDeleteMsg(msg) }
        )
    }

    if (isSharedGalleryOpen) {
        CustomSharedGalleryModal(
            chat = activeChat,
            allChats = chats,
            initialTab = 0,
            onClose = onDismissSharedGallery,
            onReplyPrivately = { senderName, _ ->
                onDismissSharedGallery()
                val matchingDirect = chats.firstOrNull { it.name.equals(senderName, ignoreCase = true) && it.type != "group" }
                if (matchingDirect != null) {
                    onSwitchToDirectRoom(matchingDirect.id)
                    onToast("Opened chat with $senderName")
                } else onToast("Direct message started with $senderName")
            },
            onForwardItems = { targetId, items ->
                onDismissSharedGallery()
                items.forEach { itm ->
                    val fwdMsg = ChatMessage(
                        id = "fwd_${System.currentTimeMillis()}_${itm.id}",
                        senderId = currentUser.id,
                        senderName = currentUser.name,
                        text = if (itm.type == SharedMediaType.LINK) itm.url else "[Forwarded: ${itm.title}]",
                        mediaUrl = if (itm.type == SharedMediaType.PHOTO || itm.type == SharedMediaType.VIDEO) itm.url else null,
                        mediaType = when (itm.type) {
                            SharedMediaType.PHOTO -> "image"
                            SharedMediaType.VIDEO -> "video"
                            SharedMediaType.DOCUMENT -> "document"
                            SharedMediaType.AUDIO -> "audio"
                            SharedMediaType.LINK -> null
                        },
                        time = getCurrentTimeFormatted(),
                        status = "pending"
                    )
                    onChatsChange(chats.map { c -> if (c.id == targetId) c.copy(messages = c.messages + fwdMsg) else c })
                    if (chatViewModel != null && !targetId.startsWith("mock_")) {
                        chatViewModel.forwardMessage(
                            message = com.chroma.studio.model.ChatMessage(
                                text = fwdMsg.text ?: "",
                                senderId = currentUser.id,
                                imageUrl = fwdMsg.mediaUrl,
                                mediaUrl = fwdMsg.mediaUrl,
                                mediaType = fwdMsg.mediaType
                            ),
                            targetRoomId = targetId
                        )
                    }
                }
                onToast("Forwarded ${items.size} item(s)")
            },
            onToast = onToast
        )
    }
}

@Composable
private fun ChatMessageReportDialog(
    targetMsg: ChatMessage,
    activeChatId: String,
    onDismiss: () -> Unit,
    onToast: (String) -> Unit
) {
    IosAlertDialog(
        title = "Report This Message?",
        message = "A copy of this message will be sent to Oscellion Trust & Safety for moderation review.",
        actions = listOf(
            IosAlertAction(
                title = "Cancel",
                isCancel = true,
                onClick = onDismiss
            ),
            IosAlertAction(
                title = "Report Message",
                isDestructive = true,
                onClick = {
                    val reporterUid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
                    onDismiss()
                    if (!reporterUid.isNullOrBlank()) {
                        val preview = targetMsg.text?.take(300) ?: targetMsg.fileName ?: targetMsg.mediaType ?: "Attachment"
                        val payload = hashMapOf<String, Any>(
                            "reporterId" to reporterUid,
                            "targetId" to targetMsg.id,
                            "targetType" to "chat_message",
                            "targetAuthorId" to targetMsg.senderId,
                            "reportedUserId" to targetMsg.senderId,
                            "roomId" to activeChatId,
                            "type" to "chat_message",
                            "reason" to "Inappropriate or harmful chat message",
                            "snippetMessages" to listOf("[${targetMsg.senderName} · ${targetMsg.time}]: $preview"),
                            "status" to "pending",
                            "timestamp" to System.currentTimeMillis()
                        )
                        com.google.firebase.firestore.FirebaseFirestore.getInstance()
                            .collection("reports")
                            .add(payload)
                            .addOnSuccessListener { onToast("Message reported for review") }
                            .addOnFailureListener { onToast("Could not submit report") }
                    }
                }
            )
        ),
        onDismiss = onDismiss
    )
}













