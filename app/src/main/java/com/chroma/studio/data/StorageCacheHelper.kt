package com.chroma.studio.data

import android.content.Context
import java.io.File
import java.util.Locale

/**
 * Pure JVM-testable logic for app storage cache measurement, formatting,
 * auto-download option cycling, and Dynamic Island alert policy.
 */
object StorageCacheLogic {

    val AUTO_DOWNLOAD_OPTIONS: List<String> = listOf(
        "Wi-Fi and Cellular",
        "Wi-Fi Only",
        "Never"
    )

    private const val CLEAN_THRESHOLD_BYTES = 50L * 1024L
    private const val ONE_MB_BYTES = 1024L * 1024L
    private const val ONE_GB_BYTES = 1024L * 1024L * 1024L

    fun calculateDirectoryBytes(dirs: List<File?>): Long {
        var total = 0L
        dirs.filterNotNull().distinctBy { it.absolutePath }.forEach { root ->
            if (!root.exists()) return@forEach
            root.walkBottomUp().forEach { file ->
                if (file.isFile) {
                    total += file.length().coerceAtLeast(0L)
                }
            }
        }
        return total
    }

    fun clearDirectories(dirs: List<File?>): Long {
        var freed = 0L
        dirs.filterNotNull().distinctBy { it.absolutePath }.forEach { root ->
            if (!root.exists()) return@forEach
            root.walkBottomUp().forEach { file ->
                if (file == root) return@forEach
                val sizeIfFile = if (file.isFile) file.length().coerceAtLeast(0L) else 0L
                val shouldDelete = file.isFile || (file.isDirectory && (file.list()?.isEmpty() == true))
                if (shouldDelete && runCatching { file.delete() }.getOrDefault(false)) {
                    freed += sizeIfFile
                }
            }
        }
        return freed
    }

    fun formatCacheSizeLabel(bytes: Long): String {
        val safeBytes = bytes.coerceAtLeast(0L)
        return when {
            safeBytes < CLEAN_THRESHOLD_BYTES -> "Clean"
            safeBytes < ONE_MB_BYTES -> "${(safeBytes / 1024L).coerceAtLeast(1L)} KB"
            safeBytes < ONE_GB_BYTES -> String.format(Locale.US, "%.1f MB", safeBytes / ONE_MB_BYTES.toFloat())
            else -> String.format(Locale.US, "%.2f GB", safeBytes / ONE_GB_BYTES.toFloat())
        }
    }

    fun cycleAutoDownloadMode(current: String): String {
        val idx = AUTO_DOWNLOAD_OPTIONS.indexOf(current)
        val nextIdx = if (idx < 0) 0 else (idx + 1) % AUTO_DOWNLOAD_OPTIONS.size
        return AUTO_DOWNLOAD_OPTIONS[nextIdx]
    }

    fun shouldPostDynamicIslandEvent(
        alertsEnabled: Boolean,
        isIncomingCall: Boolean
    ): Boolean {
        return isIncomingCall || alertsEnabled
    }
}

object StorageCacheHelper {

    fun appCacheDirectories(context: Context): List<File?> {
        return listOf(
            context.cacheDir,
            context.externalCacheDir,
            context.codeCacheDir
        )
    }

    fun measureAppCacheBytes(context: Context): Long {
        return runCatching {
            StorageCacheLogic.calculateDirectoryBytes(appCacheDirectories(context))
        }.getOrDefault(0L)
    }

    fun clearAppCacheBytes(context: Context): Long {
        return runCatching {
            StorageCacheLogic.clearDirectories(appCacheDirectories(context))
        }.getOrDefault(0L)
    }
}
