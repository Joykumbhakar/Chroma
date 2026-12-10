package com.chroma.studio.chat.data

import android.content.Context
import android.util.Log
import coil.imageLoader
import coil.request.ImageRequest
import com.chroma.studio.model.ChatMessage
import com.chroma.studio.model.ChatRoom
import com.google.firebase.auth.FirebaseAuth
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

/**
 * Per-account isolated offline message cache and pre-loading engine for Oscellion.
 *
 * WhatsApp-grade Frame-0 Architecture:
 * - L1 RAM: `memoryCache`, `cachedRecentChatsByUser`, and `decryptedTextMemoryCache`
 *   for 0ms UI state hydration.
 * - L2 Disk: WAL-mode SQLite (`ChatSQLiteStore`) supporting unlimited local history,
 *   single-row upserts, paged older message queries, and persisted E2EE plaintexts.
 * - Fallback: Atomic per-account JSON files under `u_<uid>/` for legacy migration and
 *   bare-JVM unit tests (`testCacheDir != null`).
 *
 * Security & Multi-Account Isolation:
 * - Every memory, SQLite, and JSON cache entry is strictly partitioned by Firebase UID.
 * - Logout wipes L1 memory, SQLite tables, and disk directories immediately.
 */
object ChatLocalCacheManager {
    private const val TAG = "ChatLocalCache"
    private const val CACHE_DIR_NAME = "chat_messages_cache"
    private const val MEDIA_CACHE_DIR_NAME = "chat_media_cache"
    private const val RECENT_CHATS_FILE_NAME = "recent_chats_cache.json"
    private const val DECRYPTED_TEXTS_FILE_NAME = "decrypted_texts_cache.json"
    private const val ROOM_WATERMARKS_FILE_NAME = "room_watermarks_cache.json"
    private const val VIEW_ONCE_OPENED_FILE_NAME = "view_once_opened.json"
    private const val MAX_WATERMARK_IDS = 64
    const val DEFAULT_MEMORY_PAGE_SIZE = 60
    private const val MAX_JSON_FALLBACK_MESSAGES = 2000

    private data class ViewOnceOpenedLedger(
        val entries: Map<String, Long> = emptyMap()
    )

    private data class LocalRoomWatermark(
        val lastReadMessageTs: Long = 0L,
        val readMessageIds: List<String> = emptyList(),
        val recentPushIds: List<String> = emptyList()
    )

    private val gson by lazy { Gson() }
    private val memoryCache = ConcurrentHashMap<String, List<ChatMessage>>()
    private val cachedRecentChatsByUser = ConcurrentHashMap<String, List<ChatRoom>>()
    private val decryptedTextMemoryCache = ConcurrentHashMap<String, String>()
    private val watermarksByUser = ConcurrentHashMap<String, ConcurrentHashMap<String, LocalRoomWatermark>>()
    private val viewOnceOpenedByUser = ConcurrentHashMap<String, ConcurrentHashMap<String, Long>>()
    private val viewOnceDiskLock = Any()
    private val cacheScope = CoroutineScope(Dispatchers.IO)
    private val activeDownloads = ConcurrentHashMap.newKeySet<String>()

    @Volatile
    private var legacyPurged = false

    @androidx.annotation.VisibleForTesting
    var testCacheDir: File? = null

    internal fun isTestEnvironment(): Boolean = testCacheDir != null

    private fun resolveUserId(userId: String?): String? {
        if (!userId.isNullOrBlank()) return userId
        if (testCacheDir != null) return "test_user"
        return try {
            FirebaseAuth.getInstance().currentUser?.uid?.takeIf { it.isNotBlank() }
        } catch (_: Throwable) {
            null
        }
    }

    private fun safeSegment(raw: String): String {
        return raw.replace(Regex("[^a-zA-Z0-9._-]"), "_")
    }

    private fun memKey(uid: String, roomId: String): String = "$uid::$roomId"

    private fun decryptMemKey(uid: String, cacheKey: String): String = "$uid::$cacheKey"

    private fun logE(tag: String, msg: String, e: Throwable? = null) {
        if (testCacheDir != null) return
        try {
            if (e != null) Log.e(tag, msg, e) else Log.e(tag, msg)
        } catch (_: Throwable) {}
    }

    private fun logW(tag: String, msg: String) {
        if (testCacheDir != null) return
        try {
            Log.w(tag, msg)
        } catch (_: Throwable) {}
    }

    private fun getRootCacheDir(context: Context): File {
        val dir = testCacheDir?.let { File(it, CACHE_DIR_NAME) } ?: File(context.filesDir, CACHE_DIR_NAME)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        if (!legacyPurged) {
            legacyPurged = true
            purgeLegacyUnscopedFiles(dir)
        }
        return dir
    }

    /**
     * Deletes any legacy unscoped cache files written by older app versions so they
     * can never be read by a different logged-in account.
     */
    private fun purgeLegacyUnscopedFiles(rootDir: File) {
        try {
            rootDir.listFiles()?.forEach { file ->
                if (file.isFile && (file.name == RECENT_CHATS_FILE_NAME || file.name.startsWith("room_"))) {
                    file.delete()
                }
            }
        } catch (_: Exception) {}
    }

    private fun getUserCacheDir(context: Context, uid: String): File {
        val dir = File(getRootCacheDir(context), "u_${safeSegment(uid)}")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    private fun getRoomFile(context: Context, uid: String, roomId: String): File {
        return File(getUserCacheDir(context, uid), "room_${safeSegment(roomId)}.json")
    }

    private fun getDecryptedFile(context: Context, uid: String): File {
        return File(getUserCacheDir(context, uid), DECRYPTED_TEXTS_FILE_NAME)
    }

    private fun getWatermarksFile(context: Context, uid: String): File {
        return File(getUserCacheDir(context, uid), ROOM_WATERMARKS_FILE_NAME)
    }

    private fun getViewOnceOpenedFile(context: Context, uid: String): File {
        return File(getUserCacheDir(context, uid), VIEW_ONCE_OPENED_FILE_NAME)
    }

    private fun getOrLoadViewOnceOpened(
        context: Context,
        uid: String
    ): ConcurrentHashMap<String, Long> {
        viewOnceOpenedByUser[uid]?.let { return it }
        val loaded = ConcurrentHashMap<String, Long>()
        synchronized(viewOnceDiskLock) {
            viewOnceOpenedByUser[uid]?.let { return it }
            try {
                val file = getViewOnceOpenedFile(context, uid)
                if (file.exists()) {
                    val ledger = gson.fromJson(file.readText(Charsets.UTF_8), ViewOnceOpenedLedger::class.java)
                    ledger?.entries?.forEach { (msgId, ts) ->
                        if (msgId.isNotBlank() && ts > 0L) {
                            loaded[msgId] = ts
                        }
                    }
                }
            } catch (_: Exception) {}
            val raced = viewOnceOpenedByUser.putIfAbsent(uid, loaded)
            return raced ?: loaded
        }
    }

    private fun persistViewOnceOpened(context: Context, uid: String, map: ConcurrentHashMap<String, Long>) {
        synchronized(viewOnceDiskLock) {
            try {
                val file = getViewOnceOpenedFile(context, uid)
                val dir = file.parentFile
                if (dir != null && !dir.exists()) dir.mkdirs()
                val snapshot = map.entries
                    .sortedByDescending { it.value }
                    .take(2000)
                    .associate { it.key to it.value }
                val tempFile = File(dir, "${file.name}.tmp")
                tempFile.writeText(gson.toJson(ViewOnceOpenedLedger(snapshot)), Charsets.UTF_8)
                if (file.exists()) file.delete()
                if (!tempFile.renameTo(file)) {
                    tempFile.copyTo(file, overwrite = true)
                    tempFile.delete()
                }
            } catch (e: Exception) {
                logE(TAG, "Failed persisting view-once ledger for $uid", e)
            }
        }
    }

    fun isViewOnceOpenedLocally(
        context: Context,
        messageId: String,
        userId: String? = null
    ): Boolean {
        if (messageId.isBlank()) return false
        val uid = resolveUserId(userId) ?: return false
        return getOrLoadViewOnceOpened(context, uid).containsKey(messageId)
    }

    fun applyLocalViewOnceState(
        context: Context,
        messages: List<ChatMessage>,
        userId: String? = null
    ): List<ChatMessage> {
        if (messages.isEmpty()) return messages
        val uid = resolveUserId(userId) ?: return messages
        val openedMap = getOrLoadViewOnceOpened(context, uid)
        if (openedMap.isEmpty()) return messages
        var modified = false
        val result = messages.map { msg ->
            if (!msg.viewOnce) {
                msg
            } else {
                val openedTs = openedMap[msg.id]
                if (openedTs != null && !msg.viewedOnceBy.containsKey(uid)) {
                    modified = true
                    msg.copy(
                        viewedOnceBy = msg.viewedOnceBy + (uid to openedTs),
                        readBy = msg.readBy + (uid to (msg.readBy[uid] ?: openedTs)),
                        isRead = true,
                        text = if (msg.senderId != uid) "" else msg.text
                    )
                } else {
                    msg
                }
            }
        }
        return if (modified) result else messages
    }

    private fun getOrLoadUserWatermarks(
        context: Context,
        uid: String
    ): ConcurrentHashMap<String, LocalRoomWatermark> {
        watermarksByUser[uid]?.let { return it }
        val loaded = ConcurrentHashMap<String, LocalRoomWatermark>()
        try {
            val file = getWatermarksFile(context, uid)
            if (file.exists()) {
                val json = file.readText(Charsets.UTF_8)
                if (json.isNotBlank()) {
                    val type = TypeToken.getParameterized(
                        Map::class.java,
                        String::class.java,
                        LocalRoomWatermark::class.java
                    ).type
                    val parsed: Map<String, LocalRoomWatermark>? = gson.fromJson(json, type)
                    parsed?.forEach { (k, v) -> loaded[k] = v }
                }
            }
        } catch (_: Exception) {}
        val existing = watermarksByUser.putIfAbsent(uid, loaded)
        return existing ?: loaded
    }

    private fun persistUserWatermarks(
        context: Context,
        uid: String,
        map: ConcurrentHashMap<String, LocalRoomWatermark>
    ) {
        val snapshot = HashMap(map)
        val writeBlock = {
            try {
                val dir = getUserCacheDir(context, uid)
                if (!dir.exists()) dir.mkdirs()
                val file = getWatermarksFile(context, uid)
                val tempFile = File(dir, "${file.name}.tmp")
                tempFile.writeText(gson.toJson(snapshot), Charsets.UTF_8)
                if (file.exists()) file.delete()
                if (!tempFile.renameTo(file)) {
                    tempFile.copyTo(file, overwrite = true)
                    tempFile.delete()
                }
            } catch (_: Exception) {}
        }
        if (testCacheDir != null) {
            writeBlock()
        } else {
            cacheScope.launch { writeBlock() }
        }
    }

    fun getMediaCacheDir(context: Context): File {
        val dir = testCacheDir?.let { File(it, MEDIA_CACHE_DIR_NAME) } ?: File(context.filesDir, MEDIA_CACHE_DIR_NAME)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    fun urlToCacheFileName(url: String): String {
        return try {
            val md = MessageDigest.getInstance("SHA-256")
            val hashBytes = md.digest(url.toByteArray(Charsets.UTF_8))
            val hex = hashBytes.take(16).joinToString("") { "%02x".format(it) }
            val cleanPath = url.substringBefore('?').substringBefore('#')
            val ext = cleanPath.substringAfterLast('.', "").lowercase()
            val safeExt = if (ext.length in 2..5 && ext.all { it.isLetterOrDigit() }) ext else "bin"
            "media_${hex}.$safeExt"
        } catch (e: Exception) {
            "media_${url.hashCode().toLong() and 0xFFFFFFFFL}.bin"
        }
    }

    fun getCachedMediaFile(context: Context, url: String?): File? {
        if (url.isNullOrBlank()) return null
        if (url.startsWith("file://")) {
            val f = File(url.removePrefix("file://"))
            return if (f.exists() && f.length() > 0L) f else null
        }
        if (url.startsWith("/") && !url.startsWith("http")) {
            val f = File(url)
            return if (f.exists() && f.length() > 0L) f else null
        }
        if (!url.startsWith("http://") && !url.startsWith("https://")) return null
        val targetFile = File(getMediaCacheDir(context), urlToCacheFileName(url))
        return if (targetFile.exists() && targetFile.length() > 0L) targetFile else null
    }

    fun getOfflineSafeMediaUrl(context: Context, url: String?): String {
        if (url.isNullOrBlank()) return ""
        val cached = getCachedMediaFile(context, url)
        if (cached != null) {
            return "file://${cached.absolutePath}"
        }
        return url
    }

    fun cacheMediaFile(context: Context, url: String) {
        if (testCacheDir != null) return
        if (url.isBlank() || (!url.startsWith("http://") && !url.startsWith("https://"))) return
        val targetFile = File(getMediaCacheDir(context), urlToCacheFileName(url))
        if (targetFile.exists() && targetFile.length() > 0L) return

        if (!activeDownloads.add(url)) return

        cacheScope.launch {
            try {
                val tempFile = File(targetFile.parentFile, "${targetFile.name}.tmp")
                val conn = URL(url).openConnection() as HttpURLConnection
                conn.connectTimeout = 15000
                conn.readTimeout = 25000
                conn.instanceFollowRedirects = true
                conn.doInput = true
                conn.connect()

                if (conn.responseCode in 200..299) {
                    conn.inputStream.use { input ->
                        tempFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                    if (tempFile.exists() && tempFile.length() > 0L) {
                        if (targetFile.exists()) targetFile.delete()
                        if (!tempFile.renameTo(targetFile)) {
                            tempFile.copyTo(targetFile, overwrite = true)
                            tempFile.delete()
                        }
                    }
                }
                conn.disconnect()

                val ext = targetFile.extension.lowercase()
                if (ext in listOf("jpg", "jpeg", "png", "webp", "gif") || url.contains("image", ignoreCase = true)) {
                    try {
                        val request = ImageRequest.Builder(context)
                            .data(targetFile)
                            .crossfade(false)
                            .build()
                        context.imageLoader.enqueue(request)
                    } catch (_: Exception) {}
                }
            } catch (e: Exception) {
                logW(TAG, "Failed to cache media from $url: ${e.message}")
            } finally {
                activeDownloads.remove(url)
            }
        }
    }

    fun cacheAllMediaForMessages(context: Context, messages: List<ChatMessage>) {
        if (testCacheDir != null) return
        val urlsToCache = mutableListOf<String>()
        for (msg in messages) {
            // Never pre-download or persist ephemeral View Once media to offline disk cache
            if (msg.viewOnce) continue
            if (!msg.imageUrl.isNullOrBlank()) urlsToCache.add(msg.imageUrl)
            if (!msg.mediaUrl.isNullOrBlank()) urlsToCache.add(msg.mediaUrl)
            if (!msg.storyThumbnailUrl.isNullOrBlank()) urlsToCache.add(msg.storyThumbnailUrl)
        }
        for (url in urlsToCache.distinct()) {
            if (url.startsWith("http://") || url.startsWith("https://")) {
                cacheMediaFile(context, url)
            }
        }
    }

    /**
     * Purges any cached local copy + Coil memory/disk cache entry for a View Once media URL
     * once the recipient opens it so the media cannot be recovered from offline storage.
     */
    @OptIn(coil.annotation.ExperimentalCoilApi::class)
    fun evictCachedMediaUrl(context: Context, url: String?) {
        if (url.isNullOrBlank()) return
        try {
            val file = File(getMediaCacheDir(context), urlToCacheFileName(url))
            if (file.exists()) file.delete()
            File(file.parentFile, "${file.name}.tmp").delete()
        } catch (_: Exception) {}
        if (testCacheDir == null && (url.startsWith("http://") || url.startsWith("https://"))) {
            try {
                context.imageLoader.memoryCache?.remove(coil.memory.MemoryCache.Key(url))
                context.imageLoader.diskCache?.remove(url)
            } catch (_: Exception) {}
        }
    }

    /**
     * Records a View Once open receipt locally in L1 memory + WAL SQLite/JSON cache immediately
     * so closing/reopening the app preserves Opened state even offline.
     */
    fun markViewOnceOpenedLocally(
        context: Context,
        roomId: String,
        messageId: String,
        viewerUid: String,
        openedAtMs: Long = System.currentTimeMillis(),
        userId: String? = null
    ) {
        val uid = resolveUserId(userId) ?: viewerUid.takeIf { it.isNotBlank() } ?: return
        if (roomId.isBlank() || messageId.isBlank() || viewerUid.isBlank()) return

        // Always record in persistent per-user View-Once ledger synchronously first so
        // rapid re-taps, offline sessions, page evictions, and app restarts never allow re-open.
        val openedMap = getOrLoadViewOnceOpened(context, uid)
        val effectiveOpenedAt = openedMap[messageId] ?: openedAtMs
        openedMap.putIfAbsent(messageId, effectiveOpenedAt)
        if (viewerUid != uid) {
            getOrLoadViewOnceOpened(context, viewerUid).putIfAbsent(messageId, effectiveOpenedAt)
        }

        val key = memKey(uid, roomId)
        val currentMsgs = memoryCache[key] ?: getCachedMessages(context, roomId, uid, DEFAULT_MEMORY_PAGE_SIZE)
        val updatedMsgs = if (currentMsgs.isNotEmpty()) {
            currentMsgs.map { msg ->
                if (msg.id == messageId && msg.viewOnce) {
                    val ts = msg.viewedOnceBy[viewerUid] ?: effectiveOpenedAt
                    val updatedViewed = msg.viewedOnceBy + (viewerUid to ts)
                    val updatedReadBy = msg.readBy + (viewerUid to (msg.readBy[viewerUid] ?: ts))
                    msg.copy(
                        viewedOnceBy = updatedViewed,
                        readBy = updatedReadBy,
                        isRead = true,
                        text = if (msg.senderId != viewerUid) "" else msg.text
                    )
                } else msg
            }.also { memoryCache[key] = it }
        } else {
            emptyList()
        }

        val persistBlock = {
            persistViewOnceOpened(context, uid, openedMap)
            if (updatedMsgs.isNotEmpty()) {
                if (ChatSQLiteStore.isAvailable(context)) {
                    ChatSQLiteStore.upsertMessages(context, uid, roomId, updatedMsgs, gson)
                } else {
                    writeLegacyRoomMessages(context, uid, roomId, updatedMsgs)
                }
            }
        }
        if (testCacheDir != null) {
            persistBlock()
        } else {
            cacheScope.launch { persistBlock() }
        }
    }

    fun getMemoryCachedMessages(roomId: String, userId: String? = null): List<ChatMessage>? {
        val uid = resolveUserId(userId) ?: return null
        return memoryCache[memKey(uid, roomId)]
    }

    private fun readLegacyRoomMessages(context: Context, uid: String, roomId: String): List<ChatMessage> {
        return try {
            val file = getRoomFile(context, uid, roomId)
            if (!file.exists()) return emptyList()
            val json = file.readText(Charsets.UTF_8)
            if (json.isBlank()) return emptyList()
            val type = TypeToken.getParameterized(List::class.java, ChatMessage::class.java).type
            gson.fromJson<List<ChatMessage>>(json, type) ?: emptyList()
        } catch (e: Exception) {
            logE(TAG, "Failed to read legacy cached messages for room $roomId", e)
            emptyList()
        }
    }

    private fun writeLegacyRoomMessages(context: Context, uid: String, roomId: String, messages: List<ChatMessage>) {
        try {
            val file = getRoomFile(context, uid, roomId)
            val dir = file.parentFile
            if (dir != null && !dir.exists()) dir.mkdirs()
            val tempFile = File(dir, "${file.name}.tmp")
            val json = gson.toJson(messages.take(MAX_JSON_FALLBACK_MESSAGES))
            tempFile.writeText(json, Charsets.UTF_8)
            if (file.exists()) file.delete()
            if (!tempFile.renameTo(file)) {
                tempFile.copyTo(file, overwrite = true)
                tempFile.delete()
            }
        } catch (e: Exception) {
            logE(TAG, "Failed to write fallback message cache for room $roomId", e)
        }
    }

    fun getCachedMessages(
        context: Context,
        roomId: String,
        userId: String? = null,
        limit: Int = DEFAULT_MEMORY_PAGE_SIZE
    ): List<ChatMessage> {
        val uid = resolveUserId(userId) ?: return emptyList()
        val effectiveLimit = limit.coerceAtLeast(1)
        val key = memKey(uid, roomId)

        memoryCache[key]?.let { cached ->
            if (cached.size >= effectiveLimit || isTestEnvironment()) {
                return applyLocalViewOnceState(context, cached.take(effectiveLimit), uid)
            }
            // If caller wants more than what is in L1 RAM, fall through to SQLite
        }

        // L2 WAL SQLite store (device)
        val sqliteMsgs = ChatSQLiteStore.getMessages(
            context = context,
            uid = uid,
            roomId = roomId,
            limit = effectiveLimit,
            beforeTimestamp = null,
            gson = gson
        )
        if (!sqliteMsgs.isNullOrEmpty()) {
            val reconciled = applyLocalViewOnceState(context, sqliteMsgs, uid)
            memoryCache[key] = reconciled.take(DEFAULT_MEMORY_PAGE_SIZE)
            return reconciled
        }

        // Fallback / legacy migration from JSON file
        val legacyMsgs = applyLocalViewOnceState(
            context,
            readLegacyRoomMessages(context, uid, roomId)
                .distinctBy { it.id }
                .sortedByDescending { it.timestamp },
            uid
        )
        if (legacyMsgs.isNotEmpty()) {
            memoryCache[key] = legacyMsgs.take(DEFAULT_MEMORY_PAGE_SIZE)
            if (ChatSQLiteStore.isAvailable(context)) {
                cacheScope.launch {
                    ChatSQLiteStore.upsertMessages(context, uid, roomId, legacyMsgs, gson)
                }
            }
            return legacyMsgs.take(effectiveLimit)
        }

        return applyLocalViewOnceState(context, memoryCache[key]?.take(effectiveLimit) ?: emptyList(), uid)
    }

    /**
     * Loads older locally-persisted messages strictly older than [beforeTimestamp]
     * from SQLite (or JSON fallback in tests), enabling instant scroll-up history paging
     * even in Airplane mode or before Firestore responds.
     */
    fun getOlderCachedMessages(
        context: Context,
        roomId: String,
        beforeTimestamp: Long,
        limit: Int = 40,
        userId: String? = null
    ): List<ChatMessage> {
        val uid = resolveUserId(userId) ?: return emptyList()
        val effectiveLimit = limit.coerceAtLeast(1)

        val sqliteOlder = ChatSQLiteStore.getMessages(
            context = context,
            uid = uid,
            roomId = roomId,
            limit = effectiveLimit,
            beforeTimestamp = beforeTimestamp,
            gson = gson
        )
        if (sqliteOlder != null) {
            return applyLocalViewOnceState(context, sqliteOlder, uid)
        }

        return applyLocalViewOnceState(
            context,
            readLegacyRoomMessages(context, uid, roomId)
                .asSequence()
                .filter { it.timestamp < beforeTimestamp }
                .distinctBy { it.id }
                .sortedByDescending { it.timestamp }
                .take(effectiveLimit)
                .toList(),
            uid
        )
    }

    fun saveMessages(context: Context, roomId: String, messages: List<ChatMessage>, userId: String? = null) {
        val uid = resolveUserId(userId) ?: return
        if (messages.isEmpty()) return

        val normalized = applyLocalViewOnceState(
            context = context,
            messages = messages
                .distinctBy { it.id }
                .sortedByDescending { it.timestamp },
            userId = uid
        )

        // Merge with existing L1 top window so partial updates never shrink RAM window unexpectedly
        val key = memKey(uid, roomId)
        val mergedRam = (normalized + (memoryCache[key] ?: emptyList()))
            .distinctBy { it.id }
            .sortedByDescending { it.timestamp }
            .take(DEFAULT_MEMORY_PAGE_SIZE)
        memoryCache[key] = mergedRam

        val writeBlock = {
            if (ChatSQLiteStore.isAvailable(context)) {
                ChatSQLiteStore.upsertMessages(context, uid, roomId, normalized, gson)
            } else {
                val existing = readLegacyRoomMessages(context, uid, roomId)
                val mergedDisk = (normalized + existing)
                    .distinctBy { it.id }
                    .sortedByDescending { it.timestamp }
                writeLegacyRoomMessages(context, uid, roomId, mergedDisk)
            }
            cacheAllMediaForMessages(context, normalized.take(DEFAULT_MEMORY_PAGE_SIZE))
        }

        if (testCacheDir != null) {
            writeBlock()
        } else {
            cacheScope.launch { writeBlock() }
        }
    }

    fun appendOrUpdateMessage(context: Context, roomId: String, message: ChatMessage, userId: String? = null) {
        val uid = resolveUserId(userId) ?: return
        val key = memKey(uid, roomId)
        val existingRam = memoryCache[key] ?: getCachedMessages(context, roomId, uid, DEFAULT_MEMORY_PAGE_SIZE)
        val updatedRam = (listOf(message) + existingRam.filter { it.id != message.id })
            .sortedByDescending { it.timestamp }
            .take(DEFAULT_MEMORY_PAGE_SIZE)
        memoryCache[key] = updatedRam

        val writeBlock = {
            if (ChatSQLiteStore.isAvailable(context)) {
                ChatSQLiteStore.upsertMessages(context, uid, roomId, listOf(message), gson)
            } else {
                val existingDisk = readLegacyRoomMessages(context, uid, roomId)
                val mergedDisk = (listOf(message) + existingDisk.filter { it.id != message.id })
                    .sortedByDescending { it.timestamp }
                writeLegacyRoomMessages(context, uid, roomId, mergedDisk)
            }
            cacheAllMediaForMessages(context, listOf(message))
        }

        if (testCacheDir != null) {
            writeBlock()
        } else {
            cacheScope.launch { writeBlock() }
        }
    }

    fun getPersistedPlaintext(context: Context, cacheKey: String, userId: String? = null): String? {
        if (cacheKey.isBlank()) return null
        val uid = resolveUserId(userId) ?: return null
        val mKey = decryptMemKey(uid, cacheKey)
        decryptedTextMemoryCache[mKey]?.let { return it }

        val sqliteHit = ChatSQLiteStore.getPlaintext(context, uid, cacheKey)
        if (sqliteHit != null) {
            decryptedTextMemoryCache[mKey] = sqliteHit
            return sqliteHit
        }

        if (testCacheDir != null) {
            try {
                val file = getDecryptedFile(context, uid)
                if (file.exists()) {
                    val json = file.readText(Charsets.UTF_8)
                    if (json.isNotBlank()) {
                        val type = TypeToken.getParameterized(
                            Map::class.java,
                            String::class.java,
                            String::class.java
                        ).type
                        val map: Map<String, String> = gson.fromJson(json, type) ?: emptyMap()
                        map.forEach { (k, v) -> decryptedTextMemoryCache[decryptMemKey(uid, k)] = v }
                        return map[cacheKey]
                    }
                }
            } catch (_: Exception) {}
        }
        return null
    }

    fun savePersistedPlaintext(context: Context, cacheKey: String, plainText: String, userId: String? = null) {
        if (cacheKey.isBlank()) return
        val uid = resolveUserId(userId) ?: return
        val mKey = decryptMemKey(uid, cacheKey)
        decryptedTextMemoryCache[mKey] = plainText

        val writeBlock = {
            if (ChatSQLiteStore.isAvailable(context)) {
                ChatSQLiteStore.savePlaintext(context, uid, cacheKey, plainText)
            } else if (testCacheDir != null) {
                try {
                    val file = getDecryptedFile(context, uid)
                    val map = if (file.exists()) {
                        val json = file.readText(Charsets.UTF_8)
                        val type = TypeToken.getParameterized(
                            MutableMap::class.java,
                            String::class.java,
                            String::class.java
                        ).type
                        gson.fromJson<MutableMap<String, String>>(json, type) ?: mutableMapOf()
                    } else {
                        mutableMapOf()
                    }
                    map[cacheKey] = plainText
                    val tempFile = File(file.parentFile, "${file.name}.tmp")
                    tempFile.writeText(gson.toJson(map), Charsets.UTF_8)
                    if (file.exists()) file.delete()
                    if (!tempFile.renameTo(file)) {
                        tempFile.copyTo(file, overwrite = true)
                        tempFile.delete()
                    }
                } catch (_: Exception) {}
            }
        }

        if (testCacheDir != null) {
            writeBlock()
        } else {
            cacheScope.launch { writeBlock() }
        }
    }

    fun preloadRooms(context: Context, roomIds: List<String>, userId: String? = null) {
        val uid = resolveUserId(userId) ?: return
        val task = {
            for (roomId in roomIds.take(15)) {
                val key = memKey(uid, roomId)
                val msgs = if (!memoryCache.containsKey(key)) {
                    getCachedMessages(context, roomId, uid, DEFAULT_MEMORY_PAGE_SIZE)
                } else {
                    memoryCache[key] ?: emptyList()
                }
                if (msgs.isNotEmpty()) {
                    cacheAllMediaForMessages(context, msgs)
                }
            }
        }
        if (testCacheDir != null) {
            task()
        } else {
            cacheScope.launch { task() }
        }
    }

    /**
     * Warms recent chats + top 15 rooms into L1 RAM cache immediately on app start
     * or account switch so tapping any conversation renders on Frame 0.
     */
    fun warmupOnStartup(context: Context, userId: String? = null) {
        val uid = resolveUserId(userId) ?: return
        val task = {
            val rooms = getCachedRecentChats(context, uid)
            if (rooms.isNotEmpty()) {
                preloadRooms(context, rooms.map { it.id }, uid)
            }
        }
        if (testCacheDir != null) {
            task()
        } else {
            cacheScope.launch { task() }
        }
    }

    /**
     * Retrieves cached recent chat rooms strictly scoped to [userId].
     * Never returns rooms belonging to any other account.
     */
    fun getCachedRecentChats(context: Context, userId: String? = null): List<ChatRoom> {
        val uid = resolveUserId(userId) ?: return emptyList()
        cachedRecentChatsByUser[uid]?.let { list ->
            return list.filter { uid in it.participants }
        }

        val sqliteRooms = ChatSQLiteStore.getRecentRooms(context, uid, gson)
        if (!sqliteRooms.isNullOrEmpty()) {
            val owned = sqliteRooms.filter { uid in it.participants }
            cachedRecentChatsByUser[uid] = owned
            return owned
        }

        return try {
            val file = File(getUserCacheDir(context, uid), RECENT_CHATS_FILE_NAME)
            if (!file.exists()) return emptyList()
            val json = file.readText(Charsets.UTF_8)
            if (json.isBlank()) return emptyList()
            val type = TypeToken.getParameterized(List::class.java, ChatRoom::class.java).type
            val rawChats: List<ChatRoom> = gson.fromJson(json, type) ?: emptyList()
            val ownedChats = rawChats.filter { uid in it.participants }
            cachedRecentChatsByUser[uid] = ownedChats
            if (ownedChats.isNotEmpty() && ChatSQLiteStore.isAvailable(context)) {
                cacheScope.launch {
                    ChatSQLiteStore.replaceUserRooms(context, uid, ownedChats, gson)
                }
            }
            ownedChats
        } catch (e: Exception) {
            logE(TAG, "Failed to load cached recent chats for user $uid", e)
            emptyList()
        }
    }

    /**
     * Persists recent chats strictly for [userId]. When [chats] is empty, deletes the
     * user's cached records so stale conversations never linger.
     */
    fun saveRecentChats(context: Context, chats: List<ChatRoom>, userId: String? = null) {
        val uid = resolveUserId(userId) ?: return
        val ownedChats = chats.filter { uid in it.participants }
        cachedRecentChatsByUser[uid] = ownedChats

        val writeBlock = {
            if (ChatSQLiteStore.isAvailable(context)) {
                ChatSQLiteStore.replaceUserRooms(context, uid, ownedChats, gson)
            } else {
                try {
                    val dir = getUserCacheDir(context, uid)
                    val file = File(dir, RECENT_CHATS_FILE_NAME)
                    if (ownedChats.isEmpty()) {
                        if (file.exists()) file.delete()
                    } else {
                        if (!dir.exists()) dir.mkdirs()
                        val tempFile = File(dir, "${file.name}.tmp")
                        val json = gson.toJson(ownedChats)
                        tempFile.writeText(json, Charsets.UTF_8)
                        if (file.exists()) file.delete()
                        if (!tempFile.renameTo(file)) {
                            tempFile.copyTo(file, overwrite = true)
                            tempFile.delete()
                        }
                    }
                } catch (e: Exception) {
                    logE(TAG, "Failed to save recent chats cache for user $uid", e)
                }
            }
        }

        if (testCacheDir != null) {
            writeBlock()
        } else {
            cacheScope.launch { writeBlock() }
        }
    }

    /**
     * Checks whether an incoming push [messageId] (or timestamp when [messageId] is absent)
     * was already processed or marked read locally.
     */
    fun isPushAlreadyProcessedOrSeen(
        context: Context,
        roomId: String,
        messageId: String?,
        timestampMs: Long = 0L,
        userId: String? = null
    ): Boolean {
        val uid = resolveUserId(userId) ?: return false
        if (roomId.isBlank()) return false
        val wm = getOrLoadUserWatermarks(context, uid)[roomId]
        val cleanMsgId = messageId?.trim().orEmpty()
        if (cleanMsgId.isNotEmpty()) {
            if (wm != null && (cleanMsgId in wm.readMessageIds || cleanMsgId in wm.recentPushIds)) {
                return true
            }
            val cachedMsgs = memoryCache[memKey(uid, roomId)]
            if (cachedMsgs != null && cachedMsgs.any {
                    it.id == cleanMsgId && (it.isRead || it.readBy.containsKey(uid))
                }
            ) {
                return true
            }
            return false
        }
        return timestampMs > 0L && wm != null && wm.lastReadMessageTs >= timestampMs
    }

    /**
     * Returns whether [messageId] was explicitly marked read locally for [roomId].
     */
    fun isMessageIdKnownRead(
        context: Context,
        roomId: String,
        messageId: String?,
        userId: String? = null
    ): Boolean {
        val uid = resolveUserId(userId) ?: return false
        val cleanId = messageId?.trim().orEmpty()
        if (roomId.isBlank() || cleanId.isEmpty()) return false
        val wm = getOrLoadUserWatermarks(context, uid)[roomId]
        if (wm != null && cleanId in wm.readMessageIds) return true
        val cached = memoryCache[memKey(uid, roomId)]
        return cached?.any { it.id == cleanId && (it.isRead || it.readBy.containsKey(uid)) } == true
    }

    /**
     * Marks [roomId] as read synchronously in L1 RAM + local watermark + disk cache so UI unread
     * badges clear on Frame 0 and delayed FCM/cache snapshots never revert seen messages to unseen.
     */
    fun markRoomReadLocally(
        context: Context,
        roomId: String,
        latestMessageTimestampMs: Long = 0L,
        latestMessageId: String? = null,
        userId: String? = null
    ) {
        val uid = resolveUserId(userId) ?: return
        if (roomId.isBlank()) return
        val now = System.currentTimeMillis()
        val key = memKey(uid, roomId)

        val currentMsgs = memoryCache[key] ?: getCachedMessages(context, roomId, uid, DEFAULT_MEMORY_PAGE_SIZE)
        val isGroupRoom = roomId.startsWith("group_") ||
            (cachedRecentChatsByUser[uid]?.find { it.id == roomId }?.let { it.isGroup || it.participants.size > 2 } == true)

        val newlyReadIds = mutableListOf<String>()
        var maxMsgTs = latestMessageTimestampMs
        if (currentMsgs.isNotEmpty()) {
            val updatedMsgs = currentMsgs.map { msg ->
                if (msg.timestamp > maxMsgTs) maxMsgTs = msg.timestamp
                if (msg.senderId != uid) {
                    if (msg.id.isNotBlank()) newlyReadIds.add(msg.id)
                    val newReadBy = if (msg.readBy.containsKey(uid)) msg.readBy else (msg.readBy + (uid to now))
                    val newDeliveredTo = if (msg.deliveredTo.containsKey(uid)) msg.deliveredTo else (msg.deliveredTo + (uid to now))
                    msg.copy(
                        isDelivered = true,
                        isRead = if (!isGroupRoom) true else msg.isRead,
                        deliveredTo = newDeliveredTo,
                        readBy = newReadBy
                    )
                } else {
                    msg
                }
            }
            memoryCache[key] = updatedMsgs
            val persistMsgsBlock = {
                if (ChatSQLiteStore.isAvailable(context)) {
                    ChatSQLiteStore.upsertMessages(context, uid, roomId, updatedMsgs, gson)
                } else {
                    writeLegacyRoomMessages(context, uid, roomId, updatedMsgs)
                }
            }
            if (testCacheDir != null) {
                persistMsgsBlock()
            } else {
                cacheScope.launch { persistMsgsBlock() }
            }
        }

        val currentRooms = getCachedRecentChats(context, uid).toMutableList()
        val idx = currentRooms.indexOfFirst { it.id == roomId }
        var updatedRoom: ChatRoom? = null
        if (idx != -1) {
            val existing = currentRooms[idx]
            if (existing.lastMessageTime > maxMsgTs) maxMsgTs = existing.lastMessageTime
            if (!existing.lastMessageId.isNullOrBlank()) {
                newlyReadIds.add(existing.lastMessageId)
            }
            val updatedUnread = existing.unreadCount.toMutableMap()
            updatedUnread[uid] = 0
            val markRoomLastRead = if (existing.lastSender != null && existing.lastSender != uid && !existing.isGroup) {
                true
            } else {
                existing.lastMessageIsRead
            }
            updatedRoom = existing.copy(
                unreadCount = updatedUnread,
                lastMessageIsDelivered = true,
                lastMessageIsRead = markRoomLastRead
            )
            currentRooms[idx] = updatedRoom
            cachedRecentChatsByUser[uid] = currentRooms
            val persistRoomBlock = {
                if (ChatSQLiteStore.isAvailable(context)) {
                    ChatSQLiteStore.upsertRoom(context, uid, updatedRoom, gson)
                } else {
                    saveRecentChats(context, currentRooms, uid)
                }
            }
            if (testCacheDir != null) {
                persistRoomBlock()
            } else {
                cacheScope.launch { persistRoomBlock() }
            }
        }

        if (!latestMessageId.isNullOrBlank()) {
            newlyReadIds.add(latestMessageId)
        }
        val wmMap = getOrLoadUserWatermarks(context, uid)
        val prev = wmMap[roomId] ?: LocalRoomWatermark()
        val mergedReadIds = (prev.readMessageIds + newlyReadIds.filter { it.isNotBlank() })
            .distinct()
            .takeLast(MAX_WATERMARK_IDS)
        wmMap[roomId] = prev.copy(
            lastReadMessageTs = maxOf(prev.lastReadMessageTs, maxMsgTs),
            readMessageIds = mergedReadIds
        )
        persistUserWatermarks(context, uid, wmMap)
    }

    /**
     * Clears the read watermark for [roomId] when the user explicitly marks a conversation unread.
     */
    fun markRoomUnreadLocally(
        context: Context,
        roomId: String,
        userId: String? = null
    ) {
        val uid = resolveUserId(userId) ?: return
        if (roomId.isBlank()) return
        val wmMap = getOrLoadUserWatermarks(context, uid)
        val prev = wmMap[roomId]
        val currentRooms = getCachedRecentChats(context, uid).toMutableList()
        val idx = currentRooms.indexOfFirst { it.id == roomId }
        val lastMsgId = currentRooms.getOrNull(idx)?.lastMessageId
        if (prev != null) {
            wmMap[roomId] = prev.copy(
                lastReadMessageTs = 0L,
                readMessageIds = if (lastMsgId != null) prev.readMessageIds - lastMsgId else emptyList()
            )
            persistUserWatermarks(context, uid, wmMap)
        }
        if (idx != -1) {
            val existing = currentRooms[idx]
            val updatedUnread = existing.unreadCount.toMutableMap().apply {
                put(uid, maxOf(1, get(uid) ?: 0))
            }
            val updated = existing.copy(unreadCount = updatedUnread)
            currentRooms[idx] = updated
            cachedRecentChatsByUser[uid] = currentRooms
            val persistBlock = {
                if (ChatSQLiteStore.isAvailable(context)) {
                    ChatSQLiteStore.upsertRoom(context, uid, updated, gson)
                } else {
                    saveRecentChats(context, currentRooms, uid)
                }
            }
            if (testCacheDir != null) persistBlock() else cacheScope.launch { persistBlock() }
        }
    }

    /**
     * Reconciles a Firestore `observeRecentChats` emission with newer local FCM push updates
     * and local read watermarks so stale Firestore local cache snapshots never erase newly pushed
     * unread messages or re-open already-read rooms.
     */
    fun reconcileSnapshotRooms(
        context: Context,
        snapshotRooms: List<ChatRoom>,
        isFromCacheSnapshot: Boolean,
        hasPendingWrites: Boolean,
        userId: String? = null
    ): List<ChatRoom> {
        val uid = resolveUserId(userId) ?: return snapshotRooms
        val localCached = getCachedRecentChats(context, uid)
        val localById = localCached.associateBy { it.id }
        val wmMap = getOrLoadUserWatermarks(context, uid)

        val result = mutableListOf<ChatRoom>()
        val seenIds = HashSet<String>(snapshotRooms.size + localCached.size)

        for (remote in snapshotRooms) {
            seenIds.add(remote.id)
            val local = localById[remote.id]
            val wm = wmMap[remote.id]
            val localUnread = local?.unreadCount?.get(uid) ?: 0
            val remoteUnread = remote.unreadCount[uid] ?: 0
            val remoteReadLocally = remote.lastSender != uid &&
                !remote.lastMessageId.isNullOrBlank() &&
                wm != null &&
                remote.lastMessageId in wm.readMessageIds

            var reconciled = if (isFromCacheSnapshot && !hasPendingWrites && local != null && local.lastMessageTime > remote.lastMessageTime) {
                // Local push arrived while offline/killed before Firestore persistence caught up
                remote.copy(
                    lastMessage = local.lastMessage.ifBlank { remote.lastMessage },
                    lastMessageTime = local.lastMessageTime,
                    lastSender = local.lastSender ?: remote.lastSender,
                    lastMessageId = local.lastMessageId ?: remote.lastMessageId,
                    lastMessageIsDelivered = local.lastMessageIsDelivered || remote.lastMessageIsDelivered,
                    lastMessageIsRead = local.lastMessageIsRead,
                    unreadCount = if (localUnread > remoteUnread) {
                        remote.unreadCount.toMutableMap().apply { put(uid, localUnread) }
                    } else {
                        remote.unreadCount
                    }
                )
            } else {
                remote
            }

            if (remoteReadLocally && (reconciled.unreadCount[uid] ?: 0) > 0) {
                reconciled = reconciled.copy(
                    unreadCount = reconciled.unreadCount.toMutableMap().apply { put(uid, 0) },
                    lastMessageIsDelivered = true,
                    lastMessageIsRead = if (!reconciled.isGroup) true else reconciled.lastMessageIsRead
                )
            }
            result.add(reconciled)
        }

        if (isFromCacheSnapshot) {
            for (local in localCached) {
                if (local.id !in seenIds && !local.deletedBy.contains(uid) && !local.archivedBy.contains(uid)) {
                    result.add(local)
                }
            }
        }

        return result.sortedByDescending { it.lastMessageTime }
    }

    /**
     * Updates a cached conversation preview & unread badge immediately when an FCM push arrives,
     * so opening the chat list shows the new message before Firestore connects.
     * Synthesizes a room entry if not yet cached and ignores already-seen/duplicate pushes.
     */
    fun updateRoomOnIncomingPush(
        context: Context,
        roomId: String,
        senderId: String,
        lastMessagePreview: String,
        timestamp: Long,
        messageId: String? = null,
        incrementUnread: Boolean = true,
        userId: String? = null
    ) {
        val uid = resolveUserId(userId) ?: return
        if (roomId.isBlank()) return
        val cleanMsgId = messageId?.trim().orEmpty()
        val wmMap = getOrLoadUserWatermarks(context, uid)
        val prevWm = wmMap[roomId] ?: LocalRoomWatermark()

        if (cleanMsgId.isNotEmpty() && (cleanMsgId in prevWm.readMessageIds || cleanMsgId in prevWm.recentPushIds)) {
            return
        }
        if (cleanMsgId.isEmpty() && timestamp > 0L && prevWm.lastReadMessageTs >= timestamp) {
            return
        }
        if (cleanMsgId.isNotEmpty()) {
            val nextPushIds = (prevWm.recentPushIds + cleanMsgId).distinct().takeLast(MAX_WATERMARK_IDS)
            wmMap[roomId] = prevWm.copy(recentPushIds = nextPushIds)
            persistUserWatermarks(context, uid, wmMap)
        }

        val current = getCachedRecentChats(context, uid).toMutableList()
        val idx = current.indexOfFirst { it.id == roomId }
        val updated: ChatRoom
        if (idx == -1) {
            val inferredParticipants = listOfNotNull(uid, senderId.takeIf { it.isNotBlank() && it != uid }).distinct()
            updated = ChatRoom(
                id = roomId,
                isGroup = roomId.startsWith("group_"),
                participants = inferredParticipants,
                lastMessage = lastMessagePreview.ifBlank { "New message" },
                lastSender = senderId.ifBlank { null },
                lastMessageTime = timestamp,
                lastMessageId = cleanMsgId.ifBlank { null },
                lastMessageIsDelivered = true,
                lastMessageIsRead = false,
                unreadCount = if (incrementUnread && senderId != uid) mapOf(uid to 1) else mapOf(uid to 0)
            )
        } else {
            val existing = current[idx]
            val updatedUnread = existing.unreadCount.toMutableMap()
            if (incrementUnread && senderId != uid) {
                updatedUnread[uid] = (updatedUnread[uid] ?: 0) + 1
            }
            updated = existing.copy(
                lastMessage = lastMessagePreview.ifBlank { existing.lastMessage },
                lastMessageTime = maxOf(existing.lastMessageTime, timestamp),
                lastSender = senderId.ifBlank { existing.lastSender },
                lastMessageId = cleanMsgId.ifBlank { existing.lastMessageId },
                lastMessageIsDelivered = true,
                lastMessageIsRead = false,
                unreadCount = updatedUnread
            )
            current.removeAt(idx)
        }

        val sorted = (listOf(updated) + current).sortedByDescending { it.lastMessageTime }
        cachedRecentChatsByUser[uid] = sorted

        val writeBlock = {
            if (ChatSQLiteStore.isAvailable(context)) {
                ChatSQLiteStore.upsertRoom(context, uid, updated, gson)
            } else {
                saveRecentChats(context, sorted, uid)
            }
        }
        if (testCacheDir != null) {
            writeBlock()
        } else {
            cacheScope.launch { writeBlock() }
        }
    }

    fun clearRoom(context: Context, roomId: String, userId: String? = null) {
        val uid = resolveUserId(userId) ?: return
        memoryCache.remove(memKey(uid, roomId))
        val task = {
            try {
                ChatSQLiteStore.clearRoom(context, uid, roomId)
                val file = getRoomFile(context, uid, roomId)
                if (file.exists()) file.delete()
            } catch (e: Exception) {
                logE(TAG, "Failed to delete cache for room $roomId", e)
            }
        }
        if (testCacheDir != null) {
            task()
        } else {
            cacheScope.launch { task() }
        }
    }

    /**
     * Clears in-memory L1 cache on logout or account switch.
     */
    fun clearMemoryCache() {
        memoryCache.clear()
        cachedRecentChatsByUser.clear()
        decryptedTextMemoryCache.clear()
        watermarksByUser.clear()
        viewOnceOpenedByUser.clear()
    }

    /**
     * Full logout cleanup: wipes in-memory cache, SQLite tables, and cached chat files on disk
     * so no conversation list, messages, or decrypted plaintexts can ever leak to another account.
     */
    fun clearAllOnLogout(context: Context) {
        clearMemoryCache()
        val wipeBlock = {
            try {
                ChatSQLiteStore.clearAll(context)
                val root = testCacheDir?.let { File(it, CACHE_DIR_NAME) } ?: File(context.filesDir, CACHE_DIR_NAME)
                if (root.exists()) {
                    root.deleteRecursively()
                }
                legacyPurged = true
            } catch (e: Exception) {
                logE(TAG, "Failed to wipe chat disk cache on logout", e)
            }
        }
        if (testCacheDir != null) {
            wipeBlock()
        } else {
            cacheScope.launch { wipeBlock() }
        }
    }

    fun removeMessage(context: Context, roomId: String, messageId: String, userId: String? = null) {
        removeMessages(context, roomId, listOf(messageId), userId)
    }

    fun removeMessages(
        context: Context,
        roomId: String,
        messageIds: Collection<String>,
        userId: String? = null
    ) {
        val uid = resolveUserId(userId) ?: return
        val idSet = messageIds.map { it.trim() }.filter { it.isNotBlank() }.toSet()
        if (idSet.isEmpty()) return
        val key = memKey(uid, roomId)
        val current = memoryCache[key]
        if (current != null) {
            memoryCache[key] = current.filter { it.id !in idSet }
        }
        val task = {
            try {
                if (ChatSQLiteStore.isAvailable(context)) {
                    ChatSQLiteStore.removeMessages(context, uid, idSet)
                } else {
                    val existing = readLegacyRoomMessages(context, uid, roomId).filter { it.id !in idSet }
                    writeLegacyRoomMessages(context, uid, roomId, existing)
                }
            } catch (e: Exception) {
                logE(TAG, "Failed to remove ${idSet.size} messages from room $roomId cache", e)
            }
        }
        if (testCacheDir != null) {
            task()
        } else {
            cacheScope.launch { task() }
        }
    }

    /**
     * Persists an observed Firestore messages snapshot and, when authoritative (`!isFromCache`),
     * prunes any non-pending local messages inside the observed window that were deleted on the server.
     */
    fun saveObservedMessages(
        context: Context,
        roomId: String,
        messages: List<ChatMessage>,
        serverIds: Set<String>,
        isFromCache: Boolean,
        completeRoomSnapshot: Boolean,
        minTimestampIncluded: Long?,
        userId: String? = null
    ) {
        val uid = resolveUserId(userId) ?: return
        if (isFromCache) {
            if (messages.isNotEmpty()) {
                saveMessages(context, roomId, messages, uid)
            }
            return
        }

        val normalized = applyLocalViewOnceState(
            context = context,
            messages = messages
                .distinctBy { it.id }
                .sortedByDescending { it.timestamp },
            userId = uid
        )

        val key = memKey(uid, roomId)
        val existingRam = memoryCache[key] ?: emptyList()
        val preservedRam = if (completeRoomSnapshot) {
            existingRam.filter { it.id !in serverIds && (it.isPending || it.isError) }
        } else {
            existingRam.filter { existing ->
                existing.id !in serverIds && (
                    existing.isPending ||
                        existing.isError ||
                        (minTimestampIncluded != null && existing.timestamp < minTimestampIncluded)
                    )
            }
        }
        memoryCache[key] = (normalized + preservedRam)
            .distinctBy { it.id }
            .sortedByDescending { it.timestamp }
            .take(DEFAULT_MEMORY_PAGE_SIZE)

        val writeBlock = {
            if (ChatSQLiteStore.isAvailable(context)) {
                ChatSQLiteStore.pruneRoomMessagesOutsideSnapshot(
                    context = context,
                    uid = uid,
                    roomId = roomId,
                    serverIds = serverIds,
                    minTimestampIncluded = minTimestampIncluded,
                    isCompleteRoom = completeRoomSnapshot,
                    gson = gson
                )
                if (normalized.isNotEmpty()) {
                    ChatSQLiteStore.upsertMessages(context, uid, roomId, normalized, gson)
                }
            } else {
                val existingDisk = readLegacyRoomMessages(context, uid, roomId)
                val survivingDisk = existingDisk.filter { diskMsg ->
                    diskMsg.id in serverIds ||
                        diskMsg.isPending ||
                        diskMsg.isError ||
                        (!completeRoomSnapshot && minTimestampIncluded != null && diskMsg.timestamp < minTimestampIncluded)
                }
                val mergedDisk = (normalized + survivingDisk)
                    .distinctBy { it.id }
                    .sortedByDescending { it.timestamp }
                writeLegacyRoomMessages(context, uid, roomId, mergedDisk)
            }
            if (normalized.isNotEmpty()) {
                cacheAllMediaForMessages(context, normalized.take(DEFAULT_MEMORY_PAGE_SIZE))
            }
        }

        if (testCacheDir != null) {
            writeBlock()
        } else {
            cacheScope.launch { writeBlock() }
        }
    }

    /**
     * Synchronizes the cached room preview immediately after message deletion so the conversation
     * list reflects the updated `lastMessage` without waiting on a Firestore round-trip.
     */
    fun updateRoomPreviewLocally(
        context: Context,
        roomId: String,
        latestRemaining: ChatMessage?,
        previewText: String,
        clearPinned: Boolean = false,
        userId: String? = null
    ) {
        val uid = resolveUserId(userId) ?: return
        if (roomId.isBlank()) return
        val current = getCachedRecentChats(context, uid).toMutableList()
        val idx = current.indexOfFirst { it.id == roomId }
        if (idx == -1) return
        val existing = current[idx]
        val updated = existing.copy(
            lastMessage = previewText,
            lastMessageTime = latestRemaining?.timestamp ?: 0L,
            lastSender = latestRemaining?.senderId,
            lastMessageId = latestRemaining?.id,
            lastMessageIsRead = latestRemaining?.isRead ?: false,
            lastMessageIsDelivered = latestRemaining?.isDelivered ?: false,
            pinnedMessageId = if (clearPinned) null else existing.pinnedMessageId,
            pinnedMessageText = if (clearPinned) null else existing.pinnedMessageText,
            pinnedMessageBy = if (clearPinned) null else existing.pinnedMessageBy,
            pinnedAt = if (clearPinned) 0L else existing.pinnedAt
        )
        current[idx] = updated
        val sorted = current.sortedByDescending { it.lastMessageTime }
        cachedRecentChatsByUser[uid] = sorted
        val persistBlock = {
            if (ChatSQLiteStore.isAvailable(context)) {
                ChatSQLiteStore.upsertRoom(context, uid, updated, gson)
            } else {
                saveRecentChats(context, sorted, uid)
            }
        }
        if (testCacheDir != null) persistBlock() else cacheScope.launch { persistBlock() }
    }
}
