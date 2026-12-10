package com.chroma.studio.chat.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Calendar
import com.composables.icons.lucide.ChevronDown
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ClipboardManager
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import coil.compose.AsyncImage
import com.chroma.studio.chat.data.ChatAdapters
import com.chroma.studio.chat.data.ChatConversation
import com.chroma.studio.chat.data.ChatMessage
import com.chroma.studio.chat.data.PollData
import com.chroma.studio.chat.data.PollVoter
import com.chroma.studio.chat.data.User
import com.chroma.studio.chat.sound.SoundManager
import com.chroma.studio.chat.ui.theme.LocalChatColors
import com.chroma.studio.ui.components.AppleChatGraphic
import com.chroma.studio.ui.components.AppleEmptyStateView
import com.chroma.studio.ui.components.rememberAppleGraphicAnimationState
import com.chroma.studio.viewmodel.ChatViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Pure coordinate helpers for the WhatsApp-style `LazyColumn(reverseLayout = true)` message list,
 * where index `0` is anchored flush above the input bar and older history extends upward.
 */
object ChatMessageListCoordinates {
    const val TYPING_SLOT_KEY = "typing_activity_bubble"
    const val TOP_LOADING_KEY = "top_history_loading"
    const val EMPTY_PLACEHOLDER_KEY = "empty_chat_placeholder"

    val NON_MESSAGE_ITEM_KEYS: Set<String> = setOf(
        TYPING_SLOT_KEY,
        TOP_LOADING_KEY,
        EMPTY_PLACEHOLDER_KEY
    )

    fun chronologicalToLazyIndex(
        chronIndex: Int,
        messageCount: Int,
        hasBottomActivitySlot: Boolean
    ): Int {
        if (messageCount <= 0) return 0
        val clampedChron = chronIndex.coerceIn(0, messageCount - 1)
        val slotOffset = if (hasBottomActivitySlot) 1 else 0
        return slotOffset + (messageCount - 1 - clampedChron)
    }

    fun lazyIndexToChronologicalIndex(
        lazyIndex: Int,
        messageCount: Int,
        hasBottomActivitySlot: Boolean
    ): Int {
        if (messageCount <= 0) return 0
        val slotOffset = if (hasBottomActivitySlot) 1 else 0
        val reversedMsgIdx = lazyIndex - slotOffset
        return (messageCount - 1 - reversedMsgIdx).coerceIn(0, messageCount - 1)
    }

    fun computeBottomDistancePx(
        firstVisibleItemIndex: Int,
        firstVisibleItemScrollOffset: Int,
        typingSlotSizePx: Int,
        canScrollBackward: Boolean,
        isMessageListEmpty: Boolean
    ): Int {
        if (isMessageListEmpty || !canScrollBackward) return 0
        if (firstVisibleItemIndex == 0) return firstVisibleItemScrollOffset.coerceAtLeast(0)
        // Slot 0 is the collapsible typing indicator; when hidden (0px), index 1 sits flush at bottom.
        if (firstVisibleItemIndex == 1 && typingSlotSizePx == 0) {
            return firstVisibleItemScrollOffset.coerceAtLeast(0)
        }
        return Int.MAX_VALUE
    }

    fun shouldShowScrollToBottomButton(
        bottomDistancePx: Int,
        tolerancePx: Int,
        isMessageListEmpty: Boolean
    ): Boolean {
        if (isMessageListEmpty) return false
        return bottomDistancePx > tolerancePx.coerceAtLeast(0)
    }

    fun shouldLoadOlderMessages(
        lastVisibleIndex: Int,
        totalItemsCount: Int,
        totalMessagesCount: Int,
        visibleMessagesCount: Int,
        hasViewModel: Boolean,
        threshold: Int = 5
    ): Boolean {
        if (totalItemsCount <= 0) return false
        val hasMoreToLoad = totalMessagesCount > visibleMessagesCount ||
            (visibleMessagesCount >= 25 && hasViewModel)
        if (!hasMoreToLoad) return false
        return lastVisibleIndex >= (totalItemsCount - threshold).coerceAtLeast(0)
    }
}

fun toggleOrUpdateReactionHelper(msg: ChatMessage, emoji: String): ChatMessage {
    val prevReaction = msg.userReaction
    val currentReactions = msg.reactions.toMutableMap()

    if (prevReaction == emoji) {
        val count = (currentReactions[emoji] ?: 1) - 1
        if (count <= 0) {
            currentReactions.remove(emoji)
        } else {
            currentReactions[emoji] = count
        }
        return msg.copy(
            reactions = currentReactions.filterValues { it > 0 },
            userReaction = null
        )
    } else {
        if (prevReaction != null) {
            val count = (currentReactions[prevReaction] ?: 1) - 1
            if (count <= 0) {
                currentReactions.remove(prevReaction)
            } else {
                currentReactions[prevReaction] = count
            }
        }
        val currentCount = currentReactions[emoji] ?: 0
        currentReactions[emoji] = currentCount + 1
        return msg.copy(
            reactions = currentReactions,
            userReaction = emoji
        )
    }
}


fun addOrEnsureReactionHelper(msg: ChatMessage, emoji: String): ChatMessage {
    val prevReaction = msg.userReaction
    if (prevReaction == emoji) {
        return msg // Already reacted with this emoji, keep it! Never remove or dislike.
    }
    val currentReactions = msg.reactions.toMutableMap()
    if (prevReaction != null) {
        val count = (currentReactions[prevReaction] ?: 1) - 1
        if (count <= 0) {
            currentReactions.remove(prevReaction)
        } else {
            currentReactions[prevReaction] = count
        }
    }
    val currentCount = currentReactions[emoji] ?: 0
    currentReactions[emoji] = currentCount + 1
    return msg.copy(
        reactions = currentReactions,
        userReaction = emoji
    )
}

@Composable
fun ActiveChatMessageStream(
    modifier: Modifier = Modifier,
    listState: LazyListState,
    activeChat: ChatConversation,
    allMessages: List<ChatMessage>,
    visibleMessageCount: Int,
    currentUser: User,
    currentUid: String,
    unreadMessageThreshold: Int,
    typingStatuses: Map<String, Map<String, String>>,
    isTyping: Boolean,
    isVoiceRecording: Boolean = false,
    isMessageSelectionMode: Boolean,
    selectedMessageIds: SnapshotStateList<String>,
    starredMessageIds: Set<String>,
    searchInsideQuery: String,
    activeChatId: String,
    chatViewModel: ChatViewModel?,
    coroutineScope: CoroutineScope,
    haptic: HapticFeedback,
    clipboardManager: ClipboardManager,
    showToast: (String) -> Unit,
    bubbleConfig: MessageBubbleConfig = MessageBubbleConfig(),
    highlightedMessageId: String? = null,
    onChatsUpdate: ((List<ChatConversation>) -> List<ChatConversation>) -> Unit,
    onSelectContextMenuMessage: (ChatMessage) -> Unit,
    onStartReply: (ChatMessage) -> Unit,
    onStartEdit: (ChatMessage) -> Unit,
    onPinMessage: (ChatMessage) -> Unit,
    onDeleteMessagePending: (ChatMessage) -> Unit,
    onImageClick: (String) -> Unit,
    onImageStackClick: (List<String>, Int) -> Unit,
    onViewPollVotes: (PollData) -> Unit,
    onNavigateToProfile: ((String) -> Unit)?,
    onExpandVisibleCount: (Int) -> Unit,
    onReachedBottom: () -> Unit = {},
    onStoryClick: ((storyId: String?, storyThumbnailUrl: String?) -> Unit)? = null,
    onFlashVideoClick: ((String) -> Unit)? = null,
    onViewOnceClick: (ChatMessage) -> Unit = {}
) {
    val colors = LocalChatColors.current
    val density = LocalDensity.current
    val bottomTolerancePx = remember(density) { with(density) { 20.dp.roundToPx() } }
    var quoteHighlightedMessageId by remember(activeChat.id) { mutableStateOf<String?>(null) }
    val effectiveHighlightedId = highlightedMessageId ?: quoteHighlightedMessageId
    val uniqueMessages = remember(activeChat.messages) { activeChat.messages.distinctBy { it.id } }
    val reversedMessages = remember(uniqueMessages) { uniqueMessages.asReversed() }

    val isUserDraggingList by listState.interactionSource.collectIsDraggedAsState()
    var isPinnedToBottom by remember(activeChat.id) { mutableStateOf(true) }
    var userScrolledAway by remember(activeChat.id) { mutableStateOf(false) }

    LaunchedEffect(highlightedMessageId) {
        if (highlightedMessageId != null) {
            userScrolledAway = true
            isPinnedToBottom = false
        }
    }

    val bottomDistancePx by remember(listState, activeChat.messages.isEmpty()) {
        derivedStateOf {
            val info = listState.layoutInfo
            val typingSlotSizePx = info.visibleItemsInfo
                .firstOrNull { it.key == ChatMessageListCoordinates.TYPING_SLOT_KEY }
                ?.size ?: 0
            ChatMessageListCoordinates.computeBottomDistancePx(
                firstVisibleItemIndex = listState.firstVisibleItemIndex,
                firstVisibleItemScrollOffset = listState.firstVisibleItemScrollOffset,
                typingSlotSizePx = typingSlotSizePx,
                canScrollBackward = listState.canScrollBackward,
                isMessageListEmpty = activeChat.messages.isEmpty()
            )
        }
    }

    val isVisuallyAtBottom by remember(bottomTolerancePx) {
        derivedStateOf { bottomDistancePx <= bottomTolerancePx }
    }

    val showScrollToBottom by remember(bottomTolerancePx, activeChat.messages.isEmpty()) {
        derivedStateOf {
            ChatMessageListCoordinates.shouldShowScrollToBottomButton(
                bottomDistancePx = bottomDistancePx,
                tolerancePx = bottomTolerancePx,
                isMessageListEmpty = activeChat.messages.isEmpty()
            )
        }
    }

    // Track user intent cleanly without fighting native reverseLayout = true bottom-edge anchoring.
    LaunchedEffect(activeChat.id, listState) {
        snapshotFlow {
            Triple(isUserDraggingList, listState.isScrollInProgress, isVisuallyAtBottom)
        }
            .distinctUntilChanged()
            .collect { (dragging, scrolling, atBottom) ->
                if (atBottom) {
                    userScrolledAway = false
                    isPinnedToBottom = true
                } else if (dragging || !scrolling) {
                    userScrolledAway = true
                    isPinnedToBottom = false
                }
            }
    }

    LaunchedEffect(isVisuallyAtBottom, activeChat.messages.size) {
        if (isVisuallyAtBottom && activeChat.messages.isNotEmpty()) {
            onReachedBottom()
        }
    }

    // Realtime Typing & Recording Activity Indicators (Remote users only)
    // NOTE: isVoiceRecording is intentionally excluded here. The sender must NOT see own bubble.
    val currentUids = remember(currentUid, currentUser.id) {
        setOfNotNull(
            currentUid.takeIf { it.isNotBlank() },
            currentUser.id.takeIf { it.isNotBlank() },
            com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid?.takeIf { it.isNotBlank() }
        )
    }
    val normalizedRoomId = remember(activeChat.id, currentUid) {
        com.chroma.studio.data.OnlineStatusManager.normalizeRoomId(activeChat.id, currentUid)
    }
    val activeRoomTyping = typingStatuses[activeChat.id] ?: typingStatuses[normalizedRoomId] ?: emptyMap()
    val otherTypingUsers = activeRoomTyping.filterKeys { it !in currentUids }
    val isRemoteRecording = otherTypingUsers.values.any { it == "recording" } && !isVoiceRecording
    val isRemoteTyping = otherTypingUsers.values.any { it == "typing" }
    val isRecordingActive = isRemoteRecording
    val shouldShowActivityBubble = isRemoteTyping || isRemoteRecording

        LaunchedEffect(shouldShowActivityBubble) {
        if (shouldShowActivityBubble && (isPinnedToBottom || isVisuallyAtBottom)) {
            if (listState.layoutInfo.totalItemsCount > 0) {
                try {
                    listState.animateScrollToItem(0)
                } catch (_: Exception) {}
            }
        }
    }

    val hasBottomActivitySlot = uniqueMessages.isNotEmpty() || shouldShowActivityBubble

    // Floating Glass Date Indicator: inspect the visually topmost visible message in reverseLayout = true
    val currentVisibleDateHeader by remember(listState, uniqueMessages, hasBottomActivitySlot) {
        derivedStateOf {
            if (uniqueMessages.isEmpty()) null
            else {
                val topVisibleMsgItem = listState.layoutInfo.visibleItemsInfo.lastOrNull { item ->
                    item.key as? String !in ChatMessageListCoordinates.NON_MESSAGE_ITEM_KEYS
                } ?: listState.layoutInfo.visibleItemsInfo.lastOrNull()
                val chronIdx = ChatMessageListCoordinates.lazyIndexToChronologicalIndex(
                    lazyIndex = topVisibleMsgItem?.index ?: 0,
                    messageCount = uniqueMessages.size,
                    hasBottomActivitySlot = hasBottomActivitySlot
                )
                uniqueMessages.getOrNull(chronIdx)?.timestamp?.let { ChatAdapters.formatMessageDateHeader(it) }
            }
        }
    }

    var isFloatingDateVisible by remember { mutableStateOf(false) }
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            isFloatingDateVisible = true
        } else {
            delay(1400L)
            isFloatingDateVisible = false
        }
    }

    Box(modifier = modifier) {
        LazyColumn(
            state = listState,
            reverseLayout = true,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            contentPadding = PaddingValues(top = 10.dp, bottom = 8.dp)
        ) {
            // Empty State (centered vertically in full viewport even with reverseLayout = true)
            if (activeChat.messages.isEmpty() && !shouldShowActivityBubble) {
                item(key = ChatMessageListCoordinates.EMPTY_PLACEHOLDER_KEY) {
                    val chatGraphicState = rememberAppleGraphicAnimationState()
                    Box(
                        modifier = Modifier.fillParentMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        AppleEmptyStateView(
                            graphic = {
                                AppleChatGraphic(
                                    modifier = Modifier.size(150.dp),
                                    state = chatGraphicState,
                                    enableClickToAnimate = true
                                )
                            },
                            title = "Say Hello!",
                            subtitle = "Send a message, photo, or voice note to begin chatting.",
                            modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp)
                        )
                    }
                }
            }

            // Slot 0 (Visual Bottom directly above input bar): Live Remote Typing / Recording Activity Bubble
            if (hasBottomActivitySlot) {
                item(key = ChatMessageListCoordinates.TYPING_SLOT_KEY) {
                    TypingActivityBubble(
                        visible = shouldShowActivityBubble,
                        isRecordingActive = isRecordingActive,
                        otherTypingUsers = otherTypingUsers,
                        activeChatType = activeChat.type,
                        fallbackAvatar = activeChat.avatar,
                        chatViewModel = chatViewModel
                    )
                }
            }

            // Messages List (newest at revIndex = 0 sitting flush above input bar -> oldest upward)
            itemsIndexed(
                items = reversedMessages,
                key = { _, msg -> msg.id },
                contentType = { _, msg -> msg.mediaType ?: "text" }
            ) { revIndex, msg ->
                val index = uniqueMessages.lastIndex - revIndex
                val isOutgoing = msg.senderId == currentUser.id || (currentUid.isNotBlank() && msg.senderId == currentUid)
                val prevMsg = if (index > 0) uniqueMessages[index - 1] else null
                val isConsecutive = prevMsg != null && prevMsg.senderId == msg.senderId && prevMsg.mediaType != "call" && (prevMsg.mediaType == msg.mediaType || (prevMsg.mediaType in listOf("text", null) && msg.mediaType in listOf("text", null)))
                val nextMsg = if (index < uniqueMessages.size - 1) uniqueMessages[index + 1] else null
                val isNextSame = nextMsg != null && nextMsg.senderId == msg.senderId && nextMsg.mediaType != "call" && (nextMsg.mediaType == msg.mediaType || (nextMsg.mediaType in listOf("text", null) && msg.mediaType in listOf("text", null)))

                val rowCallbacks = remember(msg.id, msg.userReaction, msg.pollData, msg.text, msg.mediaType, msg.senderName) {
                    MessageRowCallbacks(
                        onReactionClick = { emoji ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onChatsUpdate { currentChats ->
                                currentChats.map { c ->
                                    if (c.id == activeChatId) {
                                        c.copy(messages = c.messages.map { m ->
                                            if (m.id == msg.id) toggleOrUpdateReactionHelper(m, emoji) else m
                                        })
                                    } else c
                                }
                            }
                            if (chatViewModel != null && !activeChatId.startsWith("mock_") && !activeChatId.startsWith("chat_fallback")) {
                                chatViewModel.toggleReaction(msg.id, emoji)
                            }
                            SoundManager.playReaction()
                        },
                        onDoubleTap = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onChatsUpdate { currentChats ->
                                currentChats.map { c ->
                                    if (c.id == activeChatId) {
                                        c.copy(messages = c.messages.map { m ->
                                            if (m.id == msg.id) {
                                                addOrEnsureReactionHelper(m, "❤️")
                                            } else m
                                        })
                                    } else c
                                }
                            }
                            if (chatViewModel != null && !activeChatId.startsWith("mock_") && !activeChatId.startsWith("chat_fallback")) {
                                chatViewModel.addOrEnsureReaction(msg.id, "❤️")
                            }
                            SoundManager.playReaction()
                            showToast("Liked")
                        },
                        onLongPress = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            SoundManager.playReaction()
                            onSelectContextMenuMessage(msg)
                        },
                        onReplyAction = {
                            onStartReply(msg)
                        },
                        onEditAction = {
                            onStartEdit(msg)
                        },
                        onPinAction = {
                            onPinMessage(msg)
                        },
                        onCopyAction = {
                            if (msg.text != null) {
                                clipboardManager.setText(AnnotatedString(msg.text))
                                showToast("Copied to clipboard")
                            }
                        },
                        onDeleteAction = {
                            onDeleteMessagePending(msg)
                        },
                        onImageClick = { imgUrl ->
                            onImageClick(imgUrl)
                        },
                        onImageStackClick = { urls, idx ->
                            onImageStackClick(urls, idx)
                        },
                        onPollVote = { optIdx ->
                            SoundManager.playReaction()
                            if (chatViewModel != null && !activeChatId.startsWith("mock_") && !activeChatId.startsWith("chat_fallback")) {
                                chatViewModel.votePoll(msg.id, optIdx, allowMultiple = msg.pollData?.allowMultipleAnswers ?: false)
                            }
                            val currentVoter = PollVoter(
                                id = currentUser.id,
                                name = currentUser.name,
                                avatar = currentUser.avatar,
                                isCurrentUser = true,
                                time = "Just now"
                            )
                            onChatsUpdate { currentChats ->
                                currentChats.map { c ->
                                    if (c.id == activeChatId) {
                                        c.copy(messages = c.messages.map { m ->
                                            if (m.id == msg.id && m.pollData != null) {
                                                val allowMultiple = m.pollData.allowMultipleAnswers
                                                val updatedOpts = m.pollData.options.mapIndexed { idx, o ->
                                                    if (idx == optIdx) {
                                                        val newVoted = !o.isUserVoted
                                                        val newVotes = if (newVoted) o.votes + 1 else (o.votes - 1).coerceAtLeast(0)
                                                        val newVoters = if (newVoted) {
                                                            o.voters.filterNot { it.id == currentUser.id } + currentVoter
                                                        } else {
                                                            o.voters.filterNot { it.id == currentUser.id }
                                                        }
                                                        o.copy(votes = newVotes, isUserVoted = newVoted, voters = newVoters)
                                                    } else if (!allowMultiple && o.isUserVoted) {
                                                        o.copy(
                                                            votes = (o.votes - 1).coerceAtLeast(0),
                                                            isUserVoted = false,
                                                            voters = o.voters.filterNot { it.id == currentUser.id }
                                                        )
                                                    } else o
                                                }
                                                m.copy(pollData = m.pollData.copy(options = updatedOpts))
                                            } else m
                                        })
                                    } else c
                                }
                            }
                            SoundManager.playReaction()
                        },
                        onPollRetractVote = {
                            SoundManager.playReaction()
                            if (chatViewModel != null && !activeChatId.startsWith("mock_") && !activeChatId.startsWith("chat_fallback")) {
                                chatViewModel.retractPollVote(msg.id)
                            }
                            onChatsUpdate { currentChats ->
                                currentChats.map { c ->
                                    if (c.id == activeChatId) {
                                        c.copy(messages = c.messages.map { m ->
                                            if (m.id == msg.id && m.pollData != null) {
                                                val updatedOpts = m.pollData.options.map { o ->
                                                    if (o.isUserVoted) {
                                                        o.copy(
                                                            votes = (o.votes - 1).coerceAtLeast(0),
                                                            isUserVoted = false,
                                                            voters = o.voters.filterNot { it.id == currentUser.id }
                                                        )
                                                    } else o
                                                }
                                                m.copy(pollData = m.pollData.copy(options = updatedOpts))
                                            } else m
                                        })
                                    } else c
                                }
                            }
                            showToast("Vote retracted")
                        },
                        onClosePoll = {
                            SoundManager.playReaction()
                            if (chatViewModel != null && !activeChatId.startsWith("mock_") && !activeChatId.startsWith("chat_fallback")) {
                                chatViewModel.closePoll(msg.id)
                            }
                            onChatsUpdate { currentChats ->
                                currentChats.map { c ->
                                    if (c.id == activeChatId) {
                                        c.copy(messages = c.messages.map { m ->
                                            if (m.id == msg.id && m.pollData != null) {
                                                m.copy(pollData = m.pollData.copy(isClosed = true))
                                            } else m
                                        })
                                    } else c
                                }
                            }
                            showToast("Poll closed. Voting ended.")
                        },
                        onViewPollVotes = { poll ->
                            onViewPollVotes(poll)
                        },
                        onToggleSelect = {
                            if (selectedMessageIds.contains(msg.id)) {
                                selectedMessageIds.remove(msg.id)
                            } else {
                                selectedMessageIds.add(msg.id)
                            }
                        },
                        onQuoteClick = { targetMsgId ->
                            userScrolledAway = true
                            isPinnedToBottom = false
                            coroutineScope.launch {
                                val targetIdx = uniqueMessages.indexOfFirst { it.id == targetMsgId }
                                if (targetIdx != -1) {
                                    val lazyIdx = ChatMessageListCoordinates.chronologicalToLazyIndex(
                                        chronIndex = targetIdx,
                                        messageCount = uniqueMessages.size,
                                        hasBottomActivitySlot = hasBottomActivitySlot
                                    )
                                    listState.animateScrollToItem(lazyIdx)
                                    quoteHighlightedMessageId = targetMsgId
                                    delay(1200L)
                                    quoteHighlightedMessageId = null
                                } else {
                                    val fullIdx = allMessages.indexOfFirst { it.id == targetMsgId }
                                    if (fullIdx != -1) {
                                        onExpandVisibleCount((allMessages.size - fullIdx + 10).coerceAtLeast(visibleMessageCount))
                                        delay(80L)
                                        val newIdx = uniqueMessages.indexOfFirst { it.id == targetMsgId }
                                        if (newIdx != -1) {
                                            val lazyIdx = ChatMessageListCoordinates.chronologicalToLazyIndex(
                                                chronIndex = newIdx,
                                                messageCount = uniqueMessages.size,
                                                hasBottomActivitySlot = hasBottomActivitySlot
                                            )
                                            listState.animateScrollToItem(lazyIdx)
                                            quoteHighlightedMessageId = targetMsgId
                                            delay(1200L)
                                            quoteHighlightedMessageId = null
                                        }
                                    } else {
                                        showToast("Original message not in current view")
                                    }
                                }
                            }
                        },

                        onRetry = {
                            if (chatViewModel != null && !activeChatId.startsWith("mock_")) {
                                chatViewModel.retryMessage(msg.id)
                            }
                        },
                        onStoryClick = onStoryClick,
                        onFlashVideoClick = onFlashVideoClick,
                        onViewOnceClick = { onViewOnceClick(msg) }
                    )
                }

                val unreadThresholdIndex = if (unreadMessageThreshold > 0) {
                    (uniqueMessages.size - unreadMessageThreshold).coerceAtLeast(0)
                } else -1
                val showDateHeader = index == 0 || (prevMsg != null && ChatAdapters.isDifferentDay(prevMsg.timestamp, msg.timestamp))

                Column(modifier = Modifier.fillMaxWidth()) {
                    if (index == unreadThresholdIndex && unreadMessageThreshold > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp, bottom = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp)
                                    .height(1.dp)
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                colors.iosBlue.copy(alpha = 0.55f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )
                            Box(
                                modifier = Modifier
                                    .shadow(
                                        elevation = 2.dp,
                                        shape = RoundedCornerShape(12.dp),
                                        ambientColor = Color.Black.copy(alpha = 0.08f),
                                        spotColor = Color.Black.copy(alpha = 0.04f)
                                    )
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (colors.isLight) Color(0xF4F0F6FF)
                                        else Color(0xEE1A2538)
                                    )
                                    .border(
                                        0.6.dp,
                                        colors.iosBlue.copy(alpha = 0.45f),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .background(colors.iosBlue, CircleShape)
                                    )
                                    Text(
                                        text = "${unreadMessageThreshold} Unread Message${if (unreadMessageThreshold > 1) "s" else ""}",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.iosBlue,
                                        letterSpacing = 0.2.sp
                                    )
                                }
                            }
                        }
                    }

                    if (showDateHeader) {
                        val dateHeaderStr = ChatAdapters.formatMessageDateHeader(msg.timestamp)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = if (index == 0) 4.dp else 14.dp, bottom = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp)
                                    .height(0.6.dp)
                                    .background(colors.borderSubtle.copy(alpha = 0.45f))
                            )
                            Box(
                                modifier = Modifier
                                    .shadow(
                                        elevation = 1.5.dp,
                                        shape = RoundedCornerShape(14.dp),
                                        ambientColor = Color.Black.copy(alpha = 0.06f),
                                        spotColor = Color.Black.copy(alpha = 0.03f)
                                    )
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (colors.isLight) Color(0xF6FFFFFF) else Color(0xEE17202D))
                                    .border(0.5.dp, if (colors.isLight) Color(0x22000000) else Color(0x22FFFFFF), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 13.dp, vertical = 3.5.dp)
                            ) {
                                Text(
                                    text = dateHeaderStr,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textMuted,
                                    letterSpacing = 0.2.sp
                                )
                            }
                        }
                    }

                    MessageRow(
                        message = msg,
                        isOutgoing = isOutgoing,
                        isConsecutive = isConsecutive,
                        isNextSame = isNextSame,
                        searchQuery = searchInsideQuery,
                        senderAvatar = activeChat.avatar,
                        showSenderName = (activeChat.type == "group") && !isOutgoing,
                        senderDisplayName = msg.senderName,
                        isSelectionMode = isMessageSelectionMode,
                        isSelected = selectedMessageIds.contains(msg.id),
                        isHighlighted = (effectiveHighlightedId == msg.id),
                        config = bubbleConfig,
                        currentUserId = currentUser.id,
                        callbacks = rowCallbacks,
                        modifier = Modifier.padding(vertical = if (isConsecutive) 1.5.dp else 4.dp)
                    )
                }
            }

            // Visual Top Loading Indicator (end of LazyColumn under reverseLayout = true)
            if (allMessages.size > visibleMessageCount) {
                item(key = ChatMessageListCoordinates.TOP_LOADING_KEY) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = colors.iosBlue.copy(alpha = 0.6f)
                        )
                    }
                }
            }
        }

        // Floating Date Capsule Header (Apple Glass / One UI dynamic indicator)
        AnimatedVisibility(
            visible = isFloatingDateVisible && !currentVisibleDateHeader.isNullOrBlank(),
            enter = fadeIn(tween(180)) + slideInVertically(
                animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
            ) { -it },
            exit = fadeOut(tween(240)) + slideOutVertically(tween(240)) { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .shadow(
                        elevation = 6.dp,
                        shape = RoundedCornerShape(16.dp),
                        ambientColor = Color.Black.copy(alpha = 0.12f),
                        spotColor = Color.Black.copy(alpha = 0.08f)
                    )
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (colors.isLight) Color(0xF2FFFFFF)
                        else Color(0xEE1E293B)
                    )
                    .border(
                        0.65.dp,
                        Brush.verticalGradient(
                            listOf(
                                if (colors.isLight) Color.White else Color(0x33FFFFFF),
                                if (colors.isLight) Color(0x18000000) else Color(0x11FFFFFF)
                            )
                        ),
                        RoundedCornerShape(16.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Lucide.Calendar,
                        contentDescription = null,
                        tint = colors.iosBlue,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = currentVisibleDateHeader ?: "",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textDark,
                        letterSpacing = 0.2.sp
                    )
                }
            }
        }

        // Scroll To Bottom Button (Luxury Frosted Glass Capsule)
        androidx.compose.animation.AnimatedVisibility(
            visible = showScrollToBottom,
            enter = scaleIn(initialScale = 0.7f, animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
            exit = scaleOut(targetScale = 0.7f) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 14.dp)
        ) {
            Box(
                modifier = Modifier.wrapContentSize(),
                contentAlignment = Alignment.TopEnd
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .shadow(
                            elevation = 6.dp,
                            shape = CircleShape,
                            ambientColor = Color.Black.copy(alpha = 0.15f),
                            spotColor = Color.Black.copy(alpha = 0.12f)
                        )
                        .clip(CircleShape)
                        .background(if (colors.isLight) Color(0xF8FFFFFF) else Color(0xEE242F3E))
                        .border(
                            0.8.dp,
                            Brush.verticalGradient(
                                listOf(
                                    if (colors.isLight) Color.White else Color(0x40FFFFFF),
                                    colors.borderSubtle
                                )
                            ),
                            CircleShape
                        )
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            userScrolledAway = false
                            isPinnedToBottom = true
                            coroutineScope.launch {
                                val firstVis = listState.firstVisibleItemIndex
                                if (firstVis > 18) {
                                    listState.scrollToItem(8)
                                }
                                listState.animateScrollToItem(0)
                                onReachedBottom()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Lucide.ChevronDown,
                        contentDescription = "Scroll to bottom",
                        tint = colors.iosBlue,
                        modifier = Modifier.size(20.dp)
                    )
                }

                if (unreadMessageThreshold > 0) {
                    Box(
                        modifier = Modifier
                            .offset(x = 4.dp, y = (-4).dp)
                            .height(19.dp)
                            .widthIn(min = 19.dp)
                            .shadow(2.dp, CircleShape)
                            .background(colors.iosBlue, CircleShape)
                            .padding(horizontal = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (unreadMessageThreshold > 99) "99+" else unreadMessageThreshold.toString(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TypingActivityBubble(
    visible: Boolean,
    isRecordingActive: Boolean,
    otherTypingUsers: Map<String, String>,
    activeChatType: String,
    fallbackAvatar: String,
    chatViewModel: ChatViewModel?
) {
    val colors = LocalChatColors.current
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        ) + fadeIn(tween(180)),
        exit = shrinkVertically(tween(150)) + fadeOut(tween(120))
    ) {
        val context = androidx.compose.ui.platform.LocalContext.current
        val isReducedMotion = remember(context) {
            try {
                android.provider.Settings.Global.getFloat(
                    context.contentResolver,
                    android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                    1f
                ) == 0f
            } catch (_: Exception) {
                false
            }
        }

        val otherActiveUids = otherTypingUsers.keys.toList()
        val isMultipleGroupTyping = activeChatType == "group" && otherActiveUids.size > 1

        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 4.dp)
        ) {
            if (isMultipleGroupTyping) {
                val topAvatars = otherActiveUids.take(3)
                Row(
                    horizontalArrangement = Arrangement.spacedBy((-8).dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (idx in topAvatars.indices) {
                        val uid = topAvatars[idx]
                        val userProf = chatViewModel?.getUserProfile(uid)
                        val av = userProf?.avatarUrl?.ifBlank { fallbackAvatar } ?: fallbackAvatar
                        AsyncImage(
                            model = av,
                            contentDescription = "Avatar",
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, colors.chatBg, CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            } else {
                val singleAvatar = run {
                    val singleUid = otherActiveUids.firstOrNull()
                    if (singleUid != null) {
                        val userProf = chatViewModel?.getUserProfile(singleUid)
                        userProf?.avatarUrl?.ifBlank { fallbackAvatar } ?: fallbackAvatar
                    } else {
                        fallbackAvatar
                    }
                }
                AsyncImage(
                    model = singleAvatar,
                    contentDescription = "Avatar",
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 4.dp))
                    .background(colors.bubbleGray)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .semantics {
                        liveRegion = LiveRegionMode.Polite
                        contentDescription = if (isRecordingActive) "Recording audio" else "Typing"
                    }
            ) {
                if (isRecordingActive) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isReducedMotion) {
                            LucideMic(tint = colors.success, size = 14.dp)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.height(13.dp)
                            ) {
                                repeat(4) {
                                    Box(
                                        modifier = Modifier
                                            .width(2.5.dp)
                                            .height(7.dp)
                                            .background(colors.success, RoundedCornerShape(1.dp))
                                    )
                                }
                            }
                        } else {
                            val infMic = rememberInfiniteTransition(label = "bubbleMicPulse")
                            val micAlpha by infMic.animateFloat(
                                initialValue = 0.45f,
                                targetValue = 1f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(550, easing = LinearEasing),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "micAlpha"
                            )
                            LucideMic(tint = colors.success.copy(alpha = micAlpha), size = 14.dp)

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.height(13.dp)
                            ) {
                                val speeds = listOf(360, 480, 420, 540)
                                val delays = listOf(0, 110, 220, 140)
                                repeat(4) { bIdx ->
                                    val infBar = rememberInfiniteTransition(label = "recBar$bIdx")
                                    val barH by infBar.animateFloat(
                                        initialValue = 3f,
                                        targetValue = 12f,
                                        animationSpec = infiniteRepeatable(
                                            animation = tween(speeds[bIdx], delayMillis = delays[bIdx], easing = FastOutSlowInEasing),
                                            repeatMode = RepeatMode.Reverse
                                        ),
                                        label = "recBarH$bIdx"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(2.5.dp)
                                            .height(barH.dp)
                                            .background(colors.success, RoundedCornerShape(1.dp))
                                    )
                                }
                            }
                        }

                        Text(
                            text = "Recording audio...",
                            fontSize = 13.sp,
                            color = colors.success,
                            fontWeight = FontWeight.Medium
                        )
                    }
                } else {
                    if (isReducedMotion) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
                        ) {
                            repeat(3) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(colors.textMuted.copy(alpha = 0.8f))
                                )
                            }
                        }
                    } else {
                        val infiniteTransition = rememberInfiniteTransition(label = "typingDots")
                        val dy0 by infiniteTransition.animateFloat(0f, -4.5f, infiniteRepeatable(tween(450, delayMillis = 0, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "dy0")
                        val dy1 by infiniteTransition.animateFloat(0f, -4.5f, infiniteRepeatable(tween(450, delayMillis = 140, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "dy1")
                        val dy2 by infiniteTransition.animateFloat(0f, -4.5f, infiniteRepeatable(tween(450, delayMillis = 280, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "dy2")

                        val alpha0 by infiniteTransition.animateFloat(0.45f, 1.0f, infiniteRepeatable(tween(450, delayMillis = 0, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "alpha0")
                        val alpha1 by infiniteTransition.animateFloat(0.45f, 1.0f, infiniteRepeatable(tween(450, delayMillis = 140, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "alpha1")
                        val alpha2 by infiniteTransition.animateFloat(0.45f, 1.0f, infiniteRepeatable(tween(450, delayMillis = 280, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "alpha2")

                        val scale0 by infiniteTransition.animateFloat(0.85f, 1.15f, infiniteRepeatable(tween(450, delayMillis = 0, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "scale0")
                        val scale1 by infiniteTransition.animateFloat(0.85f, 1.15f, infiniteRepeatable(tween(450, delayMillis = 140, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "scale1")
                        val scale2 by infiniteTransition.animateFloat(0.85f, 1.15f, infiniteRepeatable(tween(450, delayMillis = 280, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "scale2")

                        val dots = listOf(Triple(dy0, alpha0, scale0), Triple(dy1, alpha1, scale1), Triple(dy2, alpha2, scale2))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
                        ) {
                            for (i in dots.indices) {
                                val (dy, alpha, scale) = dots[i]
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .offset(y = dy.dp)
                                        .graphicsLayer {
                                            scaleX = scale
                                            scaleY = scale
                                            this.alpha = alpha
                                        }
                                        .clip(CircleShape)
                                        .background(colors.textMuted.copy(alpha = alpha))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
