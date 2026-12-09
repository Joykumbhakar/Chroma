package com.chroma.studio.chat.data

/**
 * Pure JVM logic for normalizing direct/group room identifiers, matching active chat surfaces,
 * and deciding whether an incoming in-app chat notification banner should be suppressed.
 */
object ChatRoomSuppressionLogic {

    fun normalizeRoomId(roomId: String, currentUid: String, otherUid: String? = null): String {
        if (roomId.startsWith("group_")) return roomId
        if (roomId.startsWith("direct_")) {
            val targetUid = otherUid ?: roomId.removePrefix("direct_")
            if (targetUid.isNotBlank() && currentUid.isNotBlank() && targetUid != currentUid) {
                return if (currentUid < targetUid) "${currentUid}_$targetUid" else "${targetUid}_$currentUid"
            }
            return targetUid.ifBlank { roomId }
        }
        if (roomId.contains("_")) {
            val parts = roomId.split("_")
            if (parts.size == 2) {
                val u1 = parts[0]
                val u2 = parts[1]
                return if (u1 < u2) "${u1}_$u2" else "${u2}_$u1"
            }
        }
        val targetUid = otherUid ?: roomId
        if (targetUid.isNotBlank() && currentUid.isNotBlank() && targetUid != currentUid) {
            return if (currentUid < targetUid) "${currentUid}_$targetUid" else "${targetUid}_$currentUid"
        }
        return roomId
    }

    fun doRoomIdsMatch(roomA: String?, roomB: String?, currentUid: String = ""): Boolean {
        val a = roomA?.trim()?.takeIf { it.isNotBlank() } ?: return false
        val b = roomB?.trim()?.takeIf { it.isNotBlank() } ?: return false
        if (a == b) return true
        val normA = normalizeRoomId(a, currentUid)
        val normB = normalizeRoomId(b, currentUid)
        return normA == normB
    }

    fun isChatSurfaceActiveForRoute(
        currentRoute: String?,
        fullRoute: String?,
        pagerPage: Int,
        activeRoomId: String?,
        isInsideChatTab: Boolean,
        isHomeResumed: Boolean
    ): Boolean {
        if (!isHomeResumed) return false
        val routeActive = currentRoute == "chat" ||
            fullRoute == "chat/{roomId}" ||
            fullRoute?.startsWith("chat/") == true
        val tabActive = (currentRoute == "main" || currentRoute == null) &&
            pagerPage == 3 &&
            (!activeRoomId.isNullOrBlank() || isInsideChatTab)
        return routeActive || tabActive
    }

    fun shouldSuppressChatBanner(
        isAppInForeground: Boolean,
        isChatSurfaceVisible: Boolean,
        activeRoomId: String?,
        activeRecipientId: String?,
        targetRoomId: String?,
        targetSenderId: String?,
        currentUid: String
    ): Boolean {
        if (!isAppInForeground || !isChatSurfaceVisible) return false
        val curRoom = activeRoomId?.trim()?.takeIf { it.isNotBlank() }
        val curRecip = activeRecipientId?.trim()?.takeIf { it.isNotBlank() }
        val room = targetRoomId?.trim()?.takeIf { it.isNotBlank() }
        val sender = targetSenderId?.trim()?.takeIf { it.isNotBlank() }

        val roomMatchesActive = room != null && (
            (curRoom != null && doRoomIdsMatch(curRoom, room, currentUid)) ||
                (curRecip != null && doRoomIdsMatch(room, "direct_$curRecip", currentUid))
            )
        val senderMatchesActive = sender != null && (
            curRecip == sender ||
                (curRoom != null && doRoomIdsMatch(curRoom, "direct_$sender", currentUid))
            )
        return roomMatchesActive || senderMatchesActive
    }
}
