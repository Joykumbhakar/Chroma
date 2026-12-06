package com.chroma.studio.ui.screens

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.chroma.studio.data.PendingVideoTemplateHandoff
import com.chroma.studio.model.TemplateMediaType
import com.chroma.studio.model.VideoTemplateAudioSpec
import com.chroma.studio.model.VideoTemplateCanvasSpec
import com.chroma.studio.model.VideoTemplateDocument
import com.chroma.studio.model.VideoTemplateKeyframeSpec
import com.chroma.studio.model.VideoTemplateSlotSpec
import com.chroma.studio.model.VideoTemplateTextSpec
import com.chroma.studio.ui.components.TransitionEasing
import java.util.UUID

internal data class EditableTemplateSlotDraft(
    val slotIndex: Int,
    val label: String,
    val mediaType: TemplateMediaType,
    val requiredDurationSec: Float,
    val requiredSourceDurationSec: Float
)

internal fun buildEditableSlotDrafts(
    context: Context,
    clips: List<FcpClip>
): List<EditableTemplateSlotDraft> = clips.mapIndexed { idx, clip ->
    val isPhoto = runCatching { isClipPhoto(context, clip) }.getOrDefault(false)
    val defaultType = if (isPhoto) TemplateMediaType.PHOTO else TemplateMediaType.VIDEO
    EditableTemplateSlotDraft(
        slotIndex = idx,
        label = "Clip ${idx + 1}",
        mediaType = defaultType,
        requiredDurationSec = clip.trimmedDurationSec,
        requiredSourceDurationSec = clip.sourceTrimmedDurationSec
    )
}

internal fun buildTemplateDocumentFromFcp(
    title: String,
    description: String,
    tags: List<String>,
    clips: List<FcpClip>,
    slotDrafts: List<EditableTemplateSlotDraft>,
    textLayers: List<FcpTextLayer>,
    customAudio: FcpCustomAudio?,
    aspectRatio: FcpAspectRatio,
    canvasBackground: FcpCanvasBackground,
    dialogueGainDb: Float,
    voiceIsolation: Boolean,
    aiMaskEnabled: Boolean,
    bokehAperture: Float
): VideoTemplateDocument {
    val slotSpecs = clips.mapIndexed { idx, clip ->
        val draft = slotDrafts.getOrNull(idx)
        VideoTemplateSlotSpec(
            slotIndex = idx,
            label = draft?.label?.trim()?.ifBlank { "Clip ${idx + 1}" } ?: "Clip ${idx + 1}",
            mediaType = draft?.mediaType ?: TemplateMediaType.ANY,
            requiredDurationSec = clip.trimmedDurationSec,
            speed = clip.speed,
            brightness = clip.brightness,
            exposure = clip.exposure,
            highlights = clip.highlights,
            shadows = clip.shadows,
            contrast = clip.contrast,
            saturation = clip.saturation,
            temperature = clip.temperature,
            tint = clip.tint,
            vignette = clip.vignette,
            sharpen = clip.sharpen,
            lutName = clip.lut.name,
            effectName = clip.effect.name,
            effectIntensity = clip.effectIntensity,
            animationName = clip.animationEffect.name,
            animationIntensity = clip.animationIntensity,
            roleColorArgb = clip.roleColor.toArgb().toLong() and 0xFFFFFFFFL,
            scale = clip.scale,
            panX = clip.panX,
            panY = clip.panY,
            isMirrored = clip.isMirrored,
            rotationAngle = clip.rotationAngle,
            transitionToNextName = clip.transitionToNext.name,
            transitionDurationSec = clip.transitionDurationSec,
            transitionEasingName = clip.transitionEasing.name,
            keyframes = clip.keyframes.map { kf ->
                VideoTemplateKeyframeSpec(
                    timeOffsetSec = kf.timeOffsetSec,
                    scale = kf.scale,
                    panX = kf.panX,
                    panY = kf.panY,
                    rotationAngle = kf.rotationAngle,
                    easingName = kf.easing.name
                )
            }
        )
    }

    val textSpecs = textLayers.filter { it.isVisible }.map { layer ->
        VideoTemplateTextSpec(
            name = layer.name,
            presetName = layer.presetType.name,
            primaryText = layer.primaryText,
            scriptText = layer.scriptText,
            subtitleText = layer.subtitleText,
            badgeText = layer.badgeText,
            primaryFontAsset = layer.primaryFontAsset,
            scriptFontAsset = layer.scriptFontAsset,
            fontSizeSp = layer.fontSizeSp,
            textColorArgb = layer.textColor.toArgb().toLong() and 0xFFFFFFFFL,
            secondaryTextColorArgb = layer.secondaryTextColor.toArgb().toLong() and 0xFFFFFFFFL,
            isGradientText = layer.isGradientText,
            accentColorArgb = layer.accentColor.toArgb().toLong() and 0xFFFFFFFFL,
            offsetX = layer.offsetX,
            offsetY = layer.offsetY,
            opacity = layer.opacity,
            rotationDeg = layer.rotationDeg,
            letterSpacingSp = layer.letterSpacingSp,
            hasDropShadow = layer.hasDropShadow,
            hasBackgroundPill = layer.hasBackgroundPill,
            strokeWidthDp = layer.strokeWidthDp,
            strokeColorArgb = layer.strokeColor.toArgb().toLong() and 0xFFFFFFFFL,
            backgroundPillColorArgb = layer.backgroundPillColor.toArgb().toLong() and 0xFFFFFFFFL,
            textAlignMode = layer.textAlignMode,
            blendMode = layer.blendMode,
            inAnimationName = layer.inAnimation.name,
            outAnimationName = layer.outAnimation.name,
            comboAnimationName = layer.comboAnimation.name,
            animationDurationSec = layer.animationDurationSec,
            timelineStartSec = layer.timelineStartSec,
            timelineEndSec = layer.timelineEndSec
        )
    }

    val audioSpec = customAudio?.let { audio ->
        VideoTemplateAudioSpec(
            name = audio.name,
            durationSec = audio.durationSec,
            volume = audio.volume,
            muteOriginalVideo = audio.muteOriginalVideo,
            loopAudio = audio.loopAudio,
            trimStartSec = audio.trimStartSec,
            trimEndSec = audio.trimEndSec,
            fadeInSec = audio.fadeInSec,
            fadeOutSec = audio.fadeOutSec,
            autoDucking = audio.autoDucking,
            duckingAmountDb = audio.duckingAmountDb,
            musicTrackId = audio.musicTrackId,
            musicTitle = audio.musicTitle,
            musicArtist = audio.musicArtist,
            musicAlbum = audio.musicAlbum,
            musicCoverUrl = audio.musicCoverUrl,
            musicAudioUrl = audio.musicAudioUrl,
            musicStartSec = audio.musicStartSec,
            musicDurationSec = audio.musicDurationSec,
            musicShowLyrics = audio.musicShowLyrics,
            localAudioUriString = if (audio.musicAudioUrl.isNullOrBlank() && audio.uri != Uri.EMPTY) {
                audio.uri.toString()
            } else null
        )
    }

    val canvasSpec = VideoTemplateCanvasSpec(
        typeName = canvasBackground.type.name,
        blurRadius = canvasBackground.blurRadius,
        solidColorArgb = canvasBackground.solidColor.toArgb().toLong() and 0xFFFFFFFFL,
        studioBackdropId = canvasBackground.studioBackdropId,
        backdropDim = canvasBackground.backdropDim
    )

    return VideoTemplateDocument(
        id = UUID.randomUUID().toString(),
        title = title.trim().ifBlank { "Untitled Template" },
        description = description.trim(),
        aspectRatioName = aspectRatio.name,
        canvas = canvasSpec,
        dialogueGainDb = dialogueGainDb,
        voiceIsolation = voiceIsolation,
        aiMaskEnabled = aiMaskEnabled,
        bokehAperture = bokehAperture,
        slots = slotSpecs,
        textLayers = textSpecs,
        audio = audioSpec,
        tags = tags.map { it.trim().lowercase() }.filter { it.isNotBlank() }.distinct()
    )
}

internal fun buildReplacementClipForSlot(
    slot: VideoTemplateSlotSpec,
    selection: com.chroma.studio.model.VideoTemplateSlotSelection,
    existingClipId: String = UUID.randomUUID().toString()
): FcpClip {
    val parsedUri = Uri.parse(selection.uriString)
    val rawDur = if (selection.isVideo) {
        (selection.sourceDurationSec ?: slot.requiredSourceDurationSec).coerceAtLeast(slot.requiredSourceDurationSec)
    } else {
        slot.requiredDurationSec.coerceAtLeast(0.5f)
    }
    val tStart = selection.trimStartSec.coerceIn(0f, (rawDur - 0.25f).coerceAtLeast(0f))
    val tEnd = selection.trimEndSec.coerceIn((tStart + 0.25f).coerceAtMost(rawDur), rawDur)
    return FcpClip(
        id = existingClipId,
        uri = parsedUri,
        name = selection.displayName.ifBlank { slot.label },
        durationSec = rawDur,
        trimStartSec = tStart,
        trimEndSec = tEnd,
        speed = slot.speed.coerceIn(0.1f, 8f),
        brightness = slot.brightness,
        exposure = slot.exposure,
        highlights = slot.highlights,
        shadows = slot.shadows,
        contrast = slot.contrast,
        saturation = slot.saturation,
        temperature = slot.temperature,
        tint = slot.tint,
        lut = enumValueOrDefault(slot.lutName, FcpLutPreset.NONE),
        effect = enumValueOrDefault(slot.effectName, FcpVisualEffect.NONE),
        effectIntensity = slot.effectIntensity,
        animationEffect = enumValueOrDefault(slot.animationName, FcpClipAnimation.NONE),
        animationIntensity = slot.animationIntensity,
        roleColor = Color(slot.roleColorArgb.toInt()),
        scale = slot.scale,
        panX = slot.panX,
        panY = slot.panY,
        isMirrored = slot.isMirrored,
        rotationAngle = slot.rotationAngle,
        isDurationLoaded = true,
        transitionToNext = enumValueOrDefault(slot.transitionToNextName, FcpTransitionType.NONE),
        transitionDurationSec = slot.transitionDurationSec,
        transitionEasing = enumValueOrDefault(slot.transitionEasingName, TransitionEasing.APPLE_SMOOTH),
        vignette = slot.vignette,
        sharpen = slot.sharpen,
        keyframes = slot.keyframes.map { kf ->
            FcpKeyframe(
                timeOffsetSec = kf.timeOffsetSec,
                scale = kf.scale,
                panX = kf.panX,
                panY = kf.panY,
                rotationAngle = kf.rotationAngle,
                easing = enumValueOrDefault(kf.easingName, KeyframeEasing.EASE_IN_OUT)
            )
        }
    )
}

internal fun buildFcpClipsFromTemplate(handoff: PendingVideoTemplateHandoff): List<FcpClip> {
    val selBySlot = handoff.selections.associateBy { it.slotIndex }
    return handoff.document.slots.mapNotNull { slot ->
        val sel = selBySlot[slot.slotIndex] ?: return@mapNotNull null
        buildReplacementClipForSlot(slot, sel)
    }
}

internal fun buildFcpTextLayersFromTemplate(doc: VideoTemplateDocument): List<FcpTextLayer> =
    doc.textLayers.map { spec ->
        FcpTextLayer(
            id = UUID.randomUUID().toString(),
            name = spec.name,
            presetType = enumValueOrDefault(spec.presetName, FcpTitlePresetType.SCRIPT_HEADLINE),
            primaryText = spec.primaryText,
            scriptText = spec.scriptText,
            subtitleText = spec.subtitleText,
            badgeText = spec.badgeText,
            primaryFontAsset = spec.primaryFontAsset,
            scriptFontAsset = spec.scriptFontAsset,
            fontSizeSp = spec.fontSizeSp,
            textColor = Color(spec.textColorArgb.toInt()),
            secondaryTextColor = Color(spec.secondaryTextColorArgb.toInt()),
            isGradientText = spec.isGradientText,
            accentColor = Color(spec.accentColorArgb.toInt()),
            isVisible = true,
            offsetX = spec.offsetX,
            offsetY = spec.offsetY,
            opacity = spec.opacity,
            rotationDeg = spec.rotationDeg,
            letterSpacingSp = spec.letterSpacingSp,
            hasDropShadow = spec.hasDropShadow,
            hasBackgroundPill = spec.hasBackgroundPill,
            strokeWidthDp = spec.strokeWidthDp,
            strokeColor = Color(spec.strokeColorArgb.toInt()),
            backgroundPillColor = Color(spec.backgroundPillColorArgb.toInt()),
            textAlignMode = spec.textAlignMode,
            blendMode = spec.blendMode,
            inAnimation = enumValueOrDefault(spec.inAnimationName, TextInAnimation.FADE_IN),
            outAnimation = enumValueOrDefault(spec.outAnimationName, TextOutAnimation.NONE),
            comboAnimation = enumValueOrDefault(spec.comboAnimationName, TextComboAnimation.NONE),
            animationDurationSec = spec.animationDurationSec,
            timelineStartSec = spec.timelineStartSec,
            timelineEndSec = spec.timelineEndSec
        )
    }

internal fun buildFcpCustomAudioFromTemplate(doc: VideoTemplateDocument): FcpCustomAudio? {
    val audio = doc.audio ?: return null
    val streamUrl = audio.musicAudioUrl?.takeIf { it.isNotBlank() } ?: return null
    return FcpCustomAudio(
        uri = Uri.parse(streamUrl),
        name = audio.name,
        durationSec = audio.durationSec,
        volume = audio.volume,
        isExtractedFromVideo = false,
        muteOriginalVideo = audio.muteOriginalVideo,
        loopAudio = audio.loopAudio,
        trimStartSec = audio.trimStartSec,
        trimEndSec = audio.trimEndSec,
        fadeInSec = audio.fadeInSec,
        fadeOutSec = audio.fadeOutSec,
        autoDucking = audio.autoDucking,
        duckingAmountDb = audio.duckingAmountDb,
        musicTrackId = audio.musicTrackId,
        musicTitle = audio.musicTitle,
        musicArtist = audio.musicArtist,
        musicAlbum = audio.musicAlbum,
        musicCoverUrl = audio.musicCoverUrl,
        musicAudioUrl = streamUrl,
        musicStartSec = audio.musicStartSec,
        musicDurationSec = audio.musicDurationSec,
        musicShowLyrics = audio.musicShowLyrics,
        mixedInExport = false
    )
}

internal fun buildFcpCanvasBackgroundFromTemplate(doc: VideoTemplateDocument): FcpCanvasBackground =
    FcpCanvasBackground(
        type = enumValueOrDefault(doc.canvas.typeName, FcpCanvasBgType.BLUR),
        blurRadius = doc.canvas.blurRadius,
        solidColor = Color(doc.canvas.solidColorArgb.toInt()),
        studioBackdropId = doc.canvas.studioBackdropId,
        backdropDim = doc.canvas.backdropDim
    )

internal fun probeMediaDurationForTemplateSec(context: Context, uri: Uri): Float? {
    val retriever = MediaMetadataRetriever()
    return try {
        try {
            retriever.setDataSource(context, uri)
        } catch (_: Throwable) {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                retriever.setDataSource(pfd.fileDescriptor)
            } ?: return null
        }
        val ms = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
        ms?.takeIf { it > 0L }?.let { it / 1000f }
    } catch (_: Throwable) {
        null
    } finally {
        runCatching { retriever.release() }
    }
}

internal inline fun <reified T : Enum<T>> enumValueOrDefault(raw: String?, fallback: T): T =
    enumValues<T>().firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: fallback
