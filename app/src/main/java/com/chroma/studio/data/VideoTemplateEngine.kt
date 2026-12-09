package com.chroma.studio.data

import com.chroma.studio.model.TemplateAttributionRef
import com.chroma.studio.model.TemplateMediaType
import com.chroma.studio.model.VideoTemplateAudioSpec
import com.chroma.studio.model.VideoTemplateCanvasSpec
import com.chroma.studio.model.VideoTemplateDocument
import com.chroma.studio.model.VideoTemplateKeyframeSpec
import com.chroma.studio.model.VideoTemplateRecord
import com.chroma.studio.model.VideoTemplateSlotSelection
import com.chroma.studio.model.VideoTemplateSlotSpec
import com.chroma.studio.model.VideoTemplateSlotValidationResult
import com.chroma.studio.model.VideoTemplateTextSpec
import com.chroma.studio.utils.DataCompressionUtils
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs

data class CompressedTemplatePayload(
    val rawJson: String,
    val compressedText: String,
    val rawSizeBytes: Int,
    val compressedSizeBytes: Int
)

data class PendingVideoTemplateHandoff(
    val templateRecord: VideoTemplateRecord,
    val document: VideoTemplateDocument,
    val selections: List<VideoTemplateSlotSelection>,
    val isTemplateRestricted: Boolean = true
)

object VideoTemplateHandoffStore {
    private val pendingRef = AtomicReference<PendingVideoTemplateHandoff?>(null)

    fun set(handoff: PendingVideoTemplateHandoff) {
        pendingRef.set(handoff)
    }

    fun consume(): PendingVideoTemplateHandoff? = pendingRef.getAndSet(null)

    fun peek(): PendingVideoTemplateHandoff? = pendingRef.get()

    fun clear() {
        pendingRef.set(null)
    }
}

/**
 * Carries the full edited timeline recipe from FinalCutProVideoEditor into PostCreationFlowScreen
 * so creators can share their edited Flash video as a multi-slot reusable template right during publishing.
 */
object PendingEditedTemplateRecipeStore {
    private val pendingDocRef = AtomicReference<VideoTemplateDocument?>(null)

    fun set(document: VideoTemplateDocument) {
        pendingDocRef.set(document)
    }

    fun peek(): VideoTemplateDocument? = pendingDocRef.get()

    fun consume(): VideoTemplateDocument? = pendingDocRef.getAndSet(null)

    fun clear() {
        pendingDocRef.set(null)
    }
}

/**
 * Carries attribution for a Flash video exported from a restricted Community/Built-In template
 * so `PostCreationFlowScreen` attaches `templateId` / `templateTitle` and prevents re-packaging
 * another creator's locked recipe.
 */
object PendingUsedTemplateAttributionStore {
    private val pendingRef = AtomicReference<TemplateAttributionRef?>(null)

    fun set(attribution: TemplateAttributionRef) {
        pendingRef.set(attribution)
    }

    fun peek(): TemplateAttributionRef? = pendingRef.get()

    fun consume(): TemplateAttributionRef? = pendingRef.getAndSet(null)

    fun clear() {
        pendingRef.set(null)
    }
}

/**
 * Retains the active restricted template session inside FinalCutProVideoEditor so per-slot
 * reset ("Reset" restores creator color grade instead of flat zero) and slot media replacement
 * remain available throughout editing.
 */
object ActiveRestrictedTemplateSessionStore {
    private val activeRef = AtomicReference<PendingVideoTemplateHandoff?>(null)

    fun set(handoff: PendingVideoTemplateHandoff) {
        activeRef.set(handoff)
    }

    fun peek(): PendingVideoTemplateHandoff? = activeRef.get()

    fun clear() {
        activeRef.set(null)
    }
}

/**
 * Pure Kotlin template serialization, GZIP+Base64 JSON compression, and strict slot validation engine.
 * Designed for lossless Video Editor hydration and safe execution on both Android and JVM unit tests.
 */
object VideoTemplateEngine {

    private val compactGson = Gson()

    fun serializeToJson(doc: VideoTemplateDocument): String {
        val root = JsonObject().apply {
            addProperty("schemaVersion", doc.schemaVersion)
            addProperty("id", doc.id)
            addProperty("title", doc.title)
            addProperty("description", doc.description)
            addProperty("aspectRatioName", doc.aspectRatioName)
            addProperty("dialogueGainDb", doc.dialogueGainDb)
            addProperty("voiceIsolation", doc.voiceIsolation)
            addProperty("aiMaskEnabled", doc.aiMaskEnabled)
            addProperty("bokehAperture", doc.bokehAperture)

            add("canvas", JsonObject().apply {
                addProperty("typeName", doc.canvas.typeName)
                addProperty("blurRadius", doc.canvas.blurRadius)
                addProperty("solidColorArgb", doc.canvas.solidColorArgb)
                addProperty("studioBackdropId", doc.canvas.studioBackdropId)
                addProperty("backdropDim", doc.canvas.backdropDim)
            })

            add("tags", JsonArray().apply {
                doc.tags.forEach { add(it) }
            })

            add("slots", JsonArray().apply {
                doc.slots.forEach { slot ->
                    add(JsonObject().apply {
                        addProperty("slotIndex", slot.slotIndex)
                        addProperty("label", slot.label)
                        addProperty("mediaType", slot.mediaType.wireValue)
                        addProperty("requiredDurationSec", slot.requiredDurationSec)
                        addProperty("speed", slot.speed)
                        addProperty("durationLocked", slot.durationLocked)
                        addProperty("brightness", slot.brightness)
                        addProperty("exposure", slot.exposure)
                        addProperty("highlights", slot.highlights)
                        addProperty("shadows", slot.shadows)
                        addProperty("contrast", slot.contrast)
                        addProperty("saturation", slot.saturation)
                        addProperty("temperature", slot.temperature)
                        addProperty("tint", slot.tint)
                        addProperty("vignette", slot.vignette)
                        addProperty("sharpen", slot.sharpen)
                        addProperty("lutName", slot.lutName)
                        addProperty("effectName", slot.effectName)
                        addProperty("effectIntensity", slot.effectIntensity)
                        addProperty("animationName", slot.animationName)
                        addProperty("animationIntensity", slot.animationIntensity)
                        addProperty("roleColorArgb", slot.roleColorArgb)
                        addProperty("scale", slot.scale)
                        addProperty("panX", slot.panX)
                        addProperty("panY", slot.panY)
                        addProperty("isMirrored", slot.isMirrored)
                        addProperty("rotationAngle", slot.rotationAngle)
                        addProperty("transitionToNextName", slot.transitionToNextName)
                        addProperty("transitionDurationSec", slot.transitionDurationSec)
                        addProperty("transitionEasingName", slot.transitionEasingName)
                        add("keyframes", JsonArray().apply {
                            slot.keyframes.forEach { kf ->
                                add(JsonObject().apply {
                                    addProperty("timeOffsetSec", kf.timeOffsetSec)
                                    addProperty("scale", kf.scale)
                                    addProperty("panX", kf.panX)
                                    addProperty("panY", kf.panY)
                                    addProperty("rotationAngle", kf.rotationAngle)
                                    addProperty("easingName", kf.easingName)
                                })
                            }
                        })
                    })
                }
            })

            add("textLayers", JsonArray().apply {
                doc.textLayers.forEach { layer ->
                    add(JsonObject().apply {
                        addProperty("name", layer.name)
                        addProperty("presetName", layer.presetName)
                        addProperty("primaryText", layer.primaryText)
                        addProperty("scriptText", layer.scriptText)
                        addProperty("subtitleText", layer.subtitleText)
                        addProperty("badgeText", layer.badgeText)
                        addProperty("primaryFontAsset", layer.primaryFontAsset)
                        addProperty("scriptFontAsset", layer.scriptFontAsset)
                        addProperty("fontSizeSp", layer.fontSizeSp)
                        addProperty("textColorArgb", layer.textColorArgb)
                        addProperty("secondaryTextColorArgb", layer.secondaryTextColorArgb)
                        addProperty("isGradientText", layer.isGradientText)
                        addProperty("accentColorArgb", layer.accentColorArgb)
                        addProperty("offsetX", layer.offsetX)
                        addProperty("offsetY", layer.offsetY)
                        addProperty("opacity", layer.opacity)
                        addProperty("rotationDeg", layer.rotationDeg)
                        addProperty("letterSpacingSp", layer.letterSpacingSp)
                        addProperty("hasDropShadow", layer.hasDropShadow)
                        addProperty("hasBackgroundPill", layer.hasBackgroundPill)
                        addProperty("strokeWidthDp", layer.strokeWidthDp)
                        addProperty("strokeColorArgb", layer.strokeColorArgb)
                        addProperty("backgroundPillColorArgb", layer.backgroundPillColorArgb)
                        addProperty("textAlignMode", layer.textAlignMode)
                        addProperty("blendMode", layer.blendMode)
                        addProperty("inAnimationName", layer.inAnimationName)
                        addProperty("outAnimationName", layer.outAnimationName)
                        addProperty("comboAnimationName", layer.comboAnimationName)
                        addProperty("animationDurationSec", layer.animationDurationSec)
                        addProperty("timelineStartSec", layer.timelineStartSec)
                        addProperty("timelineEndSec", layer.timelineEndSec)
                    })
                }
            })

            doc.audio?.let { a ->
                add("audio", JsonObject().apply {
                    addProperty("name", a.name)
                    addProperty("durationSec", a.durationSec)
                    addProperty("volume", a.volume)
                    addProperty("muteOriginalVideo", a.muteOriginalVideo)
                    addProperty("loopAudio", a.loopAudio)
                    addProperty("trimStartSec", a.trimStartSec)
                    addProperty("trimEndSec", a.trimEndSec)
                    addProperty("fadeInSec", a.fadeInSec)
                    addProperty("fadeOutSec", a.fadeOutSec)
                    addProperty("autoDucking", a.autoDucking)
                    addProperty("duckingAmountDb", a.duckingAmountDb)
                    a.musicTrackId?.let { addProperty("musicTrackId", it) }
                    a.musicTitle?.let { addProperty("musicTitle", it) }
                    a.musicArtist?.let { addProperty("musicArtist", it) }
                    a.musicAlbum?.let { addProperty("musicAlbum", it) }
                    a.musicCoverUrl?.let { addProperty("musicCoverUrl", it) }
                    a.musicAudioUrl?.let { addProperty("musicAudioUrl", it) }
                    addProperty("musicStartSec", a.musicStartSec)
                    addProperty("musicDurationSec", a.musicDurationSec)
                    addProperty("musicShowLyrics", a.musicShowLyrics)
                })
            }
        }
        return compactGson.toJson(root)
    }

    fun deserializeFromJson(rawJson: String?): VideoTemplateDocument? {
        if (rawJson.isNullOrBlank()) return null
        return try {
            val root = JsonParser.parseString(rawJson).asJsonObject
            val canvasObj = root.getAsJsonObject("canvas")
            val canvas = if (canvasObj != null) {
                VideoTemplateCanvasSpec(
                    typeName = canvasObj.str("typeName", "BLUR"),
                    blurRadius = canvasObj.flt("blurRadius", 35f),
                    solidColorArgb = canvasObj.lng("solidColorArgb", 0xFF000000),
                    studioBackdropId = canvasObj.str("studioBackdropId", "obsidian"),
                    backdropDim = canvasObj.flt("backdropDim", 0f)
                )
            } else {
                VideoTemplateCanvasSpec()
            }

            val tags = buildList {
                root.getAsJsonArray("tags")?.forEach { el ->
                    if (!el.isJsonNull) add(el.asString)
                }
            }

            val slots = buildList {
                root.getAsJsonArray("slots")?.forEachIndexed { idx, el ->
                    val o = el.asJsonObject
                    val kfs = buildList {
                        o.getAsJsonArray("keyframes")?.forEach { kEl ->
                            val ko = kEl.asJsonObject
                            add(
                                VideoTemplateKeyframeSpec(
                                    timeOffsetSec = ko.flt("timeOffsetSec", 0f),
                                    scale = ko.flt("scale", 1f),
                                    panX = ko.flt("panX", 0f),
                                    panY = ko.flt("panY", 0f),
                                    rotationAngle = ko.flt("rotationAngle", 0f),
                                    easingName = ko.str("easingName", "EASE_IN_OUT")
                                )
                            )
                        }
                    }
                    add(
                        VideoTemplateSlotSpec(
                            slotIndex = o.int("slotIndex", idx),
                            label = o.str("label", "Clip ${idx + 1}"),
                            mediaType = TemplateMediaType.fromWire(o.str("mediaType", "ANY")),
                            requiredDurationSec = o.flt("requiredDurationSec", 3f).coerceAtLeast(0.25f),
                            speed = o.flt("speed", 1f).coerceIn(0.1f, 8f),
                            durationLocked = o.bool("durationLocked", true),
                            brightness = o.flt("brightness", 0f),
                            exposure = o.flt("exposure", 0f),
                            highlights = o.flt("highlights", 0f),
                            shadows = o.flt("shadows", 0f),
                            contrast = o.flt("contrast", 100f),
                            saturation = o.flt("saturation", 100f),
                            temperature = o.flt("temperature", 0f),
                            tint = o.flt("tint", 0f),
                            vignette = o.flt("vignette", 0f),
                            sharpen = o.flt("sharpen", 0f),
                            lutName = o.str("lutName", "NONE"),
                            effectName = o.str("effectName", "NONE"),
                            effectIntensity = o.flt("effectIntensity", 0.8f),
                            animationName = o.str("animationName", "NONE"),
                            animationIntensity = o.flt("animationIntensity", 0.8f),
                            roleColorArgb = o.lng("roleColorArgb", 0xFF0A84FF),
                            scale = o.flt("scale", 1f),
                            panX = o.flt("panX", 0f),
                            panY = o.flt("panY", 0f),
                            isMirrored = o.bool("isMirrored", false),
                            rotationAngle = o.flt("rotationAngle", 0f),
                            transitionToNextName = o.str("transitionToNextName", "NONE"),
                            transitionDurationSec = o.flt("transitionDurationSec", 0.8f),
                            transitionEasingName = o.str("transitionEasingName", "APPLE_SMOOTH"),
                            keyframes = kfs
                        )
                    )
                }
            }

            val textLayers = buildList {
                root.getAsJsonArray("textLayers")?.forEach { el ->
                    val o = el.asJsonObject
                    add(
                        VideoTemplateTextSpec(
                            name = o.str("name", "Title Layer"),
                            presetName = o.str("presetName", "SCRIPT_HEADLINE"),
                            primaryText = o.str("primaryText", ""),
                            scriptText = o.str("scriptText", ""),
                            subtitleText = o.str("subtitleText", ""),
                            badgeText = o.str("badgeText", ""),
                            primaryFontAsset = o.str("primaryFontAsset", "Outfit-Bold.ttf"),
                            scriptFontAsset = o.str("scriptFontAsset", "Thesignature.ttf"),
                            fontSizeSp = o.flt("fontSizeSp", 28f),
                            textColorArgb = o.lng("textColorArgb", 0xFFFFFFFF),
                            secondaryTextColorArgb = o.lng("secondaryTextColorArgb", 0xFF60A5FA),
                            isGradientText = o.bool("isGradientText", false),
                            accentColorArgb = o.lng("accentColorArgb", 0xFFFFB800),
                            offsetX = o.flt("offsetX", 0f),
                            offsetY = o.flt("offsetY", 0f),
                            opacity = o.flt("opacity", 1f),
                            rotationDeg = o.flt("rotationDeg", 0f),
                            letterSpacingSp = o.flt("letterSpacingSp", 1f),
                            hasDropShadow = o.bool("hasDropShadow", true),
                            hasBackgroundPill = o.bool("hasBackgroundPill", false),
                            strokeWidthDp = o.flt("strokeWidthDp", 0f),
                            strokeColorArgb = o.lng("strokeColorArgb", 0xFF000000),
                            backgroundPillColorArgb = o.lng("backgroundPillColorArgb", 0xA6000000),
                            textAlignMode = o.str("textAlignMode", "Center"),
                            blendMode = o.str("blendMode", "Normal"),
                            inAnimationName = o.str("inAnimationName", "FADE_IN"),
                            outAnimationName = o.str("outAnimationName", "NONE"),
                            comboAnimationName = o.str("comboAnimationName", "NONE"),
                            animationDurationSec = o.flt("animationDurationSec", 0.6f),
                            timelineStartSec = o.flt("timelineStartSec", 0f),
                            timelineEndSec = o.flt("timelineEndSec", 0f)
                        )
                    )
                }
            }

            val audioObj = root.getAsJsonObject("audio")
            val audio = if (audioObj != null) {
                VideoTemplateAudioSpec(
                    name = audioObj.str("name", "Soundtrack"),
                    durationSec = audioObj.flt("durationSec", 15f),
                    volume = audioObj.flt("volume", 1f),
                    muteOriginalVideo = audioObj.bool("muteOriginalVideo", true),
                    loopAudio = audioObj.bool("loopAudio", true),
                    trimStartSec = audioObj.flt("trimStartSec", 0f),
                    trimEndSec = audioObj.flt("trimEndSec", 15f),
                    fadeInSec = audioObj.flt("fadeInSec", 0f),
                    fadeOutSec = audioObj.flt("fadeOutSec", 0f),
                    autoDucking = audioObj.bool("autoDucking", false),
                    duckingAmountDb = audioObj.flt("duckingAmountDb", -12f),
                    musicTrackId = audioObj.strOrNull("musicTrackId"),
                    musicTitle = audioObj.strOrNull("musicTitle"),
                    musicArtist = audioObj.strOrNull("musicArtist"),
                    musicAlbum = audioObj.strOrNull("musicAlbum"),
                    musicCoverUrl = audioObj.strOrNull("musicCoverUrl"),
                    musicAudioUrl = audioObj.strOrNull("musicAudioUrl"),
                    musicStartSec = audioObj.int("musicStartSec", 0),
                    musicDurationSec = audioObj.int("musicDurationSec", 15),
                    musicShowLyrics = audioObj.bool("musicShowLyrics", false)
                )
            } else {
                null
            }

            VideoTemplateDocument(
                schemaVersion = root.int("schemaVersion", 1),
                id = root.str("id", ""),
                title = root.str("title", "Untitled Template"),
                description = root.str("description", ""),
                aspectRatioName = root.str("aspectRatioName", "VERTICAL_9_16"),
                canvas = canvas,
                dialogueGainDb = root.flt("dialogueGainDb", 0f),
                voiceIsolation = root.bool("voiceIsolation", false),
                aiMaskEnabled = root.bool("aiMaskEnabled", false),
                bokehAperture = root.flt("bokehAperture", 2.8f),
                slots = slots,
                textLayers = textLayers,
                audio = audio,
                tags = tags
            )
        } catch (_: Exception) {
            null
        }
    }

    fun compressToStoragePayload(doc: VideoTemplateDocument): CompressedTemplatePayload {
        val raw = serializeToJson(doc)
        val compressed = DataCompressionUtils.compressText(raw)
        val rawBytes = raw.toByteArray(StandardCharsets.UTF_8).size
        val compBytes = compressed.toByteArray(StandardCharsets.UTF_8).size
        return CompressedTemplatePayload(
            rawJson = raw,
            compressedText = compressed,
            rawSizeBytes = rawBytes,
            compressedSizeBytes = compBytes
        )
    }

    fun decompressFromStoragePayload(payload: String?): VideoTemplateDocument? {
        if (payload.isNullOrBlank()) return null
        val json = DataCompressionUtils.decompressText(payload)
        return deserializeFromJson(json)
    }

    /**
     * Validates user-picked media against a template slot's type and required duration.
     * Enforces the CapCut rule: a video shorter than the slot's required source duration cannot
     * fill a longer required slot; longer videos are automatically trimmed to fit [0..requiredSrc].
     */
    fun validateSlotMedia(
        slot: VideoTemplateSlotSpec,
        isVideo: Boolean,
        sourceDurationSec: Float?,
        desiredTrimStartSec: Float = 0f
    ): VideoTemplateSlotValidationResult {
        if (slot.mediaType == TemplateMediaType.VIDEO && !isVideo) {
            return VideoTemplateSlotValidationResult(
                isValid = false,
                errorMessage = "${slot.label} requires a video clip (${formatSec(slot.requiredSourceDurationSec)}s+)."
            )
        }
        if (slot.mediaType == TemplateMediaType.PHOTO && isVideo) {
            return VideoTemplateSlotValidationResult(
                isValid = false,
                errorMessage = "${slot.label} requires a photo."
            )
        }

        val requiredSrc = slot.requiredSourceDurationSec
        if (!isVideo) {
            // Photos have elastic duration and always satisfy slot duration cleanly.
            return VideoTemplateSlotValidationResult(
                isValid = true,
                errorMessage = null,
                trimStartSec = 0f,
                trimEndSec = slot.requiredDurationSec
            )
        }

        val actualDur = sourceDurationSec ?: 0f
        if (actualDur <= 0f) {
            return VideoTemplateSlotValidationResult(
                isValid = false,
                errorMessage = "Could not read duration of selected video."
            )
        }

        // Enforce required duration strictly when durationLocked, or allow >= 0.45s flexible clips when unlocked
        if (slot.durationLocked && actualDur + 0.05f < requiredSrc) {
            return VideoTemplateSlotValidationResult(
                isValid = false,
                errorMessage = "Video too short (${formatSec(actualDur)}s). Needs at least ${formatSec(requiredSrc)}s for ${slot.label}."
            )
        }
        if (!slot.durationLocked && actualDur < 0.45f) {
            return VideoTemplateSlotValidationResult(
                isValid = false,
                errorMessage = "Video too short (${formatSec(actualDur)}s). Pick a clip at least 0.5s."
            )
        }

        val targetSrcDur = if (slot.durationLocked) requiredSrc else requiredSrc.coerceAtMost(actualDur)
        val maxStart = (actualDur - targetSrcDur).coerceAtLeast(0f)
        val clampedStart = desiredTrimStartSec.coerceIn(0f, maxStart)
        val clampedEnd = (clampedStart + targetSrcDur).coerceAtMost(actualDur)
        return VideoTemplateSlotValidationResult(
            isValid = true,
            errorMessage = null,
            trimStartSec = clampedStart,
            trimEndSec = clampedEnd
        )
    }

    fun formatSec(sec: Float): String =
        if (abs(sec - sec.toInt()) < 0.05f) "${sec.toInt()}" else String.format(Locale.US, "%.1f", sec)

    fun formatCompressionRatioLabel(rawBytes: Int, compressedBytes: Int): String {
        if (rawBytes <= 0) return "0 B"
        val savedPct = (((rawBytes - compressedBytes).coerceAtLeast(0) * 100f) / rawBytes).toInt()
        val rawKb = rawBytes / 1024f
        val compKb = compressedBytes / 1024f
        return String.format(Locale.US, "%.1f KB → %.1f KB (%d%% saved)", rawKb, compKb, savedPct)
    }

    fun aspectRatioNameFromLabel(label: String): String = when (label.trim()) {
        "1:1", "SQUARE_1_1" -> "SQUARE_1_1"
        "16:9", "WIDESCREEN_16_9" -> "WIDESCREEN_16_9"
        "21:9", "CINEMATIC_21_9" -> "CINEMATIC_21_9"
        else -> "VERTICAL_9_16"
    }

    /**
     * Builds a clean 1-slot [VideoTemplateDocument] fallback for Flash videos trimmed or edited
     * directly inside PostCreationFlowScreen when no multi-clip editor recipe is present.
     */
    fun buildFallbackFlashTemplateDocument(
        title: String,
        description: String = "",
        durationSec: Float = 15f,
        aspectRatioLabel: String = "9:16",
        tags: List<String> = emptyList(),
        music: AttachedMusicSelection? = null
    ): VideoTemplateDocument {
        val safeDur = durationSec.coerceIn(1f, 60f)
        val audioSpec = music?.let { m ->
            VideoTemplateAudioSpec(
                name = "${m.title} · ${m.artist}",
                durationSec = maxOf(safeDur, m.totalTrackSec.toFloat()),
                volume = 1f,
                muteOriginalVideo = true,
                loopAudio = true,
                trimStartSec = m.startSec.toFloat(),
                trimEndSec = (m.startSec + m.durationSec).toFloat(),
                musicTrackId = m.trackId,
                musicTitle = m.title,
                musicArtist = m.artist,
                musicAlbum = m.album,
                musicCoverUrl = m.coverUrl,
                musicAudioUrl = normalizeMusicStreamUrl(m.audioUrl),
                musicStartSec = m.startSec,
                musicDurationSec = m.durationSec,
                musicShowLyrics = m.showLyricsSticker
            )
        }
        return VideoTemplateDocument(
            title = title.trim().ifBlank { "Flash Video Template" },
            description = description.trim(),
            aspectRatioName = aspectRatioNameFromLabel(aspectRatioLabel),
            slots = listOf(
                VideoTemplateSlotSpec(
                    slotIndex = 0,
                    label = "Main Clip",
                    mediaType = TemplateMediaType.ANY,
                    requiredDurationSec = safeDur,
                    speed = 1f
                )
            ),
            audio = audioSpec,
            tags = tags.map { it.trim().removePrefix("#").lowercase() }.filter { it.isNotBlank() }.distinct()
        )
    }

    private fun JsonObject.str(key: String, fallback: String): String =
        get(key)?.takeIf { !it.isJsonNull }?.asString ?: fallback

    private fun JsonObject.strOrNull(key: String): String? =
        get(key)?.takeIf { !it.isJsonNull }?.asString?.takeIf { it.isNotBlank() }

    private fun JsonObject.int(key: String, fallback: Int): Int =
        get(key)?.takeIf { !it.isJsonNull }?.asInt ?: fallback

    private fun JsonObject.lng(key: String, fallback: Long): Long =
        get(key)?.takeIf { !it.isJsonNull }?.asLong ?: fallback

    private fun JsonObject.flt(key: String, fallback: Float): Float =
        get(key)?.takeIf { !it.isJsonNull }?.asFloat ?: fallback

    private fun JsonObject.bool(key: String, fallback: Boolean): Boolean =
        get(key)?.takeIf { !it.isJsonNull }?.asBoolean ?: fallback
}

object BuiltInVideoTemplates {

    val all: List<Pair<VideoTemplateRecord, VideoTemplateDocument>> by lazy {
        listOf(
            buildRecord(
                id = "builtin_velocity_beat_sync",
                title = "Velocity Beat Sync",
                description = "High-energy 3-clip rhythm cut with speed ramps, crash zoom punch, and Teal & Orange grade.",
                category = "Trending",
                aspectRatio = "9:16",
                authorDisplayName = "Oscellion Studio",
                authorUsername = "oscellion",
                useCount = 1480,
                likesCount = 342,
                doc = VideoTemplateDocument(
                    id = "builtin_velocity_beat_sync",
                    title = "Velocity Beat Sync",
                    description = "High-energy 3-clip rhythm cut with speed ramps and Teal/Orange grade.",
                    aspectRatioName = "VERTICAL_9_16",
                    tags = listOf("velocity", "trending", "beat", "sync"),
                    slots = listOf(
                        VideoTemplateSlotSpec(
                            slotIndex = 0,
                            label = "Intro Hook",
                            mediaType = TemplateMediaType.VIDEO,
                            requiredDurationSec = 2.2f,
                            speed = 1f,
                            contrast = 108f,
                            saturation = 112f,
                            lutName = "TEAL_ORANGE",
                            animationName = "ZOOM_IN",
                            animationIntensity = 0.7f,
                            transitionToNextName = "ZOOM_IN",
                            transitionDurationSec = 0.45f,
                            keyframes = listOf(
                                VideoTemplateKeyframeSpec(0f, scale = 1.0f, easingName = "EASE_IN_OUT"),
                                VideoTemplateKeyframeSpec(2.2f, scale = 1.18f, easingName = "EASE_OUT")
                            )
                        ),
                        VideoTemplateSlotSpec(
                            slotIndex = 1,
                            label = "Beat Drop",
                            mediaType = TemplateMediaType.VIDEO,
                            requiredDurationSec = 1.8f,
                            speed = 1.25f,
                            contrast = 112f,
                            saturation = 118f,
                            lutName = "TEAL_ORANGE",
                            animationName = "BEAT_PULSE",
                            animationIntensity = 0.9f,
                            transitionToNextName = "WHIP_SPIN",
                            transitionDurationSec = 0.4f
                        ),
                        VideoTemplateSlotSpec(
                            slotIndex = 2,
                            label = "Finale Shot",
                            mediaType = TemplateMediaType.ANY,
                            requiredDurationSec = 3.0f,
                            speed = 1f,
                            lutName = "TEAL_ORANGE",
                            effectName = "ANAMORPHIC_FLARE",
                            effectIntensity = 0.65f,
                            animationName = "ZOOM_OUT",
                            animationIntensity = 0.6f,
                            keyframes = listOf(
                                VideoTemplateKeyframeSpec(0f, scale = 1.22f, easingName = "SPRING"),
                                VideoTemplateKeyframeSpec(3.0f, scale = 1.0f, easingName = "EASE_OUT")
                            )
                        )
                    ),
                    textLayers = listOf(
                        VideoTemplateTextSpec(
                            name = "Hook Title",
                            presetName = "KINETIC_PUNCH",
                            primaryText = "BEAT SYNC",
                            subtitleText = "FEEL THE RHYTHM",
                            fontSizeSp = 30f,
                            inAnimationName = "BOUNCE_IN",
                            comboAnimationName = "PULSE",
                            timelineStartSec = 0f,
                            timelineEndSec = 2.2f
                        )
                    )
                )
            ),
            buildRecord(
                id = "builtin_cinematic_golden_hour",
                title = "Cinematic Golden Hour",
                description = "Warm film grain aesthetic with smooth pan keyframes, light bloom cuts, and editorial script titles.",
                category = "Cinematic",
                aspectRatio = "9:16",
                authorDisplayName = "Oscellion Cinema",
                authorUsername = "oscellioncinema",
                useCount = 1120,
                likesCount = 289,
                doc = VideoTemplateDocument(
                    id = "builtin_cinematic_golden_hour",
                    title = "Cinematic Golden Hour",
                    description = "Warm film aesthetic with smooth dissolves and pan sweeps.",
                    aspectRatioName = "VERTICAL_9_16",
                    tags = listOf("cinematic", "travel", "aesthetic", "warm"),
                    slots = listOf(
                        VideoTemplateSlotSpec(
                            slotIndex = 0,
                            label = "Wide Establishing",
                            mediaType = TemplateMediaType.ANY,
                            requiredDurationSec = 3.5f,
                            temperature = 14f,
                            exposure = 4f,
                            lutName = "WARM_GOLD",
                            effectName = "FILM_GRAIN",
                            effectIntensity = 0.45f,
                            transitionToNextName = "FILM_BLOOM",
                            transitionDurationSec = 0.8f
                        ),
                        VideoTemplateSlotSpec(
                            slotIndex = 1,
                            label = "Motion Detail",
                            mediaType = TemplateMediaType.ANY,
                            requiredDurationSec = 4.0f,
                            temperature = 14f,
                            lutName = "WARM_GOLD",
                            effectName = "CINEMA_BLOOM",
                            effectIntensity = 0.55f,
                            transitionToNextName = "CROSS_DISSOLVE",
                            transitionDurationSec = 0.7f,
                            keyframes = listOf(
                                VideoTemplateKeyframeSpec(0f, scale = 1.15f, panX = -32f, easingName = "EASE_IN_OUT"),
                                VideoTemplateKeyframeSpec(4.0f, scale = 1.15f, panX = 32f, easingName = "EASE_IN_OUT")
                            )
                        ),
                        VideoTemplateSlotSpec(
                            slotIndex = 2,
                            label = "Closing Frame",
                            mediaType = TemplateMediaType.ANY,
                            requiredDurationSec = 3.5f,
                            temperature = 12f,
                            vignette = 0.3f,
                            lutName = "WARM_GOLD",
                            effectName = "FILM_GRAIN",
                            effectIntensity = 0.45f
                        )
                    ),
                    textLayers = listOf(
                        VideoTemplateTextSpec(
                            name = "Editorial Script",
                            presetName = "SCRIPT_HEADLINE",
                            primaryText = "GOLDEN HOUR",
                            scriptText = "Memories of",
                            subtitleText = "SHOT ON OSCELLION STUDIO",
                            offsetY = -40f,
                            inAnimationName = "FADE_IN",
                            timelineStartSec = 0f,
                            timelineEndSec = 3.5f
                        )
                    )
                )
            ),
            buildRecord(
                id = "builtin_clean_flash_montage",
                title = "4-Cut Flash Recap",
                description = "Crisp 7-second photo & clip montage with dip-white flashes and geometric titles.",
                category = "Flash",
                aspectRatio = "9:16",
                authorDisplayName = "Oscellion Templates",
                authorUsername = "templates",
                useCount = 2340,
                likesCount = 510,
                doc = VideoTemplateDocument(
                    id = "builtin_clean_flash_montage",
                    title = "4-Cut Flash Recap",
                    description = "Fast 4-slot montage with crisp white flash transitions.",
                    aspectRatioName = "VERTICAL_9_16",
                    tags = listOf("recap", "montage", "photo", "flash"),
                    slots = listOf(
                        VideoTemplateSlotSpec(0, "Frame 1", TemplateMediaType.ANY, 1.5f, lutName = "COOL_NORDIC", animationName = "ZOOM_IN", transitionToNextName = "DIP_TO_WHITE", transitionDurationSec = 0.35f),
                        VideoTemplateSlotSpec(1, "Frame 2", TemplateMediaType.ANY, 1.5f, lutName = "COOL_NORDIC", animationName = "PAN_RIGHT", transitionToNextName = "DIP_TO_WHITE", transitionDurationSec = 0.35f),
                        VideoTemplateSlotSpec(2, "Frame 3", TemplateMediaType.ANY, 1.5f, lutName = "COOL_NORDIC", animationName = "ZOOM_OUT", transitionToNextName = "ZOOM_IN", transitionDurationSec = 0.35f),
                        VideoTemplateSlotSpec(3, "Hero Moment", TemplateMediaType.ANY, 2.5f, lutName = "COOL_NORDIC", animationName = "SWAY_DRIFT")
                    ),
                    textLayers = listOf(
                        VideoTemplateTextSpec(
                            name = "Recap Badge",
                            presetName = "MODERN_FOLD",
                            primaryText = "DAILY RECAP",
                            subtitleText = "CREATED IN SECONDS",
                            inAnimationName = "SLIDE_UP",
                            timelineStartSec = 0f,
                            timelineEndSec = 2.5f
                        )
                    )
                )
            ),
            buildRecord(
                id = "builtin_retro_vhs_glow",
                title = "90s Retro VHS Cut",
                description = "Analog CRT scanlines, vintage warm fade LUT, and synthwave VHS title overlay.",
                category = "Retro",
                aspectRatio = "1:1",
                authorDisplayName = "Retro Lab",
                authorUsername = "retrolab",
                useCount = 870,
                likesCount = 194,
                doc = VideoTemplateDocument(
                    id = "builtin_retro_vhs_glow",
                    title = "90s Retro VHS Cut",
                    description = "Analog CRT look with Vintage Film LUT and VHS effects.",
                    aspectRatioName = "SQUARE_1_1",
                    tags = listOf("retro", "vhs", "vintage", "square"),
                    slots = listOf(
                        VideoTemplateSlotSpec(
                            slotIndex = 0,
                            label = "Tape Side A",
                            mediaType = TemplateMediaType.VIDEO,
                            requiredDurationSec = 3.5f,
                            lutName = "VINTAGE_FADE",
                            effectName = "VHS_RETRO",
                            effectIntensity = 0.75f,
                            transitionToNextName = "GLITCH",
                            transitionDurationSec = 0.5f
                        ),
                        VideoTemplateSlotSpec(
                            slotIndex = 1,
                            label = "Tape Side B",
                            mediaType = TemplateMediaType.ANY,
                            requiredDurationSec = 4.0f,
                            lutName = "VINTAGE_FADE",
                            effectName = "VHS_RETRO",
                            effectIntensity = 0.7f,
                            animationName = "CAMERA_JITTER",
                            animationIntensity = 0.5f
                        )
                    ),
                    textLayers = listOf(
                        VideoTemplateTextSpec(
                            name = "VHS Stamp",
                            presetName = "RETRO_VHS",
                            primaryText = "PLAY ▸ 1998",
                            subtitleText = "HI-FI STEREO",
                            comboAnimationName = "NEON_FLICKER",
                            timelineStartSec = 0f,
                            timelineEndSec = 3.5f
                        )
                    )
                )
            )
        )
    }

    private fun buildRecord(
        id: String,
        title: String,
        description: String,
        category: String,
        aspectRatio: String,
        authorDisplayName: String,
        authorUsername: String,
        useCount: Int,
        likesCount: Int,
        doc: VideoTemplateDocument
    ): Pair<VideoTemplateRecord, VideoTemplateDocument> {
        val compressed = VideoTemplateEngine.compressToStoragePayload(doc)
        val record = VideoTemplateRecord(
            id = id,
            creatorId = "system_$authorUsername",
            authorUsername = authorUsername,
            authorDisplayName = authorDisplayName,
            authorAvatarUrl = "",
            authorVerified = true,
            title = title,
            description = description,
            category = category,
            tags = doc.tags,
            aspectRatio = aspectRatio,
            slotCount = doc.slots.size,
            totalDurationSec = doc.totalDurationSec,
            previewImageUrl = "",
            compressedTemplateJson = compressed.compressedText,
            rawSizeBytes = compressed.rawSizeBytes,
            compressedSizeBytes = compressed.compressedSizeBytes,
            useCount = useCount,
            likesCount = likesCount,
            timestamp = 1796000000000L,
            isBuiltIn = true
        )
        return record to doc
    }
}
