package com.chroma.studio.ui.screens

import android.graphics.Matrix
import android.media.RingtoneManager
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chroma.studio.chat.sound.SoundManager
import com.chroma.studio.data.AttachedMusicSelection
import com.chroma.studio.data.DiscoverRepository
import com.chroma.studio.data.normalizeMusicStreamUrl
import com.chroma.studio.ui.components.DeviceMusicTrimmerModal
import com.chroma.studio.ui.components.OneUiCollapsingHeaderLayout
import com.chroma.studio.ui.components.StoryMusicPickerModal
import com.chroma.studio.ui.components.ToastManager
import com.chroma.studio.ui.theme.LocalOscellionColors
import com.chroma.studio.webrtc.CallAudioPreferences
import com.chroma.studio.webrtc.CallerTunePlayer
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Trash2
import com.google.firebase.auth.FirebaseAuth
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Authentic Oscellion "O" emblem path (1024x1024 viewBox, even-odd cutout) */
private const val OSCELLION_MARK_PATH_DATA =
    "M 512 212 A 300 300 0 0 1 812 512 A 300 300 0 0 1 512 812 " +
        "A 300 300 0 0 1 299.87 724.13 L 148.5 771 Q 120 780 136.5 755.1 " +
        "L 230.24 615 A 300 300 0 0 1 512 212 Z " +
        "M 512 342 A 170 170 0 0 0 512 682 A 170 170 0 0 0 512 342 Z"

/** Filled double-note Caller Tune icon path (24x24 viewBox) */
private const val MUSIC_NOTE_PATH_DATA =
    "M18.6 3.13L8.85 4.9C8.07 5.04 7.5 5.72 7.5 6.51V15.92" +
        "C7.02 15.63 6.45 15.47 5.83 15.47C4.06 15.47 2.63 16.77 2.63 18.38" +
        "C2.63 19.98 4.06 21.28 5.83 21.28C7.6 21.28 9.04 19.98 9.04 18.38V9.43" +
        "L18.34 7.75V14.42C17.86 14.13 17.29 13.97 16.67 13.97" +
        "C14.9 13.97 13.46 15.27 13.46 16.88C13.46 18.48 14.9 19.78 16.67 19.78" +
        "C18.44 19.78 19.88 18.48 19.88 16.88V4.21C19.88 3.52 19.28 3.01 18.6 3.13Z"

/** Phone handset path (24x24 viewBox) */
private const val PHONE_ICON_PATH_DATA =
    "M22 16.92v3a2 2 0 0 1-2.18 2 19.79 19.79 0 0 1-8.63-3.07 " +
        "19.5 19.5 0 0 1-6-6 19.79 19.79 0 0 1-3.07-8.67A2 2 0 0 1 4.11 2h3" +
        "a2 2 0 0 1 2 1.72 12.84 12.84 0 0 0 .7 2.81 2 2 0 0 1-.45 2.11" +
        "L8.09 9.91a16 16 0 0 0 6 6l1.27-1.27a2 2 0 0 1 2.11-.45 " +
        "12.84 12.84 0 0 0 2.81.7A2 2 0 0 1 22 16.92z"

/** Rounded Play triangle path (24x24 viewBox) */
private const val PLAY_TRIANGLE_PATH_DATA =
    "M 9.1 9.15 Q 9.1 7.8 10.28 8.48 L 15.35 11.34 " +
        "Q 16.55 12 15.35 12.66 L 10.28 15.52 Q 9.1 16.2 9.1 14.85 Z"

@Immutable
private data class CallAudioDesignPalette(
    val cardBackground: Color,
    val cardBorder: Color,
    val divider: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val tertiaryText: Color,
    val chevron: Color,
    val sliderTrackInactive: Color,
    val sliderAccent: Color,
    val toggleTrackInactive: Color,
    val toggleTrackActive: Color,
    val statusPillBg: Color,
    val statusPillText: Color,
    val darkTheme: Boolean,
)

@Composable
private fun rememberCallAudioDesignPalette(darkTheme: Boolean): CallAudioDesignPalette = remember(darkTheme) {
    if (darkTheme) {
        CallAudioDesignPalette(
            cardBackground = Color(0xFF1C1C1E),
            cardBorder = Color.White.copy(alpha = 0.06f),
            divider = Color(0xFF38383A),
            primaryText = Color(0xFFFFFFFF),
            secondaryText = Color(0xFF98989D),
            tertiaryText = Color(0xFF636366),
            chevron = Color(0xFF5A5A5E),
            sliderTrackInactive = Color(0xFF3A3A3C),
            sliderAccent = Color(0xFF0A84FF),
            toggleTrackInactive = Color(0xFF39393D),
            toggleTrackActive = Color(0xFF34C759),
            statusPillBg = Color(0xF2FFFFFF),
            statusPillText = Color(0xFF1C1C1E),
            darkTheme = true,
        )
    } else {
        CallAudioDesignPalette(
            cardBackground = Color(0xFFFFFFFF),
            cardBorder = Color.Black.copy(alpha = 0.04f),
            divider = Color(0xBFC6C6C8),
            primaryText = Color(0xFF1C1C1E),
            secondaryText = Color(0xFF6E6E73),
            tertiaryText = Color(0xFF8E8E93),
            chevron = Color(0xFFC7C7CC),
            sliderTrackInactive = Color(0xFFE5E5EA),
            sliderAccent = Color(0xFF0A84FF),
            toggleTrackInactive = Color(0xFFE5E5EA),
            toggleTrackActive = Color(0xFF34C759),
            statusPillBg = Color(0xEB1C1C1E),
            statusPillText = Color(0xFFFFFFFF),
            darkTheme = false,
        )
    }
}

private val CallAudioFontFamily = FontFamily.SansSerif

/**
 * In-app Caller Tune & Ringtone Settings (scoped strictly to Oscellion calls):
 * - Existing Samsung One UI collapsing header via [OneUiCollapsingHeaderLayout].
 * - Liquid Glass grouped card design with metallic emblem, specular icon tiles,
 *   3-stop gradient play/pause preview button, LiquidJellySlider, and LiquidGlassToggle.
 * - Wired to [CallAudioPreferences], [CallerTunePlayer], Firestore profile sync,
 *   [StoryMusicPickerModal] (Online Library), and [DeviceMusicTrimmerModal] (On This Device).
 */
@Composable
fun CallAudioSettingsScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalOscellionColors.current
    val palette = rememberCallAudioDesignPalette(colors.isDark)
    val haptic = LocalHapticFeedback.current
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
    var statusPillMessage by remember { mutableStateOf<String?>(null) }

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

    LaunchedEffect(statusPillMessage) {
        if (statusPillMessage != null) {
            delay(1900L)
            statusPillMessage = null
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

    Box(modifier = Modifier.fillMaxSize()) {
        OneUiCollapsingHeaderLayout(
            title = "Caller Tune & Ringtone",
            subtitle = "Customize your call sounds inside Oscellion Studio.",
            expandedHeightDp = 225.dp,
            onBack = {
                CallerTunePlayer.stopPreview()
                activePreviewMode = null
                onBack()
            }
        ) { _ ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp)
            ) {
                // SCOPE CALLOUT CARD
                item {
                    GroupedSettingsCard(palette = palette) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            LiquidGlassIconTile(
                                gradientColors = listOf(
                                    Color(0xFF323236),
                                    Color(0xFF1C1C1E),
                                    Color(0xFF0E0E10),
                                ),
                                darkTheme = colors.isDark,
                                modifier = Modifier.padding(top = 2.dp)
                            ) {
                                OscellionMetallicEmblem()
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Oscellion Calls Only",
                                    style = TextStyle(
                                        fontFamily = CallAudioFontFamily,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        lineHeight = 19.sp,
                                        letterSpacing = (-0.22).sp,
                                        color = palette.primaryText,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    )
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "These sounds play only during Oscellion Studio calls and never change your phone’s ringtone.",
                                    style = TextStyle(
                                        fontFamily = CallAudioFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Normal,
                                        lineHeight = 18.5.sp,
                                        letterSpacing = (-0.06).sp,
                                        color = palette.secondaryText,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(28.dp))
                }

                // =============================================================
                // SECTION 1: CALLER TUNE (Online Library)
                // =============================================================
                item {
                    val activeCt = callerTuneCfg
                    val callerTuneSubtitle = if (activeCt != null) {
                        "${activeCt.artist.ifBlank { "Online Music Library" }} · ${activeCt.durationSec}s clip"
                    } else {
                        "Standard ringback tone for callers"
                    }

                    SettingsSectionHeader(
                        title = "CALLER TUNE",
                        trailingLabel = "Online Library",
                        palette = palette
                    )

                    GroupedSettingsCard(palette = palette) {
                        // Row 1: Current Caller Tune Status
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            LiquidGlassIconTile(
                                gradientColors = listOf(
                                    Color(0xFFFF517C),
                                    Color(0xFFE02469),
                                    Color(0xFF9D1E7D),
                                ),
                                darkTheme = colors.isDark
                            ) {
                                ParsedVectorIcon(
                                    pathData = MUSIC_NOTE_PATH_DATA,
                                    viewportSize = 24f,
                                    iconSize = 19.dp,
                                    fill = true
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeCt?.title ?: "No Caller Tune",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(
                                        fontFamily = CallAudioFontFamily,
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = (-0.23).sp,
                                        color = palette.primaryText,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    )
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = callerTuneSubtitle,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(
                                        fontFamily = CallAudioFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = palette.secondaryText,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    )
                                )
                            }

                            if (isSavingCallerTune) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = Color(0xFFE02469)
                                )
                            } else if (activeCt != null) {
                                GradientPlayPauseCircleButton(
                                    isPlaying = activePreviewMode == "callertune",
                                    gradientColors = listOf(
                                        Color(0xFFFF517C),
                                        Color(0xFFE02469),
                                        Color(0xFF9D1E7D),
                                    ),
                                    contentDescriptionText = if (activePreviewMode == "callertune") {
                                        "Pause caller tune preview"
                                    } else {
                                        "Preview caller tune"
                                    },
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        togglePreviewCallerTune()
                                    }
                                )
                            } else {
                                Text(
                                    text = "Off",
                                    style = TextStyle(
                                        fontFamily = CallAudioFontFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = palette.tertiaryText,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    )
                                )
                            }
                        }

                        InsetHairlineDivider(palette = palette)

                        // Row 2: Choose from Online Library
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Button) {
                                    SoundManager.playReaction()
                                    CallerTunePlayer.stopPreview()
                                    activePreviewMode = null
                                    showOnlineCallerTunePicker = true
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            LiquidGlassIconTile(
                                gradientColors = listOf(
                                    Color(0xFFB870FF),
                                    Color(0xFF8B46EB),
                                    Color(0xFF5928BE),
                                ),
                                darkTheme = colors.isDark
                            ) {
                                OnlineLibraryIcon()
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Choose from Online Library",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(
                                        fontFamily = CallAudioFontFamily,
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        letterSpacing = (-0.23).sp,
                                        color = palette.primaryText,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    )
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Browse trending and curated songs",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(
                                        fontFamily = CallAudioFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = palette.secondaryText,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    )
                                )
                            }

                            DisclosureChevronIcon(color = palette.chevron)
                        }

                        AnimatedVisibility(
                            visible = activeCt != null && !isSavingCallerTune,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            Column {
                                InsetHairlineDivider(palette = palette)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(role = Role.Button) {
                                            SoundManager.playReaction()
                                            applyCallerTune(null)
                                        }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    LiquidGlassIconTile(
                                        gradientColors = listOf(
                                            Color(0xFFFF6961),
                                            Color(0xFFFF3B30),
                                            Color(0xFFC61A10),
                                        ),
                                        darkTheme = colors.isDark
                                    ) {
                                        Icon(
                                            imageVector = Lucide.Trash2,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Remove Caller Tune",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = TextStyle(
                                                fontFamily = CallAudioFontFamily,
                                                fontSize = 15.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                letterSpacing = (-0.23).sp,
                                                color = Color(0xFFFF3B30),
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            )
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Revert callers back to standard ringing",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = TextStyle(
                                                fontFamily = CallAudioFontFamily,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Normal,
                                                color = palette.secondaryText,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    SettingsSectionFooter(
                        text = "Callers hear this song while your line rings. Available only from the Oscellion Online Music Library.",
                        palette = palette
                    )

                    Spacer(modifier = Modifier.height(28.dp))
                }

                // =============================================================
                // SECTION 2: INCOMING RINGTONE (On This Device)
                // =============================================================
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
                            "${ringtoneCfg.artist.ifBlank { "Local Device Music" }} · $range"
                        }
                    }

                    SettingsSectionHeader(
                        title = "INCOMING RINGTONE",
                        trailingLabel = "On This Device",
                        palette = palette
                    )

                    GroupedSettingsCard(palette = palette) {
                        // Row 1: Current Ringtone + 3-Stop Gradient Play/Pause Circle Button
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            LiquidGlassIconTile(
                                gradientColors = listOf(
                                    Color(0xFF3DD968),
                                    Color(0xFF22B34C),
                                    Color(0xFF118235),
                                ),
                                darkTheme = colors.isDark
                            ) {
                                ParsedVectorIcon(
                                    pathData = PHONE_ICON_PATH_DATA,
                                    viewportSize = 24f,
                                    iconSize = 19.dp,
                                    fill = false,
                                    strokeWidth = 2.1.dp
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (ringtoneCfg.useCustom) ringtoneCfg.title else "System Default",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(
                                        fontFamily = CallAudioFontFamily,
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = (-0.23).sp,
                                        color = palette.primaryText,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    )
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = trimLabel,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(
                                        fontFamily = CallAudioFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = palette.secondaryText,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    )
                                )
                            }

                            if (isSavingRingtone) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = Color(0xFF10B981)
                                )
                            } else {
                                GradientPlayPauseCircleButton(
                                    isPlaying = activePreviewMode == "ringtone",
                                    gradientColors = listOf(
                                        Color(0xFF34D399),
                                        Color(0xFF10B981),
                                        Color(0xFF047857),
                                    ),
                                    contentDescriptionText = if (activePreviewMode == "ringtone") {
                                        "Pause ringtone preview"
                                    } else {
                                        "Preview incoming ringtone"
                                    },
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        togglePreviewRingtone()
                                    }
                                )
                            }
                        }

                        InsetHairlineDivider(palette = palette)

                        // Row 2: Choose from Device Music
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Button) {
                                    SoundManager.playReaction()
                                    CallerTunePlayer.stopPreview()
                                    activePreviewMode = null
                                    showLocalRingtonePicker = true
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            LiquidGlassIconTile(
                                gradientColors = listOf(
                                    Color(0xFF2CD6CF),
                                    Color(0xFF0EA5A8),
                                    Color(0xFF067382),
                                ),
                                darkTheme = colors.isDark
                            ) {
                                AudioWaveformIcon()
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Choose from Device Music",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(
                                        fontFamily = CallAudioFontFamily,
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        letterSpacing = (-0.23).sp,
                                        color = palette.primaryText,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    )
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Pick a local song and trim the hook",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(
                                        fontFamily = CallAudioFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = palette.secondaryText,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    )
                                )
                            }

                            DisclosureChevronIcon(color = palette.chevron)
                        }

                        AnimatedVisibility(
                            visible = ringtoneCfg.useCustom && !isSavingRingtone,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            Column {
                                InsetHairlineDivider(palette = palette)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(role = Role.Button) {
                                            SoundManager.playReaction()
                                            CallerTunePlayer.stopPreview()
                                            activePreviewMode = null
                                            ringtoneCfg = CallAudioPreferences.resetRingtoneToDefault(context)
                                            statusPillMessage = "Restored default ringtone"
                                        }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    LiquidGlassIconTile(
                                        gradientColors = listOf(
                                            Color(0xFF8E8E93),
                                            Color(0xFF636366),
                                            Color(0xFF3A3A3C),
                                        ),
                                        darkTheme = colors.isDark
                                    ) {
                                        Icon(
                                            imageVector = Lucide.Trash2,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Reset to System Default",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = TextStyle(
                                                fontFamily = CallAudioFontFamily,
                                                fontSize = 15.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                letterSpacing = (-0.23).sp,
                                                color = palette.primaryText,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            )
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Remove custom song and use device default",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = TextStyle(
                                                fontFamily = CallAudioFontFamily,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Normal,
                                                color = palette.secondaryText,
                                                platformStyle = PlatformTextStyle(includeFontPadding = false)
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    SettingsSectionFooter(
                        text = "Plays on your device when someone calls you in Oscellion. Trimmed songs are saved on your device so incoming calls still ring when your screen is locked.",
                        palette = palette
                    )

                    Spacer(modifier = Modifier.height(28.dp))
                }

                // =============================================================
                // SECTION 3: SOUND & HAPTICS
                // =============================================================
                item {
                    SettingsSectionHeader(
                        title = "SOUND & HAPTICS",
                        trailingLabel = null,
                        palette = palette
                    )

                    GroupedSettingsCard(palette = palette) {
                        // Row 1: Ringtone Volume with Liquid Jelly Knob Slider
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    LiquidGlassIconTile(
                                        gradientColors = listOf(
                                            Color(0xFF4DAAFF),
                                            Color(0xFF007AFF),
                                            Color(0xFF004FC4),
                                        ),
                                        darkTheme = colors.isDark
                                    ) {
                                        VolumeSpeakerIcon(
                                            color = Color.White,
                                            showWaves = true,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }

                                    Text(
                                        text = "Ringtone Volume",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = TextStyle(
                                            fontFamily = CallAudioFontFamily,
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            letterSpacing = (-0.23).sp,
                                            color = palette.primaryText,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        )
                                    )
                                }

                                Text(
                                    text = "${(ringtoneVolume * 100f).roundToInt()}%",
                                    style = TextStyle(
                                        fontFamily = CallAudioFontFamily,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFeatureSettings = "tnum",
                                        color = palette.secondaryText,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                                    )
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                VolumeSpeakerIcon(
                                    color = palette.tertiaryText,
                                    showWaves = false,
                                    modifier = Modifier.size(16.dp)
                                )

                                LiquidJellySlider(
                                    value = ringtoneVolume,
                                    onValueChange = { fraction ->
                                        ringtoneVolume = fraction.coerceIn(0f, 1f)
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
                                    accentColor = palette.sliderAccent,
                                    inactiveTrackColor = palette.sliderTrackInactive,
                                    modifier = Modifier.weight(1f)
                                )

                                VolumeSpeakerIcon(
                                    color = palette.tertiaryText,
                                    showWaves = true,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        InsetHairlineDivider(palette = palette)

                        // Row 2: Vibrate While Ringing with Liquid Glass Toggle
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                LiquidGlassIconTile(
                                    gradientColors = listOf(
                                        Color(0xFF7D7BFF),
                                        Color(0xFF5856D6),
                                        Color(0xFF3A35AB),
                                    ),
                                    darkTheme = colors.isDark
                                ) {
                                    VibratePhoneIcon()
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Vibrate While Ringing",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = TextStyle(
                                            fontFamily = CallAudioFontFamily,
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            letterSpacing = (-0.23).sp,
                                            color = palette.primaryText,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "Vibrate with your custom or default ringtone",
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        style = TextStyle(
                                            fontFamily = CallAudioFontFamily,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Normal,
                                            lineHeight = 17.5.sp,
                                            color = palette.secondaryText,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        )
                                    )
                                }
                            }

                            LiquidGlassToggle(
                                checked = ringtoneVibrate,
                                onCheckedChange = { enabled ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    SoundManager.playReaction()
                                    ringtoneVibrate = enabled
                                    ringtoneCfg = CallAudioPreferences.updateRingtonePlaybackSettings(
                                        context = context,
                                        vibrate = enabled
                                    )
                                    statusPillMessage = if (enabled) "Vibration turned on" else "Vibration turned off"
                                },
                                activeTrackColor = palette.toggleTrackActive,
                                inactiveTrackColor = palette.toggleTrackInactive
                            )
                        }
                    }

                    SettingsSectionFooter(
                        text = "Controls ringtone loudness and incoming call vibration inside Oscellion Studio.",
                        palette = palette
                    )
                }
            }
        }

        // Non-blocking floating status pill
        AnimatedVisibility(
            visible = statusPillMessage != null,
            enter = fadeIn(tween(180)) + slideInVertically(tween(200)) { -it / 2 },
            exit = fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 64.dp)
        ) {
            Box(
                modifier = Modifier
                    .shadow(elevation = 10.dp, shape = CircleShape)
                    .clip(CircleShape)
                    .background(palette.statusPillBg)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = statusPillMessage.orEmpty(),
                    style = TextStyle(
                        fontFamily = CallAudioFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.statusPillText,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    )
                )
            }
        }
    }

    // ── Online Music Library Picker (Bottom Sheet, strictly online tracks for CallerTune) ──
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

    // ── Device Local Music Player & Trimmer (Bottom Sheet, strictly local files for Ringtone) ──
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
private fun GroupedSettingsCard(
    palette: CallAudioDesignPalette,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val cardShape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (palette.darkTheme) 0.dp else 1.5.dp,
                shape = cardShape,
                ambientColor = Color.Black.copy(alpha = 0.08f),
                spotColor = Color.Black.copy(alpha = 0.08f),
            )
            .clip(cardShape)
            .background(palette.cardBackground)
            .border(width = 0.75.dp, color = palette.cardBorder, shape = cardShape),
        content = content,
    )
}

@Composable
private fun SettingsSectionHeader(
    title: String,
    trailingLabel: String?,
    palette: CallAudioDesignPalette,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = TextStyle(
                fontFamily = CallAudioFontFamily,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.5.sp,
                color = palette.secondaryText,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
        )
        if (trailingLabel != null) {
            Text(
                text = trailingLabel,
                style = TextStyle(
                    fontFamily = CallAudioFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.tertiaryText,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
            )
        }
    }
}

@Composable
private fun SettingsSectionFooter(
    text: String,
    palette: CallAudioDesignPalette,
) {
    Text(
        text = text,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
        style = TextStyle(
            fontFamily = CallAudioFontFamily,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Normal,
            lineHeight = 17.8.sp,
            color = palette.secondaryText,
            platformStyle = PlatformTextStyle(includeFontPadding = false),
        ),
    )
}

@Composable
private fun InsetHairlineDivider(palette: CallAudioDesignPalette) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 66.dp)
            .height(0.5.dp)
            .background(palette.divider),
    )
}

/**
 * 36.dp squircle icon tile featuring multi-stop diagonal fill and refractive Liquid Glass corners.
 */
@Composable
private fun LiquidGlassIconTile(
    gradientColors: List<Color>,
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
    tileSize: Dp = 36.dp,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(11.dp)

    Box(
        modifier = modifier
            .size(tileSize)
            .shadow(
                elevation = if (darkTheme) 6.dp else 4.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (darkTheme) 0.55f else 0.18f),
                spotColor = Color.Black.copy(alpha = if (darkTheme) 0.55f else 0.22f),
            )
            .clip(shape)
            .drawWithCache {
                val cornerRadiusPx = 11.dp.toPx()
                val rimStrokePx = 1.5.dp.toPx()

                val bgBrush = Brush.linearGradient(
                    colorStops = arrayOf(
                        0.0f to gradientColors[0],
                        0.52f to gradientColors[1],
                        1.0f to gradientColors[2],
                    ),
                    start = Offset(size.width * 0.12f, 0f),
                    end = Offset(size.width * 0.88f, size.height),
                )

                val topLeftGlow = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = 0.32f),
                        0.58f to Color.White.copy(alpha = 0.06f),
                        1.0f to Color.Transparent,
                    ),
                    center = Offset(size.width * 0.10f, size.height * 0.10f),
                    radius = size.width * 0.65f,
                )

                val bottomRightGlow = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = 0.18f),
                        1.0f to Color.Transparent,
                    ),
                    center = Offset(size.width * 0.92f, size.height * 0.92f),
                    radius = size.width * 0.52f,
                )

                val glassBorderBrush = Brush.linearGradient(
                    colorStops = arrayOf(
                        0.00f to Color.White.copy(alpha = 0.94f),
                        0.22f to Color.White.copy(alpha = 0.36f),
                        0.45f to Color.White.copy(alpha = 0.03f),
                        0.56f to Color.White.copy(alpha = 0.03f),
                        0.78f to Color.White.copy(alpha = 0.30f),
                        1.00f to Color.White.copy(alpha = 0.85f),
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                )

                val inset = rimStrokePx / 2f

                onDrawBehind {
                    drawRect(brush = bgBrush)
                    drawRect(brush = topLeftGlow)
                    drawRect(brush = bottomRightGlow)
                    drawRoundRect(
                        brush = glassBorderBrush,
                        topLeft = Offset(inset, inset),
                        size = Size(size.width - rimStrokePx, size.height - rimStrokePx),
                        cornerRadius = CornerRadius(
                            (cornerRadiusPx - inset).coerceAtLeast(0f),
                            (cornerRadiusPx - inset).coerceAtLeast(0f),
                        ),
                        style = Stroke(width = rimStrokePx),
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun LiquidJellySlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    accentColor: Color,
    inactiveTrackColor: Color,
    modifier: Modifier = Modifier,
) {
    val clampedValue = value.coerceIn(0f, 1f)
    var trackWidthPx by remember { mutableIntStateOf(1) }
    var isPressed by remember { mutableStateOf(false) }
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val latestOnValueChangeFinished by rememberUpdatedState(onValueChangeFinished)

    val knobWidth by animateDpAsState(
        targetValue = if (isPressed) 28.dp else 24.dp,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 500f),
        label = "jellySliderKnobWidth",
    )
    val knobScale by animateFloatAsState(
        targetValue = if (isPressed) 1.15f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 500f),
        label = "jellySliderKnobScale",
    )

    val density = LocalDensity.current

    Box(
        modifier = modifier
            .height(30.dp)
            .onSizeChanged { trackWidthPx = it.width.coerceAtLeast(1) }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isPressed = true

                    fun updateFromX(x: Float) {
                        val halfKnobPx = with(density) { 12.dp.toPx() }
                        val usableWidth = (trackWidthPx - halfKnobPx * 2f).coerceAtLeast(1f)
                        val fraction = ((x - halfKnobPx) / usableWidth).coerceIn(0f, 1f)
                        latestOnValueChange(fraction)
                    }

                    try {
                        updateFromX(down.position.x)
                        down.consume()

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                                ?: break
                            if (change.pressed) {
                                updateFromX(change.position.x)
                                change.consume()
                            } else {
                                break
                            }
                        }
                    } finally {
                        isPressed = false
                        latestOnValueChangeFinished()
                    }
                }
            }
            .semantics {
                contentDescription = "Ringtone volume slider"
                stateDescription = "${(clampedValue * 100).roundToInt()} percent"
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp),
        ) {
            val radius = CornerRadius(size.height / 2f, size.height / 2f)

            drawRoundRect(
                color = inactiveTrackColor,
                cornerRadius = radius,
            )

            val fillWidth = (size.width * clampedValue).coerceAtLeast(0f)
            if (fillWidth > 0f) {
                drawRoundRect(
                    color = accentColor,
                    size = Size(fillWidth, size.height),
                    cornerRadius = radius,
                )
            }

            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.16f),
                        Color.Transparent,
                    ),
                    startY = 0f,
                    endY = size.height * 0.72f,
                ),
                cornerRadius = radius,
            )
        }

        val knobWidthPx = with(density) { knobWidth.toPx() }
        val maxOffsetPx = (trackWidthPx - knobWidthPx).coerceAtLeast(0f)
        val knobOffsetX = (clampedValue * maxOffsetPx).roundToInt()

        LiquidGlassPillKnob(
            width = knobWidth,
            height = 18.dp,
            scale = knobScale,
            modifier = Modifier.offset { IntOffset(knobOffsetX, 0) },
        )
    }
}

@Composable
private fun LiquidGlassToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    activeTrackColor: Color,
    inactiveTrackColor: Color,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val trackColor by animateColorAsState(
        targetValue = if (checked) activeTrackColor else inactiveTrackColor,
        animationSpec = tween(durationMillis = 320),
        label = "toggleTrackColor",
    )

    val knobWidth by animateDpAsState(
        targetValue = if (isPressed) 28.dp else 24.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 480f),
        label = "toggleKnobWidth",
    )

    val knobScale by animateFloatAsState(
        targetValue = if (isPressed) 1.24f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 480f),
        label = "toggleKnobScale",
    )

    val targetOffsetX = when {
        checked && isPressed -> 15.dp
        checked -> 18.dp
        isPressed -> (-1).dp
        else -> 2.dp
    }

    val knobOffsetX by animateDpAsState(
        targetValue = targetOffsetX,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = 420f,
        ),
        label = "toggleKnobOffsetX",
    )

    Box(
        modifier = modifier
            .size(width = 44.dp, height = 22.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) },
            )
            .semantics {
                stateDescription = if (checked) "On" else "Off"
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(
                color = trackColor,
                cornerRadius = radius,
            )
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = if (checked) 0.20f else 0.15f),
                        Color.Transparent,
                    ),
                    startY = 0f,
                    endY = size.height * 0.45f,
                ),
                cornerRadius = radius,
            )
        }

        LiquidGlassPillKnob(
            width = knobWidth,
            height = 18.dp,
            scale = knobScale,
            modifier = Modifier.offset(x = knobOffsetX),
        )
    }
}

@Composable
private fun LiquidGlassPillKnob(
    width: Dp,
    height: Dp,
    scale: Float,
    modifier: Modifier = Modifier,
) {
    val pillShape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .size(width = width, height = height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = 3.dp,
                shape = pillShape,
                ambientColor = Color.Black.copy(alpha = 0.22f),
                spotColor = Color.Black.copy(alpha = 0.24f),
            )
            .clip(pillShape)
            .drawWithCache {
                val r = CornerRadius(size.height / 2f, size.height / 2f)
                val topGloss = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = 0.96f),
                        0.46f to Color.White.copy(alpha = 0.18f),
                        0.55f to Color.Transparent,
                    ),
                    startY = 0f,
                    endY = size.height,
                )
                val bottomRim = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.55f to Color.Transparent,
                        1.0f to Color.White.copy(alpha = 0.85f),
                    ),
                    startY = 0f,
                    endY = size.height,
                )
                val borderStroke = 0.75.dp.toPx()

                onDrawBehind {
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.90f),
                        cornerRadius = r,
                    )
                    drawRoundRect(brush = topGloss, cornerRadius = r)
                    drawRoundRect(brush = bottomRim, cornerRadius = r)
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.09f),
                        cornerRadius = r,
                        style = Stroke(width = borderStroke),
                    )
                }
            },
    )
}

@Composable
private fun GradientPlayPauseCircleButton(
    isPlaying: Boolean,
    gradientColors: List<Color>,
    contentDescriptionText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    buttonSize: Dp = 36.dp,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 600f),
        label = "playPausePressScale",
    )

    val rawPlayPath = remember { parseAndroidPathSafely(PLAY_TRIANGLE_PATH_DATA) }

    Box(
        modifier = modifier
            .size(buttonSize)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics {
                contentDescription = contentDescriptionText
            }
            .drawWithCache {
                val scaleFactor = min(size.width, size.height) / 24f
                val matrix = Matrix().apply { setScale(scaleFactor, scaleFactor) }
                val scaledPlayPath = android.graphics.Path(rawPlayPath).apply {
                    transform(matrix)
                }.asComposePath()

                val circleBrush = Brush.linearGradient(
                    colorStops = arrayOf(
                        0.00f to gradientColors[0],
                        0.52f to gradientColors[1],
                        1.00f to gradientColors[2],
                    ),
                    start = Offset(size.width * 0.15f, size.height * 0.10f),
                    end = Offset(size.width * 0.85f, size.height * 0.90f),
                )

                onDrawBehind {
                    drawCircle(
                        brush = circleBrush,
                        radius = 10f * scaleFactor,
                        center = Offset(size.width / 2f, size.height / 2f),
                    )

                    if (isPlaying) {
                        val barCorner = CornerRadius(1.15f * scaleFactor, 1.15f * scaleFactor)
                        drawRoundRect(
                            color = Color.White,
                            topLeft = Offset(8.15f * scaleFactor, 7.9f * scaleFactor),
                            size = Size(2.95f * scaleFactor, 8.2f * scaleFactor),
                            cornerRadius = barCorner,
                        )
                        drawRoundRect(
                            color = Color.White,
                            topLeft = Offset(12.9f * scaleFactor, 7.9f * scaleFactor),
                            size = Size(2.95f * scaleFactor, 8.2f * scaleFactor),
                            cornerRadius = barCorner,
                        )
                    } else {
                        drawPath(
                            path = scaledPlayPath,
                            color = Color.White,
                        )
                    }
                }
            },
    )
}

@Composable
private fun OscellionMetallicEmblem(modifier: Modifier = Modifier) {
    val rawPath = remember { parseAndroidPathSafely(OSCELLION_MARK_PATH_DATA) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val scale = min(size.width, size.height) / 1024f
                val matrix = Matrix().apply { setScale(scale, scale) }
                val scaledPath = android.graphics.Path(rawPath).apply {
                    transform(matrix)
                }.asComposePath().apply {
                    fillType = PathFillType.EvenOdd
                }

                val metalBrush = Brush.linearGradient(
                    colorStops = arrayOf(
                        0.00f to Color(0xFFFFFFFF),
                        0.25f to Color(0xFFF5F5F7),
                        0.50f to Color(0xFFD1D1D6),
                        0.85f to Color(0xFF8E8E93),
                        1.00f to Color(0xFF58585C),
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                )

                val specularBrush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = 0.80f),
                        0.5f to Color.White.copy(alpha = 0.10f),
                        1.0f to Color.Transparent,
                    ),
                    center = Offset(size.width * 0.30f, size.height * 0.30f),
                    radius = size.width * 0.60f,
                )

                onDrawBehind {
                    clipPath(scaledPath) {
                        drawPath(path = scaledPath, brush = metalBrush)
                        drawRect(brush = specularBrush)
                    }
                }
            },
    )
}

@Composable
private fun ParsedVectorIcon(
    pathData: String,
    viewportSize: Float,
    iconSize: Dp,
    fill: Boolean,
    strokeWidth: Dp = 2.dp,
    tint: Color = Color.White,
) {
    val rawPath = remember(pathData) { parseAndroidPathSafely(pathData) }

    Box(
        modifier = Modifier
            .size(iconSize)
            .drawWithCache {
                val scale = min(size.width, size.height) / viewportSize
                val matrix = Matrix().apply { setScale(scale, scale) }
                val scaledPath = android.graphics.Path(rawPath).apply {
                    transform(matrix)
                }.asComposePath()
                val strokePx = strokeWidth.toPx()

                onDrawBehind {
                    if (fill) {
                        drawPath(path = scaledPath, color = tint)
                    } else {
                        drawPath(
                            path = scaledPath,
                            color = tint,
                            style = Stroke(
                                width = strokePx,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            ),
                        )
                    }
                }
            },
    )
}

@Composable
private fun OnlineLibraryIcon() {
    Canvas(modifier = Modifier.size(19.dp)) {
        val s = size.width / 24f
        val stroke = Stroke(width = 2.1f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawCircle(
            color = Color.White,
            radius = 7f * s,
            center = Offset(11f * s, 11f * s),
            style = stroke,
        )
        drawLine(
            color = Color.White,
            start = Offset(16.5f * s, 16.5f * s),
            end = Offset(20f * s, 20f * s),
            strokeWidth = 2.1f * s,
            cap = StrokeCap.Round,
        )
        val handPath = Path().apply {
            moveTo(11f * s, 8f * s)
            lineTo(11f * s, 12f * s)
            lineTo(13f * s, 13f * s)
        }
        drawPath(path = handPath, color = Color.White, style = stroke)
    }
}

@Composable
private fun AudioWaveformIcon() {
    Canvas(modifier = Modifier.size(19.dp)) {
        val s = size.width / 24f
        val strokeW = 2.1f * s
        val bars = listOf(
            Triple(2f, 10f, 13f),
            Triple(6f, 6f, 17f),
            Triple(10f, 3f, 21f),
            Triple(14f, 8f, 15f),
            Triple(18f, 5f, 18f),
            Triple(22f, 10f, 13f),
        )
        bars.forEach { (x, y1, y2) ->
            drawLine(
                color = Color.White,
                start = Offset(x * s, y1 * s),
                end = Offset(x * s, y2 * s),
                strokeWidth = strokeW,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun VolumeSpeakerIcon(
    color: Color,
    showWaves: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val s = size.width / 24f
        val speakerPath = Path().apply {
            moveTo(11f * s, 5f * s)
            lineTo(6f * s, 9f * s)
            lineTo(2f * s, 9f * s)
            lineTo(2f * s, 15f * s)
            lineTo(6f * s, 15f * s)
            lineTo(11f * s, 19f * s)
            close()
        }
        drawPath(path = speakerPath, color = color)

        if (showWaves) {
            val waveStroke = Stroke(width = 2.0f * s, cap = StrokeCap.Round)
            drawArc(
                color = color,
                startAngle = -45f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(7.5f * s, 7f * s),
                size = Size(10f * s, 10f * s),
                style = waveStroke,
            )
            drawArc(
                color = color,
                startAngle = -45f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(3.5f * s, 3f * s),
                size = Size(18f * s, 18f * s),
                style = waveStroke,
            )
        }
    }
}

@Composable
private fun VibratePhoneIcon() {
    Canvas(modifier = Modifier.size(19.dp)) {
        val s = size.width / 24f
        val strokeW = 2.1f * s
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(7f * s, 4f * s),
            size = Size(10f * s, 16f * s),
            cornerRadius = CornerRadius(2f * s, 2f * s),
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawLine(
            color = Color.White,
            start = Offset(3f * s, 8f * s),
            end = Offset(3f * s, 16f * s),
            strokeWidth = strokeW,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = Color.White,
            start = Offset(21f * s, 8f * s),
            end = Offset(21f * s, 16f * s),
            strokeWidth = strokeW,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun DisclosureChevronIcon(color: Color) {
    Canvas(modifier = Modifier.size(18.dp)) {
        val s = size.width / 24f
        val path = Path().apply {
            moveTo(9f * s, 18f * s)
            lineTo(15f * s, 12f * s)
            lineTo(9f * s, 6f * s)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 2.4f * s, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

private fun parseAndroidPathSafely(pathData: String): android.graphics.Path {
    return try {
        PathParser().parsePathString(pathData).toPath().asAndroidPath()
    } catch (_: Exception) {
        android.graphics.Path()
    }
}
