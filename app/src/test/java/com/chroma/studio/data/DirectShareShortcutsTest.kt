package com.chroma.studio.data

import com.chroma.studio.model.ChatRoom
import com.chroma.studio.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class DirectShareShortcutsTest {

    @Test
    fun resolveShortcutEntriesUpdatesFingerprintAndLabelWhenProfilesLoadForDmRooms() {
        val rooms = listOf(
            ChatRoom(
                id = "dm_room_1",
                name = null,
                isGroup = false,
                participants = listOf("me_uid", "peer_uid"),
                lastMessageTime = 2000L
            ),
            ChatRoom(
                id = "group_room_1",
                name = "Design Team",
                isGroup = true,
                participants = listOf("me_uid", "peer_uid", "other_uid"),
                lastMessageTime = 1000L
            )
        )

        val (beforeEntries, beforeFingerprint) = DirectShareShortcuts.resolveShortcutEntries(
            rooms = rooms,
            profiles = emptyMap(),
            currentUserId = "me_uid"
        )
        assertEquals("Oscellion Chat", beforeEntries.first().label)
        assertEquals("Design Team", beforeEntries[1].label)

        val (afterEntries, afterFingerprint) = DirectShareShortcuts.resolveShortcutEntries(
            rooms = rooms,
            profiles = mapOf(
                "peer_uid" to UserProfile(uid = "peer_uid", displayName = "Riya Sen")
            ),
            currentUserId = "me_uid"
        )
        assertEquals("Riya Sen", afterEntries.first().label)
        assertEquals("peer_uid", afterEntries.first().peerUid)
        assertNotEquals(beforeFingerprint, afterFingerprint)
    }
}
