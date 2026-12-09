package com.chroma.studio.chat

import com.chroma.studio.chat.data.ChatRoomSuppressionLogic
import com.chroma.studio.ui.components.DynamicIslandEvent
import com.chroma.studio.ui.components.DynamicIslandQueueCoordinator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DynamicIslandQueueCoordinatorTest {

    private fun status(title: String) = DynamicIslandEvent.Status(title = title)

    private fun chat(roomId: String, msgId: String, text: String = "Hi") =
        DynamicIslandEvent.ChatMessage(
            roomId = roomId,
            messageId = msgId,
            senderName = "Alex",
            messageText = text
        )

    @Test
    fun `urgent chat message preempts idle status toast immediately`() {
        val coordinator = DynamicIslandQueueCoordinator()
        coordinator.enqueue(status("Copied"))
        assertTrue(coordinator.currentPresentation.value?.event is DynamicIslandEvent.Status)

        val chatEvent = chat("r1", "m1", "Hello!")
        coordinator.enqueue(chatEvent)

        assertEquals(chatEvent, coordinator.currentPresentation.value?.event)
        assertEquals(0, coordinator.pendingCount())
    }

    @Test
    fun `user interacting protects expanded reply from incoming notifications and coalesces status toasts`() {
        val coordinator = DynamicIslandQueueCoordinator()
        val firstChat = coordinator.enqueue(chat("r1", "m1", "Reply me"))!!
        coordinator.setUserInteracting(true)

        val secondChat = chat("r2", "m2", "Wait for me")
        coordinator.enqueue(secondChat)
        coordinator.enqueue(status("Saved 1"))
        coordinator.enqueue(status("Saved 2"))

        // Active expanded item stays visible uninterrupted
        assertEquals(firstChat.instanceId, coordinator.currentPresentation.value?.instanceId)
        // Queue holds secondChat + single coalesced Status("Saved 2")
        assertEquals(2, coordinator.pendingCount())

        // Dismissing current promotes secondChat
        coordinator.dismiss(firstChat.instanceId)
        assertEquals(secondChat, coordinator.currentPresentation.value?.event)

        // Dismissing secondChat promotes the coalesced Status("Saved 2")
        coordinator.dismiss()
        assertEquals("Saved 2", (coordinator.currentPresentation.value?.event as? DynamicIslandEvent.Status)?.title)
    }

    @Test
    fun `stale dismiss with outdated instanceId never kills newly active notification`() {
        val coordinator = DynamicIslandQueueCoordinator()
        val first = coordinator.enqueue(status("First"))!!
        val second = coordinator.enqueue(status("Second"))!!

        // Stale timer from "First" arrives late after "Second" took over
        coordinator.dismiss(expectedInstanceId = first.instanceId)
        assertEquals(second.instanceId, coordinator.currentPresentation.value?.instanceId)

        // Matching dismiss clears "Second" cleanly
        coordinator.dismiss(expectedInstanceId = second.instanceId)
        assertNull(coordinator.currentPresentation.value)
    }

    @Test
    fun `suppression clears queue and blocks new presentations cleanly`() {
        val coordinator = DynamicIslandQueueCoordinator()
        coordinator.enqueue(chat("r1", "m1"))
        coordinator.setSuppressed(true)

        assertNull(coordinator.currentPresentation.value)
        assertEquals(0, coordinator.pendingCount())
        assertNull(coordinator.enqueue(chat("r1", "m2")))

        coordinator.setSuppressed(false)
        assertEquals("m2", (coordinator.enqueue(chat("r1", "m2"))?.event as? DynamicIslandEvent.ChatMessage)?.messageId)
    }

    @Test
    fun `pendingCount flow tracks queued alerts accurately across enqueue and dismiss`() {
        val coordinator = DynamicIslandQueueCoordinator()
        assertEquals(0, coordinator.pendingCount.value)

        val first = coordinator.enqueue(chat("r1", "m1", "First"))!!
        assertEquals(0, coordinator.pendingCount.value)

        coordinator.enqueue(chat("r1", "m2", "Second"))
        coordinator.enqueue(chat("r1", "m3", "Third"))
        assertEquals(2, coordinator.pendingCount.value)

        coordinator.dismiss(expectedInstanceId = first.instanceId)
        assertEquals(1, coordinator.pendingCount.value)

        coordinator.dismiss()
        assertEquals(0, coordinator.pendingCount.value)
    }

    @Test
    fun `incoming call preempts active notification immediately`() {
        val coordinator = DynamicIslandQueueCoordinator()
        coordinator.enqueue(chat("r1", "m1", "Hello"))

        val incomingCall = DynamicIslandEvent.IncomingCall(
            callId = "call_123",
            roomId = "room_1",
            callerName = "Joy",
            isVideo = true,
            onAccept = {},
            onDecline = {},
            onExpand = {}
        )
        coordinator.enqueue(incomingCall)

        val current = coordinator.currentPresentation.value?.event as? DynamicIslandEvent.IncomingCall
        assertEquals("call_123", current?.callId)
        assertEquals(true, current?.isVideo)
    }

    @Test
    fun `incoming call still arrives when DynamicIsland suppression is active and survives setSuppressed`() {
        val coordinator = DynamicIslandQueueCoordinator()
        coordinator.enqueue(chat("r1", "m1", "Hello"))
        coordinator.setSuppressed(true)

        // Regular chat banner was cleared and remains suppressed
        assertNull(coordinator.currentPresentation.value)
        assertNull(coordinator.enqueue(chat("r1", "m2")))

        // Incoming call bypasses suppression so users in editors never miss foreground calls
        val call = DynamicIslandEvent.IncomingCall(
            callId = "call_suppressed",
            roomId = "room_1",
            callerName = "Bholanath",
            isVideo = false,
            onAccept = {},
            onDecline = {},
            onExpand = {}
        )
        coordinator.enqueue(call)
        val active = coordinator.currentPresentation.value?.event as? DynamicIslandEvent.IncomingCall
        assertEquals("call_suppressed", active?.callId)

        // Re-applying suppression clears non-call notifications without cancelling an active call alert
        coordinator.setSuppressed(true)
        assertEquals("call_suppressed", (coordinator.currentPresentation.value?.event as? DynamicIslandEvent.IncomingCall)?.callId)
    }

    @Test
    fun `dismissMatching removes current and queued messages for active room while keeping others`() {
        val coordinator = DynamicIslandQueueCoordinator()
        coordinator.enqueue(chat("uidA_uidB", "m1", "Voice 1"))
        coordinator.enqueue(chat("uidA_uidB", "m2", "Voice 2"))
        coordinator.enqueue(chat("uidA_uidC", "m3", "Other chat"))

        coordinator.dismissMatching { event ->
            event is DynamicIslandEvent.ChatMessage && event.roomId == "uidA_uidB"
        }

        val current = coordinator.currentPresentation.value?.event as? DynamicIslandEvent.ChatMessage
        assertEquals("uidA_uidC", current?.roomId)
        assertEquals("m3", current?.messageId)
        assertEquals(0, coordinator.pendingCount())
    }

    @Test
    fun `normalizeRoomId and doRoomIdsMatch unify direct reversed and canonical room ids`() {
        val canonical = "userA_userB"
        assertEquals(canonical, ChatRoomSuppressionLogic.normalizeRoomId("userB_userA", "userA"))
        assertEquals(canonical, ChatRoomSuppressionLogic.normalizeRoomId("direct_userB", "userA"))
        assertEquals("group_123", ChatRoomSuppressionLogic.normalizeRoomId("group_123", "userA"))

        assertTrue(ChatRoomSuppressionLogic.doRoomIdsMatch("userA_userB", "userB_userA", currentUid = "userA"))
        assertTrue(ChatRoomSuppressionLogic.doRoomIdsMatch("userA_userB", "direct_userB", currentUid = "userA"))
        assertFalse(ChatRoomSuppressionLogic.doRoomIdsMatch("userA_userB", "userA_userC", currentUid = "userA"))
    }

    @Test
    fun `isChatSurfaceActiveForRoute recognizes stripped chat route when foreground resumed`() {
        // NavBackStack route stripped via substringBefore("/") produces "chat" for "chat/{roomId}"
        assertTrue(
            ChatRoomSuppressionLogic.isChatSurfaceActiveForRoute(
                currentRoute = "chat",
                fullRoute = "chat/{roomId}",
                pagerPage = 0,
                activeRoomId = null,
                isInsideChatTab = false,
                isHomeResumed = true
            )
        )
        // Messages tab (page 3) with open thread is active; inbox list alone is not active
        assertTrue(
            ChatRoomSuppressionLogic.isChatSurfaceActiveForRoute(
                currentRoute = "main",
                fullRoute = "main",
                pagerPage = 3,
                activeRoomId = "userA_userB",
                isInsideChatTab = true,
                isHomeResumed = true
            )
        )
        assertFalse(
            ChatRoomSuppressionLogic.isChatSurfaceActiveForRoute(
                currentRoute = "main",
                fullRoute = "main",
                pagerPage = 3,
                activeRoomId = null,
                isInsideChatTab = false,
                isHomeResumed = true
            )
        )
        // Background/paused activity never counts as visible chat surface
        assertFalse(
            ChatRoomSuppressionLogic.isChatSurfaceActiveForRoute(
                currentRoute = "chat",
                fullRoute = "chat/{roomId}",
                pagerPage = 0,
                activeRoomId = "userA_userB",
                isInsideChatTab = true,
                isHomeResumed = false
            )
        )
    }

    @Test
    fun `shouldSuppressChatBanner suppresses active user or normalized room only while foreground chat visible`() {
        assertTrue(
            ChatRoomSuppressionLogic.shouldSuppressChatBanner(
                isAppInForeground = true,
                isChatSurfaceVisible = true,
                activeRoomId = "direct_userB",
                activeRecipientId = "userB",
                targetRoomId = "userB_userA",
                targetSenderId = "userB",
                currentUid = "userA"
            )
        )
        assertTrue(
            ChatRoomSuppressionLogic.shouldSuppressChatBanner(
                isAppInForeground = true,
                isChatSurfaceVisible = true,
                activeRoomId = "userA_userB",
                activeRecipientId = null,
                targetRoomId = "",
                targetSenderId = "userB",
                currentUid = "userA"
            )
        )
        assertFalse(
            ChatRoomSuppressionLogic.shouldSuppressChatBanner(
                isAppInForeground = true,
                isChatSurfaceVisible = true,
                activeRoomId = "userA_userB",
                activeRecipientId = "userB",
                targetRoomId = "userA_userC",
                targetSenderId = "userC",
                currentUid = "userA"
            )
        )
        assertFalse(
            ChatRoomSuppressionLogic.shouldSuppressChatBanner(
                isAppInForeground = true,
                isChatSurfaceVisible = false,
                activeRoomId = "userA_userB",
                activeRecipientId = "userB",
                targetRoomId = "userA_userB",
                targetSenderId = "userB",
                currentUid = "userA"
            )
        )
    }
}
