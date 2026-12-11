package com.chroma.studio.ui.components

import android.net.Uri
import androidx.annotation.DrawableRes
import coil.map.Mapper
import coil.request.Options
import com.chroma.studio.R

/**
 * Pure JVM helper for normalizing and resolving Admin/Web/Android preset avatar and banner keys.
 */
object PresetAvatarKeyNormalizer {
    private val camelBoundaryRegex = Regex("([a-z0-9])([A-Z])")

    fun normalizeToken(rawKey: String): String {
        val snake = camelBoundaryRegex.replace(rawKey.trim(), "$1_$2")
            .replace('-', '_')
            .replace(' ', '_')
            .lowercase()
        return snake
    }

    fun isMacAvatarUri(urlOrId: String?): Boolean {
        val clean = urlOrId?.trim() ?: return false
        return clean.startsWith("avatar://mac:", ignoreCase = true)
    }

    fun extractPresetLookupKey(urlOrId: String?): String? {
        val clean = urlOrId?.trim() ?: return null
        if (clean.isEmpty()) return null
        return when {
            clean.startsWith("avatar://mac:", ignoreCase = true) ->
                normalizeToken(clean.substring("avatar://mac:".length))
            clean.startsWith("preset:", ignoreCase = true) ->
                normalizeToken(clean.substring("preset:".length))
            else -> normalizeToken(clean)
        }
    }
}

/**
 * Resolves a raw media string (`preset:*` avatar/wave banner or `avatar://mac:*`) to a drawable resource ID
 * suitable for both Jetpack Compose painters and Coil `android.resource://` URI mapping.
 */
@DrawableRes
fun resolvePresetMediaDrawableRes(urlOrId: String?): Int? {
    val clean = urlOrId?.trim() ?: return null
    if (clean.isEmpty()) return null

    if (clean.startsWith("preset:wave_", ignoreCase = true)) {
        return getBannerPresetDrawableRes(clean) ?: R.drawable.banner_wave_banner_corporate_azure
    }

    return getAvatarPresetDrawableRes(clean)
}

/**
 * Maps `preset:*` and `avatar://mac:*` strings to `android.resource://<packageName>/<resId>` URIs.
 * Returns `null` for HTTP(S), content, file, or non-preset strings.
 */
fun resolvePresetMediaUriString(urlOrId: String?, packageName: String): String? {
    if (packageName.isBlank()) return null
    val resId = resolvePresetMediaDrawableRes(urlOrId) ?: return null
    return "android.resource://$packageName/$resId"
}

/**
 * Coil [Mapper] that transparently resolves `preset:*` (avatars + wave banners) and
 * `avatar://mac:*` Admin/Web identity URIs into `android.resource://` URIs for every
 * `AsyncImage` and `ImageRequest` across the application.
 */
class PresetMediaCoilMapper(
    private val packageName: String
) : Mapper<String, Uri> {
    override fun map(data: String, options: Options): Uri? {
        val uriString = resolvePresetMediaUriString(data, packageName) ?: return null
        return Uri.parse(uriString)
    }
}
