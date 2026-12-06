package com.chroma.studio.utils

import android.util.Base64
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import org.json.JSONObject
import org.json.JSONArray

/**
 * High-efficiency text and JSON compression utilities for Firebase Firestore and Realtime Database.
 * Minimizes storage quota consumption by stripping whitespace and applying GZIP compression.
 */
object DataCompressionUtils {

    private const val GZIP_PREFIX = "gz:"
    private const val COMPRESSION_THRESHOLD_BYTES = 160

    /**
     * Minifies a JSON string by parsing and compacting without whitespaces.
     */
    fun minifyJson(rawJson: String): String {
        if (rawJson.isBlank()) return rawJson
        val trimmed = rawJson.trim()
        return try {
            if (trimmed.startsWith("{")) {
                JSONObject(trimmed).toString()
            } else if (trimmed.startsWith("[")) {
                JSONArray(trimmed).toString()
            } else {
                trimmed
            }
        } catch (_: Exception) {
            // Fallback: strip excessive whitespace and newlines
            trimmed.replace(Regex("\\s+"), " ")
        }
    }

    /**
     * Compresses text or JSON payload with GZIP + Base64 if size exceeds threshold.
     * Preserves non-JSON plain text verbatim (including mandatory trailing CRLF on WebRTC SDPs).
     */
    fun compressText(text: String): String {
        if (text.isBlank()) return text
        val alreadyTrimmed = text.trim()
        if (alreadyTrimmed.startsWith(GZIP_PREFIX)) return alreadyTrimmed
        val payload = if (alreadyTrimmed.startsWith("{") || alreadyTrimmed.startsWith("[")) {
            minifyJson(alreadyTrimmed)
        } else {
            text
        }
        val bytes = payload.toByteArray(StandardCharsets.UTF_8)
        
        // Only compress if the data is large enough to benefit from compression
        if (bytes.size < COMPRESSION_THRESHOLD_BYTES) {
            return payload
        }

        return try {
            val byteOut = ByteArrayOutputStream()
            GZIPOutputStream(byteOut).use { gzip ->
                gzip.write(bytes)
            }
            val compressedBytes = byteOut.toByteArray()
            if (compressedBytes.size < bytes.size) {
                GZIP_PREFIX + encodeBase64(compressedBytes)
            } else {
                payload
            }
        } catch (_: Exception) {
            payload
        }
    }

    /**
     * Decompresses a WebRTC SDP offer/answer and restores strict RFC 4566 CRLF line endings
     * including a terminating `\r\n` (fixing offers/answers compressed by older client versions).
     */
    fun decompressSdp(compressedOrRaw: String?): String {
        val decoded = decompressText(compressedOrRaw)
        if (decoded.isBlank()) return ""
        val normalized = decoded.replace("\r\n", "\n").replace("\r", "\n").replace("\n", "\r\n")
        return if (normalized.endsWith("\r\n")) normalized else "$normalized\r\n"
    }

    /**
     * Decompresses text or JSON payload. Transparently handles compressed (gz:...),
     * accidentally double-compressed (gz:gz:...), and legacy raw text.
     */
    fun decompressText(compressedOrRaw: String?): String {
        if (compressedOrRaw.isNullOrBlank()) return ""
        val trimmed = compressedOrRaw.trim()
        if (!trimmed.startsWith(GZIP_PREFIX)) return compressedOrRaw
        var current = trimmed
        var pass = 0
        while (current.startsWith(GZIP_PREFIX) && pass < 3) {
            val next = decompressSinglePass(current)
            if (next == current) break
            current = next
            pass++
        }
        return current
    }

    private fun decompressSinglePass(compressed: String): String {
        return try {
            val base64Data = compressed.substring(GZIP_PREFIX.length)
            val compressedBytes = decodeBase64(base64Data)
            val byteIn = ByteArrayInputStream(compressedBytes)
            val byteOut = ByteArrayOutputStream()
            GZIPInputStream(byteIn).use { gzip ->
                val buffer = ByteArray(512)
                var len: Int
                while (gzip.read(buffer).also { len = it } != -1) {
                    byteOut.write(buffer, 0, len)
                }
            }
            byteOut.toString(StandardCharsets.UTF_8.name())
        } catch (_: Exception) {
            compressed
        }
    }

    private fun encodeBase64(bytes: ByteArray): String = try {
        Base64.encodeToString(bytes, Base64.NO_WRAP)
    } catch (_: Throwable) {
        java.util.Base64.getEncoder().encodeToString(bytes)
    }

    private fun decodeBase64(encoded: String): ByteArray = try {
        Base64.decode(encoded, Base64.NO_WRAP)
    } catch (_: Throwable) {
        java.util.Base64.getDecoder().decode(encoded)
    }
}
