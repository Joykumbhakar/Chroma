package com.chroma.studio.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import com.chroma.studio.ui.components.ConfigureDialogEdgeToEdge
import com.chroma.studio.ui.components.HigPressable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.chroma.studio.data.ProBadgeCatalog
import com.chroma.studio.data.ProBadgePriceTier
import com.chroma.studio.data.ProBadgeTier
import com.chroma.studio.data.ProBenefitsList
import com.chroma.studio.data.ProRepository
import com.chroma.studio.data.ProVerificationRequest
import com.chroma.studio.data.SavedAccountManager
import com.chroma.studio.data.resolveProBadgePricing
import com.chroma.studio.model.UserProfile
import com.chroma.studio.ui.components.IosAvatarView
import com.chroma.studio.ui.components.ToastManager
import com.chroma.studio.ui.components.VerifiedBadge
import com.chroma.studio.ui.components.resolveVerifiedBadgeStyle
import com.chroma.studio.ui.theme.InterFontFamily
import com.composables.icons.lucide.*
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.exp
import kotlin.math.pow

// ============================================================================
// 1. PIXEL-PERFECT DESIGN TOKENS & OSCELLION PRO FLOW MODELS
// ============================================================================

private object PricingPalette {
    val ScreenBase = Color(0xFF040308)
    val PillDark = Color(0xFF06050B)
    val OuterBezelBg = Color(0xF006050A)
    val OuterBezelBorder = Color(0x21FFFFFF)
    val BulletTrayBg = Color(0xFF111016)
    val PriceCardBg = Color(0xFF050508)
    val InputBg = Color(0xAD0C0A15)
    val InputBorder = Color(0x2EFFFFFF)

    val SheetBgTop = Color(0xFF131020)
    val SheetBgBottom = Color(0xFF09080F)
    val SheetCardBg = Color(0xFF161325)

    val VioletBright = Color(0xFF815DFF)
    val VioletCore = Color(0xFF5C31F4)
    val VioletAccentText = Color(0xFF9F89FF)
    val StepActive = Color(0xFF5F37F7)
    val StepInactive = Color(0xFF181326)

    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFB7B3C7)
    val TextMuted = Color(0xFF9692A8)
    val TextCardLabel = Color(0xFFA6A2B5)
    val TextSubtle = Color(0xFFBAB6CB)
}

private enum class ProFlowScreen {
    BADGE_PLANS,
    REQUEST_FORM,
    PAYMENT,
    STATUS_TRACKING,
    NEW_REQUEST
}

private enum class ProPlanTier(
    val index: Int,
    val badgeTier: ProBadgeTier,
    val title: String,
    val defaultTone: String,
    val period: String,
    val deliveryNote: String,
    val features: List<String>
) {
    STANDARD(
        index = 0,
        badgeTier = ProBadgeTier.STANDARD,
        title = "Standard",
        defaultTone = "blue",
        period = "/badge",
        deliveryNote = "Activates in 7 days",
        features = listOf(
            "Essential verified seal across Profile, Feed, Flash & Chat",
            "10 crisp studio tones from Standard Blue to Charcoal Stealth",
            "Oscellion Pro Pass status & verified creator signal",
            "Full badge activation within 7 days of payment confirmation"
        )
    ),
    SIGNATURE(
        index = 1,
        badgeTier = ProBadgeTier.SIGNATURE,
        title = "Signature",
        defaultTone = "deepPurple",
        period = "/badge",
        deliveryNote = "Activates in 7 days",
        features = listOf(
            "Distinctive creator & studio specialty badge palette",
            "Emerald, Amethyst, Deep Purple VIP, Sapphire & Bronze tones",
            "Priority discovery & elevated Pro identity highlight",
            "Full badge activation within 7 days of payment confirmation"
        )
    ),
    LUXURY(
        index = 2,
        badgeTier = ProBadgeTier.LUXURY,
        title = "Luxury",
        defaultTone = "gold",
        period = "/badge",
        deliveryNote = "Activates in 7 days",
        features = listOf(
            "Radiant 24K shimmer & metallic executive crest finishes",
            "Gold Premium, Rose Gold, Chroma Prism, Silver & Ruby",
            "Highest prestige verified glow across all Oscellion surfaces",
            "Full badge activation within 7 days of payment confirmation"
        )
    );

    companion object {
        fun fromBadgeTier(tier: ProBadgeTier): ProPlanTier = when (tier) {
            ProBadgeTier.STANDARD -> STANDARD
            ProBadgeTier.SIGNATURE -> SIGNATURE
            ProBadgeTier.LUXURY -> LUXURY
        }
    }
}

private enum class ProProfileCategory(val label: String) {
    CREATOR("Creator"),
    BRAND("Brand"),
    PUBLIC("Public")
}

private enum class ProPaymentMethod(val label: String, val hint: String) {
    UPI("UPI / QR", "Preferred UPI or Transaction Note (Optional)"),
    CARD("Card", "Billing Name or Invoice Note (Optional)"),
    WALLET("Wallet", "Wallet App or Note for Admin (Optional)")
}

private enum class ProManageMode(val label: String) {
    UPGRADE("Upgrade"),
    SWITCH_SEAL("Switch Seal"),
    REFUND("Refund")
}

// ============================================================================
// 2. MAIN OSCELLION PRO VERIFICATION BADGE FLOW SCREEN
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpgradeToProScreen(
    onBack: () -> Unit,
    onNavigateToProfile: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val fontFamily = InterFontFamily

    val currentUser = remember { FirebaseAuth.getInstance().currentUser }
    val activeUid = currentUser?.uid
        ?: SavedAccountManager.getActiveAccount(context)?.uid.orEmpty()

    val profile by remember(activeUid) {
        ProRepository.observeUserProfile(activeUid)
    }.collectAsState(initial = null)

    val requests by remember(activeUid) {
        ProRepository.observeUserProRequests(activeUid)
    }.collectAsState(initial = emptyList())

    val latestRequest = requests.firstOrNull()

    // Unified 5-screen navigation state
    var currentScreen by remember { mutableStateOf(ProFlowScreen.BADGE_PLANS) }
    var hasAutoRoutedToTracker by remember { mutableStateOf(false) }

    // Automatically surface Status Tracking on first load if user already has an active request
    LaunchedEffect(latestRequest?.id) {
        if (!hasAutoRoutedToTracker && latestRequest != null) {
            hasAutoRoutedToTracker = true
            currentScreen = ProFlowScreen.STATUS_TRACKING
        }
    }

    // Badge & Pricing State
    var selectedTone by remember { mutableStateOf("gold") }
    var selectedPlan by remember { mutableStateOf(ProPlanTier.LUXURY) }
    val selectedPricing = remember(selectedTone) { resolveProBadgePricing(selectedTone) }
    var useInrDisplay by remember { mutableStateOf(false) }
    var showBadgeCatalogSheet by remember { mutableStateOf(false) }

    // Request Form State (pre-filled from live UserProfile)
    var profileCategory by remember { mutableStateOf(ProProfileCategory.CREATOR) }
    var fullName by remember(profile?.displayName) { mutableStateOf(profile?.displayName.orEmpty()) }
    var contactEmail by remember(profile?.email, profile?.customEmail, currentUser?.email) {
        mutableStateOf(
            listOf(profile?.customEmail, profile?.email, currentUser?.email)
                .firstOrNull { !it.isNullOrBlank() }
                .orEmpty()
        )
    }
    var portfolioUrl by remember(profile?.socialLinks) {
        mutableStateOf(profile?.socialLinks?.values?.firstOrNull { it.isNotBlank() }.orEmpty())
    }

    // Payment State
    var paymentMethod by remember { mutableStateOf(ProPaymentMethod.UPI) }
    var paymentNote by remember { mutableStateOf("") }

    // New Request (Upgrade / Switch Seal / Cancel & Refund) State
    var manageMode by remember { mutableStateOf(ProManageMode.UPGRADE) }
    var pickedSwitchTone by remember(selectedTone) { mutableStateOf(selectedTone) }
    var refundReasonIdx by remember { mutableIntStateOf(0) }
    var localRefundSubmitted by remember(latestRequest?.id) { mutableStateOf(false) }

    // Async Submission & Toast State
    var isSubmitting by remember { mutableStateOf(false) }
    var glassToastMessage by remember { mutableStateOf<String?>(null) }

    // Live 30s ticker for 7-day SLA countdown
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMs = System.currentTimeMillis()
        }
    }

    LaunchedEffect(glassToastMessage) {
        if (glassToastMessage != null) {
            delay(2800)
            glassToastMessage = null
        }
    }

    val selectPlanTier: (ProPlanTier) -> Unit = { tier ->
        selectedPlan = tier
        if (selectedPricing.tier != tier.badgeTier) {
            selectedTone = tier.defaultTone
        }
    }

    val selectBadge: (ProBadgePriceTier) -> Unit = { badge ->
        selectedTone = badge.key
        selectedPlan = ProPlanTier.fromBadgeTier(badge.tier)
        pickedSwitchTone = badge.key
    }

    val activeProfileTone = profile?.verifiedTone
    val isCurrentVerifiedBadge = profile?.verified == true &&
        activeProfileTone.equals(selectedPricing.key, ignoreCase = true)

    val copyToClipboard: (String, String) -> Unit = { label, text ->
        try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
            glassToastMessage = "$label copied"
            ToastManager.showToast("$label copied")
        } catch (_: Exception) {
            glassToastMessage = "Unable to copy $label"
        }
    }

    val openPaymentUrl: (String) -> Unit = { url ->
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            glassToastMessage = "Could not open app; copy link instead"
        }
    }

    val submitApplication: (ProBadgePriceTier, String, String) -> Unit = { badgeTier, catLabel, noteText ->
        val cleanName = fullName.trim().ifBlank { profile?.displayName?.trim().orEmpty() }
        val cleanEmail = contactEmail.trim()
        when {
            activeUid.isBlank() -> {
                glassToastMessage = "Please sign in first."
            }
            cleanName.length < 2 -> {
                glassToastMessage = "Enter your full name or brand name."
            }
            !cleanEmail.contains("@") || !cleanEmail.contains(".") -> {
                glassToastMessage = "Enter a valid email to receive Payment QR."
            }
            else -> {
                isSubmitting = true
                scope.launch {
                    val res = ProRepository.submitProRequest(
                        uid = activeUid,
                        profile = profile,
                        badgeTier = badgeTier,
                        fullName = cleanName,
                        contactEmail = cleanEmail,
                        category = catLabel,
                        portfolioUrl = portfolioUrl.trim(),
                        reason = noteText.trim()
                    )
                    isSubmitting = false
                    res.onSuccess {
                        currentScreen = ProFlowScreen.STATUS_TRACKING
                        glassToastMessage = "Request submitted! Track progress live."
                        ToastManager.showToast("Pro application submitted! Track progress live.")
                    }.onFailure { err ->
                        glassToastMessage = err.message ?: "Could not submit request. Try again."
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PricingPalette.ScreenBase)
    ) {
        // Layer 0: Exact 4-layer top-right pure-white-to-violet ambient lighting
        AmbientCornerLighting(modifier = Modifier.fillMaxSize())

        // Layer 1: Unified 5-Screen Content
        AnimatedContent(
            targetState = currentScreen,
            transitionSpec = {
                (fadeIn(tween(220)) + slideInHorizontally { it / 10 }) togetherWith
                    (fadeOut(tween(150)) + slideOutHorizontally { -it / 12 })
            },
            label = "OscellionProFlowScreen",
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) { screen ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) {
                Spacer(modifier = Modifier.height(6.dp))

                when (screen) {
                    ProFlowScreen.BADGE_PLANS -> BadgePlansScreenContent(
                        selectedPlan = selectedPlan,
                        selectedBadge = selectedPricing,
                        useInrDisplay = useInrDisplay,
                        isCurrentVerifiedBadge = isCurrentVerifiedBadge,
                        hasExistingRequest = latestRequest != null,
                        fontFamily = fontFamily,
                        onBack = onBack,
                        onSelectPlan = selectPlanTier,
                        onToggleCurrency = { useInrDisplay = !useInrDisplay },
                        onOpenCatalog = { showBadgeCatalogSheet = true },
                        onApplyClick = { currentScreen = ProFlowScreen.REQUEST_FORM },
                        onTrackStatusClick = { currentScreen = ProFlowScreen.STATUS_TRACKING }
                    )

                    ProFlowScreen.REQUEST_FORM -> RequestFormScreenContent(
                        profile = profile,
                        selectedBadge = selectedPricing,
                        useInrDisplay = useInrDisplay,
                        category = profileCategory,
                        fullName = fullName,
                        contactEmail = contactEmail,
                        portfolioUrl = portfolioUrl,
                        fontFamily = fontFamily,
                        onBack = { currentScreen = ProFlowScreen.BADGE_PLANS },
                        onCategoryChange = { profileCategory = it },
                        onFullNameChange = { fullName = it },
                        onContactEmailChange = { contactEmail = it },
                        onPortfolioUrlChange = { portfolioUrl = it },
                        onOpenCatalog = { showBadgeCatalogSheet = true },
                        onContinue = {
                            val cleanName = fullName.trim()
                            val cleanEmail = contactEmail.trim()
                            when {
                                cleanName.length < 2 -> glassToastMessage = "Enter your full name or brand name"
                                !cleanEmail.contains("@") || !cleanEmail.contains(".") ->
                                    glassToastMessage = "Enter a valid email for your Payment QR"
                                else -> currentScreen = ProFlowScreen.PAYMENT
                            }
                        }
                    )

                    ProFlowScreen.PAYMENT -> PaymentPageScreenContent(
                        selectedBadge = selectedPricing,
                        useInrDisplay = useInrDisplay,
                        fullName = fullName.ifBlank { profile?.displayName ?: "Your Profile" },
                        contactEmail = contactEmail,
                        category = profileCategory,
                        paymentMethod = paymentMethod,
                        paymentNote = paymentNote,
                        isSubmitting = isSubmitting,
                        fontFamily = fontFamily,
                        onBack = { currentScreen = ProFlowScreen.REQUEST_FORM },
                        onSelectMethod = { paymentMethod = it },
                        onToggleCurrency = { useInrDisplay = it },
                        onNoteChange = { paymentNote = it },
                        onConfirmAndSubmit = {
                            val composedNote = buildString {
                                append("Preferred method: ${paymentMethod.label}")
                                if (paymentNote.isNotBlank()) {
                                    append(" · ")
                                    append(paymentNote.trim())
                                }
                            }
                            localRefundSubmitted = false
                            submitApplication(selectedPricing, profileCategory.label, composedNote)
                        }
                    )

                    ProFlowScreen.STATUS_TRACKING -> StatusTrackingScreenContent(
                        request = latestRequest,
                        allRequests = requests,
                        profile = profile,
                        fallbackBadge = selectedPricing,
                        useInrDisplay = useInrDisplay,
                        nowMs = nowMs,
                        localRefundSubmitted = localRefundSubmitted,
                        fontFamily = fontFamily,
                        onBackToBadges = { currentScreen = ProFlowScreen.BADGE_PLANS },
                        onCopy = copyToClipboard,
                        onOpenPaymentUrl = openPaymentUrl,
                        onSubmitPaymentProof = { requestId, txRef ->
                            scope.launch {
                                val res = ProRepository.submitPaymentProof(requestId, txRef)
                                res.onSuccess {
                                    glassToastMessage = "Payment proof sent! Activates within 7 days."
                                    ToastManager.showToast("Payment proof sent! Activates within 7 days.")
                                }.onFailure { err ->
                                    glassToastMessage = err.message ?: "Failed to submit payment proof"
                                }
                            }
                        },
                        onOpenNewRequest = {
                            if (latestRequest != null) {
                                selectBadge(resolveProBadgePricing(latestRequest.badgeTone))
                            }
                            currentScreen = ProFlowScreen.NEW_REQUEST
                        },
                        onStartFirstRequest = { currentScreen = ProFlowScreen.REQUEST_FORM },
                        onNavigateToProfile = onNavigateToProfile
                    )

                    ProFlowScreen.NEW_REQUEST -> NewRequestScreenContent(
                        profile = profile,
                        latestRequest = latestRequest,
                        currentBadge = if (latestRequest != null) {
                            resolveProBadgePricing(latestRequest.badgeTone)
                        } else {
                            selectedPricing
                        },
                        pickedSwitchTone = pickedSwitchTone,
                        useInrDisplay = useInrDisplay,
                        manageMode = manageMode,
                        refundReasonIdx = refundReasonIdx,
                        isSubmitting = isSubmitting,
                        fontFamily = fontFamily,
                        onBackToTracking = { currentScreen = ProFlowScreen.STATUS_TRACKING },
                        onModeChange = { manageMode = it },
                        onPickSwitchTone = { pickedSwitchTone = it },
                        onOpenFullCatalog = { showBadgeCatalogSheet = true },
                        onRefundReasonChange = { refundReasonIdx = it },
                        onConfirmUpgrade = { targetBadge ->
                            selectBadge(targetBadge)
                            localRefundSubmitted = false
                            submitApplication(
                                targetBadge,
                                latestRequest?.category ?: profileCategory.label,
                                "UPGRADE REQUEST: Upgrade badge from ${latestRequest?.badgeLabel ?: selectedPricing.label} to ${targetBadge.label}"
                            )
                        },
                        onConfirmSwitchSeal = { targetBadge ->
                            selectBadge(targetBadge)
                            localRefundSubmitted = false
                            submitApplication(
                                targetBadge,
                                latestRequest?.category ?: profileCategory.label,
                                "SEAL SWITCH REQUEST: Switch profile badge tone to ${targetBadge.label}"
                            )
                        },
                        onConfirmRefund = { reasonLabel ->
                            val activeBadge = if (latestRequest != null) {
                                resolveProBadgePricing(latestRequest.badgeTone)
                            } else {
                                selectedPricing
                            }
                            localRefundSubmitted = true
                            submitApplication(
                                activeBadge,
                                "Cancel / Refund",
                                "CANCEL & REFUND REQUEST (Ref: ${latestRequest?.id ?: "new"}) · Reason: $reasonLabel"
                            )
                        },
                        onBuyNewBadge = { currentScreen = ProFlowScreen.BADGE_PLANS }
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))
            }
        }

        // Layer 2: Floating Glass Toast Notification
        AnimatedVisibility(
            visible = glassToastMessage != null,
            enter = fadeIn(tween(180)) + slideInVertically { it / 2 },
            exit = fadeOut(tween(180)) + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            GlassToast(
                message = glassToastMessage.orEmpty(),
                fontFamily = fontFamily,
                onDismiss = { glassToastMessage = null }
            )
        }
    }

    // Compact Frosted Catalog Sheet for picking any of the 21 official Oscellion badge colors
    if (showBadgeCatalogSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showBadgeCatalogSheet = false },
            sheetState = sheetState,
            containerColor = PricingPalette.SheetBgTop,
            contentColor = Color.White,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            windowInsets = WindowInsets(0.dp),
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(top = 12.dp, bottom = 6.dp)
                        .width(42.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.25f))
                )
            }
        ) {
            ConfigureDialogEdgeToEdge(isDark = true, isBottomSheet = true)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(PricingPalette.SheetBgTop, PricingPalette.SheetBgBottom)
                        )
                    )
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
            ) {
                BadgesCatalogSheetContent(
                    profile = profile,
                    displayName = fullName,
                    selectedBadge = selectedPricing,
                    useInrDisplay = useInrDisplay,
                    fontFamily = fontFamily,
                    onSelectBadge = { badge ->
                        selectBadge(badge)
                        glassToastMessage = "Selected ${badge.label} (${formatBadgePrice(badge, useInrDisplay)})"
                    },
                    onConfirmSelection = { showBadgeCatalogSheet = false }
                )
            }
        }
    }
}

// ============================================================================
// 3. SCREEN 1: VERIFICATION BADGE PLANS (STANDARD | SIGNATURE | LUXURY)
// ============================================================================

@Composable
private fun BadgePlansScreenContent(
    selectedPlan: ProPlanTier,
    selectedBadge: ProBadgePriceTier,
    useInrDisplay: Boolean,
    isCurrentVerifiedBadge: Boolean,
    hasExistingRequest: Boolean,
    fontFamily: FontFamily,
    onBack: () -> Unit,
    onSelectPlan: (ProPlanTier) -> Unit,
    onToggleCurrency: () -> Unit,
    onOpenCatalog: () -> Unit,
    onApplyClick: () -> Unit,
    onTrackStatusClick: () -> Unit
) {
    var cumulativeDrag by remember { mutableStateOf(0f) }

    // Top Meta Row: Exact single sleek pill left + 3-dash step indicator right
    ScreenMetaRow(
        pillText = "Oscellion Pro",
        showBackArrow = true,
        activeStep = selectedPlan.index,
        fontFamily = fontFamily,
        onPillClick = onBack
    )

    Spacer(modifier = Modifier.height(18.dp))

    ScreenHeadline(
        text = "Verify Your Profile\nWith Official Badges",
        fontFamily = fontFamily
    )

    Spacer(modifier = Modifier.height(20.dp))

    // Top 3 Curved Superellipse (Squircle) Glass Cards with Live Verified Badges
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        ProPlanTier.entries.forEachIndexed { idx, tier ->
            val isSelected = tier == selectedPlan
            val cardTone = if (isSelected) selectedBadge.key else tier.defaultTone
            SquircleGlassCard(
                label = tier.title,
                positionIndex = idx,
                isSelected = isSelected,
                showCheckBadge = true,
                fontFamily = fontFamily,
                modifier = Modifier.weight(1f),
                onClick = { onSelectPlan(tier) },
                iconContent = {
                    VerifiedBadge(
                        size = 24.dp,
                        tone = cardTone,
                        animated = isSelected,
                        showGlow = isSelected
                    )
                }
            )
        }
    }

    Spacer(modifier = Modifier.height(22.dp))

    // Exact Sliding Segmented Pill Switcher (Standard | Signature | Luxury)
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        SegmentedPillSwitcher(
            labels = ProPlanTier.entries.map { it.title },
            selectedIndex = selectedPlan.index,
            widthDp = 246,
            fontFamily = fontFamily,
            onSelectIndex = { idx -> onSelectPlan(ProPlanTier.entries[idx]) }
        )
    }

    Spacer(modifier = Modifier.height(20.dp))

    // Exact Three-Layer Fluted-Glass Card Architecture (Swipeable left/right)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(selectedPlan) {
                detectHorizontalDragGestures(
                    onDragStart = { cumulativeDrag = 0f },
                    onHorizontalDrag = { _, dragAmount -> cumulativeDrag += dragAmount },
                    onDragEnd = {
                        val dir = when {
                            cumulativeDrag < -70f -> +1
                            cumulativeDrag > 70f -> -1
                            else -> 0
                        }
                        if (dir != 0) {
                            val nextIdx = (selectedPlan.index + dir).coerceIn(0, ProPlanTier.entries.lastIndex)
                            onSelectPlan(ProPlanTier.entries[nextIdx])
                        }
                        cumulativeDrag = 0f
                    }
                )
            }
    ) {
        ThreeLayerCardShell(
            elevatedCardHeight = 228.dp,
            bullets = selectedPlan.features,
            leftFooterText = if (hasExistingRequest) "Track Status" else "21 Badge Colors",
            rightFooterText = "Apply now",
            fontFamily = fontFamily,
            onLeftFooterClick = if (hasExistingRequest) onTrackStatusClick else onOpenCatalog,
            onRightFooterClick = onApplyClick,
            elevatedCardContent = {
                AnimatedContent(
                    targetState = Triple(selectedPlan, selectedBadge, useInrDisplay),
                    transitionSpec = {
                        (fadeIn(tween(200)) + slideInVertically { 10 }) togetherWith fadeOut(tween(140))
                    },
                    label = "ProPriceCardSwap"
                ) { (targetPlan, badge, isInr) ->
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(onClick = onOpenCatalog)
                                ) {
                                    Text(
                                        text = targetPlan.title,
                                        color = PricingPalette.TextPrimary,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = (-0.2).sp,
                                        fontFamily = fontFamily
                                    )
                                    VerifiedBadge(
                                        size = 19.dp,
                                        tone = badge.key,
                                        animated = true,
                                        showGlow = true
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (isCurrentVerifiedBadge) {
                                        StatusMicroPill(text = "Active", fontFamily = fontFamily)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(Color.White.copy(alpha = 0.11f))
                                            .clickable(onClick = onToggleCurrency)
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = if (isInr) "INR ₹ ⇄" else "USD $ ⇄",
                                            color = Color(0xFFD7D2EA),
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            fontFamily = fontFamily
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(5.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.clickable(onClick = onOpenCatalog)
                            ) {
                                Text(
                                    text = "${badge.label} · ${badge.tagline}",
                                    color = PricingPalette.TextMuted,
                                    fontSize = 11.sp,
                                    fontFamily = fontFamily,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Text(
                                    text = "Change ▾",
                                    color = PricingPalette.VioletAccentText,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = fontFamily
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(verticalAlignment = Alignment.Top) {
                                Text(
                                    text = formatBadgePrice(badge, isInr),
                                    color = PricingPalette.TextPrimary,
                                    fontSize = 44.sp,
                                    lineHeight = 44.sp,
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = (-1.2).sp,
                                    fontFamily = fontFamily
                                )
                                Text(
                                    text = targetPlan.period,
                                    color = Color(0xFF9E9AB2),
                                    fontSize = 15.sp,
                                    fontFamily = fontFamily,
                                    modifier = Modifier.padding(start = 5.dp, top = 3.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            ActionPillButton(
                                text = "Apply now",
                                fontFamily = fontFamily,
                                onClick = onApplyClick
                            )
                            Text(
                                text = targetPlan.deliveryNote,
                                color = PricingPalette.TextSubtle,
                                fontSize = 10.sp,
                                fontFamily = fontFamily,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }
                    }
                }
            }
        )
    }
}

// ============================================================================
// 4. SCREEN 2: SMALL REQUEST FORM
// ============================================================================

@Composable
private fun RequestFormScreenContent(
    profile: UserProfile?,
    selectedBadge: ProBadgePriceTier,
    useInrDisplay: Boolean,
    category: ProProfileCategory,
    fullName: String,
    contactEmail: String,
    portfolioUrl: String,
    fontFamily: FontFamily,
    onBack: () -> Unit,
    onCategoryChange: (ProProfileCategory) -> Unit,
    onFullNameChange: (String) -> Unit,
    onContactEmailChange: (String) -> Unit,
    onPortfolioUrlChange: (String) -> Unit,
    onOpenCatalog: () -> Unit,
    onContinue: () -> Unit
) {
    ScreenMetaRow(
        pillText = "Badges",
        showBackArrow = true,
        activeStep = 0,
        fontFamily = fontFamily,
        onPillClick = onBack
    )

    Spacer(modifier = Modifier.height(18.dp))

    ScreenHeadline(
        text = "Submit Profile\nVerification Details",
        fontFamily = fontFamily
    )

    Spacer(modifier = Modifier.height(20.dp))

    // Top 3 Curved Squircle Glass Cards: Profile Category
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        ProProfileCategory.entries.forEachIndexed { idx, item ->
            SquircleGlassCard(
                label = item.label,
                positionIndex = idx,
                isSelected = item == category,
                showCheckBadge = true,
                fontFamily = fontFamily,
                modifier = Modifier.weight(1f),
                onClick = { onCategoryChange(item) },
                iconContent = {
                    CategoryStrokeIcon(category = item, modifier = Modifier.size(22.dp))
                }
            )
        }
    }

    Spacer(modifier = Modifier.height(20.dp))

    // Live Profile Identity Preview Pill (Real IosAvatarView + Name + Selected VerifiedBadge)
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        LiveProfileBadgePill(
            name = fullName.ifBlank { profile?.displayName?.ifBlank { "Your Profile" } ?: "Your Profile" },
            avatarUrl = profile?.avatarUrl.orEmpty(),
            badgeTone = selectedBadge.key,
            trailingTag = formatBadgePrice(selectedBadge, useInrDisplay),
            fontFamily = fontFamily,
            onClick = onOpenCatalog
        )
    }

    Spacer(modifier = Modifier.height(20.dp))

    ThreeLayerCardShell(
        elevatedCardHeight = 248.dp,
        bullets = listOf(
            "Selected seal: ${selectedBadge.label} (${selectedBadge.tier.label})",
            "Profile category: ${category.label} Account",
            "Payment QR emailed directly after quick review",
            "Encrypted verification — details never shared publicly"
        ),
        leftFooterText = "Change Badge",
        rightFooterText = "Proceed to Pay",
        fontFamily = fontFamily,
        onLeftFooterClick = onOpenCatalog,
        onRightFooterClick = onContinue,
        elevatedCardContent = {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Request Form",
                            color = PricingPalette.TextPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = fontFamily
                        )
                        StatusMicroPill(text = selectedBadge.label, fontFamily = fontFamily)
                    }

                    CompactDarkInput(
                        value = fullName,
                        placeholder = "Full Name or Brand Name *",
                        fontFamily = fontFamily,
                        onValueChange = onFullNameChange
                    )

                    CompactDarkInput(
                        value = contactEmail,
                        placeholder = "Email Address (Payment QR sent here) *",
                        keyboardType = KeyboardType.Email,
                        fontFamily = fontFamily,
                        onValueChange = onContactEmailChange
                    )

                    CompactDarkInput(
                        value = portfolioUrl,
                        placeholder = "Website / Portfolio / Social Link (Optional)",
                        keyboardType = KeyboardType.Uri,
                        fontFamily = fontFamily,
                        onValueChange = onPortfolioUrlChange
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    ActionPillButton(
                        text = "Continue",
                        fontFamily = fontFamily,
                        onClick = onContinue
                    )
                    Text(
                        text = "Step 1 of 3",
                        color = PricingPalette.TextSubtle,
                        fontSize = 10.sp,
                        fontFamily = fontFamily,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
            }
        }
    )
}

// ============================================================================
// 5. SCREEN 3: PAYMENT PAGE SCREEN
// ============================================================================

@Composable
private fun PaymentPageScreenContent(
    selectedBadge: ProBadgePriceTier,
    useInrDisplay: Boolean,
    fullName: String,
    contactEmail: String,
    category: ProProfileCategory,
    paymentMethod: ProPaymentMethod,
    paymentNote: String,
    isSubmitting: Boolean,
    fontFamily: FontFamily,
    onBack: () -> Unit,
    onSelectMethod: (ProPaymentMethod) -> Unit,
    onToggleCurrency: (Boolean) -> Unit,
    onNoteChange: (String) -> Unit,
    onConfirmAndSubmit: () -> Unit
) {
    ScreenMetaRow(
        pillText = "Request",
        showBackArrow = true,
        activeStep = 1,
        fontFamily = fontFamily,
        onPillClick = onBack
    )

    Spacer(modifier = Modifier.height(18.dp))

    ScreenHeadline(
        text = "Complete Secure\nBadge Checkout",
        fontFamily = fontFamily
    )

    Spacer(modifier = Modifier.height(20.dp))

    // Top 3 Curved Squircle Glass Cards: Payment Method
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        ProPaymentMethod.entries.forEachIndexed { idx, method ->
            SquircleGlassCard(
                label = method.label,
                positionIndex = idx,
                isSelected = method == paymentMethod,
                showCheckBadge = true,
                fontFamily = fontFamily,
                modifier = Modifier.weight(1f),
                onClick = { onSelectMethod(method) },
                iconContent = {
                    PaymentStrokeIcon(method = method, modifier = Modifier.size(22.dp))
                }
            )
        }
    }

    Spacer(modifier = Modifier.height(20.dp))

    // Sliding Currency Switcher (USD $ | INR ₹)
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        SegmentedPillSwitcher(
            labels = listOf("USD ($)", "INR (₹)"),
            selectedIndex = if (useInrDisplay) 1 else 0,
            widthDp = 210,
            fontFamily = fontFamily,
            onSelectIndex = { onToggleCurrency(it == 1) }
        )
    }

    Spacer(modifier = Modifier.height(20.dp))

    ThreeLayerCardShell(
        elevatedCardHeight = 236.dp,
        bullets = listOf(
            "Badge: ${selectedBadge.label} (${selectedBadge.tier.label} Tier)",
            "Profile: $fullName (${category.label} Account)",
            "Payment QR & invoice sent to ${contactEmail.ifBlank { "your email" }}",
            "Activates within 7 days · 100% refund if not approved"
        ),
        leftFooterText = "Edit Details",
        rightFooterText = if (isSubmitting) "Submitting..." else "Confirm & Pay",
        fontFamily = fontFamily,
        onLeftFooterClick = onBack,
        onRightFooterClick = { if (!isSubmitting) onConfirmAndSubmit() },
        elevatedCardContent = {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Text(
                                text = selectedBadge.label,
                                color = PricingPalette.TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = fontFamily,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            VerifiedBadge(
                                size = 18.dp,
                                tone = selectedBadge.key,
                                animated = true,
                                showGlow = true
                            )
                        }
                        StatusMicroPill(text = paymentMethod.label, fontFamily = fontFamily)
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            text = formatBadgePrice(selectedBadge, useInrDisplay),
                            color = PricingPalette.TextPrimary,
                            fontSize = 38.sp,
                            lineHeight = 38.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = (-1.1).sp,
                            fontFamily = fontFamily
                        )
                        Text(
                            text = if (useInrDisplay) "/one-time ($${selectedBadge.priceUsd})" else "/one-time (₹${selectedBadge.priceInr})",
                            color = Color(0xFF9E9AB2),
                            fontSize = 12.sp,
                            fontFamily = fontFamily,
                            modifier = Modifier.padding(start = 5.dp, top = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    CompactDarkInput(
                        value = paymentNote,
                        placeholder = paymentMethod.hint,
                        fontFamily = fontFamily,
                        onValueChange = onNoteChange
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    ActionPillButton(
                        text = if (isSubmitting) "Submitting..." else "Pay ${formatBadgePrice(selectedBadge, useInrDisplay)}",
                        isLoading = isSubmitting,
                        fontFamily = fontFamily,
                        onClick = { if (!isSubmitting) onConfirmAndSubmit() }
                    )
                    Text(
                        text = "256-bit SSL",
                        color = PricingPalette.TextSubtle,
                        fontSize = 10.sp,
                        fontFamily = fontFamily,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
            }
        }
    )
}

// ============================================================================
// 6. SCREEN 4: STATUS TRACKING SCREEN (REAL FIRESTORE + PAYMENT QR)
// ============================================================================

@Composable
private fun StatusTrackingScreenContent(
    request: ProVerificationRequest?,
    allRequests: List<ProVerificationRequest>,
    profile: UserProfile?,
    fallbackBadge: ProBadgePriceTier,
    useInrDisplay: Boolean,
    nowMs: Long,
    localRefundSubmitted: Boolean,
    fontFamily: FontFamily,
    onBackToBadges: () -> Unit,
    onCopy: (String, String) -> Unit,
    onOpenPaymentUrl: (String) -> Unit,
    onSubmitPaymentProof: (String, String) -> Unit,
    onOpenNewRequest: () -> Unit,
    onStartFirstRequest: () -> Unit,
    onNavigateToProfile: () -> Unit
) {
    val context = LocalContext.current
    var paymentProofInput by remember(request?.id) { mutableStateOf(request?.paymentProofRef.orEmpty()) }
    var proofError by remember { mutableStateOf<String?>(null) }

    val activeTone = request?.badgeTone ?: fallbackBadge.key
    val activeLabel = request?.badgeLabel ?: fallbackBadge.label
    val isRefundFlow = localRefundSubmitted ||
        request?.category.equals("Cancel / Refund", ignoreCase = true) ||
        request?.status == "rejected"
    val isActivated = request?.status == "activated"

    // Map real Firestore statuses cleanly onto the 3 curved tracking cards
    val reachedStageIndex = when (request?.status) {
        null -> -1
        "submitted", "under_review" -> 0
        "payment_sent", "payment_submitted" -> 1
        "activated" -> 2
        else -> 0
    }

    val rawProgress = when {
        request == null -> 0.12f
        isRefundFlow -> 1.0f
        request.status == "submitted" -> 0.28f
        request.status == "under_review" -> 0.48f
        request.status == "payment_sent" -> 0.68f
        request.status == "payment_submitted" -> 0.86f
        request.status == "activated" -> 1.0f
        else -> 0.35f
    }

    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(360, easing = FastOutSlowInEasing),
        label = "ProStatusProgress"
    )

    val statusPillLabel = when {
        request == null -> "No Request"
        isRefundFlow -> if (request.status == "rejected") "Closed" else "Refund Sent"
        request.status == "submitted" -> "Submitted"
        request.status == "under_review" -> "In Review"
        request.status == "payment_sent" -> "QR Ready"
        request.status == "payment_submitted" -> "7-Day SLA"
        request.status == "activated" -> "Active Seal"
        else -> "In Progress"
    }

    val formatTime = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    val etaRightText = remember(request, nowMs, isRefundFlow) {
        when {
            request == null -> "Start in 1 min"
            isRefundFlow -> "Refund review"
            request.status == "activated" -> "Badge is live"
            request.status == "payment_submitted" -> {
                val targetMs = request.expectedActivationBy
                    ?: ((request.paymentSubmittedAt ?: nowMs) + 7L * 24L * 60L * 60L * 1000L)
                val rem = (targetMs - nowMs).coerceAtLeast(0L)
                val d = (rem / (24L * 60L * 60L * 1000L)).toInt()
                val h = ((rem % (24L * 60L * 60L * 1000L)) / (60L * 60L * 1000L)).toInt()
                if (rem > 0L) "${d}d ${h}h left" else "Activating soon"
            }
            request.status == "payment_sent" -> "Scan QR below"
            else -> "Activates in 7d"
        }
    }

    ScreenMetaRow(
        pillText = "Badges",
        showBackArrow = true,
        activeStep = 2,
        fontFamily = fontFamily,
        onPillClick = onBackToBadges
    )

    Spacer(modifier = Modifier.height(18.dp))

    ScreenHeadline(
        text = "Verification Status\n& Live Tracking",
        fontFamily = fontFamily
    )

    Spacer(modifier = Modifier.height(20.dp))

    // Top 3 Curved Squircle Glass Cards: Live 3-Stage Tracker
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        val stageLabels = listOf("Submitted", "Payment", "Verified")
        stageLabels.forEachIndexed { idx, label ->
            val reached = !isRefundFlow && idx <= reachedStageIndex
            SquircleGlassCard(
                label = label,
                positionIndex = idx,
                isSelected = reached,
                showCheckBadge = true,
                fontFamily = fontFamily,
                modifier = Modifier.weight(1f),
                onClick = null,
                iconContent = {
                    if (idx == 2) {
                        VerifiedBadge(
                            size = 22.dp,
                            tone = activeTone,
                            animated = isActivated,
                            showGlow = isActivated
                        )
                    } else {
                        TrackingStrokeIcon(stageIndex = idx, modifier = Modifier.size(22.dp))
                    }
                }
            )
        }
    }

    Spacer(modifier = Modifier.height(20.dp))

    // Middle Live Profile Status Pill
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        LiveProfileBadgePill(
            name = request?.displayName?.ifBlank { request.fullName }
                ?: profile?.displayName?.ifBlank { "Your Profile" }
                ?: "Your Profile",
            avatarUrl = profile?.avatarUrl ?: request?.avatarUrl.orEmpty(),
            badgeTone = activeTone,
            trailingTag = statusPillLabel,
            fontFamily = fontFamily,
            onClick = if (isActivated) onNavigateToProfile else null
        )
    }

    Spacer(modifier = Modifier.height(20.dp))

    val timelineBullets = if (request == null) {
        listOf(
            "No active verification request found on this account",
            "Choose from 21 official Oscellion badge seals",
            "Receive scannable Payment QR directly by email",
            "Tap Apply Now to start your verification in 1 minute"
        )
    } else {
        listOf(
            if (request.submittedAt > 0L) "Submitted ${formatTime.format(Date(request.submittedAt))} · ${request.contactEmail}"
            else "Application received for $activeLabel",
            if (!request.adminNote.isNullOrBlank()) "Admin note: ${request.adminNote}"
            else if (request.reviewedAt != null && request.reviewedAt > 0L) "Reviewed ${formatTime.format(Date(request.reviewedAt))}"
            else "Admin reviewing profile & badge tier eligibility",
            when {
                request.status == "payment_sent" -> "Payment QR ready below & sent to ${request.emailSentTo ?: request.contactEmail}"
                !request.paymentProofRef.isNullOrBlank() -> "Payment Ref confirmed: ${request.paymentProofRef}"
                else -> "Invoice & Payment QR sent after admin verification"
            },
            when {
                isActivated && request.activatedAt != null -> "Activated ${formatTime.format(Date(request.activatedAt))} — badge is live!"
                isRefundFlow -> "Cancel/refund request logged — team responds within 48h"
                else -> "Tap New Request to upgrade, switch seal, or refund"
            }
        )
    }

    ThreeLayerCardShell(
        elevatedCardHeight = 230.dp,
        bullets = timelineBullets,
        leftFooterText = if (isActivated) "View Profile" else "All Badges",
        rightFooterText = if (request == null) "Apply Now" else "New Request",
        fontFamily = fontFamily,
        onLeftFooterClick = if (isActivated) onNavigateToProfile else onBackToBadges,
        onRightFooterClick = if (request == null) onStartFirstRequest else onOpenNewRequest,
        elevatedCardContent = {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (request != null) {
                                "Order #${request.id.takeLast(6).uppercase()}"
                            } else {
                                "Ready to Verify"
                            },
                            color = PricingPalette.TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = fontFamily
                        )
                        StatusMicroPill(text = statusPillLabel, fontFamily = fontFamily)
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = if (request != null) {
                            "$activeLabel · ${request.badgeTier} (${if (useInrDisplay) "₹${request.priceInr}" else "$${request.priceUsd}"})"
                        } else {
                            "Select a badge tier to begin verification"
                        },
                        color = PricingPalette.TextMuted,
                        fontSize = 11.sp,
                        fontFamily = fontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.Top) {
                            Text(
                                text = when {
                                    request == null -> "0%"
                                    isRefundFlow -> "Refund"
                                    else -> "${(animatedProgress * 100).toInt()}%"
                                },
                                color = PricingPalette.TextPrimary,
                                fontSize = 36.sp,
                                lineHeight = 36.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = (-1.0).sp,
                                fontFamily = fontFamily
                            )
                            Text(
                                text = if (isRefundFlow) "/logged" else "/complete",
                                color = Color(0xFF9E9AB2),
                                fontSize = 13.sp,
                                fontFamily = fontFamily,
                                modifier = Modifier.padding(start = 5.dp, top = 4.dp)
                            )
                        }
                        VerifiedBadge(
                            size = 28.dp,
                            tone = activeTone,
                            animated = true,
                            showGlow = isActivated
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedProgress)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = if (isRefundFlow) {
                                            listOf(Color(0xFFF43F5E), Color(0xFFFB7185))
                                        } else {
                                            listOf(PricingPalette.VioletBright, Color(0xFFC4B5FD))
                                        }
                                    )
                                )
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    ActionPillButton(
                        text = if (request == null) "Apply Now" else "New Request",
                        fontFamily = fontFamily,
                        onClick = if (request == null) onStartFirstRequest else onOpenNewRequest
                    )
                    Text(
                        text = etaRightText,
                        color = PricingPalette.TextSubtle,
                        fontSize = 10.sp,
                        fontFamily = fontFamily,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
            }
        }
    )

    // Admin-sent Payment QR & UTR Submission Bezel (shown automatically when status == payment_sent)
    if (request != null && (request.status == "payment_sent" || (!request.paymentQrImageUrl.isNullOrBlank() && !isActivated && !isRefundFlow))) {
        Spacer(modifier = Modifier.height(14.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(PricingPalette.OuterBezelBg)
                .border(1.dp, PricingPalette.VioletBright.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Lucide.QrCode, null, tint = PricingPalette.VioletAccentText, modifier = Modifier.size(18.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Scan Payment QR & Confirm UTR",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PricingPalette.TextPrimary,
                        fontFamily = fontFamily
                    )
                    Text(
                        text = "Amount: ${request.paymentAmountLabel ?: "$${request.priceUsd} USD (₹${request.priceInr})"}",
                        fontSize = 11.sp,
                        color = PricingPalette.TextMuted,
                        fontFamily = fontFamily
                    )
                }
            }

            if (!request.paymentQrImageUrl.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier.size(188.dp)
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(request.paymentQrImageUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = "Pro Payment QR",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp)
                    )
                }
            }

            if (!request.paymentReference.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(PricingPalette.BulletTrayBg)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Invoice: ${request.paymentReference}",
                        fontSize = 11.sp,
                        color = PricingPalette.TextSecondary,
                        fontFamily = fontFamily
                    )
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0x2E8A6BFF))
                            .clickable { onCopy("Invoice Ref", request.paymentReference) }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Lucide.Copy, null, tint = PricingPalette.VioletAccentText, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = PricingPalette.VioletAccentText, fontFamily = fontFamily)
                    }
                }
            }

            if (!request.paymentQrPayload.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.09f))
                            .clickable { onCopy("Payment Link", request.paymentQrPayload) },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Lucide.Copy, null, tint = PricingPalette.TextPrimary, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy Link", fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = PricingPalette.TextPrimary, fontFamily = fontFamily)
                    }
                    if (request.paymentQrPayload.startsWith("http", ignoreCase = true) ||
                        request.paymentQrPayload.startsWith("upi://", ignoreCase = true)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(CircleShape)
                                .background(PricingPalette.VioletBright.copy(alpha = 0.22f))
                                .clickable { onOpenPaymentUrl(request.paymentQrPayload) },
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Lucide.ExternalLink, null, tint = PricingPalette.VioletAccentText, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pay App", fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = PricingPalette.VioletAccentText, fontFamily = fontFamily)
                        }
                    }
                }
            }

            if (request.status == "payment_sent") {
                CompactDarkInput(
                    value = paymentProofInput,
                    placeholder = "Enter Transaction ID / UTR Reference *",
                    fontFamily = fontFamily,
                    onValueChange = { paymentProofInput = it; proofError = null }
                )
                if (!proofError.isNullOrBlank()) {
                    Text(
                        text = proofError.orEmpty(),
                        fontSize = 11.sp,
                        color = Color(0xFFFCA5A5),
                        fontFamily = fontFamily,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                PrimarySheetButton(
                    text = "Confirm Payment Sent",
                    fontFamily = fontFamily,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        if (paymentProofInput.trim().length < 4) {
                            proofError = "Enter a valid Transaction ID or UTR."
                        } else {
                            onSubmitPaymentProof(request.id, paymentProofInput.trim())
                        }
                    }
                )
            }
        }
    }

    // Compact Past Requests History (if user has multiple requests)
    if (allRequests.size > 1) {
        Spacer(modifier = Modifier.height(14.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(PricingPalette.OuterBezelBg)
                .border(1.dp, PricingPalette.OuterBezelBorder, RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Previous Requests (${allRequests.size - 1})",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = PricingPalette.TextPrimary,
                fontFamily = fontFamily
            )
            allRequests.drop(1).take(3).forEach { old ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        VerifiedBadge(size = 14.dp, tone = old.badgeTone)
                        Text(
                            text = "${old.badgeLabel} (${if (useInrDisplay) "₹${old.priceInr}" else "$${old.priceUsd}"})",
                            fontSize = 11.sp,
                            color = PricingPalette.TextSecondary,
                            fontFamily = fontFamily
                        )
                    }
                    Text(
                        text = old.status.replace("_", " ").uppercase(),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PricingPalette.VioletAccentText,
                        fontFamily = fontFamily
                    )
                }
            }
        }
    }
}

// ============================================================================
// 7. SCREEN 5: NEW REQUEST (UPGRADE / SWITCH SEAL / CANCEL & REFUND)
// ============================================================================

@Composable
private fun NewRequestScreenContent(
    profile: UserProfile?,
    latestRequest: ProVerificationRequest?,
    currentBadge: ProBadgePriceTier,
    pickedSwitchTone: String,
    useInrDisplay: Boolean,
    manageMode: ProManageMode,
    refundReasonIdx: Int,
    isSubmitting: Boolean,
    fontFamily: FontFamily,
    onBackToTracking: () -> Unit,
    onModeChange: (ProManageMode) -> Unit,
    onPickSwitchTone: (String) -> Unit,
    onOpenFullCatalog: () -> Unit,
    onRefundReasonChange: (Int) -> Unit,
    onConfirmUpgrade: (ProBadgePriceTier) -> Unit,
    onConfirmSwitchSeal: (ProBadgePriceTier) -> Unit,
    onConfirmRefund: (String) -> Unit,
    onBuyNewBadge: () -> Unit
) {
    val upgradeTarget = remember(currentBadge) {
        when (currentBadge.tier) {
            ProBadgeTier.STANDARD -> resolveProBadgePricing("deepPurple")
            ProBadgeTier.SIGNATURE -> resolveProBadgePricing("gold")
            ProBadgeTier.LUXURY -> resolveProBadgePricing("gold")
        }
    }
    val featuredSeals = remember {
        listOf("blue", "gold", "deepPurple", "emerald", "ruby", "silver")
            .map { resolveProBadgePricing(it) }
    }
    val refundReasons = remember { listOf("Switching tier", "Wrong details", "Not needed") }

    ScreenMetaRow(
        pillText = "Tracking",
        showBackArrow = true,
        activeStep = 2,
        fontFamily = fontFamily,
        onPillClick = onBackToTracking
    )

    Spacer(modifier = Modifier.height(18.dp))

    ScreenHeadline(
        text = "Upgrade Badge or\nCancel & Refund",
        fontFamily = fontFamily
    )

    Spacer(modifier = Modifier.height(20.dp))

    // Top 3 Curved Squircle Glass Cards: Upgrade | Switch Seal | Refund
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        ProManageMode.entries.forEachIndexed { idx, mode ->
            SquircleGlassCard(
                label = mode.label,
                positionIndex = idx,
                isSelected = mode == manageMode,
                showCheckBadge = true,
                fontFamily = fontFamily,
                modifier = Modifier.weight(1f),
                onClick = { onModeChange(mode) },
                iconContent = {
                    ManageModeStrokeIcon(mode = mode, modifier = Modifier.size(22.dp))
                }
            )
        }
    }

    Spacer(modifier = Modifier.height(20.dp))

    // Current Active Badge Context Pill
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        LiveProfileBadgePill(
            name = "${latestRequest?.id?.takeLast(6)?.uppercase()?.let { "#$it · " } ?: ""}${currentBadge.label}",
            avatarUrl = profile?.avatarUrl.orEmpty(),
            badgeTone = currentBadge.key,
            fontFamily = fontFamily
        )
    }

    Spacer(modifier = Modifier.height(20.dp))

    val bullets = when (manageMode) {
        ProManageMode.UPGRADE -> listOf(
            "Pro-rated upgrade from ${currentBadge.label} to ${upgradeTarget.label}",
            "Keep your existing verification approval with fast-track review",
            "Unlock ${upgradeTarget.tier.label} shimmer & metallic badge prestige",
            "Only pay the difference — Payment QR emailed on confirmation"
        )
        ProManageMode.SWITCH_SEAL -> listOf(
            "Swap between any of the 21 Oscellion Verified Badge colors",
            "Applies seamlessly across Profile, Feed, Flash & Chat",
            "Zero identity reset — keeps your verified profile active",
            "Tap All 21 Colors for the complete studio palette"
        )
        ProManageMode.REFUND -> listOf(
            "100% refund eligible within the 7-day protection window",
            "Refundable amount: ${formatBadgePrice(currentBadge, useInrDisplay)} to original method",
            "Cancels pending verification & pauses renewal cleanly",
            "Admin confirmation emailed within 48 business hours"
        )
    }

    ThreeLayerCardShell(
        elevatedCardHeight = 236.dp,
        bullets = bullets,
        leftFooterText = "Back to Status",
        rightFooterText = "Buy New Badge",
        fontFamily = fontFamily,
        onLeftFooterClick = onBackToTracking,
        onRightFooterClick = onBuyNewBadge,
        elevatedCardContent = {
            when (manageMode) {
                ProManageMode.UPGRADE -> {
                    val usdDiff = (upgradeTarget.priceUsd - currentBadge.priceUsd).coerceAtLeast(0)
                    val inrDiff = (upgradeTarget.priceInr - currentBadge.priceInr).coerceAtLeast(0)
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (currentBadge.tier == ProBadgeTier.LUXURY) "Top Tier Active" else "Upgrade to ${upgradeTarget.tier.label}",
                                    color = PricingPalette.TextPrimary,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = fontFamily
                                )
                                VerifiedBadge(
                                    size = 19.dp,
                                    tone = upgradeTarget.key,
                                    animated = true,
                                    showGlow = true
                                )
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                text = "${upgradeTarget.label} · ${upgradeTarget.tagline}",
                                color = PricingPalette.TextMuted,
                                fontSize = 11.sp,
                                fontFamily = fontFamily,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(verticalAlignment = Alignment.Top) {
                                Text(
                                    text = if (useInrDisplay) {
                                        if (inrDiff == 0) "₹0" else "+₹$inrDiff"
                                    } else {
                                        if (usdDiff == 0) "$0" else "+$$usdDiff"
                                    },
                                    color = PricingPalette.TextPrimary,
                                    fontSize = 40.sp,
                                    lineHeight = 40.sp,
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = (-1.1).sp,
                                    fontFamily = fontFamily
                                )
                                Text(
                                    text = "/upgrade diff",
                                    color = Color(0xFF9E9AB2),
                                    fontSize = 13.sp,
                                    fontFamily = fontFamily,
                                    modifier = Modifier.padding(start = 5.dp, top = 4.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            ActionPillButton(
                                text = if (isSubmitting) "Sending..." else "Upgrade Now",
                                isLoading = isSubmitting,
                                fontFamily = fontFamily,
                                onClick = { if (!isSubmitting) onConfirmUpgrade(upgradeTarget) }
                            )
                            Text(
                                text = "Priority switch",
                                color = PricingPalette.TextSubtle,
                                fontSize = 10.sp,
                                fontFamily = fontFamily,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }
                    }
                }

                ProManageMode.SWITCH_SEAL -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Pick Official Seal",
                                    color = PricingPalette.TextPrimary,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = fontFamily
                                )
                                Text(
                                    text = "All 21 ▾",
                                    color = PricingPalette.VioletAccentText,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    fontFamily = fontFamily,
                                    modifier = Modifier.clickable(onClick = onOpenFullCatalog)
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                featuredSeals.chunked(3).forEach { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        rowItems.forEach { seal ->
                                            val active = seal.key.equals(pickedSwitchTone, ignoreCase = true)
                                            Row(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(11.dp))
                                                    .background(
                                                        if (active) Color(0x4A7E5BFF)
                                                        else Color.White.copy(alpha = 0.05f)
                                                    )
                                                    .border(
                                                        1.dp,
                                                        if (active) Color(0xB3A78BFA) else Color.White.copy(alpha = 0.12f),
                                                        RoundedCornerShape(11.dp)
                                                    )
                                                    .clickable { onPickSwitchTone(seal.key) }
                                                    .padding(horizontal = 7.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                VerifiedBadge(size = 15.dp, tone = seal.key, animated = active)
                                                Text(
                                                    text = seal.label.substringBefore(" "),
                                                    color = if (active) Color.White else Color(0xFFC4BFE0),
                                                    fontSize = 10.sp,
                                                    fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
                                                    fontFamily = fontFamily,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            ActionPillButton(
                                text = if (isSubmitting) "Sending..." else "Apply Seal",
                                isLoading = isSubmitting,
                                fontFamily = fontFamily,
                                onClick = {
                                    if (!isSubmitting) {
                                        onConfirmSwitchSeal(resolveProBadgePricing(pickedSwitchTone))
                                    }
                                }
                            )
                            Text(
                                text = "Seamless swap",
                                color = PricingPalette.TextSubtle,
                                fontSize = 10.sp,
                                fontFamily = fontFamily,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }
                    }
                }

                ProManageMode.REFUND -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Cancel & Refund",
                                    color = PricingPalette.TextPrimary,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = fontFamily
                                )
                                StatusMicroPill(text = "100% Back", fontFamily = fontFamily)
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(verticalAlignment = Alignment.Top) {
                                Text(
                                    text = formatBadgePrice(currentBadge, useInrDisplay),
                                    color = PricingPalette.TextPrimary,
                                    fontSize = 34.sp,
                                    lineHeight = 34.sp,
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = (-0.8).sp,
                                    fontFamily = fontFamily
                                )
                                Text(
                                    text = "/refundable",
                                    color = Color(0xFF9E9AB2),
                                    fontSize = 12.5.sp,
                                    fontFamily = fontFamily,
                                    modifier = Modifier.padding(start = 5.dp, top = 4.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                refundReasons.forEachIndexed { idx, reason ->
                                    val active = idx == refundReasonIdx
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(
                                                if (active) Color(0x52815DFF) else Color.White.copy(alpha = 0.06f)
                                            )
                                            .border(
                                                1.dp,
                                                if (active) Color(0xB5A78BFA) else Color.White.copy(alpha = 0.14f),
                                                RoundedCornerShape(50)
                                            )
                                            .clickable { onRefundReasonChange(idx) }
                                            .padding(horizontal = 9.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = reason,
                                            color = if (active) Color.White else Color(0xFFC0BBD6),
                                            fontSize = 9.5.sp,
                                            fontFamily = fontFamily
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            ActionPillButton(
                                text = if (isSubmitting) "Sending..." else "Request Refund",
                                isLoading = isSubmitting,
                                fontFamily = fontFamily,
                                onClick = {
                                    if (!isSubmitting) {
                                        onConfirmRefund(refundReasons[refundReasonIdx])
                                    }
                                }
                            )
                            Text(
                                text = "3-5 days",
                                color = PricingPalette.TextSubtle,
                                fontSize = 10.sp,
                                fontFamily = fontFamily,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    )
}

// ============================================================================
// 8. SHARED PIXEL-PERFECT DESIGN SYSTEM PRIMITIVES
// ============================================================================

private fun formatBadgePrice(badge: ProBadgePriceTier, useInr: Boolean): String {
    return if (useInr) {
        "₹${badge.priceInr}"
    } else {
        if (badge.priceUsd < 10) "$0${badge.priceUsd}" else "$${badge.priceUsd}"
    }
}

@Composable
private fun ScreenMetaRow(
    pillText: String,
    showBackArrow: Boolean,
    activeStep: Int,
    fontFamily: FontFamily,
    onPillClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(PricingPalette.PillDark)
                .clickable(onClick = onPillClick)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (showBackArrow) {
                Icon(
                    imageVector = Lucide.ArrowLeft,
                    contentDescription = "Back",
                    tint = Color(0xFFD6D2E8),
                    modifier = Modifier.size(11.dp)
                )
            }
            Text(
                text = pillText,
                color = Color(0xFFD4CFE8),
                fontSize = 10.sp,
                fontWeight = FontWeight.Normal,
                fontFamily = fontFamily
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(3) { idx ->
                Box(
                    modifier = Modifier
                        .width(19.dp)
                        .height(2.5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (idx == activeStep) PricingPalette.StepActive
                            else PricingPalette.StepInactive
                        )
                )
            }
        }
    }
}

@Composable
private fun ScreenHeadline(text: String, fontFamily: FontFamily) {
    Text(
        text = text,
        color = PricingPalette.TextPrimary,
        fontSize = 21.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.3).sp,
        fontFamily = fontFamily,
        modifier = Modifier.padding(horizontal = 2.dp)
    )
}

@Composable
private fun StatusMicroPill(text: String, fontFamily: FontFamily) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0x526D45FF))
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            color = Color(0xFFD7CBFF),
            fontSize = 9.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = fontFamily,
            maxLines = 1
        )
    }
}

@Composable
private fun LiveProfileBadgePill(
    name: String,
    avatarUrl: String,
    badgeTone: String,
    fontFamily: FontFamily,
    trailingTag: String? = null,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0xA6080612))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        IosAvatarView(
            name = name,
            avatarUrl = avatarUrl,
            size = 18.dp
        )
        Text(
            text = name,
            color = Color(0xFFECE8FF),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = fontFamily,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        VerifiedBadge(size = 15.dp, tone = badgeTone, animated = true)
        if (trailingTag != null) {
            Text(
                text = "· $trailingTag",
                color = Color(0xFFB7A6FF),
                fontSize = 10.sp,
                fontFamily = fontFamily,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CompactDarkInput(
    value: String,
    placeholder: String,
    fontFamily: FontFamily,
    keyboardType: KeyboardType = KeyboardType.Text,
    onValueChange: (String) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(PricingPalette.InputBg)
            .border(1.dp, PricingPalette.InputBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 11.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                color = Color(0xFF7D7894),
                fontSize = 11.5.sp,
                fontFamily = fontFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            cursorBrush = SolidColor(PricingPalette.VioletBright),
            textStyle = TextStyle(
                color = Color.White,
                fontSize = 11.5.sp,
                fontFamily = fontFamily
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SegmentedPillSwitcher(
    labels: List<String>,
    selectedIndex: Int,
    widthDp: Int,
    fontFamily: FontFamily,
    onSelectIndex: (Int) -> Unit
) {
    val innerPadding = 3.dp
    BoxWithConstraints(
        modifier = Modifier
            .width(widthDp.dp)
            .height(34.dp)
            .clip(RoundedCornerShape(50))
            .background(Color(0x9E080612))
            .padding(innerPadding)
    ) {
        val segmentWidth = maxWidth / labels.size.toFloat()
        val thumbOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
            label = "ProSegmentThumbOffset"
        )

        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .shadow(
                    elevation = 8.dp,
                    shape = RoundedCornerShape(50),
                    ambientColor = PricingPalette.VioletCore,
                    spotColor = PricingPalette.VioletCore
                )
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF7E5BFF), Color(0xFF5F34F5))
                    )
                )
                .border(
                    width = 0.75.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.32f), Color.Transparent)
                    ),
                    shape = RoundedCornerShape(50)
                )
        )

        Row(modifier = Modifier.fillMaxSize()) {
            labels.forEachIndexed { idx, label ->
                val isSelected = idx == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelectIndex(idx) }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (isSelected) Color.White else Color(0xFFCDC8E2),
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                        fontFamily = fontFamily,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Exact 3-layer card geometry:
 * Layer 1: Outermost thin-bordered dark bezel (peeking cleanly behind left/right shoulders)
 * Layer 2: Matte charcoal bullet tray tucked seamlessly beneath the elevated card
 * Layer 3: Elevated fluted-glass price/action card with top-to-bottom specular border
 */
@Composable
private fun ThreeLayerCardShell(
    elevatedCardHeight: Dp,
    bullets: List<String>,
    leftFooterText: String,
    rightFooterText: String,
    fontFamily: FontFamily,
    onLeftFooterClick: () -> Unit,
    onRightFooterClick: () -> Unit,
    elevatedCardContent: @Composable () -> Unit
) {
    val cardShape = RoundedCornerShape(21.dp)
    val overlapSpacer = (elevatedCardHeight - 72.dp).coerceAtLeast(136.dp)

    Box(modifier = Modifier.fillMaxWidth()) {
        // Layer 1 + Layer 2
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 64.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(PricingPalette.OuterBezelBg)
                .border(1.dp, PricingPalette.OuterBezelBorder, RoundedCornerShape(22.dp))
                .padding(horizontal = 6.dp)
        ) {
            Spacer(modifier = Modifier.height(overlapSpacer))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 17.dp, bottomEnd = 17.dp))
                    .background(PricingPalette.BulletTrayBg)
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.04f),
                        shape = RoundedCornerShape(bottomStart = 17.dp, bottomEnd = 17.dp)
                    )
                    .padding(start = 15.dp, end = 15.dp, top = 24.dp, bottom = 18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    bullets.forEach { feature ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(3.5.dp)
                                    .clip(CircleShape)
                                    .background(PricingPalette.TextSecondary)
                            )
                            Text(
                                text = feature,
                                color = PricingPalette.TextSecondary,
                                fontSize = 10.5.sp,
                                lineHeight = 14.sp,
                                fontFamily = fontFamily,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Bottom Footer inside Outer Bezel
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 13.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onLeftFooterClick)
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ArrowUpRightIcon(color = Color(0xFFB5B0CA), modifier = Modifier.size(11.dp))
                    Text(
                        text = leftFooterText,
                        color = Color(0xFFD4D0E6),
                        fontSize = 10.5.sp,
                        fontFamily = fontFamily
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onRightFooterClick)
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = rightFooterText,
                        color = PricingPalette.VioletAccentText,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = fontFamily
                    )
                    ArrowUpRightIcon(color = PricingPalette.VioletAccentText, modifier = Modifier.size(11.dp))
                }
            }
        }

        // Layer 3: Elevated Fluted-Glass Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp)
                .height(elevatedCardHeight)
                .zIndex(3f)
                .shadow(20.dp, cardShape, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(cardShape)
                .background(PricingPalette.PriceCardBg)
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.White.copy(alpha = 0.44f),
                            0.48f to Color(0xFFDCD6F5).copy(alpha = 0.24f),
                            1.0f to Color.White.copy(alpha = 0.18f)
                        )
                    ),
                    shape = cardShape
                )
        ) {
            FlutedGlassCanvas(modifier = Modifier.fillMaxSize())
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 19.dp, vertical = 18.dp)
            ) {
                elevatedCardContent()
            }
        }
    }
}

// ============================================================================
// 9. AMBIENT CORNER LIGHTING, SUPERELLIPSE SQUIRCLE CARD & FLUTED CANVAS
// ============================================================================

@Composable
private fun AmbientCornerLighting(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        scale(scaleX = 1.25f, scaleY = 0.85f, pivot = Offset(w * 0.18f, h * 0.08f)) {
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(0.0f to Color(0x852A1662), 0.78f to Color.Transparent),
                    center = Offset(w * 0.18f, h * 0.08f),
                    radius = w * 0.52f
                ),
                center = Offset(w * 0.18f, h * 0.08f),
                radius = w * 0.52f
            )
        }

        scale(scaleX = 0.88f, scaleY = 1.28f, pivot = Offset(w * 0.96f, h * 0.48f)) {
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xAD5624E0),
                        0.54f to Color(0x5C2E1084),
                        0.88f to Color.Transparent
                    ),
                    center = Offset(w * 0.96f, h * 0.48f),
                    radius = w * 0.65f
                ),
                center = Offset(w * 0.96f, h * 0.48f),
                radius = w * 0.65f
            )
        }

        scale(scaleX = 1.05f, scaleY = 1.0f, pivot = Offset(w * 0.84f, h * 0.16f)) {
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xEB8456FF),
                        0.38f to Color(0xBD5E2EE0),
                        0.68f to Color(0x7034128A),
                        0.96f to Color.Transparent
                    ),
                    center = Offset(w * 0.84f, h * 0.16f),
                    radius = w * 0.90f
                ),
                center = Offset(w * 0.84f, h * 0.16f),
                radius = w * 0.90f
            )
        }

        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFAFFFFFF),
                    0.24f to Color(0xE6F4EFFF),
                    0.52f to Color(0x9EBAA2FF),
                    0.78f to Color(0x2E764CF5),
                    1.0f to Color.Transparent
                ),
                center = Offset(w * 0.96f, h * 0.04f),
                radius = w * 0.50f
            ),
            center = Offset(w * 0.96f, h * 0.04f),
            radius = w * 0.50f
        )
    }
}

@Composable
private fun SquircleGlassCard(
    label: String,
    positionIndex: Int,
    isSelected: Boolean,
    showCheckBadge: Boolean,
    fontFamily: FontFamily,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    iconContent: @Composable () -> Unit
) {
    val rimColors = remember(positionIndex, isSelected) {
        val boost = if (isSelected) 0.36f else 0f
        when (positionIndex) {
            0 -> listOf(
                Color(0xFFDCD4FF).copy(alpha = (0.56f + boost).coerceAtMost(1f)),
                Color(0xFFA692EC).copy(alpha = (0.30f + boost).coerceAtMost(0.85f)),
                Color(0xFFCCBEFF).copy(alpha = (0.44f + boost).coerceAtMost(0.95f))
            )
            1 -> listOf(
                Color(0xFFDAD2FF).copy(alpha = (0.52f + boost).coerceAtMost(1f)),
                Color(0xFFA28EEA).copy(alpha = (0.28f + boost).coerceAtMost(0.85f)),
                Color(0xFFCABCEF).copy(alpha = (0.42f + boost).coerceAtMost(0.95f))
            )
            else -> listOf(
                Color(0xFFD6CEFC).copy(alpha = (0.46f + boost).coerceAtMost(1f)),
                Color(0xFFA892EE).copy(alpha = (0.24f + boost).coerceAtMost(0.85f)),
                Color(0xFFD8CCFF).copy(alpha = (0.36f + boost).coerceAtMost(0.95f))
            )
        }
    }

    Box(
        modifier = modifier
            .height(92.dp)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val path = buildSquirclePath(size)
            drawPath(
                path = path,
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFA020106),
                        0.46f to Color(0xF204020A),
                        0.72f to Color(0xB80F0924),
                        0.91f to Color(0x3D4D32A8),
                        1.0f to Color(0x299E84FF)
                    ),
                    center = Offset(size.width * 0.50f, size.height * 0.51f),
                    radius = size.maxDimension * 0.58f
                )
            )
            drawPath(
                path = path,
                brush = Brush.linearGradient(
                    colors = rimColors,
                    start = Offset(size.width * 0.12f, size.height * 0.04f),
                    end = Offset(size.width * 0.88f, size.height * 0.96f)
                ),
                style = Stroke(width = if (isSelected) 1.5.dp.toPx() else 1.dp.toPx())
            )
        }

        if (showCheckBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 9.dp, end = 10.dp)
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) Brush.linearGradient(listOf(Color(0xFF8B6AFF), Color(0xFF5C31F4)))
                        else SolidColor(Color.White.copy(alpha = 0.08f))
                    )
                    .border(
                        0.8.dp,
                        if (isSelected) Color.White.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.18f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Canvas(modifier = Modifier.size(8.dp)) {
                        val p = Path().apply {
                            moveTo(size.width * 0.18f, size.height * 0.54f)
                            lineTo(size.width * 0.42f, size.height * 0.78f)
                            lineTo(size.width * 0.84f, size.height * 0.28f)
                        }
                        drawPath(
                            p,
                            Color.White,
                            style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            iconContent()
            Text(
                text = label,
                color = if (isSelected) Color.White else PricingPalette.TextCardLabel,
                fontSize = 10.5.sp,
                fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                fontFamily = fontFamily,
                maxLines = 1
            )
        }
    }
}

private fun buildSquirclePath(size: Size): Path {
    val w = size.width
    val h = size.height
    val inset = 0.8f
    val cx = w * 0.5f
    val cy = h * 0.5f
    return Path().apply {
        moveTo(cx, inset)
        cubicTo(w * 0.923f, inset, w - inset, h * 0.080f, w - inset, cy)
        cubicTo(w - inset, h * 0.920f, w * 0.923f, h - inset, cx, h - inset)
        cubicTo(w * 0.077f, h - inset, inset, h * 0.920f, inset, cy)
        cubicTo(inset, h * 0.080f, w * 0.077f, inset, cx, inset)
        close()
    }
}

@Composable
private fun FlutedGlassCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        scale(scaleX = 1.25f, scaleY = 0.9f, pivot = Offset(w * 0.52f, h * 0.68f)) {
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0x1CDCD6F0),
                        0.55f to Color(0x0A786E96),
                        0.85f to Color.Transparent
                    ),
                    center = Offset(w * 0.52f, h * 0.68f),
                    radius = w * 0.42f
                ),
                center = Offset(w * 0.52f, h * 0.68f),
                radius = w * 0.42f
            )
        }

        val ribPitch = 13.dp.toPx()
        val ribWidth = 5.5.dp.toPx()
        val centerX = w * 0.54f
        val sigmaX = w * 0.34f

        var x = 0f
        while (x < w) {
            val dx = (x - centerX) / sigmaX
            val weight = exp(-0.5f * dx.pow(2)).coerceIn(0f, 1f)
            if (weight > 0.04f) {
                val peakAlpha = 0.095f * weight
                drawRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.18f to Color.Transparent,
                            0.55f to Color.White.copy(alpha = peakAlpha),
                            0.74f to Color.White.copy(alpha = peakAlpha * 0.85f),
                            0.96f to Color.Transparent
                        )
                    ),
                    topLeft = Offset(x, 0f),
                    size = Size(ribWidth, h)
                )
            }
            x += ribPitch
        }
    }
}

@Composable
private fun ActionPillButton(
    text: String,
    fontFamily: FontFamily,
    isLoading: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .height(35.dp)
            .shadow(
                elevation = 12.dp,
                shape = RoundedCornerShape(50),
                ambientColor = PricingPalette.VioletCore,
                spotColor = PricingPalette.VioletCore
            )
            .clip(RoundedCornerShape(50))
            .background(
                Brush.linearGradient(
                    colors = listOf(PricingPalette.VioletBright, PricingPalette.VioletCore)
                )
            )
            .clickable(enabled = !isLoading, onClick = onClick)
            .padding(start = 15.dp, end = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = fontFamily
        )
        Box(
            modifier = Modifier
                .size(25.dp)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    color = PricingPalette.VioletCore,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(13.dp)
                )
            } else {
                ArrowUpRightIcon(color = Color(0xFF18122B), modifier = Modifier.size(12.dp))
            }
        }
    }
}

// ============================================================================
// 10. MINIMALIST STROKE ICONS, TOAST & 21-BADGE CATALOG SHEET
// ============================================================================

@Composable
private fun CategoryStrokeIcon(category: ProProfileCategory, modifier: Modifier = Modifier) {
    val c = Color(0xFFF4F2FF)
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val st = Stroke(width = 1.55f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (category) {
            ProProfileCategory.CREATOR -> {
                drawCircle(c, radius = 3.4f * sx, center = Offset(12f * sx, 8.2f * sy), style = st)
                val p = Path().apply {
                    moveTo(5.8f * sx, 18.8f * sy)
                    cubicTo(6.6f * sx, 15.8f * sy, 9.0f * sx, 14.3f * sy, 12f * sx, 14.3f * sy)
                    cubicTo(15f * sx, 14.3f * sy, 17.4f * sx, 15.8f * sy, 18.2f * sx, 18.8f * sy)
                }
                drawPath(p, c, style = st)
            }
            ProProfileCategory.BRAND -> {
                drawRoundRect(c, Offset(4.8f * sx, 7.2f * sy), Size(14.4f * sx, 11.6f * sy), CornerRadius(3.2f * sx, 3.2f * sy), style = st)
                val p = Path().apply {
                    moveTo(9.2f * sx, 7.2f * sy)
                    lineTo(9.2f * sx, 5.4f * sy)
                    cubicTo(9.2f * sx, 4.6f * sy, 9.8f * sx, 4.0f * sy, 10.6f * sx, 4.0f * sy)
                    lineTo(13.4f * sx, 4.0f * sy)
                    cubicTo(14.2f * sx, 4.0f * sy, 14.8f * sx, 4.6f * sy, 14.8f * sx, 5.4f * sy)
                    lineTo(14.8f * sx, 7.2f * sy)
                }
                drawPath(p, c, style = st)
            }
            ProProfileCategory.PUBLIC -> {
                drawCircle(c, radius = 7.4f * sx, center = Offset(12f * sx, 12f * sy), style = st)
                drawLine(c, Offset(4.8f * sx, 12f * sy), Offset(19.2f * sx, 12f * sy), strokeWidth = 1.4f * sx)
                drawOval(c, Offset(8.4f * sx, 4.8f * sy), Size(7.2f * sx, 14.4f * sy), style = Stroke(width = 1.4f * sx))
            }
        }
    }
}

@Composable
private fun PaymentStrokeIcon(method: ProPaymentMethod, modifier: Modifier = Modifier) {
    val c = Color(0xFFF4F2FF)
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val st = Stroke(width = 1.55f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (method) {
            ProPaymentMethod.UPI -> {
                val p = Path().apply {
                    moveTo(13.2f * sx, 4.2f * sy)
                    lineTo(6.8f * sx, 13.0f * sy)
                    lineTo(12.0f * sx, 13.0f * sy)
                    lineTo(10.8f * sx, 19.8f * sy)
                    lineTo(17.2f * sx, 11.0f * sy)
                    lineTo(12.0f * sx, 11.0f * sy)
                    close()
                }
                drawPath(p, c, style = st)
            }
            ProPaymentMethod.CARD -> {
                drawRoundRect(c, Offset(4.2f * sx, 6.2f * sy), Size(15.6f * sx, 11.6f * sy), CornerRadius(3.2f * sx, 3.2f * sy), style = st)
                drawLine(c, Offset(4.4f * sx, 10.4f * sy), Offset(19.6f * sx, 10.4f * sy), strokeWidth = 1.5f * sx)
                drawLine(c, Offset(7.4f * sx, 14.4f * sy), Offset(11.4f * sx, 14.4f * sy), strokeWidth = 1.6f * sx, cap = StrokeCap.Round)
            }
            ProPaymentMethod.WALLET -> {
                drawRoundRect(c, Offset(4.4f * sx, 5.8f * sy), Size(15.2f * sx, 12.6f * sy), CornerRadius(3.4f * sx, 3.4f * sy), style = st)
                drawRoundRect(c, Offset(13.8f * sx, 10.2f * sy), Size(5.8f * sx, 4.0f * sy), CornerRadius(1.5f * sx, 1.5f * sy), style = st)
                drawCircle(c, radius = 0.85f * sx, center = Offset(16.1f * sx, 12.2f * sy))
            }
        }
    }
}

@Composable
private fun TrackingStrokeIcon(stageIndex: Int, modifier: Modifier = Modifier) {
    val c = Color(0xFFF4F2FF)
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val st = Stroke(width = 1.55f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        if (stageIndex == 0) {
            drawRoundRect(c, Offset(5.2f * sx, 4.4f * sy), Size(13.6f * sx, 15.2f * sy), CornerRadius(3.4f * sx, 3.4f * sy), style = st)
            drawLine(c, Offset(8.6f * sx, 9.6f * sy), Offset(15.4f * sx, 9.6f * sy), strokeWidth = 1.5f * sx, cap = StrokeCap.Round)
            drawLine(c, Offset(8.6f * sx, 13.4f * sy), Offset(13.2f * sx, 13.4f * sy), strokeWidth = 1.5f * sx, cap = StrokeCap.Round)
        } else {
            drawCircle(c, radius = 7.4f * sx, center = Offset(12f * sx, 12f * sy), style = st)
            drawLine(c, Offset(12f * sx, 8.0f * sy), Offset(12f * sx, 12.2f * sy), strokeWidth = 1.6f * sx, cap = StrokeCap.Round)
            drawLine(c, Offset(12f * sx, 12.2f * sy), Offset(15.0f * sx, 14.0f * sy), strokeWidth = 1.6f * sx, cap = StrokeCap.Round)
        }
    }
}

@Composable
private fun ManageModeStrokeIcon(mode: ProManageMode, modifier: Modifier = Modifier) {
    val c = Color(0xFFF4F2FF)
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val st = Stroke(width = 1.55f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (mode) {
            ProManageMode.UPGRADE -> {
                val p = Path().apply {
                    moveTo(12f * sx, 5.2f * sy)
                    lineTo(12f * sx, 18.8f * sy)
                    moveTo(7.2f * sx, 10.0f * sy)
                    lineTo(12f * sx, 5.2f * sy)
                    lineTo(16.8f * sx, 10.0f * sy)
                }
                drawPath(p, c, style = st)
            }
            ProManageMode.SWITCH_SEAL -> {
                val p = Path().apply {
                    moveTo(6.2f * sx, 9.2f * sy)
                    lineTo(17.8f * sx, 9.2f * sy)
                    moveTo(14.8f * sx, 6.2f * sy)
                    lineTo(17.8f * sx, 9.2f * sy)
                    lineTo(14.8f * sx, 12.2f * sy)
                    moveTo(17.8f * sx, 15.2f * sy)
                    lineTo(6.2f * sx, 15.2f * sy)
                    moveTo(9.2f * sx, 12.2f * sy)
                    lineTo(6.2f * sx, 15.2f * sy)
                    lineTo(9.2f * sx, 18.2f * sy)
                }
                drawPath(p, c, style = st)
            }
            ProManageMode.REFUND -> {
                val p = Path().apply {
                    moveTo(6.4f * sx, 9.4f * sy)
                    lineTo(14.6f * sx, 9.4f * sy)
                    cubicTo(17.2f * sx, 9.4f * sy, 18.8f * sx, 11.2f * sy, 18.8f * sx, 13.6f * sy)
                    cubicTo(18.8f * sx, 16.0f * sy, 17.2f * sx, 17.8f * sy, 14.6f * sx, 17.8f * sy)
                    lineTo(8.8f * sx, 17.8f * sy)
                    moveTo(9.6f * sx, 6.2f * sy)
                    lineTo(6.4f * sx, 9.4f * sy)
                    lineTo(9.6f * sx, 12.6f * sy)
                }
                drawPath(p, c, style = st)
            }
        }
    }
}

@Composable
private fun ArrowUpRightIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val sx = size.width / 12f
        val sy = size.height / 12f
        val path = Path().apply {
            moveTo(3.4f * sx, 8.6f * sy)
            lineTo(8.6f * sx, 3.4f * sy)
            moveTo(4.4f * sx, 3.4f * sy)
            lineTo(8.6f * sx, 3.4f * sy)
            lineTo(8.6f * sx, 7.6f * sy)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 1.45f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun GlassToast(
    message: String,
    fontFamily: FontFamily,
    onDismiss: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(16.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xF0100D1C))
            .border(1.dp, Color(0x61A68CFF), RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF7E5BFF))
            )
            Text(
                text = message,
                color = Color.White,
                fontSize = 12.sp,
                fontFamily = fontFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = "✕",
            color = Color(0xFF9F99B8),
            fontSize = 12.sp,
            modifier = Modifier
                .clickable(onClick = onDismiss)
                .padding(start = 10.dp)
        )
    }
}

@Composable
private fun BadgesCatalogSheetContent(
    profile: UserProfile?,
    displayName: String,
    selectedBadge: ProBadgePriceTier,
    useInrDisplay: Boolean,
    fontFamily: FontFamily,
    onSelectBadge: (ProBadgePriceTier) -> Unit,
    onConfirmSelection: () -> Unit
) {
    val luxuryBadges = remember { ProBadgeCatalog.filter { it.tier == ProBadgeTier.LUXURY } }
    val signatureBadges = remember { ProBadgeCatalog.filter { it.tier == ProBadgeTier.SIGNATURE } }
    val standardBadges = remember { ProBadgeCatalog.filter { it.tier == ProBadgeTier.STANDARD } }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column {
            Text(
                text = "21 VERIFIED EDITION COLORS",
                color = PricingPalette.VioletAccentText,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.8.sp,
                fontFamily = fontFamily
            )
            Text(
                text = "Choose Your Official Seal",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = fontFamily
            )
        }

        // Live Profile Preview inside Sheet
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(PricingPalette.SheetCardBg)
                .border(1.dp, PricingPalette.VioletBright.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IosAvatarView(
                name = displayName.ifBlank { profile?.displayName ?: "Creator" },
                avatarUrl = profile?.avatarUrl.orEmpty(),
                size = 44.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = displayName.ifBlank { profile?.displayName?.ifBlank { "Your Name" } ?: "Your Name" },
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = fontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    VerifiedBadge(size = 17.dp, tone = selectedBadge.key, animated = true, showGlow = true)
                }
                Text(
                    text = "${selectedBadge.label} · ${selectedBadge.tier.label}",
                    color = PricingPalette.TextMuted,
                    fontSize = 11.sp,
                    fontFamily = fontFamily
                )
            }
            Text(
                text = formatBadgePrice(selectedBadge, useInrDisplay),
                color = PricingPalette.VioletAccentText,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = fontFamily
            )
        }

        BadgeCatalogGroup("Luxury & Metallic", luxuryBadges, selectedBadge.key, useInrDisplay, fontFamily, onSelectBadge)
        BadgeCatalogGroup("Signature Studio Palette", signatureBadges, selectedBadge.key, useInrDisplay, fontFamily, onSelectBadge)
        BadgeCatalogGroup("Standard Verified", standardBadges, selectedBadge.key, useInrDisplay, fontFamily, onSelectBadge)

        if (ProBenefitsList.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(PricingPalette.BulletTrayBg)
                    .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Included with Every Badge",
                    color = Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = fontFamily
                )
                ProBenefitsList.take(4).forEach { benefit ->
                    Text(
                        text = "• $benefit",
                        color = PricingPalette.TextSecondary,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        fontFamily = fontFamily
                    )
                }
            }
        }

        PrimarySheetButton(
            text = "Use ${selectedBadge.label}",
            fontFamily = fontFamily,
            modifier = Modifier.fillMaxWidth(),
            onClick = onConfirmSelection
        )
    }
}

@Composable
private fun BadgeCatalogGroup(
    title: String,
    badges: List<ProBadgePriceTier>,
    selectedTone: String,
    useInrDisplay: Boolean,
    fontFamily: FontFamily,
    onSelect: (ProBadgePriceTier) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            color = Color(0xFFD5D0EA),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = fontFamily
        )
        badges.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { badge ->
                    val isSelected = badge.key.equals(selectedTone, ignoreCase = true)
                    val style = remember(badge.key) { resolveVerifiedBadgeStyle(tone = badge.key) }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSelected) Color(0x336D45FF) else PricingPalette.SheetCardBg)
                            .border(
                                width = if (isSelected) 1.2.dp else 1.dp,
                                color = if (isSelected) PricingPalette.VioletBright else Color.White.copy(alpha = 0.07f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onSelect(badge) }
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VerifiedBadge(
                            size = 18.dp,
                            tone = badge.key,
                            animated = isSelected || style.autoShimmer,
                            showGlow = isSelected
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = badge.label,
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = fontFamily,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = formatBadgePrice(badge, useInrDisplay),
                                color = PricingPalette.VioletAccentText,
                                fontSize = 10.5.sp,
                                fontFamily = fontFamily
                            )
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun PrimarySheetButton(
    text: String,
    fontFamily: FontFamily,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    onClick: () -> Unit
) {
    HigPressable(
        onClick = { if (enabled && !isLoading) onClick() },
        enabled = enabled && !isLoading,
        modifier = modifier.height(44.dp),
        pressedScale = 0.96f
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            PricingPalette.VioletBright.copy(alpha = if (enabled) 1f else 0.45f),
                            PricingPalette.VioletCore.copy(alpha = if (enabled) 1f else 0.45f)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Text(
                    text = text,
                    color = Color.White,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = fontFamily
                )
            }
        }
    }
}