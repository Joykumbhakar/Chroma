package com.chroma.studio.chat.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatScrollAnchorTest {

    @Test
    fun `chronological and reversed lazy indices invert round-trip accurately`() {
        // 10 messages (chron 0 = oldest .. chron 9 = newest) + bottom typing slot at index 0
        assertEquals(1, ChatMessageListCoordinates.chronologicalToLazyIndex(chronIndex = 9, messageCount = 10, hasBottomActivitySlot = true))
        assertEquals(10, ChatMessageListCoordinates.chronologicalToLazyIndex(chronIndex = 0, messageCount = 10, hasBottomActivitySlot = true))

        assertEquals(9, ChatMessageListCoordinates.lazyIndexToChronologicalIndex(lazyIndex = 1, messageCount = 10, hasBottomActivitySlot = true))
        assertEquals(0, ChatMessageListCoordinates.lazyIndexToChronologicalIndex(lazyIndex = 10, messageCount = 10, hasBottomActivitySlot = true))

        // Without bottom activity slot: newest sits at index 0 directly
        assertEquals(0, ChatMessageListCoordinates.chronologicalToLazyIndex(chronIndex = 9, messageCount = 10, hasBottomActivitySlot = false))
        assertEquals(9, ChatMessageListCoordinates.lazyIndexToChronologicalIndex(lazyIndex = 0, messageCount = 10, hasBottomActivitySlot = false))
    }

    @Test
    fun `computeBottomDistancePx treats index 0 or hidden typing slot at index 1 as sticky bottom`() {
        // Empty or cannot scroll toward newer messages -> flush at bottom (0 px)
        assertEquals(
            0,
            ChatMessageListCoordinates.computeBottomDistancePx(
                firstVisibleItemIndex = 0,
                firstVisibleItemScrollOffset = 0,
                typingSlotSizePx = 0,
                canScrollBackward = false,
                isMessageListEmpty = false
            )
        )
        // Collapsed 0px typing slot (index 0) leaves newest message at index 1 with small offset
        assertEquals(
            18,
            ChatMessageListCoordinates.computeBottomDistancePx(
                firstVisibleItemIndex = 1,
                firstVisibleItemScrollOffset = 18,
                typingSlotSizePx = 0,
                canScrollBackward = true,
                isMessageListEmpty = false
            )
        )
        // Scrolled into older messages -> MAX_VALUE so down-arrow FAB shows
        assertEquals(
            Int.MAX_VALUE,
            ChatMessageListCoordinates.computeBottomDistancePx(
                firstVisibleItemIndex = 5,
                firstVisibleItemScrollOffset = 0,
                typingSlotSizePx = 0,
                canScrollBackward = true,
                isMessageListEmpty = false
            )
        )
    }

    @Test
    fun `shouldShowScrollToBottomButton hides FAB for short chats and within tolerance`() {
        assertFalse(ChatMessageListCoordinates.shouldShowScrollToBottomButton(bottomDistancePx = 0, tolerancePx = 60, isMessageListEmpty = false))
        assertFalse(ChatMessageListCoordinates.shouldShowScrollToBottomButton(bottomDistancePx = 45, tolerancePx = 60, isMessageListEmpty = false))
        assertFalse(ChatMessageListCoordinates.shouldShowScrollToBottomButton(bottomDistancePx = 500, tolerancePx = 60, isMessageListEmpty = true))
        assertTrue(ChatMessageListCoordinates.shouldShowScrollToBottomButton(bottomDistancePx = 120, tolerancePx = 60, isMessageListEmpty = false))
    }

    @Test
    fun `shouldLoadOlderMessages triggers only when scrolling near visual top end`() {
        assertFalse(
            ChatMessageListCoordinates.shouldLoadOlderMessages(
                lastVisibleIndex = 10,
                totalItemsCount = 26,
                totalMessagesCount = 80,
                visibleMessagesCount = 25,
                hasViewModel = true
            )
        )
        assertTrue(
            ChatMessageListCoordinates.shouldLoadOlderMessages(
                lastVisibleIndex = 22,
                totalItemsCount = 26,
                totalMessagesCount = 80,
                visibleMessagesCount = 25,
                hasViewModel = true
            )
        )
    }
}
