package com.chroma.studio.chat.data

import android.content.Context
import android.content.ContextWrapper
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

class ViewOnceMessageTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var mockFilesDir: File
    private lateinit var dummyContext: Context

    private class TestContext(private val dir: File) : ContextWrapper(null) {
        override fun getFilesDir(): File = dir
    }

    @Before
    fun setUp() {
        mockFilesDir = tempFolder.newFolder("view_once_cache")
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
    fun uiChatMessage_isViewOnceMedia_andOpenedState_behaveLikeWhatsApp() {
        val incomingUnopened = ChatMessage(
            id = "m1",
            senderId = "sender_1",
            senderName = "Alice",
            mediaType = "image",
            mediaUrl = "https://example.com/secret.jpg",
            time = "10:00",
            viewOnce = true,
            viewedOnceBy = emptyMap()
        )
        assertTrue(incomingUnopened.isViewOnceMedia())
        assertFalse(incomingUnopened.isViewOnceOpenedFor("recipient_1", isOutgoing = false))

        // Group chat: another participant opened, but current recipient hasn't yet
        val groupOpenedByOther = incomingUnopened.copy(
            viewedOnceBy = mapOf("recipient_2" to 123456L)
        )
        assertFalse(groupOpenedByOther.isViewOnceOpenedFor("recipient_1", isOutgoing = false))
        assertTrue(groupOpenedByOther.isViewOnceOpenedFor("recipient_2", isOutgoing = false))

        // Outgoing sender sees Opened once any recipient opens
        val outgoingUnopened = incomingUnopened.copy(senderId = "sender_1", viewedOnceBy = emptyMap())
        assertFalse(outgoingUnopened.isViewOnceOpenedFor("sender_1", isOutgoing = true))

        val outgoingOpened = outgoingUnopened.copy(viewedOnceBy = mapOf("recipient_1" to 999999L))
        assertTrue(outgoingOpened.isViewOnceOpenedFor("sender_1", isOutgoing = true))
    }

    @Test
    fun toDisplayMessage_mapsViewOnce_masksOpenedCaption_andFormatsReplyQuote() {
        val parentVoPhoto = com.chroma.studio.model.ChatMessage(
            id = "vo_photo",
            senderId = "sender_1",
            text = "Top secret photo caption",
            imageUrl = "https://example.com/vo.jpg",
            messageType = "image",
            viewOnce = true,
            viewedOnceBy = mapOf("recipient_1" to 55555L)
        )
        val parentVoVideo = com.chroma.studio.model.ChatMessage(
            id = "vo_video",
            senderId = "sender_1",
            text = "Top secret video caption",
            imageUrl = "https://example.com/vo.mp4",
            messageType = "video",
            viewOnce = true
        )
        val replyToVideo = com.chroma.studio.model.ChatMessage(
            id = "reply_1",
            senderId = "recipient_1",
            text = "Nice!",
            messageType = "text",
            replyToMessageId = "vo_video"
        )

        val allMap = mapOf(
            "vo_photo" to parentVoPhoto,
            "vo_video" to parentVoVideo,
            "reply_1" to replyToVideo
        )

        val mappedOpened = ChatAdapters.toDisplayMessage(
            msg = parentVoPhoto,
            currentUid = "recipient_1",
            userProfiles = emptyMap(),
            allMessagesMap = allMap
        )
        assertTrue(mappedOpened.viewOnce)
        assertEquals(mapOf("recipient_1" to 55555L), mappedOpened.viewedOnceBy)
        // Once recipient opened View Once media, caption must be hidden
        assertNull(mappedOpened.text)

        val mappedReply = ChatAdapters.toDisplayMessage(
            msg = replyToVideo,
            currentUid = "recipient_1",
            userProfiles = emptyMap(),
            allMessagesMap = allMap
        )
        assertEquals("1 Video", mappedReply.replyTo?.text)
    }

    @Test
    fun localCacheManager_markViewOnceOpenedLocally_persistsOpenedStateOffline() {
        val roomId = "room_vo_1"
        val uid = "recipient_1"
        val msg = com.chroma.studio.model.ChatMessage(
            id = "m_vo_1",
            senderId = "sender_1",
            text = "Secret",
            timestamp = 1700000000000L,
            imageUrl = "https://example.com/vo.jpg",
            messageType = "image",
            viewOnce = true,
            viewedOnceBy = emptyMap()
        )
        ChatLocalCacheManager.saveMessages(dummyContext, roomId, listOf(msg), userId = uid)
        ChatLocalCacheManager.markViewOnceOpenedLocally(
            context = dummyContext,
            roomId = roomId,
            messageId = "m_vo_1",
            viewerUid = uid,
            openedAtMs = 1700000001234L,
            userId = uid
        )

        val reloaded = ChatLocalCacheManager.getCachedMessages(dummyContext, roomId, userId = uid)
        assertEquals(1, reloaded.size)
        val updated = reloaded.first()
        assertTrue(updated.viewOnce)
        assertEquals(1700000001234L, updated.viewedOnceBy[uid])
        assertTrue(updated.isRead)
        assertEquals("", updated.text)
    }
}
