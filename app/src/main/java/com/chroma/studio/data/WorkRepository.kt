package com.chroma.studio.data

import android.content.Context
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.chroma.studio.model.AnimStatus
import com.chroma.studio.model.AnimStyle
import com.chroma.studio.model.ChromaBlendMode
import com.chroma.studio.model.ChromaWork
import com.chroma.studio.model.ColorBlindMode
import com.chroma.studio.model.ColorStop
import com.chroma.studio.model.GradientLayer
import com.chroma.studio.model.LayerType
import com.chroma.studio.model.ParsedWorkspaceWork
import com.chroma.studio.model.PostProcessingFx
import com.chroma.studio.model.WorkspaceFxConfig
import com.google.gson.GsonBuilder
import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.JsonSerializationContext
import com.google.gson.JsonSerializer
import com.google.gson.reflect.TypeToken
import java.lang.reflect.Type

// ─── Custom type adapters so Compose types survive Gson ───

private object ColorAdapter : JsonSerializer<Color>, JsonDeserializer<Color> {
    override fun serialize(src: Color, typeOfSrc: Type, context: JsonSerializationContext) =
        context.serialize(src.value.toLong())

    override fun deserialize(json: JsonElement, typeOfT: Type, context: JsonDeserializationContext) =
        Color(json.asLong.toULong())
}

private object OffsetAdapter : JsonSerializer<Offset>, JsonDeserializer<Offset> {
    override fun serialize(src: Offset, typeOfSrc: Type, context: JsonSerializationContext) =
        JsonObject().also { it.addProperty("x", src.x); it.addProperty("y", src.y) }

    override fun deserialize(json: JsonElement, typeOfT: Type, context: JsonDeserializationContext): Offset {
        val obj = json.asJsonObject
        if (obj.has("packedValue")) {
            val packed = obj["packedValue"].asLong
            val xBits = (packed ushr 32).toInt()
            val yBits = (packed and 0xFFFFFFFFL).toInt()
            return Offset(java.lang.Float.intBitsToFloat(xBits), java.lang.Float.intBitsToFloat(yBits))
        }
        val x = if (obj.has("x")) obj["x"].asFloat else 0f
        val y = if (obj.has("y")) obj["y"].asFloat else 0f
        return Offset(x, y)
    }
}

val chromaGson = GsonBuilder()
    .registerTypeAdapter(Color::class.java, ColorAdapter)
    .registerTypeAdapter(Offset::class.java, OffsetAdapter)
    .create()

private val layerListType: Type = TypeToken.getParameterized(List::class.java, GradientLayer::class.java).type

private data class WorkspaceFxDto(
    val animStatus: String? = null,
    val animStyle: String? = null,
    val animSpeed: Float? = null,
    val animAmount: Float? = null,
    val postFxMode: String? = null,
    val colorBlindMode: String? = null,
    val mouseReactivity: Boolean? = null,
    val canvasShape: String? = null,
    val textContent: String? = null
)

private data class WorkspacePayloadDto(
    val layers: List<GradientLayer>? = null,
    val fx: WorkspaceFxDto? = null
)

/**
 * Pure JVM-safe codec for serializing and deserializing Chroma Studio works,
 * preserving full Workspace engine configuration with GZIP database compression
 * and 100% backwards-compatibility with legacy raw/compressed layer arrays.
 */
object WorkspaceCodec {

    fun serializeWorkspace(
        layers: List<GradientLayer>,
        fx: WorkspaceFxConfig = WorkspaceFxConfig()
    ): String {
        val raw = if (!fx.hasCustomSettings()) {
            chromaGson.toJson(layers, layerListType)
        } else {
            val dto = WorkspacePayloadDto(
                layers = layers,
                fx = WorkspaceFxDto(
                    animStatus = fx.animStatus.name.takeIf { fx.animStatus != AnimStatus.STOPPED },
                    animStyle = fx.animStyle.name.takeIf { fx.animStyle != AnimStyle.DRIFT },
                    animSpeed = fx.animSpeed.takeIf { it != 50f },
                    animAmount = fx.animAmount.takeIf { it != 50f },
                    postFxMode = fx.postFxMode.name.takeIf { fx.postFxMode != PostProcessingFx.NONE },
                    colorBlindMode = fx.colorBlindMode.name.takeIf { fx.colorBlindMode != ColorBlindMode.NONE },
                    mouseReactivity = true.takeIf { fx.mouseReactivity },
                    canvasShape = fx.canvasShape.takeIf { it != "rounded" && it.isNotBlank() },
                    textContent = fx.textContent.takeIf { it != "CHROMA" && it.isNotBlank() }
                )
            )
            chromaGson.toJson(dto)
        }
        return com.chroma.studio.utils.DataCompressionUtils.compressText(raw)
    }

    fun deserializeWorkspaceRaw(content: String): ParsedWorkspaceWork {
        if (content.isBlank()) return ParsedWorkspaceWork()
        val raw = try {
            com.chroma.studio.utils.DataCompressionUtils.decompressText(content).trim()
        } catch (_: Throwable) {
            content.trim()
        }
        if (raw.isBlank()) return ParsedWorkspaceWork()

        return try {
            if (raw.startsWith("[")) {
                val parsedLayers = (chromaGson.fromJson<List<GradientLayer>>(raw, layerListType) ?: emptyList())
                    .filterIsInstance<GradientLayer>()
                ParsedWorkspaceWork(layers = parsedLayers, fx = WorkspaceFxConfig())
            } else if (raw.startsWith("{")) {
                val rootObj = JsonParser.parseString(raw).asJsonObject
                val parsedLayers = rootObj.get("layers")?.takeIf { it.isJsonArray }?.let { layersEl ->
                    (chromaGson.fromJson<List<GradientLayer>>(layersEl, layerListType) ?: emptyList())
                        .filterIsInstance<GradientLayer>()
                } ?: emptyList()
                val fxDto = rootObj.get("fx")?.takeIf { it.isJsonObject }?.let { fxEl ->
                    chromaGson.fromJson(fxEl, WorkspaceFxDto::class.java)
                }
                val parsedFx = if (fxDto == null) {
                    WorkspaceFxConfig()
                } else {
                    WorkspaceFxConfig(
                        animStatus = parseEnumOrDefault(fxDto.animStatus, AnimStatus.STOPPED),
                        animStyle = parseEnumOrDefault(fxDto.animStyle, AnimStyle.DRIFT),
                        animSpeed = (fxDto.animSpeed ?: 50f).coerceIn(1f, 200f),
                        animAmount = (fxDto.animAmount ?: 50f).coerceIn(0f, 100f),
                        postFxMode = parseEnumOrDefault(fxDto.postFxMode, PostProcessingFx.NONE),
                        colorBlindMode = parseEnumOrDefault(fxDto.colorBlindMode, ColorBlindMode.NONE),
                        mouseReactivity = fxDto.mouseReactivity == true,
                        canvasShape = fxDto.canvasShape?.takeIf { it.isNotBlank() } ?: "rounded",
                        textContent = fxDto.textContent?.takeIf { it.isNotBlank() } ?: "CHROMA"
                    )
                }
                ParsedWorkspaceWork(layers = parsedLayers, fx = parsedFx)
            } else {
                ParsedWorkspaceWork()
            }
        } catch (_: Exception) {
            ParsedWorkspaceWork()
        }
    }

    /**
     * Resolves the effective runtime engine configuration for displaying a Work in
     * Community Feeds so saved FX/shaders/accessibility/animations run faithfully,
     * and legacy Aurora/animated works automatically play live in viewport.
     */
    fun resolveLiveFeedFx(layers: List<GradientLayer>, fx: WorkspaceFxConfig): WorkspaceFxConfig {
        val hasAnimatedCapability = layers.any { it.animated || it.type == LayerType.AURORA }
        val resolvedAnimStatus = when {
            fx.animStatus == AnimStatus.PLAYING -> AnimStatus.PLAYING
            fx.animStatus == AnimStatus.PAUSED -> AnimStatus.PAUSED
            hasAnimatedCapability -> AnimStatus.PLAYING
            else -> AnimStatus.STOPPED
        }
        val fallbackSpeed = layers.firstOrNull { it.animated || it.type == LayerType.AURORA }?.animSpeed ?: 50f
        val resolvedSpeed = if (fx.animSpeed == 50f && hasAnimatedCapability) fallbackSpeed else fx.animSpeed
        return fx.copy(
            animStatus = resolvedAnimStatus,
            animSpeed = resolvedSpeed
        )
    }

    private inline fun <reified T : Enum<T>> parseEnumOrDefault(value: String?, default: T): T {
        if (value.isNullOrBlank()) return default
        return runCatching { enumValueOf<T>(value.trim().uppercase()) }.getOrDefault(default)
    }
}

// ─── Repository ───

class WorkRepository(context: Context) {

    private val prefs = context.getSharedPreferences("chroma_works", Context.MODE_PRIVATE)
    private val KEY_IDS = "work_ids"
    private val workspaceCache = android.util.LruCache<String, ParsedWorkspaceWork>(100)

    /** Load all non-deleted works, sorted newest first. */
    fun loadActiveWorks(): List<ChromaWork> {
        val ids = getIds()
        if (ids.isEmpty()) return emptyList()
        return ids.mapNotNull { id -> loadWork(id) }
            .filter { !it.isDeleted }
            .sortedByDescending { it.lastModifiedAt }
    }

    /** Load all deleted works (Trash), sorted newest first. */
    fun loadDeletedWorks(): List<ChromaWork> {
        val ids = getIds()
        if (ids.isEmpty()) return emptyList()
        return ids.mapNotNull { id -> loadWork(id) }
            .filter { it.isDeleted }
            .sortedByDescending { it.lastModifiedAt }
    }

    /** Save (create or update) a work. */
    fun save(work: ChromaWork) {
        val ids = getIds().toMutableList()
        if (!ids.contains(work.id)) ids.add(work.id)
        prefs.edit()
            .putString("work_${work.id}", chromaGson.toJson(work))
            .putString(KEY_IDS, ids.joinToString(","))
            .apply()
    }

    /** Soft-delete a work by id (moves to trash). */
    fun softDelete(id: String) {
        val work = loadWork(id) ?: return
        save(work.copy(isDeleted = true, lastModifiedAt = System.currentTimeMillis()))
    }

    /** Restore a soft-deleted work. */
    fun restore(id: String) {
        val work = loadWork(id) ?: return
        save(work.copy(isDeleted = false, lastModifiedAt = System.currentTimeMillis()))
    }

    /** Permanently delete a work by id. */
    fun permanentDelete(id: String) {
        val ids = getIds().filter { it != id }
        prefs.edit()
            .putString(KEY_IDS, ids.joinToString(","))
            .remove("work_$id")
            .apply()
    }

    /** Serialize layers to JSON string (compressed to save storage space). */
    fun serializeLayers(layers: List<GradientLayer>): String =
        WorkspaceCodec.serializeWorkspace(layers)

    /** Serialize layers + Workspace FX engine state into a compressed payload. */
    fun serializeWorkspace(layers: List<GradientLayer>, fx: WorkspaceFxConfig): String =
        WorkspaceCodec.serializeWorkspace(layers, fx)

    /** Deserialize both gradient layers and Workspace FX settings (supports remote URLs, compressed gz:, and legacy JSON). */
    fun deserializeWorkspace(json: String): ParsedWorkspaceWork {
        if (json.isBlank()) return ParsedWorkspaceWork()

        val cached = workspaceCache.get(json)
        if (cached != null) return cached

        return try {
            val content = if (json.startsWith("http://") || json.startsWith("https://")) {
                java.net.URL(json).readText()
            } else {
                json
            }
            val parsed = WorkspaceCodec.deserializeWorkspaceRaw(content)
            if (parsed.layers.isNotEmpty()) {
                workspaceCache.put(json, parsed)
            }
            parsed
        } catch (_: Exception) {
            ParsedWorkspaceWork()
        }
    }

    /** Deserialize layers from JSON string (supports remote URLs, compressed base64, and legacy raw JSON). */
    fun deserializeLayers(json: String): List<GradientLayer> =
        deserializeWorkspace(json).layers



    fun setLiveWallpaperId(id: String) {
        prefs.edit().putString("live_wallpaper_id", id).apply()
    }

    fun getLiveWallpaperWork(): ChromaWork? {
        val id = prefs.getString("live_wallpaper_id", null)
        if (id != null) {
            val work = loadWork(id)
            if (work != null && !work.isDeleted) return work
        }
        return loadActiveWorks().firstOrNull()
    }

    // ─── Private helpers ───

    private fun getIds(): List<String> {
        val raw = prefs.getString(KEY_IDS, "") ?: ""
        return if (raw.isBlank()) emptyList() else raw.split(",").filter { it.isNotBlank() }
    }

    fun getWorkById(id: String): ChromaWork? = loadWork(id)

    private fun loadWork(id: String): ChromaWork? {
        val json = prefs.getString("work_$id", null) ?: return null
        return try {
            chromaGson.fromJson(json, ChromaWork::class.java)
        } catch (e: Exception) {
            null
        }
    }
}
