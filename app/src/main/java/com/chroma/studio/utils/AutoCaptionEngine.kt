package com.chroma.studio.utils

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser

/**
 * Closed-caption cue timed in milliseconds from the start of a Flash video.
 */
data class TimedCaptionCue(
    val startMs: Long,
    val endMs: Long,
    val text: String
)

/**
 * Timed Closed-Caption (`CC`) serializer, cue lookup, and phrase-timing generator for Flash Videos.
 */
object AutoCaptionEngine {

    fun parseCaptionsJson(rawJson: String?): List<TimedCaptionCue> {
        val clean = rawJson?.trim()?.takeIf { it.startsWith("[") } ?: return emptyList()
        return try {
            val element = JsonParser.parseString(clean)
            if (!element.isJsonArray) return emptyList()
            val arr = element.asJsonArray
            buildList {
                for (i in 0 until arr.size()) {
                    val obj = arr.get(i)?.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                    val startMs = runCatching { obj.get("startMs")?.asLong }.getOrNull() ?: -1L
                    val endMs = runCatching { obj.get("endMs")?.asLong }.getOrNull() ?: -1L
                    val text = runCatching { obj.get("text")?.asString }.getOrNull()?.trim().orEmpty()
                    if (startMs >= 0L && endMs > startMs && text.isNotBlank()) {
                        add(TimedCaptionCue(startMs = startMs, endMs = endMs, text = text))
                    }
                }
            }.sortedBy { it.startMs }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun encodeCaptionsJson(cues: List<TimedCaptionCue>): String {
        if (cues.isEmpty()) return ""
        val arr = JsonArray()
        cues.sortedBy { it.startMs }.forEach { cue ->
            if (cue.endMs > cue.startMs && cue.text.isNotBlank()) {
                arr.add(
                    JsonObject().apply {
                        addProperty("startMs", cue.startMs)
                        addProperty("endMs", cue.endMs)
                        addProperty("text", cue.text.trim())
                    }
                )
            }
        }
        return if (arr.size() == 0) "" else arr.toString()
    }

    fun findActiveCue(cues: List<TimedCaptionCue>, positionMs: Long): TimedCaptionCue? {
        if (cues.isEmpty() || positionMs < 0L) return null
        return cues.firstOrNull { positionMs in it.startMs..it.endMs }
    }

    /**
     * Generates evenly paced subtitle chunks from spoken/caption text when explicit timed
     * transcription JSON is not attached, stripping standalone `#hashtags`.
     */
    fun generateCuesFromText(captionText: String, totalDurationMs: Long): List<TimedCaptionCue> {
        val cleaned = captionText
            .replace(Regex("#[A-Za-z0-9_]+"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleaned.isBlank()) return emptyList()

        val words = cleaned.split(' ').filter { it.isNotBlank() }
        if (words.isEmpty()) return emptyList()

        val safeDuration = totalDurationMs.coerceIn(2_000L, 600_000L)
        val chunks = words.chunked(6).map { it.joinToString(" ") }
        val stepMs = (safeDuration / chunks.size.coerceAtLeast(1)).coerceAtLeast(900L)

        return chunks.mapIndexedNotNull { idx, chunkText ->
            val start = idx * stepMs
            val end = ((idx + 1) * stepMs - 60L).coerceAtLeast(start + 400L).coerceAtMost(safeDuration)
            if (start >= safeDuration || end <= start) null
            else TimedCaptionCue(startMs = start, endMs = end, text = chunkText)
        }
    }

    fun resolveCuesOrFallback(
        captionsJson: String?,
        captionText: String,
        totalDurationMs: Long
    ): List<TimedCaptionCue> {
        val parsed = parseCaptionsJson(captionsJson)
        if (parsed.isNotEmpty()) return parsed
        return generateCuesFromText(captionText, totalDurationMs)
    }
}
