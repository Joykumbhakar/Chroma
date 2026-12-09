package com.chroma.studio.security

import com.chroma.studio.utils.CryptoHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TwoFactorAndSafetyNumberTest {

    @Test
    fun totpGenerationAndWindowVerificationWorkCorrectly() {
        val secret = TwoFactorSecurityManager.generateSecretBase32()
        assertTrue(secret.length >= 16)
        assertTrue(secret.all { it in "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567" })

        val uri = TwoFactorSecurityManager.buildOtpAuthUri("creator@oscellion.app", secret)
        assertTrue(uri.startsWith("otpauth://totp/"))
        assertTrue(uri.contains("secret=$secret"))

        // Decode Base32 manually using known RFC 3548 alphabet to test current-step code
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
        var buffer = 0
        var bitsLeft = 0
        val raw = mutableListOf<Byte>()
        for (ch in secret) {
            val v = alphabet.indexOf(ch)
            buffer = (buffer shl 5) or v
            bitsLeft += 5
            if (bitsLeft >= 8) {
                raw.add(((buffer shr (bitsLeft - 8)) and 0xFF).toByte())
                bitsLeft -= 8
            }
        }
        val step = System.currentTimeMillis() / 30_000L
        val validCode = TwoFactorSecurityManager.computeTotpForStep(raw.toByteArray(), step)
        assertEquals(6, validCode.length)
        assertTrue(TwoFactorSecurityManager.verifyTotpCode(secret, validCode))
        assertFalse(TwoFactorSecurityManager.verifyTotpCode(secret, "000000") && TwoFactorSecurityManager.verifyTotpCode(secret, "999999"))
    }

    @Test
    fun backupCodesFormatAndSha256NormalizationMatch() {
        val codes = TwoFactorSecurityManager.generateBackupCodes(8)
        assertEquals(8, codes.size)
        assertEquals(8, codes.distinct().size)
        val first = codes.first()
        assertTrue(first.matches(Regex("[A-Z2-9]{4}-[A-Z2-9]{4}")))
        assertEquals(
            TwoFactorSecurityManager.sha256Hex(first),
            TwoFactorSecurityManager.sha256Hex("  ${first.lowercase()}  ")
        )
    }

    @Test
    fun safetyNumberIsSymmetricAnd60Digits() {
        val k1 = "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEAA1"
        val k2 = "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEBB2"
        val snAB = CryptoHelper.computeSafetyNumber(k1, k2)
        val snBA = CryptoHelper.computeSafetyNumber(k2, k1)

        assertEquals(snAB, snBA)
        assertEquals(60, snAB.replace(" ", "").length)
        assertEquals(12, snAB.split(" ").size)
    }
}
