package com.chroma.studio.data

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.chroma.studio.model.FlashMediaType
import com.chroma.studio.utils.VideoProcessor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.UUID
import java.util.concurrent.TimeUnit

data class PendingOfflineFlashPayload(
    val id: String = UUID.randomUUID().toString(),
    val mediaUriString: String,
    val mediaType: String = FlashMediaType.VIDEO.name,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 0L,
    val caption: String = "",
    val hashtags: List<String> = emptyList(),
    val mentions: List<String> = emptyList(),
    val remixedFromPostId: String? = null,
    val remixedFromAuthorId: String? = null,
    val remixedFromAuthorUsername: String? = null,
    val remixedFromVideoUrl: String? = null,
    val remixMode: String? = null,
    val stitchTrimStartMs: Long = 0L,
    val stitchTrimEndMs: Long = 0L,
    val hideLikesCount: Boolean = false,
    val turnOffComments: Boolean = false,
    val turnOffRemix: Boolean = false,
    val allowVisualRemix: Boolean = true,
    val allowAudioRemix: Boolean = true,
    val allowStitch: Boolean = true,
    val audienceVisibility: String = "public",
    val allowedViewerIds: List<String> = emptyList(),
    val location: String = "",
    val captionsJson: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)

/**
 * Persists failed/offline Flash upload jobs safely and schedules [OfflinePublishWorker]
 * via WorkManager with [NetworkType.CONNECTED] and exponential backoff.
 */
object OfflinePublishQueueManager {
    private const val PREFS_NAME = "offline_publish_queue_v1"
    private const val KEY_ITEMS = "pending_items_json"
    private const val UNIQUE_WORK_NAME = "oscellion_offline_publish_queue"

    private val _pendingCount = MutableStateFlow(0)
    val pendingCount: StateFlow<Int> = _pendingCount.asStateFlow()

    fun isLikelyNetworkFailure(t: Throwable): Boolean {
        if (t is IOException || t is UnknownHostException || t is SocketTimeoutException) return true
        val msg = t.message?.lowercase().orEmpty()
        return msg.contains("unable to resolve") ||
            msg.contains("network") ||
            msg.contains("timeout") ||
            msg.contains("timed out") ||
            msg.contains("connection") ||
            msg.contains("offline") ||
            msg.contains("unavailable")
    }

    @Synchronized
    fun enqueueFlashPublish(context: Context, payload: PendingOfflineFlashPayload) {
        val current = loadQueue(context).toMutableList()
        if (current.none { it.mediaUriString == payload.mediaUriString && it.caption == payload.caption }) {
            current.add(payload)
            saveQueue(context, current)
        }
        scheduleWorker(context)
    }

    @Synchronized
    fun loadQueue(context: Context): List<PendingOfflineFlashPayload> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_ITEMS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val uriStr = o.optString("mediaUriString", "")
                    if (uriStr.isBlank()) continue
                    add(
                        PendingOfflineFlashPayload(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            mediaUriString = uriStr,
                            mediaType = o.optString("mediaType", FlashMediaType.VIDEO.name),
                            trimStartMs = o.optLong("trimStartMs", 0L),
                            trimEndMs = o.optLong("trimEndMs", 0L),
                            caption = o.optString("caption", ""),
                            hashtags = o.optJSONArray("hashtags").toStringList(),
                            mentions = o.optJSONArray("mentions").toStringList(),
                            remixedFromPostId = o.optString("remixedFromPostId").takeIf { it.isNotBlank() },
                            remixedFromAuthorId = o.optString("remixedFromAuthorId").takeIf { it.isNotBlank() },
                            remixedFromAuthorUsername = o.optString("remixedFromAuthorUsername").takeIf { it.isNotBlank() },
                            remixedFromVideoUrl = o.optString("remixedFromVideoUrl").takeIf { it.isNotBlank() },
                            remixMode = o.optString("remixMode").takeIf { it.isNotBlank() },
                            stitchTrimStartMs = o.optLong("stitchTrimStartMs", 0L),
                            stitchTrimEndMs = o.optLong("stitchTrimEndMs", 0L),
                            hideLikesCount = o.optBoolean("hideLikesCount", false),
                            turnOffComments = o.optBoolean("turnOffComments", false),
                            turnOffRemix = o.optBoolean("turnOffRemix", false),
                            allowVisualRemix = o.optBoolean("allowVisualRemix", true),
                            allowAudioRemix = o.optBoolean("allowAudioRemix", true),
                            allowStitch = o.optBoolean("allowStitch", true),
                            audienceVisibility = o.optString("audienceVisibility", "public"),
                            allowedViewerIds = o.optJSONArray("allowedViewerIds").toStringList(),
                            location = o.optString("location", ""),
                            captionsJson = o.optString("captionsJson", ""),
                            createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis())
                        )
                    )
                }
            }.also { _pendingCount.value = it.size }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    @Synchronized
    fun removeById(context: Context, itemId: String) {
        val next = loadQueue(context).filterNot { it.id == itemId }
        saveQueue(context, next)
    }

    private fun saveQueue(context: Context, items: List<PendingOfflineFlashPayload>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("mediaUriString", item.mediaUriString)
                    put("mediaType", item.mediaType)
                    put("trimStartMs", item.trimStartMs)
                    put("trimEndMs", item.trimEndMs)
                    put("caption", item.caption)
                    put("hashtags", JSONArray(item.hashtags))
                    put("mentions", JSONArray(item.mentions))
                    put("remixedFromPostId", item.remixedFromPostId.orEmpty())
                    put("remixedFromAuthorId", item.remixedFromAuthorId.orEmpty())
                    put("remixedFromAuthorUsername", item.remixedFromAuthorUsername.orEmpty())
                    put("remixedFromVideoUrl", item.remixedFromVideoUrl.orEmpty())
                    put("remixMode", item.remixMode.orEmpty())
                    put("stitchTrimStartMs", item.stitchTrimStartMs)
                    put("stitchTrimEndMs", item.stitchTrimEndMs)
                    put("hideLikesCount", item.hideLikesCount)
                    put("turnOffComments", item.turnOffComments)
                    put("turnOffRemix", item.turnOffRemix)
                    put("allowVisualRemix", item.allowVisualRemix)
                    put("allowAudioRemix", item.allowAudioRemix)
                    put("allowStitch", item.allowStitch)
                    put("audienceVisibility", item.audienceVisibility)
                    put("allowedViewerIds", JSONArray(item.allowedViewerIds))
                    put("location", item.location)
                    put("captionsJson", item.captionsJson)
                    put("createdAtMs", item.createdAtMs)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ITEMS, arr.toString())
            .apply()
        _pendingCount.value = items.size
    }

    fun scheduleWorker(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val req = OneTimeWorkRequestBuilder<OfflinePublishWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30L, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork(UNIQUE_WORK_NAME, ExistingWorkPolicy.KEEP, req)
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) {
                optString(i, "").takeIf { it.isNotBlank() }?.let(::add)
            }
        }
    }
}

class OfflinePublishWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val pending = OfflinePublishQueueManager.loadQueue(applicationContext)
        if (pending.isEmpty()) return Result.success()

        val repo = FlashRepository()
        CloudinaryClient.resetCircuitBreaker()

        for (item in pending) {
            try {
                val uri = Uri.parse(item.mediaUriString)
                val sourceFile = when (uri.scheme) {
                    "file" -> uri.path?.let { File(it) }
                    else -> null
                }
                if (sourceFile == null || !sourceFile.exists() || sourceFile.length() <= 0L) {
                    OfflinePublishQueueManager.removeById(applicationContext, item.id)
                    continue
                }

                val isAlreadyExported = uri.scheme == "file" &&
                    (uri.path?.contains("pro_export_") == true || uri.path?.contains("fcp_export_") == true)
                val probedDur = VideoProcessor.getVideoDurationMs(applicationContext, uri)
                val shouldTrim = !isAlreadyExported &&
                    (item.trimStartMs > 100L || (item.trimEndMs > 0L && probedDur > 0L && item.trimEndMs < probedDur - 100L))
                val uploadFile = if (shouldTrim) {
                    VideoProcessor.trimVideo(applicationContext, uri, item.trimStartMs, item.trimEndMs) ?: sourceFile
                } else {
                    sourceFile
                }

                val videoUrl = CloudinaryClient.uploadVideoFile(file = uploadFile, folder = "flash_videos")
                    ?: throw IOException(CloudinaryClient.lastErrorMessage ?: "Video upload failed")
                val thumbBmp = VideoProcessor.extractThumbnail(applicationContext, Uri.fromFile(uploadFile))
                val thumbUrl = if (thumbBmp != null) {
                    val baos = java.io.ByteArrayOutputStream()
                    thumbBmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, baos)
                    runCatching { CloudinaryClient.uploadFlashThumbnail(baos.toByteArray()) }.getOrNull().orEmpty()
                } else ""
                val dur = VideoProcessor.getVideoDurationMs(applicationContext, Uri.fromFile(uploadFile))
                    .coerceIn(1_000L, 60_000L)

                repo.publishFlash(
                    videoUrl = videoUrl,
                    thumbnailUrl = thumbUrl,
                    caption = item.caption,
                    hashtags = item.hashtags,
                    mentions = item.mentions,
                    duration = dur,
                    remixedFromPostId = item.remixedFromPostId,
                    remixedFromAuthorId = item.remixedFromAuthorId,
                    remixedFromAuthorUsername = item.remixedFromAuthorUsername,
                    remixedFromVideoUrl = item.remixedFromVideoUrl,
                    remixMode = item.remixMode,
                    stitchTrimStartMs = item.stitchTrimStartMs,
                    stitchTrimEndMs = item.stitchTrimEndMs,
                    hideLikesCount = item.hideLikesCount,
                    turnOffComments = item.turnOffComments,
                    turnOffRemix = item.turnOffRemix,
                    allowVisualRemix = item.allowVisualRemix,
                    allowAudioRemix = item.allowAudioRemix,
                    allowStitch = item.allowStitch,
                    audienceVisibility = item.audienceVisibility,
                    allowedViewerIds = item.allowedViewerIds,
                    location = item.location,
                    captionsJson = item.captionsJson
                )
                OfflinePublishQueueManager.removeById(applicationContext, item.id)
                Log.d("OfflinePublishWorker", "Published queued Flash item ${item.id}")
            } catch (t: Throwable) {
                Log.w("OfflinePublishWorker", "Retry queued publish for ${item.id}", t)
                return if (runAttemptCount < 5 && OfflinePublishQueueManager.isLikelyNetworkFailure(t)) {
                    Result.retry()
                } else {
                    Result.failure()
                }
            }
        }
        return Result.success()
    }

    private fun removeAndContinue(itemId: String): Result {
        OfflinePublishQueueManager.removeById(applicationContext, itemId)
        return Result.success()
    }
}
