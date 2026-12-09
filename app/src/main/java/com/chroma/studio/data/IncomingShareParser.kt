package com.chroma.studio.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.Log
import android.webkit.MimeTypeMap
import androidx.core.content.pm.ShortcutManagerCompat
import com.chroma.studio.chat.media.ChatMediaLimiter
import com.chroma.studio.model.SharedIncomingData
import com.chroma.studio.model.SharedItemKind
import com.chroma.studio.model.SharedMediaItem
import com.chroma.studio.model.SharedTargetAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID

/**
 * Pure classification helpers + IO-safe Android Share Sheet URI stager.
 *
 * External `ACTION_SEND` / `ACTION_SEND_MULTIPLE` grants expire quickly when activities close
 * or recreate, so incoming `content://` streams are copied immediately into
 * `cacheDir/shared_imports/` with resolved MIME types, filenames, and byte sizes.
 */
object IncomingShareParser {
    private const val TAG = "IncomingShareParser"
    private const val SHARED_IMPORTS_DIR = "shared_imports"
    private const val DIRECT_SHARE_PREFIX = "share_room:"
    private const val STALE_IMPORT_MAX_AGE_MS = 24L * 60L * 60L * 1000L

    private val IMAGE_EXTS = setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "heif", "bmp", "svg", "avif")
    private val VIDEO_EXTS = setOf("mp4", "mov", "mkv", "webm", "3gp", "avi", "m4v", "ts")
    private val AUDIO_EXTS = setOf("mp3", "wav", "m4a", "aac", "ogg", "flac", "opus", "wma", "amr")

    fun classifyShareMimeAndExtension(
        mimeType: String?,
        fileNameOrPath: String?
    ): SharedItemKind {
        val cleanMime = mimeType?.trim()?.lowercase(Locale.US).orEmpty()
        if (cleanMime.startsWith("image/")) return SharedItemKind.IMAGE
        if (cleanMime.startsWith("video/")) return SharedItemKind.VIDEO
        if (cleanMime.startsWith("audio/")) return SharedItemKind.AUDIO

        val ext = extractExtension(fileNameOrPath)
        return when {
            ext in IMAGE_EXTS -> SharedItemKind.IMAGE
            ext in VIDEO_EXTS -> SharedItemKind.VIDEO
            ext in AUDIO_EXTS -> SharedItemKind.AUDIO
            else -> SharedItemKind.DOCUMENT
        }
    }

    fun extractExtension(fileNameOrPath: String?): String {
        val clean = fileNameOrPath?.trim()
            ?.substringBefore('?')
            ?.substringBefore('#')
            ?.substringAfterLast('/')
            .orEmpty()
        if (!clean.contains('.')) return ""
        return clean.substringAfterLast('.').trim().lowercase(Locale.US)
    }

    fun sanitizeSharedFileName(rawName: String?, fallbackExt: String = "bin"): String {
        val trimmed = rawName?.trim().orEmpty()
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace(Regex("[\\r\\n\\t\\u0000]"), "_")
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .trim('_')
        val cleanExt = fallbackExt.trim('.').lowercase(Locale.US).ifBlank { "bin" }
        if (trimmed.isBlank()) {
            return "shared_${System.currentTimeMillis()}.$cleanExt"
        }
        return if (trimmed.contains('.') && trimmed.substringAfterLast('.').isNotBlank()) {
            trimmed.take(96)
        } else {
            "${trimmed.take(80)}.$cleanExt"
        }
    }

    fun resolveSupportedShareActions(data: SharedIncomingData): List<SharedTargetAction> {
        return resolveSupportedShareActions(
            hasImages = data.hasImages,
            hasVideos = data.hasVideos,
            hasAudio = data.hasAudio,
            hasDocuments = data.hasDocuments,
            hasText = data.hasText,
            hasUris = data.hasUris
        )
    }

    fun resolveSupportedShareActions(
        hasImages: Boolean,
        hasVideos: Boolean,
        hasAudio: Boolean,
        hasDocuments: Boolean,
        hasText: Boolean,
        hasUris: Boolean
    ): List<SharedTargetAction> {
        val actions = mutableListOf(SharedTargetAction.CHAT_MESSAGE)
        val hasStoryOrPostCompatibleContent = hasImages || hasVideos || (!hasUris && hasText)

        if (hasStoryOrPostCompatibleContent) {
            actions.add(SharedTargetAction.STORY_EDITOR)
            actions.add(SharedTargetAction.POST_CREATION)
        }
        if (hasImages || hasVideos) {
            actions.add(SharedTargetAction.VIDEO_EDITOR)
        }
        if (hasAudio) {
            actions.add(SharedTargetAction.AUDIO_STUDIO)
        }
        if (hasDocuments && !hasImages && !hasVideos && !hasAudio) {
            // Document/PDF/ZIP files route exclusively to Chat where file attachments are supported.
            return listOf(SharedTargetAction.CHAT_MESSAGE)
        }
        return actions.distinct()
    }

    fun extractDirectShareRoomId(intent: Intent?): String? {
        if (intent == null) return null
        val shortcutId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            intent.getStringExtra(ShortcutManagerCompat.EXTRA_SHORTCUT_ID)
                ?: intent.getStringExtra("android.intent.extra.shortcut.ID")
        } else {
            intent.getStringExtra("android.intent.extra.shortcut.ID")
        }?.trim().orEmpty()
        if (shortcutId.startsWith(DIRECT_SHARE_PREFIX)) {
            return shortcutId.removePrefix(DIRECT_SHARE_PREFIX).trim().takeIf { it.isNotBlank() }
        }
        return null
    }

    fun buildDirectShareShortcutId(roomId: String): String = "$DIRECT_SHARE_PREFIX$roomId"

    fun pruneStaleSharedImports(cacheDir: File, maxAgeMs: Long = STALE_IMPORT_MAX_AGE_MS) {
        val dir = File(cacheDir, SHARED_IMPORTS_DIR)
        if (!dir.exists() || !dir.isDirectory) return
        val cutoff = System.currentTimeMillis() - maxAgeMs
        dir.listFiles()?.forEach { file ->
            if (file.isFile && file.lastModified() < cutoff) {
                runCatching { file.delete() }
            }
        }
    }

    suspend fun parseAndStageShareIntent(
        context: Context,
        intent: Intent?
    ): SharedIncomingData? = withContext(Dispatchers.IO) {
        if (intent == null) return@withContext null
        val action = intent.action ?: return@withContext null
        if (action != Intent.ACTION_SEND && action != Intent.ACTION_SEND_MULTIPLE) {
            return@withContext null
        }

        val appContext = context.applicationContext
        pruneStaleSharedImports(appContext.cacheDir)

        val rawUris = extractRawUris(intent)
        val text = intent.getStringExtra(Intent.EXTRA_TEXT)
        val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT)
        val intentMime = intent.type
        val directRoomId = extractDirectShareRoomId(intent)

        if (rawUris.isEmpty() && text.isNullOrBlank()) {
            return@withContext null
        }

        val stagedItems = mutableListOf<SharedMediaItem>()
        var oversizedCount = 0
        val importsDir = File(appContext.cacheDir, SHARED_IMPORTS_DIR).apply { mkdirs() }

        for (rawUri in rawUris) {
            val probed = probeAndStageUri(appContext, rawUri, intentMime, importsDir)
            if (probed.isOversized) {
                oversizedCount++
                continue
            }
            if (probed.item != null) {
                stagedItems.add(probed.item)
            }
        }

        if (stagedItems.isEmpty() && text.isNullOrBlank() && oversizedCount == 0) {
            return@withContext null
        }

        SharedIncomingData(
            uris = stagedItems.map { it.uri },
            text = text,
            mimeType = intentMime,
            subject = subject,
            items = stagedItems,
            directShareRoomId = directRoomId,
            rejectedOversizedCount = oversizedCount
        )
    }

    private fun extractRawUris(intent: Intent): List<Uri> {
        val collected = LinkedHashSet<Uri>()
        when (intent.action) {
            Intent.ACTION_SEND -> {
                val streamUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri
                }
                if (streamUri != null) collected.add(streamUri)
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val streamUris = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM)
                }
                streamUris?.filterNotNull()?.forEach { collected.add(it) }
            }
        }
        intent.clipData?.let { clip ->
            for (i in 0 until clip.itemCount) {
                clip.getItemAt(i)?.uri?.let { collected.add(it) }
            }
        }
        return collected.toList()
    }

    private data class StagedProbeResult(
        val item: SharedMediaItem? = null,
        val isOversized: Boolean = false
    )

    private fun probeAndStageUri(
        context: Context,
        rawUri: Uri,
        fallbackIntentMime: String?,
        importsDir: File
    ): StagedProbeResult {
        val resolver = context.contentResolver
        val resolvedMime = runCatching { resolver.getType(rawUri) }.getOrNull()
            ?.takeIf { it.isNotBlank() && it != "*/*" }
            ?: fallbackIntentMime?.takeIf { it.isNotBlank() && it != "*/*" }
            ?: "*/*"

        var displayName = ""
        var reportedSize = -1L

        if (rawUri.scheme == "content") {
            runCatching {
                resolver.query(
                    rawUri,
                    arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (nameIdx >= 0) {
                            displayName = cursor.getString(nameIdx).orEmpty()
                        }
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                            reportedSize = cursor.getLong(sizeIdx)
                        }
                    }
                }
            }
        } else if (rawUri.scheme == "file") {
            rawUri.path?.takeIf { it.isNotBlank() }?.let { filePath ->
                val f = File(filePath)
                if (f.exists()) {
                    displayName = f.name
                    reportedSize = f.length()
                }
            }
        }

        if (reportedSize > ChatMediaLimiter.MAX_FILE_SIZE_BYTES) {
            return StagedProbeResult(isOversized = true)
        }

        val mimeExt = MimeTypeMap.getSingleton().getExtensionFromMimeType(resolvedMime).orEmpty()
        val pathExt = extractExtension(displayName.ifBlank { rawUri.lastPathSegment })
        val resolvedExt = pathExt.ifBlank { mimeExt }.ifBlank {
            when {
                resolvedMime.startsWith("image/") -> "jpg"
                resolvedMime.startsWith("video/") -> "mp4"
                resolvedMime.startsWith("audio/") -> "mp3"
                else -> "bin"
            }
        }.lowercase(Locale.US)

        val safeName = sanitizeSharedFileName(
            rawName = displayName.ifBlank { rawUri.lastPathSegment },
            fallbackExt = resolvedExt
        )
        val itemKind = classifyShareMimeAndExtension(resolvedMime, safeName)

        // Stage content:// streams (or external file:// paths) into app-owned cacheDir/shared_imports
        val targetFile = File(importsDir, "${UUID.randomUUID().toString().take(8)}_$safeName")
        val copiedBytes = try {
            val input = if (rawUri.scheme == "file") {
                rawUri.path?.takeIf { it.isNotBlank() }
                    ?.let { File(it) }
                    ?.takeIf { it.exists() && it.canRead() }
                    ?.inputStream()
            } else {
                resolver.openInputStream(rawUri)
            }
            if (input == null) {
                return StagedProbeResult(
                    item = fallbackSharedMediaItem(rawUri, safeName, resolvedMime, reportedSize, resolvedExt, itemKind)
                )
            }
            var total = 0L
            input.use { stream ->
                FileOutputStream(targetFile).use { out ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = stream.read(buffer)
                        if (read <= 0) break
                        total += read
                        if (total > ChatMediaLimiter.MAX_FILE_SIZE_BYTES) {
                            runCatching { targetFile.delete() }
                            return StagedProbeResult(isOversized = true)
                        }
                        out.write(buffer, 0, read)
                    }
                    out.flush()
                }
            }
            total
        } catch (e: SecurityException) {
            Log.w(TAG, "Permission reading shared URI $rawUri: ${e.message}")
            runCatching { targetFile.delete() }
            return StagedProbeResult(
                item = fallbackSharedMediaItem(rawUri, safeName, resolvedMime, reportedSize, resolvedExt, itemKind)
            )
        } catch (e: Throwable) {
            Log.w(TAG, "Failed staging shared URI $rawUri: ${e.message}")
            runCatching { targetFile.delete() }
            return StagedProbeResult(
                item = fallbackSharedMediaItem(rawUri, safeName, resolvedMime, reportedSize, resolvedExt, itemKind)
            )
        }

        val finalSize = if (copiedBytes > 0L) copiedBytes else reportedSize
        val stagedUri = Uri.fromFile(targetFile)
        return StagedProbeResult(
            item = SharedMediaItem(
                uri = stagedUri,
                originalUri = rawUri,
                displayName = safeName,
                mimeType = resolvedMime,
                sizeBytes = finalSize,
                extension = resolvedExt,
                kind = itemKind
            )
        )
    }

    private fun fallbackSharedMediaItem(
        rawUri: Uri,
        safeName: String,
        mimeType: String,
        sizeBytes: Long,
        extension: String,
        kind: SharedItemKind
    ): SharedMediaItem {
        return SharedMediaItem(
            uri = rawUri,
            originalUri = rawUri,
            displayName = safeName,
            mimeType = mimeType,
            sizeBytes = sizeBytes,
            extension = extension,
            kind = kind
        )
    }
}
