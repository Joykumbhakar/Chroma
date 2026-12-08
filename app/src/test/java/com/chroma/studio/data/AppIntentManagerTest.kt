package com.chroma.studio.data

import com.chroma.studio.AppIntentManager
import com.chroma.studio.model.SharedIncomingData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.UUID

class AppIntentManagerTest {

    @Test
    fun pendingShareIsPreservedUntilMatchingConsumeAndDeduplicatesReplay() {
        val shareId = "share_${UUID.randomUUID()}"
        val payload = SharedIncomingData(
            text = "https://oscellion.vercel.app/u/demo",
            mimeType = "text/plain",
            id = shareId
        )

        AppIntentManager.dispatchIncomingShare(payload)
        assertEquals(shareId, AppIntentManager.peekPendingIncomingShare()?.id)
        assertNull(AppIntentManager.consumePendingIncomingShare("wrong_id"))
        assertEquals(shareId, AppIntentManager.peekPendingIncomingShare()?.id)

        val consumed = AppIntentManager.consumePendingIncomingShare(shareId)
        assertEquals(payload, consumed)
        assertNull(AppIntentManager.peekPendingIncomingShare())

        // Re-dispatching the exact same consumed share ID must be ignored
        AppIntentManager.dispatchIncomingShare(payload)
        assertNull(AppIntentManager.peekPendingIncomingShare())
    }

    @Test
    fun markShareConsumedClearsPendingFlowAndBlocksReplay() {
        val shareId = "share_${UUID.randomUUID()}"
        val payload = SharedIncomingData(
            text = "Hello from another app",
            mimeType = "text/plain",
            id = shareId
        )

        AppIntentManager.dispatchIncomingShare(payload)
        assertEquals(shareId, AppIntentManager.peekPendingIncomingShare()?.id)

        AppIntentManager.markShareConsumed(shareId)
        assertNull(AppIntentManager.peekPendingIncomingShare())

        AppIntentManager.dispatchIncomingShare(payload)
        assertNull(AppIntentManager.peekPendingIncomingShare())
    }
}
