package com.chroma.studio.model

import androidx.compose.runtime.Immutable
import java.util.UUID

enum class TemplateMediaType(val wireValue: String, val label: String) {
    ANY("ANY", "Video or Photo"),
    VIDEO("VIDEO", "Video"),
    PHOTO("PHOTO", "Photo");

    companion object {
        fun fromWire(value: String?): TemplateMediaType =
            entries.firstOrNull { it.wireValue.equals(value?.trim(), ignoreCase = true) } ?: ANY
    }
}

@Immutable
data class VideoTemplateKeyframeSpec(
    val timeOffsetSec: Float = 0f,
    val scale: Float = 1f,
    val panX: Float = 0f,
    val panY: Float = 0f,
    val rotationAngle: Float = 0f,
    val easingName: String = "EASE_IN_OUT"
)

@Immutable
data class VideoTemplateSlotSpec(
    val slotIndex: Int = 0,
    val label: String = "Clip 1",
    val mediaType: TemplateMediaType = TemplateMediaType.ANY,
    /** Timeline output length of this slot in seconds (after speed). */
    val requiredDurationSec: Float = 3f,
    val speed: Float = 1f,
    val durationLocked: Boolean = true,
    val brightness: Float = 0f,
    val exposure: Float = 0f,
    val highlights: Float = 0f,
    val shadows: Float = 0f,
    val contrast: Float = 100f,
    val saturation: Float = 100f,
    val temperature: Float = 0f,
    val tint: Float = 0f,
    val vignette: Float = 0f,
    val sharpen: Float = 0f,
    val lutName: String = "NONE",
    val effectName: String = "NONE",
    val effectIntensity: Float = 0.8f,
    val animationName: String = "NONE",
    val animationIntensity: Float = 0.8f,
    val roleColorArgb: Long = 0xFF0A84FF,
    val scale: Float = 1f,
    val panX: Float = 0f,
    val panY: Float = 0f,
    val isMirrored: Boolean = false,
    val rotationAngle: Float = 0f,
    val transitionToNextName: String = "NONE",
    val transitionDurationSec: Float = 0.8f,
    val transitionEasingName: String = "APPLE_SMOOTH",
    val keyframes: List<VideoTemplateKeyframeSpec> = emptyList()
) {
    /**
     * Exact source-video duration required so playback at [speed] produces [requiredDurationSec].
     * Any selected video shorter than this value cannot fill the slot cleanly.
     */
    val requiredSourceDurationSec: Float
        get() = (requiredDurationSec * speed.coerceAtLeast(0.1f)).coerceAtLeast(0.25f)
}

@Immutable
data class VideoTemplateTextSpec(
    val name: String = "Title Layer",
    val presetName: String = "SCRIPT_HEADLINE",
    val primaryText: String = "",
    val scriptText: String = "",
    val subtitleText: String = "",
    val badgeText: String = "",
    val primaryFontAsset: String = "Outfit-Bold.ttf",
    val scriptFontAsset: String = "Thesignature.ttf",
    val fontSizeSp: Float = 28f,
    val textColorArgb: Long = 0xFFFFFFFF,
    val secondaryTextColorArgb: Long = 0xFF60A5FA,
    val isGradientText: Boolean = false,
    val accentColorArgb: Long = 0xFFFFB800,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val opacity: Float = 1f,
    val rotationDeg: Float = 0f,
    val letterSpacingSp: Float = 1f,
    val hasDropShadow: Boolean = true,
    val hasBackgroundPill: Boolean = false,
    val strokeWidthDp: Float = 0f,
    val strokeColorArgb: Long = 0xFF000000,
    val backgroundPillColorArgb: Long = 0xA6000000,
    val textAlignMode: String = "Center",
    val blendMode: String = "Normal",
    val inAnimationName: String = "FADE_IN",
    val outAnimationName: String = "NONE",
    val comboAnimationName: String = "NONE",
    val animationDurationSec: Float = 0.6f,
    val timelineStartSec: Float = 0f,
    val timelineEndSec: Float = 0f
)

@Immutable
data class VideoTemplateAudioSpec(
    val name: String = "Soundtrack",
    val durationSec: Float = 15f,
    val volume: Float = 1f,
    val muteOriginalVideo: Boolean = true,
    val loopAudio: Boolean = true,
    val trimStartSec: Float = 0f,
    val trimEndSec: Float = 15f,
    val fadeInSec: Float = 0f,
    val fadeOutSec: Float = 0f,
    val autoDucking: Boolean = false,
    val duckingAmountDb: Float = -12f,
    val musicTrackId: String? = null,
    val musicTitle: String? = null,
    val musicArtist: String? = null,
    val musicAlbum: String? = null,
    val musicCoverUrl: String? = null,
    val musicAudioUrl: String? = null,
    val musicStartSec: Int = 0,
    val musicDurationSec: Int = 15,
    val musicShowLyrics: Boolean = false,
    val localAudioUriString: String? = null
)

@Immutable
data class VideoTemplateCanvasSpec(
    val typeName: String = "BLUR",
    val blurRadius: Float = 35f,
    val solidColorArgb: Long = 0xFF000000,
    val studioBackdropId: String = "obsidian",
    val backdropDim: Float = 0f
)

@Immutable
data class VideoTemplateDocument(
    val schemaVersion: Int = 1,
    val id: String = UUID.randomUUID().toString(),
    val title: String = "Untitled Template",
    val description: String = "",
    val aspectRatioName: String = "VERTICAL_9_16",
    val canvas: VideoTemplateCanvasSpec = VideoTemplateCanvasSpec(),
    val dialogueGainDb: Float = 0f,
    val voiceIsolation: Boolean = false,
    val aiMaskEnabled: Boolean = false,
    val bokehAperture: Float = 2.8f,
    val slots: List<VideoTemplateSlotSpec> = emptyList(),
    val textLayers: List<VideoTemplateTextSpec> = emptyList(),
    val audio: VideoTemplateAudioSpec? = null,
    val tags: List<String> = emptyList()
) {
    val totalDurationSec: Float
        get() = slots.sumOf { it.requiredDurationSec.toDouble() }.toFloat().coerceAtLeast(0f)
}

@com.google.firebase.firestore.IgnoreExtraProperties
@Immutable
data class VideoTemplateRecord(
    val id: String = "",
    val creatorId: String = "",
    val authorUsername: String = "",
    val authorDisplayName: String = "",
    val authorAvatarUrl: String = "",
    val authorVerified: Boolean = false,
    val authorVerifiedTone: String? = null,
    val title: String = "",
    val description: String = "",
    val category: String = "Trending",
    val tags: List<String> = emptyList(),
    val aspectRatio: String = "9:16",
    val slotCount: Int = 0,
    val totalDurationSec: Float = 0f,
    val previewImageUrl: String = "",
    val previewVideoUrl: String = "",
    val previewAudioTitle: String? = null,
    /** GZIP + Base64 compressed JSON template payload (`gz:...`) generated via DataCompressionUtils. */
    val compressedTemplateJson: String = "",
    val rawSizeBytes: Int = 0,
    val compressedSizeBytes: Int = 0,
    val useCount: Int = 0,
    val likesCount: Int = 0,
    val likedBy: List<String> = emptyList(),
    val savedBy: List<String> = emptyList(),
    val timestamp: Long = System.currentTimeMillis(),
    @get:com.google.firebase.firestore.Exclude
    val isBuiltIn: Boolean = false
)

@Immutable
data class VideoTemplateSlotSelection(
    val slotIndex: Int,
    val uriString: String,
    val displayName: String,
    val isVideo: Boolean,
    /** For videos, actual probed duration in seconds; null for photos. */
    val sourceDurationSec: Float?,
    val trimStartSec: Float = 0f,
    val trimEndSec: Float = 3f
)

@Immutable
data class VideoTemplateSlotValidationResult(
    val isValid: Boolean,
    val errorMessage: String? = null,
    val trimStartSec: Float = 0f,
    val trimEndSec: Float = 0f
)

@Immutable
data class TemplateAttributionRef(
    val templateId: String = "",
    val templateTitle: String = "",
    val creatorId: String = "",
    val creatorUsername: String = ""
)
