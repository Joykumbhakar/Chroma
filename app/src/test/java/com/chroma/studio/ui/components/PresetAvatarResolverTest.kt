package com.chroma.studio.ui.components

import com.chroma.studio.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PresetAvatarResolverTest {

    @Test
    fun `resolves standard android preset avatar ids including classic_mac`() {
        assertEquals(R.drawable.ic_avatar_classic_mac, getAvatarPresetDrawableRes("preset:classic_mac"))
        assertEquals(R.drawable.ic_avatar_corporate_navy, getAvatarPresetDrawableRes("preset:corporate_navy"))
        assertEquals(R.drawable.ic_avatar_space_gray, getAvatarPresetDrawableRes("preset:space_gray"))
        assertEquals(R.drawable.ic_avatar_gold_standard, getAvatarPresetDrawableRes("preset:gold_standard"))
    }

    @Test
    fun `resolves all 20 web mac avatar URIs to matching drawables`() {
        assertEquals(R.drawable.ic_avatar_classic_mac, getAvatarPresetDrawableRes("avatar://mac:classicMac"))
        assertEquals(R.drawable.ic_avatar_space_gray, getAvatarPresetDrawableRes("avatar://mac:spaceGray"))
        assertEquals(R.drawable.ic_avatar_corporate_navy, getAvatarPresetDrawableRes("avatar://mac:corporateNavy"))
        assertEquals(R.drawable.ic_avatar_bronze_exec, getAvatarPresetDrawableRes("avatar://mac:bronzeExec"))
        assertEquals(R.drawable.ic_avatar_crimson_velvet, getAvatarPresetDrawableRes("avatar://mac:crimsonVelvet"))
        assertEquals(R.drawable.ic_avatar_amethyst_dark, getAvatarPresetDrawableRes("avatar://mac:amethystDark"))
        assertEquals(R.drawable.ic_avatar_dark_mocha, getAvatarPresetDrawableRes("avatar://mac:darkMocha"))
        assertEquals(R.drawable.ic_avatar_classic_mac, getAvatarPresetDrawableRes("avatar://mac:unknownFutureKey"))
    }

    @Test
    fun `coil preset uri mapper handles avatars and wave banners while ignoring http URLs`() {
        val pkg = "com.chroma.studio"
        assertEquals(
            "android.resource://$pkg/${R.drawable.ic_avatar_classic_mac}",
            resolvePresetMediaUriString("preset:classic_mac", pkg)
        )
        assertEquals(
            "android.resource://$pkg/${R.drawable.ic_avatar_crimson_velvet}",
            resolvePresetMediaUriString("avatar://mac:crimsonVelvet", pkg)
        )
        assertEquals(
            "android.resource://$pkg/${R.drawable.banner_wave_banner_corporate_azure}",
            resolvePresetMediaUriString("preset:wave_6", pkg)
        )
        assertNull(resolvePresetMediaUriString("https://res.cloudinary.com/demo/image/upload/v1/avatar.jpg", pkg))
        assertNull(resolvePresetMediaUriString("", pkg))
        assertNull(resolvePresetMediaUriString(null, pkg))
    }

    @Test
    fun `isPresetAvatar detects both android preset and web mac scheme`() {
        assertTrue(isPresetAvatar("preset:classic_mac"))
        assertTrue(isPresetAvatar("avatar://mac:classicMac"))
        assertTrue(isPresetAvatar("avatar://mac:bronzeExec"))
        assertFalse(isPresetAvatar("preset:wave_6"))
        assertFalse(isPresetAvatar("https://example.com/avatar.png"))
        assertFalse(isPresetAvatar(""))
    }
}
