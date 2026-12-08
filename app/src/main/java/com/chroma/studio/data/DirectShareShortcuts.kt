package com.chroma.studio.data

import android.content.Context
import android.content.Intent
import androidx.core.app.Person
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.chroma.studio.R
import com.chroma.studio.ShareTargetActivity
import com.chroma.studio.model.ChatRoom
import com.chroma.studio.model.UserProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Publishes recent DM and Group conversations to Android's Sharing Shortcuts API
 * so contacts appear directly inside the OS Sharesheet alongside Oscellion.
 */
object DirectShareShortcuts {
    private const val SHARE_CATEGORY = "com.chroma.studio.category.SHARE_TARGET"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var lastPublishedFingerprint: String = ""

    @Volatile
    private var lastPublishedShortcutIds: List<String> = emptyList()

    internal data class ResolvedShortcutTarget(
        val room: ChatRoom,
        val peerUid: String?,
        val label: String
    )

    internal fun resolveShortcutEntries(
        rooms: List<ChatRoom>,
        profiles: Map<String, UserProfile>,
        currentUserId: String
    ): Pair<List<ResolvedShortcutTarget>, String> {
        val topRooms = rooms
            .filter { it.id.isNotBlank() }
            .sortedByDescending { it.lastMessageTime }
            .take(6)

        val resolvedEntries = topRooms.map { room ->
            val peerUid = if (!room.isGroup) {
                room.participants.firstOrNull { it != currentUserId }
            } else {
                null
            }
            val peerProfile = peerUid?.let { profiles[it] }
            val roomName = room.name.orEmpty().trim()
            val label = when {
                room.isGroup -> roomName.ifBlank { "Group Chat" }
                peerProfile != null && peerProfile.displayName.isNotBlank() -> peerProfile.displayName
                roomName.isNotBlank() -> roomName
                else -> "Oscellion Chat"
            }.take(40)
            ResolvedShortcutTarget(room, peerUid, label)
        }

        val fingerprint = resolvedEntries.joinToString("|") { entry ->
            "${entry.room.id}:${entry.peerUid.orEmpty()}:${entry.label}"
        }
        return resolvedEntries to fingerprint
    }

    fun publishRecentChatShortcuts(
        context: Context,
        rooms: List<ChatRoom>,
        profiles: Map<String, UserProfile>,
        currentUserId: String
    ) {
        if (currentUserId.isBlank() || rooms.isEmpty()) return
        val app = context.applicationContext

        val (resolvedEntries, fingerprint) = resolveShortcutEntries(rooms, profiles, currentUserId)
        if (resolvedEntries.isEmpty() || fingerprint == lastPublishedFingerprint) return
        lastPublishedFingerprint = fingerprint

        scope.launch {
            try {
                val maxAllowed = ShortcutManagerCompat.getMaxShortcutCountPerActivity(app)
                    .coerceIn(1, 6)
                val shortcuts = resolvedEntries.take(maxAllowed).map { (room, peerUid, label) ->
                    val launchIntent = Intent(app, ShareTargetActivity::class.java).apply {
                        action = Intent.ACTION_SEND
                    }
                    val person = Person.Builder()
                        .setName(label)
                        .setKey(peerUid ?: room.id)
                        .build()

                    ShortcutInfoCompat.Builder(app, IncomingShareParser.buildDirectShareShortcutId(room.id))
                        .setShortLabel(label)
                        .setLongLived(true)
                        .setCategories(setOf(SHARE_CATEGORY))
                        .setPerson(person)
                        .setIcon(IconCompat.createWithResource(app, R.mipmap.ic_launcher_round))
                        .setIntent(launchIntent)
                        .build()
                }
                if (shortcuts.isNotEmpty()) {
                    if (lastPublishedShortcutIds.isNotEmpty()) {
                        ShortcutManagerCompat.removeDynamicShortcuts(app, lastPublishedShortcutIds)
                    }
                    ShortcutManagerCompat.addDynamicShortcuts(app, shortcuts)
                    lastPublishedShortcutIds = shortcuts.map { it.id }
                }
            } catch (_: Throwable) {
                // Non-fatal: some OEM launchers restrict shortcut counts
            }
        }
    }
}
