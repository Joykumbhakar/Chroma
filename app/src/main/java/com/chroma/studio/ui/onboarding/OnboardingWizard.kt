package com.chroma.studio.ui.onboarding

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.chroma.studio.data.DiscoverRepository
import com.chroma.studio.ui.components.GalleryMediaTypeFilter
import com.chroma.studio.ui.components.ProfileCropTarget
import com.chroma.studio.ui.components.ProfileMediaEditorModal
import com.chroma.studio.ui.components.rememberOscellionMediaPicker
import com.chroma.studio.ui.theme.LocalOscellionColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.Period
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class WizardStep {
    IDENTITY,
    PERSONAL_DETAILS,
    INTERESTS,
    COMPLETING
}

data class GoogleUserData(
    val email: String = "",
    val googleId: String = "",
    val displayName: String = "",
    val photoUrl: String = ""
)

data class WizardOutputData(
    val email: String,
    val googleId: String,
    val displayName: String,
    val username: String,
    val avatarUrl: String,
    val avatarUri: Uri?,
    val dobMillis: Long?,
    val bio: String,
    val interests: List<String>,
    val password: String = "",
    val customEmail: String = "",
    val gender: String = "Private"
)

private val HigCreativeDisciplines = listOf(
    "Creative Studio", "Color & Light",
    "Generative Art", "Photography",
    "Motion & 3D", "Typography",
    "Minimalism", "Design Systems",
    "Code & Dev", "Audio & Music",
    "Architecture", "Illustration"
)

private val HigGenderOptions = listOf("Male", "Female", "Non-binary", "Private")

/**
 * Multi-Step Account Creation Workflow (OnboardingWizard) styled per Apple HIG Redesign:
 *
 * - Step 1 (IDENTITY): Profile preview card (gallery picker + macOS palette cycle), Studio Identity & Handle availability check, Optional/Required Studio Password + 5-check meter
 * - Step 2 (PERSONAL_DETAILS): Interactive DD / MM / YYYY Tactile Wheel Birthday Sheet, Apple Segmented Gender control, Bio (150 chars)
 * - Step 3 (INTERESTS): 2-column Adaptive Tinted Discipline Grid
 * - Step 4 (COMPLETING): Cascading 3-stage Studio Setup sequence wired to live Firebase/Firestore provisioning
 */
@Composable
fun OnboardingWizard(
    googleData: GoogleUserData = GoogleUserData(),
    initialUsername: String = "",
    initialPassword: String = "",
    isOAuthUser: Boolean = googleData.googleId.isNotBlank(),
    externalError: String? = null,
    errorResetKey: Int = 0,
    isProvisioned: Boolean = false,
    discoverRepo: DiscoverRepository,
    onBackToWelcome: () -> Unit,
    onComplete: (WizardOutputData) -> Unit,
    onEnterStudio: () -> Unit = {}
) {
    val context = LocalContext.current
    val appDark = LocalOscellionColors.current.isDark
    val scope = rememberCoroutineScope()
    val soundEngine = remember { TactileWheelSoundEngine() }

    DisposableEffect(Unit) {
        onDispose { soundEngine.release() }
    }

    var currentStep by remember { mutableStateOf(WizardStep.IDENTITY) }

    LaunchedEffect(errorResetKey) {
        if (errorResetKey > 0 && currentStep == WizardStep.COMPLETING) {
            currentStep = WizardStep.IDENTITY
        }
    }

    // Step 1: Identity State
    var displayName by remember {
        mutableStateOf(
            googleData.displayName.ifBlank {
                initialUsername.replaceFirstChar {
                    if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
                }
            }
        )
    }
    var username by remember {
        val base = when {
            initialUsername.isNotBlank() -> initialUsername
            googleData.email.isNotBlank() -> googleData.email.substringBefore("@")
            else -> googleData.displayName
        }.lowercase(Locale.ROOT).filter { it.isLetterOrDigit() || it == '_' }.take(24)
        mutableStateOf(base)
    }
    var avatarUri by remember { mutableStateOf<Uri?>(null) }
    var avatarUrl by remember { mutableStateOf(googleData.photoUrl) }
    var pendingCropUri by remember { mutableStateOf<Uri?>(null) }
    var avatarPaletteIndex by remember { mutableIntStateOf(0) }

    var password by remember { mutableStateOf(initialPassword) }
    var confirmPassword by remember { mutableStateOf(initialPassword) }
    var passwordVisible by remember { mutableStateOf(false) }

    var usernameStatus by remember {
        mutableStateOf(if (username.length >= 3) UsernameStatus.Checking else UsernameStatus.TooShort)
    }
    var usernameSuggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    var usernameCheckJob by remember { mutableStateOf<Job?>(null) }

    // Step 2: About You State
    var birthDate by remember { mutableStateOf(LocalDate.of(2007, 8, 21)) }
    var showDobPickerSheet by remember { mutableStateOf(false) }
    var wheelSoundEnabled by remember { mutableStateOf(true) }
    var selectedGender by remember { mutableStateOf("Male") }
    var creatorBio by remember { mutableStateOf("") }

    // Step 3: Interests State
    val selectedDisciplines = remember {
        mutableStateListOf(
            "Creative Studio",
            "Color & Light",
            "Motion & 3D",
            "Typography",
            "Minimalism",
            "Design Systems"
        )
    }

    // Step 4: Setup Progress State
    var setupStage by remember { mutableIntStateOf(0) }
    var setupAnimationDone by remember { mutableStateOf(false) }

    val avatarGalleryLauncher = rememberOscellionMediaPicker(
        title = "Profile Avatar",
        mediaFilter = GalleryMediaTypeFilter.PHOTOS,
        showAlbumsTab = true
    ) { uri ->
        pendingCropUri = uri
    }

    fun verifyUsername(candidate: String) {
        val clean = candidate.lowercase(Locale.ROOT)
            .filter { ch -> ch.code < 128 && (ch.isLetterOrDigit() || ch == '_') }
            .take(24)
        username = clean

        usernameCheckJob?.cancel()
        if (clean.length < 3) {
            usernameStatus = UsernameStatus.TooShort
            usernameSuggestions = emptyList()
            return
        }

        usernameStatus = UsernameStatus.Checking
        usernameCheckJob = scope.launch {
            delay(350)
            try {
                val available = discoverRepo.checkUsernameAvailable(clean)
                if (available) {
                    usernameStatus = UsernameStatus.Free
                    usernameSuggestions = emptyList()
                } else {
                    usernameStatus = UsernameStatus.Taken
                    usernameSuggestions = discoverRepo.suggestAvailableUsernames(clean).take(3)
                }
            } catch (_: Exception) {
                usernameStatus = UsernameStatus.Free
                usernameSuggestions = emptyList()
            }
        }
    }

    LaunchedEffect(Unit) {
        if (username.length >= 3) {
            verifyUsername(username)
        }
    }

    // Drive Stage 0 -> 1 -> 2, and unlock Stage 3 once BOTH visual cascade & backend provisioning finish
    LaunchedEffect(currentStep) {
        if (currentStep == WizardStep.COMPLETING) {
            setupStage = 0
            setupAnimationDone = false
            delay(420L)
            setupStage = 1
            delay(540L)
            setupStage = 2
            delay(680L)
            setupAnimationDone = true
        }
    }

    LaunchedEffect(currentStep, setupAnimationDone, isProvisioned) {
        if (currentStep == WizardStep.COMPLETING && setupAnimationDone) {
            if (!isProvisioned) {
                snapshotFlow { isProvisioned }.first { it }
            }
            setupStage = 3
            soundEngine.playConfirm(wheelSoundEnabled)
        }
    }

    BackHandler(enabled = true) {
        when (currentStep) {
            WizardStep.IDENTITY -> onBackToWelcome()
            WizardStep.PERSONAL_DETAILS -> {
                if (showDobPickerSheet) showDobPickerSheet = false
                else currentStep = WizardStep.IDENTITY
            }
            WizardStep.INTERESTS -> currentStep = WizardStep.PERSONAL_DETAILS
            WizardStep.COMPLETING -> {
                if (setupStage >= 3) onEnterStudio()
            }
        }
    }

    OscellionHigTheme(darkTheme = appDark) {
        val colors = OscellionHigTheme.colors

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.bgGrouped)
                .statusBarsPadding()
                .imePadding()
        ) {
            AnimatedContent(
                targetState = currentStep,
                transitionSpec = {
                    val forward = targetState.ordinal >= initialState.ordinal
                    if (forward) {
                        (slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { it / 5 } +
                            fadeIn(tween(240))) togetherWith
                            (slideOutHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 6 } +
                                fadeOut(tween(180)))
                    } else {
                        (slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { -it / 5 } +
                            fadeIn(tween(240))) togetherWith
                            (slideOutHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 6 } +
                                fadeOut(tween(180)))
                    }
                },
                label = "OscellionWizardStepTransition"
            ) { step ->
                when (step) {
                    WizardStep.IDENTITY -> HigIdentityStep(
                        displayName = displayName,
                        onDisplayNameChange = { displayName = it },
                        username = username,
                        onUsernameChange = { verifyUsername(it) },
                        usernameStatus = usernameStatus,
                        usernameSuggestions = usernameSuggestions,
                        avatarUri = avatarUri,
                        avatarUrl = avatarUrl,
                        avatarPaletteIndex = avatarPaletteIndex,
                        onPickAvatarPhoto = { avatarGalleryLauncher.launch("image/*") },
                        onCycleAvatarPalette = {
                            avatarPaletteIndex = (avatarPaletteIndex + 1) % MacAvatarPalettes.size
                            Toast.makeText(
                                context,
                                "Avatar palette: ${MacAvatarPalettes[avatarPaletteIndex].name}",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        password = password,
                        onPasswordChange = { password = it },
                        confirmPassword = confirmPassword,
                        onConfirmPasswordChange = { confirmPassword = it },
                        passwordVisible = passwordVisible,
                        onTogglePasswordVisible = { passwordVisible = !passwordVisible },
                        isOAuthUser = isOAuthUser,
                        externalError = externalError,
                        onBack = onBackToWelcome,
                        onContinue = { currentStep = WizardStep.PERSONAL_DETAILS }
                    )

                    WizardStep.PERSONAL_DETAILS -> HigAboutYouStep(
                        birthDate = birthDate,
                        selectedGender = selectedGender,
                        onSelectGender = { selectedGender = it },
                        bio = creatorBio,
                        onBioChange = { creatorBio = it },
                        showDobPickerSheet = showDobPickerSheet,
                        onOpenDobPicker = { showDobPickerSheet = true },
                        onDismissDobPicker = { showDobPickerSheet = false },
                        onConfirmDobPicker = { picked ->
                            birthDate = picked
                            showDobPickerSheet = false
                            soundEngine.playConfirm(wheelSoundEnabled)
                        },
                        wheelSoundEnabled = wheelSoundEnabled,
                        soundEngine = soundEngine,
                        onToggleWheelSound = {
                            wheelSoundEnabled = !wheelSoundEnabled
                            if (wheelSoundEnabled) soundEngine.playConfirm(true)
                        },
                        externalError = externalError,
                        onBack = { currentStep = WizardStep.IDENTITY },
                        onContinue = { currentStep = WizardStep.INTERESTS }
                    )

                    WizardStep.INTERESTS -> HigInterestsStep(
                        selectedDisciplines = selectedDisciplines,
                        onToggleDiscipline = { item ->
                            if (selectedDisciplines.contains(item)) selectedDisciplines.remove(item)
                            else selectedDisciplines.add(item)
                        },
                        onBack = { currentStep = WizardStep.PERSONAL_DETAILS },
                        onContinue = {
                            val dobMillis = birthDate
                                .atStartOfDay(ZoneOffset.UTC)
                                .toInstant()
                                .toEpochMilli()
                            val cleanHandle = username.trim().lowercase(Locale.ROOT)
                            currentStep = WizardStep.COMPLETING
                            onComplete(
                                WizardOutputData(
                                    email = googleData.email,
                                    googleId = googleData.googleId,
                                    displayName = displayName.trim().ifBlank { cleanHandle },
                                    username = cleanHandle,
                                    avatarUrl = avatarUrl,
                                    avatarUri = avatarUri,
                                    dobMillis = dobMillis,
                                    bio = creatorBio.trim(),
                                    interests = selectedDisciplines.toList(),
                                    password = password,
                                    customEmail = "$cleanHandle@oscellion.com",
                                    gender = selectedGender
                                )
                            )
                        }
                    )

                    WizardStep.COMPLETING -> HigStudioSetupStep(
                        handle = username.trim().lowercase(Locale.ROOT).ifBlank { "creator" },
                        topicCount = selectedDisciplines.size,
                        setupStage = setupStage,
                        onEnterStudio = onEnterStudio
                    )
                }
            }

            if (pendingCropUri != null) {
                ProfileMediaEditorModal(
                    imageUri = pendingCropUri!!,
                    target = ProfileCropTarget.AVATAR,
                    onDismiss = { pendingCropUri = null },
                    onCropSuccess = { cropped ->
                        pendingCropUri = null
                        avatarUri = cropped
                    }
                )
            }
        }
    }
}

/* ============================================================================
 * SCREEN 2 — STEP 1 OF 3 · CREATE YOUR IDENTITY
 * ============================================================================ */

@Composable
private fun HigIdentityStep(
    displayName: String,
    onDisplayNameChange: (String) -> Unit,
    username: String,
    onUsernameChange: (String) -> Unit,
    usernameStatus: UsernameStatus,
    usernameSuggestions: List<String>,
    avatarUri: Uri?,
    avatarUrl: String,
    avatarPaletteIndex: Int,
    onPickAvatarPhoto: () -> Unit,
    onCycleAvatarPalette: () -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    confirmPassword: String,
    onConfirmPasswordChange: (String) -> Unit,
    passwordVisible: Boolean,
    onTogglePasswordVisible: () -> Unit,
    isOAuthUser: Boolean,
    externalError: String?,
    onBack: () -> Unit,
    onContinue: () -> Unit
) {
    val colors = OscellionHigTheme.colors
    val typography = OscellionHigTheme.typography
    val focusManager = LocalFocusManager.current
    val haptics = LocalHapticFeedback.current
    val palette = MacAvatarPalettes[avatarPaletteIndex]

    val passwordInteraction = remember { MutableInteractionSource() }
    val isPasswordFocused by passwordInteraction.collectIsFocusedAsState()
    var showPasswordRules by remember { mutableStateOf(!isOAuthUser && password.isNotEmpty()) }

    LaunchedEffect(isPasswordFocused, password) {
        if (isPasswordFocused || password.isNotEmpty()) {
            showPasswordRules = true
        }
    }

    val previewHandle = username.ifBlank { "handle" }
    val studioEmail = "$previewHandle@oscellion.com"
    val passwordChecks = remember(password) {
        listOf(
            "At least 8 characters" to (password.length >= 8),
            "Uppercase letter (A–Z)" to password.any { it.isUpperCase() },
            "Lowercase letter (a–z)" to password.any { it.isLowerCase() },
            "Number (0–9)" to password.any { it.isDigit() },
            "Special character (!@#\$%…)" to password.any { !it.isLetterOrDigit() }
        )
    }
    val metCount = passwordChecks.count { it.second }
    val allPasswordMet = metCount == 5
    val hasTypedPassword = password.isNotEmpty() || confirmPassword.isNotEmpty()
    val passwordsMatch = password == confirmPassword
    val isPasswordValid = if (isOAuthUser && !hasTypedPassword) {
        true
    } else {
        allPasswordMet && passwordsMatch
    }
    val isIdentityValid = displayName.isNotBlank() &&
        usernameStatus == UsernameStatus.Free &&
        isPasswordValid

    val showMismatchError = confirmPassword.isNotEmpty() && !passwordsMatch
    val passwordVisual = if (passwordVisible) {
        VisualTransformation.None
    } else {
        PasswordVisualTransformation()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OscellionOnboardingTopBar(
            stepIndex = 1,
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Text(
                text = "Create your identity",
                style = typography.largeTitle,
                color = colors.labelPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Choose how your name and handle appear across Oscellion Studio.",
                style = typography.subheadline,
                color = colors.labelSecondary
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Interactive Profile Preview Card
            OscellionInsetGroup {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        val avatarModifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (avatarUri == null && avatarUrl.isBlank()) {
                                    onCycleAvatarPalette()
                                } else {
                                    onPickAvatarPhoto()
                                }
                            }

                        when {
                            avatarUri != null -> AsyncImage(
                                model = avatarUri,
                                contentDescription = "Profile photo",
                                contentScale = ContentScale.Crop,
                                modifier = avatarModifier.border(0.75.dp, colors.borderSubtle, CircleShape)
                            )
                            avatarUrl.isNotBlank() -> AsyncImage(
                                model = avatarUrl,
                                contentDescription = "Profile photo",
                                contentScale = ContentScale.Crop,
                                modifier = avatarModifier.border(0.75.dp, colors.borderSubtle, CircleShape)
                            )
                            else -> Box(modifier = avatarModifier) {
                                MacOSGeometricAvatar(
                                    palette = palette,
                                    size = 58.dp
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .shadow(2.dp, CircleShape)
                                .clip(CircleShape)
                                .background(Brush.verticalGradient(colors.surfaceBtnGradient))
                                .border(0.5.dp, colors.separator, CircleShape)
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onPickAvatarPhoto()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            CameraGlyphIcon(
                                tint = colors.accent,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName.ifBlank { "Studio Creator" },
                            style = typography.headline,
                            color = colors.labelPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "@$previewHandle",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.accent
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = studioEmail,
                            fontSize = 12.5.sp,
                            color = colors.labelSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Studio Identity Group
            OscellionSectionHeader(title = "STUDIO IDENTITY")
            OscellionInsetGroup {
                OscellionLabeledInputRow(
                    label = "Name",
                    value = displayName,
                    onValueChange = onDisplayNameChange,
                    placeholder = "Your name",
                    imeAction = ImeAction.Next,
                    onImeAction = { focusManager.moveFocus(FocusDirection.Down) }
                )
                OscellionHairlineDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Handle",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.labelPrimary,
                        modifier = Modifier.width(68.dp)
                    )
                    Text(
                        text = "@",
                        fontSize = 15.5.sp,
                        color = colors.labelSecondary
                    )
                    BasicTextField(
                        value = username,
                        onValueChange = onUsernameChange,
                        singleLine = true,
                        textStyle = typography.body.copy(color = colors.labelPrimary),
                        cursorBrush = SolidColor(colors.accent),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Ascii,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) }
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    val (pillText, pillBg, pillColor) = when (usernameStatus) {
                        UsernameStatus.Free -> Triple("Available", colors.greenTint, colors.greenText)
                        UsernameStatus.Taken -> Triple("Taken", colors.redTint, colors.red)
                        UsernameStatus.Checking -> Triple("Checking…", colors.fillTertiary, colors.labelSecondary)
                        UsernameStatus.TooShort -> Triple("Too short", colors.orangeTint, colors.orange)
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(pillBg)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = pillText,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = pillColor
                        )
                    }
                }
            }

            if (usernameSuggestions.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Try:",
                        fontSize = 12.sp,
                        color = colors.labelSecondary
                    )
                    usernameSuggestions.forEach { sug ->
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.accentTint)
                                .clickable { onUsernameChange(sug) }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "@$sug",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.accent
                            )
                        }
                    }
                }
            }

            // Studio Password Group with Progressive Disclosure & Show/Hide Toggle
            OscellionSectionHeader(
                title = "STUDIO PASSWORD",
                trailing = if (isOAuthUser) "Optional" else "Required"
            )
            OscellionInsetGroup {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LockGlyphIcon(tint = colors.labelSecondary, modifier = Modifier.size(16.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (password.isEmpty()) {
                            Text(
                                text = if (isOAuthUser) "Create password (optional)" else "Create studio password",
                                style = typography.body,
                                color = colors.labelTertiary
                            )
                        }
                        BasicTextField(
                            value = password,
                            onValueChange = onPasswordChange,
                            singleLine = true,
                            visualTransformation = passwordVisual,
                            interactionSource = passwordInteraction,
                            textStyle = typography.body.copy(color = colors.labelPrimary),
                            cursorBrush = SolidColor(colors.accent),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { focusManager.moveFocus(FocusDirection.Down) }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (hasTypedPassword) {
                        Text(
                            text = if (passwordVisible) "Hide" else "Show",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.accent,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onTogglePasswordVisible() }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                OscellionHairlineDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LockGlyphIcon(tint = colors.labelSecondary, modifier = Modifier.size(16.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (confirmPassword.isEmpty()) {
                            Text(
                                text = "Confirm password",
                                style = typography.body,
                                color = colors.labelTertiary
                            )
                        }
                        BasicTextField(
                            value = confirmPassword,
                            onValueChange = onConfirmPasswordChange,
                            singleLine = true,
                            visualTransformation = passwordVisual,
                            textStyle = typography.body.copy(color = colors.labelPrimary),
                            cursorBrush = SolidColor(colors.accent),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { focusManager.clearFocus() }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (confirmPassword.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(if (passwordsMatch) colors.green else colors.red),
                            contentAlignment = Alignment.Center
                        ) {
                            if (passwordsMatch) {
                                CheckGlyphIcon(
                                    tint = Color.White,
                                    strokeWidth = 2.4.dp,
                                    modifier = Modifier.size(10.dp)
                                )
                            } else {
                                Text(
                                    text = "!",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // Progressive Disclosure Password Strength Card
            AnimatedVisibility(
                visible = showPasswordRules,
                enter = expandVertically(tween(260)) + fadeIn(tween(220)),
                exit = shrinkVertically(tween(220)) + fadeOut(tween(180))
            ) {
                Column {
                    Spacer(modifier = Modifier.height(10.dp))
                    OscellionInsetGroup {
                        Column(modifier = Modifier.padding(horizontal = 15.dp, vertical = 13.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "PASSWORD STRENGTH",
                                    style = typography.caption1,
                                    color = colors.labelSecondary
                                )
                                Text(
                                    text = "$metCount of 5",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (metCount == 5) colors.greenText else colors.labelSecondary
                                )
                            }
                            Spacer(modifier = Modifier.height(9.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                repeat(5) { idx ->
                                    val barColor by animateColorAsState(
                                        targetValue = if (idx < metCount) colors.green else colors.fillSecondary,
                                        animationSpec = tween(220),
                                        label = "PwBarColor"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(3.5.dp)
                                            .clip(CircleShape)
                                            .background(barColor)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            passwordChecks.forEach { (label, met) ->
                                Row(
                                    modifier = Modifier.padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val dotBg by animateColorAsState(
                                        targetValue = if (met) colors.green else Color.Transparent,
                                        animationSpec = tween(200),
                                        label = "RuleDotBg"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(15.dp)
                                            .clip(CircleShape)
                                            .background(dotBg)
                                            .border(
                                                width = 1.5.dp,
                                                color = if (met) colors.green else colors.labelTertiary,
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (met) {
                                            CheckGlyphIcon(
                                                tint = Color.White,
                                                strokeWidth = 2.6.dp,
                                                modifier = Modifier.size(9.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = label,
                                        style = typography.footnote,
                                        color = if (met) colors.labelPrimary else colors.labelSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Text(
                text = if (isOAuthUser) {
                    "Signed in with Google. Leave blank to keep instant sign-in, or add a password for handle login."
                } else {
                    "Set a strong password to sign in with @$previewHandle or $studioEmail."
                },
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                color = colors.labelSecondary,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        val bannerMessage = when {
            !externalError.isNullOrBlank() -> externalError
            showMismatchError -> "Passwords do not match. Make sure both fields are identical."
            else -> null
        }

        OscellionBottomDock {
            AnimatedVisibility(
                visible = bannerMessage != null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                if (bannerMessage != null) {
                    OscellionErrorBanner(message = bannerMessage)
                }
            }
            OscellionPillPrimaryButton(
                text = "Continue",
                enabled = isIdentityValid,
                onClick = {
                    focusManager.clearFocus()
                    onContinue()
                }
            )
        }
    }
}

/* ============================================================================
 * SCREEN 3 — STEP 2 OF 3 · ABOUT YOU (+ DD/MM/YYYY WHEEL BIRTHDAY SHEET)
 * ============================================================================ */

@Composable
private fun HigAboutYouStep(
    birthDate: LocalDate,
    selectedGender: String,
    onSelectGender: (String) -> Unit,
    bio: String,
    onBioChange: (String) -> Unit,
    showDobPickerSheet: Boolean,
    onOpenDobPicker: () -> Unit,
    onDismissDobPicker: () -> Unit,
    onConfirmDobPicker: (LocalDate) -> Unit,
    wheelSoundEnabled: Boolean,
    soundEngine: TactileWheelSoundEngine,
    onToggleWheelSound: () -> Unit,
    externalError: String?,
    onBack: () -> Unit,
    onContinue: () -> Unit
) {
    val colors = OscellionHigTheme.colors
    val typography = OscellionHigTheme.typography
    val formattedBirthday = remember(birthDate) {
        birthDate.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH))
    }
    val ageYears = remember(birthDate) {
        try {
            Period.between(birthDate, LocalDate.now()).years.coerceAtLeast(0)
        } catch (_: Exception) {
            19
        }
    }
    val isAgeEligible = ageYears >= 13

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            OscellionOnboardingTopBar(
                stepIndex = 2,
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "About you",
                    style = typography.largeTitle,
                    color = colors.labelPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Verify your age and add a short introduction for your studio profile.",
                    style = typography.subheadline,
                    color = colors.labelSecondary
                )

                // Date of Birth Section
                OscellionSectionHeader(
                    title = "DATE OF BIRTH",
                    trailing = if (isAgeEligible) "$ageYears yrs · Verified 13+" else "$ageYears yrs · Under 13",
                    trailingColor = if (isAgeEligible) colors.greenText else colors.red
                )
                OscellionInsetGroup {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenDobPicker)
                            .padding(horizontal = 16.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Birthday",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.labelPrimary
                        )
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Brush.verticalGradient(colors.tonalBtnGradient))
                                .border(0.5.dp, colors.tonalBtnSpecular, CircleShape)
                                .clickable(onClick = onOpenDobPicker)
                                .padding(horizontal = 13.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            CalendarGlyphIcon(
                                tint = colors.labelPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = formattedBirthday,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.labelPrimary
                            )
                        }
                    }
                }

                // Gender Segmented Control
                OscellionSectionHeader(title = "GENDER")
                OscellionSegmentedControl(
                    options = HigGenderOptions,
                    selectedOption = selectedGender,
                    onSelect = onSelectGender
                )

                // Creator Bio Section
                OscellionSectionHeader(
                    title = "BIO",
                    trailing = "${bio.length} / 150"
                )
                OscellionInsetGroup {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 104.dp)
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        if (bio.isEmpty()) {
                            Text(
                                text = "Colorist, shader designer, 3D motion artist…",
                                fontSize = 15.sp,
                                lineHeight = 22.sp,
                                color = colors.labelTertiary
                            )
                        }
                        BasicTextField(
                            value = bio,
                            onValueChange = { if (it.length <= 150) onBioChange(it) },
                            textStyle = TextStyle(
                                fontSize = 15.sp,
                                lineHeight = 22.sp,
                                color = colors.labelPrimary
                            ),
                            cursorBrush = SolidColor(colors.accent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            OscellionBottomDock {
                val errorMessage = when {
                    !isAgeEligible -> "You must be at least 13 years old to create an Oscellion Studio account."
                    !externalError.isNullOrBlank() -> externalError
                    else -> null
                }

                AnimatedVisibility(
                    visible = errorMessage != null,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    if (errorMessage != null) {
                        OscellionErrorBanner(message = errorMessage)
                    }
                }

                OscellionPillPrimaryButton(
                    text = "Continue",
                    enabled = isAgeEligible,
                    onClick = onContinue
                )
            }
        }

        // Interactive DD / MM / YYYY Tactile Wheel Date Picker Sheet
        DobWheelPickerSheetOverlay(
            visible = showDobPickerSheet,
            initialDate = birthDate,
            soundEnabled = wheelSoundEnabled,
            soundEngine = soundEngine,
            onToggleSound = onToggleWheelSound,
            onDismiss = onDismissDobPicker,
            onConfirm = onConfirmDobPicker
        )
    }
}

/* ============================================================================
 * SCREEN 4 — STEP 3 OF 3 · CHOOSE YOUR INTERESTS
 * ============================================================================ */

@Composable
private fun HigInterestsStep(
    selectedDisciplines: List<String>,
    onToggleDiscipline: (String) -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit
) {
    val colors = OscellionHigTheme.colors
    val typography = OscellionHigTheme.typography
    val count = selectedDisciplines.size
    val ready = count >= 2

    Column(modifier = Modifier.fillMaxSize()) {
        OscellionOnboardingTopBar(
            stepIndex = 3,
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Text(
                text = "Choose your interests",
                style = typography.largeTitle,
                color = colors.labelPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Select at least two disciplines to tailor your discovery feed.",
                style = typography.subheadline,
                color = colors.labelSecondary
            )

            OscellionSectionHeader(
                title = "DISCIPLINES",
                trailing = if (ready) "$count selected · Ready" else "$count selected · Pick ${2 - count} more",
                trailingColor = if (ready) colors.greenText else colors.orange,
                horizontalPadding = 2.dp
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HigCreativeDisciplines.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { discipline ->
                            val selected = selectedDisciplines.contains(discipline)
                            DisciplineSelectionTile(
                                label = discipline,
                                selected = selected,
                                onClick = { onToggleDiscipline(discipline) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }

        OscellionBottomDock {
            OscellionPillPrimaryButton(
                text = "Continue",
                enabled = ready,
                onClick = onContinue
            )
        }
    }
}

@Composable
private fun DisciplineSelectionTile(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = OscellionHigTheme.colors
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.972f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "DisciplineTileScale"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.accentBorder else colors.borderSubtle,
        animationSpec = tween(180),
        label = "DisciplineBorderColor"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.labelPrimary,
        animationSpec = tween(180),
        label = "DisciplineTextColor"
    )
    val checkScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.9f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMedium),
        label = "DisciplineCheckScale"
    )
    val shape = RoundedCornerShape(13.dp)

    Row(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .background(
                if (selected) Brush.verticalGradient(colors.tintChipGradient)
                else SolidColor(colors.bgSurface)
            )
            .border(
                width = 1.dp,
                color = borderColor,
                shape = shape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .padding(horizontal = 12.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Box(
            modifier = Modifier
                .size(19.dp)
                .scale(checkScale)
                .clip(CircleShape)
                .background(
                    if (selected) Brush.verticalGradient(colors.primaryBtnGradient)
                    else SolidColor(Color.Transparent)
                )
                .border(
                    width = if (selected) 0.dp else 1.5.dp,
                    color = if (selected) Color.Transparent else colors.labelTertiary,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                CheckGlyphIcon(
                    tint = Color.White,
                    strokeWidth = 2.6.dp,
                    modifier = Modifier.size(11.dp)
                )
            }
        }
        Text(
            text = label,
            fontSize = 13.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/* ============================================================================
 * SCREEN 5 — SETTING UP YOUR STUDIO (CASCADING 3-STAGE SEQUENCE)
 * ============================================================================ */

@Composable
private fun HigStudioSetupStep(
    handle: String,
    topicCount: Int,
    setupStage: Int,
    onEnterStudio: () -> Unit
) {
    val colors = OscellionHigTheme.colors
    val setupCompleted = setupStage >= 3

    val emblemScale by animateFloatAsState(
        targetValue = if (setupCompleted) 1.04f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow),
        label = "EmblemReadyScale"
    )

    Column(modifier = Modifier.fillMaxSize()) {
        OscellionOnboardingTopBar(
            stepIndex = 3,
            customTrailingLabel = if (setupCompleted) "Ready" else "Setup",
            onBack = null
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(modifier = Modifier.scale(emblemScale)) {
                OscellionAppEmblem(size = 64.dp)
            }
            Spacer(modifier = Modifier.height(18.dp))

            AnimatedContent(
                targetState = setupCompleted,
                transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(180)) },
                label = "SetupHeadingTransition"
            ) { ready ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (ready) "Your studio is ready" else "Setting up your studio",
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.7).sp,
                        color = colors.labelPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (ready) {
                            "Welcome to Oscellion, @$handle."
                        } else {
                            "This will only take a moment."
                        },
                        fontSize = 15.sp,
                        color = colors.labelSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            OscellionInsetGroup(modifier = Modifier.fillMaxWidth()) {
                SetupProgressRow(
                    title = if (setupStage >= 1) "Handle reserved" else "Reserving your handle",
                    trailing = "@$handle",
                    trailingColor = colors.labelSecondary,
                    rowState = if (setupStage >= 1) SetupRowState.COMPLETED else SetupRowState.ACTIVE
                )
                OscellionHairlineDivider()
                SetupProgressRow(
                    title = if (setupStage >= 2) "Studio address ready" else "Configuring studio address",
                    trailing = if (setupStage >= 2) "Active" else "Pending",
                    trailingColor = if (setupStage >= 2) colors.greenText else colors.labelTertiary,
                    rowState = when {
                        setupStage >= 2 -> SetupRowState.COMPLETED
                        setupStage == 1 -> SetupRowState.ACTIVE
                        else -> SetupRowState.PENDING
                    }
                )
                OscellionHairlineDivider()
                SetupProgressRow(
                    title = if (setupStage >= 3) "Feed personalized" else "Personalizing your feed",
                    trailing = "$topicCount topics",
                    trailingColor = if (setupStage >= 3) colors.labelSecondary else colors.labelTertiary,
                    rowState = when {
                        setupStage >= 3 -> SetupRowState.COMPLETED
                        setupStage == 2 -> SetupRowState.ACTIVE
                        else -> SetupRowState.PENDING
                    }
                )
            }
        }

        OscellionBottomDock {
            OscellionPillPrimaryButton(
                text = if (setupCompleted) "Enter Oscellion Studio" else "Preparing Studio…",
                enabled = setupCompleted,
                isLoading = !setupCompleted,
                onClick = onEnterStudio
            )
        }
    }
}

private enum class SetupRowState { PENDING, ACTIVE, COMPLETED }

@Composable
private fun SetupProgressRow(
    title: String,
    trailing: String,
    trailingColor: Color,
    rowState: SetupRowState
) {
    val colors = OscellionHigTheme.colors
    val checkPopScale by animateFloatAsState(
        targetValue = if (rowState == SetupRowState.COMPLETED) 1f else 0.72f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "SetupCheckPop"
    )
    val rowAlpha by animateFloatAsState(
        targetValue = if (rowState == SetupRowState.PENDING) 0.52f else 1f,
        animationSpec = tween(220),
        label = "SetupRowAlpha"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .alpha(rowAlpha)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            when (rowState) {
                SetupRowState.COMPLETED -> {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .scale(checkPopScale)
                            .clip(CircleShape)
                            .background(Brush.verticalGradient(colors.successIconGradient)),
                        contentAlignment = Alignment.Center
                    ) {
                        CheckGlyphIcon(
                            tint = Color.White,
                            strokeWidth = 2.6.dp,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }

                SetupRowState.ACTIVE -> {
                    AppleActivityIndicator(
                        color = colors.labelSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                SetupRowState.PENDING -> {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, colors.fillPrimary, CircleShape)
                    )
                }
            }
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = colors.labelPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = trailing,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = trailingColor
        )
    }
}
