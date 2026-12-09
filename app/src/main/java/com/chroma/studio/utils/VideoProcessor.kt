package com.chroma.studio.utils

import android.content.Context
import android.graphics.Bitmap
import android.media.*
import android.net.Uri
import android.util.Log
import com.chroma.studio.ui.screens.FcpClip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer

/**
 * Video/audio processing helpers for the Flash Feed.
 * Uses built-in Android [MediaExtractor], [MediaMuxer], and [MediaMetadataRetriever] APIs
 * — no additional AAR dependencies required.
 */
object VideoProcessor {

    private const val TAG = "VideoProcessor"
    private const val MAX_DURATION_MS = 600_000L // 10 minutes max duration

    // ── Duration ─────────────────────────────────────────────────────────────

    suspend fun getVideoDurationMs(context: Context, uri: Uri): Long = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                retriever.setDataSource(uri.path)
            } else if (uri.scheme == "http" || uri.scheme == "https") {
                retriever.setDataSource(uri.toString(), HashMap<String, String>())
            } else {
                try {
                    context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                        retriever.setDataSource(pfd.fileDescriptor)
                    } ?: retriever.setDataSource(context, uri)
                } catch (_: Throwable) {
                    retriever.setDataSource(context, uri)
                }
            }
            val dur = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLong() ?: 0L
            dur
        } catch (e: Exception) {
            Log.e(TAG, "getVideoDurationMs failed", e)
            0L
        } finally {
            try { retriever.release() } catch (_: Throwable) {}
        }
    }

    // ── Thumbnail extraction ──────────────────────────────────────────────────

    suspend fun extractThumbnail(context: Context, uri: Uri, positionMs: Long = 0L): Bitmap? = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                retriever.setDataSource(uri.path)
            } else if (uri.scheme == "http" || uri.scheme == "https") {
                retriever.setDataSource(uri.toString(), HashMap<String, String>())
            } else {
                try {
                    context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                        retriever.setDataSource(pfd.fileDescriptor)
                    } ?: retriever.setDataSource(context, uri)
                } catch (_: Throwable) {
                    retriever.setDataSource(context, uri)
                }
            }
            val targetUs = if (positionMs > 0L) positionMs * 1000L else 100_000L
            val bitmap = retriever.getFrameAtTime(
                targetUs,
                MediaMetadataRetriever.OPTION_CLOSEST_SYNC
            ) ?: retriever.getFrameAtTime(
                targetUs,
                MediaMetadataRetriever.OPTION_CLOSEST
            )
            bitmap
        } catch (e: Exception) {
            Log.e(TAG, "extractThumbnail failed", e)
            null
        } finally {
            try { retriever.release() } catch (_: Throwable) {}
        }
    }

    /** Save a [Bitmap] thumbnail to a temp JPEG file and return its Uri. */
    suspend fun saveThumbnailToCache(context: Context, bitmap: Bitmap): Uri? = withContext(Dispatchers.IO) {
        try {
            val file = File(context.cacheDir, "flash_thumb_${System.currentTimeMillis()}.jpg")
            FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it) }
            Uri.fromFile(file)
        } catch (e: Exception) {
            Log.e(TAG, "saveThumbnailToCache failed", e)
            null
        }
    }

    // ── Trim ─────────────────────────────────────────────────────────────────

    /**
     * Trims a video to [startMs]..[endMs] (capped at 30 s total).
     * Returns the output [File], or null on failure.
     */
    suspend fun trimVideo(
        context: Context,
        inputUri: Uri,
        startMs: Long,
        endMs: Long
    ): File? = withContext(Dispatchers.IO) {
        val clampedEnd = endMs.coerceAtMost(startMs + MAX_DURATION_MS)
        val outputFile = File(context.cacheDir, "flash_trim_${System.currentTimeMillis()}.mp4")

        var extractor: MediaExtractor? = null
        var muxer: MediaMuxer? = null
        try {
            extractor = MediaExtractor()
            if (inputUri.scheme == "file" && !inputUri.path.isNullOrBlank()) {
                extractor.setDataSource(inputUri.path!!)
            } else {
                try {
                    context.contentResolver.openFileDescriptor(inputUri, "r")?.use { pfd ->
                        extractor.setDataSource(pfd.fileDescriptor)
                    } ?: extractor.setDataSource(context, inputUri, null)
                } catch (_: Throwable) {
                    extractor.setDataSource(context, inputUri, null)
                }
            }

            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            val trackCount = extractor.trackCount
            val trackIndexMap = mutableMapOf<Int, Int>() // extractor track → muxer track

            for (i in 0 until trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("video/") || mime.startsWith("audio/")) {
                    val muxerTrack = muxer.addTrack(format)
                    trackIndexMap[i] = muxerTrack
                }
            }

            if (trackIndexMap.isEmpty()) {
                outputFile.delete()
                return@withContext null
            }

            muxer.start()

            val bufferInfo = MediaCodec.BufferInfo()
            val buffer = ByteBuffer.allocate(1024 * 1024) // 1 MB buffer
            val firstSampleTimeUs = mutableMapOf<Int, Long>()
            val lastPtsUs = mutableMapOf<Int, Long>()
            val trackDone = mutableSetOf<Int>()

            for (extTrack in trackIndexMap.keys) {
                extractor.selectTrack(extTrack)
            }
            if (startMs > 0L) {
                extractor.seekTo(startMs * 1000L, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            }

            while (trackDone.size < trackIndexMap.size) {
                val extTrack = extractor.sampleTrackIndex
                if (extTrack < 0) break // End of stream
                val muxTrack = trackIndexMap[extTrack]
                if (muxTrack == null || trackDone.contains(extTrack)) {
                    extractor.advance()
                    continue
                }

                val sampleTimeUs = extractor.sampleTime
                if (sampleTimeUs > clampedEnd * 1000L) {
                    trackDone.add(extTrack)
                    extractor.advance()
                    continue
                }

                bufferInfo.offset = 0
                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) {
                    trackDone.add(extTrack)
                    continue
                }

                val baseTime = firstSampleTimeUs.getOrPut(extTrack) { sampleTimeUs }
                val computedPts = (sampleTimeUs - baseTime).coerceAtLeast(0L)
                val prevPts = lastPtsUs[extTrack] ?: -1L
                val finalPts = if (computedPts <= prevPts) prevPts + 1000L else computedPts
                lastPtsUs[extTrack] = finalPts

                bufferInfo.size = sampleSize
                bufferInfo.presentationTimeUs = finalPts
                bufferInfo.flags = extractor.sampleFlags

                muxer.writeSampleData(muxTrack, buffer, bufferInfo)
                extractor.advance()
            }

            var stopSuccess = false
            try {
                muxer.stop()
                stopSuccess = true
            } catch (e: Exception) {
                Log.e(TAG, "MediaMuxer stop failed", e)
            }

            if (stopSuccess && outputFile.exists() && outputFile.length() > 1024L) {
                outputFile
            } else {
                try { outputFile.delete() } catch (_: Throwable) {}
                null
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.e(TAG, "trimVideo failed", e)
            try { outputFile.delete() } catch (_: Throwable) {}
            null
        } finally {
            extractor?.release()
            try { muxer?.release() } catch (_: Exception) {}
        }
    }

    // ── Compress ─────────────────────────────────────────────────────────────

    /**
     * Lightweight compression: re-encodes the video at reduced bitrate (default 1.5 Mbps).
     * For most user-shot videos this reduces file size 60–80 % while keeping good quality.
     */
    suspend fun compressVideo(
        context: Context,
        inputUri: Uri,
        targetBitrateKbps: Int = 1500
    ): File? = withContext(Dispatchers.IO) {
        val outputFile = File(context.cacheDir, "flash_compressed_${System.currentTimeMillis()}.mp4")
        var extractor: MediaExtractor? = null
        var decoder: MediaCodec? = null
        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null

        try {
            extractor = MediaExtractor()
            if (inputUri.scheme == "file" && !inputUri.path.isNullOrBlank()) {
                extractor.setDataSource(inputUri.path!!)
            } else {
                try {
                    context.contentResolver.openFileDescriptor(inputUri, "r")?.use { pfd ->
                        extractor.setDataSource(pfd.fileDescriptor)
                    } ?: extractor.setDataSource(context, inputUri, null)
                } catch (_: Throwable) {
                    extractor.setDataSource(context, inputUri, null)
                }
            }

            // Find video track
            var videoTrackIndex = -1
            var inputFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("video/")) {
                    videoTrackIndex = i
                    inputFormat = fmt
                    break
                }
            }

            if (videoTrackIndex < 0 || inputFormat == null) {
                Log.e(TAG, "No video track found for compression")
                return@withContext null
            }

            val width = inputFormat.getInteger(MediaFormat.KEY_WIDTH)
            val height = inputFormat.getInteger(MediaFormat.KEY_HEIGHT)
            val mime = inputFormat.getString(MediaFormat.KEY_MIME) ?: "video/avc"
            val frameRate = runCatching { inputFormat.getInteger(MediaFormat.KEY_FRAME_RATE) }.getOrDefault(30)

            // Output format at reduced bitrate, max 720p width
            val outWidth = if (width > 720) 720 else width
            val outHeight = if (width > 720) (height * 720f / width).toInt().let { if (it % 2 == 0) it else it + 1 } else height

            val outputFormat = MediaFormat.createVideoFormat("video/avc", outWidth, outHeight).apply {
                setInteger(MediaFormat.KEY_BIT_RATE, targetBitrateKbps * 1000)
                setInteger(MediaFormat.KEY_FRAME_RATE, frameRate)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            }

            encoder = MediaCodec.createEncoderByType("video/avc")
            encoder.configure(outputFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface = encoder.createInputSurface()
            encoder.start()

            decoder = MediaCodec.createDecoderByType(mime)
            decoder.configure(inputFormat, inputSurface, null, 0)
            decoder.start()

            extractor.selectTrack(videoTrackIndex)

            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var muxerStarted = false
            var muxerTrack = -1

            val bufferInfo = MediaCodec.BufferInfo()
            val TIMEOUT_US = 10_000L
            var inputDone = false
            var outputDone = false

            while (!outputDone) {
                // Feed extractor data into decoder
                if (!inputDone) {
                    val inIdx = decoder.dequeueInputBuffer(TIMEOUT_US)
                    if (inIdx >= 0) {
                        val buf = decoder.getInputBuffer(inIdx)!!
                        val sampleSize = extractor.readSampleData(buf, 0)
                        if (sampleSize < 0) {
                            decoder.queueInputBuffer(inIdx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            decoder.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }

                // Pull encoder output
                val outIdx = encoder.dequeueOutputBuffer(bufferInfo, TIMEOUT_US)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (!muxerStarted) {
                            muxerTrack = muxer.addTrack(encoder.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                    }
                    outIdx >= 0 -> {
                        val buf = encoder.getOutputBuffer(outIdx)!!
                        if (muxerStarted && bufferInfo.size > 0) {
                            muxer.writeSampleData(muxerTrack, buf, bufferInfo)
                        }
                        encoder.releaseOutputBuffer(outIdx, false)
                        if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                            outputDone = true
                        }
                    }
                }

                // Pull decoder output → render to encoder surface
                val decOutIdx = decoder.dequeueOutputBuffer(bufferInfo, TIMEOUT_US)
                if (decOutIdx >= 0) {
                    val render = bufferInfo.size > 0
                    decoder.releaseOutputBuffer(decOutIdx, render)
                    if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                        encoder.signalEndOfInputStream()
                    }
                }
            }

            outputFile
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.e(TAG, "compressVideo failed — returning original", e)
            // Return null so caller falls back to the un-compressed trimmed file
            null
        } finally {
            extractor?.release()
            try { decoder?.stop(); decoder?.release() } catch (_: Exception) {}
            try { encoder?.stop(); encoder?.release() } catch (_: Exception) {}
            try { muxer?.stop(); muxer?.release() } catch (_: Exception) {}
        }
    }

    // ── Slideshow (photos → mp4) ──────────────────────────────────────────────

    /**
     * Creates a slideshow MP4 from up to 10 [imageUris].
     * Each image is shown for [durationPerSlideMs] ms. Total capped at 30 s.
     */
    suspend fun createSlideshow(
        context: Context,
        imageUris: List<Uri>,
        durationPerSlideMs: Long = 3000L
    ): File? = withContext(Dispatchers.IO) {
        val capped = imageUris.take(10)
        val totalDurationMs = (durationPerSlideMs * capped.size).coerceAtMost(MAX_DURATION_MS)
        val actualDurationPerSlide = totalDurationMs / capped.size.coerceAtLeast(1)

        val outputFile = File(context.cacheDir, "flash_slideshow_${System.currentTimeMillis()}.mp4")
        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null

        try {
            val width = 720
            val height = 1280
            val frameRate = 30
            val bitrate = 2_000_000 // 2 Mbps for crisp stills

            val outputFormat = MediaFormat.createVideoFormat("video/avc", width, height).apply {
                setInteger(MediaFormat.KEY_BIT_RATE, bitrate)
                setInteger(MediaFormat.KEY_FRAME_RATE, frameRate)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            }

            encoder = MediaCodec.createEncoderByType("video/avc")
            encoder.configure(outputFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface = encoder.createInputSurface()
            encoder.start()

            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var muxerTrack = -1
            var muxerStarted = false

            val bufferInfo = MediaCodec.BufferInfo()
            val TIMEOUT_US = 10_000L

            // Draw each image onto the encoder surface
            var presentationTimeUs = 0L
            val framesPerSlide = (frameRate * actualDurationPerSlide / 1000L).toInt().coerceAtLeast(1)

            for (imgUri in capped) {
                var bitmap: android.graphics.Bitmap? = null
                try {
                    val inputStream = context.contentResolver.openInputStream(imgUri) ?: continue
                    val rawBitmap = android.graphics.BitmapFactory.decodeStream(inputStream)
                    inputStream.close()
                    if (rawBitmap == null) continue

                    // Scale to fill 720×1280 with letterboxing
                    bitmap = android.graphics.Bitmap.createScaledBitmap(rawBitmap, width, height, true)
                    rawBitmap.recycle()
                } catch (e: Exception) {
                    Log.e(TAG, "Slideshow: failed to decode image $imgUri", e)
                    continue
                }

                for (frame in 0 until framesPerSlide) {
                    val canvas = inputSurface.lockHardwareCanvas() ?: run {
                        // Fallback to software canvas
                        android.graphics.Canvas(android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888))
                    }
                    canvas.drawBitmap(bitmap, 0f, 0f, null)
                    try {
                        inputSurface.unlockCanvasAndPost(canvas)
                    } catch (_: Exception) {}

                    // Drain encoder output
                    val outIdx = encoder.dequeueOutputBuffer(bufferInfo, TIMEOUT_US)
                    when {
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (!muxerStarted) {
                                muxerTrack = muxer.addTrack(encoder.outputFormat)
                                muxer.start()
                                muxerStarted = true
                            }
                        }
                        outIdx >= 0 -> {
                            bufferInfo.presentationTimeUs = presentationTimeUs
                            val buf = encoder.getOutputBuffer(outIdx)!!
                            if (muxerStarted && bufferInfo.size > 0) {
                                muxer.writeSampleData(muxerTrack, buf, bufferInfo)
                            }
                            encoder.releaseOutputBuffer(outIdx, false)
                        }
                    }
                    presentationTimeUs += 1_000_000L / frameRate
                }
                bitmap?.recycle()
            }

            // Signal EOS
            encoder.signalEndOfInputStream()
            while (true) {
                val outIdx = encoder.dequeueOutputBuffer(bufferInfo, TIMEOUT_US)
                if (outIdx >= 0) {
                    val buf = encoder.getOutputBuffer(outIdx)!!
                    if (muxerStarted && bufferInfo.size > 0) muxer.writeSampleData(muxerTrack, buf, bufferInfo)
                    encoder.releaseOutputBuffer(outIdx, false)
                    if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
                } else if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    if (!muxerStarted) {
                        muxerTrack = muxer.addTrack(encoder.outputFormat)
                        muxer.start()
                        muxerStarted = true
                    }
                }
            }

            outputFile
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.e(TAG, "createSlideshow failed", e)
            outputFile.delete()
            null
        } finally {
            try { encoder?.stop(); encoder?.release() } catch (_: Exception) {}
            try { muxer?.stop(); muxer?.release() } catch (_: Exception) {}
        }
    }

    /**
     * Concatenates multiple [clips], trimming each between [FcpClip.trimStartSec] and [FcpClip.trimEndSec]
     * directly into [outputFile] using hardware [MediaExtractor] and [MediaMuxer].
     */
    suspend fun concatVideoClips(
        context: Context,
        clips: List<FcpClip>,
        outputFile: File
    ): Boolean = withContext(Dispatchers.IO) {
        if (clips.isEmpty()) return@withContext false

        var muxer: MediaMuxer? = null
        try {
            try { outputFile.delete() } catch (_: Throwable) {}
            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var videoMuxTrack = -1
            var audioMuxTrack = -1
            var refVideoMime: String? = null
            var refVideoWidth = -1
            var refVideoHeight = -1

            // 1. Find track formats from first playable video clip
            for (clip in clips) {
                val extractor = MediaExtractor()
                try {
                    if (clip.uri.scheme == "file" && !clip.uri.path.isNullOrBlank()) {
                        extractor.setDataSource(clip.uri.path!!)
                    } else {
                        try {
                            context.contentResolver.openFileDescriptor(clip.uri, "r")?.use { pfd ->
                                extractor.setDataSource(pfd.fileDescriptor)
                            } ?: extractor.setDataSource(context, clip.uri, null)
                        } catch (_: Throwable) {
                            extractor.setDataSource(context, clip.uri, null)
                        }
                    }
                    for (i in 0 until extractor.trackCount) {
                        val fmt = extractor.getTrackFormat(i)
                        val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                        if (mime.startsWith("video/") && videoMuxTrack < 0) {
                            videoMuxTrack = muxer.addTrack(fmt)
                            refVideoMime = mime
                            refVideoWidth = runCatching { fmt.getInteger(MediaFormat.KEY_WIDTH) }.getOrDefault(-1)
                            refVideoHeight = runCatching { fmt.getInteger(MediaFormat.KEY_HEIGHT) }.getOrDefault(-1)
                        } else if (mime.startsWith("audio/") && audioMuxTrack < 0) {
                            audioMuxTrack = muxer.addTrack(fmt)
                        }
                    }
                    if (videoMuxTrack >= 0) break
                } catch (_: Throwable) {
                } finally {
                    try { extractor.release() } catch (_: Throwable) {}
                }
            }

            if (videoMuxTrack < 0) {
                Log.e(TAG, "concatVideoClips: No video track found across clips")
                return@withContext false
            }

            muxer.start()

            val buffer = ByteBuffer.allocate(2 * 1024 * 1024)
            val bufferInfo = MediaCodec.BufferInfo()
            var globalVideoTimeOffsetUs = 0L
            var globalAudioTimeOffsetUs = 0L
            var lastWrittenVideoPtsUs = -1L
            var lastWrittenAudioPtsUs = -1L
            var totalSamplesWritten = 0

            var hasClipErrors = false
            for (clip in clips) {
                val extractor = MediaExtractor()
                try {
                    if (clip.uri.scheme == "file" && !clip.uri.path.isNullOrBlank()) {
                        extractor.setDataSource(clip.uri.path!!)
                    } else {
                        try {
                            context.contentResolver.openFileDescriptor(clip.uri, "r")?.use { pfd ->
                                extractor.setDataSource(pfd.fileDescriptor)
                            } ?: extractor.setDataSource(context, clip.uri, null)
                        } catch (_: Throwable) {
                            extractor.setDataSource(context, clip.uri, null)
                        }
                    }
                    var videoTrackIdx = -1
                    var audioTrackIdx = -1
                    var clipVideoMime: String? = null
                    var clipVideoW = -1
                    var clipVideoH = -1
                    for (i in 0 until extractor.trackCount) {
                        val fmt = extractor.getTrackFormat(i)
                        val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                        if (mime.startsWith("video/") && videoTrackIdx < 0) {
                            videoTrackIdx = i
                            clipVideoMime = mime
                            clipVideoW = runCatching { fmt.getInteger(MediaFormat.KEY_WIDTH) }.getOrDefault(-1)
                            clipVideoH = runCatching { fmt.getInteger(MediaFormat.KEY_HEIGHT) }.getOrDefault(-1)
                        }
                        if (mime.startsWith("audio/") && audioTrackIdx < 0) audioTrackIdx = i
                    }

                    // Guard against mixing incompatible video codec/dimensions in raw MediaMuxer
                    if (videoTrackIdx < 0 ||
                        (refVideoMime != null && clipVideoMime != refVideoMime) ||
                        (refVideoWidth > 0 && clipVideoW > 0 && (clipVideoW != refVideoWidth || clipVideoH != refVideoHeight))
                    ) {
                        Log.w(TAG, "concatVideoClips: incompatible clip format (${clipVideoMime} ${clipVideoW}x${clipVideoH} vs ${refVideoMime} ${refVideoWidth}x${refVideoHeight})")
                        hasClipErrors = true
                        continue
                    }

                    val startUs = (clip.trimStartSec * 1_000_000L).toLong().coerceAtLeast(0L)
                    val endUs = (clip.trimEndSec * 1_000_000L).toLong().coerceAtLeast(startUs + 100_000L)
                    val clipDurationUs = (endUs - startUs).coerceAtLeast(100_000L)

                    // Write video track samples (always begin on a keyframe so players don't render green/frozen frames)
                    if (videoTrackIdx >= 0 && videoMuxTrack >= 0) {
                        extractor.selectTrack(videoTrackIdx)
                        extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
                        var firstSampleUs = -1L
                        var lastSampleUs = 0L
                        var seenKeyFrame = false

                        while (true) {
                            bufferInfo.offset = 0
                            val sampleSize = extractor.readSampleData(buffer, 0)
                            if (sampleSize < 0) break
                            val sampleTimeUs = extractor.sampleTime
                            if (sampleTimeUs > endUs) break
                            val flags = extractor.sampleFlags
                            val isSync = (flags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0
                            if (!seenKeyFrame) {
                                if (!isSync) {
                                    extractor.advance()
                                    continue
                                }
                                seenKeyFrame = true
                                firstSampleUs = sampleTimeUs
                            }
                            bufferInfo.size = sampleSize
                            val relativeTime = (sampleTimeUs - firstSampleUs).coerceAtLeast(0L)
                            var pts = globalVideoTimeOffsetUs + relativeTime
                            if (pts <= lastWrittenVideoPtsUs) pts = lastWrittenVideoPtsUs + 1000L
                            lastWrittenVideoPtsUs = pts
                            bufferInfo.presentationTimeUs = pts
                            bufferInfo.flags = flags
                            muxer.writeSampleData(videoMuxTrack, buffer, bufferInfo)
                            totalSamplesWritten++
                            lastSampleUs = (pts - globalVideoTimeOffsetUs).coerceAtLeast(0L)
                            extractor.advance()
                        }
                        extractor.unselectTrack(videoTrackIdx)
                        globalVideoTimeOffsetUs += (lastSampleUs + 33_333L).coerceAtLeast(clipDurationUs)
                    }

                    // Write audio track samples with monotonic PTS
                    if (audioTrackIdx >= 0 && audioMuxTrack >= 0) {
                        extractor.selectTrack(audioTrackIdx)
                        extractor.seekTo(startUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                        var firstAudioSampleUs = -1L
                        var lastAudioSampleUs = 0L

                        while (true) {
                            bufferInfo.offset = 0
                            val sampleSize = extractor.readSampleData(buffer, 0)
                            if (sampleSize < 0) break
                            val sampleTimeUs = extractor.sampleTime
                            if (sampleTimeUs > endUs) break
                            if (sampleTimeUs >= startUs) {
                                if (firstAudioSampleUs < 0) firstAudioSampleUs = sampleTimeUs
                                bufferInfo.size = sampleSize
                                val relativeTime = (sampleTimeUs - firstAudioSampleUs).coerceAtLeast(0L)
                                var pts = globalAudioTimeOffsetUs + relativeTime
                                if (pts <= lastWrittenAudioPtsUs) pts = lastWrittenAudioPtsUs + 1000L
                                lastWrittenAudioPtsUs = pts
                                bufferInfo.presentationTimeUs = pts
                                bufferInfo.flags = extractor.sampleFlags
                                muxer.writeSampleData(audioMuxTrack, buffer, bufferInfo)
                                totalSamplesWritten++
                                lastAudioSampleUs = (pts - globalAudioTimeOffsetUs).coerceAtLeast(0L)
                            }
                            extractor.advance()
                        }
                        extractor.unselectTrack(audioTrackIdx)
                        globalAudioTimeOffsetUs += (lastAudioSampleUs + 23_000L).coerceAtLeast(clipDurationUs)
                    }
                } catch (e: Throwable) {
                    hasClipErrors = true
                    Log.e(TAG, "concatVideoClips failed on clip ${clip.id}", e)
                } finally {
                    try { extractor.release() } catch (_: Throwable) {}
                }
            }

            if (totalSamplesWritten > 0) {
                try { muxer.stop() } catch (_: Throwable) {}
            }
            !hasClipErrors && totalSamplesWritten > 0 && outputFile.exists() && outputFile.length() > 0L
        } catch (e: Throwable) {
            Log.e(TAG, "concatVideoClips muxer error", e)
            false
        } finally {
            try { muxer?.release() } catch (_: Throwable) {}
        }
    }

    // ── Flash Original-Audio Extraction & Camera Remix Muxing ─────────────────

    data class FlashRemixAudioPrepared(
        val localAudioUri: Uri,
        val label: String,
        val startMs: Long,
        val durationMs: Long,
        val attachedMusic: com.chroma.studio.data.AttachedMusicSelection?
    )

    data class FlashRemixSourcePrepared(
        val localVideoUri: Uri,
        val durationMs: Long,
        val hasAudio: Boolean,
        val width: Int,
        val height: Int,
        val label: String,
        val attachedMusic: com.chroma.studio.data.AttachedMusicSelection?
    )

    private const val REMIX_CACHE_DIR = "remix_cache"
    private const val REMIX_CACHE_MAX_AGE_MS = 24L * 60L * 60L * 1000L

    private fun getRemixCacheDir(context: Context): File {
        val dir = File(context.cacheDir, REMIX_CACHE_DIR).apply { mkdirs() }
        val cutoff = System.currentTimeMillis() - REMIX_CACHE_MAX_AGE_MS
        dir.listFiles()?.forEach { child ->
            if (child.isFile && child.lastModified() < cutoff) {
                runCatching { child.delete() }
            }
        }
        return dir
    }

    private fun probeVideoHasAudioTrack(context: Context, uri: Uri): Boolean {
        val extractor = MediaExtractor()
        return try {
            configureExtractorDataSource(context, extractor, uri)
            for (i in 0 until extractor.trackCount) {
                val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) return true
            }
            false
        } catch (_: Throwable) {
            false
        } finally {
            runCatching { extractor.release() }
        }
    }

    /**
     * Downloads, caches, and probes the full source video of a [FlashVideo] for visual Remix modes
     * (Side-by-Side, Top/Bottom, Reaction PiP, Sequence After, Stitch). Works cleanly even when the
     * source video has no audio stream.
     */
    suspend fun prepareFlashRemixSource(
        context: Context,
        video: com.chroma.studio.model.FlashVideo
    ): FlashRemixSourcePrepared? = withContext(Dispatchers.IO) {
        val videoUrl = com.chroma.studio.data.normalizeMusicStreamUrl(video.videoUrl)
        if (videoUrl.isBlank()) return@withContext null

        val cacheDir = getRemixCacheDir(context)
        val cachedVideo = File(cacheDir, "remix_src_${video.id.ifBlank { videoUrl.hashCode().toString() }}.mp4")
        if (!downloadUrlToCacheFile(videoUrl, cachedVideo)) return@withContext null

        val localUri = Uri.fromFile(cachedVideo)
        val retriever = MediaMetadataRetriever()
        var width = 720
        var height = 1280
        var durationMs = video.duration
        try {
            retriever.setDataSource(cachedVideo.absolutePath)
            val rawW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 720
            val rawH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 1280
            val rot = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            if (rot == 90 || rot == 270) {
                width = rawH
                height = rawW
            } else {
                width = rawW
                height = rawH
            }
            val metaDur = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            if (metaDur > 0L) durationMs = metaDur
        } catch (_: Throwable) {
        } finally {
            runCatching { retriever.release() }
        }
        if (durationMs <= 0L) {
            durationMs = getVideoDurationMs(context, localUri).coerceAtLeast(1_000L)
        }
        val hasAudio = probeVideoHasAudioTrack(context, localUri)

        val creatorHandle = video.authorUsername.ifBlank { video.authorDisplayName.ifBlank { "creator" } }
        val attributionUser = video.remixedFromAuthorUsername?.takeIf { it.isNotBlank() } ?: creatorHandle
        val label = if (!video.musicTitle.isNullOrBlank()) {
            val artist = video.musicArtist?.takeIf { it.isNotBlank() } ?: attributionUser
            "${video.musicTitle} · $artist"
        } else {
            "Original audio · @$attributionUser"
        }

        val normalizedMusic = com.chroma.studio.data.normalizeMusicStreamUrl(video.musicAudioUrl)
        val attached = if (!video.musicTrackId.isNullOrBlank() && normalizedMusic.isNotBlank()) {
            com.chroma.studio.data.AttachedMusicSelection(
                trackId = video.musicTrackId,
                title = video.musicTitle.orEmpty(),
                artist = video.musicArtist.orEmpty(),
                album = video.musicAlbum.orEmpty(),
                coverUrl = video.musicCoverUrl.orEmpty(),
                audioUrl = normalizedMusic,
                startSec = video.musicStartSec,
                durationSec = video.musicDurationSec.coerceAtLeast(5),
                totalTrackSec = (durationMs / 1000L).toInt().coerceAtLeast(video.musicDurationSec),
                showLyricsSticker = video.musicShowLyrics,
                mixedInVideo = true
            )
        } else null

        FlashRemixSourcePrepared(
            localVideoUri = localUri,
            durationMs = durationMs,
            hasAudio = hasAudio,
            width = width,
            height = height,
            label = label,
            attachedMusic = attached
        )
    }

    private fun configureExtractorDataSource(context: Context, extractor: MediaExtractor, uri: Uri) {
        if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
            extractor.setDataSource(uri.path!!)
        } else {
            try {
                context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                    extractor.setDataSource(pfd.fileDescriptor)
                } ?: extractor.setDataSource(context, uri, null)
            } catch (_: Throwable) {
                extractor.setDataSource(context, uri, null)
            }
        }
    }

    private fun readVideoRotationDegrees(context: Context, uri: Uri, format: MediaFormat): Int {
        val fromFormat = runCatching {
            if (format.containsKey(MediaFormat.KEY_ROTATION)) format.getInteger(MediaFormat.KEY_ROTATION) else -1
        }.getOrDefault(-1)
        if (fromFormat >= 0) return fromFormat
        val retriever = MediaMetadataRetriever()
        return try {
            if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                retriever.setDataSource(uri.path)
            } else {
                retriever.setDataSource(context, uri)
            }
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
        } catch (_: Throwable) {
            0
        } finally {
            try { retriever.release() } catch (_: Throwable) {}
        }
    }

    private suspend fun downloadUrlToCacheFile(url: String, destFile: File): Boolean = withContext(Dispatchers.IO) {
        if (destFile.exists() && destFile.length() > 2048L) return@withContext true
        try {
            val client = okhttp3.OkHttpClient.Builder()
                .connectTimeout(25, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
                .build()
            val req = okhttp3.Request.Builder().url(url).build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body
                if (!resp.isSuccessful || body == null) return@withContext false
                val tmp = File(destFile.parentFile, "${destFile.name}.part")
                body.byteStream().use { input ->
                    FileOutputStream(tmp).use { output -> input.copyTo(output) }
                }
                if (tmp.exists() && tmp.length() > 0L) {
                    if (destFile.exists()) destFile.delete()
                    tmp.renameTo(destFile)
                } else {
                    tmp.delete()
                    false
                }
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.w(TAG, "downloadUrlToCacheFile failed for $url", e)
            false
        }
    }

    /**
     * Extracts the audio track from [videoUri] into an `.m4a` [outputFile].
     * Uses fast native MediaExtractor + MediaMuxer for AAC audio, with FFmpeg transcode fallback.
     * Returns [outputFile] or `null` if the video contains no audio stream.
     */
    suspend fun extractAudioTrack(
        context: Context,
        videoUri: Uri,
        outputFile: File
    ): File? = withContext(Dispatchers.IO) {
        var extractor: MediaExtractor? = null
        var muxer: MediaMuxer? = null
        try {
            if (outputFile.exists()) outputFile.delete()
            extractor = MediaExtractor()
            configureExtractorDataSource(context, extractor, videoUri)
            var audioIdx = -1
            var audioFormat: MediaFormat? = null
            var audioMime = ""
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioIdx = i
                    audioFormat = fmt
                    audioMime = mime
                    break
                }
            }
            if (audioIdx < 0 || audioFormat == null) return@withContext null

            if (audioMime.equals("audio/mp4a-latm", ignoreCase = true)) {
                muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                val muxAudioTrack = muxer.addTrack(audioFormat)
                muxer.start()
                extractor.selectTrack(audioIdx)
                val buffer = ByteBuffer.allocate(512 * 1024)
                val info = MediaCodec.BufferInfo()
                var firstPts = -1L
                var lastPts = -1L
                var written = 0
                while (true) {
                    info.offset = 0
                    val size = extractor.readSampleData(buffer, 0)
                    if (size < 0) break
                    val sampleUs = extractor.sampleTime
                    if (firstPts < 0L) firstPts = sampleUs
                    var pts = (sampleUs - firstPts).coerceAtLeast(0L)
                    if (pts <= lastPts) pts = lastPts + 1000L
                    lastPts = pts
                    info.size = size
                    info.presentationTimeUs = pts
                    info.flags = extractor.sampleFlags
                    muxer.writeSampleData(muxAudioTrack, buffer, info)
                    written++
                    extractor.advance()
                }
                muxer.stop()
                if (written > 0 && outputFile.exists() && outputFile.length() > 256L) {
                    return@withContext outputFile
                }
            }
        } catch (e: Throwable) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.w(TAG, "Fast MediaMuxer audio extraction failed, trying FFmpeg fallback", e)
        } finally {
            try { extractor?.release() } catch (_: Throwable) {}
            try { muxer?.release() } catch (_: Throwable) {}
        }

        // FFmpeg transcode fallback for non-AAC audio streams
        val localInPath = if (videoUri.scheme == "file") videoUri.path else null
        if (localInPath.isNullOrBlank()) return@withContext null
        try {
            if (outputFile.exists()) outputFile.delete()
            val cmd = arrayOf(
                "ffmpeg", "-y",
                "-i", localInPath,
                "-vn",
                "-c:a", "aac",
                "-b:a", "192k",
                "-movflags", "+faststart",
                outputFile.absolutePath
            )
            val rc = io.microshow.rxffmpeg.RxFFmpegInvoke.getInstance().runCommand(cmd, null)
            if (rc == 0 && outputFile.exists() && outputFile.length() > 256L) {
                outputFile
            } else {
                try { outputFile.delete() } catch (_: Throwable) {}
                null
            }
        } catch (e: Throwable) {
            Log.w(TAG, "FFmpeg extractAudioTrack failed", e)
            try { outputFile.delete() } catch (_: Throwable) {}
            null
        }
    }

    /**
     * Replaces/attaches [audioUri] (starting at [audioStartMs], looping if shorter than video)
     * onto the camera-recorded [videoFile], writing the clean output to [outputFile].
     */
    suspend fun muxVideoWithExternalAudio(
        context: Context,
        videoFile: File,
        audioUri: Uri,
        audioStartMs: Long = 0L,
        outputFile: File
    ): File? = withContext(Dispatchers.IO) {
        if (!videoFile.exists() || videoFile.length() <= 0L) return@withContext null
        val videoUri = Uri.fromFile(videoFile)

        // Fast native MediaExtractor + MediaMuxer path when external audio is AAC-in-MP4/M4A
        var vidExt: MediaExtractor? = null
        var audExt: MediaExtractor? = null
        var muxer: MediaMuxer? = null
        try {
            vidExt = MediaExtractor()
            configureExtractorDataSource(context, vidExt, videoUri)
            var vidIdx = -1
            var vidFmt: MediaFormat? = null
            for (i in 0 until vidExt.trackCount) {
                val fmt = vidExt.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("video/")) {
                    vidIdx = i
                    vidFmt = fmt
                    break
                }
            }

            audExt = MediaExtractor()
            configureExtractorDataSource(context, audExt, audioUri)
            var audIdx = -1
            var audFmt: MediaFormat? = null
            var audMime = ""
            for (i in 0 until audExt.trackCount) {
                val fmt = audExt.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audIdx = i
                    audFmt = fmt
                    audMime = mime
                    break
                }
            }

            if (vidIdx >= 0 && vidFmt != null && audIdx >= 0 && audFmt != null &&
                audMime.equals("audio/mp4a-latm", ignoreCase = true)
            ) {
                if (outputFile.exists()) outputFile.delete()
                muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                val rotation = readVideoRotationDegrees(context, videoUri, vidFmt)
                if (rotation != 0) muxer.setOrientationHint(rotation)

                val muxVidTrack = muxer.addTrack(vidFmt)
                val muxAudTrack = muxer.addTrack(audFmt)
                muxer.start()

                val buffer = ByteBuffer.allocate(1024 * 1024)
                val info = MediaCodec.BufferInfo()

                // 1. Copy all video frames verbatim and record total video span
                vidExt.selectTrack(vidIdx)
                var firstVidUs = -1L
                var lastVidPts = -1L
                var seenSync = false
                while (true) {
                    info.offset = 0
                    val size = vidExt.readSampleData(buffer, 0)
                    if (size < 0) break
                    val flags = vidExt.sampleFlags
                    if (!seenSync) {
                        if ((flags and MediaExtractor.SAMPLE_FLAG_SYNC) == 0) {
                            vidExt.advance()
                            continue
                        }
                        seenSync = true
                        firstVidUs = vidExt.sampleTime
                    }
                    var pts = (vidExt.sampleTime - firstVidUs).coerceAtLeast(0L)
                    if (pts <= lastVidPts) pts = lastVidPts + 1000L
                    lastVidPts = pts
                    info.size = size
                    info.presentationTimeUs = pts
                    info.flags = flags
                    muxer.writeSampleData(muxVidTrack, buffer, info)
                    vidExt.advance()
                }
                val totalVideoUs = (lastVidPts + 33_333L).coerceAtLeast(100_000L)

                // 2. Copy external audio frames starting at audioStartMs, looping cleanly to fill totalVideoUs
                val startUs = (audioStartMs * 1000L).coerceAtLeast(0L)
                audExt.selectTrack(audIdx)
                var lastAudPts = -1L
                var loopBasePts = 0L
                var safetyLoops = 0
                while (loopBasePts < totalVideoUs && safetyLoops < 20) {
                    audExt.seekTo(startUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                    var loopFirstUs = -1L
                    var loopLastRelativeUs = 0L
                    var samplesThisPass = 0
                    while (true) {
                        info.offset = 0
                        val size = audExt.readSampleData(buffer, 0)
                        if (size < 0) break
                        val sTime = audExt.sampleTime
                        if (loopFirstUs < 0L) loopFirstUs = sTime
                        val relUs = (sTime - loopFirstUs).coerceAtLeast(0L)
                        var pts = loopBasePts + relUs
                        if (pts >= totalVideoUs) break
                        if (pts <= lastAudPts) pts = lastAudPts + 1000L
                        lastAudPts = pts
                        info.size = size
                        info.presentationTimeUs = pts
                        info.flags = audExt.sampleFlags
                        muxer.writeSampleData(muxAudTrack, buffer, info)
                        loopLastRelativeUs = relUs
                        samplesThisPass++
                        audExt.advance()
                    }
                    if (samplesThisPass == 0) break
                    loopBasePts += (loopLastRelativeUs + 23_000L).coerceAtLeast(23_000L)
                    safetyLoops++
                }

                muxer.stop()
                if (outputFile.exists() && outputFile.length() > 1024L) {
                    return@withContext outputFile
                }
            }
        } catch (e: Throwable) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.w(TAG, "Fast MediaMuxer audio mux failed, falling back to FFmpeg", e)
        } finally {
            try { vidExt?.release() } catch (_: Throwable) {}
            try { audExt?.release() } catch (_: Throwable) {}
            try { muxer?.release() } catch (_: Throwable) {}
        }

        // FFmpeg fallback (handles .mp3/.ogg/.wav music files seamlessly)
        val audioPath = audioUri.path
        if (audioPath.isNullOrBlank()) return@withContext null
        try {
            if (outputFile.exists()) outputFile.delete()
            val startSecStr = String.format(java.util.Locale.US, "%.2f", (audioStartMs / 1000f).coerceAtLeast(0f))
            val cmd = arrayOf(
                "ffmpeg", "-y",
                "-i", videoFile.absolutePath,
                "-ss", startSecStr,
                "-stream_loop", "-1",
                "-i", audioPath,
                "-map", "0:v:0",
                "-map", "1:a:0",
                "-c:v", "copy",
                "-c:a", "aac",
                "-b:a", "192k",
                "-shortest",
                "-movflags", "+faststart",
                outputFile.absolutePath
            )
            val rc = io.microshow.rxffmpeg.RxFFmpegInvoke.getInstance().runCommand(cmd, null)
            if (rc == 0 && outputFile.exists() && outputFile.length() > 1024L) {
                outputFile
            } else {
                try { outputFile.delete() } catch (_: Throwable) {}
                null
            }
        } catch (e: Throwable) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.e(TAG, "FFmpeg muxVideoWithExternalAudio failed", e)
            try { outputFile.delete() } catch (_: Throwable) {}
            null
        }
    }

    /**
     * Downloads and prepares the audio of a source [FlashVideo] for in-app Camera Remix:
     * - If the Flash uses a separate unmixed music track, caches that audio file directly.
     * - Otherwise downloads the source Flash video and extracts its exact Original Audio track.
     */
    suspend fun prepareFlashRemixAudio(
        context: Context,
        video: com.chroma.studio.model.FlashVideo
    ): FlashRemixAudioPrepared? = withContext(Dispatchers.IO) {
        val creatorHandle = video.authorUsername.ifBlank { video.authorDisplayName.ifBlank { "creator" } }
        val normalizedMusic = com.chroma.studio.data.normalizeMusicStreamUrl(video.musicAudioUrl)

        if (!video.musicMixedInVideo && normalizedMusic.isNotBlank()) {
            val ext = when {
                normalizedMusic.contains(".mp3", ignoreCase = true) -> "mp3"
                normalizedMusic.contains(".wav", ignoreCase = true) -> "wav"
                else -> "m4a"
            }
            val cachedAudio = File(context.cacheDir, "remix_music_${video.id}.$ext")
            val ok = downloadUrlToCacheFile(normalizedMusic, cachedAudio)
            if (!ok) return@withContext null

            val durMs = getVideoDurationMs(context, Uri.fromFile(cachedAudio))
            val startMs = (video.musicStartSec * 1000L).coerceAtLeast(0L)
            val label = if (!video.musicTitle.isNullOrBlank()) {
                val artist = video.musicArtist?.takeIf { it.isNotBlank() } ?: "Chroma Music"
                "${video.musicTitle} · $artist"
            } else {
                "Original audio · @$creatorHandle"
            }
            val attached = if (!video.musicTrackId.isNullOrBlank() || !video.musicTitle.isNullOrBlank()) {
                com.chroma.studio.data.AttachedMusicSelection(
                    trackId = video.musicTrackId.orEmpty(),
                    title = video.musicTitle.orEmpty().ifBlank { "Original audio" },
                    artist = video.musicArtist.orEmpty().ifBlank { "@$creatorHandle" },
                    album = video.musicAlbum.orEmpty(),
                    coverUrl = video.musicCoverUrl.orEmpty(),
                    audioUrl = normalizedMusic,
                    startSec = video.musicStartSec,
                    durationSec = video.musicDurationSec.coerceAtLeast(5),
                    totalTrackSec = (durMs / 1000L).toInt().coerceAtLeast(video.musicDurationSec),
                    showLyricsSticker = video.musicShowLyrics,
                    mixedInVideo = true
                )
            } else null

            return@withContext FlashRemixAudioPrepared(
                localAudioUri = Uri.fromFile(cachedAudio),
                label = label,
                startMs = startMs,
                durationMs = durMs,
                attachedMusic = attached
            )
        }

        val videoUrl = com.chroma.studio.data.normalizeMusicStreamUrl(video.videoUrl)
        if (videoUrl.isBlank()) return@withContext null
        val cacheKey = video.id.ifBlank { videoUrl.hashCode().toString() }
        val cachedVideo = File(getRemixCacheDir(context), "remix_src_$cacheKey.mp4")
        if (!downloadUrlToCacheFile(videoUrl, cachedVideo)) return@withContext null

        val extractedAudio = File(getRemixCacheDir(context), "remix_orig_$cacheKey.m4a")
        val audioFile = if (extractedAudio.exists() && extractedAudio.length() > 512L) {
            extractedAudio
        } else {
            extractAudioTrack(context, Uri.fromFile(cachedVideo), extractedAudio)
        } ?: return@withContext null

        val durMs = getVideoDurationMs(context, Uri.fromFile(audioFile))
        val attributionUser = video.remixedFromAuthorUsername?.takeIf { it.isNotBlank() } ?: creatorHandle
        val label = if (!video.musicTitle.isNullOrBlank()) {
            val artist = video.musicArtist?.takeIf { it.isNotBlank() } ?: attributionUser
            "${video.musicTitle} · $artist"
        } else {
            "Original audio · @$attributionUser"
        }
        val attached = if (!video.musicTrackId.isNullOrBlank() && normalizedMusic.isNotBlank()) {
            com.chroma.studio.data.AttachedMusicSelection(
                trackId = video.musicTrackId,
                title = video.musicTitle.orEmpty(),
                artist = video.musicArtist.orEmpty(),
                album = video.musicAlbum.orEmpty(),
                coverUrl = video.musicCoverUrl.orEmpty(),
                audioUrl = normalizedMusic,
                startSec = video.musicStartSec,
                durationSec = video.musicDurationSec.coerceAtLeast(5),
                totalTrackSec = (durMs / 1000L).toInt().coerceAtLeast(video.musicDurationSec),
                showLyricsSticker = video.musicShowLyrics,
                mixedInVideo = true
            )
        } else null

        FlashRemixAudioPrepared(
            localAudioUri = Uri.fromFile(audioFile),
            label = label,
            startMs = 0L,
            durationMs = durMs,
            attachedMusic = attached
        )
    }

    /**
     * Stamps an `"Oscellion • @username"` attribution watermark badge onto downloaded Flash videos
     * via PNG overlay when the downloader is not the creator (`!isOwner`), falling back safely
     * to [sourceFile] if FFmpeg cannot re-encode on a device.
     */
    suspend fun applyDownloadWatermarkIfNeeded(
        context: Context,
        sourceFile: File,
        creatorUsername: String,
        isOwner: Boolean
    ): File = withContext(Dispatchers.IO) {
        if (isOwner || creatorUsername.isBlank() || !sourceFile.exists() || sourceFile.length() == 0L) {
            return@withContext sourceFile
        }
        val wmPng = File(context.cacheDir, "wm_badge_${System.currentTimeMillis()}.png")
        val outMp4 = File(context.cacheDir, "flash_wm_${System.currentTimeMillis()}.mp4")
        return@withContext try {
            val retriever = MediaMetadataRetriever()
            val width = try {
                retriever.setDataSource(sourceFile.absolutePath)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 720
            } catch (_: Throwable) {
                720
            } finally {
                runCatching { retriever.release() }
            }

            GreenScreenSelfieSegmenter.createWatermarkBadgePng(creatorUsername, width, wmPng)
                ?: return@withContext sourceFile

            val hasAudio = try {
                val ext = MediaExtractor()
                ext.setDataSource(sourceFile.absolutePath)
                var audioFound = false
                for (i in 0 until ext.trackCount) {
                    val mime = ext.getTrackFormat(i).getString(MediaFormat.KEY_MIME).orEmpty()
                    if (mime.startsWith("audio/")) {
                        audioFound = true
                        break
                    }
                }
                ext.release()
                audioFound
            } catch (_: Throwable) {
                true
            }

            val filterComplex = FcpRemixFilterGraphBuilder.buildWatermarkOverlayFilter(
                videoStream = "[0:v]",
                watermarkInputIndex = 1,
                marginPx = 24,
                isBottomRight = true,
                outputLabel = "[v_wm]"
            )
            val cmd = mutableListOf(
                "ffmpeg", "-y",
                "-i", sourceFile.absolutePath,
                "-i", wmPng.absolutePath,
                "-filter_complex", filterComplex,
                "-map", "[v_wm]"
            )
            if (hasAudio) {
                cmd.addAll(listOf("-map", "0:a?", "-c:a", "copy"))
            } else {
                cmd.add("-an")
            }
            cmd.addAll(listOf("-c:v", "libx264", "-preset", "ultrafast", "-crf", "22", "-movflags", "+faststart", outMp4.absolutePath))

            val rc = io.microshow.rxffmpeg.RxFFmpegInvoke.getInstance().runCommand(cmd.toTypedArray(), null)
            if (rc == 0 && outMp4.exists() && outMp4.length() > 1024L) {
                outMp4
            } else {
                runCatching { outMp4.delete() }
                sourceFile
            }
        } catch (t: Throwable) {
            Log.w(TAG, "applyDownloadWatermarkIfNeeded failed, returning unwatermarked source", t)
            runCatching { outMp4.delete() }
            sourceFile
        } finally {
            runCatching { wmPng.delete() }
        }
    }
}
