@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.chroma.studio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.chroma.studio.BuildConfig
import com.chroma.studio.data.AppUpdateCheckerLogic
import com.chroma.studio.data.AppUpdateInstallStage
import com.chroma.studio.data.AppUpdateRelease
import com.composables.icons.lucide.ArrowDownToLine
import com.composables.icons.lucide.CalendarClock
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Clock
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.PackageCheck
import com.composables.icons.lucide.Rocket
import com.composables.icons.lucide.ShieldAlert
import com.composables.icons.lucide.ShieldCheck
import java.util.Calendar

@Composable
fun AppUpdateModalSheet(
    release: AppUpdateRelease,
    stage: AppUpdateInstallStage,
    isForceRequired: Boolean,
    onDownloadClick: () -> Unit,
    onCancelDownload: () -> Unit,
    onRequestPermissionClick: () -> Unit,
    onConfirmInstallClick: (String) -> Unit,
    onDismissLater: () -> Unit,
    isDarkMode: Boolean = isSystemInDarkTheme(),
    onInstallLaterClick: () -> Unit = onDismissLater,
    onScheduleInstallClick: ((Long) -> Unit)? = null,
    scheduledInstallAtMs: Long? = null
) {
    val surfaceBg = if (isDarkMode) Color(0xFF141519) else Color(0xFFFDFDFE)
    val cardBg = if (isDarkMode) Color(0xFF1E2027) else Color(0xFFF2F4F8)
    val primaryText = if (isDarkMode) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val secondaryText = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF475569)
    val accentBlue = Color(0xFF0A84FF)
    val borderColor = if (isDarkMode) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)

    var showScheduleSheet by remember { mutableStateOf(false) }

    if (showScheduleSheet && onScheduleInstallClick != null) {
        ScheduleUpdateBottomSheet(
            release = release,
            isApkCached = stage is AppUpdateInstallStage.ReadyToInstallPopup,
            scheduledInstallAtMs = scheduledInstallAtMs,
            isDarkMode = isDarkMode,
            onDismiss = { showScheduleSheet = false },
            onConfirmSchedule = { triggerAtMs ->
                showScheduleSheet = false
                onScheduleInstallClick(triggerAtMs)
            },
            onCancelExistingSchedule = null
        )
    }

    // Stage: Unknown Sources permission required dialog
    if (stage is AppUpdateInstallStage.PermissionRequired) {
        Dialog(
            onDismissRequest = { if (!isForceRequired) onDismissLater() },
            properties = DialogProperties(
                dismissOnClickOutside = !isForceRequired,
                decorFitsSystemWindows = false
            )
        ) {
            ConfigureDialogEdgeToEdge(isDark = isDarkMode, isBottomSheet = true)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(surfaceBg)
                    .border(1.dp, borderColor, RoundedCornerShape(26.dp))
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFF9F0A).copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Lucide.ShieldAlert,
                        contentDescription = null,
                        tint = Color(0xFFFF9F0A),
                        modifier = Modifier.size(28.dp)
                    )
                }

                Text(
                    text = "Allow App Install Permission",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryText,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Oscellion v${release.latestVersion} has finished downloading inside the app. Enable \"Allow from this source\" so Oscellion can install updates directly without opening an external browser or file manager.",
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    color = secondaryText,
                    textAlign = TextAlign.Center
                )

                Button(
                    onClick = onRequestPermissionClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentBlue,
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = "Allow Permission",
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (!isForceRequired) {
                    TextButton(onClick = onDismissLater) {
                        Text(
                            text = "Install Later",
                            fontSize = 13.sp,
                            color = secondaryText
                        )
                    }
                }
            }
        }
        return
    }

    // Stage: Pop-up confirmation with "Install" button (or live PackageInstaller commit progress)
    if (stage is AppUpdateInstallStage.ReadyToInstallPopup || stage is AppUpdateInstallStage.Installing) {
        val apkPath = (stage as? AppUpdateInstallStage.ReadyToInstallPopup)?.apkPath.orEmpty()
        val isInstalling = stage is AppUpdateInstallStage.Installing

        Dialog(
            onDismissRequest = { if (!isForceRequired && !isInstalling) onDismissLater() },
            properties = DialogProperties(
                dismissOnBackPress = !isForceRequired && !isInstalling,
                dismissOnClickOutside = !isForceRequired && !isInstalling,
                decorFitsSystemWindows = false
            )
        ) {
            ConfigureDialogEdgeToEdge(isDark = isDarkMode, isBottomSheet = true)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(surfaceBg)
                    .border(1.dp, borderColor, RoundedCornerShape(26.dp))
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF30D158), Color(0xFF0A84FF))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Lucide.PackageCheck,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Text(
                    text = if (isInstalling) {
                        "Updating Oscellion…"
                    } else {
                        "Install Oscellion v${release.latestVersion}?"
                    },
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryText,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = if (isInstalling) {
                        (stage as AppUpdateInstallStage.Installing).statusText
                    } else {
                        "Verified package (${release.sizeLabel.ifBlank { "APK" }}) is ready. Tap Install below to update directly without leaving Oscellion."
                    },
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    color = secondaryText,
                    textAlign = TextAlign.Center
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(cardBg)
                        .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Lucide.ShieldCheck,
                            contentDescription = null,
                            tint = Color(0xFF30D158),
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "v${BuildConfig.VERSION_NAME} → v${release.latestVersion}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryText
                        )
                    }
                    if (release.sizeLabel.isNotBlank()) {
                        Text(
                            text = release.sizeLabel,
                            fontSize = 11.5.sp,
                            fontFamily = FontFamily.Monospace,
                            color = secondaryText
                        )
                    }
                }

                if (isInstalling) {
                    CircularProgressIndicator(
                        color = accentBlue,
                        modifier = Modifier
                            .padding(vertical = 6.dp)
                            .size(30.dp),
                        strokeWidth = 3.dp
                    )
                } else {
                    Button(
                        onClick = { onConfirmInstallClick(apkPath) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(15.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentBlue,
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = "Install",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (!isForceRequired) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TextButton(
                                onClick = onInstallLaterClick,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "Install Later",
                                    fontSize = 13.sp,
                                    color = secondaryText
                                )
                            }
                            if (onScheduleInstallClick != null) {
                                TextButton(
                                    onClick = { showScheduleSheet = true },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Lucide.Clock,
                                        contentDescription = null,
                                        tint = accentBlue,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "Schedule",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accentBlue
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        return
    }

    // Bottom Sheet Drawer for New Version Available + Live In-App Download Progress
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { target ->
            if (isForceRequired && target == SheetValue.Hidden) false else true
        }
    )

    val downloadingState = stage as? AppUpdateInstallStage.Downloading
    val errorState = stage as? AppUpdateInstallStage.Error

    ModalBottomSheet(
        onDismissRequest = {
            if (!isForceRequired && downloadingState == null) onDismissLater()
        },
        sheetState = sheetState,
        containerColor = surfaceBg,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        windowInsets = WindowInsets(0.dp)
    ) {
        ConfigureDialogEdgeToEdge(isDark = isDarkMode, isBottomSheet = true)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF0A84FF), Color(0xFF5E5CE6))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Lucide.Rocket,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isForceRequired) "REQUIRED UPDATE" else "NEW VERSION AVAILABLE",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = if (isForceRequired) Color(0xFFFF453A) else accentBlue
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = release.title.ifBlank { "Oscellion v${release.latestVersion}" },
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryText
                    )
                    Text(
                        text = "Installed v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) → v${release.latestVersion} (${release.latestVersionCode})",
                        fontSize = 12.5.sp,
                        color = secondaryText
                    )
                }
            }

            if (release.summary.isNotBlank()) {
                Text(
                    text = release.summary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = primaryText.copy(alpha = 0.88f)
                )
            }

            if (release.highlights.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(cardBg)
                        .border(1.dp, borderColor, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "What's New",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = secondaryText
                    )
                    release.highlights.forEach { item ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(accentBlue.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Lucide.Check,
                                    contentDescription = null,
                                    tint = accentBlue,
                                    modifier = Modifier.size(10.dp)
                                )
                            }
                            Text(
                                text = item,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                color = primaryText
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(cardBg)
                    .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Lucide.ShieldCheck,
                        contentDescription = null,
                        tint = Color(0xFF30D158),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (release.sha256.isNotBlank()) {
                            "Signed In-App APK • ${release.sha256.take(12)}…"
                        } else {
                            "Signed Oscellion APK"
                        },
                        fontSize = 11.5.sp,
                        fontFamily = FontFamily.Monospace,
                        color = secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (release.sizeLabel.isNotBlank()) {
                    Text(
                        text = release.sizeLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryText
                    )
                }
            }

            if (errorState != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFFF453A).copy(alpha = 0.12f))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Lucide.ShieldAlert,
                        contentDescription = null,
                        tint = Color(0xFFFF453A),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = errorState.message,
                        fontSize = 12.5.sp,
                        color = Color(0xFFFF453A)
                    )
                }
            }

            if (downloadingState != null) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LinearProgressIndicator(
                        progress = { downloadingState.progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(99.dp)),
                        color = accentBlue,
                        trackColor = cardBg
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val downloadedLabel = AppUpdateCheckerLogic.formatBytesMb(downloadingState.bytesDownloaded)
                        val totalLabel = if (downloadingState.totalBytes > 0L) {
                            AppUpdateCheckerLogic.formatBytesMb(downloadingState.totalBytes)
                        } else {
                            release.sizeLabel
                        }
                        Text(
                            text = if (totalLabel.isNotBlank()) "$downloadedLabel / $totalLabel" else downloadedLabel,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            color = secondaryText
                        )
                        Text(
                            text = "${(downloadingState.progress * 100).toInt()}%",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryText
                        )
                    }
                }

                if (!isForceRequired) {
                    TextButton(
                        onClick = onCancelDownload,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(
                            text = "Cancel Download",
                            fontSize = 13.5.sp,
                            color = secondaryText
                        )
                    }
                }
            } else {
                val retryApkPath = errorState?.downloadedApkPath
                Button(
                    onClick = {
                        if (!retryApkPath.isNullOrBlank()) {
                            onConfirmInstallClick(retryApkPath)
                        } else {
                            onDownloadClick()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(15.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentBlue,
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = if (!retryApkPath.isNullOrBlank()) Lucide.PackageCheck else Lucide.ArrowDownToLine,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = when {
                            !retryApkPath.isNullOrBlank() -> "Install v${release.latestVersion}"
                            errorState != null -> "Retry Download v${release.latestVersion}"
                            else -> "Download v${release.latestVersion}"
                        },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (!isForceRequired) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onInstallLaterClick,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Install Later",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = secondaryText
                            )
                        }
                        if (onScheduleInstallClick != null) {
                            TextButton(
                                onClick = { showScheduleSheet = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Lucide.CalendarClock,
                                    contentDescription = null,
                                    tint = accentBlue,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Schedule Install",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accentBlue
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ScheduleUpdateBottomSheet(
    release: AppUpdateRelease,
    isApkCached: Boolean,
    scheduledInstallAtMs: Long?,
    isDarkMode: Boolean,
    onDismiss: () -> Unit,
    onConfirmSchedule: (Long) -> Unit,
    onCancelExistingSchedule: (() -> Unit)?
) {
    val surfaceBg = if (isDarkMode) Color(0xFF141519) else Color(0xFFFDFDFE)
    val cardBg = if (isDarkMode) Color(0xFF1E2027) else Color(0xFFF2F4F8)
    val primaryText = if (isDarkMode) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    val secondaryText = if (isDarkMode) Color(0xFF94A3B8) else Color(0xFF475569)
    val accentBlue = Color(0xFF0A84FF)
    val borderColor = if (isDarkMode) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)

    val nowMs = remember { System.currentTimeMillis() }
    val in15MinMs = remember(nowMs) { nowMs + 15L * 60L * 1000L }
    val in1HourMs = remember(nowMs) { nowMs + 60L * 60L * 1000L }
    val tonightTwoAmMs = remember(nowMs) { AppUpdateCheckerLogic.computeNextNightTwoAmMillis(nowMs) }

    var showCustomPicker by remember { mutableStateOf(false) }
    val defaultCal = remember {
        Calendar.getInstance().apply {
            add(Calendar.HOUR_OF_DAY, 2)
        }
    }
    val timePickerState = rememberTimePickerState(
        initialHour = defaultCal.get(Calendar.HOUR_OF_DAY),
        initialMinute = defaultCal.get(Calendar.MINUTE),
        is24Hour = false
    )

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = surfaceBg,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        windowInsets = WindowInsets(0.dp)
    ) {
        ConfigureDialogEdgeToEdge(isDark = isDarkMode, isBottomSheet = true)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accentBlue.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Lucide.CalendarClock,
                        contentDescription = null,
                        tint = accentBlue,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Schedule Install • v${release.latestVersion}",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryText
                    )
                    Text(
                        text = if (isApkCached) {
                            "Verified package is ready on-device. Pick when to install."
                        } else {
                            "Package downloads in background now and installs at your scheduled time."
                        },
                        fontSize = 12.5.sp,
                        color = secondaryText,
                        lineHeight = 17.sp
                    )
                }
            }

            if (scheduledInstallAtMs != null && onCancelExistingSchedule != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(accentBlue.copy(alpha = 0.12f))
                        .border(1.dp, accentBlue.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Active: ${AppUpdateCheckerLogic.formatScheduledTimeLabel(scheduledInstallAtMs, nowMs)}",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accentBlue,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onCancelExistingSchedule) {
                        Text("Clear", fontSize = 12.sp, color = Color(0xFFFF453A), fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            val presets = listOf(
                Triple("Tonight at 2:00 AM", AppUpdateCheckerLogic.formatScheduledTimeLabel(tonightTwoAmMs, nowMs), tonightTwoAmMs),
                Triple("In 1 hour", AppUpdateCheckerLogic.formatScheduledTimeLabel(in1HourMs, nowMs), in1HourMs),
                Triple("In 15 minutes", AppUpdateCheckerLogic.formatScheduledTimeLabel(in15MinMs, nowMs), in15MinMs)
            )

            presets.forEach { (title, subLabel, triggerMs) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(cardBg)
                        .border(1.dp, borderColor, RoundedCornerShape(16.dp))
                        .clickable { onConfirmSchedule(triggerMs) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryText
                        )
                        Text(
                            text = subLabel,
                            fontSize = 12.sp,
                            color = secondaryText
                        )
                    }
                    Icon(
                        imageVector = Lucide.ChevronRight,
                        contentDescription = null,
                        tint = secondaryText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Custom Time Row + Collapsible TimeInput
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(cardBg)
                    .border(1.dp, borderColor, RoundedCornerShape(16.dp))
                    .clickable { showCustomPicker = !showCustomPicker }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Pick Custom Time",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryText
                        )
                        Text(
                            text = "Choose any exact hour and minute",
                            fontSize = 12.sp,
                            color = secondaryText
                        )
                    }
                    Icon(
                        imageVector = Lucide.Clock,
                        contentDescription = null,
                        tint = accentBlue,
                        modifier = Modifier.size(18.dp)
                    )
                }

                if (showCustomPicker) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        TimeInput(state = timePickerState)
                    }

                    val computedCustom = AppUpdateCheckerLogic.computeCustomTimeMillis(
                        hour24 = timePickerState.hour,
                        minute = timePickerState.minute,
                        nowMs = System.currentTimeMillis()
                    )
                    Button(
                        onClick = { onConfirmSchedule(computedCustom) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentBlue,
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = "Schedule for ${AppUpdateCheckerLogic.formatScheduledTimeLabel(computedCustom, System.currentTimeMillis())}",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
