package com.chroma.studio.security

import android.graphics.Bitmap
import android.graphics.Color
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.net.URLEncoder
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.math.pow

/**
 * RFC 6238 TOTP Authenticator & Single-Use Backup Code Engine for Oscellion 2FA.
 */
object TwoFactorSecurityManager {
    private const val BASE32_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
    private val rng = SecureRandom()

    fun generateSecretBase32(byteLength: Int = 20): String {
        val bytes = ByteArray(byteLength)
        rng.nextBytes(bytes)
        return encodeBase32(bytes)
    }

    fun generateBackupCodes(count: Int = 8): List<String> {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..count).map {
            val partA = (1..4).map { chars[rng.nextInt(chars.length)] }.joinToString("")
            val partB = (1..4).map { chars[rng.nextInt(chars.length)] }.joinToString("")
            "$partA-$partB"
        }
    }

    fun buildOtpAuthUri(accountLabel: String, secretBase32: String): String {
        val cleanLabel = URLEncoder.encode("Oscellion:${accountLabel.ifBlank { "Creator" }}", "UTF-8")
        val issuer = URLEncoder.encode("Oscellion", "UTF-8")
        return "otpauth://totp/$cleanLabel?secret=$secretBase32&issuer=$issuer&algorithm=SHA1&digits=6&period=30"
    }

    fun renderQrBitmap(content: String, sizePx: Int = 512): Bitmap? {
        return runCatching {
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx)
            Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
                for (x in 0 until sizePx) {
                    for (y in 0 until sizePx) {
                        setPixel(x, y, if (matrix[x, y]) Color.BLACK else Color.WHITE)
                    }
                }
            }
        }.getOrNull()
    }

    fun verifyTotpCode(secretBase32: String, userCode: String, windowSteps: Int = 1): Boolean {
        val cleanCode = userCode.trim().replace(" ", "")
        if (cleanCode.length != 6 || cleanCode.any { !it.isDigit() }) return false
        val keyBytes = decodeBase32(secretBase32) ?: return false
        val currentStep = System.currentTimeMillis() / 30_000L
        for (offset in -windowSteps..windowSteps) {
            if (computeTotpForStep(keyBytes, currentStep + offset) == cleanCode) {
                return true
            }
        }
        return false
    }

    internal fun computeTotpForStep(key: ByteArray, step: Long): String {
        val data = ByteBuffer.allocate(8).putLong(step).array()
        val mac = Mac.getInstance("HmacSHA1").apply {
            init(SecretKeySpec(key, "HmacSHA1"))
        }
        val hash = mac.doFinal(data)
        val offset = hash.last().toInt() and 0x0F
        val binary = ((hash[offset].toInt() and 0x7F) shl 24) or
            ((hash[offset + 1].toInt() and 0xFF) shl 16) or
            ((hash[offset + 2].toInt() and 0xFF) shl 8) or
            (hash[offset + 3].toInt() and 0xFF)
        val otp = binary % 10.0.pow(6).toInt()
        return otp.toString().padStart(6, '0')
    }

    fun sha256Hex(raw: String): String {
        return MessageDigest.getInstance("SHA-256")
            .digest(raw.trim().uppercase().toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    suspend fun enableTotp(secretBase32: String, backupCodes: List<String>): Boolean = withContext(Dispatchers.IO) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return@withContext false
        val db = FirebaseFirestore.getInstance()
        val hashes = backupCodes.map { sha256Hex(it) }
        return@withContext try {
            val batch = db.batch()
            batch.set(
                db.collection("users").document(uid).collection("security").document("mfa"),
                mapOf(
                    "uid" to uid,
                    "method" to "totp",
                    "totpSecret" to secretBase32,
                    "backupCodeHashes" to hashes,
                    "enabled" to true,
                    "updatedAt" to System.currentTimeMillis()
                ),
                SetOptions.merge()
            )
            batch.update(db.collection("users").document(uid), "twoFactorEnabled", true)
            batch.commit().await()
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun disableTotp(): Boolean = withContext(Dispatchers.IO) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return@withContext false
        val db = FirebaseFirestore.getInstance()
        return@withContext try {
            val batch = db.batch()
            batch.set(
                db.collection("users").document(uid).collection("security").document("mfa"),
                mapOf("enabled" to false, "updatedAt" to System.currentTimeMillis()),
                SetOptions.merge()
            )
            batch.update(db.collection("users").document(uid), "twoFactorEnabled", false)
            batch.commit().await()
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun encodeBase32(bytes: ByteArray): String {
        val sb = StringBuilder((bytes.size * 8 + 4) / 5)
        var buffer = 0
        var bitsLeft = 0
        for (b in bytes) {
            buffer = (buffer shl 8) or (b.toInt() and 0xFF)
            bitsLeft += 8
            while (bitsLeft >= 5) {
                sb.append(BASE32_CHARS[(buffer shr (bitsLeft - 5)) and 0x1F])
                bitsLeft -= 5
            }
        }
        if (bitsLeft > 0) {
            sb.append(BASE32_CHARS[(buffer shl (5 - bitsLeft)) and 0x1F])
        }
        return sb.toString()
    }

    private fun decodeBase32(base32: String): ByteArray? {
        val clean = base32.trim().uppercase().replace("=", "").replace(" ", "")
        if (clean.isEmpty()) return null
        val out = ArrayList<Byte>((clean.length * 5) / 8)
        var buffer = 0
        var bitsLeft = 0
        for (c in clean) {
            val idx = BASE32_CHARS.indexOf(c)
            if (idx < 0) return null
            buffer = (buffer shl 5) or idx
            bitsLeft += 5
            if (bitsLeft >= 8) {
                out.add(((buffer shr (bitsLeft - 8)) and 0xFF).toByte())
                bitsLeft -= 8
            }
        }
        return out.toByteArray()
    }
}
