package com.chroma.studio.ui.screens

import android.media.RingtoneManager
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.chroma.studio.chat.sound.SoundManager
import com.chroma.studio.data.AttachedMusicSelection
import com.chroma.studio.data.DiscoverRepository
import com.chroma.studio.data.normalizeMusicStreamUrl
import com.chroma.studio.ui.components.AppleIconBadge
import com.chroma.studio.ui.components.AppleSettingDivider
import com.chroma.studio.ui.components.AppleSettingsGroup
import com.chroma.studio.ui.components.AppleSwitch
import com.chroma.studio.ui.components.DeviceMusicTrimmerModal
import com.chroma.studio.ui.components.LucideFilled
import com.chroma.studio.ui.components.OneUiCollapsingHeaderLayout
import com.chroma.studio.ui.components.StoryMusicPickerModal
import com.chroma.studio.ui.components.ToastManager
import com.chroma.studio.ui.theme.LocalOscellionColors
import com.chroma.studio.webrtc.CallAudioPreferences
import com.chroma.studio.webrtc.CallerTunePlayer
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Music
import com.composables.icons.lucide.Pause
import com.composables.icons.lucide.Phone
import com.composables.icons.lucide.Play
import com.composables.icons.lucide.Sparkles
import com.composables.icons.lucide.Trash2
import com.google.firebase.auth.FirebaseAuth
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * In-app Callertune & Ringtone Settings (scoped strictly to Oscellion calls):
 * - **CallerTune**: Chosen from the Online In-App Music Library (`StoryMusicPickerModal`),
 *   synced to `users/{uid}` so people calling you hear your trimmed track while ringing.
 * - **Ringtone**: Chosen from the Device Local Music Player (`DeviceMusicTrimmerModal`),
 *   cached safely into internal storage with trim bounds & automatic default fallback.
 */
@Composable
fun CallAudioSettingsScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalOscellionColors.current
    val scope = rememberCoroutineScope()
    val currentUid = remember { FirebaseAuth.getInstance().currentUser?.uid.orEmpty() }

    var ringtoneCfg by remember { mutableStateOf(CallAudioPreferences.getRingtoneConfig(context)) }
    var callerTuneCfg by remember { mutableStateOf(CallAudioPreferences.getCallerTuneConfig(context)) }
    var ringtoneVolume by remember { mutableFloatStateOf(ringtoneCfg.volume) }
    var ringtoneVibrate by remember { mutableStateOf(ringtoneCfg.vibrate) }

    var showOnlineCallerTunePicker by remember { mutableStateOf(false) }
    var showLocalRingtonePicker by remember { mutableStateOf(false) }
    var isSavingCallerTune by remember { mutableStateOf(false) }
    var isSavingRingtone by remember { mutableStateOf(false) }
    var activePreviewMode by remember { mutableStateOf<String?>(null) } // "callertune" or "ringtone"
    var hasEditedCallerTune by remember { mutableStateOf(false) }

    // Hydrate CallerTune from Firestore in case user updated it on another device
    LaunchedEffect(currentUid) {
        if (currentUid.isNotBlank()) {
            val freshProfile = withContext(Dispatchers.IO) {
                DiscoverRepository.getInstance().getUserProfileFresh(currentUid)
            }
            if (freshProfile != null && !hasEditedCallerTune) {
                CallAudioPreferences.syncCallerTuneFromProfile(context, freshProfile)
                callerTuneCfg = CallAudioPreferences.getCallerTuneConfig(context)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            CallerTunePlayer.stopPreview()
        }
    }

    fun togglePreviewCallerTune() {
        val ct = callerTuneCfg ?: return
        if (activePreviewMode == "callertune") {
            CallerTunePlayer.stopPreview()
            activePreviewMode = null
            return
        }
        val url = normalizeMusicStreamUrl(ct.audioUrl)
        if (!CallAudioPreferences.isValidCallerTune(url, ct.title)) {
            ToastManager.showToast("CallerTune audio stream is unavailable")
            return
        }
        val startMs = ct.startSec.coerceAtLeast(0) * 1000L
        val endMs = startMs + (ct.durationSec.coerceIn(5, 60) * 1000L)
        activePreviewMode = "callertune"
        CallerTunePlayer.startPreview(
            context = context,
            uri = Uri.parse(url),
            clipStartMs = startMs,
            clipEndMs = endMs,
            volume = 0.9f,
            onEndedOrStopped = {
                if (activePreviewMode == "callertune") activePreviewMode = null
            }
        )
    }

    fun togglePreviewRingtone() {
        if (activePreviewMode == "ringtone") {
            CallerTunePlayer.stopPreview()
            activePreviewMode = null
            return
        }
        val customUri = if (ringtoneCfg.useCustom) {
            CallAudioPreferences.resolvePlayableRingtoneUri(context, ringtoneCfg)
        } else null
        val uri = customUri
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        if (uri == null) {
            ToastManager.showToast("No ringtone audio available to preview")
            return
        }
        val totalMs = (ringtoneCfg.durationSec * 1000f).toLong().coerceAtLeast(0L)
        val (startMs, endMs) = if (customUri != null) {
            CallAudioPreferences.resolveTrimWindowMs(
                totalDurationMs = totalMs,
                trimStartSec = ringtoneCfg.trimStartSec,
                trimEndSec = ringtoneCfg.trimEndSec
            )
        } else {
            0L to 0L
        }
        activePreviewMode = "ringtone"
        CallerTunePlayer.startPreview(
            context = context,
            uri = uri,
            clipStartMs = startMs,
            clipEndMs = endMs,
            volume = ringtoneVolume,
            onEndedOrStopped = {
                if (activePreviewMode == "ringtone") activePreviewMode = null
            }
        )
    }

    fun applyCallerTune(selection: AttachedMusicSelection?) {
        CallerTunePlayer.stopPreview()
        activePreviewMode = null
        hasEditedCallerTune = true
        if (currentUid.isBlank()) {
            ToastManager.showToast("Sign in required to save your CallerTune")
            return
        }
        isSavingCallerTune = true
        scope.launch {
            val savedRemote = withContext(Dispatchers.IO) {
                DiscoverRepository.getInstance().updateProfileCallertune(currentUid, selection)
            }
            if (savedRemote) {
                val updated = withContext(NonCancellable) {
                    CallAudioPreferences.saveCallerTuneSelection(context, selection)
                }
                callerTuneCfg = updated
                ToastManager.showToast(
                    if (selection == null) "CallerTune removed" else "CallerTune updated: ${selection.title}"
                )
            } else {
                ToastManager.showToast("Could not sync CallerTune — check connection")
            }
            isSavingCallerTune = false
        }
    }

    OneUiCollapsingHeaderLayout(
        title = "Callertune & Ringtone",
        subtitle = "Custom in-app call sounds (this app only)",
        expandedHeightDp = 225.dp,
        onBack = {
            CallerTunePlayer.stopPreview()
            onBack()
        }
    ) { _ ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            // App-only scope badge
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xFF0A84FF).copy(alpha = if (colors.isDark) 0.16f else 0.10f),
                                    Color(0xFF8B5CF6).copy(alpha = if (colors.isDark) 0.16f else 0.10f)
                                )
                            )
                        )
                        .border(
                            0.8.dp,
                            Color(0xFF0A84FF).copy(alpha = 0.25f),
                            RoundedCornerShape(18.dp)
                        )
                        .padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AppleIconBadge(
                            icon = Lucide.Sparkles,
                            iconColor = Color(0xFF0A84FF),
                            iconGradient = listOf(Color(0xFF0A84FF), Color(0xFF6366F1))
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Oscellion Calls Only",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textMain
                            )
                            Text(
                                text = "CallerTune & Ringtone apply only inside Oscellion Studio and never change your phone's system dialer ringtone.",
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                color = colors.textMuted
                            )
                        }
                    }
                }
            }

            // ── Section 1: CallerTune (Online In-App Music Library) ──
            item {
                val activeCt = callerTuneCfg
                AppleSettingsGroup(
                    header = "CallerTune • Online Music Library",
                    footer = "Heard by creators calling you while your line rings. Selected strictly from the Oscellion Online Music Library."
                ) {
                    ActiveAudioTrackSummaryCard(
                        title = activeCt?.title ?: "No CallerTune Set",
                        subtitle = if (activeCt != null) {
                            buildString {
                                append(activeCt.artist.ifBlank { "Online Music Library" })
                                append(" • ${activeCt.durationSec}s clip")
                            }
                        } else {
                            "Standard dialing ringback for incoming callers"
                        },
                        coverUrl = activeCt?.coverUrl.orEmpty(),
                        accentColors = listOf(Color(0xFFEC4899), Color(0xFF8B5CF6)),
                        fallbackIcon = Lucide.Music,
                        isPreviewPlaying = activePreviewMode == "callertune",
                        isBusy = isSavingCallerTune,
                        canPreview = activeCt != null,
                        onTogglePreview = { togglePreviewCallerTune() }
                    )

                    AppleSettingDivider()

                    CallAudioActionRow(
                        title = if (activeCt == null) "Set CallerTune" else "Change CallerTune",
                        subtitle = "Browse trending & curated songs from the Online Music Library",
                        badgeText = "Online",
                        badgeColor = Color(0xFFEC4899),
                        icon = Lucide.Music,
                        iconGradient = listOf(Color(0xFFEC4899), Color(0xFF9333EA)),
                        onClick = {
                            SoundManager.playReaction()
                            CallerTunePlayer.stopPreview()
                            activePreviewMode = null
                            showOnlineCallerTunePicker = true
                        }
                    )

                    AnimatedVisibility(
                        visible = activeCt != null && !isSavingCallerTune,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Column {
                            AppleSettingDivider()
                            CallAudioActionRow(
                                title = "Remove CallerTune",
                                subtitle = "Revert callers back to standard ringing",
                                badgeText = "Clear",
                                badgeColor = Color(0xFFFF3B30),
                                icon = Lucide.Trash2,
                                iconGradient = listOf(Color(0xFFFF453A), Color(0xFFDC2626)),
                                isDestructive = true,
                                onClick = {
                                    SoundManager.playReaction()
                                    applyCallerTune(null)
                                }
                            )
                        }
                    }
                }
            }

            // ── Section 2: Incoming Ringtone (Device Local Music Player) ──
            item {
                val trimLabel = remember(ringtoneCfg) {
                    if (!ringtoneCfg.useCustom) {
                        "Device default ringtone"
                    } else {
                        val range = CallAudioPreferences.formatTrimRangeLabel(
                            ringtoneCfg.trimStartSec,
                            ringtoneCfg.trimEndSec,
                            ringtoneCfg.durationSec
                        )
                        "${ringtoneCfg.artist.ifBlank { "Local Device Music" }} • $range"
                    }
                }
                AppleSettingsGroup(
                    header = "Incoming Ringtone • Device Local Music",
                    footer = "Plays on this device when someone calls you in Oscellion. Trimmed local songs are cached safely so locked-screen calls still ring reliably."
                ) {
                    ActiveAudioTrackSummaryCard(
                        title = ringtoneCfg.title,
                        subtitle = trimLabel,
                        coverUrl = "",
                        accentColors = listOf(Color(0xFF34C759), Color(0xFF0D9488)),
                        fallbackIcon = Lucide.Phone,
                        isPreviewPlaying = activePreviewMode == "ringtone",
                        isBusy = isSavingRingtone,
                        canPreview = true,
                        onTogglePreview = { togglePreviewRingtone() }
                    )

                    AppleSettingDivider()

                    CallAudioActionRow(
                        title = if (ringtoneCfg.useCustom) "Change Ringtone from Device" else "Choose from Device Music Player",
                        subtitle = "Pick any local song & trim the exact hook you want to hear",
                        badgeText = "Local",
                        badgeColor = Color(0xFF34C759),
                        icon = LucideFilled.Smartphone,
                        iconGradient = listOf(Color(0xFF34D465), Color(0xFF15803D)),
                        onClick = {
                            SoundManager.playReaction()
                            CallerTunePlayer.stopPreview()
                            activePreviewMode = null
                            showLocalRingtonePicker = true
                        }
                    )

                    AnimatedVisibility(
                        visible = ringtoneCfg.useCustom && !isSavingRingtone,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Column {
                            AppleSettingDivider()
                            CallAudioActionRow(
                                title = "Reset to System Default",
                                subtitle = "Remove custom app song and use phone's default ringtone",
                                badgeText = "Reset",
                                badgeColor = Color(0xFF8E8E93),
                                icon = Lucide.Trash2,
                                iconGradient = listOf(Color(0xFF636366), Color(0xFF48484A)),
                                onClick = {
                                    SoundManager.playReaction()
                                    CallerTunePlayer.stopPreview()
                                    activePreviewMode = null
                                    ringtoneCfg = CallAudioPreferences.resetRingtoneToDefault(context)
                                    ToastManager.showToast("Restored default in-app ringtone")
                                }
                            )
                        }
                    }
                }
            }

            // ── Section 3: Ringtone Volume & Vibration ──
            item {
                AppleSettingsGroup(
                    header = "Playback & Haptics",
                    footer = "Controls custom ringtone loudness and incoming call vibration inside Oscellion."
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AppleIconBadge(
                                    icon = LucideFilled.Volume2,
                                    iconColor = Color(0xFF0A84FF),
                                    iconGradient = listOf(Color(0xFF0A84FF), Color(0xFF0055FF))
                                )
                                Text(
                                    text = "Ringtone Volume",
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.textMain
                                )
                            }
                            Text(
                                text = "${(ringtoneVolume * 100f).roundToInt()}%",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textMuted
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Slider(
                            value = ringtoneVolume,
                            onValueChange = { v ->
                                ringtoneVolume = v.coerceIn(0f, 1f)
                                if (activePreviewMode == "ringtone") {
                                    CallerTunePlayer.setVolume(ringtoneVolume)
                                }
                            },
                            onValueChangeFinished = {
                                ringtoneCfg = CallAudioPreferences.updateRingtonePlaybackSettings(
                                    context = context,
                                    volume = ringtoneVolume
                                )
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFF0A84FF),
                                activeTrackColor = Color(0xFF0A84FF),
                                inactiveTrackColor = colors.textMuted.copy(alpha = 0.24f)
                            )
                        )
                    }

                    AppleSettingDivider()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                SoundManager.playReaction()
                                val next = !ringtoneVibrate
                                ringtoneVibrate = next
                                ringtoneCfg = CallAudioPreferences.updateRingtonePlaybackSettings(
                                    context = context,
                                    vibrate = next
                                )
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(13.dp)
                        ) {
                            AppleIconBadge(
                                icon = LucideFilled.Smartphone,
                                iconColor = Color(0xFF5856D6),
                                iconGradient = listOf(Color(0xFF6366F1), Color(0xFF4338CA))
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "Vibrate While Ringing",
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.textMain
                                )
                                Text(
                                    text = "Pair haptic pulse with custom or default ringtone",
                                    fontSize = 12.sp,
                                    color = colors.textMuted
                                )
                            }
                        }
                        AppleSwitch(
                            checked = ringtoneVibrate,
                            onCheckedChange = { next ->
                                SoundManager.playReaction()
                                ringtoneVibrate = next
                                ringtoneCfg = CallAudioPreferences.updateRingtonePlaybackSettings(
                                    context = context,
                                    vibrate = next
                                )
                            },
                            activeTrackColor = Color(0xFF0055FF)
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(30.dp)) }
        }
    }

    // ── Online Music Library Picker (strictly online tracks for CallerTune) ──
    StoryMusicPickerModal(
        isOpen = showOnlineCallerTunePicker,
        initialTrackId = callerTuneCfg?.trackId?.takeIf { it.isNotBlank() },
        headerTitle = "Choose CallerTune",
        allowDeviceAudioImport = false,
        onDismiss = { showOnlineCallerTunePicker = false },
        onClipConfirmed = { selection ->
            showOnlineCallerTunePicker = false
            applyCallerTune(selection)
        }
    )

    // ── Device Local Music Player & Trimmer (strictly local files for Ringtone) ──
    if (showLocalRingtonePicker) {
        DeviceMusicTrimmerModal(
            videoDurationSec = 45f,
            allowBackgroundPlayback = false,
            onAudioSelected = { uri, name, durationSec, trimStartSec, trimEndSec ->
                showLocalRingtonePicker = false
                isSavingRingtone = true
                scope.launch {
                    val saved = withContext(Dispatchers.IO) {
                        CallAudioPreferences.saveCustomLocalRingtone(
                            context = context,
                            sourceUri = uri,
                            rawTitle = name,
                            durationSec = durationSec,
                            trimStartSec = trimStartSec,
                            trimEndSec = trimEndSec
                        )
                    }
                    isSavingRingtone = false
                    if (saved != null) {
                        ringtoneCfg = saved
                        ToastManager.showToast("Ringtone set: ${saved.title}")
                    } else {
                        ToastManager.showToast("Could not read selected audio file — try another track")
                    }
                }
            },
            onDismiss = { showLocalRingtonePicker = false }
        )
    }
}

@Composable
private fun ActiveAudioTrackSummaryCard(
    title: String,
    subtitle: String,
    coverUrl: String,
    accentColors: List<Color>,
    fallbackIcon: ImageVector,
    isPreviewPlaying: Boolean,
    isBusy: Boolean,
    canPreview: Boolean,
    onTogglePreview: () -> Unit
) {
    val colors = LocalOscellionColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(accentColors)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = fallbackIcon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
            if (coverUrl.isNotBlank()) {
                AsyncImage(
                    model = coverUrl,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.textMain,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = colors.textMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (isBusy) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.dp,
                color = accentColors.first()
            )
        } else if (canPreview) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        if (isPreviewPlaying) accentColors.first()
                        else accentColors.first().copy(alpha = 0.14f)
                    )
                    .clickable { onTogglePreview() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPreviewPlaying) Lucide.Pause else Lucide.Play,
                    contentDescription = if (isPreviewPlaying) "Stop Preview" else "Preview Audio",
                    tint = if (isPreviewPlaying) Color.White else accentColors.first(),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun CallAudioActionRow(
    title: String,
    subtitle: String,
    badgeText: String,
    badgeColor: Color,
    icon: ImageVector,
    iconGradient: List<Color>,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    val colors = LocalOscellionColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            AppleIconBadge(
                icon = icon,
                iconColor = iconGradient.first(),
                iconGradient = iconGradient
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isDestructive) Color(0xFFFF3B30) else colors.textMain
                )
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = colors.textMuted
                )
            }
        }

        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(badgeColor.copy(alpha = 0.14f))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = badgeText,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = badgeColor
            )
        }
    }
}
