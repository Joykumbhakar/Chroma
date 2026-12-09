package com.chroma.studio.chat.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatScrollAnchorTest {

    @Test
    fun computeRemainingBelowBottomPx_returnsZeroWhenAtBottomDespiteContentPadding() {
        // Last item ends at 1970 while viewportEndOffset is 2000 and afterContentPadding is 30
        val remaining = computeRemainingBelowBottomPx(
            totalItemsCount = 20,
            canScrollForward = true,
            lastVisibleIndex = 19,
            lastVisibleOffset = 1770,
            lastVisibleSize = 200,
            viewportEndOffset = 2000,
            afterContentPadding = 30
        )
        assertEquals(0, remaining)
    }

    @Test
    fun computeRemainingBelowBottomPx_detectsKeyboardClippingBehindInputBar() {
        // Keyboard shrank viewportEndOffset from 2000 down to 1200 before scroll catch-up
        val remaining = computeRemainingBelowBottomPx(
            totalItemsCount = 20,
            canScrollForward = true,
            lastVisibleIndex = 19,
            lastVisibleOffset = 1080,
            lastVisibleSize = 220,
            viewportEndOffset = 1200,
            afterContentPadding = 30
        )
        assertEquals(130, remaining)
        assertTrue(remaining > 60)
    }

    @Test
    fun computeRemainingBelowBottomPx_returnsMaxIntWhenScrolledUpToOlderItems() {
        val remaining = computeRemainingBelowBottomPx(
            totalItemsCount = 20,
            canScrollForward = true,
            lastVisibleIndex = 15,
            lastVisibleOffset = 1800,
            lastVisibleSize = 200,
            viewportEndOffset = 2000,
            afterContentPadding = 30
        )
        assertEquals(Int.MAX_VALUE, remaining)
    }

    @Test
    fun computeRemainingBelowBottomPx_returnsZeroWhenEmptyOrCannotScrollForward() {
        assertEquals(
            0,
            computeRemainingBelowBottomPx(
                totalItemsCount = 0,
                canScrollForward = false,
                lastVisibleIndex = null,
                lastVisibleOffset = 0,
                lastVisibleSize = 0,
                viewportEndOffset = 2000,
                afterContentPadding = 30
            )
        )
        assertEquals(
            0,
            computeRemainingBelowBottomPx(
                totalItemsCount = 10,
                canScrollForward = false,
                lastVisibleIndex = 9,
                lastVisibleOffset = 1750,
                lastVisibleSize = 220,
                viewportEndOffset = 2000,
                afterContentPadding = 30
            )
        )
    }
}
