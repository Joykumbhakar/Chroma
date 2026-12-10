package com.chroma.studio.chat.data

import android.content.Context
import android.content.ContextWrapper
import com.chroma.studio.model.ChatMessage as BackendChatMessage
import com.chroma.studio.model.ChatRoom
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class MessageDeletionLogicTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var mockFilesDir: File
    private lateinit var dummyContext: Context

    private class TestContext(private val dir: File) : ContextWrapper(null) {
        override fun getFilesDir(): File = dir
    }

    @Before
    fun setUp() {
        mockFilesDir = tempFolder.newFolder("deletion_cache_dir")
        dummyContext = TestContext(mockFilesDir)
        ChatLocalCacheManager.testCacheDir = mockFilesDir
        ChatLocalCacheManager.clearMemoryCache()
    }

    @After
    fun tearDown() {
        ChatLocalCacheManager.testCacheDir = null
        ChatLocalCacheManager.clearMemoryCache()
    }

    @Test
    fun `multiSelect plan expands image stack ids and separates ownership`() {
        val stackMsg = ChatMessage(
            id = "img_3",
            senderId = "me",
            senderName = "You",
            mediaType = "image_stack",
            mediaUrls = listOf("u1", "u2", "u3"),
            time = "10:00 AM",
            stackedMessageIds = listOf("img_1", "img_2", "img_3")
        )
        val incomingMsg = ChatMessage(
            id = "msg_other",
            senderId = "other",
            senderName = "Alex",
            text = "hi",
            time = "10:01 AM"
        )
        val previewPlaceholder = ChatMessage(
            id = "last_room1",
            senderId = "me",
            senderName = "You",
            text = "placeholder",
            time = "10:02 AM"
        )

        val ownOnlyPlan = MessageDeletionLogic.buildMultiSelectDeletionPlan(
            messages = listOf(stackMsg, incomingMsg, previewPlaceholder),
            selectedIds = listOf("img_3", "last_room1"),
            currentUserIds = setOf("me")
        )
        assertTrue(ownOnlyPlan.allOwnedByUser)
        assertTrue(ownOnlyPlan.canDeleteAnyForEveryone)
        assertEquals(listOf("img_1", "img_2", "img_3"), ownOnlyPlan.ownExpandedIds)
        assertTrue(ownOnlyPlan.otherExpandedIds.isEmpty())

        val mixedPlan = MessageDeletionLogic.buildMultiSelectDeletionPlan(
            messages = listOf(stackMsg, incomingMsg),
            selectedIds = listOf("img_3", "msg_other"),
            currentUserIds = setOf("me")
        )
        assertFalse(mixedPlan.allOwnedByUser)
        assertTrue(mixedPlan.canDeleteAnyForEveryone)
        assertEquals(1, mixedPlan.ownUiCount)
        assertEquals(1, mixedPlan.otherUiCount)
        assertEquals(listOf("img_1", "img_2", "img_3"), mixedPlan.ownExpandedIds)
        assertEquals(listOf("msg_other"), mixedPlan.otherExpandedIds)
        assertEquals(listOf("img_1", "img_2", "img_3", "msg_other"), mixedPlan.allExpandedIds)
    }

    @Test
    fun `reconcileServerMessages clears all when server deletes final message`() {
        val prev = listOf(
            BackendChatMessage(id = "m1", senderId = "me", text = "only msg", timestamp = 1000L)
        )

        val result = MessageDeletionLogic.reconcileServerMessages(
            previousServerMessages = prev,
            incomingMessages = emptyList(),
            rawServerCount = 0,
            minRawTimestamp = null,
            limit = 30L,
            isFromCache = false,
            locallyDeletedIds = emptySet()
        )

        assertTrue(result.completeRoomSnapshot)
        assertTrue(result.messages.isEmpty())
    }

    @Test
    fun `reconcileServerMessages drops deleted oldest message when snapshot is complete room`() {
        val m1 = BackendChatMessage(id = "m1", senderId = "other", text = "oldest", timestamp = 1000L)
        val m2 = BackendChatMessage(id = "m2", senderId = "me", text = "middle", timestamp = 2000L)
        val m3 = BackendChatMessage(id = "m3", senderId = "other", text = "newest", timestamp = 3000L)

        // m1 was deleted for everyone on server -> server emits [m3, m2] (< limit)
        val result = MessageDeletionLogic.reconcileServerMessages(
            previousServerMessages = listOf(m3, m2, m1),
            incomingMessages = listOf(m3, m2),
            rawServerCount = 2,
            minRawTimestamp = 2000L,
            limit = 30L,
            isFromCache = false,
            locallyDeletedIds = emptySet()
        )

        assertTrue(result.completeRoomSnapshot)
        assertEquals(listOf("m3", "m2"), result.messages.map { it.id })
    }

    @Test
    fun `reconcileServerMessages preserves strictly older page while dropping deleted item inside limit window`() {
        val oldPage = BackendChatMessage(id = "m0", senderId = "other", text = "paged", timestamp = 500L)
        val deletedInWindow = BackendChatMessage(id = "m2", senderId = "me", text = "deleted", timestamp = 2000L)
        val m1 = BackendChatMessage(id = "m1", senderId = "other", text = "kept1", timestamp = 1000L)
        val m3 = BackendChatMessage(id = "m3", senderId = "other", text = "kept3", timestamp = 3000L)

        // Server page size limit = 2 returns raw [m3, m1], so m2 (ts 2000 >= minRaw 1000) was deleted,
        // while oldPage (ts 500 < 1000) is older paginated history that should stay.
        val result = MessageDeletionLogic.reconcileServerMessages(
            previousServerMessages = listOf(m3, deletedInWindow, m1, oldPage),
            incomingMessages = listOf(m3, m1),
            rawServerCount = 2,
            minRawTimestamp = 1000L,
            limit = 2L,
            isFromCache = false,
            locallyDeletedIds = emptySet()
        )

        assertFalse(result.completeRoomSnapshot)
        assertEquals(listOf("m3", "m1", "m0"), result.messages.map { it.id })
    }

    @Test
    fun `reconcileServerMessages protects cached messages on offline empty cache emission`() {
        val m1 = BackendChatMessage(id = "m1", senderId = "me", text = "cached", timestamp = 1000L)
        val m2 = BackendChatMessage(id = "m2", senderId = "me", text = "locally deleted", timestamp = 2000L)

        val result = MessageDeletionLogic.reconcileServerMessages(
            previousServerMessages = listOf(m2, m1),
            incomingMessages = emptyList(),
            rawServerCount = 0,
            minRawTimestamp = null,
            limit = 30L,
            isFromCache = true,
            locallyDeletedIds = setOf("m2")
        )

        assertEquals(listOf("m1"), result.messages.map { it.id })
    }

    @Test
    fun `cache saveObservedMessages prunes deleted messages on disk and updates room preview`() {
        val uid = "user_a"
        val roomId = "user_a_user_b"
        val m1 = BackendChatMessage(id = "m1", senderId = uid, text = "first", timestamp = 1000L)
        val m2 = BackendChatMessage(id = "m2", senderId = uid, text = "deleted later", timestamp = 2000L)
        val pending = BackendChatMessage(id = "m_pending", senderId = uid, text = "sending", timestamp = 3000L, isPending = true)

        ChatLocalCacheManager.saveRecentChats(
            dummyContext,
            listOf(
                ChatRoom(
                    id = roomId,
                    participants = listOf(uid, "user_b"),
                    lastMessage = "deleted later",
                    lastSender = uid,
                    lastMessageId = "m2",
                    lastMessageTime = 2000L,
                    pinnedMessageId = "m2",
                    pinnedMessageText = "deleted later"
                )
            ),
            uid
        )
        ChatLocalCacheManager.saveMessages(dummyContext, roomId, listOf(pending, m2, m1), uid)

        // Authoritative server snapshot shows m2 no longer exists
        ChatLocalCacheManager.saveObservedMessages(
            context = dummyContext,
            roomId = roomId,
            messages = listOf(m1),
            serverIds = setOf("m1"),
            isFromCache = false,
            completeRoomSnapshot = true,
            minTimestampIncluded = 1000L,
            userId = uid
        )

        ChatLocalCacheManager.clearMemoryCache()
        val reloaded = ChatLocalCacheManager.getCachedMessages(dummyContext, roomId, uid)
        assertEquals(listOf("m_pending", "m1"), reloaded.map { it.id })

        ChatLocalCacheManager.updateRoomPreviewLocally(
            context = dummyContext,
            roomId = roomId,
            latestRemaining = m1,
            previewText = "first",
            clearPinned = true,
            userId = uid
        )
        val room = ChatLocalCacheManager.getCachedRecentChats(dummyContext, uid).first()
        assertEquals("first", room.lastMessage)
        assertEquals("m1", room.lastMessageId)
        assertEquals(1000L, room.lastMessageTime)
        assertNull(room.pinnedMessageId)
        assertNull(room.pinnedMessageText)
    }

    @Test
    fun `formatLastMessagePreview formats media and special message types`() {
        assertEquals("", MessageDeletionLogic.formatLastMessagePreview(null))
        assertEquals(
            "1 Photo",
            MessageDeletionLogic.formatLastMessagePreview(
                BackendChatMessage(id = "1", messageType = "image", viewOnce = true)
            )
        )
        assertEquals(
            "🎵 Midnight",
            MessageDeletionLogic.formatLastMessagePreview(
                BackendChatMessage(id = "2", messageType = "music", musicTrackId = "t1", musicTitle = "Midnight")
            )
        )
        assertEquals(
            "📊 Poll",
            MessageDeletionLogic.formatLastMessagePreview(
                BackendChatMessage(id = "3", messageType = "poll", text = "[POLL]:A|||B;;;C")
            )
        )
        assertEquals(
            "Hello world",
            MessageDeletionLogic.formatLastMessagePreview(
                BackendChatMessage(id = "4", text = "cipher", iv = "iv123"),
                decryptedText = "Hello world"
            )
        )
    }
}
