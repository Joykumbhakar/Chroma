package com.chroma.studio.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chroma.studio.R

/**
 * Data model for a selectable avatar preset.
 */
data class AvatarPreset(
    val id: String,
    val name: String,
    val category: String, // "Male", "Female", "Creative", "Special"
    @DrawableRes val drawableRes: Int
)

/**
 * Curated catalog of beautiful high-res vector avatar presets.
 */
val AllAvatarPresets: List<AvatarPreset> = listOf(
    AvatarPreset("preset:burgundy_board", "Burgundy", "Modern", R.drawable.ic_avatar_burgundy_board),
    AvatarPreset("preset:charcoal", "Charcoal", "Modern", R.drawable.ic_avatar_charcoal),
    AvatarPreset("preset:classic_mac", "Classic Mac", "Modern", R.drawable.ic_avatar_classic_mac),
    AvatarPreset("preset:corporate_navy", "Navy", "Modern", R.drawable.ic_avatar_corporate_navy),
    AvatarPreset("preset:deep_purple", "Deep Purple", "Modern", R.drawable.ic_avatar_deep_purple),
    AvatarPreset("preset:emerald_focus", "Emerald", "Modern", R.drawable.ic_avatar_emerald_focus),
    AvatarPreset("preset:executive_forest", "Forest", "Modern", R.drawable.ic_avatar_executive_forest),
    AvatarPreset("preset:gold_standard", "Gold", "Modern", R.drawable.ic_avatar_gold_standard),
    AvatarPreset("preset:midnight", "Midnight", "Modern", R.drawable.ic_avatar_midnight),
    AvatarPreset("preset:ocean_depth", "Ocean", "Modern", R.drawable.ic_avatar_ocean_depth),
    AvatarPreset("preset:royal_blue", "Royal Blue", "Modern", R.drawable.ic_avatar_royal_blue),
    AvatarPreset("preset:sapphire_night", "Sapphire", "Modern", R.drawable.ic_avatar_sapphire_night),
    AvatarPreset("preset:slate_blue", "Slate", "Modern", R.drawable.ic_avatar_slate_blue),
    AvatarPreset("preset:space_gray", "Space Gray", "Modern", R.drawable.ic_avatar_space_gray),
    AvatarPreset("preset:steel_grey", "Steel", "Modern", R.drawable.ic_avatar_steel_grey),
    AvatarPreset("preset:teal_pro", "Teal", "Modern", R.drawable.ic_avatar_teal_pro),
    AvatarPreset("preset:bronze_exec", "Bronze Exec", "Modern", R.drawable.ic_avatar_bronze_exec),
    AvatarPreset("preset:crimson_velvet", "Crimson Velvet", "Modern", R.drawable.ic_avatar_crimson_velvet),
    AvatarPreset("preset:amethyst_dark", "Amethyst Dark", "Modern", R.drawable.ic_avatar_amethyst_dark),
    AvatarPreset("preset:dark_mocha", "Dark Mocha", "Modern", R.drawable.ic_avatar_dark_mocha)
)

/**
 * Look up preset by `preset:*`, `avatar://mac:*`, or raw preset key.
 */
fun getAvatarPresetById(id: String?): AvatarPreset? {
    if (id.isNullOrBlank()) return null
    val normalized = PresetAvatarKeyNormalizer.extractPresetLookupKey(id) ?: return null
    if (normalized.startsWith("wave_")) return null
    val match = AllAvatarPresets.firstOrNull {
        it.id.removePrefix("preset:").equals(normalized, ignoreCase = true)
    }
    if (match != null) return match
    val clean = id.trim()
    return if (PresetAvatarKeyNormalizer.isMacAvatarUri(clean) || clean.startsWith("preset:", ignoreCase = true)) {
        AllAvatarPresets.firstOrNull { it.id == "preset:classic_mac" }
    } else {
        null
    }
}

/**
 * Returns whether a given string is a preset or Web Mac avatar identifier.
 */
fun isPresetAvatar(urlOrId: String?): Boolean {
    if (urlOrId.isNullOrBlank()) return false
    val clean = urlOrId.trim()
    if (PresetAvatarKeyNormalizer.isMacAvatarUri(clean)) return true
    if (clean.startsWith("preset:", ignoreCase = true) && !clean.startsWith("preset:wave_", ignoreCase = true)) return true
    val normalized = PresetAvatarKeyNormalizer.extractPresetLookupKey(clean) ?: return false
    return AllAvatarPresets.any { it.id.removePrefix("preset:").equals(normalized, ignoreCase = true) }
}

/**
 * Resolves any avatar URL, `avatar://mac:*`, or `preset:*` ID into a local vector drawable resource if applicable.
 */
@DrawableRes
fun getAvatarPresetDrawableRes(urlOrId: String?): Int? {
    if (urlOrId.isNullOrBlank()) return null
    val clean = urlOrId.trim()
    if (clean.contains("android.resource://")) {
        for (preset in AllAvatarPresets) {
            if (clean.endsWith("/${preset.drawableRes}")) return preset.drawableRes
        }
        if (clean.endsWith("/${com.chroma.studio.R.drawable.default_avatar_apple}")) return null
    }
    return getAvatarPresetById(clean)?.drawableRes
}

/**
 * Resolves default vector avatar drawable resource.
 * Returns Apple style default avatar if gender is unspecified.
 */
@DrawableRes
fun getDefaultAvatarDrawableRes(gender: String?): Int {
    if (gender.isNullOrBlank()) return R.drawable.default_avatar_apple
    return when (gender.trim().lowercase()) {
        "male", "man", "boy", "he", "he/him" -> R.drawable.default_avatar_male
        "female", "woman", "girl", "she", "she/her" -> R.drawable.default_avatar_female
        else -> R.drawable.default_avatar_apple
    }
}

/**
 * Returns whether a gender has a dedicated default avatar artwork.
 */
fun hasDefaultGenderAvatar(gender: String?): Boolean {
    return getDefaultAvatarDrawableRes(gender) != null
}

/**
 * Dedicated Composable to render the default gender or preset avatar.
 */
@Composable
fun DefaultGenderAvatar(
    gender: String? = null,
    avatarUrlOrPreset: String? = null,
    name: String = "",
    size: Dp = 52.dp,
    modifier: Modifier = Modifier
) {
    IosAvatarView(
        name = name,
        avatarUrl = avatarUrlOrPreset.orEmpty(),
        size = size,
        gender = gender,
        modifier = modifier
    )
}
