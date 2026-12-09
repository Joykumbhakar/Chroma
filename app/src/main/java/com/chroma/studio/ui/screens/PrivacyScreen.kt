package com.chroma.studio.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.chroma.studio.chat.sound.SoundManager
import com.chroma.studio.model.UserProfile
import com.chroma.studio.ui.components.*
import com.chroma.studio.ui.theme.LocalOscellionColors
import com.composables.icons.lucide.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private data class BlockedAccountInfo(
    val uid: String,
    val displayName: String,
    val username: String,
    val avatarUrl: String
)

@Composable
fun PrivacyScreen(
    profile: UserProfile,
    onSave: (UserProfile) -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalOscellionColors.current
    val scope = rememberCoroutineScope()
    val currentUid = FirebaseAuth.getInstance().currentUser?.uid

    val context = androidx.compose.ui.platform.LocalContext.current
    val chatPrivacyPrefs = remember(context) {
        context.getSharedPreferences("oscellion_chat_privacy_prefs", Context.MODE_PRIVATE)
    }
    var isPrivate by remember { mutableStateOf(profile.isPrivateAccount) }
    var allowTagging by remember { mutableStateOf(profile.allowTagging) }
    var showOnline by remember { mutableStateOf(profile.showOnlineStatus) }
    var sendReadReceipts by remember { mutableStateOf(profile.sendReadReceipts) }
    var showTypingIndicators by remember { mutableStateOf(profile.showTypingIndicators) }
    var hideOffensiveComments by remember { mutableStateOf(profile.hideOffensiveComments) }
    var hiddenWordsInput by remember { mutableStateOf(profile.hiddenWords.joinToString(", ")) }
    var hasChanges by remember { mutableStateOf(false) }

    val mutedIds by com.chroma.studio.data.SafetyBlockManager.mutedUserIds.collectAsState()
    val restrictedIds by com.chroma.studio.data.SafetyBlockManager.restrictedUserIds.collectAsState()
    var blockedAccounts by remember { mutableStateOf<List<BlockedAccountInfo>>(emptyList()) }
    var mutedAccounts by remember { mutableStateOf<List<BlockedAccountInfo>>(emptyList()) }
    var restrictedAccounts by remember { mutableStateOf<List<BlockedAccountInfo>>(emptyList()) }
    var isLoadingBlocked by remember { mutableStateOf(true) }

    LaunchedEffect(isPrivate, allowTagging, showOnline, sendReadReceipts, showTypingIndicators) {
        hasChanges = (isPrivate != profile.isPrivateAccount) ||
            (allowTagging != profile.allowTagging) ||
            (showOnline != profile.showOnlineStatus) ||
            (sendReadReceipts != profile.sendReadReceipts) ||
            (showTypingIndicators != profile.showTypingIndicators)
    }

    LaunchedEffect(currentUid) {
        if (currentUid.isNullOrBlank()) {
            isLoadingBlocked = false
            return@LaunchedEffect
        }
        isLoadingBlocked = true
        try {
            val db = FirebaseFirestore.getInstance()
            val doc = db.collection("users").document(currentUid).get().await()
            val rawIds = (doc.get("blockedUserIds") as? List<*>)
                ?.mapNotNull { it as? String }
                ?.filter { it.isNotBlank() }
                ?.distinct()
                ?: emptyList()

            val loaded = mutableListOf<BlockedAccountInfo>()
            for (bUid in rawIds) {
                try {
                    val uDoc = db.collection("users").document(bUid).get().await()
                    val name = uDoc.getString("displayName")?.takeIf { it.isNotBlank() }
                        ?: uDoc.getString("username")?.takeIf { it.isNotBlank() }
                        ?: "Blocked User"
                    val handle = uDoc.getString("username") ?: ""
                    val avatar = uDoc.getString("avatarUrl") ?: ""
                    loaded.add(BlockedAccountInfo(bUid, name, handle, avatar))
                } catch (_: Exception) {
                    loaded.add(BlockedAccountInfo(bUid, "Blocked User", "", ""))
                }
            }
            val loadedMuted = mutableListOf<BlockedAccountInfo>()
            for (mUid in mutedIds) {
                runCatching {
                    val uDoc = db.collection("users").document(mUid).get().await()
                    loadedMuted.add(
                        BlockedAccountInfo(
                            mUid,
                            uDoc.getString("displayName")?.takeIf { it.isNotBlank() } ?: uDoc.getString("username") ?: "Muted User",
                            uDoc.getString("username") ?: "",
                            uDoc.getString("avatarUrl") ?: ""
                        )
                    )
                }.onFailure { loadedMuted.add(BlockedAccountInfo(mUid, "Muted User", "", "")) }
            }
            val loadedRestricted = mutableListOf<BlockedAccountInfo>()
            for (rUid in restrictedIds) {
                runCatching {
                    val uDoc = db.collection("users").document(rUid).get().await()
                    loadedRestricted.add(
                        BlockedAccountInfo(
                            rUid,
                            uDoc.getString("displayName")?.takeIf { it.isNotBlank() } ?: uDoc.getString("username") ?: "Restricted User",
                            uDoc.getString("username") ?: "",
                            uDoc.getString("avatarUrl") ?: ""
                        )
                    )
                }.onFailure { loadedRestricted.add(BlockedAccountInfo(rUid, "Restricted User", "", "")) }
            }
            mutedAccounts = loadedMuted
            restrictedAccounts = loadedRestricted
            blockedAccounts = loaded
        } catch (_: Exception) {
            blockedAccounts = emptyList()
        } finally {
            isLoadingBlocked = false
        }
    }

    OneUiCollapsingHeaderLayout(
        title = "Privacy",
        subtitle = "Account visibility, permissions & blocking",
        onBack = onBack,
        headerActions = { _ ->
            Text(
                text = if (hasChanges) "Save" else "Done",
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0A84FF),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        SoundManager.playReaction()
                        if (hasChanges) {
                            com.chroma.studio.data.OnlineStatusManager.updateSelfShowOnlineStatus(showOnline)
                            chatPrivacyPrefs.edit()
                                .putBoolean("send_read_receipts", sendReadReceipts)
                                .putBoolean("show_typing_indicators", showTypingIndicators)
                                .apply()
                            // onSave pops the back stack in HomeActivity — do not call onBack() twice
                            onSave(
                                profile.copy(
                                    isPrivateAccount = isPrivate,
                                    allowTagging = allowTagging,
                                    showOnlineStatus = showOnline,
                                    sendReadReceipts = sendReadReceipts,
                                    showTypingIndicators = showTypingIndicators
                                )
                            )
                        } else {
                            onBack()
                        }
                    }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
    ) { _ ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            item {
                AppleSettingsGroup(
                    header = "Account Visibility",
                    footer = "When your account is private, only people you approve can see your creations, flashes, and followers."
                ) {
                    AppleSettingToggleRow(
                        title = "Private Account",
                        subtitle = "Only approved followers can view your portfolio",
                        icon = Lucide.Lock,
                        iconGradient = listOf(Color(0xFF0A84FF), Color(0xFF007AFF)),
                        checked = isPrivate,
                        onCheckedChange = { isPrivate = it }
                    )
                }
            }

            item {
                AppleSettingsGroup(
                    header = "Interactions & Mentions",
                    footer = "Control who can mention your handle and see your online activity."
                ) {
                    AppleSettingToggleRow(
                        title = "Allow Mentions & Tags",
                        subtitle = "Let other creators mention @${profile.username}",
                        icon = Lucide.AtSign,
                        iconGradient = listOf(Color(0xFF0A84FF), Color(0xFF007AFF)),
                        checked = allowTagging,
                        onCheckedChange = { allowTagging = it }
                    )

                    AppleSettingDivider()

                    AppleSettingToggleRow(
                        title = "Show Online Activity",
                        subtitle = "Show when you are active",
                        icon = Lucide.Activity,
                        iconGradient = listOf(Color(0xFF0A84FF), Color(0xFF007AFF)),
                        checked = showOnline,
                        onCheckedChange = { showOnline = it }
                    )

                    AppleSettingDivider()

                    AppleSettingToggleRow(
                        title = "Send Read Receipts",
                        subtitle = "Let others see blue read ticks on your messages",
                        icon = Lucide.CheckCheck,
                        iconGradient = listOf(Color(0xFF10B981), Color(0xFF059669)),
                        checked = sendReadReceipts,
                        onCheckedChange = { sendReadReceipts = it }
                    )

                    AppleSettingDivider()

                    AppleSettingToggleRow(
                        title = "Show Typing Indicators",
                        subtitle = "Broadcast typing state in active chats",
                        icon = Lucide.MessageCircle,
                        iconGradient = listOf(Color(0xFF8B5CF6), Color(0xFF6366F1)),
                        checked = showTypingIndicators,
                        onCheckedChange = { showTypingIndicators = it }
                    )
                }
            }

            item {
                AppleSettingsGroup(
                    header = "Hidden Words & Comment Filter",
                    footer = "Comments containing filtered words or flagged spam phrases are automatically hidden."
                ) {
                    AppleSettingToggleRow(
                        title = "Hide Offensive Comments",
                        subtitle = "Automatically filter known harmful & scam phrases",
                        icon = Lucide.ShieldCheck,
                        iconGradient = listOf(Color(0xFF10B981), Color(0xFF059669)),
                        checked = hideOffensiveComments,
                        onCheckedChange = { enabled ->
                            hideOffensiveComments = enabled
                            val parsed = hiddenWordsInput.split(",", "\n").map { it.trim() }.filter { it.isNotBlank() }
                            scope.launch {
                                com.chroma.studio.data.SafetyBlockManager.updateHiddenWords(parsed, enabled)
                            }
                        }
                    )
                    AppleSettingDivider()
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Custom Filtered Words", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = colors.textMain)
                        OutlinedTextField(
                            value = hiddenWordsInput,
                            onValueChange = { hiddenWordsInput = it },
                            placeholder = { Text("Comma-separated words or phrases") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = false,
                            maxLines = 3
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF0A84FF).copy(alpha = 0.14f),
                            modifier = Modifier.align(Alignment.End).clickable {
                                val parsed = hiddenWordsInput.split(",", "\n").map { it.trim() }.filter { it.isNotBlank() }
                                scope.launch {
                                    val ok = com.chroma.studio.data.SafetyBlockManager.updateHiddenWords(parsed, hideOffensiveComments)
                                    ToastManager.showToast(if (ok) "Word filters saved" else "Failed to save filters")
                                }
                            }
                        ) {
                            Text(
                                text = "Save Word Filters",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF0A84FF),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            if (mutedAccounts.isNotEmpty() || restrictedAccounts.isNotEmpty()) {
                item {
                    AppleSettingsGroup(
                        header = "Muted (${mutedAccounts.size}) & Restricted (${restrictedAccounts.size})",
                        footer = "Muted accounts don't appear in your feeds. Restricted accounts have comments held silently."
                    ) {
                        mutedAccounts.forEachIndexed { idx, acct ->
                            if (idx > 0) AppleSettingDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("${acct.displayName} (Muted)", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = colors.textMain)
                                    if (acct.username.isNotBlank()) Text("@${acct.username}", fontSize = 12.sp, color = colors.textMuted)
                                }
                                Text(
                                    text = "Unmute",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF0A84FF),
                                    modifier = Modifier.clickable {
                                        mutedAccounts = mutedAccounts.filterNot { it.uid == acct.uid }
                                        scope.launch { com.chroma.studio.data.SafetyBlockManager.setUserMuted(acct.uid, false) }
                                    }.padding(8.dp)
                                )
                            }
                        }
                        restrictedAccounts.forEach { acct ->
                            AppleSettingDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("${acct.displayName} (Restricted)", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = colors.textMain)
                                    if (acct.username.isNotBlank()) Text("@${acct.username}", fontSize = 12.sp, color = colors.textMuted)
                                }
                                Text(
                                    text = "Unrestrict",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF0A84FF),
                                    modifier = Modifier.clickable {
                                        restrictedAccounts = restrictedAccounts.filterNot { it.uid == acct.uid }
                                        scope.launch { com.chroma.studio.data.SafetyBlockManager.setUserRestricted(acct.uid, false) }
                                    }.padding(8.dp)
                                )
                            }
                        }
                    }
                }
            }

            item {
                AppleSettingsGroup(
                    header = "Blocked Accounts (${blockedAccounts.size})",
                    footer = "Blocked accounts cannot message you or appear in your Discover feed. Tap Unblock to restore access."
                ) {
                    if (isLoadingBlocked) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = Color(0xFF0A84FF)
                            )
                            Text("Loading blocked accounts...", fontSize = 13.sp, color = colors.textMuted)
                        }
                    } else if (blockedAccounts.isEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Lucide.ShieldCheck, null, tint = colors.textMuted, modifier = Modifier.size(18.dp))
                            Text("You haven't blocked any accounts", fontSize = 13.5.sp, color = colors.textMuted)
                        }
                    } else {
                        blockedAccounts.forEachIndexed { index, blocked ->
                            if (index > 0) AppleSettingDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (blocked.avatarUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = blocked.avatarUrl,
                                        contentDescription = blocked.displayName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(colors.glassBg)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF0A84FF).copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = blocked.displayName.take(1).uppercase(),
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0A84FF)
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = blocked.displayName,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textMain,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (blocked.username.isNotBlank()) {
                                        Text(
                                            text = "@${blocked.username}",
                                            fontSize = 12.sp,
                                            color = colors.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color(0xFF0A84FF).copy(alpha = 0.12f),
                                    modifier = Modifier.clickable {
                                        val previous = blockedAccounts
                                        blockedAccounts = blockedAccounts.filterNot { it.uid == blocked.uid }
                                        scope.launch {
                                            val ok = com.chroma.studio.data.SafetyBlockManager.unblockUser(blocked.uid)
                                            if (ok) {
                                                ToastManager.showToast("Unblocked ${blocked.displayName}")
                                            } else {
                                                blockedAccounts = previous
                                                ToastManager.showToast("Failed to unblock user")
                                            }
                                        }
                                    }
                                ) {
                                    Text(
                                        text = "Unblock",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF0A84FF),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
