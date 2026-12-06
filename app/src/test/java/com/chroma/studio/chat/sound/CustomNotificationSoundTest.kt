package com.chroma.studio.chat.sound

import com.chroma.studio.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomNotificationSoundTest {

    @Test
    fun `default notification tone is exclusive Oscellion Signature resource`() {
        assertEquals("oscellion_signature", SoundManager.DEFAULT_NOTIFICATION_TONE_ID)
        val firstTone = AVAILABLE_NOTIFICATION_TONES.first()
        assertEquals(SoundManager.DEFAULT_NOTIFICATION_TONE_ID, firstTone.id)
        assertEquals("Oscellion Signature", firstTone.name)
        assertEquals(R.raw.oscellion_notification_signature, firstTone.resId)
        assertEquals(firstTone, SoundManager.resolveNotificationTone(null))
        assertEquals(firstTone, SoundManager.resolveNotificationTone("unknown_tone_id"))
    }

    @Test
    fun `custom notification URI points strictly to app raw resource`() {
        val uri = SoundManager.buildCustomSoundUriString(
            packageName = "com.chroma.studio",
            resId = R.raw.oscellion_notification_signature
        )
        assertTrue(uri.startsWith("android.resource://com.chroma.studio/"))
        assertEquals("android.resource://com.chroma.studio/${R.raw.oscellion_notification_signature}", uri)
    }

    @Test
    fun `notification channel ids bump past legacy default-sound channels and reflect selected tone`() {
        assertEquals("chat_messages_v3", SoundManager.resolveMessageChannelId(null))
        assertEquals("social_activity_v2", SoundManager.resolveSocialChannelId("oscellion_signature"))
        assertEquals("oscellion_updates_v2", SoundManager.resolveUpdateChannelId("oscellion_signature"))
        assertEquals("oscellion_fcm_default_v2", SoundManager.resolveFcmChannelId("oscellion_signature"))

        assertNotEquals("chat_messages_v2", SoundManager.resolveMessageChannelId(null))
        assertNotEquals("social_activity_v1", SoundManager.resolveSocialChannelId(null))
        assertNotEquals("oscellion_updates_v1", SoundManager.resolveUpdateChannelId(null))

        assertEquals("chat_messages_v3_breeze", SoundManager.resolveMessageChannelId("breeze"))
        assertEquals("social_activity_v2_breeze", SoundManager.resolveSocialChannelId("breeze"))
        assertEquals("oscellion_updates_v2_breeze", SoundManager.resolveUpdateChannelId("breeze"))
        assertEquals("oscellion_fcm_default_v2_breeze", SoundManager.resolveFcmChannelId("breeze"))
    }
}
