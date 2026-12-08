package com.chroma.studio.model

import android.net.Uri
import java.util.UUID

enum class SharedItemKind {
    IMAGE,
    VIDEO,
    AUDIO,
    DOCUMENT
}

enum class SharedTargetAction {
    CHAT_MESSAGE,
    STORY_EDITOR,
    POST_CREATION,
    VIDEO_EDITOR,
    AUDIO_STUDIO
}

/**
 * Resolved & staged item imported from external apps via Android Share Sheet.
 */
data class SharedMediaItem(
    val uri: Uri,
    val originalUri: Uri = uri,
    val displayName: String = "",
    val mimeType: String = "*/*",
    val sizeBytes: Long = -1L,
    val extension: String = "",
    val kind: SharedItemKind = SharedItemKind.DOCUMENT
)

/**
 * Encapsulates staged data received from external apps via Android Share Sheet
 * (`ACTION_SEND` / `ACTION_SEND_MULTIPLE` / Direct Share shortcuts).
 */
data class SharedIncomingData(
    val uris: List<Uri> = emptyList(),
    val text: String? = null,
    val mimeType: String? = null,
    val subject: String? = null,
    val id: String = UUID.randomUUID().toString(),
    val items: List<SharedMediaItem> = emptyList(),
    val directShareRoomId: String? = null,
    val rejectedOversizedCount: Int = 0
) {
    val resolvedUris: List<Uri>
        get() = if (items.isNotEmpty()) items.map { it.uri } else uris

    val hasUris: Boolean get() = resolvedUris.isNotEmpty()
    val hasText: Boolean get() = !text.isNullOrBlank()
    val isSingleItem: Boolean get() = resolvedUris.size == 1

    val hasImages: Boolean
        get() = if (items.isNotEmpty()) {
            items.any { it.kind == SharedItemKind.IMAGE }
        } else {
            mimeType?.startsWith("image/") == true ||
                uris.any { uriHasExtension(it, IMAGE_EXTENSIONS) }
        }

    val hasVideos: Boolean
        get() = if (items.isNotEmpty()) {
            items.any { it.kind == SharedItemKind.VIDEO }
        } else {
            mimeType?.startsWith("video/") == true ||
                uris.any { uriHasExtension(it, VIDEO_EXTENSIONS) }
        }

    val hasAudio: Boolean
        get() = if (items.isNotEmpty()) {
            items.any { it.kind == SharedItemKind.AUDIO }
        } else {
            mimeType?.startsWith("audio/") == true ||
                uris.any { uriHasExtension(it, AUDIO_EXTENSIONS) }
        }

    val hasDocuments: Boolean
        get() = if (items.isNotEmpty()) {
            items.any { it.kind == SharedItemKind.DOCUMENT }
        } else {
            hasUris && !hasImages && !hasVideos && !hasAudio
        }

    val isImage: Boolean get() = hasImages
    val isVideo: Boolean get() = hasVideos
    val isAudio: Boolean get() = hasAudio
    val isMedia: Boolean get() = hasImages || hasVideos

    val displayHeadline: String
        get() {
            val count = resolvedUris.size
            return when {
                hasImages && hasVideos -> "$count Photos & Videos"
                hasAudio && count > 1 -> "$count Audio Tracks"
                hasAudio -> "Audio Track"
                hasVideos && count > 1 -> "$count Videos"
                hasVideos -> "Video Clip"
                hasImages && count > 1 -> "$count Photos"
                hasImages -> "Photo"
                hasUris && count > 1 -> "$count Files"
                hasUris -> items.firstOrNull()?.displayName?.takeIf { it.isNotBlank() } ?: "File Attachment"
                hasText -> "Shared Text & Link"
                else -> "Shared Content"
            }
        }

    val displayDetail: String
        get() {
            val count = resolvedUris.size
            return when {
                hasUris && hasText -> "${text?.trim()?.take(40)}... ($count attached)"
                hasText -> text?.trim()?.take(60) ?: ""
                count > 1 -> "Choose where to send or edit these $count items in Oscellion"
                hasAudio -> "Send in chat or open in Audio Studio & Trimmer"
                hasVideos -> "Send in chat, publish Flash Reel, or edit video"
                hasImages -> "Send in chat, add to Story, publish post, or edit"
                hasDocuments -> "Send file attachment directly to any friend or group chat"
                else -> "Choose an action in Oscellion"
            }
        }

    companion object {
        private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "heif", "bmp", "svg")
        private val VIDEO_EXTENSIONS = setOf("mp4", "mov", "mkv", "webm", "3gp", "avi", "m4v")
        private val AUDIO_EXTENSIONS = setOf("mp3", "wav", "m4a", "aac", "ogg", "flac", "opus")

        private fun uriHasExtension(uri: Uri, exts: Set<String>): Boolean {
            val raw = uri.lastPathSegment ?: uri.toString()
            val ext = raw.substringAfterLast('.', "").substringBefore('?').lowercase()
            return ext.isNotBlank() && ext in exts
        }
    }
}
