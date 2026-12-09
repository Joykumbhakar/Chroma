@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.chroma.studio.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.chroma.studio.BuildConfig
import com.chroma.studio.data.AppUpdateCheckerLogic
import com.chroma.studio.data.AppUpdateInstallStage
import com.chroma.studio.data.AppUpdateRelease
import com.chroma.studio.ui.theme.InterFontFamily
import com.chroma.studio.ui.theme.StoryFonts
import com.composables.icons.lucide.CalendarClock
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Clock
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.ShieldAlert
import com.composables.icons.lucide.ShieldCheck
import java.util.Calendar

@Immutable
private data class UpdatePopupColors(
    val isDark: Boolean,
    val cardBg: Color,
    val subtleSurfaceBg: Color,
    val primaryText: Color,
    val bodyText: Color,
    val secondaryText: Color,
    val dividerColor: Color,
    val primaryBlue: Color,
    val skyBlue: Color,
    val emerald: Color,
    val amber: Color,
    val coralRed: Color,
    val cardBorder: Color
)

@Composable
private fun rememberUpdatePopupColors(isDarkMode: Boolean): UpdatePopupColors = remember(isDarkMode) {
    if (isDarkMode) {
        UpdatePopupColors(
            isDark = true,
            cardBg = Color(0xFF171920),
            subtleSurfaceBg = Color(0xFF21242E),
            primaryText = Color(0xFFF8FAFC),
            bodyText = Color(0xFFD1D5DB),
            secondaryText = Color(0xFF94A3B8),
            dividerColor = Color.White.copy(alpha = 0.16f),
            primaryBlue = Color(0xFF0A84FF),
            skyBlue = Color(0xFF38BDF8),
            emerald = Color(0xFF30D158),
            amber = Color(0xFFFF9F0A),
            coralRed = Color(0xFFFF453A),
            cardBorder = Color.White.copy(alpha = 0.10f)
        )
    } else {
        UpdatePopupColors(
            isDark = false,
            cardBg = Color(0xFFFFFFFF),
            subtleSurfaceBg = Color(0xFFF3F6FB),
            primaryText = Color(0xFF0A0A0D),
            bodyText = Color(0xFF4B5563),
            secondaryText = Color(0xFF6B7280),
            dividerColor = Color(0xFF1F242D),
            primaryBlue = Color(0xFF0A66C2),
            skyBlue = Color(0xFF1D9BF0),
            emerald = Color(0xFF28CD41),
            amber = Color(0xFFF59E0B),
            coralRed = Color(0xFFFF3B30),
            cardBorder = Color.Black.copy(alpha = 0.06f)
        )
    }
}

private fun formatUpdateShaPreview(sha256: String): String {
    val clean = sha256.trim()
    return when {
        clean.isEmpty() -> "Signed Oscellion APK"
        clean.length <= 14 -> "SHA-256 · $clean"
        else -> "SHA-256 · ${clean.take(6)}…${clean.takeLast(5)}"
    }
}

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
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val colors = rememberUpdatePopupColors(isDarkMode)
    val quicksandFont = remember(context) { StoryFonts.getFontFamily(context, "Quicksand") }
    val nunitoFont = remember(context) { StoryFonts.getFontFamily(context, "Nunito") }
    val systemButtonFont = InterFontFamily

    var showScheduleSheet by remember { mutableStateOf(false) }
    var showReleaseNotesDetail by remember { mutableStateOf(false) }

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

    val downloadingState = stage as? AppUpdateInstallStage.Downloading
    val errorState = stage as? AppUpdateInstallStage.Error
    val isInstalling = stage is AppUpdateInstallStage.Installing
    val canDismiss = !isForceRequired && downloadingState == null && !isInstalling

    Dialog(
        onDismissRequest = { if (canDismiss) onDismissLater() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = canDismiss,
            dismissOnClickOutside = canDismiss,
            decorFitsSystemWindows = false
        )
    ) {
        ConfigureDialogEdgeToEdge(isDark = isDarkMode, isBottomSheet = false)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 368.dp)
                    .shadow(
                        elevation = 24.dp,
                        shape = RoundedCornerShape(24.dp),
                        ambientColor = Color.Black.copy(alpha = if (isDarkMode) 0.55f else 0.24f),
                        spotColor = Color.Black.copy(alpha = if (isDarkMode) 0.55f else 0.26f)
                    )
                    .clip(RoundedCornerShape(24.dp))
                    .background(colors.cardBg)
                    .border(0.8.dp, colors.cardBorder, RoundedCornerShape(24.dp))
            ) {
                // ── Top Centered Header: "Update available" + Blue Scalloped Verified Seal ──
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val headerText = when {
                        stage is AppUpdateInstallStage.PermissionRequired -> "Allow app installs"
                        isInstalling -> "Updating Oscellion…"
                        stage is AppUpdateInstallStage.ReadyToInstallPopup -> "Ready to install"
                        isForceRequired -> "Required update"
                        else -> "Update available"
                    }
                    Text(
                        text = headerText,
                        fontFamily = quicksandFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 23.5.sp,
                        letterSpacing = (-0.2).sp,
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(7.dp))
                    if (stage is AppUpdateInstallStage.PermissionRequired) {
                        Icon(
                            imageVector = Lucide.ShieldAlert,
                            contentDescription = null,
                            tint = colors.amber,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        VerifiedBadge(
                            size = 22.dp,
                            tier = VerifiedBadgeTier.BLUE
                        )
                    }
                }

                // Edge-to-edge divider hairline below header
                HorizontalDivider(
                    modifier = Modifier.fillMaxWidth(),
                    thickness = 1.dp,
                    color = colors.dividerColor
                )

                // ── Card Content Body ──
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    when (stage) {
                        is AppUpdateInstallStage.PermissionRequired -> {
                            Text(
                                text = "Install Permission Needed",
                                fontFamily = nunitoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp,
                                color = colors.primaryText
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Oscellion v${release.latestVersion} has finished downloading inside the app. Turn on \"Allow from this source\" so updates install directly without leaving Oscellion.",
                                fontFamily = quicksandFont,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                color = colors.bodyText
                            )
                            Spacer(Modifier.height(18.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                UpdateSolidPillButton(
                                    label = "Allow Permission",
                                    fontFamily = systemButtonFont,
                                    colors = colors,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onRequestPermissionClick()
                                    }
                                )
                                if (!isForceRequired) {
                                    UpdateOutlinedPillButton(
                                        label = "Update Later",
                                        fontFamily = systemButtonFont,
                                        colors = colors,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onDismissLater()
                                        }
                                    )
                                }
                            }
                        }

                        is AppUpdateInstallStage.ReadyToInstallPopup,
                        is AppUpdateInstallStage.Installing -> {
                            val apkPath = (stage as? AppUpdateInstallStage.ReadyToInstallPopup)?.apkPath.orEmpty()
                            Text(
                                text = "Oscellion v${release.latestVersion} Verified",
                                fontFamily = nunitoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = colors.primaryText
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = if (isInstalling) {
                                    stage.statusText
                                } else {
                                    "Your verified update package (v${BuildConfig.VERSION_NAME} → v${release.latestVersion}${if (release.sizeLabel.isNotBlank()) " • ${release.sizeLabel}" else ""}) is ready to install right now."
                                },
                                fontFamily = quicksandFont,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                color = colors.bodyText
                            )

                            Spacer(Modifier.height(18.dp))

                            if (isInstalling) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(CircleShape)
                                        .background(colors.subtleSurfaceBg)
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = colors.primaryBlue,
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.4.dp
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = "Installing update…",
                                        fontFamily = systemButtonFont,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp,
                                        color = colors.primaryText
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    UpdateSolidPillButton(
                                        label = "Install Now",
                                        fontFamily = systemButtonFont,
                                        colors = colors,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onConfirmInstallClick(apkPath)
                                        }
                                    )
                                    if (!isForceRequired) {
                                        UpdateOutlinedPillButton(
                                            label = "Update Later",
                                            fontFamily = systemButtonFont,
                                            colors = colors,
                                            modifier = Modifier.weight(1f),
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onInstallLaterClick()
                                            }
                                        )
                                    }
                                }
                                if (!isForceRequired && onScheduleInstallClick != null) {
                                    Spacer(Modifier.height(10.dp))
                                    Box(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentAlignment = Alignment.CenterEnd
                                    ) {
                                        Text(
                                            text = "Schedule Install",
                                            fontFamily = quicksandFont,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 11.sp,
                                            fontStyle = FontStyle.Italic,
                                            textDecoration = TextDecoration.Underline,
                                            color = colors.skyBlue,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable { showScheduleSheet = true }
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }

                        else -> {
                            // ── Default "Whats New?" Checklist View matching exact Untitled_Design_2 styles ──
                            Text(
                                text = "Whats New?",
                                fontFamily = nunitoFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.5.sp,
                                color = colors.primaryText
                            )

                            Spacer(Modifier.height(8.dp))

                            val bulletItems = remember(release.highlights, release.summary, release.latestVersion) {
                                when {
                                    release.highlights.isNotEmpty() -> release.highlights
                                    release.summary.isNotBlank() -> listOf(release.summary)
                                    else -> listOf(
                                        "Oscellion v${release.latestVersion} features & stability updates",
                                        "UI/UX Enhancements and smoother animations",
                                        "Performance improvements and bug fixes"
                                    )
                                }
                            }

                            val bulletsScrollState = rememberScrollState()
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 260.dp)
                                    .verticalScroll(bulletsScrollState),
                                verticalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                bulletItems.forEach { item ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        HollowBlueCheckCircle(
                                            tint = colors.skyBlue,
                                            modifier = Modifier
                                                .padding(top = 2.5.dp)
                                                .size(13.5.dp)
                                        )
                                        Text(
                                            text = item,
                                            fontFamily = quicksandFont,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 12.5.sp,
                                            lineHeight = 17.5.sp,
                                            color = colors.bodyText
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            // Right-aligned italic underlined "Read Release Notes" link
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = if (showReleaseNotesDetail) "Hide Release Notes" else "Read Release Notes",
                                    fontFamily = quicksandFont,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                    fontStyle = FontStyle.Italic,
                                    textDecoration = TextDecoration.Underline,
                                    color = colors.skyBlue,
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            showReleaseNotesDetail = !showReleaseNotesDetail
                                        }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }

                            // Optional expandable release specs (version, build, SHA-256, schedule link)
                            AnimatedVisibility(
                                visible = showReleaseNotesDetail,
                                enter = expandVertically() + fadeIn(tween(180)),
                                exit = shrinkVertically() + fadeOut(tween(140))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 10.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(colors.subtleSurfaceBg)
                                        .border(0.7.dp, colors.cardBorder, RoundedCornerShape(14.dp))
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "v${BuildConfig.VERSION_NAME} → v${release.latestVersion} (#${release.latestVersionCode})",
                                            fontFamily = quicksandFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = colors.primaryText
                                        )
                                        if (release.sizeLabel.isNotBlank()) {
                                            Text(
                                                text = release.sizeLabel,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 11.sp,
                                                color = colors.secondaryText
                                            )
                                        }
                                    }
                                    if (release.summary.isNotBlank()) {
                                        Text(
                                            text = release.summary,
                                            fontFamily = quicksandFont,
                                            fontSize = 12.sp,
                                            lineHeight = 17.sp,
                                            color = colors.bodyText
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Lucide.ShieldCheck,
                                                contentDescription = null,
                                                tint = colors.emerald,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = formatUpdateShaPreview(release.sha256),
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 10.5.sp,
                                                color = colors.secondaryText
                                            )
                                        }
                                        if (!isForceRequired && onScheduleInstallClick != null) {
                                            Text(
                                                text = "Schedule…",
                                                fontFamily = quicksandFont,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.5.sp,
                                                color = colors.primaryBlue,
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .clickable { showScheduleSheet = true }
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (errorState != null) {
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.coralRed.copy(alpha = 0.12f))
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Icon(
                                        imageVector = Lucide.ShieldAlert,
                                        contentDescription = null,
                                        tint = colors.coralRed,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = errorState.message,
                                        fontFamily = quicksandFont,
                                        fontSize = 12.sp,
                                        color = colors.coralRed
                                    )
                                }
                            }

                            Spacer(Modifier.height(14.dp))

                            if (downloadingState != null) {
                                val pulseTransition = rememberInfiniteTransition(label = "downloadPulse")
                                val dotAlpha by pulseTransition.animateFloat(
                                    initialValue = 0.35f,
                                    targetValue = 1f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(750, easing = FastOutSlowInEasing),
                                        repeatMode = RepeatMode.Reverse
                                    ),
                                    label = "dotAlpha"
                                )
                                val animatedProgress by animateFloatAsState(
                                    targetValue = downloadingState.progress.coerceIn(0f, 1f),
                                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                                    label = "downloadProgress"
                                )

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(colors.subtleSurfaceBg)
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .alpha(dotAlpha)
                                                    .clip(CircleShape)
                                                    .background(colors.primaryBlue)
                                            )
                                            Text(
                                                text = "Downloading v${release.latestVersion}…",
                                                fontFamily = quicksandFont,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.5.sp,
                                                color = colors.primaryText
                                            )
                                        }
                                        Text(
                                            text = "${(animatedProgress * 100).toInt()}%",
                                            fontFamily = quicksandFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp,
                                            color = colors.primaryBlue
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(CircleShape)
                                            .background(colors.cardBg)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(animatedProgress.coerceAtLeast(0.02f))
                                                .height(8.dp)
                                                .clip(CircleShape)
                                                .background(colors.primaryBlue)
                                        )
                                    }

                                    val downloadedLabel = AppUpdateCheckerLogic.formatBytesMb(downloadingState.bytesDownloaded)
                                    val totalLabel = if (downloadingState.totalBytes > 0L) {
                                        AppUpdateCheckerLogic.formatBytesMb(downloadingState.totalBytes)
                                    } else {
                                        release.sizeLabel
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (totalLabel.isNotBlank()) "$downloadedLabel / $totalLabel" else downloadedLabel,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            color = colors.secondaryText
                                        )
                                        if (!isForceRequired) {
                                            Text(
                                                text = "Cancel",
                                                fontFamily = quicksandFont,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = colors.coralRed,
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .clickable { onCancelDownload() }
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            } else {
                                val retryApkPath = errorState?.downloadedApkPath
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    UpdateSolidPillButton(
                                        label = when {
                                            !retryApkPath.isNullOrBlank() -> "Install"
                                            errorState != null -> "Retry"
                                            else -> "Update"
                                        },
                                        fontFamily = systemButtonFont,
                                        colors = colors,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            if (!retryApkPath.isNullOrBlank()) {
                                                onConfirmInstallClick(retryApkPath)
                                            } else {
                                                onDownloadClick()
                                            }
                                        }
                                    )

                                    if (!isForceRequired) {
                                        UpdateOutlinedPillButton(
                                            label = "Update Later",
                                            fontFamily = systemButtonFont,
                                            colors = colors,
                                            modifier = Modifier.weight(1f),
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onInstallLaterClick()
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HollowBlueCheckCircle(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val strokePx = 1.25.dp.toPx()
        val radius = (size.minDimension - strokePx) / 2f
        val cx = size.width / 2f
        val cy = size.height / 2f
        drawCircle(
            color = tint,
            radius = radius,
            center = Offset(cx, cy),
            style = Stroke(width = strokePx)
        )
        val checkPath = Path().apply {
            moveTo(size.width * 0.29f, size.height * 0.52f)
            lineTo(size.width * 0.44f, size.height * 0.67f)
            lineTo(size.width * 0.72f, size.height * 0.36f)
        }
        drawPath(
            path = checkPath,
            color = tint,
            style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun UpdateSolidPillButton(
    label: String,
    fontFamily: FontFamily,
    colors: UpdatePopupColors,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.965f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "solidPillScale"
    )
    Box(
        modifier = modifier
            .height(42.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(colors.primaryBlue)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.5.sp,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun UpdateOutlinedPillButton(
    label: String,
    fontFamily: FontFamily,
    colors: UpdatePopupColors,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.965f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "outlinedPillScale"
    )
    Box(
        modifier = modifier
            .height(42.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(colors.cardBg)
            .border(1.4.dp, colors.primaryBlue, CircleShape)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.5.sp,
            color = colors.primaryBlue,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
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
    val context = LocalContext.current
    val colors = rememberUpdatePopupColors(isDarkMode)
    val quicksandFont = remember(context) { StoryFonts.getFontFamily(context, "Quicksand") }
    val nunitoFont = remember(context) { StoryFonts.getFontFamily(context, "Nunito") }
    val systemButtonFont = InterFontFamily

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
        containerColor = colors.cardBg,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        windowInsets = WindowInsets(0.dp)
    ) {
        ConfigureDialogEdgeToEdge(isDark = isDarkMode, isBottomSheet = true)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(colors.secondaryText.copy(alpha = 0.34f))
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.primaryBlue.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Lucide.CalendarClock,
                        contentDescription = null,
                        tint = colors.primaryBlue,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Schedule Install • v${release.latestVersion}",
                        fontFamily = quicksandFont,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.primaryText
                    )
                    Text(
                        text = if (isApkCached) {
                            "Verified package is ready on-device. Pick when to install."
                        } else {
                            "Package downloads in background now and installs at your scheduled time."
                        },
                        fontFamily = quicksandFont,
                        fontSize = 12.sp,
                        color = colors.secondaryText,
                        lineHeight = 17.sp
                    )
                }
            }

            if (scheduledInstallAtMs != null && onCancelExistingSchedule != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.primaryBlue.copy(alpha = 0.12f))
                        .border(0.8.dp, colors.primaryBlue.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Active: ${AppUpdateCheckerLogic.formatScheduledTimeLabel(scheduledInstallAtMs, nowMs)}",
                        fontFamily = quicksandFont,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.primaryBlue,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.coralRed.copy(alpha = 0.14f))
                            .clickable(onClick = onCancelExistingSchedule)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Clear",
                            fontFamily = quicksandFont,
                            fontSize = 12.sp,
                            color = colors.coralRed,
                            fontWeight = FontWeight.Bold
                        )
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
                        .background(colors.subtleSurfaceBg)
                        .border(0.7.dp, colors.cardBorder, RoundedCornerShape(16.dp))
                        .clickable { onConfirmSchedule(triggerMs) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = title,
                            fontFamily = quicksandFont,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.primaryText
                        )
                        Text(
                            text = subLabel,
                            fontFamily = quicksandFont,
                            fontSize = 12.sp,
                            color = colors.secondaryText
                        )
                    }
                    Icon(
                        imageVector = Lucide.ChevronRight,
                        contentDescription = null,
                        tint = colors.secondaryText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.subtleSurfaceBg)
                    .border(0.7.dp, colors.cardBorder, RoundedCornerShape(16.dp))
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
                            fontFamily = quicksandFont,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.primaryText
                        )
                        Text(
                            text = "Choose any exact hour and minute",
                            fontFamily = quicksandFont,
                            fontSize = 12.sp,
                            color = colors.secondaryText
                        )
                    }
                    Icon(
                        imageVector = Lucide.Clock,
                        contentDescription = null,
                        tint = colors.primaryBlue,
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
                    UpdateSolidPillButton(
                        label = "Schedule (${AppUpdateCheckerLogic.formatScheduledTimeLabel(computedCustom, System.currentTimeMillis())})",
                        fontFamily = quicksandFont,
                        colors = colors,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onConfirmSchedule(computedCustom) }
                    )
                }
            }
        }
    }
}
