package com.chroma.studio.ui.screens

import com.chroma.studio.ui.components.OneUiCollapsingHeaderLayout
import android.content.Context
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.chroma.studio.ChatNotificationBuilder
import com.chroma.studio.ChromaApp
import com.chroma.studio.chat.sound.AVAILABLE_NOTIFICATION_TONES
import com.chroma.studio.data.AppUpdateManager
import com.chroma.studio.ui.components.ConfigureDialogEdgeToEdge
import com.chroma.studio.webrtc.CallPermissionHelper
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chroma.studio.chat.sound.SoundManager
import com.chroma.studio.model.UserProfile
import com.chroma.studio.ui.components.AppleIconBadge
import com.chroma.studio.ui.components.AppleSettingDivider
import com.chroma.studio.ui.components.AppleSettingsGroup
import com.chroma.studio.ui.components.AppleSwitch
import com.chroma.studio.ui.components.ToastManager
import com.chroma.studio.ui.components.LucideFilled
import com.chroma.studio.ui.theme.LocalOscellionColors
import com.composables.icons.lucide.AtSign
import com.composables.icons.lucide.HeartHandshake
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.*

/**
 * Flagship Chroma Studio Notification Preferences Screen.
 * Provides granular notification channels, quiet hours management,
 * and delivery methods with 100% theme-accurate glassmorphism styling.
 */
@Composable
fun NotificationsSettingsScreen(
    profile: UserProfile,
    onSave: (UserProfile) -> Unit,
    onBack: () -> Unit,
    onOpenCallAudioSettings: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val colors = LocalOscellionColors.current
    val prefs = remember { context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE) }

    // Master toggles from profile
    var pushEnabled by remember { mutableStateOf(profile.pushNotificationsEnabled) }
    var emailEnabled by remember { mutableStateOf(profile.emailNotificationsEnabled) }
    var quietMode by remember { mutableStateOf(profile.quietModeEnabled) }
    val lifecycleOwner = LocalLifecycleOwner.current
    var fullScreenCallsGranted by remember {
        mutableStateOf(CallPermissionHelper.canUseFullScreenIntent(context))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                fullScreenCallsGranted = CallPermissionHelper.canUseFullScreenIntent(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Video Studio & Project Notifications from prefs
    var notifProjectExports by remember { mutableStateOf(prefs.getBoolean("notif_project_exports", true)) }
    var notifProjectCollab by remember { mutableStateOf(prefs.getBoolean("notif_project_collab", true)) }
    var notifTimelineRender by remember { mutableStateOf(prefs.getBoolean("notif_timeline_render", true)) }

    // Granular activity toggles from prefs
    var notifLikes by remember { mutableStateOf(prefs.getBoolean("notif_likes", true)) }
    var notifComments by remember { mutableStateOf(prefs.getBoolean("notif_comments", true)) }
    var notifFollows by remember { mutableStateOf(prefs.getBoolean("notif_follows", true)) }
    var notifMentions by remember { mutableStateOf(prefs.getBoolean("notif_mentions", true)) }
    var notifRemixes by remember { mutableStateOf(prefs.getBoolean("notif_remixes", true)) }
    var notifDrops by remember { mutableStateOf(prefs.getBoolean("notif_drops", true)) }
    var notifSounds by remember { mutableStateOf(prefs.getBoolean("notif_sounds", true)) }
    var notifHaptics by remember { mutableStateOf(prefs.getBoolean("notif_haptics", true)) }
    var selectedToneId by remember { mutableStateOf(SoundManager.getSelectedToneId(context)) }
    var showSoundPickerDialog by remember { mutableStateOf(false) }

    var hasChanges by remember { mutableStateOf(false) }

    LaunchedEffect(
        pushEnabled, emailEnabled, quietMode,
        notifProjectExports, notifProjectCollab, notifTimelineRender,
        notifLikes, notifComments, notifFollows, notifMentions, notifRemixes,
        notifDrops, notifSounds, notifHaptics
    ) {
        hasChanges = (pushEnabled != profile.pushNotificationsEnabled) ||
                     (emailEnabled != profile.emailNotificationsEnabled) ||
                     (quietMode != profile.quietModeEnabled) ||
                     (notifProjectExports != prefs.getBoolean("notif_project_exports", true)) ||
                     (notifProjectCollab != prefs.getBoolean("notif_project_collab", true)) ||
                     (notifTimelineRender != prefs.getBoolean("notif_timeline_render", true)) ||
                     (notifLikes != prefs.getBoolean("notif_likes", true)) ||
                     (notifComments != prefs.getBoolean("notif_comments", true)) ||
                     (notifFollows != prefs.getBoolean("notif_follows", true)) ||
                     (notifMentions != prefs.getBoolean("notif_mentions", true)) ||
                     (notifRemixes != prefs.getBoolean("notif_remixes", true)) ||
                     (notifDrops != prefs.getBoolean("notif_drops", true)) ||
                     (notifSounds != prefs.getBoolean("notif_sounds", true)) ||
                     (notifHaptics != prefs.getBoolean("notif_haptics", true))
    }

    fun saveAll() {
        SoundManager.playReaction()
        prefs.edit().apply {
            putBoolean("push_notifications_dm", pushEnabled)
            putBoolean("notif_project_exports", notifProjectExports)
            putBoolean("notif_project_collab", notifProjectCollab)
            putBoolean("notif_timeline_render", notifTimelineRender)
            putBoolean("notif_likes", notifLikes)
            putBoolean("notif_comments", notifComments)
            putBoolean("notif_follows", notifFollows)
            putBoolean("notif_mentions", notifMentions)
            putBoolean("notif_remixes", notifRemixes)
            putBoolean("notif_drops", notifDrops)
            putBoolean("notif_sounds", notifSounds)
            putBoolean("notif_haptics", notifHaptics)
            apply()
        }
        // Mirror all push/quiet/granular flags to oscellion_notif_prefs so ChromaMessagingService and HomeActivity enforce them live
        context.getSharedPreferences("oscellion_notif_prefs", Context.MODE_PRIVATE).edit().apply {
            putBoolean("push_notifications_enabled", pushEnabled)
            putBoolean("push_notifications_dm", pushEnabled)
            putBoolean("quiet_mode_enabled", quietMode)
            putBoolean("notif_project_exports", notifProjectExports)
            putBoolean("notif_project_collab", notifProjectCollab)
            putBoolean("notif_timeline_render", notifTimelineRender)
            putBoolean("notif_likes", notifLikes)
            putBoolean("notif_comments", notifComments)
            putBoolean("notif_follows", notifFollows)
            putBoolean("notif_mentions", notifMentions)
            putBoolean("notif_remixes", notifRemixes)
            putBoolean("notif_drops", notifDrops)
            putBoolean("notif_sounds", notifSounds)
            putBoolean("notif_haptics", notifHaptics)
            apply()
        }
        ToastManager.showToast("Notification preferences updated")
        onSave(
            profile.copy(
                pushNotificationsEnabled = pushEnabled,
                emailNotificationsEnabled = emailEnabled,
                quietModeEnabled = quietMode
            )
        )
    }

    OneUiCollapsingHeaderLayout(
        title = "Notifications",
        subtitle = "Preferences & delivery alerts",
        expandedHeightDp = 240.dp,
        onBack = onBack,
        headerActions = { compactTitleAlpha ->
            val saveInteraction = remember { MutableInteractionSource() }
            val isSavePressed by saveInteraction.collectIsPressedAsState()
            val saveScale by animateFloatAsState(
                targetValue = if (isSavePressed) 0.94f else 1f,
                animationSpec = spring(dampingRatio = 0.7f, stiffness = 400f),
                label = "saveScale"
            )

            Box(
                modifier = Modifier
                    .height(34.dp)
                    .graphicsLayer {
                        scaleX = saveScale
                        scaleY = saveScale
                    }
                    .clip(CircleShape)
                    .background(
                        if (hasChanges) {
                            Brush.horizontalGradient(listOf(Color(0xFF0381FE), Color(0xFF0072DE)))
                        } else {
                            SolidColor(if (colors.isDark) Color(0xFF26262B) else Color(0xFFF1F3F7))
                        }
                    )
                    .clickable(
                        interactionSource = saveInteraction,
                        indication = null
                    ) { saveAll() }
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (hasChanges) "Save" else "Done",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (hasChanges) Color.White else colors.textMain
                )
            }
        }
    ) { collapseProgress ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            // ── Section 1: Push Delivery Master ──
            item {
                AppleSettingsGroup(
                    header = "Delivery & System",
                    footer = "When disabled, you will not receive real-time push alerts or timeline render notifications on this device."
                ) {
                    NotificationSettingRow(
                        title = "Allow Push Notifications",
                        subtitle = "Deliver real-time banners, sounds, and active badges",
                        icon = LucideFilled.Bell,
                        iconColor = Color(0xFF0055FF),
                        iconGradient = listOf(Color(0xFF0381FE), Color(0xFF0055FF)),
                        checked = pushEnabled,
                        onCheckedChange = {
                            SoundManager.playReaction()
                            pushEnabled = it
                        }
                    )

                    AppleSettingDivider()

                    NotificationSettingRow(
                        title = "Quiet Hours Mode",
                        subtitle = "Silence banners and alerts between 10:00 PM and 8:00 AM",
                        icon = LucideFilled.Moon,
                        iconColor = Color(0xFF5856D6),
                        iconGradient = listOf(Color(0xFF6366F1), Color(0xFF4338CA)),
                        checked = quietMode,
                        onCheckedChange = {
                            SoundManager.playReaction()
                            quietMode = it
                        }
                    )

                    AppleSettingDivider()

                    NotificationActionRow(
                        title = "Full-Screen Lock Screen Calls",
                        subtitle = if (fullScreenCallsGranted) {
                            "Enabled — incoming calls wake & open full screen when locked"
                        } else {
                            "Action needed on Android 14+ — tap to allow full-screen call alerts"
                        },
                        statusLabel = if (fullScreenCallsGranted) "Granted" else "Allow",
                        statusHighlighted = !fullScreenCallsGranted,
                        icon = Lucide.Phone,
                        iconColor = if (fullScreenCallsGranted) Color(0xFF34C759) else Color(0xFFFF9500),
                        iconGradient = if (fullScreenCallsGranted) {
                            listOf(Color(0xFF34D465), Color(0xFF1E8738))
                        } else {
                            listOf(Color(0xFFFF9F0A), Color(0xFFC93E00))
                        },
                        onClick = {
                            SoundManager.playReaction()
                            if (!CallPermissionHelper.openFullScreenIntentSettings(context)) {
                                ToastManager.showToast("Open Android App Info > Notifications to allow full-screen alerts")
                            }
                        }
                    )

                    if (onOpenCallAudioSettings != null) {
                        AppleSettingDivider()

                        NotificationActionRow(
                            title = "Callertune & Ringtone",
                            subtitle = "Online CallerTune for callers & local music ringtone (app only)",
                            statusLabel = "Open",
                            statusHighlighted = true,
                            icon = Lucide.Music,
                            iconColor = Color(0xFFEC4899),
                            iconGradient = listOf(Color(0xFFEC4899), Color(0xFF8B5CF6)),
                            onClick = {
                                SoundManager.playReaction()
                                onOpenCallAudioSettings.invoke()
                            }
                        )
                    }
                }
            }

            // ── Section 2: Projects & Video Studio Alerts ──
            item {
                AnimatedVisibility(
                    visible = pushEnabled,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    AppleSettingsGroup(
                        header = "Projects & Studio Notifications",
                        footer = "Configure notifications for background video rendering, ProRes exports, and multi-creator collaboration."
                    ) {
                        NotificationSettingRow(
                            title = "Video Render & Export Alerts",
                            subtitle = "Alerts when 4K ProRes exports or background timeline renders complete",
                            icon = LucideFilled.Video,
                            iconColor = Color(0xFF34C759),
                            iconGradient = listOf(Color(0xFF34D465), Color(0xFF1E8738)),
                            checked = notifProjectExports,
                            onCheckedChange = {
                                SoundManager.playReaction()
                                notifProjectExports = it
                            }
                        )

                        AppleSettingDivider()

                        NotificationSettingRow(
                            title = "Project Collaboration & Invites",
                            subtitle = "Notify when invited to collaborate on or edit shared video timelines",
                            icon = LucideFilled.Users,
                            iconColor = Color(0xFF0055FF),
                            iconGradient = listOf(Color(0xFF0381FE), Color(0xFF0055FF)),
                            checked = notifProjectCollab,
                            onCheckedChange = {
                                SoundManager.playReaction()
                                notifProjectCollab = it
                            }
                        )

                        AppleSettingDivider()

                        NotificationSettingRow(
                            title = "Timeline Background Processing",
                            subtitle = "Progress notifications for proxy generation and optical flow stabilization",
                            icon = LucideFilled.Layers,
                            iconColor = Color(0xFFFF9500),
                            iconGradient = listOf(Color(0xFFFF9F0A), Color(0xFFC93E00)),
                            checked = notifTimelineRender,
                            onCheckedChange = {
                                SoundManager.playReaction()
                                notifTimelineRender = it
                            }
                        )

                        AppleSettingDivider()

                        NotificationSettingRow(
                            title = "Remixes & Asset Re-use",
                            subtitle = "Alerts when creators remix your audio tracks or video transitions",
                            icon = Lucide.HeartHandshake,
                            iconColor = Color(0xFF0EA5E9),
                            iconGradient = listOf(Color(0xFF0EA5E9), Color(0xFF0284C7)),
                            checked = notifRemixes,
                            onCheckedChange = {
                                SoundManager.playReaction()
                                notifRemixes = it
                            }
                        )
                    }
                }
            }

            // ── Section 3: Creator & Community Interactions ──
            item {
                AnimatedVisibility(
                    visible = pushEnabled,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    AppleSettingsGroup(
                        header = "Activity & Social Interactions",
                        footer = "Customize which viewer and community interactions trigger alerts."
                    ) {
                        NotificationSettingRow(
                            title = "Likes & Reactions",
                            subtitle = "When creators like your video or timeline exports",
                            icon = LucideFilled.Heart,
                            iconColor = Color(0xFFFF3B30),
                            iconGradient = listOf(Color(0xFFFF453A), Color(0xFFBA1A1A)),
                            checked = notifLikes,
                            onCheckedChange = {
                                SoundManager.playReaction()
                                notifLikes = it
                            }
                        )

                        AppleSettingDivider()

                        NotificationSettingRow(
                            title = "Comments & Discussions",
                            subtitle = "Replies and feedback on your published projects",
                            icon = LucideFilled.MessageCircle,
                            iconColor = Color(0xFF34C759),
                            iconGradient = listOf(Color(0xFF34D465), Color(0xFF1E8738)),
                            checked = notifComments,
                            onCheckedChange = {
                                SoundManager.playReaction()
                                notifComments = it
                            }
                        )

                        AppleSettingDivider()

                        NotificationSettingRow(
                            title = "New Followers",
                            subtitle = "When a creator follows your creative profile",
                            icon = LucideFilled.UserPlus,
                            iconColor = Color(0xFF0055FF),
                            iconGradient = listOf(Color(0xFF0381FE), Color(0xFF0055FF)),
                            checked = notifFollows,
                            onCheckedChange = {
                                SoundManager.playReaction()
                                notifFollows = it
                            }
                        )

                        AppleSettingDivider()

                        NotificationSettingRow(
                            title = "Mentions & Sequence Tags",
                            subtitle = "When another creator tags you in a sequence or caption",
                            icon = Lucide.AtSign,
                            iconColor = Color(0xFF06B6D4),
                            iconGradient = listOf(Color(0xFF06B6D4), Color(0xFF0284C7)),
                            checked = notifMentions,
                            onCheckedChange = {
                                SoundManager.playReaction()
                                notifMentions = it
                            }
                        )
                    }
                }
            }

            // ── Section 4: Studio Drops & Highlights ──
            item {
                AppleSettingsGroup(
                    header = "Studio Drops & Highlights",
                    footer = "Stay informed about official LUT presets, cinematic packs, and system updates."
                ) {
                    NotificationSettingRow(
                        title = "LUT & Preset Releases",
                        subtitle = "Alerts for new cinematic grading packs and video tools",
                        icon = LucideFilled.Palette,
                        iconColor = Color(0xFFFF9500),
                        iconGradient = listOf(Color(0xFFFF9F0A), Color(0xFFC93E00)),
                        checked = notifDrops,
                        onCheckedChange = {
                            SoundManager.playReaction()
                            notifDrops = it
                        }
                    )

                    AppleSettingDivider()

                    NotificationSettingRow(
                        title = "Weekly Creator Digest",
                        subtitle = "Email roundup of trending projects and community masterclasses",
                        icon = LucideFilled.Mail,
                        iconColor = Color(0xFF0055FF),
                        iconGradient = listOf(Color(0xFF0381FE), Color(0xFF0055FF)),
                        checked = emailEnabled,
                        onCheckedChange = {
                            SoundManager.playReaction()
                            emailEnabled = it
                        }
                    )
                }
            }

            // ── Section 5: Feedback & Signals ──
            item {
                AppleSettingsGroup(
                    header = "Alert Feedback & Signals",
                    footer = "Oscellion uses a dedicated custom sound across all app channels, distinct from your phone's default notification ringtone."
                ) {
                    val activeTone = remember(selectedToneId) {
                        SoundManager.resolveNotificationTone(selectedToneId)
                    }
                    NotificationActionRow(
                        title = "App Notification Sound",
                        subtitle = "Custom sound only for Oscellion notifications",
                        statusLabel = activeTone.name,
                        statusHighlighted = true,
                        icon = LucideFilled.Bell,
                        iconColor = Color(0xFF0381FE),
                        iconGradient = listOf(Color(0xFF0381FE), Color(0xFF0055FF)),
                        onClick = { showSoundPickerDialog = true }
                    )

                    AppleSettingDivider()

                    NotificationSettingRow(
                        title = "Notification Sounds",
                        subtitle = "Play custom Oscellion audio on incoming alerts",
                        icon = LucideFilled.Volume2,
                        iconColor = Color(0xFF34C759),
                        iconGradient = listOf(Color(0xFF34D465), Color(0xFF1E8738)),
                        checked = notifSounds,
                        onCheckedChange = {
                            SoundManager.playReaction()
                            notifSounds = it
                        }
                    )

                    AppleSettingDivider()

                    NotificationSettingRow(
                        title = "Haptic Vibration",
                        subtitle = "Tactile tap sensation on activity alerts",
                        icon = LucideFilled.Smartphone,
                        iconColor = Color(0xFF5856D6),
                        iconGradient = listOf(Color(0xFF6366F1), Color(0xFF4338CA)),
                        checked = notifHaptics,
                        onCheckedChange = {
                            SoundManager.playReaction()
                            notifHaptics = it
                        }
                    )
                }
            }

            item {
                Spacer(Modifier.height(30.dp))
            }
        }
    }

    if (showSoundPickerDialog) {
        Dialog(
            onDismissRequest = { showSoundPickerDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            ConfigureDialogEdgeToEdge(isDark = colors.isDark, isBottomSheet = true)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.56f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showSoundPickerDialog = false },
                contentAlignment = Alignment.BottomCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                        .background(if (colors.isDark) Color(0xFF17171A) else Color.White)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                        .heightIn(max = 560.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(38.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(colors.textMuted.copy(alpha = 0.35f))
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Oscellion Notification Sound",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textMain
                            )
                            Text(
                                text = "Tap a sound to preview and set it for all app alerts",
                                fontSize = 12.sp,
                                color = colors.textMuted
                            )
                        }
                        TextButton(onClick = { showSoundPickerDialog = false }) {
                            Text(
                                text = "Done",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0381FE)
                            )
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(AVAILABLE_NOTIFICATION_TONES, key = { it.id }) { tone ->
                            val isSelected = tone.id == selectedToneId
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (isSelected) Color(0xFF0381FE).copy(alpha = 0.14f)
                                        else if (colors.isDark) Color(0xFF22232A) else Color(0xFFF3F6FB)
                                    )
                                    .border(
                                        width = if (isSelected) 1.5.dp else 0.75.dp,
                                        color = if (isSelected) Color(0xFF0381FE) else colors.glassBorder,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable {
                                        selectedToneId = tone.id
                                        SoundManager.setSelectedTone(context, tone.id)
                                        SoundManager.playTonePreview(context, tone.resId)
                                        ChatNotificationBuilder.ensureChannel(context)
                                        AppUpdateManager.ensureUpdateNotificationChannel(context)
                                        ChromaApp.syncFcmDefaultChannel(context)
                                        ToastManager.showToast("Notification sound: ${tone.name}")
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) Color(0xFF0381FE)
                                                else Color(0xFF0381FE).copy(alpha = 0.14f)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Lucide.Volume2,
                                            contentDescription = null,
                                            tint = if (isSelected) Color.White else Color(0xFF0381FE),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = tone.name,
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.textMain
                                        )
                                        Text(
                                            text = tone.subtitle,
                                            fontSize = 11.5.sp,
                                            color = colors.textMuted
                                        )
                                    }
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Lucide.Check,
                                        contentDescription = "Selected",
                                        tint = Color(0xFF0381FE),
                                        modifier = Modifier.size(18.dp)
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

// ============================================================================
// SUPPORTING SETTINGS ROW COMPONENT
// ============================================================================

@Composable
private fun NotificationSettingRow(
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    iconColor: Color,
    iconGradient: List<Color>? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalOscellionColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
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
                iconColor = iconColor,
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
                    color = colors.textMain
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = colors.textMuted
                    )
                }
            }
        }

        AppleSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            activeTrackColor = Color(0xFF0055FF)
        )
    }
}

@Composable
private fun NotificationActionRow(
    title: String,
    subtitle: String,
    statusLabel: String,
    statusHighlighted: Boolean,
    icon: ImageVector,
    iconColor: Color,
    iconGradient: List<Color>? = null,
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
                iconColor = iconColor,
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
                    color = colors.textMain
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
                .background(
                    if (statusHighlighted) Color(0xFF0A84FF)
                    else Color(0xFF34C759).copy(alpha = 0.16f)
                )
                .padding(horizontal = 12.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = statusLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (statusHighlighted) Color.White else Color(0xFF34C759)
            )
        }
    }
}