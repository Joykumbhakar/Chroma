package com.chroma.studio.chat.data

import com.chroma.studio.model.ChatMessage as BackendChatMessage

/**
 * Pure JVM logic for message ownership checks, stacked-media ID expansion,
 * multi-select deletion planning, and server-snapshot cache reconciliation.
 */
object MessageDeletionLogic {

    data class MultiSelectDeletionPlan(
        val selectedUiCount: Int,
        val ownUiCount: Int,
        val otherUiCount: Int,
        val ownExpandedIds: List<String>,
        val otherExpandedIds: List<String>
    ) {
        val allExpandedIds: List<String>
            get() = (ownExpandedIds + otherExpandedIds).distinct()
        val canDeleteAnyForEveryone: Boolean
            get() = ownExpandedIds.isNotEmpty()
        val allOwnedByUser: Boolean
            get() = ownUiCount > 0 && otherUiCount == 0
    }

    data class ServerWindowReconciliation(
        val messages: List<BackendChatMessage>,
        val completeRoomSnapshot: Boolean,
        val pruneCutoffTimestamp: Long?
    )

    fun isMessageOwnedBy(senderId: String?, currentUserIds: Set<String>): Boolean {
        val cleanSender = senderId?.trim().orEmpty()
        if (cleanSender.isEmpty()) return false
        return cleanSender in currentUserIds
    }

    /**
     * Expands UI-selected message IDs so grouped `image_stack` bubbles resolve
     * to every underlying Firestore message document ID in the stack.
     */
    fun expandUiMessageIds(
        messages: List<ChatMessage>,
        selectedIds: Collection<String>
    ): List<String> {
        if (selectedIds.isEmpty()) return emptyList()
        val msgById = messages.associateBy { it.id }
        val result = LinkedHashSet<String>()
        for (rawId in selectedIds) {
            val cleanId = rawId.trim()
            if (cleanId.isEmpty() || cleanId.startsWith("last_")) continue
            val uiMsg = msgById[cleanId]
            if (uiMsg != null) {
                uiMsg.expandedMessageIds()
                    .filter { it.isNotBlank() && !it.startsWith("last_") }
                    .forEach { result.add(it) }
            } else {
                result.add(cleanId)
            }
        }
        return result.toList()
    }

    fun buildMultiSelectDeletionPlan(
        messages: List<ChatMessage>,
        selectedIds: Collection<String>,
        currentUserIds: Set<String>
    ): MultiSelectDeletionPlan {
        if (selectedIds.isEmpty()) {
            return MultiSelectDeletionPlan(0, 0, 0, emptyList(), emptyList())
        }
        val cleanSelected = selectedIds.map { it.trim() }
            .filter { it.isNotBlank() && !it.startsWith("last_") }
            .distinct()
        val msgById = messages.associateBy { it.id }

        var ownUiCount = 0
        var otherUiCount = 0
        val ownIds = LinkedHashSet<String>()
        val otherIds = LinkedHashSet<String>()

        for (id in cleanSelected) {
            val uiMsg = msgById[id]
            if (uiMsg == null) {
                otherUiCount++
                otherIds.add(id)
                continue
            }
            val expanded = uiMsg.expandedMessageIds().filter { it.isNotBlank() && !it.startsWith("last_") }
            if (isMessageOwnedBy(uiMsg.senderId, currentUserIds)) {
                ownUiCount++
                ownIds.addAll(expanded)
            } else {
                otherUiCount++
                otherIds.addAll(expanded)
            }
        }

        return MultiSelectDeletionPlan(
            selectedUiCount = cleanSelected.size,
            ownUiCount = ownUiCount,
            otherUiCount = otherUiCount,
            ownExpandedIds = ownIds.toList(),
            otherExpandedIds = otherIds.toList()
        )
    }

    /**
     * Reconciles an emitted Firestore messages snapshot with previously cached/older messages:
     * - Never resurrects locally deleted IDs.
     * - When an authoritative server snapshot (`!isFromCache`) arrives with fewer than [limit]
     *   documents, any older message missing from the snapshot was deleted on the server.
     * - When an authoritative server snapshot has [limit] documents, only messages strictly older
     *   than [minRawTimestamp] are preserved as paged history; anything inside the server window
     *   missing from the snapshot was deleted and is dropped.
     */
    fun reconcileServerMessages(
        previousServerMessages: List<BackendChatMessage>,
        incomingMessages: List<BackendChatMessage>,
        rawServerCount: Int,
        minRawTimestamp: Long?,
        limit: Long,
        isFromCache: Boolean,
        locallyDeletedIds: Set<String>
    ): ServerWindowReconciliation {
        val visibleIncoming = incomingMessages.filter { it.id !in locallyDeletedIds }
        val filteredPrevious = previousServerMessages.filter { it.id !in locallyDeletedIds }

        if (isFromCache && visibleIncoming.isEmpty()) {
            return ServerWindowReconciliation(
                messages = filteredPrevious,
                completeRoomSnapshot = false,
                pruneCutoffTimestamp = null
            )
        }

        val serverIds = visibleIncoming.mapTo(HashSet(visibleIncoming.size)) { it.id }
        val cutoffTs = minRawTimestamp ?: visibleIncoming.minOfOrNull { it.timestamp }
        val isCompleteRoom = !isFromCache && rawServerCount < limit

        val preservedOlder = when {
            isCompleteRoom -> emptyList()
            cutoffTs != null -> filteredPrevious.filter { it.id !in serverIds && it.timestamp < cutoffTs }
            !isFromCache -> emptyList()
            else -> filteredPrevious.filter { it.id !in serverIds }
        }

        val merged = (visibleIncoming + preservedOlder)
            .distinctBy { it.id }
            .sortedByDescending { it.timestamp }

        return ServerWindowReconciliation(
            messages = merged,
            completeRoomSnapshot = isCompleteRoom,
            pruneCutoffTimestamp = cutoffTs
        )
    }

    fun formatLastMessagePreview(
        msg: BackendChatMessage?,
        decryptedText: String? = null
    ): String {
        if (msg == null) return ""
        val cleanText = (decryptedText ?: msg.text).trim()
        return when {
            msg.viewOnce -> if (msg.messageType.equals("video", ignoreCase = true)) "1 Video" else "1 Photo"
            msg.messageType.equals("call", ignoreCase = true) -> {
                val type = msg.callType ?: "Audio"
                val dur = if (!msg.callDuration.isNullOrBlank()) " • ${msg.callDuration}" else ""
                "$type call$dur"
            }
            msg.messageType.equals("music", ignoreCase = true) || msg.musicTrackId != null ->
                "🎵 ${msg.musicTitle?.takeIf { it.isNotBlank() } ?: "Shared a song"}"
            msg.messageType.equals("flash_video", ignoreCase = true) || msg.flashVideoId != null ->
                "⚡ Shared a Flash video"
            msg.messageType.equals("story_reply", ignoreCase = true) || msg.storyId != null || msg.storyThumbnailUrl != null ->
                if (cleanText.isNotBlank()) "Replied to story: $cleanText" else "Replied to story"
            msg.messageType.equals("video", ignoreCase = true) -> "Sent a video"
            msg.messageType.equals("audio", ignoreCase = true) || msg.messageType.equals("voice", ignoreCase = true) ->
                "Voice message"
            msg.messageType.equals("sticker", ignoreCase = true) -> "Sent a sticker"
            msg.messageType.equals("image", ignoreCase = true) || msg.imageUrl != null -> "Sent an image"
            msg.messageType.equals("poll", ignoreCase = true) || cleanText.startsWith("[POLL]:") -> "📊 Poll"
            msg.messageType.equals("file", ignoreCase = true) ->
                formatFileRoomPreview(msg.fileName, cleanText)
            msg.messageType.equals("location", ignoreCase = true) ->
                msg.locationLabel?.takeIf { it.isNotBlank() } ?: cleanText.ifBlank { "Shared Location" }
            cleanText.isNotEmpty() -> cleanText
            msg.iv.isNotEmpty() -> "Message"
            else -> ""
        }
    }
}
