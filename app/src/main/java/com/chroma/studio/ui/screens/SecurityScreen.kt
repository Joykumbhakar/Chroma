package com.chroma.studio.ui.screens

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.border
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chroma.studio.chat.sound.SoundManager
import com.chroma.studio.chat.util.BiometricHelper
import com.chroma.studio.chat.util.findActivity
import com.chroma.studio.model.UserProfile
import com.chroma.studio.ui.components.*
import com.chroma.studio.ui.theme.LocalOscellionColors
import com.composables.icons.lucide.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class TrustedDeviceEntry(
    val deviceId: String,
    val deviceName: String,
    val osVersion: String,
    val lastSeenMs: Long
)

@Composable
fun SecurityScreen(
    profile: UserProfile,
    onSave: (UserProfile) -> Unit,
    onBack: () -> Unit,
    onAccountDeleted: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val auth = FirebaseAuth.getInstance()
    val user = auth.currentUser

    val secPrefs = remember { context.getSharedPreferences("chroma_chat_security_prefs", Context.MODE_PRIVATE) }
    var biometricPasskeyEnabled by remember {
        mutableStateOf(secPrefs.getBoolean("biometric_passkey_lock", false))
    }
    var hasPinConfigured by remember {
        mutableStateOf(com.chroma.studio.security.SecurityPinManager.hasPin(context))
    }
    var isBiometricUnlockEnabled by remember {
        mutableStateOf(com.chroma.studio.security.SecurityPinManager.isBiometricEnabled(context))
    }
    var autoLockDelayMs by remember {
        mutableLongStateOf(com.chroma.studio.security.SecurityPinManager.getAutoLockDelayMs(context))
    }
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var isSendingReset by remember { mutableStateOf(false) }
    var unrecognizedLogins by remember { mutableStateOf(profile.unrecognizedLoginsEnabled) }
    var hasChanges by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var isDeletingAccount by remember { mutableStateOf(false) }

    var showAppLockerScreen by remember { mutableStateOf(false) }
    var twoFactorEnabled by remember { mutableStateOf(profile.twoFactorEnabled) }
    var showTwoFactorSheet by remember { mutableStateOf(false) }
    var totpSecret by remember { mutableStateOf(com.chroma.studio.security.TwoFactorSecurityManager.generateSecretBase32()) }
    var totpCodeInput by remember { mutableStateOf("") }
    var generatedBackupCodes by remember { mutableStateOf<List<String>>(emptyList()) }
    var isEnabling2FA by remember { mutableStateOf(false) }
    var isRevokingOtherDevices by remember { mutableStateOf(false) }
    var appLockerCount by remember { mutableIntStateOf(com.chroma.studio.security.applock.AppLockerManager.getLockedCount(context)) }
    var appLockerMasterEnabled by remember { mutableStateOf(com.chroma.studio.security.applock.AppLockerManager.isEnabled(context)) }
    val colors = LocalOscellionColors.current
    val currentDeviceId = remember {
        context.getSharedPreferences("oscellion_security_prefs", Context.MODE_PRIVATE)
            .getString("device_install_id", "").orEmpty()
    }
    var trustedDevices by remember { mutableStateOf<List<TrustedDeviceEntry>>(emptyList()) }
    var isLoadingDevices by remember { mutableStateOf(true) }

    LaunchedEffect(profile.uid) {
        if (profile.uid.isBlank()) {
            isLoadingDevices = false
            return@LaunchedEffect
        }
        isLoadingDevices = true
        try {
            val snap = FirebaseFirestore.getInstance()
                .collection("users")
                .document(profile.uid)
                .collection("trusted_devices")
                .get()
                .await()
            trustedDevices = snap.documents.map { doc ->
                TrustedDeviceEntry(
                    deviceId = doc.id,
                    deviceName = doc.getString("deviceName").orEmpty().ifBlank { "Oscellion Device" },
                    osVersion = doc.getString("osVersion").orEmpty(),
                    lastSeenMs = doc.getLong("lastSeenMs") ?: 0L
                )
            }.sortedByDescending { if (it.deviceId == currentDeviceId) Long.MAX_VALUE else it.lastSeenMs }
        } catch (_: Exception) {
            trustedDevices = emptyList()
        } finally {
            isLoadingDevices = false
        }
    }

    if (showAppLockerScreen) {
        AppLockerScreen(
            onBack = {
                showAppLockerScreen = false
                appLockerCount = com.chroma.studio.security.applock.AppLockerManager.getLockedCount(context)
                appLockerMasterEnabled = com.chroma.studio.security.applock.AppLockerManager.isEnabled(context)
            }
        )
        return
    }

    LaunchedEffect(unrecognizedLogins) {
        hasChanges = (unrecognizedLogins != profile.unrecognizedLoginsEnabled)
    }

    OneUiCollapsingHeaderLayout(
        title = "Security",
        subtitle = "Authentication & login alerts",
        onBack = onBack,
        headerActions = { _ ->
            Text(
                text = if (hasChanges) "Save" else "Done",
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0381FE),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        SoundManager.playReaction()
                        if (hasChanges) {
                            // onSave pops the back stack in HomeActivity — do not call onBack() twice
                            onSave(profile.copy(unrecognizedLoginsEnabled = unrecognizedLogins))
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
                    header = "Authentication & Credentials",
                    footer = "A password reset email will be sent to your verified account address."
                ) {
                    AppleSettingNavRow(
                        title = "Change Password",
                        subtitle = user?.email?.let { "Send reset link to $it" } ?: "Reset your password",
                        icon = Lucide.Key,
                        iconGradient = listOf(Color(0xFF0381FE), Color(0xFF0072DE)),
                        valueText = if (isSendingReset) "Sending..." else "Send",
                        showChevron = false,
                        onClick = {
                            if (user?.email != null && !isSendingReset) {
                                isSendingReset = true
                                scope.launch {
                                    try {
                                        auth.sendPasswordResetEmail(user.email!!).addOnCompleteListener { task ->
                                            isSendingReset = false
                                            if (task.isSuccessful) {
                                                ToastManager.showToast("Password reset email sent to ${user.email}")
                                            } else {
                                                ToastManager.showToast("Failed to send reset email: ${task.exception?.message}")
                                            }
                                        }
                                    } catch (e: Exception) {
                                        isSendingReset = false
                                        ToastManager.showToast("Error: ${e.message}")
                                    }
                                }
                            } else if (user?.email == null) {
                                ToastManager.showToast("No email address linked to this account")
                            }
                        }
                    )
                }
            }

            item {
                AppleSettingsGroup(
                    header = "Login Security & App Lock",
                    footer = "Protect your app with a 4-digit PIN and optional Biometrics for fast, secure access."
                ) {
                    AppleSettingToggleRow(
                        title = "App Lock",
                        subtitle = if (biometricPasskeyEnabled) {
                            if (isBiometricUnlockEnabled) "Active • PIN or Biometrics required" else "Active • 4-digit PIN required"
                        } else "Disabled • No lock required",
                        icon = Lucide.Lock,
                        iconGradient = listOf(Color(0xFF0381FE), Color(0xFF0072DE)),
                        checked = biometricPasskeyEnabled,
                        onCheckedChange = { enabled ->
                            val activity = context.findActivity()
                            if (enabled && !hasPinConfigured) {
                                // Prompt user to set up PIN first as the alternative backup
                                showPinSetupDialog = true
                            } else if (activity == null) {
                                ToastManager.showToast("Authentication unavailable on this screen")
                            } else {
                                BiometricHelper.authenticate(
                                    activity = activity,
                                    title = if (enabled) "Enable App Lock" else "Disable App Lock",
                                    subtitle = if (enabled) {
                                        "Verify your identity to lock Oscellion"
                                    } else {
                                        "Verify your identity to turn off App Lock"
                                    },
                                    onSuccess = {
                                        biometricPasskeyEnabled = enabled
                                        com.chroma.studio.security.SecurityPinManager.setAppLockEnabled(context, enabled)
                                        ToastManager.showToast(if (enabled) "App lock enabled" else "App lock disabled")
                                    },
                                    onCancel = {},
                                    onError = { err -> ToastManager.showToast(err) }
                                )
                            }
                        }
                    )

                    AppleSettingDivider()

                    AppleSettingToggleRow(
                        title = "Biometric Unlock",
                        subtitle = if (isBiometricUnlockEnabled) "Face & Fingerprint unlock active" else "Disabled • Unlock using 4-digit PIN only",
                        icon = Lucide.Fingerprint,
                        iconGradient = listOf(Color(0xFF34C759), Color(0xFF30D158)),
                        checked = isBiometricUnlockEnabled,
                        onCheckedChange = { enabled ->
                            if (!biometricPasskeyEnabled) {
                                ToastManager.showToast("Enable App Lock first")
                                return@AppleSettingToggleRow
                            }
                            if (!enabled && !hasPinConfigured) {
                                ToastManager.showToast("Set up a 4-digit PIN before disabling Biometrics")
                                showPinSetupDialog = true
                            } else {
                                isBiometricUnlockEnabled = enabled
                                com.chroma.studio.security.SecurityPinManager.setBiometricEnabled(context, enabled)
                                ToastManager.showToast(if (enabled) "Biometric unlock enabled" else "Biometrics disabled (PIN only)")
                            }
                        }
                    )

                    AppleSettingDivider()

                    AppleSettingNavRow(
                        title = "App Lock PIN",
                        subtitle = if (hasPinConfigured) "Change your 4-digit backup PIN" else "Set up a 4-digit PIN as a backup to Biometrics",
                        icon = Lucide.Lock,
                        iconGradient = listOf(Color(0xFF0381FE), Color(0xFF0072DE)),
                        valueText = if (hasPinConfigured) "Configured" else "Set Up",
                        onClick = {
                            showPinSetupDialog = true
                        }
                    )

                    AppleSettingDivider()

                    AppleSettingNavRow(
                        title = "Auto-Lock Delay",
                        subtitle = "How soon Oscellion locks after leaving the app",
                        icon = Lucide.Clock,
                        iconGradient = listOf(Color(0xFF5856D6), Color(0xFF3B82F6)),
                        valueText = com.chroma.studio.security.SecurityPinManager.getAutoLockDelayLabel(autoLockDelayMs),
                        showChevron = false,
                        onClick = {
                            SoundManager.playReaction()
                            val options = listOf(
                                com.chroma.studio.security.SecurityPinManager.DELAY_IMMEDIATE_MS,
                                com.chroma.studio.security.SecurityPinManager.DELAY_15S_MS,
                                com.chroma.studio.security.SecurityPinManager.DELAY_1M_MS,
                                com.chroma.studio.security.SecurityPinManager.DELAY_5M_MS
                            )
                            val idx = options.indexOf(autoLockDelayMs)
                            val next = options[(idx + 1) % options.size]
                            autoLockDelayMs = next
                            com.chroma.studio.security.SecurityPinManager.setAutoLockDelayMs(context, next)
                        }
                    )

                    if (biometricPasskeyEnabled) {
                        AppleSettingDivider()

                        AppleSettingNavRow(
                            title = "Lock App Now",
                            subtitle = "Immediately require Biometric or PIN unlock",
                            icon = Lucide.ShieldAlert,
                            iconGradient = listOf(Color(0xFFEF4444), Color(0xFFDC2626)),
                            valueText = "Lock",
                            showChevron = false,
                            onClick = {
                                SoundManager.playReaction()
                                com.chroma.studio.security.SecurityPinManager.lockSession()
                            }
                        )
                    }

                    if (com.chroma.studio.BuildConfig.ENABLE_SYSTEM_APP_LOCKER) {
                        AppleSettingDivider()

                        AppleSettingNavRow(
                            title = "Device App Locker",
                            subtitle = if (appLockerMasterEnabled && appLockerCount > 0) {
                                "$appLockerCount apps locked with Oscellion shield"
                            } else {
                                "Lock other apps on your device with PIN & Biometrics"
                            },
                            icon = Lucide.ShieldCheck,
                            iconGradient = listOf(Color(0xFF10B981), Color(0xFF059669)),
                            valueText = if (appLockerMasterEnabled) "$appLockerCount Locked" else "Configure",
                            onClick = {
                                SoundManager.playReaction()
                                showAppLockerScreen = true
                            }
                        )
                    }

                    AppleSettingDivider()

                    AppleSettingNavRow(
                        title = "Two-Factor Authentication (2FA)",
                        subtitle = if (twoFactorEnabled) "Enabled · Authenticator App & Backup Codes" else "Protect sign-ins with an authenticator app",
                        icon = Lucide.KeyRound,
                        iconGradient = listOf(Color(0xFF8B5CF6), Color(0xFF6366F1)),
                        valueText = if (twoFactorEnabled) "On" else "Set Up",
                        onClick = {
                            if (twoFactorEnabled) {
                                scope.launch {
                                    val ok = com.chroma.studio.security.TwoFactorSecurityManager.disableTotp()
                                    if (ok) {
                                        twoFactorEnabled = false
                                        ToastManager.showToast("2FA disabled")
                                    }
                                }
                            } else {
                                totpSecret = com.chroma.studio.security.TwoFactorSecurityManager.generateSecretBase32()
                                totpCodeInput = ""
                                generatedBackupCodes = com.chroma.studio.security.TwoFactorSecurityManager.generateBackupCodes()
                                showTwoFactorSheet = true
                            }
                        }
                    )

                    AppleSettingDivider()

                    AppleSettingToggleRow(
                        title = "Unrecognized Login Alerts",
                        subtitle = "Notify when a new device signs in",
                        icon = Lucide.ShieldAlert,
                        iconGradient = listOf(Color(0xFF0381FE), Color(0xFF0072DE)),
                        checked = unrecognizedLogins,
                        onCheckedChange = { unrecognizedLogins = it }
                    )
                }
            }

            item {
                val dateFmt = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }
                AppleSettingsGroup(
                    header = "Active Devices (${trustedDevices.size})",
                    footer = "Devices recognized for your account. Remove unfamiliar devices to stay protected."
                ) {
                    if (isLoadingDevices) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = colors.primary)
                            Text("Checking active sessions...", fontSize = 13.sp, color = colors.textMuted)
                        }
                    } else if (trustedDevices.isEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Lucide.Smartphone, null, tint = colors.textMuted, modifier = Modifier.size(18.dp))
                            Text("Current device active", fontSize = 13.5.sp, color = colors.textMuted)
                        }
                    } else {
                        trustedDevices.forEachIndexed { idx, device ->
                            if (idx > 0) AppleSettingDivider()
                            val isCurrentDevice = device.deviceId == currentDeviceId
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isCurrentDevice) colors.success.copy(alpha = 0.14f) else colors.primary.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Lucide.Smartphone,
                                        contentDescription = null,
                                        tint = if (isCurrentDevice) colors.success else colors.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = device.deviceName,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.textMain,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (isCurrentDevice) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(colors.success.copy(alpha = 0.15f))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text("This device", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = colors.success)
                                            }
                                        }
                                    }
                                    val sub = buildString {
                                        if (device.osVersion.isNotBlank()) append(device.osVersion)
                                        if (device.lastSeenMs > 0L) {
                                            if (isNotEmpty()) append(" · ")
                                            append(dateFmt.format(Date(device.lastSeenMs)))
                                        }
                                    }
                                    if (sub.isNotBlank()) {
                                        Text(sub, fontSize = 11.5.sp, color = colors.textMuted)
                                    }
                                }
                                if (!isCurrentDevice) {
                                    Text(
                                        text = "Remove",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.error,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                val prev = trustedDevices
                                                trustedDevices = trustedDevices.filterNot { it.deviceId == device.deviceId }
                                                scope.launch {
                                                    try {
                                                        FirebaseFirestore.getInstance()
                                                            .collection("users")
                                                            .document(profile.uid)
                                                            .collection("trusted_devices")
                                                            .document(device.deviceId)
                                                            .delete()
                                                            .await()
                                                        ToastManager.showToast("Removed ${device.deviceName}")
                                                    } catch (_: Exception) {
                                                        trustedDevices = prev
                                                        ToastManager.showToast("Could not remove device")
                                                    }
                                                }
                                            }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (trustedDevices.size > 1) {
                        AppleSettingDivider()
                        AppleSettingNavRow(
                            title = if (isRevokingOtherDevices) "Signing out devices..." else "Sign Out All Other Devices",
                            subtitle = "Revoke refresh tokens everywhere except this phone",
                            icon = Lucide.LogOut,
                            iconGradient = listOf(Color(0xFFEF4444), Color(0xFFDC2626)),
                            valueText = "",
                            showChevron = false,
                            onClick = {
                                if (isRevokingOtherDevices) return@AppleSettingNavRow
                                isRevokingOtherDevices = true
                                scope.launch(Dispatchers.IO) {
                                    val ok = runCatching {
                                        val token = FirebaseAuth.getInstance().currentUser?.getIdToken(false)?.await()?.token.orEmpty()
                                        if (token.isBlank()) false else {
                                            val conn = (java.net.URL("https://oscellion.vercel.app/api/auth/revoke-sessions").openConnection() as java.net.HttpURLConnection).apply {
                                                requestMethod = "POST"
                                                doOutput = true
                                                setRequestProperty("Authorization", "Bearer $token")
                                                setRequestProperty("Content-Type", "application/json")
                                                connectTimeout = 8000
                                                readTimeout = 8000
                                            }
                                            java.io.OutputStreamWriter(conn.outputStream).use {
                                                it.write("""{"keepDeviceId":"$currentDeviceId"}""")
                                            }
                                            val code = conn.responseCode
                                            conn.disconnect()
                                            code in 200..299
                                        }
                                    }.getOrDefault(false)
                                    withContext(Dispatchers.Main) {
                                        isRevokingOtherDevices = false
                                        if (ok) {
                                            trustedDevices = trustedDevices.filter { it.deviceId == currentDeviceId }
                                            ToastManager.showToast("Signed out all other devices")
                                        } else {
                                            ToastManager.showToast("Failed to revoke remote sessions")
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }

            item {
                AppleSettingsGroup(
                    header = "Danger Zone",
                    footer = "Permanently deletes your profile, username reservation, and authentication account. This cannot be undone."
                ) {
                    AppleSettingNavRow(
                        title = "Delete Account",
                        subtitle = if (isDeletingAccount) "Deleting account..." else "Permanently remove your account and profile",
                        icon = Lucide.Trash2,
                        iconGradient = listOf(Color(0xFFEF4444), Color(0xFFDC2626)),
                        valueText = "",
                        showChevron = true,
                        onClick = {
                            if (!isDeletingAccount) {
                                showDeleteConfirm = true
                            }
                        }
                    )
                }
            }

            item {
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showDeleteConfirm) {
        IosAlertDialog(
            title = "Delete Account Permanently?",
            message = "Your Oscellion profile (@${profile.username}), username reservation, and sign-in credentials will be permanently deleted. This action cannot be undone.",
            confirmText = if (isDeletingAccount) "Deleting..." else "Delete Permanently",
            confirmEnabled = !isDeletingAccount,
            isDestructive = true,
            onConfirm = {
                val currentUser = auth.currentUser ?: return@IosAlertDialog
                val executeDelete: () -> Unit = {
                    isDeletingAccount = true
                    scope.launch {
                        try {
                            val db = FirebaseFirestore.getInstance()
                            withContext(Dispatchers.IO) {
                                // Clean up user's published creations, flashes, stories & subcollections before auth deletion
                                listOf("community_works" to "creatorId", "flash_videos" to "creatorId", "stories" to "userId").forEach { (colName, field) ->
                                    try {
                                        val snap = db.collection(colName).whereEqualTo(field, currentUser.uid).get().await()
                                        snap.documents.chunked(200).forEach { batchDocs ->
                                            val b = db.batch()
                                            batchDocs.forEach { d -> b.delete(d.reference) }
                                            b.commit().await()
                                        }
                                    } catch (_: Exception) {}
                                }
                                listOf("notifications", "trusted_devices").forEach { subCol ->
                                    try {
                                        val subSnap = db.collection("users").document(currentUser.uid).collection(subCol).get().await()
                                        subSnap.documents.chunked(200).forEach { batchDocs ->
                                            val b = db.batch()
                                            batchDocs.forEach { d -> b.delete(d.reference) }
                                            b.commit().await()
                                        }
                                    } catch (_: Exception) {}
                                }
                                if (profile.username.isNotBlank()) {
                                    try {
                                        db.collection("usernames").document(profile.username.lowercase()).delete().await()
                                    } catch (_: Exception) {}
                                }
                                try {
                                    db.collection("users").document(currentUser.uid).delete().await()
                                } catch (_: Exception) {}
                                try {
                                    val draftRepo = com.chroma.studio.data.DraftPostRepository(context)
                                    draftRepo.draftsFlow.value.forEach { draftRepo.deleteDraft(it.id) }
                                } catch (_: Exception) {}
                            }
                            currentUser.delete().await()
                            showDeleteConfirm = false
                            isDeletingAccount = false
                            ToastManager.showToast("Account deleted")
                            if (onAccountDeleted != null) {
                                onAccountDeleted()
                            } else {
                                auth.signOut()
                                onBack()
                            }
                        } catch (e: FirebaseAuthRecentLoginRequiredException) {
                            isDeletingAccount = false
                            showDeleteConfirm = false
                            ToastManager.showToast("For security, please sign out and sign back in before deleting your account.")
                        } catch (e: Exception) {
                            isDeletingAccount = false
                            showDeleteConfirm = false
                            ToastManager.showToast("Could not delete account: ${e.localizedMessage ?: "Try again"}")
                        }
                    }
                }
                if (biometricPasskeyEnabled) {
                    val activity = context.findActivity()
                    if (activity == null) {
                        ToastManager.showToast("Biometric authentication unavailable on this screen")
                    } else {
                        BiometricHelper.authenticate(
                            activity = activity,
                            title = "Confirm Account Deletion",
                            subtitle = "Verify your identity before permanently deleting your account",
                            onSuccess = executeDelete,
                            onCancel = {},
                            onError = { err -> ToastManager.showToast(err) }
                        )
                    }
                } else {
                    executeDelete()
                }
            },
            dismissText = if (isDeletingAccount) null else "Cancel",
            onDismiss = { if (!isDeletingAccount) showDeleteConfirm = false }
        )
    }

    if (showPinSetupDialog) {
        PinSetupDialog(
            isChangingExisting = hasPinConfigured,
            onDismiss = { showPinSetupDialog = false },
            onSuccess = {
                showPinSetupDialog = false
                hasPinConfigured = true
                isBiometricUnlockEnabled = com.chroma.studio.security.SecurityPinManager.isBiometricEnabled(context)
                if (!biometricPasskeyEnabled) {
                    biometricPasskeyEnabled = true
                    com.chroma.studio.security.SecurityPinManager.setAppLockEnabled(context, true)
                }
            }
        )
    }

    if (showTwoFactorSheet) {
        val otpUri = remember(totpSecret, profile.username) {
            com.chroma.studio.security.TwoFactorSecurityManager.buildOtpAuthUri(
                accountLabel = profile.username.ifBlank { profile.email },
                secretBase32 = totpSecret
            )
        }
        val qrBitmap = remember(otpUri) {
            com.chroma.studio.security.TwoFactorSecurityManager.renderQrBitmap(otpUri, 420)
        }
        IosAlertDialog(
            title = "Set Up Authenticator 2FA",
            message = "Scan this QR code in Google Authenticator or 1Password, save your backup codes, then enter the 6-digit code.",
            confirmText = if (isEnabling2FA) "Verifying..." else "Verify & Enable",
            confirmEnabled = !isEnabling2FA && totpCodeInput.length == 6,
            onConfirm = {
                if (!com.chroma.studio.security.TwoFactorSecurityManager.verifyTotpCode(totpSecret, totpCodeInput)) {
                    ToastManager.showToast("Invalid 6-digit code. Try the current code.")
                    return@IosAlertDialog
                }
                isEnabling2FA = true
                scope.launch {
                    val ok = com.chroma.studio.security.TwoFactorSecurityManager.enableTotp(totpSecret, generatedBackupCodes)
                    isEnabling2FA = false
                    if (ok) {
                        twoFactorEnabled = true
                        showTwoFactorSheet = false
                        ToastManager.showToast("2FA Enabled! Keep your backup codes safe.")
                    } else {
                        ToastManager.showToast("Could not enable 2FA")
                    }
                }
            },
            dismissText = "Cancel",
            onDismiss = { if (!isEnabling2FA) showTwoFactorSheet = false },
            customContent = {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    qrBitmap?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "2FA QR Code",
                            modifier = Modifier.size(150.dp).clip(RoundedCornerShape(12.dp))
                        )
                    }
                    Text("Secret: $totpSecret", fontSize = 11.sp, color = colors.textMuted)
                    Text(
                        text = "Backup codes: ${generatedBackupCodes.take(4).joinToString(" · ")}",
                        fontSize = 10.5.sp,
                        color = colors.textMuted
                    )
                    OutlinedTextField(
                        value = totpCodeInput,
                        onValueChange = { v -> totpCodeInput = v.filter { it.isDigit() }.take(6) },
                        placeholder = { Text("6-digit authenticator code") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        )
    }
}
