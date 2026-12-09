package com.chroma.studio.ui.screens
import com.chroma.studio.ui.components.ProfileCropTarget
import com.chroma.studio.ui.components.ProfileMediaEditorModal


import android.Manifest
import android.content.Context
import android.location.Geocoder
import android.location.LocationManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chroma.studio.ui.components.IosAvatarView
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import coil.compose.rememberAsyncImagePainter
import com.chroma.studio.data.SupabaseClient
import com.chroma.studio.model.DiscoverPost
import com.chroma.studio.model.UserProfile
import com.chroma.studio.ui.components.*
import com.chroma.studio.ui.theme.LocalOscellionColors
import com.composables.icons.lucide.*
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.launch
import java.io.File
import java.util.*


@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ProfileIdentityScreen(
    profile: UserProfile,
    works: List<DiscoverPost> = emptyList(),
    onSave: suspend (UserProfile) -> Result<Unit>,
    onBack: () -> Unit
) {
    val colors = LocalOscellionColors.current
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isDark = colors.isDark


    // Form states
    var displayName by remember { mutableStateOf(profile.displayName) }
    var username by remember { mutableStateOf(profile.username) }
    var avatarUrl by remember { mutableStateOf(profile.avatarUrl) }
    var bio by remember { mutableStateOf(profile.bio) }
    var role by remember { mutableStateOf(profile.role.ifBlank { "Creator" }) }
    var dob by remember { mutableStateOf(profile.dateOfBirthAsLong ?: profile.dob) }
    var gender by remember { mutableStateOf(profile.gender.ifBlank { "Prefer not to say" }) }
    
    var contentTags by remember { mutableStateOf(profile.contentTags.toList()) }
    var dataVisibility by remember { mutableStateOf(profile.dataVisibility.toMutableMap()) }
    var isPrivateAccount by remember { mutableStateOf(profile.isPrivateAccount) }


    var officeLocation by remember { mutableStateOf(profile.officeLocation.ifBlank { "Remotely" }) }
    var homeLocation by remember { mutableStateOf(profile.homeLocation) }
    var countryLocation by remember { mutableStateOf(profile.countryLocation.ifBlank { "United States" }) }


    var github by remember { mutableStateOf(profile.socialLinks["github"] ?: "") }
    var instagram by remember { mutableStateOf(profile.socialLinks["instagram"] ?: "") }
    var website by remember { mutableStateOf(profile.socialLinks["website"] ?: "") }
    var websiteCta by remember { mutableStateOf(profile.socialLinks["website_cta"] ?: "Open") }


    var selectedBannerWorkId by remember { mutableStateOf(profile.bannerWorkId) }
    var bannerUrl by remember { mutableStateOf(profile.bannerUrl.takeIf { it.isNotBlank() } ?: "preset:wave_6") }


    // Navigation and Upload states
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var isSaving by remember { mutableStateOf(false) }
    var showRemoveBannerConfirm by remember { mutableStateOf(false) }


    var selectedBannerUri by remember { mutableStateOf<Uri?>(null) }
    var isUploadingBanner by remember { mutableStateOf(false) }
    var selectedAvatarUri by remember { mutableStateOf<Uri?>(null) }
    var isUploadingAvatar by remember { mutableStateOf(false) }
    var showAvatarDialog by remember { mutableStateOf(false) }
    var cameraImageUri by remember { mutableStateOf<Uri?>(null) }


    // Generic Modal Sheet State
    var activePickerSheet by remember { mutableStateOf<PickerSheetConfig?>(null) }


    val isUsernameValid = remember(username) {
        val clean = username.trim().lowercase()
        clean.length in 3..30 && clean.matches(Regex("^[a-z0-9._]+$"))
    }


    val isDisplayNameValid = remember(displayName) {
        displayName.trim().isNotBlank() && displayName.trim().length <= 50
    }


    // Save Execution with Verification
    fun handleSave() {
        if (isSaving) return


        val cleanName = displayName.trim()
        val cleanUser = username.trim().lowercase()


        if (cleanName.isBlank()) {
            Toast.makeText(context, "Display name cannot be empty", Toast.LENGTH_SHORT).show()
            return
        }


        if (cleanUser.length < 3 || cleanUser.length > 30) {
            Toast.makeText(context, "Username must be between 3 and 30 characters", Toast.LENGTH_SHORT).show()
            return
        }


        if (!cleanUser.matches(Regex("^[a-z0-9._]+$"))) {
            Toast.makeText(context, "Username can only contain lowercase letters, numbers, periods, and underscores", Toast.LENGTH_SHORT).show()
            return
        }


        if (isUploadingAvatar || isUploadingBanner) {
            Toast.makeText(context, "Please wait for media upload to finish", Toast.LENGTH_SHORT).show()
            return
        }


        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)


        coroutineScope.launch {
            isSaving = true
            val newSocialLinks = mutableMapOf<String, String>()
            profile.socialLinks["phone"]?.takeIf { it.isNotBlank() }?.let { newSocialLinks["phone"] = it }
            if (github.isNotBlank()) newSocialLinks["github"] = github.trim()
            if (instagram.isNotBlank()) newSocialLinks["instagram"] = instagram.trim()
            if (website.isNotBlank()) {
                newSocialLinks["website"] = website.trim()
                val cta = websiteCta.trim()
                if (cta.isNotBlank()) newSocialLinks["website_cta"] = cta
            }


            val updated = profile.copy(
                displayName = cleanName,
                username = cleanUser,
                avatarUrl = avatarUrl.trim(),
                bannerUrl = bannerUrl.trim(),
                bio = bio.trim(),
                role = role.trim(),
                dob = dob,
                dateOfBirth = dob,
                gender = gender,
                contentTags = contentTags,
                dataVisibility = dataVisibility,
                socialLinks = newSocialLinks,
                bannerWorkId = selectedBannerWorkId,
                location = homeLocation.trim().ifBlank { countryLocation.trim() },
                officeLocation = officeLocation.trim(),
                homeLocation = homeLocation.trim(),
                countryLocation = countryLocation.trim(),
                isPrivateAccount = isPrivateAccount
            )


            val result = onSave(updated)
            isSaving = false


            if (result.isSuccess) {
                com.chroma.studio.data.SavedAccountManager.saveFromProfile(
                    context,
                    updated,
                    com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.email
                )
                Toast.makeText(context, "Profile updated successfully", Toast.LENGTH_SHORT).show()
                onBack()
            } else {
                val err = result.exceptionOrNull()?.localizedMessage ?: "Failed to save profile changes"
                Toast.makeText(context, err, Toast.LENGTH_LONG).show()
            }
        }
    }


    // Banner and Avatar Upload Launchers (Powered by Supabase Storage with Cache-Busting & Multi-Bucket Resolution)
    var pendingEditorUri by remember { mutableStateOf<Uri?>(null) }
    var pendingEditorTarget by remember { mutableStateOf(ProfileCropTarget.AVATAR) }

    val bannerGalleryLauncher = com.chroma.studio.ui.components.rememberOscellionMediaPicker(
        title = "Choose Cover Banner",
        mediaFilter = com.chroma.studio.ui.components.GalleryMediaTypeFilter.PHOTOS,
        showAlbumsTab = true
    ) { uri ->
        pendingEditorUri = uri
        pendingEditorTarget = ProfileCropTarget.BANNER
    }

    val galleryLauncher = com.chroma.studio.ui.components.rememberOscellionMediaPicker(
        title = "Choose Profile Photo",
        mediaFilter = com.chroma.studio.ui.components.GalleryMediaTypeFilter.PHOTOS,
        showAlbumsTab = true
    ) { uri ->
        pendingEditorUri = uri
        pendingEditorTarget = ProfileCropTarget.AVATAR
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success && cameraImageUri != null) {
            pendingEditorUri = cameraImageUri
            pendingEditorTarget = ProfileCropTarget.AVATAR
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        if (isGranted) {
            try {
                val tmpFile = File(context.cacheDir, "avatar_profile_tmp.jpg")
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", tmpFile)
                cameraImageUri = uri
                cameraLauncher.launch(uri)
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to launch camera: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, "Camera permission required to capture photos", Toast.LENGTH_SHORT).show()
        }
    }


    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            try {
                val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
                val isGpsEnabled = locationManager?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true
                val isNetworkEnabled = locationManager?.isProviderEnabled(LocationManager.NETWORK_PROVIDER) == true


                if (isGpsEnabled || isNetworkEnabled) {
                    val provider = if (isGpsEnabled) LocationManager.GPS_PROVIDER else LocationManager.NETWORK_PROVIDER
                    @Suppress("MissingPermission")
                    val location = locationManager?.getLastKnownLocation(provider)
                    if (location != null) {
                        val geocoder = Geocoder(context, Locale.getDefault())
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                            geocoder.getFromLocation(location.latitude, location.longitude, 1) { addresses ->
                                val address = addresses.firstOrNull()
                                if (address != null) {
                                    countryLocation = address.countryName ?: countryLocation
                                    if (homeLocation.isBlank()) {
                                        homeLocation = address.locality ?: address.subAdminArea ?: ""
                                    }
                                    Toast.makeText(context, "Location updated from GPS", Toast.LENGTH_SHORT).show()
                                }
                            }
                        } else {
                            @Suppress("DEPRECATION")
                            val addresses = geocoder.getFromLocation(location.latitude, location.longitude, 1)
                            val address = addresses?.firstOrNull()
                            if (address != null) {
                                countryLocation = address.countryName ?: countryLocation
                                if (homeLocation.isBlank()) {
                                    homeLocation = address.locality ?: address.subAdminArea ?: ""
                                }
                                Toast.makeText(context, "Location updated from GPS", Toast.LENGTH_SHORT).show()
                            }
                        }
                    } else {
                        Toast.makeText(context, "Unable to get current location coordinate", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }


    var showCustomCalendar by remember { mutableStateOf(false) }

    val pageBg = if (isDark) Color(0xFF000000) else Color(0xFFF2F2F7)


    Scaffold(
        containerColor = pageBg,
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            // Authentic iOS Top Navigation Bar with Frosted Glass
            Surface(
                color = if (isDark) Color(0xFF161618).copy(alpha = 0.88f) else Color.White.copy(alpha = 0.88f),
                shadowElevation = 0.5.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Cancel / Back Button
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onBack() }
                                .padding(horizontal = 4.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Lucide.ChevronLeft,
                                contentDescription = "Cancel",
                                tint = Color(0xFF0A84FF),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(
                                text = "Cancel",
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFF0A84FF)
                            )
                        }


                        // Title & Subtitle Center
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Edit Profile",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textMain
                            )
                            Text(
                                text = "Identity & Settings",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFF8E8E93)
                            )
                        }


                        // Top Save Quick Action
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = !isSaving && isDisplayNameValid && isUsernameValid) {
                                    handleSave()
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = Color(0xFF0A84FF)
                                )
                            } else {
                                Text(
                                    text = "Done",
                                    fontSize = 16.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDisplayNameValid && isUsernameValid) Color(0xFF0A84FF) else Color(0xFF8E8E93).copy(alpha = 0.5f)
                                )
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            // Floating Frosted Save Changes Bar
            Surface(
                color = if (isDark) Color(0xFF141820).copy(alpha = 0.96f) else Color.White.copy(alpha = 0.96f),
                shadowElevation = 10.dp,
                border = BorderStroke(
                    0.5.dp,
                    if (isDark) Color.White.copy(alpha = 0.08f) else Color(0x14070B18)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    ChromaPillButton(
                        onClick = { handleSave() },
                        variant = ChromaPillVariant.Blue,
                        height = 48.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.2.dp,
                                color = Color.White
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Saving Profile...",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        } else {
                            Icon(
                                imageVector = Lucide.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Save Changes",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .imeNestedScroll()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ── 1. SIGNATURE HERO IDENTITY SHOWCASE CARD ────────────────────────
            val showcaseShape = RoundedCornerShape(24.dp)
            val isGoldenUser = profile.verified || profile.isPro
            val hasCustomOrPresetBanner = selectedBannerUri != null ||
                (bannerUrl.isNotBlank() &&
                    !bannerUrl.contains("midnight_glow", ignoreCase = true) &&
                    !bannerUrl.contains("default_banner", ignoreCase = true))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 10.dp,
                        shape = showcaseShape,
                        ambientColor = Color(0x140A183E),
                        spotColor = Color(0x140A183E)
                    )
                    .clip(showcaseShape)
                    .background(OscellionProfilePalette.elevatedCard(isDark))
                    .border(
                        0.75.dp,
                        if (isDark) Color.White.copy(alpha = 0.10f) else OscellionProfilePalette.borderLight(isDark),
                        showcaseShape
                    )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Cover Banner with Liquid-Wave fallback & frosted "Edit Cover" control
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(132.dp)
                    ) {
                        val bannerRes = remember(bannerUrl) {
                            if (bannerUrl.isNotBlank() && bannerUrl.startsWith("preset:")) {
                                getBannerPresetDrawableRes(bannerUrl)
                            } else null
                        }

                        when {
                            selectedBannerUri != null -> {
                                Image(
                                    painter = rememberAsyncImagePainter(selectedBannerUri),
                                    contentDescription = "Cover Banner",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            bannerRes != null && hasCustomOrPresetBanner -> {
                                Image(
                                    painter = painterResource(id = bannerRes),
                                    contentDescription = "Cover Banner",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            hasCustomOrPresetBanner -> {
                                AsyncImage(
                                    model = bannerUrl,
                                    contentDescription = "Cover Banner",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            else -> {
                                LiquidWaveBannerCanvas(
                                    isDark = isDark,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        // Subtle vignette when custom image banner is used
                        if (hasCustomOrPresetBanner) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Black.copy(alpha = 0.25f),
                                                Color.Transparent,
                                                Color.Black.copy(alpha = 0.38f)
                                            )
                                        )
                                    )
                            )
                        }

                        // Banner upload indicator
                        if (isUploadingBanner) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.45f)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    strokeWidth = 2.5.dp,
                                    color = Color.White
                                )
                            }
                        }

                        // "Edit Cover" frosted glass pill button in top right
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                                .clip(CircleShape)
                                .background(
                                    if (hasCustomOrPresetBanner || isDark) Color(0x99121722)
                                    else OscellionProfilePalette.topIconBg(isDark)
                                )
                                .border(
                                    0.75.dp,
                                    if (hasCustomOrPresetBanner || isDark) Color.White.copy(alpha = 0.28f)
                                    else OscellionProfilePalette.topIconBorder(isDark),
                                    CircleShape
                                )
                                .clickable {
                                    selectedTabIndex = 1 // Switch to Media tab
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            val coverChipInk = if (hasCustomOrPresetBanner || isDark) Color.White else OscellionProfilePalette.inkPrimary(isDark)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(Lucide.Image, null, tint = coverChipInk, modifier = Modifier.size(13.dp))
                                Text(
                                    text = "Edit Cover",
                                    color = coverChipInk,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // User Identity Details Area (matches main Profile hierarchy: Name + Verified + Role Capsule)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Spacer accommodating the overhanging 86dp floating avatar
                        Spacer(Modifier.width(98.dp))

                        // User Identity Text Column
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = displayName.ifBlank { "Your Name" },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    lineHeight = 22.sp,
                                    color = OscellionProfilePalette.inkPrimary(isDark),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = ProfileTightTextStyle,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (profile.verified) {
                                    VerifiedBadge(
                                        size = 17.dp,
                                        tone = profile.verifiedTone,
                                        userId = profile.uid,
                                        animated = true
                                    )
                                }
                                val displayRole = role.ifBlank { "Creator" }
                                Box(
                                    modifier = Modifier.clickable {
                                        if (!com.chroma.studio.data.isPrivilegedAccountRole(profile.role)) {
                                            activePickerSheet = PickerSheetConfig(
                                                title = "Select Professional Role",
                                                options = CREATOR_ROLE_OPTIONS,
                                                selected = role,
                                                onSelect = { role = it }
                                            )
                                        } else {
                                            Toast.makeText(context, "${profile.role} role is verified by Oscellion Console", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                ) {
                                    OscellionRoleCapsuleBadge(
                                        role = displayRole,
                                        isDark = isDark
                                    )
                                }
                            }

                            Text(
                                text = "@${username.ifBlank { "handle" }}",
                                fontSize = 13.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.Medium,
                                color = OscellionProfilePalette.inkMuted(isDark),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = ProfileTightTextStyle
                            )

                            val cleanBioPreview = bio.trim()
                            if (cleanBioPreview.isNotEmpty()) {
                                Text(
                                    text = cleanBioPreview,
                                    fontSize = 12.sp,
                                    lineHeight = 15.sp,
                                    color = OscellionProfilePalette.subInk(isDark),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Floating Overlapping Avatar: 1:1 circular with Pro/Verified Golden Ring & crisp camera badge
                val ringBrush = remember(isGoldenUser, isDark) {
                    if (isGoldenUser) {
                        Brush.sweepGradient(
                            listOf(
                                OscellionProfilePalette.GoldTop,
                                OscellionProfilePalette.GoldShimmer,
                                OscellionProfilePalette.GoldMid,
                                OscellionProfilePalette.GoldDeep,
                                OscellionProfilePalette.GoldTop
                            )
                        )
                    } else {
                        Brush.linearGradient(
                            listOf(OscellionProfilePalette.ringInactive(isDark), OscellionProfilePalette.ringInactive(isDark))
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .padding(start = 16.dp, top = 86.dp)
                        .requiredSize(88.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .requiredSize(88.dp)
                            .shadow(8.dp, CircleShape, spotColor = Color.Black.copy(alpha = 0.24f))
                            .clip(CircleShape)
                            .background(ringBrush)
                            .padding(2.8.dp)
                            .clip(CircleShape)
                            .background(OscellionProfilePalette.elevatedCard(isDark))
                            .padding(2.8.dp)
                            .clip(CircleShape)
                            .clickable { showAvatarDialog = true },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selectedAvatarUri != null) {
                            AsyncImage(selectedAvatarUri, null, Modifier.fillMaxSize().clip(CircleShape), contentScale = ContentScale.Crop)
                        } else {
                            IosAvatarView(
                                name = displayName,
                                avatarUrl = avatarUrl,
                                size = 76.dp,
                                gender = gender,
                                modifier = Modifier.fillMaxSize().clip(CircleShape)
                            )
                        }

                        if (isUploadingAvatar) {
                            Box(
                                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f)),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = Color.White)
                            }
                        }
                    }

                    // Anchored Camera Action Badge
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 2.dp, y = 2.dp)
                            .size(27.dp)
                            .shadow(3.dp, CircleShape)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(OscellionProfilePalette.BlueBright, OscellionProfilePalette.BlueDeep),
                                    start = Offset.Zero,
                                    end = Offset.Infinite
                                )
                            )
                            .border(2.dp, OscellionProfilePalette.elevatedCard(isDark), CircleShape)
                            .clickable { showAvatarDialog = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Lucide.Camera,
                            contentDescription = "Change Avatar",
                            tint = Color.White,
                            modifier = Modifier.size(12.5.dp)
                        )
                    }
                }
            }


            // ── 2. APPLE SEGMENTED PILL TAB SWITCHER ─────────────────────────
            val tabs = listOf(
                "Profile" to Lucide.User,
                "Media" to Lucide.Image,
                "Interests" to Lucide.Tag,
                "Privacy" to Lucide.Lock
            )


            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Color(0xFF1A202E) else Color(0xFFE7ECF5))
                    .border(
                        0.5.dp,
                        if (isDark) Color.White.copy(alpha = 0.06f) else Color(0x14070B18),
                        CircleShape
                    )
                    .padding(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    tabs.forEachIndexed { index, (title, icon) ->
                        val isSelected = selectedTabIndex == index
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .shadow(
                                    elevation = if (isSelected) 3.dp else 0.dp,
                                    shape = CircleShape,
                                    ambientColor = Color(0x1F070B18),
                                    spotColor = Color(0x1F070B18)
                                )
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) {
                                        if (isDark) Color(0xFF283247) else Color.White
                                    } else Color.Transparent
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedTabIndex = index
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 4.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (isSelected) OscellionProfilePalette.BlueAccent else OscellionProfilePalette.inkMuted(isDark),
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = title,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isSelected) OscellionProfilePalette.inkPrimary(isDark) else OscellionProfilePalette.subInk(isDark),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }


            // ── 3. DYNAMIC CONTENT PANELS ────────────────────────────────────
            when (selectedTabIndex) {
                0 -> {
                    // TAB 0: PROFILE (PUBLIC IDENTITY, PERSONAL INFO, LOCATION, SOCIALS)
                    
                    // A. Public Identity
                    AppleSettingsGroup(header = "Public Identity") {
                        AppleSettingsTextFieldRow(
                            icon = Lucide.User,
                            label = "Display Name",
                            value = displayName,
                            onValueChange = { displayName = it },
                            placeholder = "Enter your display name",
                            maxLength = 50,
                            isError = displayName.trim().isBlank(),
                            errorMessage = if (displayName.trim().isBlank()) "Name cannot be empty" else null
                        )


                        AppleSettingsTextFieldRow(
                            icon = Lucide.AtSign,
                            label = "Username Handle",
                            value = username,
                            onValueChange = { username = it.trim().lowercase() },
                            placeholder = "handle",
                            prefix = "@",
                            maxLength = 30,
                            isError = !isUsernameValid,
                            errorMessage = if (!isUsernameValid) "Use 3-30 letters, numbers, periods, or underscores" else null,
                            trailingContent = {
                                if (isUsernameValid) {
                                    Icon(
                                        imageVector = Lucide.Check,
                                        contentDescription = "Valid",
                                        tint = Color(0xFF34C759),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        )


                        AppleSettingsTextFieldRow(
                            icon = Lucide.AlignLeft,
                            label = "Bio / Status",
                            value = bio,
                            onValueChange = { bio = it },
                            placeholder = "Tell the world what you create and explore...",
                            maxLength = 150,
                            singleLine = false,
                            maxLines = 4
                        )


                        val roleRowIcon = when {
                            com.chroma.studio.data.isPrivilegedAccountRole(role) -> Lucide.ShieldCheck
                            role.contains("developer", ignoreCase = true) -> Lucide.Code
                            role.contains("design", ignoreCase = true) -> Lucide.Palette
                            role.contains("photo", ignoreCase = true) -> Lucide.Camera
                            role.contains("video", ignoreCase = true) -> Lucide.Video
                            else -> Lucide.Sparkles
                        }
                        AppleSettingNavRow(
                            icon = roleRowIcon,
                            title = if (com.chroma.studio.data.isPrivilegedAccountRole(profile.role)) "Staff Role" else "Professional Role",
                            valueText = role,
                            onClick = {
                                if (com.chroma.studio.data.isPrivilegedAccountRole(profile.role)) {
                                    Toast.makeText(context, "${profile.role} role is managed by Oscellion Console", Toast.LENGTH_SHORT).show()
                                } else {
                                    activePickerSheet = PickerSheetConfig(
                                        title = "Select Professional Role",
                                        options = CREATOR_ROLE_OPTIONS,
                                        selected = role,
                                        onSelect = { role = it }
                                    )
                                }
                            }
                        )
                    }


                    // B. Personal Information
                    AppleSettingsGroup(header = "Personal Information") {
                        val formattedDob = remember(dob) {
                            if (dob != null && dob != 0L) {
                                android.text.format.DateFormat.format("dd MMM yyyy", Date(dob!!)).toString()
                            } else {
                                "Set Date"
                            }
                        }


                        AppleSettingNavRow(
                            icon = Lucide.Calendar,
                            title = "Date of Birth",
                            valueText = formattedDob,
                            onClick = { showCustomCalendar = true }
                        )

                        AppleSettingDivider()


                        AppleSettingNavRow(
                            icon = Lucide.Users,
                            title = "Gender",
                            valueText = gender,
                            onClick = {
                                activePickerSheet = PickerSheetConfig(
                                    title = "Select Gender",
                                    options = listOf("Male", "Female", "Non-Binary", "Prefer not to say"),
                                    selected = gender,
                                    onSelect = { gender = it }
                                )
                            }
                        )
                    }


                    // C. Location & Workplace
                    AppleSettingsGroup(
                        header = "Location & Workplace",
                        footer = "Auto-detect retrieves your current city and country using high-accuracy GPS geocoding."
                    ) {
                        AppleSettingNavRow(
                            icon = Lucide.Building,
                            title = "Work Setup",
                            valueText = officeLocation,
                            onClick = {
                                activePickerSheet = PickerSheetConfig(
                                    title = "Select Work Setup",
                                    options = listOf("Remotely", "Hybrid", "On-site", "Studio"),
                                    selected = officeLocation,
                                    onSelect = { officeLocation = it }
                                )
                            }
                        )

                        AppleSettingDivider()


                        AppleSettingsTextFieldRow(
                            icon = Lucide.House,
                            label = "City / Region",
                            value = homeLocation,
                            onValueChange = { homeLocation = it },
                            placeholder = "e.g. San Francisco, California"
                        )


                        AppleSettingNavRow(
                            icon = Lucide.Globe,
                            title = "Country",
                            valueText = countryLocation,
                            onClick = {
                                activePickerSheet = PickerSheetConfig(
                                    title = "Select Country",
                                    options = listOf("United States", "India", "United Kingdom", "Canada", "Australia", "Germany", "France", "Japan", "Singapore", "Brazil", "Other"),
                                    selected = countryLocation,
                                    onSelect = { countryLocation = it }
                                )
                            }
                        )

                        AppleSettingDivider()


                        // 1-Tap Auto Detect Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    locationPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                                .padding(horizontal = 16.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Icon(Lucide.Navigation, null, tint = Color(0xFF0A84FF), modifier = Modifier.size(18.dp))
                                Text("Auto-detect Current Location", fontSize = 15.sp, color = Color(0xFF0A84FF), fontWeight = FontWeight.Medium)
                            }
                            Icon(Lucide.ChevronRight, null, tint = Color(0xFFC7C7CC), modifier = Modifier.size(15.dp))
                        }
                    }


                    // D. Social Handles & Links
                    AppleSettingsGroup(header = "Online Profiles & Socials") {
                        AppleSettingsTextFieldRow(
                            icon = Lucide.Github,
                            label = "GitHub",
                            value = github,
                            onValueChange = { github = it },
                            placeholder = "username",
                            prefix = "github.com/"
                        )


                        AppleSettingsTextFieldRow(
                            icon = Lucide.Instagram,
                            label = "Instagram",
                            value = instagram,
                            onValueChange = { instagram = it },
                            placeholder = "username",
                            prefix = "@"
                        )


                        AppleSettingsTextFieldRow(
                            icon = Lucide.Link,
                            label = "Portfolio / Website",
                            value = website,
                            onValueChange = { website = it },
                            placeholder = "https://yourportfolio.com"
                        )

                        if (website.isNotBlank()) {
                            AppleSettingsTextFieldRow(
                                icon = Lucide.ExternalLink,
                                label = "Website Button Label",
                                value = websiteCta,
                                onValueChange = { websiteCta = it },
                                placeholder = "Open, Hire, Visit..."
                            )

                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(listOf("Open", "Visit", "Hire", "Portfolio", "Shop", "Book")) { preset ->
                                    val isSelected = websiteCta.equals(preset, ignoreCase = true)
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (isSelected) Color(0xFF007AFF).copy(alpha = 0.14f)
                                                else if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
                                            )
                                            .border(
                                                0.5.dp,
                                                if (isSelected) Color(0xFF007AFF).copy(alpha = 0.4f) else Color.Transparent,
                                                RoundedCornerShape(8.dp)
                                            )
                                            .clickable { websiteCta = preset }
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = preset,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (isSelected) Color(0xFF007AFF) else colors.textMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }


                1 -> {
                    // TAB 1: MEDIA (COVER BANNERS & 3D AVATARS)


                    // A. Cover Banner Management
                    AppleSettingsGroup(
                        header = "Cover Banner Presets",
                        footer = "Select from handcrafted dynamic wave graphics or upload a personalized cover image."
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Banner Actions
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ChromaPillButton(
                                    onClick = { bannerGalleryLauncher.launch("image/*") },
                                    variant = ChromaPillVariant.Blue,
                                    height = 38.dp,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Lucide.Upload, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Upload Custom", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                }


                                ChromaPillButton(
                                    onClick = { showRemoveBannerConfirm = true },
                                    variant = ChromaPillVariant.Secondary,
                                    height = 38.dp,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Lucide.Trash2, null, tint = Color(0xFFFF3B30), modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Remove Banner", color = Color(0xFFFF3B30), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }

                            if (showRemoveBannerConfirm) {
                                IosAlertDialog(
                                    title = "Remove Cover Banner?",
                                    message = "Are you sure you want to remove your profile cover banner?",
                                    confirmText = "Remove",
                                    isDestructive = true,
                                    onConfirm = {
                                        showRemoveBannerConfirm = false
                                        bannerUrl = ""
                                        selectedBannerUri = null
                                        Toast.makeText(context, "Cover banner removed", Toast.LENGTH_SHORT).show()
                                    },
                                    dismissText = "Cancel",
                                    onDismiss = { showRemoveBannerConfirm = false }
                                )
                            }


                            Text(
                                text = "VECTOR WAVE PRESETS",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF8E8E93),
                                letterSpacing = 0.5.sp
                            )


                            val wavePresets = remember { AllBannerPresets.filter { it.id.startsWith("preset:wave_") } }
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(wavePresets) { preset ->
                                    val isSelected = bannerUrl == preset.id
                                    Box(
                                        modifier = Modifier
                                            .width(130.dp)
                                            .height(54.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(
                                                width = if (isSelected) 2.dp else 0.5.dp,
                                                color = if (isSelected) Color(0xFF0A84FF) else if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f),
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                bannerUrl = preset.id
                                                selectedBannerUri = null
                                            }
                                    ) {
                                        Image(
                                            painter = painterResource(id = preset.drawableRes),
                                            contentDescription = preset.name,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                        if (isSelected) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(4.dp)
                                                    .size(18.dp)
                                                    .background(Color(0xFF0A84FF), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Lucide.Check, null, tint = Color.White, modifier = Modifier.size(12.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }


                    // B. Profile Avatar Catalog
                    AppleSettingsGroup(
                        header = "Profile Avatar Catalog",
                        footer = "Choose a 3D vector character preset or take a quick photo with your camera."
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Avatar Actions
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ChromaPillButton(
                                    onClick = { galleryLauncher.launch("image/*") },
                                    variant = ChromaPillVariant.Blue,
                                    height = 38.dp,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Lucide.Image, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("From Photos", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                }


                                ChromaPillButton(
                                    onClick = {
                                        if (androidx.core.content.ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                                            val tmpFile = File(context.cacheDir, "avatar_profile_tmp.jpg")
                                            val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", tmpFile)
                                            cameraImageUri = uri
                                            cameraLauncher.launch(uri)
                                        } else {
                                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                        }
                                    },
                                    variant = ChromaPillVariant.Secondary,
                                    height = 38.dp,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Lucide.Camera, null, tint = colors.textMain, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Take Photo", color = colors.textMain, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }


                            Text(
                                text = "3D CHARACTER AVATARS",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF8E8E93),
                                letterSpacing = 0.5.sp
                            )


                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(AllAvatarPresets) { preset ->
                                    val isSelected = avatarUrl == preset.id
                                    Box(
                                        modifier = Modifier
                                            .size(66.dp)
                                            .clip(CircleShape)
                                            .border(
                                                width = if (isSelected) 2.5.dp else 0.5.dp,
                                                color = if (isSelected) Color(0xFF0A84FF) else if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f),
                                                shape = CircleShape
                                            )
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                avatarUrl = preset.id
                                                selectedAvatarUri = null
                                            }
                                    ) {
                                        Image(
                                            painter = painterResource(id = preset.drawableRes),
                                            contentDescription = preset.name,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    }
                                }
                            }
                        }
                    }
                }


                2 -> {
                    // TAB 2: INTERESTS & CONTENT TAGS
                    AppleSettingsGroup(
                        header = "Content Categories & Tags",
                        footer = "Selected tags highlight your work in community feeds and help other creators connect with you."
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            val availableCategories = listOf(
                                "Creativity & Art", "UI/UX Design", "Coding & Tech", "Vlogging",
                                "Photography", "Music & Audio", "Video Editing", "Writing",
                                "Gaming", "Health & Fitness", "Lifestyle", "Finance",
                                "Education", "3D Design", "Machine Learning"
                            )


                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                availableCategories.forEach { tag ->
                                    val isSelected = contentTags.contains(tag)
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) Color(0xFF0A84FF)
                                                else if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
                                            )
                                            .border(
                                                width = 0.5.dp,
                                                color = if (isSelected) Color(0xFF0A84FF) else if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f),
                                                shape = CircleShape
                                            )
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                contentTags = if (isSelected) {
                                                    contentTags - tag
                                                } else {
                                                    contentTags + tag
                                                }
                                            }
                                            .padding(horizontal = 12.dp, vertical = 7.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isSelected) Lucide.Check else Lucide.Plus,
                                                contentDescription = null,
                                                tint = if (isSelected) Color.White else Color(0xFF8E8E93),
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = tag,
                                                fontSize = 12.5.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) Color.White else colors.textMain
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }


                3 -> {
                    // TAB 3: PRIVACY & DATA VISIBILITY
                    AppleSettingsGroup(
                        header = "Account Privacy",
                        footer = "When your account is private, only followers you approve can view your full profile and creations."
                    ) {
                        AppleSettingToggleRow(
                            icon = Lucide.Lock,
                            title = "Private Account",
                            subtitle = "Require approval for new followers",
                            checked = isPrivateAccount,
                            onCheckedChange = { isPrivateAccount = it }
                        )
                    }


                    AppleSettingsGroup(
                        header = "Data Visibility Controls",
                        footer = "Choose whether other community members can see your personal information on your profile card."
                    ) {
                        val visibilityFields = listOf(
                            "dob" to ("Date of Birth" to Lucide.Calendar),
                            "gender" to ("Gender" to Lucide.Users),
                            "location" to ("Location" to Lucide.MapPin)
                        )


                        visibilityFields.forEachIndexed { idx, (key, pair) ->
                            val (title, icon) = pair
                            val currentVis = dataVisibility[key] ?: "public"


                            AppleSettingNavRow(
                                icon = icon,
                                title = title,
                                valueText = currentVis.replaceFirstChar { it.uppercase() },
                                onClick = {
                                    activePickerSheet = PickerSheetConfig(
                                        title = "$title Visibility",
                                        options = listOf("Public", "Followers Only", "Private"),
                                        selected = currentVis.replaceFirstChar { it.uppercase() },
                                        onSelect = { selectedText ->
                                            val mapped = selectedText.lowercase().replace(" ", "_").replace("followers_only", "followers")
                                            dataVisibility = dataVisibility.toMutableMap().apply { put(key, mapped) }
                                        }
                                    )
                                },
                            )

                            if (idx < visibilityFields.size - 1) {
                                AppleSettingDivider()
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(52.dp))
        }
    }


    // ── MODAL PICKER SHEET ───────────────────────────────────────────────────
    if (activePickerSheet != null) {
        val sheetConfig = activePickerSheet!!
        ModalBottomSheet(
            onDismissRequest = { activePickerSheet = null },
            containerColor = if (isDark) Color(0xFF1C1C1E) else Color.White,
            dragHandle = { BottomSheetDefaults.DragHandle() },
            windowInsets = WindowInsets(0.dp)
        ) {
            com.chroma.studio.ui.components.ConfigureDialogEdgeToEdge(isDark = isDark, isBottomSheet = true)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = sheetConfig.title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textMain
                )


                LazyColumn(
                    modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(sheetConfig.options) { option ->
                        val isSelected = sheetConfig.selected.equals(option, ignoreCase = true)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    sheetConfig.onSelect(option)
                                    activePickerSheet = null
                                }
                                .padding(vertical = 13.dp, horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = option,
                                fontSize = 15.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) Color(0xFF0A84FF) else colors.textMain
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Lucide.Check,
                                    contentDescription = null,
                                    tint = Color(0xFF0A84FF),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        HorizontalDivider(color = colors.glassBorder, thickness = 0.5.dp)
                    }
                }
            }
        }
    }


    // ── STUDIO CUSTOM CALENDAR DIALOG ──────────────────────────────────────────
    if (showCustomCalendar) {
        com.chroma.studio.ui.components.StudioCustomCalendarDialog(
            initialDateMillis = if (dob != null && dob != 0L) dob else null,
            maxDateMillis = System.currentTimeMillis(),
            onDismissRequest = { showCustomCalendar = false },
            onDateConfirmed = { selectedMillis ->
                dob = selectedMillis
                showCustomCalendar = false
            },
            title = "Date of Birth"
        )
    }

    // ── PROFILE MEDIA CROP & TRANSFORM EDITOR MODAL ───────────────────────────
    if (pendingEditorUri != null) {
        ProfileMediaEditorModal(
            imageUri = pendingEditorUri!!,
            target = pendingEditorTarget,
            onDismiss = { pendingEditorUri = null },
            onCropSuccess = { croppedUri ->
                val targetMode = pendingEditorTarget
                pendingEditorUri = null
                if (targetMode == ProfileCropTarget.AVATAR) {
                    selectedAvatarUri = croppedUri
                    coroutineScope.launch {
                        isUploadingAvatar = true
                        val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
                        if (uid != null) {
                            val url = com.chroma.studio.data.SupabaseMediaStorage.uploadAvatarFromUri(context, uid, croppedUri)
                            if (url != null) {
                                avatarUrl = url
                                Toast.makeText(context, "Avatar updated successfully", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Failed to upload avatar", Toast.LENGTH_SHORT).show()
                            }
                        }
                        isUploadingAvatar = false
                    }
                } else {
                    selectedBannerUri = croppedUri
                    coroutineScope.launch {
                        isUploadingBanner = true
                        val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
                        if (uid != null) {
                            val url = com.chroma.studio.data.SupabaseMediaStorage.uploadBannerFromUri(context, uid, croppedUri)
                            if (url != null) {
                                bannerUrl = url
                                Toast.makeText(context, "Banner updated successfully", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Failed to upload banner", Toast.LENGTH_SHORT).show()
                            }
                        }
                        isUploadingBanner = false
                    }
                }
            }
        )
    }

    // ── AVATAR PICKER SHEET ──────────────────────────────────────────────────
    if (showAvatarDialog) {
        ModalBottomSheet(
            onDismissRequest = { showAvatarDialog = false },
            containerColor = if (isDark) Color(0xFF1C1C1E) else Color.White,
            dragHandle = { BottomSheetDefaults.DragHandle() },
            windowInsets = WindowInsets(0.dp)
        ) {
            com.chroma.studio.ui.components.ConfigureDialogEdgeToEdge(isDark = isDark, isBottomSheet = true)
            Column(
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Profile Avatar",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textMain
                )
                Text(
                    text = "Take a new photo or select from 3D vector characters",
                    fontSize = 12.5.sp,
                    color = Color(0xFF8E8E93)
                )


                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ChromaPillButton(
                        onClick = {
                            galleryLauncher.launch("image/*")
                            showAvatarDialog = false
                        },
                        variant = ChromaPillVariant.Blue,
                        height = 42.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Lucide.Image, null, tint = Color.White, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Gallery", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }


                    ChromaPillButton(
                        onClick = {
                            if (androidx.core.content.ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                                val tmpFile = File(context.cacheDir, "avatar_profile_tmp.jpg")
                                val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", tmpFile)
                                cameraImageUri = uri
                                cameraLauncher.launch(uri)
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                            showAvatarDialog = false
                        },
                        variant = ChromaPillVariant.Secondary,
                        height = 42.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Lucide.Camera, null, tint = colors.textMain, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Camera", color = colors.textMain, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }


                Text(
                    text = "VECTOR CHARACTER PRESETS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF8E8E93),
                    letterSpacing = 0.5.sp
                )


                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(AllAvatarPresets) { preset ->
                        val isSelected = avatarUrl == preset.id
                        Box(
                            modifier = Modifier
                                .size(66.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (isSelected) 2.5.dp else 0.5.dp,
                                    color = if (isSelected) Color(0xFF0A84FF) else if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f),
                                    shape = CircleShape
                                )
                                .clickable {
                                    avatarUrl = preset.id
                                    selectedAvatarUri = null
                                    showAvatarDialog = false
                                }
                        ) {
                            Image(
                                painter = painterResource(id = preset.drawableRes),
                                contentDescription = preset.name,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                }
            }
        }
    }
}


private val CREATOR_ROLE_OPTIONS = listOf(
    "Creator", "Developer", "Designer", "Content Creator", "Android Developer",
    "iOS Developer", "Web Designer", "Frontend Developer", "Photographer",
    "Video Editor", "Artist", "Engineer", "Doctor", "Advocate", "CA",
    "Manager", "Student", "Other"
)

data class PickerSheetConfig(
    val title: String,
    val options: List<String>,
    val selected: String,
    val onSelect: (String) -> Unit
)


/**
 * Authentic Apple Inset Settings Text Field Row with Inline Input
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun AppleSettingsTextFieldRow(
    icon: ImageVector? = null,
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "",
    prefix: String? = null,
    maxLength: Int? = null,
    singleLine: Boolean = true,
    maxLines: Int = 1,
    isError: Boolean = false,
    errorMessage: String? = null,
    trailingContent: @Composable (() -> Unit)? = null,
    showDivider: Boolean = true
) {
    val colors = LocalOscellionColors.current
    val isDark = colors.isDark
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val coroutineScope = rememberCoroutineScope()


    Column(
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(bringIntoViewRequester)
            .padding(horizontal = 16.dp, vertical = if (singleLine) 10.dp else 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (icon != null) {
                Box(
                    modifier = Modifier.padding(top = if (singleLine) 0.dp else 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color(0xFF0A84FF),
                        modifier = Modifier.size(19.dp)
                    )
                }
            }


            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isError) Color(0xFFFF3B30) else if (isDark) Color(0xFF8E8E93) else Color(0xFF6D6D72)
                    )
                    if (maxLength != null) {
                        Text(
                            text = "${value.length}/$maxLength",
                            fontSize = 11.sp,
                            color = if (value.length > maxLength) Color(0xFFFF3B30) else Color(0xFF8E8E93),
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }


                Spacer(Modifier.height(3.dp))


                if (!singleLine) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 64.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isDark) Color(0xFF2C2C2E).copy(alpha = 0.5f) else Color(0xFFF2F2F7))
                            .border(0.5.dp, if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        BasicTextField(
                            value = value,
                            onValueChange = { input ->
                                if (maxLength == null || input.length <= maxLength) {
                                    onValueChange(input)
                                }
                            },
                            textStyle = TextStyle(
                                fontSize = 14.5.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.Normal,
                                color = if (isDark) Color.White else Color(0xFF000000)
                            ),
                            singleLine = false,
                            maxLines = maxLines,
                            cursorBrush = SolidColor(Color(0xFF0A84FF)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { focusState ->
                                    if (focusState.isFocused) {
                                        coroutineScope.launch {
                                            bringIntoViewRequester.bringIntoView()
                                        }
                                    }
                                },
                            decorationBox = { innerTextField ->
                                if (value.isEmpty() && placeholder.isNotEmpty()) {
                                    Text(
                                        text = placeholder,
                                        fontSize = 14.5.sp,
                                        lineHeight = 20.sp,
                                        color = Color(0xFF8E8E93).copy(alpha = 0.6f)
                                    )
                                }
                                innerTextField()
                            }
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (prefix != null) {
                            Text(
                                text = prefix,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFF8E8E93),
                                modifier = Modifier.padding(end = 2.dp)
                            )
                        }
                        BasicTextField(
                            value = value,
                            onValueChange = { input ->
                                if (maxLength == null || input.length <= maxLength) {
                                    onValueChange(input)
                                }
                            },
                            textStyle = TextStyle(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Normal,
                                color = if (isDark) Color.White else Color(0xFF000000)
                            ),
                            singleLine = true,
                            maxLines = 1,
                            cursorBrush = SolidColor(Color(0xFF0A84FF)),
                            modifier = Modifier
                                .weight(1f)
                                .onFocusChanged { focusState ->
                                    if (focusState.isFocused) {
                                        coroutineScope.launch {
                                            bringIntoViewRequester.bringIntoView()
                                        }
                                    }
                                },
                            decorationBox = { innerTextField ->
                                if (value.isEmpty() && placeholder.isNotEmpty()) {
                                    Text(
                                        text = placeholder,
                                        fontSize = 15.sp,
                                        color = Color(0xFF8E8E93).copy(alpha = 0.6f)
                                    )
                                }
                                innerTextField()
                            }
                        )
                        if (trailingContent != null) {
                            trailingContent()
                        }
                    }
                }


                if (!errorMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = errorMessage,
                        fontSize = 11.sp,
                        color = Color(0xFFFF3B30)
                    )
                }
            }
        }
    }
    if (showDivider) {
        AppleSettingDivider(paddingStart = if (icon != null) 47.dp else 16.dp)
    }
}


suspend fun uploadBannerToSupabase(uid: String, imageBytes: ByteArray): String? {
    return com.chroma.studio.data.SupabaseMediaStorage.uploadBannerBytes(uid, imageBytes)
}
