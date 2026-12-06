package com.chroma.studio.chat.data

import android.content.Context
import android.content.ContextWrapper
import com.chroma.studio.model.ChatMessage
import com.chroma.studio.model.ChatRoom
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Unit tests verifying production offline chat local storage and media caching architecture.
 * Guarantees zero "opening from zero" regressions, offline Airplane mode durability, and media URI safety.
 */
class ChatOfflineLocalStorageTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var mockFilesDir: File
    private lateinit var dummyContext: Context

    private class TestContext(private val dir: File) : ContextWrapper(null) {
        override fun getFilesDir(): File = dir
    }

    @Before
    fun setUp() {
        mockFilesDir = tempFolder.newFolder("mock_files_dir")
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
    fun testInstantL1MemoryCacheHit() {
        val roomId = "test_room_instant_l1"
        val sampleMsgs = listOf(
            ChatMessage(id = "msg_1", text = "Hello offline world", timestamp = 1000L),
            ChatMessage(id = "msg_2", text = "Second message", timestamp = 2000L)
        )

        // Save messages
        ChatLocalCacheManager.saveMessages(dummyContext, roomId, sampleMsgs)

        // L1 memory cache hit must be synchronous and immediate
        val memoryCached = ChatLocalCacheManager.getMemoryCachedMessages(roomId)
        assertNotNull("L1 memory cache must immediately return non-null", memoryCached)
        assertEquals(2, memoryCached!!.size)
        assertEquals("msg_2", memoryCached[0].id) // Sorted by timestamp descending
    }

    @Test
    fun testOfflineDiskL2DurabilityAcrossSessionClear() {
        val roomId = "test_room_l2_persistence"
        val sampleMsgs = listOf(
            ChatMessage(id = "msg_10", text = "Offline access verified", timestamp = 5000L)
        )

        ChatLocalCacheManager.saveMessages(dummyContext, roomId, sampleMsgs)

        // Give IO coroutine a moment to flush to disk
        Thread.sleep(300)

        // Simulate app restart / memory eviction
        ChatLocalCacheManager.clearMemoryCache()
        assertNull(ChatLocalCacheManager.getMemoryCachedMessages(roomId))

        // Loading via getCachedMessages must seamlessly read from disk L2 store
        val diskLoaded = ChatLocalCacheManager.getCachedMessages(dummyContext, roomId)
        assertEquals(1, diskLoaded.size)
        assertEquals("msg_10", diskLoaded[0].id)
        assertEquals("Offline access verified", diskLoaded[0].text)
    }

    @Test
    fun testRecentChatsOfflineStorage() {
        val sampleRooms = listOf(
            ChatRoom(id = "room_1", participants = listOf("test_user"), lastMessage = "Hey there", lastMessageTime = 3000L),
            ChatRoom(id = "room_2", participants = listOf("test_user"), lastMessage = "Photo sent", lastMessageTime = 4000L)
        )

        ChatLocalCacheManager.saveRecentChats(dummyContext, sampleRooms)
        Thread.sleep(300)

        // Verify synchronous retrieval
        val cached = ChatLocalCacheManager.getCachedRecentChats(dummyContext)
        assertEquals(2, cached.size)
        assertEquals("room_1", cached[0].id)

        // Verify across memory clear (simulating cold boot in Airplane Mode)
        ChatLocalCacheManager.clearMemoryCache()
        val reloaded = ChatLocalCacheManager.getCachedRecentChats(dummyContext)
        assertEquals(2, reloaded.size)
        assertEquals("room_2", reloaded[1].id)
    }

    @Test
    fun testMediaCacheFileNameGeneration() {
        val url = "https://example.com/storage/v1/chat_image_123.jpg?token=xyz"
        val fileName = ChatLocalCacheManager.urlToCacheFileName(url)

        assertTrue("File name must start with media_", fileName.startsWith("media_"))
        assertTrue("File name must preserve jpg extension", fileName.endsWith(".jpg"))

        // Deterministic check
        val fileNameAgain = ChatLocalCacheManager.urlToCacheFileName(url)
        assertEquals("File name must be deterministic", fileName, fileNameAgain)
    }

    @Test
    fun testOfflineSafeMediaUrlResolution() {
        val remoteUrl = "https://example.com/audio/voice_note_99.m4a"

        // Before caching: returns original remote URL
        val unCachedResolved = ChatLocalCacheManager.getOfflineSafeMediaUrl(dummyContext, remoteUrl)
        assertEquals(remoteUrl, unCachedResolved)

        // Manually place cached file in media dir to simulate completed download
        val mediaDir = ChatLocalCacheManager.getMediaCacheDir(dummyContext)
        val expectedFileName = ChatLocalCacheManager.urlToCacheFileName(remoteUrl)
        val cachedFile = File(mediaDir, expectedFileName)
        cachedFile.writeText("fake audio bytes")

        // After caching: must return file:/// URI for 100% offline access
        val cachedResolved = ChatLocalCacheManager.getOfflineSafeMediaUrl(dummyContext, remoteUrl)
        assertTrue(cachedResolved.startsWith("file://"))
        assertTrue(cachedResolved.endsWith(expectedFileName))

        val resolvedFile = ChatLocalCacheManager.getCachedMediaFile(dummyContext, remoteUrl)
        assertNotNull(resolvedFile)
        assertTrue(resolvedFile!!.exists())
    }

    @Test
    fun testMarkRoomReadLocallyClearsUnreadAndPreventsStalePushReopen() {
        val uid = "test_user"
        val friendUid = "friend_1"
        val roomId = "${friendUid}_$uid"
        val msgs = listOf(
            ChatMessage(id = "msg_a", senderId = friendUid, text = "Hey", timestamp = 1000L, isRead = false, isDelivered = true),
            ChatMessage(id = "msg_b", senderId = friendUid, text = "Are you free?", timestamp = 2000L, isRead = false, isDelivered = true)
        )
        val room = ChatRoom(
            id = roomId,
            isGroup = false,
            participants = listOf(uid, friendUid),
            lastMessage = "Are you free?",
            lastSender = friendUid,
            lastMessageTime = 2000L,
            lastMessageId = "msg_b",
            lastMessageIsDelivered = true,
            lastMessageIsRead = false,
            unreadCount = mapOf(uid to 2, friendUid to 0)
        )

        ChatLocalCacheManager.saveRecentChats(dummyContext, listOf(room), uid)
        ChatLocalCacheManager.saveMessages(dummyContext, roomId, msgs, uid)

        ChatLocalCacheManager.markRoomReadLocally(dummyContext, roomId, 2000L, "msg_b", uid)

        val updatedRoom = ChatLocalCacheManager.getCachedRecentChats(dummyContext, uid).first()
        assertEquals(0, updatedRoom.unreadCount[uid])
        assertTrue(updatedRoom.lastMessageIsRead)

        val updatedMsgs = ChatLocalCacheManager.getCachedMessages(dummyContext, roomId, uid)
        assertTrue(updatedMsgs.all { it.isRead && it.readBy.containsKey(uid) })
        assertTrue(ChatLocalCacheManager.isMessageIdKnownRead(dummyContext, roomId, "msg_b", uid))

        // Clear L1 RAM cache to confirm watermarks survive on disk
        ChatLocalCacheManager.clearMemoryCache()
        assertTrue(ChatLocalCacheManager.isPushAlreadyProcessedOrSeen(dummyContext, roomId, "msg_b", 2000L, uid))

        // Delayed push for already-seen msg_b must not bump unread
        ChatLocalCacheManager.updateRoomOnIncomingPush(
            context = dummyContext,
            roomId = roomId,
            senderId = friendUid,
            lastMessagePreview = "Are you free?",
            timestamp = 2000L,
            messageId = "msg_b",
            incrementUnread = true,
            userId = uid
        )
        val afterDelayedPush = ChatLocalCacheManager.getCachedRecentChats(dummyContext, uid).first()
        assertEquals(0, afterDelayedPush.unreadCount[uid])
    }

    @Test
    fun testIncomingPushSynthesizesNewRoomAndDeduplicatesRepeatPush() {
        val uid = "test_user"
        val sender = "brand_new_sender"
        val roomId = "${sender}_$uid"

        ChatLocalCacheManager.updateRoomOnIncomingPush(
            context = dummyContext,
            roomId = roomId,
            senderId = sender,
            lastMessagePreview = "First hello!",
            timestamp = 5000L,
            messageId = "msg_new_1",
            incrementUnread = true,
            userId = uid
        )

        val synthesized = ChatLocalCacheManager.getCachedRecentChats(dummyContext, uid).firstOrNull { it.id == roomId }
        assertNotNull("Brand-new room should be synthesized immediately on incoming push", synthesized)
        assertEquals(1, synthesized!!.unreadCount[uid])
        assertEquals("First hello!", synthesized.lastMessage)

        // Duplicate push for same messageId must NOT double-increment unread
        ChatLocalCacheManager.updateRoomOnIncomingPush(
            context = dummyContext,
            roomId = roomId,
            senderId = sender,
            lastMessagePreview = "First hello!",
            timestamp = 5000L,
            messageId = "msg_new_1",
            incrementUnread = true,
            userId = uid
        )
        assertEquals(1, ChatLocalCacheManager.getCachedRecentChats(dummyContext, uid).first { it.id == roomId }.unreadCount[uid])

        // Distinct second messageId should increment to 2
        ChatLocalCacheManager.updateRoomOnIncomingPush(
            context = dummyContext,
            roomId = roomId,
            senderId = sender,
            lastMessagePreview = "Second message",
            timestamp = 6000L,
            messageId = "msg_new_2",
            incrementUnread = true,
            userId = uid
        )
        val afterSecond = ChatLocalCacheManager.getCachedRecentChats(dummyContext, uid).first { it.id == roomId }
        assertEquals(2, afterSecond.unreadCount[uid])
        assertEquals("Second message", afterSecond.lastMessage)
    }

    @Test
    fun testReconcileSnapshotRoomsPreservesFresherPushAndSuppressesKnownReadUnread() {
        val uid = "test_user"
        val friendUid = "friend_sync"
        val roomId = "${friendUid}_$uid"

        val staleCachedRemoteRoom = ChatRoom(
            id = roomId,
            participants = listOf(uid, friendUid),
            lastMessage = "Old message",
            lastSender = friendUid,
            lastMessageTime = 1000L,
            lastMessageId = "msg_old",
            unreadCount = mapOf(uid to 0)
        )
        ChatLocalCacheManager.saveRecentChats(dummyContext, listOf(staleCachedRemoteRoom), uid)

        // Offline push arrives locally
        ChatLocalCacheManager.updateRoomOnIncomingPush(
            context = dummyContext,
            roomId = roomId,
            senderId = friendUid,
            lastMessagePreview = "Fresh pushed message",
            timestamp = 4000L,
            messageId = "msg_fresh",
            incrementUnread = true,
            userId = uid
        )
        ChatLocalCacheManager.updateRoomOnIncomingPush(
            context = dummyContext,
            roomId = "new_sender_$uid",
            senderId = "new_sender",
            lastMessagePreview = "Brand new DM",
            timestamp = 4500L,
            messageId = "msg_dm",
            incrementUnread = true,
            userId = uid
        )

        // Reconciling against a stale Firestore local-cache snapshot must keep fresher push state
        val reconciledCache = ChatLocalCacheManager.reconcileSnapshotRooms(
            context = dummyContext,
            snapshotRooms = listOf(staleCachedRemoteRoom),
            isFromCacheSnapshot = true,
            hasPendingWrites = false,
            userId = uid
        )
        assertEquals(2, reconciledCache.size)
        val pushedRoom = reconciledCache.first { it.id == roomId }
        assertEquals("Fresh pushed message", pushedRoom.lastMessage)
        assertEquals(1, pushedRoom.unreadCount[uid])

        // Now user reads msg_fresh locally
        ChatLocalCacheManager.markRoomReadLocally(dummyContext, roomId, 4000L, "msg_fresh", uid)

        // In-flight server snapshot still showing unread=1 for msg_fresh stays suppressed to 0
        val inFlightServerForSameMsg = staleCachedRemoteRoom.copy(
            lastMessage = "Fresh pushed message",
            lastMessageTime = 4000L,
            lastMessageId = "msg_fresh",
            unreadCount = mapOf(uid to 1)
        )
        val afterReadReconcile = ChatLocalCacheManager.reconcileSnapshotRooms(
            context = dummyContext,
            snapshotRooms = listOf(inFlightServerForSameMsg),
            isFromCacheSnapshot = false,
            hasPendingWrites = false,
            userId = uid
        )
        assertEquals(0, afterReadReconcile.first { it.id == roomId }.unreadCount[uid])

        // Genuinely new unread message (msg_newer) is NOT suppressed
        val newServerMsg = inFlightServerForSameMsg.copy(
            lastMessage = "Another new message",
            lastMessageTime = 5000L,
            lastMessageId = "msg_newer",
            unreadCount = mapOf(uid to 1)
        )
        val afterNewMsgReconcile = ChatLocalCacheManager.reconcileSnapshotRooms(
            context = dummyContext,
            snapshotRooms = listOf(newServerMsg),
            isFromCacheSnapshot = false,
            hasPendingWrites = false,
            userId = uid
        )
        assertEquals(1, afterNewMsgReconcile.first { it.id == roomId }.unreadCount[uid])
    }

    @Test
    fun testMarkRoomUnreadLocallyRestoresUnreadAndClearsWatermark() {
        val uid = "test_user"
        val friendUid = "friend_u"
        val roomId = "${friendUid}_$uid"
        val room = ChatRoom(
            id = roomId,
            participants = listOf(uid, friendUid),
            lastMessage = "Ping",
            lastSender = friendUid,
            lastMessageTime = 2000L,
            lastMessageId = "msg_u1",
            unreadCount = mapOf(uid to 1)
        )
        ChatLocalCacheManager.saveRecentChats(dummyContext, listOf(room), uid)
        ChatLocalCacheManager.markRoomReadLocally(dummyContext, roomId, 2000L, "msg_u1", uid)
        assertEquals(0, ChatLocalCacheManager.getCachedRecentChats(dummyContext, uid).first().unreadCount[uid])
        assertTrue(ChatLocalCacheManager.isMessageIdKnownRead(dummyContext, roomId, "msg_u1", uid))

        ChatLocalCacheManager.markRoomUnreadLocally(dummyContext, roomId, uid)
        assertEquals(1, ChatLocalCacheManager.getCachedRecentChats(dummyContext, uid).first().unreadCount[uid])
        assertFalse(ChatLocalCacheManager.isMessageIdKnownRead(dummyContext, roomId, "msg_u1", uid))
    }
}
