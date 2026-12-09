package com.chroma.studio.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.media.MediaMetadataRetriever
import android.util.Log
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import kotlin.coroutines.resume
import kotlin.math.roundToInt

/**
 * On-device ML Kit Selfie Segmentation & Export Watermark renderer.
 * Produces grayscale alpha masks (`alphamerge` compatible) for Green-Screen Remix
 * and transparent PNG attribution badges ("Oscellion • @username") for Flash downloads.
 */
object GreenScreenSelfieSegmenter {
    private const val TAG = "GreenScreenSegmenter"

    private val segmenter by lazy {
        val options = SelfieSegmenterOptions.Builder()
            .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
            .build()
        Segmentation.getClient(options)
    }

    /**
     * Generates a smoothed grayscale alpha-mask PNG from a representative creator video frame
     * (or returns a soft studio portrait vignette mask if no selfie subject is detected)
     * so FFmpeg `alphamerge` can isolate the creator over the original Flash backdrop.
     */
    suspend fun createCreatorCutoutMaskPng(
        context: Context,
        creatorVideoFile: File,
        maskWidth: Int,
        maskHeight: Int,
        outFile: File
    ): File? = withContext(Dispatchers.Default) {
        val safeW = FcpRemixFilterGraphBuilder.roundEven(maskWidth.coerceAtLeast(64))
        val safeH = FcpRemixFilterGraphBuilder.roundEven(maskHeight.coerceAtLeast(64))

        val finalMask = buildCutoutBitmap(
            mediaFile = creatorVideoFile,
            targetW = safeW,
            targetH = safeH,
            alphaOnlyForCompose = false
        )
        try {
            FileOutputStream(outFile).use { fos ->
                finalMask.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            outFile
        } catch (e: Exception) {
            Log.e(TAG, "Failed writing green-screen mask PNG", e)
            null
        } finally {
            runCatching { finalMask.recycle() }
        }
    }

    /**
     * Produces an ARGB alpha-channel cutout mask [Bitmap] (`A` = foreground matte, RGB = white)
     * suitable for Compose `BlendMode.DstIn` live preview masking on a `TextureView`.
     */
    suspend fun createPreviewAlphaMaskBitmap(
        mediaFile: File,
        maskWidth: Int,
        maskHeight: Int
    ): Bitmap? = withContext(Dispatchers.Default) {
        val safeW = FcpRemixFilterGraphBuilder.roundEven(maskWidth.coerceIn(64, 540))
        val safeH = FcpRemixFilterGraphBuilder.roundEven(maskHeight.coerceIn(64, 960))
        runCatching {
            buildCutoutBitmap(
                mediaFile = mediaFile,
                targetW = safeW,
                targetH = safeH,
                alphaOnlyForCompose = true
            )
        }.onFailure {
            Log.w(TAG, "createPreviewAlphaMaskBitmap failed", it)
        }.getOrNull()
    }

    private suspend fun buildCutoutBitmap(
        mediaFile: File,
        targetW: Int,
        targetH: Int,
        alphaOnlyForCompose: Boolean
    ): Bitmap {
        val sampleFrame = extractCenterFrame(mediaFile)
        val croppedFrame = if (sampleFrame != null) {
            centerCropToTargetAspect(sampleFrame, targetW, targetH).also { cropped ->
                if (cropped !== sampleFrame) runCatching { sampleFrame.recycle() }
            }
        } else null

        val maskBitmap = if (croppedFrame != null) {
            runCatching { segmentFrameToMask(croppedFrame, targetW, targetH, alphaOnlyForCompose) }
                .onFailure { Log.w(TAG, "Selfie segmentation failed, using soft portrait mask", it) }
                .getOrNull()
                .also { runCatching { croppedFrame.recycle() } }
        } else null

        return maskBitmap ?: createSoftPortraitFallbackMask(targetW, targetH, alphaOnlyForCompose)
    }

    private fun extractCenterFrame(videoFile: File): Bitmap? {
        if (!videoFile.exists() || videoFile.length() <= 0L) return null
        val retriever = MediaMetadataRetriever()
        val fromVideo = try {
            retriever.setDataSource(videoFile.absolutePath)
            val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 1_000L
            val targetUs = (durMs / 2L).coerceAtLeast(100L) * 1000L
            retriever.getFrameAtTime(targetUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.getFrameAtTime(0L)
        } catch (e: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
        if (fromVideo != null) return fromVideo
        // Fallback when creator reply starts with a prepared JPEG/PNG photo clip
        return runCatching { BitmapFactory.decodeFile(videoFile.absolutePath) }.getOrNull()
    }

    /**
     * Center-crops [src] to match `[targetW]:[targetH]` aspect ratio before ML Kit segmentation,
     * mirroring FFmpeg `scale=W:H:force_original_aspect_ratio=increase,crop=W:H`.
     */
    private fun centerCropToTargetAspect(src: Bitmap, targetW: Int, targetH: Int): Bitmap {
        val sw = src.width
        val sh = src.height
        if (sw <= 0 || sh <= 0 || targetW <= 0 || targetH <= 0) return src
        val targetAspect = targetW.toFloat() / targetH.toFloat()
        val srcAspect = sw.toFloat() / sh.toFloat()
        if (kotlin.math.abs(srcAspect - targetAspect) < 0.015f) return src
        return if (srcAspect > targetAspect) {
            val cropW = (sh * targetAspect).roundToInt().coerceIn(1, sw)
            val x = ((sw - cropW) / 2).coerceAtLeast(0)
            Bitmap.createBitmap(src, x, 0, cropW, sh)
        } else {
            val cropH = (sw / targetAspect).roundToInt().coerceIn(1, sh)
            val y = ((sh - cropH) / 2).coerceAtLeast(0)
            Bitmap.createBitmap(src, 0, y, sw, cropH)
        }
    }

    private suspend fun segmentFrameToMask(
        frame: Bitmap,
        targetW: Int,
        targetH: Int,
        alphaOnlyForCompose: Boolean
    ): Bitmap? {
        val inputImage = InputImage.fromBitmap(frame, 0)
        val mask = suspendCancellableCoroutine<com.google.mlkit.vision.segmentation.SegmentationMask?> { cont ->
            segmenter.process(inputImage)
                .addOnSuccessListener { segMask ->
                    if (cont.isActive) cont.resume(segMask)
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(null)
                }
        } ?: return null

        val mWidth = mask.width
        val mHeight = mask.height
        if (mWidth <= 0 || mHeight <= 0) return null

        val buffer: ByteBuffer = mask.buffer
        buffer.rewind()
        val pixels = IntArray(mWidth * mHeight)
        var foregroundHits = 0
        for (i in pixels.indices) {
            val confidence = buffer.float.coerceIn(0f, 1f)
            // Soft feathering threshold around 0.35..0.70 avoids jagged cutouts
            val alphaFloat = ((confidence - 0.35f) / 0.35f).coerceIn(0f, 1f)
            if (alphaFloat > 0.5f) foregroundHits++
            val gray = (alphaFloat * 255f).roundToInt().coerceIn(0, 255)
            pixels[i] = if (alphaOnlyForCompose) {
                Color.argb(gray, 255, 255, 255)
            } else {
                Color.rgb(gray, gray, gray)
            }
        }
        if (foregroundHits < (pixels.size * 0.03f)) {
            return null
        }

        val rawMask = Bitmap.createBitmap(pixels, mWidth, mHeight, Bitmap.Config.ARGB_8888)
        return if (mWidth == targetW && mHeight == targetH) {
            rawMask
        } else {
            val scaled = Bitmap.createScaledBitmap(rawMask, targetW, targetH, true)
            rawMask.recycle()
            scaled
        }
    }

    private fun createSoftPortraitFallbackMask(
        width: Int,
        height: Int,
        alphaOnlyForCompose: Boolean
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(if (alphaOnlyForCompose) Color.TRANSPARENT else Color.BLACK)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        val marginX = width * 0.14f
        val marginY = height * 0.08f
        val rect = RectF(marginX, marginY, width - marginX, height - marginY)
        canvas.drawRoundRect(rect, width * 0.35f, width * 0.35f, paint)
        return bmp
    }

    /**
     * Renders a crisp, translucent attribution pill badge PNG ("Oscellion • @username")
     * sized proportionally to [videoWidth] so downloaded Flash videos burn attribution
     * cleanly via FFmpeg overlay without requiring `libfreetype` fonts.
     */
    fun createWatermarkBadgePng(
        username: String,
        videoWidth: Int,
        outFile: File
    ): Pair<Int, Int>? {
        val label = FcpRemixFilterGraphBuilder.attributionWatermarkText(username)
        val safeVideoW = videoWidth.coerceIn(360, 2160)
        val fontSize = (safeVideoW * 0.032f).coerceIn(16f, 44f)
        val padH = (fontSize * 0.85f).roundToInt()
        val padV = (fontSize * 0.45f).roundToInt()

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = fontSize
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            setShadowLayer(4f, 0f, 2f, Color.argb(180, 0, 0, 0))
        }
        val textW = textPaint.measureText(label)
        val fm = textPaint.fontMetrics
        val textH = (fm.descent - fm.ascent)

        val badgeW = FcpRemixFilterGraphBuilder.roundEven((textW + padH * 2).roundToInt().coerceAtLeast(120))
        val badgeH = FcpRemixFilterGraphBuilder.roundEven((textH + padV * 2).roundToInt().coerceAtLeast(36))

        val bmp = Bitmap.createBitmap(badgeW, badgeH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(140, 12, 14, 18)
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(80, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        val rect = RectF(1f, 1f, badgeW - 1f, badgeH - 1f)
        val radius = badgeH / 2f
        canvas.drawRoundRect(rect, radius, radius, bgPaint)
        canvas.drawRoundRect(rect, radius, radius, borderPaint)

        val baseline = padV - fm.ascent
        canvas.drawText(label, padH.toFloat(), baseline, textPaint)

        return try {
            FileOutputStream(outFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            badgeW to badgeH
        } catch (e: Exception) {
            Log.e(TAG, "Failed writing watermark PNG", e)
            null
        } finally {
            runCatching { bmp.recycle() }
        }
    }
}
