package com.chroma.studio.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class StorageCacheLogicTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun calculateDirectoryBytes_sumsNestedFilesAndDeduplicatesDirectories() {
        val cacheA = tempFolder.newFolder("cacheA")
        val nested = File(cacheA, "images").apply { mkdirs() }
        val file1 = File(cacheA, "a.tmp").apply { writeBytes(ByteArray(1200)) }
        val file2 = File(nested, "b.jpg").apply { writeBytes(ByteArray(3400)) }
        val cacheB = tempFolder.newFolder("cacheB")
        File(cacheB, "c.bin").apply { writeBytes(ByteArray(400)) }

        assertEquals(1200L, file1.length())
        assertEquals(3400L, file2.length())

        val total = StorageCacheLogic.calculateDirectoryBytes(
            listOf(cacheA, cacheA, null, cacheB, File(tempFolder.root, "missing"))
        )
        assertEquals(5000L, total)
    }

    @Test
    fun clearDirectories_deletesFilesAndKeepsRootsIntact() {
        val cacheDir = tempFolder.newFolder("cacheRoot")
        val sub = File(cacheDir, "thumb").apply { mkdirs() }
        File(cacheDir, "one.dat").writeBytes(ByteArray(2048))
        File(sub, "two.dat").writeBytes(ByteArray(1024))

        val freed = StorageCacheLogic.clearDirectories(listOf(cacheDir, null))

        assertEquals(3072L, freed)
        assertTrue(cacheDir.exists())
        assertEquals(0L, StorageCacheLogic.calculateDirectoryBytes(listOf(cacheDir)))
    }

    @Test
    fun formatCacheSizeLabel_formatsCleanKbMbAndGbThresholds() {
        assertEquals("Clean", StorageCacheLogic.formatCacheSizeLabel(0L))
        assertEquals("Clean", StorageCacheLogic.formatCacheSizeLabel(25L * 1024L))
        assertEquals("120 KB", StorageCacheLogic.formatCacheSizeLabel(120L * 1024L))
        assertEquals("14.5 MB", StorageCacheLogic.formatCacheSizeLabel((14.5 * 1024 * 1024).toLong()))
        assertEquals("1.25 GB", StorageCacheLogic.formatCacheSizeLabel((1.25 * 1024 * 1024 * 1024).toLong()))
    }

    @Test
    fun cycleAutoDownloadMode_rotatesThroughAllModesAndHandlesUnknown() {
        assertEquals("Wi-Fi Only", StorageCacheLogic.cycleAutoDownloadMode("Wi-Fi and Cellular"))
        assertEquals("Never", StorageCacheLogic.cycleAutoDownloadMode("Wi-Fi Only"))
        assertEquals("Wi-Fi and Cellular", StorageCacheLogic.cycleAutoDownloadMode("Never"))
        assertEquals("Wi-Fi and Cellular", StorageCacheLogic.cycleAutoDownloadMode("CustomUnknown"))
    }

    @Test
    fun shouldPostDynamicIslandEvent_respectsAlertToggleExceptIncomingCalls() {
        assertTrue(StorageCacheLogic.shouldPostDynamicIslandEvent(alertsEnabled = true, isIncomingCall = false))
        assertFalse(StorageCacheLogic.shouldPostDynamicIslandEvent(alertsEnabled = false, isIncomingCall = false))
        assertTrue(StorageCacheLogic.shouldPostDynamicIslandEvent(alertsEnabled = false, isIncomingCall = true))
    }
}
