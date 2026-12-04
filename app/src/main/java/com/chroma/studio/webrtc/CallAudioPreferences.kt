package com.chroma.studio.webrtc

import android.content.Context
import android.net.Uri
import android.util.Log
import com.chroma.studio.data.AttachedMusicSelection
import com.chroma.studio.data.isLocalAudioUri
import com.chroma.studio.data.normalizeMusicStreamUrl
import com.chroma.studio.model.UserProfile
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class InAppRingtoneConfig(
    val useCustom: Boolean = false,
    val sourceUri: String = "",
    val internalFilePath: String = "",
    val title: String = "System Default",
    val artist: String = "",
    val durationSec: Float = 0f,
    val trimStartSec: Float = 0f,
    val trimEndSec: Float = 0f,
    val volume: Float = 1f,
    val vibrate: Boolean = true
)

data class CallerTuneConfig(
    val trackId: String = "",
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val coverUrl: String = "",
    val audioUrl: String = "",
    val startSec: Int = 0,
    val durationSec: Int = 20
)

/**
 * Scoped in-app Call Audio store ("For this app only" — never alters OS dialer settings):
 * - **Incoming Ringtone**: Picked & optionally trimmed from the Device Local Music Player,
 *   cached into app-private internal storage for crash-safe lock-screen wakeup playback.
 * - **CallerTune**: Picked & trimmed from the Online In-App Music Library (`users/{uid}` Firestore),
 *   played by peers calling this user while the line is ringing.
 */
object CallAudioPreferences {

    private const val TAG = "CallAudioPreferences"
    private const val PREFS_NAME = "oscellion_call_audio_prefs"
    private const val INTERNAL_AUDIO_DIR = "call_audio"
    private const val MAX_INTERNAL_RINGTONE_BYTES = 25L * 1024L * 1024L

    // Ringtone keys
    private const val KEY_RINGTONE_USE_CUSTOM = "ringtone_use_custom"
    private const val KEY_RINGTONE_SOURCE_URI = "ringtone_source_uri"
    private const val KEY_RINGTONE_INTERNAL_PATH = "ringtone_internal_path"
    private const val KEY_RINGTONE_TITLE = "ringtone_title"
    private const val KEY_RINGTONE_ARTIST = "ringtone_artist"
    private const val KEY_RINGTONE_DURATION_SEC = "ringtone_duration_sec"
    private const val KEY_RINGTONE_TRIM_START_SEC = "ringtone_trim_start_sec"
    private const val KEY_RINGTONE_TRIM_END_SEC = "ringtone_trim_end_sec"
    private const val KEY_RINGTONE_VOLUME = "ringtone_volume"
    private const val KEY_RINGTONE_VIBRATE = "ringtone_vibrate"

    // CallerTune keys
    private const val KEY_CT_TRACK_ID = "ct_track_id"
    private const val KEY_CT_TITLE = "ct_title"
    private const val KEY_CT_ARTIST = "ct_artist"
    private const val KEY_CT_ALBUM = "ct_album"
    private const val KEY_CT_COVER_URL = "ct_cover_url"
    private const val KEY_CT_AUDIO_URL = "ct_audio_url"
    private const val KEY_CT_START_SEC = "ct_start_sec"
    private const val KEY_CT_DURATION_SEC = "ct_duration_sec"

    private val _ringtoneFlow = MutableStateFlow<InAppRingtoneConfig?>(null)
    val ringtoneFlow: StateFlow<InAppRingtoneConfig?> = _ringtoneFlow.asStateFlow()

    private val _callerTuneFlow = MutableStateFlow<CallerTuneConfig?>(null)
    val callerTuneFlow: StateFlow<CallerTuneConfig?> = _callerTuneFlow.asStateFlow()

    /**
     * Pure trim window resolver returning `(startMs, endMs)` clamped safely inside
     * [totalDurationMs]. Returns `0L to 0L` when full track playback should be used.
     */
    fun resolveTrimWindowMs(
        totalDurationMs: Long,
        trimStartSec: Float,
        trimEndSec: Float
    ): Pair<Long, Long> {
        if (totalDurationMs <= 0L) return 0L to 0L
        val rawStartMs = (trimStartSec.coerceAtLeast(0f) * 1000f).toLong().coerceIn(0L, totalDurationMs)
        val rawEndMs = if (trimEndSec > 0f) {
            (trimEndSec * 1000f).toLong().coerceIn(0L, totalDurationMs)
        } else {
            totalDurationMs
        }
        if (rawEndMs <= rawStartMs + 1000L) return 0L to 0L
        // If essentially full duration from 0 to end, let MediaPlayer/ExoPlayer loop natively
        if (rawStartMs <= 250L && rawEndMs >= totalDurationMs - 250L) return 0L to 0L
        return rawStartMs to rawEndMs
    }

    /**
     * Validates that a CallerTune points to a remote Online Library stream (never a private local URI).
     */
    fun isValidCallerTune(audioUrl: String?, title: String?): Boolean {
        val normalized = normalizeMusicStreamUrl(audioUrl)
        if (normalized.isBlank() || title.isNullOrBlank()) return false
        if (isLocalAudioUri(normalized)) return false
        return normalized.startsWith("https://", ignoreCase = true) ||
            normalized.startsWith("http://", ignoreCase = true)
    }

    fun formatTrimRangeLabel(trimStartSec: Float, trimEndSec: Float, durationSec: Float): String {
        val start = trimStartSec.roundToInt().coerceAtLeast(0)
        val end = if (trimEndSec > trimStartSec) trimEndSec.roundToInt() else durationSec.roundToInt()
        if (end <= start) return "Full track"
        return "${formatSec(start)} – ${formatSec(end)}"
    }

    private fun formatSec(sec: Int): String {
        val safe = max(0, sec)
        return "${safe / 60}:${(safe % 60).toString().padStart(2, '0')}"
    }

    fun getRingtoneConfig(context: Context): InAppRingtoneConfig {
        val app = context.applicationContext
        val sp = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val cfg = InAppRingtoneConfig(
            useCustom = sp.getBoolean(KEY_RINGTONE_USE_CUSTOM, false),
            sourceUri = sp.getString(KEY_RINGTONE_SOURCE_URI, "").orEmpty(),
            internalFilePath = sp.getString(KEY_RINGTONE_INTERNAL_PATH, "").orEmpty(),
            title = sp.getString(KEY_RINGTONE_TITLE, "System Default").orEmpty().ifBlank { "System Default" },
            artist = sp.getString(KEY_RINGTONE_ARTIST, "").orEmpty(),
            durationSec = sp.getFloat(KEY_RINGTONE_DURATION_SEC, 0f).coerceAtLeast(0f),
            trimStartSec = sp.getFloat(KEY_RINGTONE_TRIM_START_SEC, 0f).coerceAtLeast(0f),
            trimEndSec = sp.getFloat(KEY_RINGTONE_TRIM_END_SEC, 0f).coerceAtLeast(0f),
            volume = sp.getFloat(KEY_RINGTONE_VOLUME, 1f).coerceIn(0f, 1f),
            vibrate = sp.getBoolean(KEY_RINGTONE_VIBRATE, true)
        )
        _ringtoneFlow.value = cfg
        return cfg
    }

    fun hasValidCustomRingtone(context: Context): Boolean {
        val cfg = getRingtoneConfig(context)
        if (!cfg.useCustom) return false
        return resolvePlayableRingtoneUri(context, cfg) != null
    }

    fun resolvePlayableRingtoneUri(
        context: Context,
        config: InAppRingtoneConfig = getRingtoneConfig(context)
    ): Uri? {
        if (!config.useCustom) return null
        if (config.internalFilePath.isNotBlank()) {
            val f = File(config.internalFilePath)
            if (f.exists() && f.isFile && f.length() > 0L) {
                return Uri.fromFile(f)
            }
        }
        val raw = config.sourceUri.trim()
        if (raw.isNotBlank()) {
            val parsed = try { Uri.parse(raw) } catch (_: Throwable) { null }
            if (parsed != null) {
                // Probe accessibility so stale/revoked MediaStore URIs safely fall back
                val readable = try {
                    context.contentResolver.openAssetFileDescriptor(parsed, "r")?.use { true } ?: false
                } catch (_: Throwable) {
                    false
                }
                if (readable) return parsed
            }
        }
        return null
    }

    /**
     * Copies local ringtone audio (when <= 25 MB) into app-private storage cleanly so lock-screen
     * incoming calls work even if downloads are moved or storage permission changes later.
     * Should be invoked off the main thread.
     */
    fun saveCustomLocalRingtone(
        context: Context,
        sourceUri: Uri,
        rawTitle: String,
        artist: String = "Local Device Music",
        durationSec: Float,
        trimStartSec: Float,
        trimEndSec: Float
    ): InAppRingtoneConfig? {
        val app = context.applicationContext
        val dir = File(app.filesDir, INTERNAL_AUDIO_DIR).apply { mkdirs() }
        val cleanTitle = rawTitle.trim().substringBeforeLast('.').ifBlank { "Custom Ringtone" }.take(120)

        var internalPath = ""
        try {
            val mime = app.contentResolver.getType(sourceUri).orEmpty().lowercase()
            val ext = when {
                mime.contains("mp4") || mime.contains("m4a") || mime.contains("aac") -> "m4a"
                mime.contains("ogg") -> "ogg"
                mime.contains("wav") -> "wav"
                mime.contains("flac") -> "flac"
                else -> "mp3"
            }
            val tempFile = File(dir, "ringtone_tmp_${System.currentTimeMillis()}.$ext")
            var totalBytes = 0L
            var exceedsCap = false

            app.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        totalBytes += read
                        if (totalBytes > MAX_INTERNAL_RINGTONE_BYTES) {
                            exceedsCap = true
                            break
                        }
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            }

            if (!exceedsCap && totalBytes > 0L && tempFile.exists()) {
                val finalFile = File(dir, "custom_ringtone_${System.currentTimeMillis()}.$ext")
                if (tempFile.renameTo(finalFile)) {
                    // Remove stale cached files after new file is safely committed
                    dir.listFiles()?.forEach { child ->
                        if (child.name.startsWith("custom_ringtone_") && child.absolutePath != finalFile.absolutePath) {
                            child.delete()
                        }
                    }
                    internalPath = finalFile.absolutePath
                } else {
                    tempFile.delete()
                }
            } else {
                tempFile.delete()
            }
        } catch (e: Throwable) {
            Log.w(TAG, "Internal ringtone cache copy fell back to URI: ${e.message}")
        }

        // Verify at least internal file OR readable URI before committing
        val canReadSource = internalPath.isNotBlank() || try {
            app.contentResolver.openAssetFileDescriptor(sourceUri, "r")?.use { true } ?: false
        } catch (_: Throwable) {
            false
        }
        if (!canReadSource) return null

        val safeStart = trimStartSec.coerceAtLeast(0f)
        val safeEnd = trimEndSec.coerceAtLeast(safeStart)
        val current = getRingtoneConfig(app)
        val updated = current.copy(
            useCustom = true,
            sourceUri = sourceUri.toString(),
            internalFilePath = internalPath,
            title = cleanTitle,
            artist = artist.trim().ifBlank { "Local Device Music" },
            durationSec = durationSec.coerceAtLeast(safeEnd),
            trimStartSec = safeStart,
            trimEndSec = safeEnd
        )
        persistRingtoneConfig(app, updated)
        return updated
    }

    fun updateRingtonePlaybackSettings(
        context: Context,
        volume: Float? = null,
        vibrate: Boolean? = null
    ): InAppRingtoneConfig {
        val current = getRingtoneConfig(context)
        val updated = current.copy(
            volume = (volume ?: current.volume).coerceIn(0f, 1f),
            vibrate = vibrate ?: current.vibrate
        )
        persistRingtoneConfig(context.applicationContext, updated)
        return updated
    }

    fun resetRingtoneToDefault(context: Context): InAppRingtoneConfig {
        val app = context.applicationContext
        try {
            val dir = File(app.filesDir, INTERNAL_AUDIO_DIR)
            if (dir.exists()) {
                dir.listFiles()?.forEach { child ->
                    if (child.name.startsWith("custom_ringtone_") || child.name.startsWith("ringtone_tmp_")) {
                        child.delete()
                    }
                }
            }
        } catch (_: Throwable) {}

        val current = getRingtoneConfig(app)
        val updated = current.copy(
            useCustom = false,
            sourceUri = "",
            internalFilePath = "",
            title = "System Default",
            artist = "",
            durationSec = 0f,
            trimStartSec = 0f,
            trimEndSec = 0f
        )
        persistRingtoneConfig(app, updated)
        return updated
    }

    private fun persistRingtoneConfig(app: Context, cfg: InAppRingtoneConfig) {
        app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().apply {
            putBoolean(KEY_RINGTONE_USE_CUSTOM, cfg.useCustom)
            putString(KEY_RINGTONE_SOURCE_URI, cfg.sourceUri)
            putString(KEY_RINGTONE_INTERNAL_PATH, cfg.internalFilePath)
            putString(KEY_RINGTONE_TITLE, cfg.title)
            putString(KEY_RINGTONE_ARTIST, cfg.artist)
            putFloat(KEY_RINGTONE_DURATION_SEC, cfg.durationSec)
            putFloat(KEY_RINGTONE_TRIM_START_SEC, cfg.trimStartSec)
            putFloat(KEY_RINGTONE_TRIM_END_SEC, cfg.trimEndSec)
            putFloat(KEY_RINGTONE_VOLUME, cfg.volume)
            putBoolean(KEY_RINGTONE_VIBRATE, cfg.vibrate)
            apply()
        }
        _ringtoneFlow.value = cfg
    }

    fun getCallerTuneConfig(context: Context): CallerTuneConfig? {
        val app = context.applicationContext
        val sp = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val url = sp.getString(KEY_CT_AUDIO_URL, "").orEmpty()
        val title = sp.getString(KEY_CT_TITLE, "").orEmpty()
        if (!isValidCallerTune(url, title)) {
            _callerTuneFlow.value = null
            return null
        }
        val cfg = CallerTuneConfig(
            trackId = sp.getString(KEY_CT_TRACK_ID, "").orEmpty(),
            title = title,
            artist = sp.getString(KEY_CT_ARTIST, "").orEmpty(),
            album = sp.getString(KEY_CT_ALBUM, "").orEmpty(),
            coverUrl = sp.getString(KEY_CT_COVER_URL, "").orEmpty(),
            audioUrl = normalizeMusicStreamUrl(url),
            startSec = sp.getInt(KEY_CT_START_SEC, 0).coerceAtLeast(0),
            durationSec = sp.getInt(KEY_CT_DURATION_SEC, 20).coerceIn(5, 60)
        )
        _callerTuneFlow.value = cfg
        return cfg
    }

    fun saveCallerTuneSelection(context: Context, selection: AttachedMusicSelection?): CallerTuneConfig? {
        val app = context.applicationContext
        val sp = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (selection == null || !isValidCallerTune(selection.audioUrl, selection.title)) {
            sp.edit().apply {
                remove(KEY_CT_TRACK_ID)
                remove(KEY_CT_TITLE)
                remove(KEY_CT_ARTIST)
                remove(KEY_CT_ALBUM)
                remove(KEY_CT_COVER_URL)
                remove(KEY_CT_AUDIO_URL)
                remove(KEY_CT_START_SEC)
                remove(KEY_CT_DURATION_SEC)
                apply()
            }
            _callerTuneFlow.value = null
            return null
        }
        val normalizedUrl = normalizeMusicStreamUrl(selection.audioUrl)
        val cfg = CallerTuneConfig(
            trackId = selection.trackId.trim(),
            title = selection.title.trim(),
            artist = selection.artist.trim(),
            album = selection.album.trim(),
            coverUrl = selection.coverUrl.trim(),
            audioUrl = normalizedUrl,
            startSec = selection.startSec.coerceAtLeast(0),
            durationSec = selection.durationSec.coerceIn(5, 60)
        )
        sp.edit().apply {
            putString(KEY_CT_TRACK_ID, cfg.trackId)
            putString(KEY_CT_TITLE, cfg.title)
            putString(KEY_CT_ARTIST, cfg.artist)
            putString(KEY_CT_ALBUM, cfg.album)
            putString(KEY_CT_COVER_URL, cfg.coverUrl)
            putString(KEY_CT_AUDIO_URL, cfg.audioUrl)
            putInt(KEY_CT_START_SEC, cfg.startSec)
            putInt(KEY_CT_DURATION_SEC, cfg.durationSec)
            apply()
        }
        _callerTuneFlow.value = cfg
        return cfg
    }

    fun fromUserProfile(profile: UserProfile?): CallerTuneConfig? {
        if (profile == null) return null
        if (!isValidCallerTune(profile.callertuneAudioUrl, profile.callertuneTitle)) return null
        return CallerTuneConfig(
            trackId = profile.callertuneTrackId.orEmpty(),
            title = profile.callertuneTitle.orEmpty(),
            artist = profile.callertuneArtist.orEmpty(),
            album = profile.callertuneAlbum.orEmpty(),
            coverUrl = profile.callertuneCoverUrl.orEmpty(),
            audioUrl = normalizeMusicStreamUrl(profile.callertuneAudioUrl),
            startSec = profile.callertuneStartSec.coerceAtLeast(0),
            durationSec = profile.callertuneDurationSec.coerceIn(5, 60)
        )
    }

    fun syncCallerTuneFromProfile(context: Context, profile: UserProfile?) {
        val remote = fromUserProfile(profile)
        val app = context.applicationContext
        if (remote == null) {
            saveCallerTuneSelection(app, null)
        } else {
            saveCallerTuneSelection(
                app,
                AttachedMusicSelection(
                    trackId = remote.trackId,
                    title = remote.title,
                    artist = remote.artist,
                    album = remote.album,
                    coverUrl = remote.coverUrl,
                    audioUrl = remote.audioUrl,
                    startSec = remote.startSec,
                    durationSec = remote.durationSec,
                    totalTrackSec = remote.startSec + remote.durationSec,
                    showLyricsSticker = false
                )
            )
        }
    }
}
