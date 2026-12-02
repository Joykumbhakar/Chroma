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
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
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
// 1. DESIGN TOKENS & OSCELLION PRO PLAN MODELS
// ============================================================================

private object PricingPalette {
    val ScreenBase = Color(0xFF040308)
    val PillDark = Color(0xFF06050B)
    val OuterBezelBg = Color(0xF006050A)
    val OuterBezelBorder = Color(0x21FFFFFF)
    val BulletTrayBg = Color(0xFF111016)
    val PriceCardBg = Color(0xFF050508)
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
            "Includes Emerald, Amethyst, Deep Purple VIP, Sapphire & Bronze",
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
            "Includes Gold Premium, Rose Gold, Chroma Prism, Silver & Ruby",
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

private enum class ProQuickActionType(val label: String) {
    BADGES("Badges"),
    BENEFITS("Benefits"),
    TIMELINE("Timeline")
}

private enum class ActiveProSheet {
    NONE,
    BADGES,
    BENEFITS,
    TIMELINE,
    CHECKOUT,
    CUSTOM_REQUEST
}

// ============================================================================
// 2. MAIN OSCELLION PRO SCREEN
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

    var forceFormMode by remember { mutableStateOf(false) }
    val latestRequest = requests.firstOrNull()
    val showTracker = !forceFormMode && latestRequest != null

    // Plan & Badge State
    var selectedTone by remember { mutableStateOf("gold") }
    var selectedPlan by remember { mutableStateOf(ProPlanTier.LUXURY) }
    val selectedPricing = remember(selectedTone) { resolveProBadgePricing(selectedTone) }
    var useInrDisplay by remember { mutableStateOf(false) }

    var activeSheet by remember { mutableStateOf(ActiveProSheet.NONE) }
    var selectedQuickAction by remember { mutableStateOf<ProQuickActionType?>(null) }
    var glassToastMessage by remember { mutableStateOf<String?>(null) }

    // Pre-populated Verification Form State (lives here so Checkout & Custom sheets share state cleanly)
    var fullName by remember(profile?.displayName) { mutableStateOf(profile?.displayName.orEmpty()) }
    var contactEmail by remember(profile?.email, profile?.customEmail, currentUser?.email) {
        mutableStateOf(
            listOf(profile?.customEmail, profile?.email, currentUser?.email)
                .firstOrNull { !it.isNullOrBlank() }
                .orEmpty()
        )
    }
    var category by remember(profile?.role) {
        mutableStateOf(profile?.role?.ifBlank { "Creator" } ?: "Creator")
    }
    var portfolioUrl by remember(profile?.socialLinks) {
        mutableStateOf(
            profile?.socialLinks?.values?.firstOrNull { it.isNotBlank() }.orEmpty()
        )
    }
    var reason by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var submitError by remember { mutableStateOf<String?>(null) }

    // Tick every 30s so 7-day SLA countdown stays fresh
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
    }

    val activeProfilePlan = remember(profile?.verified, profile?.verifiedTone) {
        if (profile?.verified == true) {
            ProPlanTier.fromBadgeTier(resolveProBadgePricing(profile?.verifiedTone).tier)
        } else {
            null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PricingPalette.ScreenBase)
    ) {
        // Layer 0: Multi-layered top-right white-to-violet ambient lighting
        AmbientCornerLighting(modifier = Modifier.fillMaxSize())

        // Layer 1: Foreground Screen Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            Spacer(modifier = Modifier.height(6.dp))

            // Top Meta Row: Back Pill + "Oscellion Pro" badge + Optional Status switch + 3-dash indicator
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(PricingPalette.PillDark)
                            .border(
                                width = 1.dp,
                                color = Color.White.copy(alpha = 0.08f),
                                shape = CircleShape
                            )
                            .clickable {
                                if (forceFormMode && latestRequest != null) {
                                    forceFormMode = false
                                } else {
                                    onBack()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Lucide.ArrowLeft,
                            contentDescription = "Back",
                            tint = Color(0xFFD6D2E8),
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(PricingPalette.PillDark)
                            .border(
                                width = 1.dp,
                                color = Color.White.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(50)
                            )
                            .padding(horizontal = 13.dp, vertical = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Oscellion Pro",
                                color = Color(0xFFADA8C2),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Normal,
                                fontFamily = fontFamily
                            )
                            VerifiedBadge(
                                size = 12.dp,
                                tone = selectedPricing.key,
                                animated = true
                            )
                        }
                    }

                    if (latestRequest != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (showTracker) Color(0x336D45FF) else PricingPalette.PillDark
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (showTracker) Color(0x738D6BFF) else Color.White.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(50)
                                )
                                .clickable { forceFormMode = !forceFormMode }
                                .padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (showTracker) "Plans" else "Status",
                                color = if (showTracker) Color(0xFFD7CBFF) else PricingPalette.VioletAccentText,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = fontFamily
                            )
                        }
                    }
                }

                // 3-Dash Plan Step Indicator
                val activeStepIndex = if (showTracker && latestRequest != null) {
                    when (latestRequest.status) {
                        "submitted", "under_review" -> 0
                        "payment_sent", "payment_submitted" -> 1
                        "activated" -> 2
                        else -> 0
                    }
                } else {
                    selectedPlan.index
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ProPlanTier.entries.forEach { tier ->
                        val isActive = tier.index == activeStepIndex
                        Box(
                            modifier = Modifier
                                .width(19.dp)
                                .height(2.5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (isActive) PricingPalette.StepActive
                                    else PricingPalette.StepInactive
                                )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Main Display Headline
            Text(
                text = if (showTracker) {
                    "Track Your Pro\nVerification Status"
                } else {
                    "Access Verified\nIdentity on Every Plan"
                },
                color = PricingPalette.TextPrimary,
                fontSize = 21.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.3).sp,
                fontFamily = fontFamily,
                modifier = Modifier.padding(horizontal = 2.dp)
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Top 3 Curved Superellipse (Squircle) Glass Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                ProQuickActionType.entries.forEachIndexed { idx, action ->
                    val label = if (action == ProQuickActionType.TIMELINE && latestRequest != null) {
                        if (showTracker) "Plans" else "Status"
                    } else {
                        action.label
                    }
                    SquircleGlassCard(
                        action = action,
                        label = label,
                        positionIndex = idx,
                        isSelected = selectedQuickAction == action ||
                            (action == ProQuickActionType.TIMELINE && showTracker),
                        fontFamily = fontFamily,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (action == ProQuickActionType.TIMELINE && latestRequest != null) {
                                forceFormMode = !forceFormMode
                                selectedQuickAction = null
                            } else {
                                selectedQuickAction = action
                                activeSheet = when (action) {
                                    ProQuickActionType.BADGES -> ActiveProSheet.BADGES
                                    ProQuickActionType.BENEFITS -> ActiveProSheet.BENEFITS
                                    ProQuickActionType.TIMELINE -> ActiveProSheet.TIMELINE
                                }
                            }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            AnimatedContent(
                targetState = showTracker && latestRequest != null,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
                label = "OscellionProMainMode"
            ) { isTracker ->
                if (isTracker && latestRequest != null) {
                    ProRequestProgressContent(
                        request = latestRequest,
                        allRequests = requests,
                        profile = profile,
                        nowMs = nowMs,
                        fontFamily = fontFamily,
                        onCopy = { label, text ->
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
                            glassToastMessage = "$label copied"
                            ToastManager.showToast("$label copied")
                        },
                        onOpenPaymentUrl = { url ->
                            try {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                glassToastMessage = "Could not open link cleanly; copy payload instead"
                            }
                        },
                        onSubmitPaymentProof = { requestId, txRef ->
                            scope.launch {
                                val res = ProRepository.submitPaymentProof(requestId, txRef)
                                res.onSuccess {
                                    glassToastMessage = "Payment proof sent! Activates within 7 days."
                                    ToastManager.showToast("Payment confirmation sent! Verification activates within 7 days.")
                                }.onFailure { err ->
                                    glassToastMessage = err.message ?: "Failed to submit payment confirmation"
                                }
                            }
                        },
                        onStartNewRequest = { forceFormMode = true },
                        onNavigateToProfile = onNavigateToProfile
                    )
                } else {
                    Column {
                        // Segmented Plan Switcher (Standard | Signature | Luxury)
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            SegmentedPlanSwitcher(
                                selectedPlan = selectedPlan,
                                fontFamily = fontFamily,
                                onPlanSelected = selectPlanTier
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Three-Layer Pricing Card Architecture (Swipeable left/right across Standard / Signature / Luxury)
                        ThreeLayerPricingStack(
                            plan = selectedPlan,
                            selectedBadge = selectedPricing,
                            useInrDisplay = useInrDisplay,
                            isCurrentVerifiedTier = activeProfilePlan == selectedPlan &&
                                profile?.verifiedTone.equals(selectedPricing.key, ignoreCase = true),
                            fontFamily = fontFamily,
                            onSwipePlan = { direction ->
                                val nextIndex = (selectedPlan.index + direction)
                                    .coerceIn(0, ProPlanTier.entries.lastIndex)
                                selectPlanTier(ProPlanTier.entries[nextIndex])
                            },
                            onSelectBadge = selectBadge,
                            onToggleCurrency = { useInrDisplay = !useInrDisplay },
                            onGetStartedClick = {
                                submitError = null
                                activeSheet = ActiveProSheet.CHECKOUT
                            },
                            onCustomRequestClick = {
                                submitError = null
                                activeSheet = ActiveProSheet.CUSTOM_REQUEST
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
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

    // Layer 3: Frosted Obsidian-Violet Bottom Sheets
    if (activeSheet != ActiveProSheet.NONE) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                activeSheet = ActiveProSheet.NONE
                selectedQuickAction = null
            },
            sheetState = sheetState,
            containerColor = PricingPalette.SheetBgTop,
            contentColor = Color.White,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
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
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                PricingPalette.SheetBgTop,
                                PricingPalette.SheetBgBottom
                            )
                        )
                    )
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                when (activeSheet) {
                    ActiveProSheet.BADGES -> BadgesCatalogSheetContent(
                        profile = profile,
                        displayName = fullName,
                        selectedBadge = selectedPricing,
                        useInrDisplay = useInrDisplay,
                        fontFamily = fontFamily,
                        onSelectBadge = { badge ->
                            selectBadge(badge)
                            glassToastMessage = "Selected ${badge.label} (${if (useInrDisplay) "₹${badge.priceInr}" else "$${badge.priceUsd}"})"
                        },
                        onContinueToCheckout = {
                            submitError = null
                            activeSheet = ActiveProSheet.CHECKOUT
                            selectedQuickAction = null
                        }
                    )

                    ActiveProSheet.BENEFITS -> BenefitsSheetContent(
                        profile = profile,
                        displayName = fullName,
                        selectedBadge = selectedPricing,
                        useInrDisplay = useInrDisplay,
                        fontFamily = fontFamily,
                        onToggleCurrency = { useInrDisplay = it },
                        onApplyNow = {
                            submitError = null
                            activeSheet = ActiveProSheet.CHECKOUT
                            selectedQuickAction = null
                        }
                    )

                    ActiveProSheet.TIMELINE -> TimelineOverviewSheetContent(
                        selectedBadge = selectedPricing,
                        hasExistingRequest = latestRequest != null,
                        fontFamily = fontFamily,
                        onViewTracker = {
                            activeSheet = ActiveProSheet.NONE
                            selectedQuickAction = null
                            forceFormMode = false
                        },
                        onStartApplication = {
                            submitError = null
                            activeSheet = ActiveProSheet.CHECKOUT
                            selectedQuickAction = null
                        }
                    )

                    ActiveProSheet.CHECKOUT -> CheckoutApplicationSheetContent(
                        selectedBadge = selectedPricing,
                        useInrDisplay = useInrDisplay,
                        fullName = fullName,
                        onFullNameChange = { fullName = it; submitError = null },
                        contactEmail = contactEmail,
                        onContactEmailChange = { contactEmail = it; submitError = null },
                        category = category,
                        onCategoryChange = { category = it },
                        portfolioUrl = portfolioUrl,
                        onPortfolioUrlChange = { portfolioUrl = it },
                        reason = reason,
                        onReasonChange = { reason = it },
                        isSubmitting = isSubmitting,
                        errorMsg = submitError,
                        fontFamily = fontFamily,
                        onToggleCurrency = { useInrDisplay = it },
                        onSubmit = {
                            if (activeUid.isBlank()) {
                                submitError = "Please sign in first."
                                return@CheckoutApplicationSheetContent
                            }
                            if (fullName.trim().length < 2) {
                                submitError = "Please enter your full name or brand name."
                                return@CheckoutApplicationSheetContent
                            }
                            val emailTrim = contactEmail.trim()
                            if (!emailTrim.contains("@") || !emailTrim.contains(".")) {
                                submitError = "Please enter a valid email address so we can email your Payment QR."
                                return@CheckoutApplicationSheetContent
                            }
                            submitError = null
                            isSubmitting = true
                            scope.launch {
                                val res = ProRepository.submitProRequest(
                                    uid = activeUid,
                                    profile = profile,
                                    badgeTier = selectedPricing,
                                    fullName = fullName.trim(),
                                    contactEmail = emailTrim,
                                    category = category,
                                    portfolioUrl = portfolioUrl.trim(),
                                    reason = reason.trim()
                                )
                                isSubmitting = false
                                res.onSuccess {
                                    activeSheet = ActiveProSheet.NONE
                                    selectedQuickAction = null
                                    forceFormMode = false
                                    glassToastMessage = "Pro request submitted! Track progress live."
                                    ToastManager.showToast("Pro application submitted! Track progress live right here.")
                                }.onFailure { err ->
                                    submitError = err.message ?: "Could not submit request. Please try again."
                                }
                            }
                        }
                    )

                    ActiveProSheet.CUSTOM_REQUEST -> CustomRequestSheetContent(
                        selectedBadge = selectedPricing,
                        defaultEmail = contactEmail,
                        isSubmitting = isSubmitting,
                        errorMsg = submitError,
                        fontFamily = fontFamily,
                        onSubmit = { teamName, emailInput, notes ->
                            if (activeUid.isBlank()) {
                                submitError = "Please sign in first."
                                return@CustomRequestSheetContent
                            }
                            val cleanTeam = teamName.trim()
                            if (cleanTeam.length < 2) {
                                submitError = "Please enter your name or studio name."
                                return@CustomRequestSheetContent
                            }
                            val cleanEmail = emailInput.trim()
                            if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
                                submitError = "Please enter a valid contact email."
                                return@CustomRequestSheetContent
                            }
                            submitError = null
                            isSubmitting = true
                            scope.launch {
                                val res = ProRepository.submitProRequest(
                                    uid = activeUid,
                                    profile = profile,
                                    badgeTier = selectedPricing,
                                    fullName = cleanTeam,
                                    contactEmail = cleanEmail,
                                    category = "Studio",
                                    portfolioUrl = portfolioUrl.trim(),
                                    reason = notes.trim().ifBlank { "Custom Oscellion Pro studio inquiry" }
                                )
                                isSubmitting = false
                                res.onSuccess {
                                    contactEmail = cleanEmail
                                    fullName = cleanTeam
                                    activeSheet = ActiveProSheet.NONE
                                    selectedQuickAction = null
                                    forceFormMode = false
                                    glassToastMessage = "Custom request sent for $cleanTeam"
                                    ToastManager.showToast("Custom request submitted! Track status right here.")
                                }.onFailure { err ->
                                    submitError = err.message ?: "Could not submit custom request."
                                }
                            }
                        }
                    )

                    ActiveProSheet.NONE -> Unit
                }
            }
        }
    }
}

// ============================================================================
// 3. TOP-RIGHT AMBIENT CORNER LIGHTING CANVAS
// ============================================================================

@Composable
private fun AmbientCornerLighting(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // 4. Soft upper-left plum undertone
        scale(scaleX = 1.25f, scaleY = 0.85f, pivot = Offset(w * 0.18f, h * 0.08f)) {
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0x852A1662),
                        0.78f to Color.Transparent
                    ),
                    center = Offset(w * 0.18f, h * 0.08f),
                    radius = w * 0.52f
                ),
                center = Offset(w * 0.18f, h * 0.08f),
                radius = w * 0.52f
            )
        }

        // 3. Mid-right deep indigo glow extending down behind plan switcher & card right edge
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

        // 2. Diagonal electric-violet bloom sweeping across header & top 3 cards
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

        // 1. Pure-white to soft-lavender corner flare at top-right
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

// ============================================================================
// 4. CURVED SUPERELLIPSE (SQUIRCLE) GLASS CARDS & CUSTOM VECTOR ICONS
// ============================================================================

@Composable
private fun SquircleGlassCard(
    action: ProQuickActionType,
    label: String,
    positionIndex: Int,
    isSelected: Boolean,
    fontFamily: FontFamily,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val rimColors = remember(positionIndex, isSelected) {
        val boost = if (isSelected) 0.35f else 0f
        when (positionIndex) {
            0 -> listOf(
                Color(0xFFDCD4FF).copy(alpha = (0.56f + boost).coerceAtMost(1f)),
                Color(0xFFA692EC).copy(alpha = (0.30f + boost).coerceAtMost(0.85f)),
                Color(0xFFCCBEFF).copy(alpha = (0.44f + boost).coerceAtMost(0.95f))
            )
            1 -> listOf(
                Color(0xFFDAD2FF).copy(alpha = (0.52f + boost).coerceAtMost(1f)),
                Color(0xFFA28EEA).copy(alpha = (0.28f + boost).coerceAtMost(0.85f)),
                Color(0xFFCABCBF).copy(alpha = (0.42f + boost).coerceAtMost(0.95f))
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
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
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

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            QuickActionIcon(action = action, modifier = Modifier.size(24.dp))
            Text(
                text = label,
                color = PricingPalette.TextCardLabel,
                fontSize = 11.sp,
                fontWeight = FontWeight.Normal,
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
    val left = inset
    val top = inset
    val right = w - inset
    val bottom = h - inset
    val cx = w * 0.5f
    val cy = h * 0.5f

    val cRight = w * 0.923f
    val cLeft = w * 0.077f
    val cTop = h * 0.080f
    val cBottom = h * 0.920f

    return Path().apply {
        moveTo(cx, top)
        cubicTo(cRight, top, right, cTop, right, cy)
        cubicTo(right, cBottom, cRight, bottom, cx, bottom)
        cubicTo(cLeft, bottom, left, cBottom, left, cy)
        cubicTo(left, cTop, cLeft, top, cx, top)
        close()
    }
}

@Composable
private fun QuickActionIcon(action: ProQuickActionType, modifier: Modifier = Modifier) {
    val strokeColor = Color(0xFFF4F2FF)
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val stroke = Stroke(
            width = 1.55f * sx,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        when (action) {
            ProQuickActionType.BADGES -> {
                val docPath = Path().apply {
                    moveTo(11.6f * sx, 4.2f * sy)
                    lineTo(8.2f * sx, 4.2f * sy)
                    cubicTo(6.4f * sx, 4.2f * sy, 5.0f * sx, 5.6f * sy, 5.0f * sx, 7.4f * sy)
                    lineTo(5.0f * sx, 15.4f * sy)
                    cubicTo(5.0f * sx, 17.8f * sy, 6.9f * sx, 19.6f * sy, 9.3f * sx, 19.6f * sy)
                    lineTo(13.4f * sx, 19.6f * sy)
                    cubicTo(15.2f * sx, 19.6f * sy, 16.6f * sx, 18.2f * sy, 16.6f * sx, 16.4f * sy)
                    lineTo(16.6f * sx, 14.0f * sy)
                }
                drawPath(docPath, color = strokeColor, style = stroke)

                val curlPath = Path().apply {
                    moveTo(5.2f * sx, 14.2f * sy)
                    cubicTo(5.2f * sx, 15.7f * sy, 6.5f * sx, 16.3f * sy, 7.8f * sx, 16.3f * sy)
                    cubicTo(8.5f * sx, 16.3f * sy, 9.1f * sx, 16.9f * sy, 9.1f * sx, 17.6f * sy)
                    cubicTo(9.1f * sx, 18.5f * sy, 9.5f * sx, 19.4f * sy, 10.4f * sx, 19.5f * sy)
                }
                drawPath(
                    curlPath,
                    color = strokeColor,
                    style = Stroke(width = 1.45f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                drawCircle(
                    color = Color(0xFF05040B),
                    radius = 4.1f * sx,
                    center = Offset(15.6f * sx, 8.4f * sy)
                )
                drawCircle(
                    color = strokeColor,
                    radius = 4.1f * sx,
                    center = Offset(15.6f * sx, 8.4f * sy),
                    style = Stroke(width = 1.5f * sx)
                )
                val checkPath = Path().apply {
                    moveTo(13.9f * sx, 8.4f * sy)
                    lineTo(15.1f * sx, 9.6f * sy)
                    lineTo(17.4f * sx, 7.2f * sy)
                }
                drawPath(
                    checkPath,
                    color = strokeColor,
                    style = Stroke(width = 1.45f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            ProQuickActionType.BENEFITS -> {
                val framePath = Path().apply {
                    moveTo(8.8f * sx, 18.8f * sy)
                    lineTo(8.0f * sx, 18.8f * sy)
                    cubicTo(5.9f * sx, 18.8f * sy, 4.4f * sx, 17.3f * sy, 4.4f * sx, 15.2f * sy)
                    lineTo(4.4f * sx, 8.2f * sy)
                    cubicTo(4.4f * sx, 6.1f * sy, 5.9f * sx, 4.6f * sy, 8.0f * sx, 4.6f * sy)
                    lineTo(16.0f * sx, 4.6f * sy)
                    cubicTo(18.1f * sx, 4.6f * sy, 19.6f * sx, 6.1f * sy, 19.6f * sx, 8.2f * sy)
                    lineTo(19.6f * sx, 15.2f * sy)
                    cubicTo(19.6f * sx, 17.3f * sy, 18.1f * sx, 18.8f * sy, 16.0f * sx, 18.8f * sy)
                    lineTo(15.2f * sx, 18.8f * sy)
                }
                drawPath(framePath, color = strokeColor, style = stroke)

                drawLine(
                    color = strokeColor,
                    start = Offset(9.4f * sx, 8.2f * sy),
                    end = Offset(13.4f * sx, 8.2f * sy),
                    strokeWidth = 1.55f * sx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = strokeColor,
                    start = Offset(8.6f * sx, 11.1f * sy),
                    end = Offset(15.4f * sx, 11.1f * sy),
                    strokeWidth = 1.55f * sx,
                    cap = StrokeCap.Round
                )

                val ribbonPath = Path().apply {
                    moveTo(9.4f * sx, 19.8f * sy)
                    lineTo(9.4f * sx, 14.7f * sy)
                    cubicTo(9.4f * sx, 13.9f * sy, 10.0f * sx, 13.3f * sy, 10.8f * sx, 13.3f * sy)
                    lineTo(13.2f * sx, 13.3f * sy)
                    cubicTo(14.0f * sx, 13.3f * sy, 14.6f * sx, 13.9f * sy, 14.6f * sx, 14.7f * sy)
                    lineTo(14.6f * sx, 19.8f * sy)
                    lineTo(12.0f * sx, 18.1f * sy)
                    close()
                }
                drawPath(ribbonPath, color = strokeColor, style = stroke)
            }

            ProQuickActionType.TIMELINE -> {
                drawRoundRect(
                    color = strokeColor,
                    topLeft = Offset(4.6f * sx, 5.6f * sy),
                    size = Size(14.8f * sx, 14.0f * sy),
                    cornerRadius = CornerRadius(4.2f * sx, 4.2f * sy),
                    style = stroke
                )
                drawLine(
                    color = strokeColor,
                    start = Offset(8.6f * sx, 3.6f * sy),
                    end = Offset(8.6f * sx, 6.6f * sy),
                    strokeWidth = 1.6f * sx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = strokeColor,
                    start = Offset(15.4f * sx, 3.6f * sy),
                    end = Offset(15.4f * sx, 6.6f * sy),
                    strokeWidth = 1.6f * sx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = strokeColor,
                    start = Offset(5.0f * sx, 10.1f * sy),
                    end = Offset(19.0f * sx, 10.1f * sy),
                    strokeWidth = 1.55f * sx,
                    cap = StrokeCap.Round
                )
                drawCircle(strokeColor, radius = 0.95f * sx, center = Offset(8.6f * sx, 13.4f * sy))
                drawLine(
                    color = strokeColor,
                    start = Offset(11.3f * sx, 13.4f * sy),
                    end = Offset(15.5f * sx, 13.4f * sy),
                    strokeWidth = 1.55f * sx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = strokeColor,
                    start = Offset(8.4f * sx, 16.5f * sy),
                    end = Offset(12.7f * sx, 16.5f * sy),
                    strokeWidth = 1.55f * sx,
                    cap = StrokeCap.Round
                )
                drawCircle(strokeColor, radius = 0.95f * sx, center = Offset(15.3f * sx, 16.5f * sy))
            }
        }
    }
}

// ============================================================================
// 5. SEGMENTED PLAN SWITCHER (STANDARD | SIGNATURE | LUXURY)
// ============================================================================

@Composable
private fun SegmentedPlanSwitcher(
    selectedPlan: ProPlanTier,
    fontFamily: FontFamily,
    onPlanSelected: (ProPlanTier) -> Unit
) {
    val switcherWidth = 252.dp
    val innerPadding = 3.dp

    BoxWithConstraints(
        modifier = Modifier
            .width(switcherWidth)
            .height(34.dp)
            .clip(RoundedCornerShape(50))
            .background(Color(0x8A080612))
            .border(
                width = 1.dp,
                color = Color(0x57C4B8FF),
                shape = RoundedCornerShape(50)
            )
            .padding(innerPadding)
    ) {
        val segmentWidth = maxWidth / 3f
        val thumbOffset by animateDpAsState(
            targetValue = segmentWidth * selectedPlan.index,
            animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
            label = "ProPlanThumbOffset"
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
            ProPlanTier.entries.forEach { tier ->
                val isSelected = tier == selectedPlan
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onPlanSelected(tier) }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tier.title,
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

// ============================================================================
// 6. THREE-LAYER PRICING CARD ARCHITECTURE
// ============================================================================

@Composable
private fun ThreeLayerPricingStack(
    plan: ProPlanTier,
    selectedBadge: ProBadgePriceTier,
    useInrDisplay: Boolean,
    isCurrentVerifiedTier: Boolean,
    fontFamily: FontFamily,
    onSwipePlan: (Int) -> Unit,
    onSelectBadge: (ProBadgePriceTier) -> Unit,
    onToggleCurrency: () -> Unit,
    onGetStartedClick: () -> Unit,
    onCustomRequestClick: () -> Unit
) {
    var cumulativeDrag by remember { mutableStateOf(0f) }
    val tierBadges = remember(plan) {
        ProBadgeCatalog.filter { it.tier == plan.badgeTier }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(plan) {
                detectHorizontalDragGestures(
                    onDragStart = { cumulativeDrag = 0f },
                    onHorizontalDrag = { _, dragAmount -> cumulativeDrag += dragAmount },
                    onDragEnd = {
                        if (cumulativeDrag < -75f) onSwipePlan(+1)
                        else if (cumulativeDrag > 75f) onSwipePlan(-1)
                        cumulativeDrag = 0f
                    }
                )
            }
    ) {
        // Layer 1 + Layer 2: Outermost dark bezel shell starting below the top of the elevated card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 64.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(PricingPalette.OuterBezelBg)
                .border(
                    width = 1.dp,
                    color = PricingPalette.OuterBezelBorder,
                    shape = RoundedCornerShape(22.dp)
                )
                .padding(horizontal = 6.dp)
        ) {
            Spacer(modifier = Modifier.height(152.dp))

            // Layer 2: Inner matte charcoal bullet tray tucked cleanly beneath the elevated card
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
                    .padding(start = 14.dp, end = 14.dp, top = 24.dp, bottom = 16.dp)
            ) {
                AnimatedContent(
                    targetState = plan,
                    transitionSpec = {
                        (fadeIn(tween(220)) + slideInVertically { 10 }) togetherWith fadeOut(tween(150))
                    },
                    label = "ProBulletListSwap"
                ) { targetPlan ->
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // Interactive verified badge swatch strip for this tier
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            tierBadges.forEach { badge ->
                                val isBadgeSelected = selectedBadge.key.equals(badge.key, ignoreCase = true)
                                val style = remember(badge.key) { resolveVerifiedBadgeStyle(tone = badge.key) }
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            if (isBadgeSelected) Color(0x3D6D45FF) else Color.White.copy(alpha = 0.05f)
                                        )
                                        .border(
                                            width = if (isBadgeSelected) 1.dp else 0.75.dp,
                                            color = if (isBadgeSelected) PricingPalette.VioletBright else Color.White.copy(alpha = 0.09f),
                                            shape = RoundedCornerShape(50)
                                        )
                                        .clickable { onSelectBadge(badge) }
                                        .padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    VerifiedBadge(
                                        size = 13.dp,
                                        tone = badge.key,
                                        animated = isBadgeSelected || style.autoShimmer,
                                        showGlow = isBadgeSelected
                                    )
                                    Text(
                                        text = badge.label,
                                        color = if (isBadgeSelected) Color.White else PricingPalette.TextSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = if (isBadgeSelected) FontWeight.Medium else FontWeight.Normal,
                                        fontFamily = fontFamily,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        targetPlan.features.forEach { feature ->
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
                                    fontWeight = FontWeight.Normal,
                                    fontFamily = fontFamily,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Footer Actions inside Outer Bezel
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
                        .clickable(onClick = onCustomRequestClick)
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ArrowUpRightIcon(
                        color = Color(0xFFB5B0CA),
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = "For Custom Requests",
                        color = Color(0xFFD4D0E6),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Normal,
                        fontFamily = fontFamily
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onGetStartedClick)
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "Get started",
                        color = PricingPalette.VioletAccentText,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = fontFamily
                    )
                    ArrowUpRightIcon(
                        color = PricingPalette.VioletAccentText,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }

        // Layer 3: Elevated Fluted-Glass Price Card floating neatly above the outer bezel
        ElevatedFlutedPriceCard(
            plan = plan,
            selectedBadge = selectedBadge,
            useInrDisplay = useInrDisplay,
            isActive = isCurrentVerifiedTier,
            fontFamily = fontFamily,
            onToggleCurrency = onToggleCurrency,
            onGetStartedClick = onGetStartedClick,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp)
                .height(228.dp)
                .zIndex(3f)
        )
    }
}

@Composable
private fun ElevatedFlutedPriceCard(
    plan: ProPlanTier,
    selectedBadge: ProBadgePriceTier,
    useInrDisplay: Boolean,
    isActive: Boolean,
    fontFamily: FontFamily,
    onToggleCurrency: () -> Unit,
    onGetStartedClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(21.dp)

    Box(
        modifier = modifier
            .shadow(
                elevation = 20.dp,
                shape = cardShape,
                ambientColor = Color.Black,
                spotColor = Color.Black
            )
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

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 19.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            AnimatedContent(
                targetState = Triple(plan, selectedBadge, useInrDisplay),
                transitionSpec = {
                    (fadeIn(tween(220)) + slideInVertically { 10 }) togetherWith fadeOut(tween(150))
                },
                label = "ProPriceCardSwap"
            ) { (targetPlan, badge, isInr) ->
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                size = 18.dp,
                                tone = badge.key,
                                animated = true,
                                showGlow = true
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isActive) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(Color(0x406D45FF))
                                        .border(1.dp, Color(0x738D6BFF), RoundedCornerShape(50))
                                        .padding(horizontal = 9.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "Active",
                                        color = Color(0xFFD7CBFF),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFamily = fontFamily
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .border(0.8.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(50))
                                    .clickable(onClick = onToggleCurrency)
                                    .padding(horizontal = 9.dp, vertical = 3.dp)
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

                    Text(
                        text = "${badge.label} · ${badge.tagline}",
                        color = PricingPalette.TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal,
                        fontFamily = fontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            text = if (isInr) "₹${badge.priceInr}" else "$${badge.priceUsd}",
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
                            fontWeight = FontWeight.Normal,
                            fontFamily = fontFamily,
                            modifier = Modifier.padding(start = 5.dp, top = 3.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                GetStartedPillButton(
                    fontFamily = fontFamily,
                    onClick = onGetStartedClick
                )

                Text(
                    text = plan.deliveryNote,
                    color = PricingPalette.TextSubtle,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Normal,
                    fontFamily = fontFamily,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
        }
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
            val horizontalWeight = exp(-0.5f * dx.pow(2)).coerceIn(0f, 1f)

            if (horizontalWeight > 0.04f) {
                val peakAlpha = 0.095f * horizontalWeight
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
private fun GetStartedPillButton(
    fontFamily: FontFamily,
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
            .border(
                width = 0.8.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.3f), Color.Transparent)
                ),
                shape = RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(start = 15.dp, end = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Text(
            text = "Get started",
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
            ArrowUpRightIcon(
                color = Color(0xFF18122B),
                modifier = Modifier.size(12.dp)
            )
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

// ============================================================================
// 7. VERIFICATION PROGRESS TRACKER (MATCHING OBSIDIAN-VIOLET GLASS DESIGN)
// ============================================================================

@Composable
private fun ProRequestProgressContent(
    request: ProVerificationRequest,
    allRequests: List<ProVerificationRequest>,
    profile: UserProfile?,
    nowMs: Long,
    fontFamily: FontFamily,
    onCopy: (String, String) -> Unit,
    onOpenPaymentUrl: (String) -> Unit,
    onSubmitPaymentProof: (String, String) -> Unit,
    onStartNewRequest: () -> Unit,
    onNavigateToProfile: () -> Unit
) {
    val context = LocalContext.current
    var paymentProofInput by remember(request.id) { mutableStateOf(request.paymentProofRef.orEmpty()) }
    var proofError by remember { mutableStateOf<String?>(null) }

    val statusIndex = when (request.status) {
        "submitted" -> 0
        "under_review" -> 1
        "payment_sent" -> 2
        "payment_submitted" -> 3
        "activated" -> 4
        else -> 1
    }
    val isRejected = request.status == "rejected"
    val isActivated = request.status == "activated"

    val formatTime = remember {
        SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
    }

    val statusColor = when (request.status) {
        "submitted" -> Color(0xFF7E5BFF)
        "under_review" -> Color(0xFFF59E0B)
        "payment_sent" -> Color(0xFFA78BFA)
        "payment_submitted" -> Color(0xFF22D3EE)
        "activated" -> Color(0xFF10B981)
        "rejected" -> Color(0xFFEF4444)
        else -> PricingPalette.VioletBright
    }

    val statusHeadline = when (request.status) {
        "submitted" -> "Application Received — Queued for Review"
        "under_review" -> "Admin is Reviewing Your Request"
        "payment_sent" -> "Payment Email & QR Code Ready!"
        "payment_submitted" -> "Payment Received — Activating Within 7 Days"
        "activated" -> "Pro & Verified Badge Activated!"
        "rejected" -> "Request Needs Attention / Closed"
        else -> "Oscellion Pro Application"
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Elevated Fluted Status Hero Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(20.dp, RoundedCornerShape(21.dp))
                .clip(RoundedCornerShape(21.dp))
                .background(PricingPalette.PriceCardBg)
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.White.copy(alpha = 0.42f),
                            0.5f to statusColor.copy(alpha = 0.35f),
                            1.0f to Color.White.copy(alpha = 0.16f)
                        )
                    ),
                    shape = RoundedCornerShape(21.dp)
                )
        ) {
            FlutedGlassCanvas(modifier = Modifier.matchParentSize())

            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        IosAvatarView(
                            name = request.displayName.ifBlank { request.fullName },
                            avatarUrl = profile?.avatarUrl ?: request.avatarUrl.orEmpty(),
                            size = 44.dp
                        )
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = request.badgeLabel,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PricingPalette.TextPrimary,
                                    fontFamily = fontFamily
                                )
                                VerifiedBadge(
                                    size = 17.dp,
                                    tone = request.badgeTone,
                                    animated = true,
                                    showGlow = isActivated
                                )
                            }
                            Text(
                                text = "${request.badgeTier} Tier · $${request.priceUsd} (₹${request.priceInr})",
                                fontSize = 11.5.sp,
                                color = PricingPalette.TextMuted,
                                fontFamily = fontFamily
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(statusColor.copy(alpha = 0.18f))
                            .border(1.dp, statusColor.copy(alpha = 0.45f), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = request.status.replace("_", " ").uppercase(),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = statusColor,
                            fontFamily = fontFamily
                        )
                    }
                }

                Text(
                    text = statusHeadline,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PricingPalette.TextPrimary,
                    fontFamily = fontFamily
                )

                if (!request.adminNote.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "Admin Note: ${request.adminNote}",
                            fontSize = 11.5.sp,
                            color = PricingPalette.TextSecondary,
                            fontFamily = fontFamily
                        )
                    }
                }
            }
        }

        // 2. Payment QR Card & Confirmation Form
        if (request.status == "payment_sent" || (!request.paymentQrImageUrl.isNullOrBlank() && !isActivated && !isRejected)) {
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
                    Icon(Lucide.QrCode, null, tint = PricingPalette.VioletAccentText, modifier = Modifier.size(19.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Scan Payment QR & Complete Checkout",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PricingPalette.TextPrimary,
                            fontFamily = fontFamily
                        )
                        Text(
                            text = "Also sent to ${request.emailSentTo ?: request.contactEmail}",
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
                        modifier = Modifier.size(204.dp)
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(request.paymentQrImageUrl)
                                .crossfade(true)
                                .build(),
                            contentDescription = "Pro Upgrade Payment QR",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp)
                        )
                    }
                }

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
                        text = "Amount: ${request.paymentAmountLabel ?: "$${request.priceUsd} USD (₹${request.priceInr})"}",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PricingPalette.TextPrimary,
                        fontFamily = fontFamily
                    )
                    if (!request.paymentReference.isNullOrBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Invoice Ref: ${request.paymentReference}",
                                fontSize = 11.5.sp,
                                color = PricingPalette.TextSecondary,
                                fontFamily = fontFamily
                            )
                            TextButton(
                                onClick = { onCopy("Invoice Reference", request.paymentReference) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Icon(Lucide.Copy, null, tint = PricingPalette.VioletAccentText, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Copy", fontSize = 11.sp, color = PricingPalette.VioletAccentText)
                            }
                        }
                    }
                    if (!request.paymentInstructions.isNullOrBlank()) {
                        Text(
                            text = request.paymentInstructions,
                            fontSize = 11.5.sp,
                            color = PricingPalette.TextSecondary,
                            lineHeight = 16.sp,
                            fontFamily = fontFamily
                        )
                    }
                    if (!request.paymentQrPayload.isNullOrBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onCopy("Payment QR / UPI Link", request.paymentQrPayload) },
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Lucide.Copy, null, tint = PricingPalette.TextPrimary, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Copy Link", fontSize = 11.5.sp, color = PricingPalette.TextPrimary)
                            }
                            if (request.paymentQrPayload.startsWith("http", ignoreCase = true) ||
                                request.paymentQrPayload.startsWith("upi://", ignoreCase = true)
                            ) {
                                OutlinedButton(
                                    onClick = { onOpenPaymentUrl(request.paymentQrPayload) },
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, PricingPalette.VioletBright.copy(alpha = 0.5f)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Lucide.ExternalLink, null, tint = PricingPalette.VioletAccentText, modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pay App", fontSize = 11.5.sp, color = PricingPalette.VioletAccentText)
                                }
                            }
                        }
                    }
                }

                if (request.status == "payment_sent") {
                    Text(
                        text = "Completed payment? Enter your Transaction ID / UTR below to start 7-day activation:",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = PricingPalette.TextSecondary,
                        fontFamily = fontFamily,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = paymentProofInput,
                        onValueChange = { paymentProofInput = it; proofError = null },
                        placeholder = { Text("Transaction ID / UTR / Payment Reference *", fontSize = 12.sp, color = Color(0xFF7D7894)) },
                        singleLine = true,
                        colors = darkSheetTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!proofError.isNullOrBlank()) {
                        Text(
                            text = proofError.orEmpty(),
                            fontSize = 11.5.sp,
                            color = Color(0xFFEF4444),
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
                                proofError = "Enter a valid Transaction ID, UTR, or payment reference."
                                return@PrimarySheetButton
                            }
                            onSubmitPaymentProof(request.id, paymentProofInput.trim())
                        }
                    )
                }
            }
        }

        // 3. Payment Submitted 7-Day SLA Countdown Card
        if (request.status == "payment_submitted") {
            val targetMs = request.expectedActivationBy
                ?: ((request.paymentSubmittedAt ?: nowMs) + 7L * 24L * 60L * 60L * 1000L)
            val remainingMs = (targetMs - nowMs).coerceAtLeast(0L)
            val daysLeft = (remainingMs / (24L * 60L * 60L * 1000L)).toInt()
            val hoursLeft = ((remainingMs % (24L * 60L * 60L * 1000L)) / (60L * 60L * 1000L)).toInt()

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0x2206B6D4))
                    .border(1.dp, Color(0x6606B6D4), RoundedCornerShape(20.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Lucide.Clock, null, tint = Color(0xFF22D3EE), modifier = Modifier.size(18.dp))
                    Text(
                        text = "7-Day Activation Window Active",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PricingPalette.TextPrimary,
                        fontFamily = fontFamily
                    )
                }
                Text(
                    text = "Transaction Ref submitted: ${request.paymentProofRef ?: "Pending"}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF67E8F9),
                    fontFamily = fontFamily
                )
                Text(
                    text = if (remainingMs > 0L) {
                        "Estimated time remaining: $daysLeft day(s), $hoursLeft hour(s). Admin is verifying your payment and will activate your ${request.badgeLabel} badge shortly."
                    } else {
                        "SLA window reached — final admin activation is queued."
                    },
                    fontSize = 11.5.sp,
                    color = PricingPalette.TextSecondary,
                    lineHeight = 16.sp,
                    fontFamily = fontFamily
                )
            }
        }

        // 4. Celebratory Activated Card
        if (isActivated) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0x2410B981))
                    .border(1.dp, Color(0x6610B981), RoundedCornerShape(22.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    VerifiedBadge(size = 22.dp, tone = request.badgeTone, animated = true, showGlow = true)
                    Column {
                        Text(
                            text = "Welcome to Oscellion Pro!",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PricingPalette.TextPrimary,
                            fontFamily = fontFamily
                        )
                        Text(
                            text = "Your ${request.badgeLabel} badge and Pro benefits are now live.",
                            fontSize = 11.5.sp,
                            color = PricingPalette.TextSecondary,
                            fontFamily = fontFamily
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimarySheetButton(
                        text = "View My Profile",
                        fontFamily = fontFamily,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToProfile
                    )
                    OutlinedButton(
                        onClick = onStartNewRequest,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Text("Change Badge", fontSize = 12.sp, color = Color.White, fontFamily = fontFamily)
                    }
                }
            }
        }

        // 5. Visual 4-Stage Workflow Timeline (in OuterBezel + BulletTray aesthetic)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(PricingPalette.OuterBezelBg)
                .border(1.dp, PricingPalette.OuterBezelBorder, RoundedCornerShape(22.dp))
                .padding(6.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(17.dp))
                    .background(PricingPalette.BulletTrayBg)
                    .border(1.dp, Color.White.copy(alpha = 0.04f), RoundedCornerShape(17.dp))
                    .padding(15.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Verification Progress Timeline",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PricingPalette.TextPrimary,
                    fontFamily = fontFamily
                )

                ProgressStepRow(
                    stepNumber = 1,
                    title = "Form Submitted",
                    detail = if (request.submittedAt > 0L) "Submitted on ${formatTime.format(Date(request.submittedAt))} · ${request.contactEmail}" else "Form received",
                    done = statusIndex >= 0 && !isRejected,
                    active = statusIndex == 0 && !isRejected,
                    icon = Lucide.Send,
                    fontFamily = fontFamily
                )
                ProgressStepRow(
                    stepNumber = 2,
                    title = "Admin Review",
                    detail = if (request.reviewedAt != null && request.reviewedAt > 0L) "Reviewed on ${formatTime.format(Date(request.reviewedAt))}" else "Admin verifies profile & badge tier eligibility",
                    done = statusIndex >= 2 && !isRejected,
                    active = statusIndex == 1 && !isRejected,
                    icon = Lucide.ShieldCheck,
                    fontFamily = fontFamily
                )
                ProgressStepRow(
                    stepNumber = 3,
                    title = "Email & Payment QR Sent",
                    detail = when {
                        request.status == "payment_sent" -> "Check ${request.emailSentTo ?: request.contactEmail} or scan the QR above and confirm your Transaction ID"
                        request.paymentSentAt != null && request.paymentSentAt > 0L -> "Payment QR emailed on ${formatTime.format(Date(request.paymentSentAt))}"
                        else -> "Admin will send invoice details + scannable QR to ${request.contactEmail}"
                    },
                    done = statusIndex >= 3 && !isRejected,
                    active = statusIndex == 2 && !isRejected,
                    icon = Lucide.Mail,
                    fontFamily = fontFamily
                )
                ProgressStepRow(
                    stepNumber = 4,
                    title = "Badge & Pro Benefits Activated (Within 7 Days)",
                    detail = when {
                        isActivated && request.activatedAt != null -> "Activated on ${formatTime.format(Date(request.activatedAt))}"
                        request.status == "payment_submitted" -> "Payment proof submitted (${request.paymentProofRef}). Verification completes within 7 days."
                        else -> "After payment confirmation, your custom badge activates within 7 days"
                    },
                    done = statusIndex >= 4,
                    active = statusIndex == 3,
                    icon = Lucide.Sparkles,
                    fontFamily = fontFamily
                )

                if (isRejected) {
                    PrimarySheetButton(
                        text = "Start New Pro Application",
                        fontFamily = fontFamily,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onStartNewRequest
                    )
                }
            }
        }

        // 6. Request History Summary
        if (allRequests.size > 1) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(PricingPalette.SheetCardBg)
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(20.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Application History (${allRequests.size})",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PricingPalette.TextPrimary,
                    fontFamily = fontFamily
                )
                allRequests.drop(1).take(4).forEach { old ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VerifiedBadge(size = 15.dp, tone = old.badgeTone)
                            Text(
                                text = "${old.badgeLabel} ($${old.priceUsd})",
                                fontSize = 12.sp,
                                color = PricingPalette.TextSecondary,
                                fontFamily = fontFamily
                            )
                        }
                        Text(
                            text = old.status.replace("_", " ").uppercase(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PricingPalette.VioletAccentText,
                            fontFamily = fontFamily
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgressStepRow(
    stepNumber: Int,
    title: String,
    detail: String,
    done: Boolean,
    active: Boolean,
    icon: ImageVector,
    fontFamily: FontFamily
) {
    val accent = when {
        done -> Color(0xFF10B981)
        active -> PricingPalette.VioletBright
        else -> Color.White.copy(alpha = 0.22f)
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = if (done || active) 0.18f else 0.06f))
                .border(1.2.dp, accent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (done) {
                Icon(Lucide.Check, null, tint = accent, modifier = Modifier.size(15.dp))
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (active) accent else PricingPalette.TextMuted,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "$stepNumber. $title",
                fontSize = 12.5.sp,
                fontWeight = if (active || done) FontWeight.SemiBold else FontWeight.Normal,
                color = if (active || done) PricingPalette.TextPrimary else PricingPalette.TextSecondary,
                fontFamily = fontFamily
            )
            Text(
                text = detail,
                fontSize = 11.sp,
                color = PricingPalette.TextMuted,
                lineHeight = 15.sp,
                fontFamily = fontFamily
            )
        }
    }
}

// ============================================================================
// 8. FLOATING GLASS TOAST & FROSTED OBSIDIAN-VIOLET BOTTOM SHEETS
// ============================================================================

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
    onContinueToCheckout: () -> Unit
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
        SheetHeader(
            eyebrow = "21 VERIFIED EDITION COLORS",
            title = "Choose Your Verified Badge",
            fontFamily = fontFamily
        )

        // Live Identity Preview inside Sheet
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
                size = 46.dp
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
                    VerifiedBadge(
                        size = 17.dp,
                        tone = selectedBadge.key,
                        animated = true,
                        showGlow = true
                    )
                }
                Text(
                    text = "${selectedBadge.label} · ${selectedBadge.tier.label}",
                    color = PricingPalette.TextMuted,
                    fontSize = 11.sp,
                    fontFamily = fontFamily
                )
            }
            Text(
                text = if (useInrDisplay) "₹${selectedBadge.priceInr}" else "$${selectedBadge.priceUsd}",
                color = PricingPalette.VioletAccentText,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = fontFamily
            )
        }

        BadgeSheetGroup(
            title = "Luxury & Metallic ($24 – $29)",
            badges = luxuryBadges,
            selectedTone = selectedBadge.key,
            useInrDisplay = useInrDisplay,
            fontFamily = fontFamily,
            onSelect = onSelectBadge
        )
        BadgeSheetGroup(
            title = "Signature Studio Palette ($15)",
            badges = signatureBadges,
            selectedTone = selectedBadge.key,
            useInrDisplay = useInrDisplay,
            fontFamily = fontFamily,
            onSelect = onSelectBadge
        )
        BadgeSheetGroup(
            title = "Standard Verified ($9)",
            badges = standardBadges,
            selectedTone = selectedBadge.key,
            useInrDisplay = useInrDisplay,
            fontFamily = fontFamily,
            onSelect = onSelectBadge
        )

        PrimarySheetButton(
            text = "Continue with ${selectedBadge.label}",
            fontFamily = fontFamily,
            modifier = Modifier.fillMaxWidth(),
            onClick = onContinueToCheckout
        )
    }
}

@Composable
private fun BadgeSheetGroup(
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
                            .background(
                                if (isSelected) Color(0x336D45FF) else PricingPalette.SheetCardBg
                            )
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
                                text = if (useInrDisplay) "₹${badge.priceInr}" else "$${badge.priceUsd}",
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
private fun BenefitsSheetContent(
    profile: UserProfile?,
    displayName: String,
    selectedBadge: ProBadgePriceTier,
    useInrDisplay: Boolean,
    fontFamily: FontFamily,
    onToggleCurrency: (Boolean) -> Unit,
    onApplyNow: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SheetHeader(
            eyebrow = "OSCELLION PRO PASS",
            title = "Included Benefits & Pricing",
            fontFamily = fontFamily
        )

        // Currency Switcher Pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.45f))
                .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(50))
                .padding(4.dp)
        ) {
            listOf(false to "USD ($)", true to "INR (₹)").forEach { (isInr, label) ->
                val selected = useInrDisplay == isInr
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(if (selected) Color(0xFF6D45FF) else Color.Transparent)
                        .clickable { onToggleCurrency(isInr) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (selected) Color.White else Color(0xFFB8B3CC),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = fontFamily
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(PricingPalette.SheetCardBg)
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ProBenefitsList.forEach { benefit ->
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 5.dp)
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(PricingPalette.VioletAccentText)
                    )
                    Text(
                        text = benefit,
                        color = PricingPalette.TextSecondary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        fontFamily = fontFamily
                    )
                }
            }
        }

        if (profile?.verified == true) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x2210B981))
                    .border(1.dp, Color(0x4D10B981), RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VerifiedBadge(size = 15.dp, tone = profile.verifiedTone ?: "blue")
                Text(
                    text = "${displayName.ifBlank { "Your account" }} already holds (${profile.verifiedTone ?: "blue"}). You can upgrade badge colors anytime.",
                    color = Color(0xFF6EE7B7),
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    fontFamily = fontFamily
                )
            }
        }

        PrimarySheetButton(
            text = "Apply with ${selectedBadge.label}",
            fontFamily = fontFamily,
            modifier = Modifier.fillMaxWidth(),
            onClick = onApplyNow
        )
    }
}

@Composable
private fun TimelineOverviewSheetContent(
    selectedBadge: ProBadgePriceTier,
    hasExistingRequest: Boolean,
    fontFamily: FontFamily,
    onViewTracker: () -> Unit,
    onStartApplication: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SheetHeader(
            eyebrow = "7-DAY ACTIVATION WORKFLOW",
            title = "How Verification Works",
            fontFamily = fontFamily
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(PricingPalette.SheetCardBg)
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ProgressStepRow(
                stepNumber = 1,
                title = "Submit Verification Form",
                detail = "Pick any of the 21 verified badge colors and provide your creator details.",
                done = false,
                active = true,
                icon = Lucide.Send,
                fontFamily = fontFamily
            )
            ProgressStepRow(
                stepNumber = 2,
                title = "Admin Review & Email QR",
                detail = "Admin reviews your request and emails an invoice & scannable Payment QR.",
                done = false,
                active = false,
                icon = Lucide.Mail,
                fontFamily = fontFamily
            )
            ProgressStepRow(
                stepNumber = 3,
                title = "Activated Within 7 Days",
                detail = "Confirm your Transaction ID right inside Oscellion and go live within 7 days.",
                done = false,
                active = false,
                icon = Lucide.Sparkles,
                fontFamily = fontFamily
            )
        }

        if (hasExistingRequest) {
            PrimarySheetButton(
                text = "Open Live Application Tracker",
                fontFamily = fontFamily,
                modifier = Modifier.fillMaxWidth(),
                onClick = onViewTracker
            )
        } else {
            PrimarySheetButton(
                text = "Apply for ${selectedBadge.label}",
                fontFamily = fontFamily,
                modifier = Modifier.fillMaxWidth(),
                onClick = onStartApplication
            )
        }
    }
}

@Composable
private fun CheckoutApplicationSheetContent(
    selectedBadge: ProBadgePriceTier,
    useInrDisplay: Boolean,
    fullName: String,
    onFullNameChange: (String) -> Unit,
    contactEmail: String,
    onContactEmailChange: (String) -> Unit,
    category: String,
    onCategoryChange: (String) -> Unit,
    portfolioUrl: String,
    onPortfolioUrlChange: (String) -> Unit,
    reason: String,
    onReasonChange: (String) -> Unit,
    isSubmitting: Boolean,
    errorMsg: String?,
    fontFamily: FontFamily,
    onToggleCurrency: (Boolean) -> Unit,
    onSubmit: () -> Unit
) {
    val quickCategories = remember {
        listOf("Creator", "Designer", "Developer", "Artist", "Studio", "Public Figure", "Educator")
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        SheetHeader(
            eyebrow = "OSCELLION PRO APPLICATION",
            title = "Request ${selectedBadge.label}",
            fontFamily = fontFamily
        )

        // Currency Toggle Pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.45f))
                .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(50))
                .padding(4.dp)
        ) {
            listOf(false to "USD ($)", true to "INR (₹)").forEach { (isInr, label) ->
                val selected = useInrDisplay == isInr
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(if (selected) Color(0xFF6D45FF) else Color.Transparent)
                        .clickable { onToggleCurrency(isInr) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (selected) Color.White else Color(0xFFB8B3CC),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = fontFamily
                    )
                }
            }
        }

        // Checkout Summary Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(PricingPalette.SheetCardBg)
                .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                .padding(13.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                VerifiedBadge(size = 20.dp, tone = selectedBadge.key, animated = true, showGlow = true)
                Column {
                    Text(
                        text = "${selectedBadge.label} (${selectedBadge.tier.label})",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = fontFamily
                    )
                    Text(
                        text = "Payment QR emailed after admin review",
                        color = Color(0xFF9D98B3),
                        fontSize = 10.5.sp,
                        fontFamily = fontFamily
                    )
                }
            }
            Text(
                text = if (useInrDisplay) "₹${selectedBadge.priceInr}" else "$${selectedBadge.priceUsd}",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = fontFamily
            )
        }

        OutlinedTextField(
            value = fullName,
            onValueChange = onFullNameChange,
            placeholder = { Text("Full Name / Brand Name *", fontSize = 12.sp, color = Color(0xFF7D7894)) },
            singleLine = true,
            colors = darkSheetTextFieldColors(),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = contactEmail,
            onValueChange = onContactEmailChange,
            placeholder = { Text("Email Address (Payment QR sent here) *", fontSize = 12.sp, color = Color(0xFF7D7894)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            colors = darkSheetTextFieldColors(),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            quickCategories.forEach { cat ->
                val active = category.equals(cat, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (active) PricingPalette.VioletCore else Color.White.copy(alpha = 0.07f))
                        .border(
                            width = 0.8.dp,
                            color = if (active) PricingPalette.VioletBright else Color.White.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(50)
                        )
                        .clickable { onCategoryChange(cat) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = cat,
                        color = if (active) Color.White else Color(0xFFBDB8D2),
                        fontSize = 11.sp,
                        fontFamily = fontFamily
                    )
                }
            }
        }

        OutlinedTextField(
            value = portfolioUrl,
            onValueChange = onPortfolioUrlChange,
            placeholder = { Text("Website / Portfolio / Social Link (Optional)", fontSize = 12.sp, color = Color(0xFF7D7894)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            colors = darkSheetTextFieldColors(),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = reason,
            onValueChange = onReasonChange,
            placeholder = { Text("Note for Admin Reviewer (Optional)", fontSize = 12.sp, color = Color(0xFF7D7894)) },
            minLines = 2,
            maxLines = 3,
            colors = darkSheetTextFieldColors(),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        if (!errorMsg.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x26EF4444))
                    .padding(10.dp)
            ) {
                Text(
                    text = errorMsg,
                    color = Color(0xFFFCA5A5),
                    fontSize = 11.5.sp,
                    fontFamily = fontFamily
                )
            }
        }

        PrimarySheetButton(
            text = if (isSubmitting) "Submitting..." else "Submit Pro Request · ${if (useInrDisplay) "₹${selectedBadge.priceInr}" else "$${selectedBadge.priceUsd}"}",
            fontFamily = fontFamily,
            enabled = !isSubmitting,
            isLoading = isSubmitting,
            modifier = Modifier.fillMaxWidth(),
            onClick = onSubmit
        )
    }
}

@Composable
private fun CustomRequestSheetContent(
    selectedBadge: ProBadgePriceTier,
    defaultEmail: String,
    isSubmitting: Boolean,
    errorMsg: String?,
    fontFamily: FontFamily,
    onSubmit: (String, String, String) -> Unit
) {
    var teamName by remember { mutableStateOf("") }
    var email by remember(defaultEmail) { mutableStateOf(defaultEmail) }
    var notes by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SheetHeader(
            eyebrow = "TAILORED STUDIO",
            title = "Custom Request",
            fontFamily = fontFamily
        )

        OutlinedTextField(
            value = teamName,
            onValueChange = { teamName = it },
            placeholder = { Text("Company, creator, or studio name *", fontSize = 12.sp, color = Color(0xFF7D7894)) },
            singleLine = true,
            colors = darkSheetTextFieldColors(),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            placeholder = { Text("Contact email address *", fontSize = 12.sp, color = Color(0xFF7D7894)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            colors = darkSheetTextFieldColors(),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            placeholder = { Text("Describe your studio badge or custom team verification needs...", fontSize = 12.sp, color = Color(0xFF7D7894)) },
            minLines = 3,
            colors = darkSheetTextFieldColors(),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        if (!errorMsg.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x26EF4444))
                    .padding(10.dp)
            ) {
                Text(
                    text = errorMsg,
                    color = Color(0xFFFCA5A5),
                    fontSize = 11.5.sp,
                    fontFamily = fontFamily
                )
            }
        }

        PrimarySheetButton(
            text = if (isSubmitting) "Sending..." else "Send Custom Request (${selectedBadge.label})",
            fontFamily = fontFamily,
            enabled = !isSubmitting,
            isLoading = isSubmitting,
            modifier = Modifier.fillMaxWidth(),
            onClick = { onSubmit(teamName, email, notes) }
        )
    }
}

@Composable
private fun SheetHeader(eyebrow: String, title: String, fontFamily: FontFamily) {
    Column {
        Text(
            text = eyebrow,
            color = PricingPalette.VioletAccentText,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.8.sp,
            fontFamily = fontFamily
        )
        Text(
            text = title,
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = fontFamily
        )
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
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(50),
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent
        ),
        modifier = modifier.height(44.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(PricingPalette.VioletBright, PricingPalette.VioletCore)
                    ),
                    shape = RoundedCornerShape(50)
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

@Composable
private fun darkSheetTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedContainerColor = Color.Black.copy(alpha = 0.45f),
    unfocusedContainerColor = Color.Black.copy(alpha = 0.45f),
    focusedBorderColor = PricingPalette.VioletBright,
    unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
    cursorColor = PricingPalette.VioletBright
)
