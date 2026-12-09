package com.chroma.studio.utils

import com.chroma.studio.model.FlashRemixConfig
import com.chroma.studio.model.FlashRemixMode
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Pure Kotlin FFmpeg 4.x (`RxFFmpeg 4.9.0`) filter-graph builder for Oscellion Flash Remix.
 *
 * All filters are strictly compatible with FFmpeg 4.0-era builds (no FFmpeg 4.4+ `amix normalize`,
 * no slow per-pixel `geq` expressions, strict even pixel dimensions for `yuv420p` / `libx264`, and
 * explicit `PTS-STARTPTS` + `anullsrc` normalization for silent/unequal streams).
 */
object FcpRemixFilterGraphBuilder {

    data class RemixStageResult(
        val filterFragment: String,
        val outputVideoStream: String,
        val outputAudioStream: String
    )

    fun roundEven(px: Int): Int = ((px / 2) * 2).coerceAtLeast(2)

    fun computeSequentialPrependSec(config: FlashRemixConfig?): Float {
        if (config == null) return 0f
        return when (config.mode) {
            FlashRemixMode.SEQUENCE_AFTER -> (config.sourceDurationMs.coerceAtLeast(1_000L) / 1000f)
            FlashRemixMode.STITCH -> {
                val durMs = (config.stitchTrimEndMs - config.stitchTrimStartMs).coerceIn(1_000L, 5_000L)
                durMs / 1000f
            }
            else -> 0f
        }
    }

    /**
     * Generates the FFmpeg filter graph fragment combining [creatorVideoStream]/[creatorAudioStream]
     * with the external Remix source video input at [remixInputIndex].
     */
    fun buildRemixStage(
        remixInputIndex: Int,
        maskInputIndex: Int?,
        creatorVideoStream: String,
        creatorAudioStream: String,
        creatorDurationSec: Float,
        config: FlashRemixConfig,
        targetW: Int,
        targetH: Int,
        targetFps: Int,
        sourceHasAudio: Boolean,
        creatorHasAudio: Boolean,
        compatibilityMode: Boolean = false
    ): RemixStageResult {
        val safeW = roundEven(targetW)
        val safeH = roundEven(targetH)
        val safeCreatorDur = creatorDurationSec.coerceAtLeast(0.2f)
        val origVol = config.originalAudioVolume.coerceIn(0f, 2.0f)
        val micVol = config.creatorMicVolume.coerceIn(0f, 2.0f)

        val sb = StringBuilder()

        when (config.mode) {
            FlashRemixMode.SIDE_BY_SIDE,
            FlashRemixMode.TOP_BOTTOM -> {
                val isHorizontalSplit = config.mode == FlashRemixMode.SIDE_BY_SIDE
                val panelW = roundEven(if (isHorizontalSplit) safeW / 2 else safeW)
                val panelH = roundEven(if (isHorizontalSplit) safeH else safeH / 2)

                sb.append(
                    buildScaleAndFrameFilter(
                        inputLabel = "[$remixInputIndex:v]",
                        trimClause = String.format(Locale.US, "trim=start=0:end=%.3f,setpts=PTS-STARTPTS,", safeCreatorDur),
                        targetW = panelW,
                        targetH = panelH,
                        targetFps = targetFps,
                        fitInsteadOfCrop = config.fitInsteadOfCrop,
                        outputLabel = "[v_rmx_orig]"
                    )
                )
                sb.append(
                    buildScaleAndFrameFilter(
                        inputLabel = creatorVideoStream,
                        trimClause = String.format(Locale.US, "trim=start=0:end=%.3f,setpts=PTS-STARTPTS,", safeCreatorDur),
                        targetW = panelW,
                        targetH = panelH,
                        targetFps = targetFps,
                        fitInsteadOfCrop = config.fitInsteadOfCrop,
                        outputLabel = "[v_rmx_creator]"
                    )
                )

                val first = if (config.swapPanels) "[v_rmx_creator]" else "[v_rmx_orig]"
                val second = if (config.swapPanels) "[v_rmx_orig]" else "[v_rmx_creator]"
                val stackOp = if (isHorizontalSplit) "hstack=inputs=2" else "vstack=inputs=2"
                sb.append("$first$second$stackOp,format=yuv420p[v_remix];")

                appendSimultaneousAudioMix(
                    sb = sb,
                    remixInputIndex = remixInputIndex,
                    creatorAudioStream = creatorAudioStream,
                    durationSec = safeCreatorDur,
                    sourceHasAudio = sourceHasAudio,
                    creatorHasAudio = creatorHasAudio,
                    origVol = origVol,
                    micVol = micVol,
                    outAudioLabel = "[a_remix]"
                )
                return RemixStageResult(sb.toString(), "[v_remix]", "[a_remix]")
            }

            FlashRemixMode.GREEN_SCREEN -> {
                val cutoutScale = 0.62f
                val fgW = roundEven((safeW * cutoutScale).roundToInt())
                val fgH = roundEven((safeH * cutoutScale).roundToInt())
                val posX = ((safeW - fgW) / 2).coerceAtLeast(0)
                val posY = (safeH - fgH).coerceAtLeast(0)

                val bgInput = if (config.swapPanels) creatorVideoStream else "[$remixInputIndex:v]"
                val fgInput = if (config.swapPanels) "[$remixInputIndex:v]" else creatorVideoStream

                sb.append(
                    buildScaleAndFrameFilter(
                        inputLabel = bgInput,
                        trimClause = String.format(Locale.US, "trim=start=0:end=%.3f,setpts=PTS-STARTPTS,", safeCreatorDur),
                        targetW = safeW,
                        targetH = safeH,
                        targetFps = targetFps,
                        fitInsteadOfCrop = config.fitInsteadOfCrop,
                        outputLabel = "[v_gs_bg]"
                    )
                )
                sb.append(
                    buildScaleAndFrameFilter(
                        inputLabel = fgInput,
                        trimClause = String.format(Locale.US, "trim=start=0:end=%.3f,setpts=PTS-STARTPTS,", safeCreatorDur),
                        targetW = fgW,
                        targetH = fgH,
                        targetFps = targetFps,
                        fitInsteadOfCrop = false,
                        outputLabel = "[v_gs_fg_raw]"
                    )
                )

                val fgReady = if (!compatibilityMode && maskInputIndex != null) {
                    sb.append(
                        "[v_gs_fg_raw]format=yuva420p[v_gs_fg_alpha];" +
                            "[$maskInputIndex:v]scale=$fgW:$fgH,format=gray[v_gs_mask];" +
                            "[v_gs_fg_alpha][v_gs_mask]alphamerge[v_gs_fg];"
                    )
                    "[v_gs_fg]"
                } else {
                    "[v_gs_fg_raw]"
                }

                sb.append(
                    String.format(
                        Locale.US,
                        "[v_gs_bg]${fgReady}overlay=x=%d:y=%d:eof_action=repeat:shortest=1,format=yuv420p[v_remix];",
                        posX,
                        posY
                    )
                )

                appendSimultaneousAudioMix(
                    sb = sb,
                    remixInputIndex = remixInputIndex,
                    creatorAudioStream = creatorAudioStream,
                    durationSec = safeCreatorDur,
                    sourceHasAudio = sourceHasAudio,
                    creatorHasAudio = creatorHasAudio,
                    origVol = origVol,
                    micVol = micVol,
                    outAudioLabel = "[a_remix]"
                )
                return RemixStageResult(sb.toString(), "[v_remix]", "[a_remix]")
            }

            FlashRemixMode.PIP_REACT -> {
                val bubbleScale = config.pipScale.coerceIn(0.18f, 0.48f)
                val pipW = roundEven((safeW * bubbleScale).roundToInt())
                val pipH = roundEven((safeH * bubbleScale).roundToInt())
                val posX = (config.pipNormalizedX.coerceIn(0f, 1f) * (safeW - pipW).coerceAtLeast(0)).roundToInt()
                val posY = (config.pipNormalizedY.coerceIn(0f, 1f) * (safeH - pipH).coerceAtLeast(0)).roundToInt()

                val bgInput = if (config.swapPanels) creatorVideoStream else "[$remixInputIndex:v]"
                val fgInput = if (config.swapPanels) "[$remixInputIndex:v]" else creatorVideoStream

                sb.append(
                    buildScaleAndFrameFilter(
                        inputLabel = bgInput,
                        trimClause = String.format(Locale.US, "trim=start=0:end=%.3f,setpts=PTS-STARTPTS,", safeCreatorDur),
                        targetW = safeW,
                        targetH = safeH,
                        targetFps = targetFps,
                        fitInsteadOfCrop = config.fitInsteadOfCrop,
                        outputLabel = "[v_pip_bg]"
                    )
                )
                sb.append(
                    buildScaleAndFrameFilter(
                        inputLabel = fgInput,
                        trimClause = String.format(Locale.US, "trim=start=0:end=%.3f,setpts=PTS-STARTPTS,", safeCreatorDur),
                        targetW = pipW,
                        targetH = pipH,
                        targetFps = targetFps,
                        fitInsteadOfCrop = false,
                        outputLabel = "[v_pip_fg_raw]"
                    )
                )

                val fgReady = if (!compatibilityMode && maskInputIndex != null) {
                    sb.append(
                        "[v_pip_fg_raw]format=yuva420p[v_pip_fg_alpha];" +
                            "[$maskInputIndex:v]scale=$pipW:$pipH,format=gray[v_pip_mask];" +
                            "[v_pip_fg_alpha][v_pip_mask]alphamerge[v_pip_fg];"
                    )
                    "[v_pip_fg]"
                } else {
                    "[v_pip_fg_raw]"
                }

                sb.append(
                    String.format(
                        Locale.US,
                        "[v_pip_bg]${fgReady}overlay=x=%d:y=%d:eof_action=repeat:shortest=1,format=yuv420p[v_remix];",
                        posX,
                        posY
                    )
                )

                appendSimultaneousAudioMix(
                    sb = sb,
                    remixInputIndex = remixInputIndex,
                    creatorAudioStream = creatorAudioStream,
                    durationSec = safeCreatorDur,
                    sourceHasAudio = sourceHasAudio,
                    creatorHasAudio = creatorHasAudio,
                    origVol = origVol,
                    micVol = micVol,
                    outAudioLabel = "[a_remix]"
                )
                return RemixStageResult(sb.toString(), "[v_remix]", "[a_remix]")
            }

            FlashRemixMode.SEQUENCE_AFTER,
            FlashRemixMode.STITCH -> {
                val trimStartSec: Float
                val trimEndSec: Float
                if (config.mode == FlashRemixMode.STITCH) {
                    val safeSourceTotal = config.sourceDurationMs.coerceAtLeast(1_000L)
                    val sMs = config.stitchTrimStartMs.coerceIn(0L, (safeSourceTotal - 1_000L).coerceAtLeast(0L))
                    val durMs = (config.stitchTrimEndMs - sMs).coerceIn(1_000L, 5_000L)
                    val eMs = (sMs + durMs).coerceAtMost(safeSourceTotal)
                    trimStartSec = sMs / 1000f
                    trimEndSec = eMs / 1000f
                } else {
                    trimStartSec = 0f
                    trimEndSec = (config.sourceDurationMs.coerceAtLeast(1_000L) / 1000f)
                }
                val sourceClipDur = (trimEndSec - trimStartSec).coerceAtLeast(0.5f)

                sb.append(
                    buildScaleAndFrameFilter(
                        inputLabel = "[$remixInputIndex:v]",
                        trimClause = String.format(
                            Locale.US,
                            "trim=start=%.3f:end=%.3f,setpts=PTS-STARTPTS,",
                            trimStartSec,
                            trimEndSec
                        ),
                        targetW = safeW,
                        targetH = safeH,
                        targetFps = targetFps,
                        fitInsteadOfCrop = true,
                        outputLabel = "[v_seq_orig]"
                    )
                )
                sb.append(
                    buildScaleAndFrameFilter(
                        inputLabel = creatorVideoStream,
                        trimClause = String.format(Locale.US, "trim=start=0:end=%.3f,setpts=PTS-STARTPTS,", safeCreatorDur),
                        targetW = safeW,
                        targetH = safeH,
                        targetFps = targetFps,
                        fitInsteadOfCrop = false,
                        outputLabel = "[v_seq_creator]"
                    )
                )

                if (sourceHasAudio) {
                    sb.append(
                        String.format(
                            Locale.US,
                            "[$remixInputIndex:a]atrim=start=%.3f:end=%.3f,asetpts=PTS-STARTPTS,aformat=sample_rates=44100:channel_layouts=stereo,aresample=async=1,volume=%.3f,apad,atrim=start=0:end=%.3f,asetpts=PTS-STARTPTS[a_seq_orig];",
                            trimStartSec,
                            trimEndSec,
                            origVol,
                            sourceClipDur
                        )
                    )
                } else {
                    sb.append(
                        String.format(
                            Locale.US,
                            "anullsrc=channel_layout=stereo:sample_rate=44100,atrim=start=0:end=%.3f,asetpts=PTS-STARTPTS[a_seq_orig];",
                            sourceClipDur
                        )
                    )
                }

                if (creatorHasAudio && creatorAudioStream.isNotBlank()) {
                    sb.append(
                        String.format(
                            Locale.US,
                            "${creatorAudioStream}aformat=sample_rates=44100:channel_layouts=stereo,aresample=async=1,volume=%.3f,apad,atrim=start=0:end=%.3f,asetpts=PTS-STARTPTS[a_seq_creator];",
                            micVol,
                            safeCreatorDur
                        )
                    )
                } else {
                    sb.append(
                        String.format(
                            Locale.US,
                            "anullsrc=channel_layout=stereo:sample_rate=44100,atrim=start=0:end=%.3f,asetpts=PTS-STARTPTS[a_seq_creator];",
                            safeCreatorDur
                        )
                    )
                }

                sb.append("[v_seq_orig][a_seq_orig][v_seq_creator][a_seq_creator]concat=n=2:v=1:a=1[v_remix][a_remix];")
                return RemixStageResult(sb.toString(), "[v_remix]", "[a_remix]")
            }

            FlashRemixMode.AUDIO_ONLY -> {
                return RemixStageResult("", creatorVideoStream, creatorAudioStream)
            }
        }
    }

    private fun buildScaleAndFrameFilter(
        inputLabel: String,
        trimClause: String,
        targetW: Int,
        targetH: Int,
        targetFps: Int,
        fitInsteadOfCrop: Boolean,
        outputLabel: String
    ): String {
        val geometry = if (fitInsteadOfCrop) {
            "scale=$targetW:$targetH:force_original_aspect_ratio=decrease,pad=$targetW:$targetH:(ow-iw)/2:(oh-ih)/2:black"
        } else {
            "scale=$targetW:$targetH:force_original_aspect_ratio=increase,crop=$targetW:$targetH"
        }
        return "${inputLabel}${trimClause}${geometry},setsar=1,fps=$targetFps,format=yuv420p${outputLabel};"
    }

    private fun appendSimultaneousAudioMix(
        sb: StringBuilder,
        remixInputIndex: Int,
        creatorAudioStream: String,
        durationSec: Float,
        sourceHasAudio: Boolean,
        creatorHasAudio: Boolean,
        origVol: Float,
        micVol: Float,
        outAudioLabel: String
    ) {
        if (sourceHasAudio) {
            sb.append(
                String.format(
                    Locale.US,
                    "[$remixInputIndex:a]aformat=sample_rates=44100:channel_layouts=stereo,aresample=async=1,volume=%.3f,apad,atrim=start=0:end=%.3f,asetpts=PTS-STARTPTS[a_rmx_orig];",
                    origVol,
                    durationSec
                )
            )
        } else {
            sb.append(
                String.format(
                    Locale.US,
                    "anullsrc=channel_layout=stereo:sample_rate=44100,atrim=start=0:end=%.3f,asetpts=PTS-STARTPTS[a_rmx_orig];",
                    durationSec
                )
            )
        }

        if (creatorHasAudio && creatorAudioStream.isNotBlank()) {
            sb.append(
                String.format(
                    Locale.US,
                    "${creatorAudioStream}aformat=sample_rates=44100:channel_layouts=stereo,aresample=async=1,volume=%.3f,apad,atrim=start=0:end=%.3f,asetpts=PTS-STARTPTS[a_rmx_creator];",
                    micVol,
                    durationSec
                )
            )
        } else {
            sb.append(
                String.format(
                    Locale.US,
                    "anullsrc=channel_layout=stereo:sample_rate=44100,atrim=start=0:end=%.3f,asetpts=PTS-STARTPTS[a_rmx_creator];",
                    durationSec
                )
            )
        }

        // FFmpeg 4.0-compatible mix (no `normalize=0`); gain-compensated cleanly via volume=2.0
        sb.append("[a_rmx_orig][a_rmx_creator]amix=inputs=2:duration=first:dropout_transition=2,volume=2.0$outAudioLabel;")
    }

    /** Formats canonical attribution text stamped onto externally saved Flash videos. */
    fun attributionWatermarkText(username: String): String {
        val handle = username.trim().removePrefix("@").ifBlank { "oscellion" }
        return "Oscellion • @$handle"
    }

    /**
     * Builds an FFmpeg 4.0-compatible PNG overlay filter graph fragment pinning a creator
     * watermark badge at top-left/bottom-right depending on [isBottomRight].
     */
    fun buildWatermarkOverlayFilter(
        videoStream: String = "[0:v]",
        watermarkInputIndex: Int = 1,
        marginPx: Int = 24,
        isBottomRight: Boolean = true,
        outputLabel: String = "[v_watermarked]"
    ): String {
        val safeMargin = marginPx.coerceIn(8, 120)
        val xExpr = if (isBottomRight) "main_w-overlay_w-$safeMargin" else "$safeMargin"
        val yExpr = if (isBottomRight) "main_h-overlay_h-$safeMargin" else "$safeMargin"
        return "${videoStream}[${watermarkInputIndex}:v]overlay=x=$xExpr:y=$yExpr:format=auto,format=yuv420p$outputLabel"
    }
}
