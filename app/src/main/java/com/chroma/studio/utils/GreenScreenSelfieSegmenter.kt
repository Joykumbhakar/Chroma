package com.chroma.studio.utils

import android.content.Context
import android.graphics.Bitmap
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

        val sampleFrame = extractCenterFrame(creatorVideoFile)
        val maskBitmap = if (sampleFrame != null) {
            runCatching { segmentFrameToMask(sampleFrame, safeW, safeH) }
                .onFailure { Log.w(TAG, "Selfie segmentation failed, using soft portrait mask", it) }
                .getOrNull()
                ?.also { runCatching { sampleFrame.recycle() } }
        } else null

        val finalMask = maskBitmap ?: createSoftPortraitFallbackMask(safeW, safeH)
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

    private fun extractCenterFrame(videoFile: File): Bitmap? {
        if (!videoFile.exists() || videoFile.length() <= 0L) return null
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(videoFile.absolutePath)
            val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 1_000L
            val targetUs = (durMs / 2L).coerceAtLeast(100L) * 1000L
            retriever.getFrameAtTime(targetUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.getFrameAtTime(0L)
        } catch (e: Exception) {
            Log.w(TAG, "Could not extract frame from ${videoFile.name}", e)
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private suspend fun segmentFrameToMask(
        frame: Bitmap,
        targetW: Int,
        targetH: Int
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
            // Soft feathering threshold around 0.42..0.72 avoids jagged cutouts
            val alphaFloat = ((confidence - 0.35f) / 0.35f).coerceIn(0f, 1f)
            if (alphaFloat > 0.5f) foregroundHits++
            val gray = (alphaFloat * 255f).roundToInt().coerceIn(0, 255)
            pixels[i] = Color.rgb(gray, gray, gray)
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

    private fun createSoftPortraitFallbackMask(width: Int, height: Int): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.BLACK)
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
