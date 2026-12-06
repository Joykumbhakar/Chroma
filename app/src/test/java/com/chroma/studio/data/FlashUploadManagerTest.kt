package com.chroma.studio.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FlashUploadManagerTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        FlashUploadManager.dismiss()
    }

    @After
    fun tearDown() {
        FlashUploadManager.dismiss()
        Dispatchers.resetMain()
    }

    @Test
    fun `setFailedIfUploading marks interrupted 85 percent upload as failed and preserves retry`() {
        var retried = false
        FlashUploadManager.startUpload(
            thumbnailBitmap = null,
            title = "Summer Reel",
            statusText = "Posting Flash to Community…",
            draftId = "draft_42",
            retryAction = { retried = true }
        )
        FlashUploadManager.updateProgress(0.85f, "Finalizing video upload…")

        assertEquals(UploadStatus.UPLOADING, FlashUploadManager.currentTask.value?.status)
        assertEquals(0.85f, FlashUploadManager.currentTask.value?.progress ?: 0f, 0.001f)

        FlashUploadManager.setFailedIfUploading("Upload interrupted — tap Retry")

        val failed = FlashUploadManager.currentTask.value
        assertNotNull(failed)
        assertEquals(UploadStatus.FAILED, failed!!.status)
        assertEquals("Upload interrupted — tap Retry", failed.errorMessage)

        FlashUploadManager.retry()
        assertTrue(retried)
        assertEquals(UploadStatus.UPLOADING, FlashUploadManager.currentTask.value?.status)
        assertNull(FlashUploadManager.currentTask.value?.errorMessage)
    }

    @Test
    fun `setFailedIfUploading does not override completed upload`() {
        FlashUploadManager.startUpload(
            thumbnailBitmap = null,
            title = "Done Reel"
        )
        FlashUploadManager.updateProgress(0.85f, "Finalizing video upload…")
        FlashUploadManager.updateProgress(0.95f, "Publishing to Community…")
        FlashUploadManager.setSuccess("Posted! 🎉")

        FlashUploadManager.setFailedIfUploading("Upload interrupted")
        assertEquals(UploadStatus.SUCCESS, FlashUploadManager.currentTask.value?.status)
    }
}
