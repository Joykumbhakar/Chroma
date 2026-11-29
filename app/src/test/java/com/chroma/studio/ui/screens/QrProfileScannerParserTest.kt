package com.chroma.studio.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QrProfileScannerParserTest {

    @Test
    fun parsesOscellionHttpsShareUrlToHandle() {
        assertEquals(
            QrProfileLookupTarget(QrProfileLookupKind.HANDLE, "thejoykumbhakar"),
            parseOscellionQrProfilePayload("https://oscellion.vercel.app/u/TheJoyKumbhakar")
        )
        assertEquals(
            QrProfileLookupTarget(QrProfileLookupKind.HANDLE, "sandip.art"),
            parseOscellionQrProfilePayload("http://oscellion.vercel.app/u/@Sandip.Art/?ref=card")
        )
    }

    @Test
    fun parsesProfileUidUrlsAndAppSchemes() {
        assertEquals(
            QrProfileLookupTarget(QrProfileLookupKind.UID, "uid_abc123XYZ"),
            parseOscellionQrProfilePayload("https://oscellion.vercel.app/profile/uid_abc123XYZ")
        )
        assertEquals(
            QrProfileLookupTarget(QrProfileLookupKind.HANDLE, "kora"),
            parseOscellionQrProfilePayload("oscellion://u/Kora")
        )
        assertEquals(
            QrProfileLookupTarget(QrProfileLookupKind.UID, "user99"),
            parseOscellionQrProfilePayload("oscellion://profile/user99")
        )
        assertEquals(
            QrProfileLookupTarget(QrProfileLookupKind.EITHER, "aria_01"),
            parseOscellionQrProfilePayload("deeplink_user:aria_01")
        )
    }

    @Test
    fun parsesAtHandlesAndPlainTokens() {
        assertEquals(
            QrProfileLookupTarget(QrProfileLookupKind.HANDLE, "alex.dev"),
            parseOscellionQrProfilePayload("  @Alex.Dev  ")
        )
        assertEquals(
            QrProfileLookupTarget(QrProfileLookupKind.EITHER, "creator_42"),
            parseOscellionQrProfilePayload("creator_42")
        )
    }

    @Test
    fun rejectsUnrelatedUrlsBlankAndInvalidStrings() {
        assertNull(parseOscellionQrProfilePayload(""))
        assertNull(parseOscellionQrProfilePayload("   "))
        assertNull(parseOscellionQrProfilePayload("https://google.com/u/someone"))
        assertNull(parseOscellionQrProfilePayload("https://example.org/profile/123"))
        assertNull(parseOscellionQrProfilePayload("hello\nworld"))
        assertNull(parseOscellionQrProfilePayload("a"))
    }
}
