@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class
)

package com.chroma.studio.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.chroma.studio.chat.media.SpeechRecognitionManager
import com.chroma.studio.ui.components.AppleHigSearchBar
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import com.chroma.studio.ui.components.IosDropdownMenu
import com.chroma.studio.ui.components.IosDropdownMenuDivider
import com.chroma.studio.ui.components.IosDropdownMenuItem
import com.chroma.studio.ui.components.IosDropdownSectionGap
import com.chroma.studio.ui.components.IosDropdownSectionHeader
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.chroma.studio.R
import com.chroma.studio.chat.sound.SoundManager
import com.chroma.studio.chat.ui.components.OneUiGradientStyle
import com.chroma.studio.data.CatalogMusicTrack
import com.chroma.studio.data.DiscoverRepository
import com.chroma.studio.data.MusicRepository
import com.chroma.studio.data.OnlineStatusManager
import com.chroma.studio.data.PendingMusicHandoff
import com.chroma.studio.data.normalizeMusicStreamUrl
import com.chroma.studio.data.SavedAccountManager
import com.chroma.studio.data.SearchHistoryManager
import com.chroma.studio.data.VideoTemplateRepository
import com.chroma.studio.data.WorkRepository
import com.chroma.studio.data.mutation.OptimisticFollowManager
import com.chroma.studio.data.toAttachedSelection
import com.chroma.studio.media.OscellionMusicPlaybackCoordinator
import com.chroma.studio.model.FlashVideo
import com.chroma.studio.model.VideoTemplateRecord
import com.google.firebase.auth.FirebaseAuth
import com.chroma.studio.model.DiscoverPost
import com.chroma.studio.model.GradientLayer
import com.chroma.studio.model.UserProfile
import com.chroma.studio.ui.components.*
import com.chroma.studio.ui.onboarding.OscellionHairlineDivider
import com.chroma.studio.ui.onboarding.OscellionHigTheme
import com.chroma.studio.ui.onboarding.OscellionInsetGroup
import com.chroma.studio.ui.onboarding.OscellionSegmentedControl
import com.chroma.studio.ui.theme.InterFontFamily
import com.chroma.studio.ui.theme.LocalOscellionColors
import com.chroma.studio.ui.theme.LightPalette
import com.chroma.studio.ui.theme.DarkPalette
import com.chroma.studio.ui.theme.ChromaIcons
import com.chroma.studio.ui.components.LucideFilled
import com.chroma.studio.viewmodel.DiscoverViewModel
import com.chroma.studio.viewmodel.FlashCommentViewModel
import com.chroma.studio.viewmodel.FlashViewModel
import com.composables.icons.lucide.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ── One UI Design Tokens (Delegated to OscellionPalette tokens) ──────────────────────────────────────────────────────
private val OneUiBlueLight get() = LightPalette.primary
private val OneUiBlueDark get() = DarkPalette.primary
private val OneUiSurfaceLight get() = LightPalette.cardSurfaceElevated
private val OneUiSurfaceDark get() = DarkPalette.bg
private val OneUiCardLight get() = LightPalette.cardSurface
private val OneUiCardDark get() = DarkPalette.cardSurface
private val OneUiPillLight get() = LightPalette.inputBg
private val OneUiPillDark get() = DarkPalette.inputBg

/**
 * Apple-style Specular Glass Rim Border Brush.
 * Simulates top-left light catch and subtle bottom-right refraction across dark and light surfaces.
 */
@Composable
fun rememberAppleStyleBorderBrush(
    isDark: Boolean,
    isFocused: Boolean = false,
    accentColor: Color = OneUiBlueLight
): Brush = remember(isDark, isFocused, accentColor) {
    if (isFocused) {
        Brush.linearGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.95f),
                Color.White.copy(alpha = if (isDark) 0.55f else 0.90f),
                accentColor.copy(alpha = 0.70f)
            ),
            start = Offset(0f, 0f),
            end = Offset(900f, 900f)
        )
    } else if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.28f),
                Color.White.copy(alpha = 0.08f),
                Color.White.copy(alpha = 0.03f),
                Color.White.copy(alpha = 0.16f)
            ),
            start = Offset(0f, 0f),
            end = Offset(800f, 800f)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.95f),
                Color.Black.copy(alpha = 0.07f),
                Color.Black.copy(alpha = 0.12f),
                Color.White.copy(alpha = 0.75f)
            ),
            start = Offset(0f, 0f),
            end = Offset(800f, 800f)
        )
    }
}

/**
 * Authentic Samsung One UI 7.0 Galaxy AI Dual-Star Sparkle Vector Icon.
 * Rendered using the official Galaxy AI SVG path geometry with subtle continuous breathing animation.
 */
@Composable
fun GalaxyAiSparkleIcon(
    modifier: Modifier = Modifier,
    size: Dp = 20.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "sparklePulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sparkleScale"
    )
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sparkleAlpha"
    )

    val largeStarPath = remember {
        PathParser().parsePathString("M10 3C10.5 7.2 12.8 9.5 17 10C12.8 10.5 10.5 12.8 10 17C9.5 12.8 7.2 10.5 3 10C7.2 9.5 9.5 7.2 10 3Z").toPath()
    }
    val smallStarPath = remember {
        PathParser().parsePathString("M18.5 13.5C18.8 15.6 19.9 16.7 22 17C19.9 17.3 18.8 18.4 18.5 20.5C18.2 18.4 17.1 17.3 15 17C17.1 16.7 18.2 15.6 18.5 13.5Z").toPath()
    }

    val auroraGradient = remember {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF0A84FF), // Blue
                Color(0xFF007AFF), // Brand Cobalt
                Color(0xFF06B6D4), // Cyan
                Color(0xFF22C55E)  // Emerald
            ),
            start = Offset(0f, 0f),
            end = Offset.Infinite
        )
    }

    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
    ) {
        val scaleX = this.size.width / 24f
        val scaleY = this.size.height / 24f
        withTransform({
            scale(scaleX, scaleY, Offset.Zero)
        }) {
            drawPath(path = largeStarPath, brush = auroraGradient)
            drawPath(path = smallStarPath, brush = auroraGradient)
        }
    }
}

/**
 * Authentic Samsung One UI 7.0 Galaxy AI Search Action Circular Button.
 * Features translucent gradient backdrop and specular rim border.
 */
@Composable
fun GalaxyAiSearchButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isDark: Boolean = true
) {
    val searchPath = remember {
        PathParser().parsePathString(
            "M21.53 20.47l-3.66-3.66C19.195 15.24 20 13.214 20 11c0-4.97-4.03-9-9-9s-9 4.03-9 9 4.03 9 9 9c2.215 0 4.24-.804 5.808-2.13l3.66 3.66c.147.146.34.22.53.22s.385-.073.53-.22c.295-.293.295-.767.002-1.06zM3.5 11c0-4.135 3.365-7.5 7.5-7.5s7.5 3.365 7.5 7.5-3.365 7.5-7.5 7.5-7.5-3.365-7.5-7.5z"
        ).toPath()
    }
    val auroraBrush = remember {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF0A84FF),
                Color(0xFF007AFF),
                Color(0xFF06B6D4),
                Color(0xFF22C55E)
            )
        )
    }
    val bgBrush = if (isDark) {
        Brush.linearGradient(
            listOf(
                Color(0xFF0A84FF).copy(alpha = 0.18f),
                Color(0xFF22C55E).copy(alpha = 0.18f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                Color(0xFFEEF4FF),
                Color(0xFFF3EFFF)
            )
        )
    }
    val borderColor = if (isDark) Color(0xFF94A3B8).copy(alpha = 0.22f) else Color(0xFF94B3F5).copy(alpha = 0.45f)

    Box(
        modifier = modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(bgBrush)
                        .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(17.dp)) {
            val scaleX = this.size.width / 24f
            val scaleY = this.size.height / 24f
            withTransform({
                scale(scaleX, scaleY, Offset.Zero)
            }) {
                drawPath(path = searchPath, brush = auroraBrush)
            }
        }
    }
}

/**
 * Pinned Samsung Galaxy AI Aurora Glow Search Bar (One UI 7.0 Spec).
 * 125deg multi-color border shell, dual-star AI sparkle, responsive search input,
 * clear action and Galaxy AI circular search button.
 */
@Composable
fun GalaxyAiAuroraSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearchAction: () -> Unit,
    modifier: Modifier = Modifier,
    isDark: Boolean = true,
    placeholder: String = "Search creations, styles, creators...",
    focusRequester: FocusRequester? = null,
    onFocusChange: ((Boolean) -> Unit)? = null
) {
    val colors = LocalOscellionColors.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var isFocused by remember { mutableStateOf(false) }

    val shellGradient = remember(colors.isDark, isFocused, colors.primary) {
        if (isFocused) {
            Brush.linearGradient(
                listOf(
                    colors.primary,
                    Color(0xFF38BDF8),
                    Color(0xFF22D3EE),
                    Color(0xFF4ADE80)
                )
            )
        } else {
            Brush.linearGradient(
                listOf(
                    colors.primary.copy(alpha = 0.55f),
                    Color(0xFF06B6D4).copy(alpha = 0.45f),
                    Color(0xFF22C55E).copy(alpha = 0.45f)
                )
            )
        }
    }

    val higColors = OscellionHigTheme.colors
    val containerBg = if (isFocused || query.isNotEmpty()) higColors.bgSurface else higColors.fillTertiary
    val textColor = higColors.labelPrimary
    val placeholderColor = higColors.labelSecondary

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .then(
                if (!higColors.isDark && (isFocused || query.isNotEmpty())) {
                    Modifier.shadow(
                        elevation = 2.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.05f),
                        spotColor = Color.Black.copy(alpha = 0.05f)
                    )
                } else {
                    Modifier
                }
            )
            .clip(CircleShape)
            .background(containerBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 14.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GalaxyAiSparkleIcon(
                size = 20.dp,
                modifier = Modifier.padding(end = 10.dp)
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = placeholderColor,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Normal,
                        fontFamily = InterFontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = textColor,
                        fontSize = 14.5.sp,
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Medium
                    ),
                    cursorBrush = SolidColor(colors.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        keyboardController?.hide()
                        onSearchAction()
                    }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                        .onFocusChanged {
                            isFocused = it.isFocused
                            onFocusChange?.invoke(it.isFocused)
                        }
                )
            }

            if (query.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(higColors.fillQuaternary)
                        .clickable { onQueryChange("") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Lucide.X,
                        contentDescription = "Clear search",
                        tint = textColor,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Spacer(Modifier.width(6.dp))
            }

            GalaxyAiSearchButton(
                onClick = {
                    keyboardController?.hide()
                    onSearchAction()
                },
                isDark = colors.isDark
            )
        }
    }
}

/**
 * Standard One UI Search Bar Pill Component using theme tokens.
 * Features:
 * - 46.dp One UI capsule search bar with subtle border only when focused/active
 * - Leading back arrow when in focused search mode, or magnifying glass icon
 * - Instant clear ('X') button when query is non-empty, or quick '✦' AI mode chip
 */
@Composable
fun OneUiSearchBarPill(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearchAction: () -> Unit,
    isFocusedMode: Boolean,
    onExitFocusMode: () -> Unit,
    isDark: Boolean,
    accentColor: Color,
    placeholder: String = "Search artworks, styles, creators...",
    focusRequester: FocusRequester? = null,
    onFocusChange: ((Boolean) -> Unit)? = null,
    onQuickAiToggle: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalOscellionColors.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var hasFocus by remember { mutableStateOf(false) }

    val pillScale by animateFloatAsState(
        targetValue = if (hasFocus) 1.008f else 1f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        label = "pillScale"
    )

    val higColors = OscellionHigTheme.colors
    val pillBgColor by animateColorAsState(
        targetValue = if (hasFocus || isFocusedMode) higColors.bgSurface else higColors.fillTertiary,
        animationSpec = tween(180),
        label = "oneUiPillBg"
    )

    val textColor = higColors.labelPrimary
    val hintColor = higColors.labelSecondary

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .graphicsLayer {
                scaleX = pillScale
                scaleY = pillScale
            }
            .then(
                if (!higColors.isDark && (hasFocus || isFocusedMode)) {
                    Modifier.shadow(
                        elevation = 2.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.05f),
                        spotColor = Color.Black.copy(alpha = 0.05f)
                    )
                } else {
                    Modifier
                }
            )
            .clip(CircleShape)
            .background(pillBgColor)
            .padding(start = 12.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (isFocusedMode) {
            Icon(
                imageVector = Lucide.Search,
                contentDescription = "Search",
                tint = accentColor,
                modifier = Modifier
                    .padding(start = 4.dp)
                    .size(18.dp)
            )
        } else {
            Icon(
                imageVector = Lucide.Search,
                contentDescription = "Search",
                tint = if (hasFocus) accentColor else hintColor,
                modifier = Modifier
                    .padding(start = 4.dp)
                    .size(18.dp)
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            contentAlignment = Alignment.CenterStart
        ) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    color = hintColor,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Normal,
                    fontFamily = InterFontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = textColor,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = InterFontFamily
                ),
                cursorBrush = SolidColor(accentColor),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    keyboardController?.hide()
                    onSearchAction()
                }),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                    .onFocusChanged {
                        hasFocus = it.isFocused
                        onFocusChange?.invoke(it.isFocused)
                    }
            )
        }

        if (query.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(higColors.fillQuaternary)
                    .clickable { onQueryChange("") },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Lucide.X,
                    contentDescription = "Clear query",
                    tint = textColor,
                    modifier = Modifier.size(13.dp)
                )
            }
        } else if (onQuickAiToggle != null) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(accentColor.copy(alpha = 0.12f))
                    .clickable { onQuickAiToggle() }
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                GalaxyAiSparkleIcon(size = 13.dp)
                Text(
                    text = "AI",
                    color = accentColor,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = InterFontFamily
                )
            }
        }
    }
}

/**
 * Authentic One UI Checkbox Indicator for the "More options" menu.
 * "In One UI, we indicate when an option is on or off in the More options menu with a checkbox."
 */
@Composable
private fun OneUiMenuCheckboxItem(
    title: String,
    checked: Boolean,
    accentColor: Color,
    isDark: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val textColor = if (isDark) Color(0xFFF2F2F7) else Color(0xFF1C1C1E)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            color = textColor,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = InterFontFamily,
            modifier = Modifier.weight(1f).padding(end = 12.dp)
        )

        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (checked) accentColor else Color.Transparent)
                .border(
                    width = 2.dp,
                    color = if (checked) accentColor else Color(0xFF8E8E93),
                    shape = RoundedCornerShape(6.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Icon(
                    imageVector = Lucide.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

/**
 * Helper to highlight matching query substrings in One UI Blue (#0381FE / #3897FF)
 */
@Composable
private fun rememberHighlightedText(
    fullText: String,
    query: String,
    highlightColor: Color
) = remember(fullText, query, highlightColor) {
    val cleanQuery = query.trim().removePrefix("#").removePrefix("@").trim()
    if (cleanQuery.isBlank() || fullText.isBlank()) {
        buildAnnotatedString { append(fullText) }
    } else {
        val lowerFull = fullText.lowercase()
        val tokens = cleanQuery.split("\\s+".toRegex())
            .filter { it.isNotBlank() }
            .map { it.lowercase() }
            .distinct()

        val intervals = mutableListOf<IntRange>()
        for (token in tokens) {
            var startIndex = 0
            while (startIndex < fullText.length) {
                val matchIdx = lowerFull.indexOf(token, startIndex)
                if (matchIdx == -1) break
                intervals.add(matchIdx until (matchIdx + token.length))
                startIndex = matchIdx + token.length
            }
        }

        if (intervals.isEmpty()) {
            buildAnnotatedString { append(fullText) }
        } else {
            intervals.sortBy { it.first }
            val mergedIntervals = mutableListOf<IntRange>()
            var current = intervals[0]
            for (i in 1 until intervals.size) {
                val next = intervals[i]
                if (next.first <= current.last + 1) {
                    current = current.first..maxOf(current.last, next.last)
                } else {
                    mergedIntervals.add(current)
                    current = next
                }
            }
            mergedIntervals.add(current)

            buildAnnotatedString {
                var currentIndex = 0
                for (range in mergedIntervals) {
                    if (range.first > currentIndex) {
                        append(fullText.substring(currentIndex, range.first))
                    }
                    withStyle(
                        SpanStyle(
                            color = highlightColor,
                            fontWeight = FontWeight.Bold
                        )
                    ) {
                        append(fullText.substring(range.first, minOf(range.last + 1, fullText.length)))
                    }
                    currentIndex = range.last + 1
                }
                if (currentIndex < fullText.length) {
                    append(fullText.substring(currentIndex))
                }
            }
        }
    }
}

private enum class SearchScope(val label: String) {
    ALL("All"),
    CREATORS("Creators"),
    TEMPLATES("Templates"),
    ARTWORKS("Artworks"),
    TAGS("Tags")
}

private enum class OneUiSortOrder(val label: String) {
    POPULAR("Popular"),
    LATEST("Latest"),
    MOST_LIKED("Most Liked"),
    MOST_REMIXED("Most Remixed")
}

private val SUGGESTED_SEARCH_PROMPTS = listOf(
    "Aurora mesh",
    "Glassmorphism",
    "Cyberpunk neon",
    "Minimal gradient",
    "3D abstract"
)

private val EXPLORE_CATEGORIES = listOf(
    "All",
    "Flash",
    "Templates",
    "Audio",
    "Creators",
    "Following",
    "Photos",
    "Newest",
    "Trending"
)

/**
 * Unified One UI 24.dp Focus Block backed by Apple HIG elevated surface and hairline border.
 */
@Composable
private fun OneUiHigFocusBlock(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val higColors = OscellionHigTheme.colors
    val shape = RoundedCornerShape(cornerRadius)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (!higColors.isDark) {
                    Modifier.shadow(
                        elevation = 2.dp,
                        shape = shape,
                        ambientColor = Color.Black.copy(alpha = 0.05f),
                        spotColor = Color.Black.copy(alpha = 0.05f)
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(higColors.bgSurface)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Standalone pill card for a single recent search entry (text query or creator) with dismiss action.
 */
@Composable
private fun SearchHistoryItemCard(
    minHeight: Dp = 52.dp,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    removeContentDescription: String,
    leadingContent: @Composable () -> Unit,
    titleContent: @Composable RowScope.() -> Unit
) {
    val higColors = OscellionHigTheme.colors
    OneUiHigFocusBlock(
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier.padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minHeight)
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                leadingContent()
                titleContent()
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(higColors.fillTertiary)
                    .clickable(onClick = onRemove),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Lucide.X,
                    contentDescription = removeContentDescription,
                    tint = higColors.labelSecondary,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.accountsSuggestionsSection(
    keyPrefix: String,
    accounts: List<UserProfile>,
    followingUserIds: Set<String>,
    isDark: Boolean,
    textMuted: Color,
    activeAccent: Color,
    hasDismissed: Boolean,
    onResetDismissed: () -> Unit,
    onCardClick: (UserProfile) -> Unit,
    onFollowClick: (UserProfile, Boolean) -> Unit,
    onRemoveClick: (UserProfile) -> Unit
) {
    if (accounts.isEmpty() && !hasDismissed) return

    item(key = "${keyPrefix}_header") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 16.dp, top = 6.dp, bottom = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ACCOUNTS SUGGESTIONS",
                fontSize = 11.5.sp,
                letterSpacing = 0.6.sp,
                fontWeight = FontWeight.SemiBold,
                color = textMuted,
                fontFamily = InterFontFamily
            )
            if (hasDismissed) {
                Text(
                    text = if (accounts.isEmpty()) "Show again" else "Reset",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = activeAccent,
                    fontFamily = InterFontFamily,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onResetDismissed)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }

    if (accounts.isNotEmpty()) {
        item(key = "${keyPrefix}_carousel") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(
                    items = accounts,
                    key = { user -> "${keyPrefix}_card_${user.uid}" }
                ) { suggestedUser ->
                    val isFollowing = followingUserIds.contains(suggestedUser.uid) ||
                        OptimisticFollowManager.isFollowing(suggestedUser.uid)
                    ExploreProfileSuggestionCard(
                        user = suggestedUser,
                        isFollowing = isFollowing,
                        isDark = isDark,
                        onCardClick = { onCardClick(suggestedUser) },
                        onFollowClick = { onFollowClick(suggestedUser, isFollowing) },
                        onRemoveClick = { onRemoveClick(suggestedUser) }
                    )
                }
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.videoTemplatesSection(
    keyPrefix: String,
    templates: List<VideoTemplateRecord>,
    isDark: Boolean,
    textMuted: Color,
    activeAccent: Color,
    showAsGrid: Boolean,
    onSeeAllClick: (() -> Unit)? = null,
    onTemplateClick: (VideoTemplateRecord) -> Unit
) {
    if (templates.isEmpty()) return

    item(key = "${keyPrefix}_header") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 16.dp, top = 6.dp, bottom = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "VIDEO TEMPLATES",
                fontSize = 11.5.sp,
                letterSpacing = 0.6.sp,
                fontWeight = FontWeight.SemiBold,
                color = textMuted,
                fontFamily = InterFontFamily
            )
            if (onSeeAllClick != null) {
                Text(
                    text = "See all",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = activeAccent,
                    fontFamily = InterFontFamily,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onSeeAllClick)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }

    if (showAsGrid) {
        val rows = templates.chunked(2)
        items(
            count = rows.size,
            key = { rowIdx -> "${keyPrefix}_row_${rows[rowIdx].first().id}" }
        ) { rowIdx ->
            val pair = rows[rowIdx]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { tpl ->
                    VideoTemplateExploreCard(
                        template = tpl,
                        isDark = isDark,
                        onClick = { onTemplateClick(tpl) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    } else {
        item(key = "${keyPrefix}_carousel") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(
                    items = templates,
                    key = { tpl -> "${keyPrefix}_card_${tpl.id}" }
                ) { tpl ->
                    VideoTemplateExploreCard(
                        template = tpl,
                        isDark = isDark,
                        onClick = { onTemplateClick(tpl) },
                        modifier = Modifier.width(196.dp)
                    )
                }
            }
        }
    }
}

private data class ExploreSectionFeedState(
    val title: String,
    val posts: List<DiscoverPost>,
    val initialPostId: String
)

@Composable
fun SearchScreen(
    repository: WorkRepository? = null,
    discoverViewModel: DiscoverViewModel? = null,
    flashViewModel: FlashViewModel? = null,
    onNavigateToProfile: (String) -> Unit,
    onNavigateToPost: ((creatorId: String, postId: String) -> Unit)? = null,
    onRemixWork: ((DiscoverPost) -> Unit)? = null,
    onOpenQrScanner: (() -> Unit)? = null,
    onOpenVideoTemplateEditor: () -> Unit = {},
    onOpenStoryTemplateEditor: () -> Unit = {},
    onCreatePostWithAudio: () -> Unit = {},
    onCreateFlashWithAudio: () -> Unit = {},
    onRemixVideo: ((FlashVideo) -> Unit)? = null,
    onRemixRequested: ((android.net.Uri, String, String) -> Unit)? = null,
    onOpenMusicPlayer: (() -> Unit)? = null,
    onRequireLogin: () -> Unit = {},
    onBack: () -> Unit
) {
    val colors = LocalOscellionColors.current
    val isDark = colors.isDark
    val discoverVm = discoverViewModel ?: viewModel<DiscoverViewModel>()
    val context = LocalContext.current
    val historyManager = remember { SearchHistoryManager(context) }
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val searchFocusRequester = remember { FocusRequester() }

    val prefs = remember { context.getSharedPreferences("chat_ui_preferences", Context.MODE_PRIVATE) }

    // ── Persisted One UI App Bar Options & State Retention ────────────────────
    // "If the user leaves the app and comes back, then they'll find the app bar
    // in the exact same condition that they left it in, either expanded or collapsed."
    var useDynamicTitle by remember {
        mutableStateOf(prefs.getBoolean("oneui_search_dynamic_title", false))
    }
    var useTextActionButtons by remember {
        mutableStateOf(prefs.getBoolean("oneui_search_text_actions", false))
    }
    var sortOrder by remember {
        val savedSort = prefs.getString("oneui_search_sort_order", OneUiSortOrder.POPULAR.name)
        mutableStateOf(
            try {
                OneUiSortOrder.valueOf(savedSort ?: OneUiSortOrder.POPULAR.name)
            } catch (_: Exception) {
                OneUiSortOrder.POPULAR
            }
        )
    }
    var showMoreOptionsMenu by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showClearHistoryConfirmDialog by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var isSearchFieldFocused by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedScope by remember { mutableStateOf(SearchScope.ALL) }

    var userResults by remember { mutableStateOf<List<UserProfile>>(emptyList()) }
    var isSearchingUsers by remember { mutableStateOf(false) }
    var searchHistory by remember { mutableStateOf(historyManager.getSearchHistory()) }
    var recentTextQueries by remember {
        val raw = prefs.getString("oneui_search_recent_queries", "") ?: ""
        mutableStateOf(raw.split("\u001F").filter { it.isNotBlank() }.take(8))
    }

    fun recordTextQuery(query: String) {
        val clean = query.trim()
        if (clean.length < 2) return
        val updated = (listOf(clean) + recentTextQueries.filterNot { it.equals(clean, ignoreCase = true) }).take(8)
        recentTextQueries = updated
        prefs.edit().putString("oneui_search_recent_queries", updated.joinToString("\u001F")).apply()
    }

    fun removeTextQuery(query: String) {
        val updated = recentTextQueries.filterNot { it.equals(query, ignoreCase = true) }
        recentTextQueries = updated
        prefs.edit().putString("oneui_search_recent_queries", updated.joinToString("\u001F")).apply()
    }

    val allWorks by discoverVm.works.collectAsState()
    val trendingWorks by discoverVm.trendingWorks.collectAsState()
    val likedWorkIds by discoverVm.likedWorkIds.collectAsState()
    val savedWorkIds by discoverVm.savedWorkIds.collectAsState()
    val isWorksLoading by discoverVm.isLoading.collectAsState()

    var selectedPreviewPost by remember { mutableStateOf<DiscoverPost?>(null) }
    var selectedDiscoverPreviewItem by remember { mutableStateOf<ExploreFeedCardItem?>(null) }
    var activeSectionFeed by remember { mutableStateOf<ExploreSectionFeedState?>(null) }
    var activeAudioScrollIndex by remember { mutableStateOf<Int?>(null) }
    var activeTemplateScrollConfig by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var isRefreshing by remember { mutableStateOf(false) }

    var suggestedAccounts by remember { mutableStateOf<List<UserProfile>>(emptyList()) }
    var hydratedAccountProfiles by remember { mutableStateOf<Map<String, UserProfile>>(emptyMap()) }
    var catalogTracks by remember { mutableStateOf<List<CatalogMusicTrack>>(emptyList()) }
    var dismissedSuggestionIds by remember {
        val raw = prefs.getString("explore_dismissed_suggested_uids", "") ?: ""
        mutableStateOf(raw.split("\u001F").filter { it.isNotBlank() }.toSet())
    }
    val followingUserIds by OptimisticFollowManager.followingUserIds.collectAsState()
    val currentUid = remember { FirebaseAuth.getInstance().currentUser?.uid }
    val templateRepo = remember { VideoTemplateRepository.getInstance() }
    val storyTemplateRepo = remember { com.chroma.studio.data.StoryTemplateRepository.getInstance() }
    val musicRepo = remember { MusicRepository.getInstance() }
    val allTemplates by templateRepo.templates.collectAsState()
    val allStoryTemplates by storyTemplateRepo.templates.collectAsState()
    val communityVideoTemplates = remember(allTemplates) {
        allTemplates.filter { !it.isBuiltIn && !it.id.startsWith("builtin_", ignoreCase = true) && it.creatorId != "system_oscellion" }
    }
    val communityStoryTemplates = remember(allStoryTemplates) {
        allStoryTemplates.filter { !it.isBuiltIn && !it.id.startsWith("builtin_", ignoreCase = true) && it.creatorId != "system_oscellion" }
    }
    var selectedTemplateForUse by remember { mutableStateOf<VideoTemplateRecord?>(null) }
    var selectedStoryTemplateTarget by remember { mutableStateOf<com.chroma.studio.data.StoryTemplateRecord?>(null) }
    var selectedTemplateFilterChip by remember { mutableStateOf("All") }

    val storyTemplateMediaPicker = rememberOscellionMediaPicker(
        title = "Pick Photo or Short Video",
        mediaFilter = GalleryMediaTypeFilter.ALL,
        showAlbumsTab = true
    ) { pickedUri ->
        val tpl = selectedStoryTemplateTarget ?: return@rememberOscellionMediaPicker
        selectedStoryTemplateTarget = null
        coroutineScope.launch {
            val pair = storyTemplateRepo.fetchTemplateWithPayload(tpl.id)
            val finalRec = pair?.first ?: tpl
            val finalPayload = pair?.second ?: com.chroma.studio.data.StoryTemplateCompressionEngine
                .decompress(tpl.compressedTemplateJson)
                ?: com.chroma.studio.data.StoryTemplatePayload(
                    backdropIndex = tpl.backdropIndex,
                    overlayPngUrl = tpl.overlayPngUrl
                )
            val mime = runCatching { context.contentResolver.getType(pickedUri).orEmpty() }.getOrDefault("")
            val isVid = mime.startsWith("video/") ||
                com.chroma.studio.data.StoryTemplateCompressionEngine.isStoryVideoUrl(pickedUri.toString())
            val durMs = if (isVid) {
                withContext(Dispatchers.IO) {
                    val r = android.media.MediaMetadataRetriever()
                    try {
                        r.setDataSource(context, pickedUri)
                        r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 8_000L
                    } catch (_: Throwable) { 8_000L } finally { runCatching { r.release() } }
                }
            } else 0L
            com.chroma.studio.data.PendingStoryTemplateHandoffStore.set(
                com.chroma.studio.data.PendingStoryTemplateHandoff(
                    template = finalRec,
                    payload = finalPayload,
                    chosenMediaUri = pickedUri,
                    chosenIsVideo = isVid,
                    chosenVideoDurationMs = com.chroma.studio.data.StoryTemplateCompressionEngine.clampStoryVideoDurationMs(durMs)
                )
            )
            onOpenStoryTemplateEditor()
        }
    }

    var playingAudioId by remember { mutableStateOf<String?>(null) }
    var audioPrepareToken by remember { mutableIntStateOf(0) }
    val audioPreviewPlayer = remember { android.media.MediaPlayer() }
    val lifecycleOwner = LocalLifecycleOwner.current

    fun stopInlineAudioPreview() {
        audioPrepareToken++
        runCatching {
            if (audioPreviewPlayer.isPlaying) audioPreviewPlayer.stop()
            audioPreviewPlayer.reset()
        }
        playingAudioId = null
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                stopInlineAudioPreview()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            audioPrepareToken++
            runCatching {
                if (audioPreviewPlayer.isPlaying) audioPreviewPlayer.stop()
            }
            runCatching { audioPreviewPlayer.release() }
        }
    }

    fun toggleDiscoverAudioPreview(item: ExploreFeedCardItem) {
        val audioUrl = normalizeMusicStreamUrl(item.audioUrl?.trim().orEmpty())
        if (playingAudioId == item.id) {
            stopInlineAudioPreview()
            ToastManager.showToast("Paused ${item.title}")
            return
        }
        if (audioUrl.isBlank()) {
            ToastManager.showToast("Audio preview unavailable for ${item.title}")
            return
        }
        SoundManager.playTap(context)
        val reqToken = ++audioPrepareToken
        playingAudioId = item.id
        runCatching {
            OscellionMusicPlaybackCoordinator.pausePlayback(context)
            audioPreviewPlayer.reset()
            audioPreviewPlayer.setAudioAttributes(
                android.media.AudioAttributes.Builder()
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            audioPreviewPlayer.setDataSource(audioUrl)
            audioPreviewPlayer.setOnPreparedListener { mp ->
                if (reqToken == audioPrepareToken && playingAudioId == item.id) {
                    runCatching { mp.start() }
                } else {
                    runCatching {
                        if (mp.isPlaying) mp.stop()
                        mp.reset()
                    }
                }
            }
            audioPreviewPlayer.setOnCompletionListener {
                if (reqToken == audioPrepareToken) {
                    playingAudioId = null
                }
            }
            audioPreviewPlayer.setOnErrorListener { _, _, _ ->
                if (reqToken == audioPrepareToken) {
                    playingAudioId = null
                }
                true
            }
            audioPreviewPlayer.prepareAsync()
            ToastManager.showToast("Playing ${item.title}")
        }.onFailure {
            if (reqToken == audioPrepareToken) {
                playingAudioId = null
            }
            ToastManager.showToast("Could not play audio preview")
        }
    }

    // Initial load
    LaunchedEffect(Unit) {
        OptimisticFollowManager.initialize(context)
        if (allWorks.isEmpty()) {
            discoverVm.loadWorks()
        }
        if (trendingWorks.isEmpty()) {
            discoverVm.loadTrending()
        }
        launch(Dispatchers.IO) {
            runCatching { templateRepo.loadTemplates(limit = 30) }
            runCatching { storyTemplateRepo.loadTemplates(limit = 30) }
            val loadedTracks = runCatching { musicRepo.fetchActiveCatalog(context) }.getOrDefault(emptyList())
            if (loadedTracks.isNotEmpty()) {
                withContext(Dispatchers.Main) {
                    catalogTracks = loadedTracks
                }
            }
            val loaded = runCatching { discoverVm.repository.getSuggestedCreators(limit = 16) }.getOrDefault(emptyList())
            if (loaded.isNotEmpty()) {
                withContext(Dispatchers.Main) {
                    suggestedAccounts = loaded
                }
            }
        }
    }

    val filteredTemplates = remember(communityVideoTemplates, searchQuery) {
        val q = searchQuery.trim()
        if (q.isBlank()) {
            communityVideoTemplates
        } else {
            communityVideoTemplates.filter { tpl ->
                tpl.title.contains(q, ignoreCase = true) ||
                    tpl.description.contains(q, ignoreCase = true) ||
                    tpl.category.contains(q, ignoreCase = true) ||
                    tpl.authorDisplayName.contains(q, ignoreCase = true) ||
                    tpl.tags.any { it.contains(q, ignoreCase = true) }
            }
        }
    }

    val filteredStoryTemplates = remember(communityStoryTemplates, searchQuery) {
        val q = searchQuery.trim()
        if (q.isBlank()) {
            communityStoryTemplates
        } else {
            communityStoryTemplates.filter { stpl ->
                stpl.title.contains(q, ignoreCase = true) ||
                    stpl.prompt.contains(q, ignoreCase = true) ||
                    stpl.category.contains(q, ignoreCase = true) ||
                    stpl.authorDisplayName.contains(q, ignoreCase = true) ||
                    stpl.authorUsername.contains(q, ignoreCase = true)
            }
        }
    }

    val suggestedUidsSet = remember(suggestedAccounts) { suggestedAccounts.map { it.uid }.toSet() }
    LaunchedEffect(allWorks, suggestedUidsSet) {
        val missingUids = allWorks.asSequence()
            .map { it.creatorId }
            .filter {
                it.isNotBlank() &&
                    it != currentUid &&
                    it !in suggestedUidsSet &&
                    !hydratedAccountProfiles.containsKey(it)
            }
            .distinct()
            .take(12)
            .toList()
        if (missingUids.isNotEmpty()) {
            val fetched = withContext(Dispatchers.IO) {
                missingUids.mapNotNull { uid ->
                    runCatching { discoverVm.repository.getUserProfile(uid) }.getOrNull()
                }
            }
            if (fetched.isNotEmpty()) {
                fetched.forEach { profile ->
                    VerifiedBadgeRegistry.register(profile)
                    OnlineStatusManager.seedProfilePresence(profile)
                }
                hydratedAccountProfiles = hydratedAccountProfiles + fetched.associateBy { it.uid }
            }
        }
    }

    val candidateSuggestedAccounts = remember(suggestedAccounts, hydratedAccountProfiles, allWorks, currentUid) {
        val fromWorks = allWorks.asSequence()
            .filter { it.creatorId.isNotBlank() && it.creatorId != currentUid }
            .distinctBy { it.creatorId }
            .map { work ->
                hydratedAccountProfiles[work.creatorId] ?: UserProfile(
                    uid = work.creatorId,
                    username = work.authorUsername,
                    displayName = work.authorDisplayName,
                    avatarUrl = work.authorAvatarUrl,
                    verified = work.authorVerified,
                    verifiedTone = work.authorVerifiedTone,
                    bio = work.title.takeIf { it.isNotBlank() }.orEmpty()
                )
            }
            .toList()
        (suggestedAccounts + fromWorks)
            .filter { it.uid.isNotBlank() && it.uid != currentUid }
            .distinctBy { it.uid }
            .take(14)
    }

    DisposableEffect(candidateSuggestedAccounts) {
        val disposePresence = OnlineStatusManager.observeUsersPresence(
            candidateSuggestedAccounts.map { it.uid }
        )
        onDispose { disposePresence() }
    }

    val visibleSuggestedAccounts = remember(candidateSuggestedAccounts, dismissedSuggestionIds) {
        candidateSuggestedAccounts
            .filter { it.uid !in dismissedSuggestionIds }
            .take(12)
    }

    val discoverSections = remember(
        allWorks,
        trendingWorks,
        catalogTracks,
        communityVideoTemplates,
        communityStoryTemplates,
        candidateSuggestedAccounts,
        followingUserIds
    ) {
        buildExploreDiscoverSections(
            allWorks = allWorks,
            trendingWorks = trendingWorks,
            catalogTracks = catalogTracks,
            allTemplates = communityVideoTemplates,
            visibleSuggestedAccounts = candidateSuggestedAccounts,
            followingUserIds = followingUserIds,
            allStoryTemplates = communityStoryTemplates
        )
    }

    fun openSectionScrollFeed(title: String, posts: List<DiscoverPost>, initialPostId: String) {
        val cleanPosts = posts.filter { !it.isTakedown && !it.isArchived }.distinctBy { it.id }
        if (cleanPosts.isEmpty()) return
        stopInlineAudioPreview()
        activeSectionFeed = ExploreSectionFeedState(
            title = title,
            posts = cleanPosts,
            initialPostId = initialPostId
        )
    }

    fun openAudioScrollFeed(clickedItem: ExploreFeedCardItem) {
        val audioList = discoverSections.audioItems
        if (audioList.isEmpty()) return
        stopInlineAudioPreview()
        activeAudioScrollIndex = audioList.indexOfFirst { it.id == clickedItem.id }.coerceAtLeast(0)
    }

    fun openTemplateScrollFeed(templateId: String, storyFirst: Boolean = false) {
        if (templateId.isBlank()) return
        stopInlineAudioPreview()
        activeTemplateScrollConfig = templateId to storyFirst
    }

    fun handleToggleSuggestionFollow(targetUser: UserProfile, currentlyFollowing: Boolean) {
        val uid = currentUid ?: FirebaseAuth.getInstance().currentUser?.uid
        if (uid.isNullOrBlank()) {
            onRequireLogin()
            return
        }
        SoundManager.playReaction()
        OptimisticFollowManager.toggleFollow(
            currentUserId = uid,
            targetUserId = targetUser.uid,
            baseFollowing = currentlyFollowing
        )
        val handle = targetUser.username.ifBlank { targetUser.displayName.ifBlank { "creator" } }
        ToastManager.showToast(
            if (currentlyFollowing) "Unfollowed @$handle" else "Following @$handle"
        )
    }

    fun handleDismissSuggestion(targetUser: UserProfile) {
        SoundManager.playReaction()
        val updated = dismissedSuggestionIds + targetUser.uid
        dismissedSuggestionIds = updated
        prefs.edit().putString("explore_dismissed_suggested_uids", updated.joinToString("\u001F")).apply()
        ToastManager.showToast("Profile suggestion removed")
    }

    fun handleResetSuggestions() {
        SoundManager.playReaction()
        dismissedSuggestionIds = emptySet()
        prefs.edit().remove("explore_dismissed_suggested_uids").apply()
    }

    // Debounced User Search with instant local cache + parallel case-insensitive Firestore lookup
    LaunchedEffect(searchQuery, allWorks) {
        val q = searchQuery.trim()
        val cleanQ = q.removePrefix("@").trim()
        if (q.isBlank() || cleanQ.isBlank()) {
            userResults = emptyList()
            isSearchingUsers = false
            return@LaunchedEffect
        }
        // Instant 0ms local match from in-memory works to eliminate perceived latency
        val localMatches = allWorks.mapNotNull { work ->
            if (work.creatorId.isBlank()) null
            else {
                val uName = work.authorUsername
                val dName = work.authorDisplayName
                val matches = uName.contains(cleanQ, ignoreCase = true) ||
                              dName.contains(cleanQ, ignoreCase = true)
                if (matches) {
                    UserProfile(
                        uid = work.creatorId,
                        username = work.authorUsername,
                        displayName = work.authorDisplayName,
                        avatarUrl = work.authorAvatarUrl,
                        verified = work.authorVerified
                    )
                } else null
            }
        }.distinctBy { it.uid }

        userResults = localMatches
        isSearchingUsers = true
        delay(150)
        try {
            val remoteResults = withContext(Dispatchers.IO) {
                discoverVm.repository.searchUsers(q)
            }.filterNot { com.chroma.studio.data.SafetyBlockManager.isBlockedMutual(it.uid) }
            val filteredLocal = localMatches.filterNot { com.chroma.studio.data.SafetyBlockManager.isBlockedMutual(it.uid) }
            if (remoteResults.isNotEmpty()) {
                val remoteIds = remoteResults.map { it.uid }.toSet()
                userResults = remoteResults + filteredLocal.filter { it.uid !in remoteIds }
            } else {
                userResults = filteredLocal
            }
        } catch (_: Exception) {
            userResults = localMatches
        } finally {
            isSearchingUsers = false
        }
    }

    // Filtered Artworks by Query, Category & One UI Sort Order
    val filteredArtworks = remember(allWorks, trendingWorks, searchQuery, selectedCategory, sortOrder, followingUserIds) {
        val baseList = when (selectedCategory) {
            "Trending" -> if (trendingWorks.isNotEmpty()) trendingWorks else allWorks
            "Videos", "Flash" -> allWorks.filter { isVideoPost(it) }
            "Following" -> allWorks.filter { it.creatorId.isNotBlank() && it.creatorId in followingUserIds }.sortedByDescending { it.timestamp }
            "Newest" -> allWorks.sortedByDescending { it.timestamp }
            "Gradients" -> allWorks.filter { it.postType == "work" || it.title.contains("gradient", true) || it.tags.any { t -> t.contains("gradient", true) } }
            "Photos" -> allWorks.filter { it.postType == "image" || !it.imageUrl.isNullOrBlank() }
            "3D Meshes" -> allWorks.filter { it.title.contains("mesh", true) || it.title.contains("3d", true) || it.tags.any { t -> t.contains("mesh", true) || t.contains("3d", true) } }
            "Glassmorphism" -> allWorks.filter { it.title.contains("glass", true) || it.tags.any { t -> t.contains("glass", true) } }
            "Minimal" -> allWorks.filter { it.title.contains("minimal", true) || it.tags.any { t -> t.contains("minimal", true) } }
            "Cyberpunk" -> allWorks.filter { it.title.contains("cyber", true) || it.title.contains("neon", true) || it.tags.any { t -> t.contains("cyber", true) || t.contains("neon", true) } }
            "Aurora" -> allWorks.filter { it.title.contains("aurora", true) || it.tags.any { t -> t.contains("aurora", true) } }
            else -> allWorks
        }

        val q = searchQuery.trim().removePrefix("#").trim()
        val queriedList = (if (q.isBlank()) {
            baseList
        } else {
            baseList.filter {
                it.title.contains(q, ignoreCase = true) ||
                it.description.contains(q, ignoreCase = true) ||
                it.authorUsername.contains(q, ignoreCase = true) ||
                it.authorDisplayName.contains(q, ignoreCase = true) ||
                it.tags.any { tag -> tag.contains(q, ignoreCase = true) }
            }
        }).filterNot { com.chroma.studio.data.SafetyBlockManager.isHiddenInFeed(it.creatorId, currentUid) }

        when (sortOrder) {
            OneUiSortOrder.POPULAR -> queriedList
            OneUiSortOrder.LATEST -> queriedList.sortedByDescending { it.timestamp }
            OneUiSortOrder.MOST_LIKED -> queriedList.sortedByDescending { it.likesCount }
            OneUiSortOrder.MOST_REMIXED -> queriedList.sortedByDescending { it.remixCount }
        }
    }

    // Matching Community Tags from all posts
    val matchingTags = remember(searchQuery, allWorks) {
        val uniqueTags = allWorks.flatMap { it.tags }.filter { it.isNotBlank() }.distinct()
        if (searchQuery.isBlank()) {
            uniqueTags.take(15)
        } else {
            val q = searchQuery.trim().removePrefix("#").lowercase()
            uniqueTags.filter { it.lowercase().contains(q) }.take(15)
        }
    }

    val isSearchActive = searchQuery.isNotBlank() || isSearchFieldFocused

    LaunchedEffect(isSearchActive) {
        if (isSearchActive && playingAudioId != null) {
            stopInlineAudioPreview()
        }
    }

    // BackHandler: Hardware/system back dismisses search first
    BackHandler(enabled = isSearchActive) {
        searchQuery = ""
        isSearchFieldFocused = false
        focusManager.clearFocus()
    }

    fun handleUserClick(user: UserProfile) {
        historyManager.addSearch(user)
        searchHistory = historyManager.getSearchHistory()
        onNavigateToProfile(user.uid)
    }

    var refreshJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    fun handleRefresh() {
        if (isRefreshing || refreshJob?.isActive == true) return
        refreshJob = coroutineScope.launch {
            isRefreshing = true
            try {
                discoverVm.loadWorks()
                discoverVm.loadTrending()
                withContext(Dispatchers.IO) {
                    runCatching { templateRepo.loadTemplates(limit = 30) }
                    val refreshedTracks = runCatching { musicRepo.fetchActiveCatalog(context) }.getOrDefault(emptyList())
                    if (refreshedTracks.isNotEmpty()) {
                        withContext(Dispatchers.Main) {
                            catalogTracks = refreshedTracks
                        }
                    }
                    val refreshedCreators = runCatching { discoverVm.repository.getSuggestedCreators(limit = 16) }.getOrDefault(emptyList())
                    if (refreshedCreators.isNotEmpty()) {
                        withContext(Dispatchers.Main) {
                            suggestedAccounts = refreshedCreators
                        }
                    }
                }
                delay(350)
                SoundManager.playRefresh(context)
            } finally {
                isRefreshing = false
            }
        }
    }

    val density = LocalDensity.current
    var gradientStyle by remember {
        val savedName = prefs.getString("one_ui_gradient_style", OneUiGradientStyle.GALAXY_AI.name)
        mutableStateOf(
            try {
                OneUiGradientStyle.valueOf(savedName ?: "GALAXY_AI")
            } catch (_: Exception) {
                OneUiGradientStyle.GALAXY_AI
            }
        )
    }

    fun cycleGradientStyle() {
        val styles = OneUiGradientStyle.entries
        val next = styles[(styles.indexOf(gradientStyle) + 1) % styles.size]
        gradientStyle = next
        prefs.edit().putString("one_ui_gradient_style", next.name).apply()
        SoundManager.playReaction()
    }

    // ── Exact One UI Collapsing Header Engine (matching Message/Chat Tab) ──
    val expandedHeightDp = 240.dp
    val maxCollapsePx = remember(density) { with(density) { expandedHeightDp.toPx() } }

    // Restore exact collapsed/expanded fraction from SharedPreferences (default: expanded = 0f)
    var collapseOffsetPx by remember(maxCollapsePx) {
        val savedFraction = prefs.getFloat("oneui_search_appbar_collapse_fraction", 0f).coerceIn(0f, 1f)
        mutableFloatStateOf(savedFraction * maxCollapsePx)
    }

    // Persist state whenever the user leaves the screen (only when not temporarily collapsed by Search focus)
    val latestIsSearchActive by rememberUpdatedState(isSearchActive)
    DisposableEffect(Unit) {
        onDispose {
            if (!latestIsSearchActive) {
                val fraction = if (maxCollapsePx <= 0f) 0f else (collapseOffsetPx / maxCollapsePx).coerceIn(0f, 1f)
                prefs.edit().putFloat("oneui_search_appbar_collapse_fraction", fraction).apply()
            }
        }
    }

    val collapseProgress = remember(collapseOffsetPx, maxCollapsePx) {
        if (maxCollapsePx <= 0f) 0f else (collapseOffsetPx / maxCollapsePx).coerceIn(0f, 1f)
    }

    // Authentic Samsung One UI Two-Stage Title Crossfade + Expanded Gradient Alpha
    val currentViewingHeight = (maxCollapsePx - collapseOffsetPx).let { px ->
        with(density) { px.coerceAtLeast(0f).toDp() }
    }
    val largeTitleAlpha = (1f - (collapseProgress / 0.45f)).coerceIn(0f, 1f)
    val subtitleAlpha = (1f - (collapseProgress / 0.35f)).coerceIn(0f, 1f)
    val compactTitleAlpha = ((collapseProgress - 0.55f) / 0.45f).coerceIn(0f, 1f)
    val gradientAlpha = if (gradientStyle == OneUiGradientStyle.SOLID) {
        0f
    } else {
        (1f - (collapseProgress / 0.85f)).coerceIn(0f, 1f)
    }
    val toolbarBgAlpha = (collapseProgress * 0.94f).coerceIn(0f, 0.94f)

    var snapJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    fun animateSnapTo(targetFraction: Float, persistPreference: Boolean = true) {
        val clamped = targetFraction.coerceIn(0f, 1f)
        val targetPx = clamped * maxCollapsePx
        if (persistPreference) {
            prefs.edit().putFloat("oneui_search_appbar_collapse_fraction", clamped).apply()
        }
        snapJob?.cancel()
        snapJob = coroutineScope.launch {
            animate(
                initialValue = collapseOffsetPx,
                targetValue = targetPx,
                animationSpec = spring(
                    dampingRatio = 0.86f,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) { value, _ ->
                collapseOffsetPx = value
            }
        }
    }

    val gridState = rememberLazyListState()

    LaunchedEffect(selectedCategory) {
        if (gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 0) {
            gridState.scrollToItem(0)
        }
    }

    LaunchedEffect(isSearchActive) {
        if (isSearchActive) {
            animateSnapTo(1f, persistPreference = false)
        } else if (gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0) {
            val savedFraction = prefs.getFloat("oneui_search_appbar_collapse_fraction", 0f).coerceIn(0f, 1f)
            if (savedFraction < 0.5f) {
                animateSnapTo(0f, persistPreference = false)
            }
        }
    }

    // NestedScrollConnection with One UI Magnetic Auto-Snap Physics
    val nestedScrollConnection = remember(maxCollapsePx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.Drag && snapJob?.isActive == true) {
                    snapJob?.cancel()
                }
                val deltaY = available.y
                // Scrolling UP (finger moves up -> deltaY < 0): collapse header first
                if (deltaY < 0f && collapseOffsetPx < maxCollapsePx) {
                    val newOffset = (collapseOffsetPx - deltaY).coerceIn(0f, maxCollapsePx)
                    val consumedY = -(newOffset - collapseOffsetPx)
                    collapseOffsetPx = newOffset
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.Drag && snapJob?.isActive == true) {
                    snapJob?.cancel()
                }
                val deltaY = available.y
                val isAtTop = gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
                // Scrolling DOWN at top of list (deltaY > 0): expand header smoothly before pull-to-refresh
                if (deltaY > 0f && collapseOffsetPx > 0f && isAtTop) {
                    val newOffset = (collapseOffsetPx - deltaY).coerceIn(0f, maxCollapsePx)
                    val consumedY = -(newOffset - collapseOffsetPx)
                    collapseOffsetPx = newOffset
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                val progress = if (maxCollapsePx <= 0f) 0f else (collapseOffsetPx / maxCollapsePx)
                if (available.y < -300f && progress < 0.99f && progress > 0.05f) {
                    animateSnapTo(1f)
                    return Velocity(0f, available.y)
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                val progress = if (maxCollapsePx <= 0f) 0f else (collapseOffsetPx / maxCollapsePx)
                if (progress > 0.01f && progress < 0.99f) {
                    val isAtTop = gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
                    val targetFraction = when {
                        available.y < -300f -> 1f
                        available.y > 300f && isAtTop -> 0f
                        progress >= 0.5f -> 1f
                        else -> 0f
                    }
                    animateSnapTo(targetFraction)
                } else {
                    val snappedFraction = if (progress >= 0.5f) 1f else 0f
                    prefs.edit().putFloat("oneui_search_appbar_collapse_fraction", snappedFraction).apply()
                }
                return Velocity.Zero
            }
        }
    }

    OscellionHigTheme(darkTheme = isDark) {
        val higColors = OscellionHigTheme.colors
        val screenBgColor = if (isDark) Color(0xFF000000) else Color(0xFFF2F4F7)
        val textPrimary = higColors.labelPrimary
        val textDark = higColors.labelPrimary
        val textMuted = higColors.labelSecondary
        val cardBgColor = higColors.bgSurface
        val dividerColor = if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.05f)
        val activeAccent = if (gradientStyle == OneUiGradientStyle.SOLID) higColors.accent else gradientStyle.primaryColor
        val keyboardController = LocalSoftwareKeyboardController.current
        var isVoiceListening by remember { mutableStateOf(false) }
        var voiceSessionActive by remember { mutableStateOf(false) }
        val speechMgrListening by SpeechRecognitionManager.isListening.collectAsState()
        val speechMgrError by SpeechRecognitionManager.errorMessage.collectAsState()

        LaunchedEffect(speechMgrListening) {
            if (speechMgrListening) {
                voiceSessionActive = true
            } else if (voiceSessionActive) {
                isVoiceListening = false
                voiceSessionActive = false
            }
        }
        LaunchedEffect(speechMgrError) {
            val err = speechMgrError
            if (!err.isNullOrBlank() && (isVoiceListening || voiceSessionActive)) {
                isVoiceListening = false
                voiceSessionActive = false
                Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
            }
        }
        DisposableEffect(Unit) {
            onDispose {
                if (isVoiceListening) {
                    SpeechRecognitionManager.stopListening()
                }
            }
        }

        fun beginVoiceRecognition() {
            if (!SpeechRecognitionManager.isAvailable(context)) {
                Toast.makeText(context, "Voice search is unavailable on this device.", Toast.LENGTH_SHORT).show()
                isVoiceListening = false
                return
            }
            isVoiceListening = true
            SpeechRecognitionManager.startListening(
                context = context,
                onLivePartial = { partial ->
                    if (partial.isNotBlank()) {
                        searchQuery = partial
                    }
                },
                onFinalResult = { recognized ->
                    isVoiceListening = false
                    voiceSessionActive = false
                    if (recognized.isNotBlank()) {
                        searchQuery = recognized
                        recordTextQuery(recognized)
                        keyboardController?.hide()
                        focusManager.clearFocus()
                    }
                }
            )
        }

        val voicePermissionLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            if (granted) {
                beginVoiceRecognition()
            } else {
                isVoiceListening = false
                Toast.makeText(context, "Microphone permission is needed for voice search.", Toast.LENGTH_SHORT).show()
            }
        }
    val showScrollToTop by remember {
        derivedStateOf {
            gridState.firstVisibleItemIndex >= 2 && !isSearchActive
        }
    }
    val pullToRefreshState = rememberPullToRefreshState(positionalThreshold = 72.dp)
    var hasPullHapticFired by remember { mutableStateOf(false) }
    LaunchedEffect(pullToRefreshState.progress) {
        if (pullToRefreshState.progress >= 1f && !hasPullHapticFired && !isRefreshing) {
            hasPullHapticFired = true
            SoundManager.playReaction()
        } else if (pullToRefreshState.progress < 0.8f) {
            hasPullHapticFired = false
        }
    }
    if (pullToRefreshState.isRefreshing) {
        LaunchedEffect(Unit) {
            handleRefresh()
            delay(650)
            pullToRefreshState.endRefresh()
        }
    }

    // Dynamic Title text & auto-resize handling per One UI guidelines
    val resolvedHeaderTitle = remember(isSearchActive, searchQuery, useDynamicTitle, filteredArtworks.size, selectedCategory) {
        when {
            searchQuery.isNotBlank() -> "Results for \"${searchQuery.trim()}\""
            isSearchActive -> "Search"
            useDynamicTitle && selectedCategory != "All" -> "${filteredArtworks.size} in $selectedCategory"
            selectedCategory != "All" -> selectedCategory
            else -> "Explore"
        }
    }
    val resolvedHeaderSubtitle = remember(filteredArtworks.size, selectedCategory, isSearchActive) {
        when {
            isSearchActive -> "Find creators, templates & artworks"
            selectedCategory == "All" -> "Curated flashes, creators & templates"
            else -> "${filteredArtworks.size} items in $selectedCategory"
        }
    }

    // Auto-resize font size when title text is long (38.sp default matching Message/Chat header)
    val extendedTitleFontSize = remember(resolvedHeaderTitle) {
        when {
            resolvedHeaderTitle.length > 26 -> 24.sp
            resolvedHeaderTitle.length > 16 -> 30.sp
            else -> 38.sp
        }
    }

    // Only allow pull-to-refresh once the One UI header is fully expanded
    val gatedPullToRefreshConnection = remember(pullToRefreshState) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
                if (collapseOffsetPx <= 1f || pullToRefreshState.progress > 0f) {
                    pullToRefreshState.nestedScrollConnection.onPreScroll(available, source)
                } else Offset.Zero

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
                if (collapseOffsetPx <= 1f) pullToRefreshState.nestedScrollConnection.onPostScroll(consumed, available, source)
                else Offset.Zero

            override suspend fun onPreFling(available: Velocity): Velocity =
                if (collapseOffsetPx <= 1f) pullToRefreshState.nestedScrollConnection.onPreFling(available)
                else Velocity.Zero

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
                if (collapseOffsetPx <= 1f) pullToRefreshState.nestedScrollConnection.onPostFling(consumed, available)
                else Velocity.Zero
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(screenBgColor)
            .nestedScroll(gatedPullToRefreshConnection)
            .nestedScroll(nestedScrollConnection)
    ) {
        // Exact Chroma Studio System Header Backdrop
        ChromaOneUiHeaderBackdrop(
            expandedHeightDp = expandedHeightDp,
            collapseProgress = collapseProgress,
            gradientAlpha = gradientAlpha,
            isDark = isDark,
            screenBgColor = screenBgColor
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // Top Status Bar Spacer blending smoothly with the One UI toolbar background
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.statusBars)
                    .background(screenBgColor.copy(alpha = toolbarBgAlpha))
            )

            // 1. EXPANDED VIEWING AREA (Collapses smoothly on scroll: 240dp -> 0dp matching Message/Chat Header)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(currentViewingHeight)
                    .clipToBounds()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = { snapJob?.cancel() },
                            onDragEnd = {
                                val progress = if (maxCollapsePx <= 0f) 0f else (collapseOffsetPx / maxCollapsePx)
                                val targetFraction = if (progress >= 0.5f) 1f else 0f
                                animateSnapTo(targetFraction)
                            },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                collapseOffsetPx = (collapseOffsetPx - dragAmount).coerceIn(0f, maxCollapsePx)
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                if (largeTitleAlpha > 0.01f) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                            .graphicsLayer {
                                alpha = largeTitleAlpha
                                translationY = -collapseProgress * with(density) { 20.dp.toPx() }
                                val scale = 1f - (collapseProgress * 0.05f)
                                scaleX = scale
                                scaleY = scale
                            }
                    ) {
                        Text(
                            text = resolvedHeaderTitle,
                            fontSize = extendedTitleFontSize,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.6).sp,
                            color = textPrimary,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontFamily = InterFontFamily
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = resolvedHeaderSubtitle,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Normal,
                            color = textMuted,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontFamily = InterFontFamily,
                            modifier = Modifier.graphicsLayer { alpha = subtitleAlpha }
                        )
                    }
                }
            }

            // 2. STICKY COMPACT ONE UI TOOLBAR (Exact Match to Message/Chat Header)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(screenBgColor.copy(alpha = toolbarBgAlpha))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Left: Optional Search-mode Back chevron + Two-stage Compact Title
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (isSearchActive) {
                            IconButton(
                                onClick = {
                                    searchQuery = ""
                                    isSearchFieldFocused = false
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Lucide.ChevronLeft,
                                    contentDescription = "Exit search",
                                    tint = textPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(2.dp))
                        }

                        Text(
                            text = resolvedHeaderTitle,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = textDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.graphicsLayer {
                                alpha = compactTitleAlpha
                                translationY = (1f - compactTitleAlpha) * with(density) { 4.dp.toPx() }
                            }
                        )
                    }

                    // Right Action Control: Clean Three-Dot Menu holding Filter (> dropdown), Search, Scanner & Options with hairline <hr> dividers
                    var showFilterSubmenu by remember { mutableStateOf(false) }
                    Box {
                        IconButton(
                            onClick = {
                                SoundManager.playReaction()
                                showFilterSubmenu = false
                                showMoreOptionsMenu = true
                            },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Lucide.EllipsisVertical,
                                contentDescription = "More options",
                                tint = textDark,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IosDropdownMenu(
                            expanded = showMoreOptionsMenu,
                            onDismissRequest = {
                                showMoreOptionsMenu = false
                                showFilterSubmenu = false
                            },
                            minWidth = 236.dp,
                            maxWidth = 264.dp
                        ) {
                            AnimatedContent(
                                targetState = showFilterSubmenu,
                                transitionSpec = {
                                    if (targetState) {
                                        (slideInHorizontally(tween(180)) { it / 3 } + fadeIn(tween(180)))
                                            .togetherWith(slideOutHorizontally(tween(150)) { -it / 4 } + fadeOut(tween(140)))
                                    } else {
                                        (slideInHorizontally(tween(180)) { -it / 3 } + fadeIn(tween(180)))
                                            .togetherWith(slideOutHorizontally(tween(150)) { it / 4 } + fadeOut(tween(140)))
                                    }
                                },
                                label = "ExploreMoreMenuSubmenu"
                            ) { inFilterMenu ->
                                if (!inFilterMenu) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        IosDropdownSectionHeader(title = "QUICK ACTIONS")
                                        IosDropdownMenuDivider()

                                        IosDropdownMenuItem(
                                            text = "Search Creations & Users",
                                            icon = Lucide.Search,
                                            accentColor = activeAccent,
                                            onClick = {
                                                showMoreOptionsMenu = false
                                                isSearchFieldFocused = true
                                                coroutineScope.launch {
                                                    delay(150)
                                                    runCatching { searchFocusRequester.requestFocus() }
                                                    keyboardController?.show()
                                                }
                                            }
                                        )

                                        if (onOpenQrScanner != null) {
                                            IosDropdownMenuDivider()
                                            IosDropdownMenuItem(
                                                text = "Scan Profile QR",
                                                icon = Lucide.ScanLine,
                                                accentColor = activeAccent,
                                                onClick = {
                                                    showMoreOptionsMenu = false
                                                    onOpenQrScanner()
                                                }
                                            )
                                        }

                                        if (onOpenMusicPlayer != null) {
                                            IosDropdownMenuDivider()
                                            IosDropdownMenuItem(
                                                text = "Music Player",
                                                icon = Lucide.Music,
                                                accentColor = activeAccent,
                                                onClick = {
                                                    showMoreOptionsMenu = false
                                                    onOpenMusicPlayer()
                                                }
                                            )
                                        }

                                        IosDropdownMenuDivider()
                                        IosDropdownMenuItem(
                                            text = "Filter",
                                            badgeText = sortOrder.label,
                                            icon = Lucide.ChevronRight,
                                            accentColor = activeAccent,
                                            onClick = {
                                                showFilterSubmenu = true
                                            }
                                        )

                                        if (selectedCategory != "All") {
                                            IosDropdownMenuDivider()
                                            IosDropdownMenuItem(
                                                text = "Show All Categories",
                                                icon = Lucide.LayoutGrid,
                                                accentColor = activeAccent,
                                                onClick = {
                                                    selectedCategory = "All"
                                                    showMoreOptionsMenu = false
                                                }
                                            )
                                        }

                                        IosDropdownMenuDivider()
                                        IosDropdownMenuItem(
                                            text = "Refresh Feed",
                                            icon = Lucide.RotateCw,
                                            accentColor = activeAccent,
                                            onClick = {
                                                showMoreOptionsMenu = false
                                                handleRefresh()
                                            }
                                        )

                                        IosDropdownMenuDivider()
                                        IosDropdownMenuItem(
                                            text = "Theme: ${gradientStyle.label}",
                                            iconContent = {
                                                Box(
                                                    modifier = Modifier
                                                        .size(12.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (gradientStyle == OneUiGradientStyle.SOLID) colors.primary
                                                            else gradientStyle.orbColor
                                                        )
                                                )
                                            },
                                            onClick = {
                                                cycleGradientStyle()
                                            }
                                        )

                                        if (searchHistory.isNotEmpty() || recentTextQueries.isNotEmpty()) {
                                            IosDropdownMenuDivider()
                                            IosDropdownMenuItem(
                                                text = "Clear Search History",
                                                icon = Lucide.Trash2,
                                                isDestructive = true,
                                                onClick = {
                                                    showMoreOptionsMenu = false
                                                    showClearHistoryConfirmDialog = true
                                                }
                                            )
                                        }
                                    }
                                } else {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        IosDropdownMenuItem(
                                            text = "Filter By",
                                            badgeText = "Back",
                                            icon = Lucide.ChevronLeft,
                                            accentColor = activeAccent,
                                            onClick = {
                                                showFilterSubmenu = false
                                            }
                                        )
                                        OneUiSortOrder.entries.forEach { order ->
                                            IosDropdownMenuDivider()
                                            IosDropdownMenuItem(
                                                text = order.label,
                                                isSelected = order == sortOrder,
                                                accentColor = activeAccent,
                                                onClick = {
                                                    sortOrder = order
                                                    prefs.edit().putString("oneui_search_sort_order", order.name).apply()
                                                    showFilterSubmenu = false
                                                    showMoreOptionsMenu = false
                                                    ToastManager.showToast("Filtered by ${order.label}")
                                                }
                                            )
                                        }
                                        if (selectedCategory != "All") {
                                            IosDropdownMenuDivider()
                                            IosDropdownMenuItem(
                                                text = "All Categories",
                                                icon = Lucide.LayoutGrid,
                                                accentColor = activeAccent,
                                                onClick = {
                                                    selectedCategory = "All"
                                                    showFilterSubmenu = false
                                                    showMoreOptionsMenu = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Pinned Gradient Animated Search Bar below the One UI Compact Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AppleHigSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        onSearch = { submittedQuery ->
                            recordTextQuery(submittedQuery)
                            keyboardController?.hide()
                            focusManager.clearFocus()
                        },
                        placeholder = "Search creations, styles, creators...",
                        isListening = isVoiceListening,
                        onListeningChange = { active ->
                            if (active) {
                                val hasMicPermission = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasMicPermission) {
                                    beginVoiceRecognition()
                                } else {
                                    voicePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            } else {
                                SpeechRecognitionManager.stopListening()
                                isVoiceListening = false
                                voiceSessionActive = false
                            }
                        },
                        showSuggestions = false,
                        isDark = isDark,
                        focusRequester = searchFocusRequester,
                        onFocusChange = { focused ->
                            isSearchFieldFocused = focused
                        }
                    )
                }

                // Bottom Hairline Divider when Collapsed (> 85%)
                if (collapseProgress > 0.85f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(0.6.dp)
                            .background(dividerColor)
                    )
                }
            }

            // Pull to Refresh / Active Refreshing Indicator
            AnimatedVisibility(
                visible = isRefreshing || pullToRefreshState.isRefreshing || pullToRefreshState.progress > 0.25f,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    OscellionLoadingSpinner(color = activeAccent, modifier = Modifier.size(20.dp))
                }
            }

            // ── 5. Main Content: One UI Search Cards & Instagram-Style 3 * N Media Grid ──
            LazyColumn(
                state = gridState,
                contentPadding = PaddingValues(top = 8.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (isSearchActive) {
                    // ── 5A. In Search Mode: Apple HIG Segmented Scope Control ──
                    item {
                        OscellionSegmentedControl(
                            options = SearchScope.entries.map { it.label },
                            selectedOption = selectedScope.label,
                            onSelect = { label ->
                                SearchScope.entries.firstOrNull { it.label == label }?.let {
                                    selectedScope = it
                                }
                            },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                        )
                    }

                    // ── Search Mode: Dedicated Recent Search Cards + Separate Topics Card ──
                    if (searchQuery.isBlank()) {
                        val hasRecentHistory = searchHistory.isNotEmpty() || recentTextQueries.isNotEmpty()
                        if (hasRecentHistory) {
                            item(key = "recent_searches_header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 20.dp, top = 4.dp, bottom = 0.dp, end = 16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "RECENT SEARCHES",
                                        fontSize = 12.sp,
                                        letterSpacing = 0.6.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = textMuted,
                                        fontFamily = InterFontFamily
                                    )
                                    Text(
                                        text = "Clear all",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = activeAccent,
                                        fontFamily = InterFontFamily,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable { showClearHistoryConfirmDialog = true }
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            // Dedicated Card per Recent Text Query
                            items(
                                items = recentTextQueries.distinct(),
                                key = { recentQuery -> "recent_query_$recentQuery" }
                            ) { recentQuery ->
                                SearchHistoryItemCard(
                                    minHeight = 52.dp,
                                    onClick = {
                                        searchQuery = recentQuery
                                        recordTextQuery(recentQuery)
                                    },
                                    onRemove = { removeTextQuery(recentQuery) },
                                    removeContentDescription = "Remove query",
                                    leadingContent = {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(higColors.fillTertiary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Lucide.Clock,
                                                contentDescription = null,
                                                tint = textMuted,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    },
                                    titleContent = {
                                        Text(
                                            text = recentQuery,
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = textPrimary,
                                            fontFamily = InterFontFamily,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                )
                            }

                            // Dedicated Card per Recent Creator
                            items(
                                items = searchHistory.distinctBy { it.uid },
                                key = { recentUser -> "recent_user_${recentUser.uid}" }
                            ) { recentUser ->
                                SearchHistoryItemCard(
                                    minHeight = 56.dp,
                                    onClick = { handleUserClick(recentUser) },
                                    onRemove = {
                                        historyManager.removeSearch(recentUser.uid)
                                        searchHistory = historyManager.getSearchHistory()
                                    },
                                    removeContentDescription = "Remove",
                                    leadingContent = {
                                        IosAvatarView(
                                            name = recentUser.displayName.ifBlank { recentUser.username },
                                            avatarUrl = recentUser.avatarUrl,
                                            size = 36.dp
                                        )
                                    },
                                    titleContent = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = recentUser.displayName.ifBlank { recentUser.username },
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = textPrimary,
                                                fontFamily = InterFontFamily,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (recentUser.verified) {
                                                VerifiedBadge(
                                                    size = 13.dp,
                                                    tone = recentUser.verifiedTone,
                                                    userId = recentUser.uid
                                                )
                                            }
                                        }
                                    }
                                )
                            }
                        }

                        // Separate Topics Section Header + Dedicated Topics Card
                        item(key = "topics_header") {
                            Text(
                                text = "TOPICS",
                                fontSize = 12.sp,
                                letterSpacing = 0.6.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = textMuted,
                                fontFamily = InterFontFamily,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = 20.dp,
                                        end = 20.dp,
                                        top = if (hasRecentHistory) 8.dp else 4.dp,
                                        bottom = 0.dp
                                    )
                            )
                        }

                        item(key = "topics_card") {
                            val topicEntries = remember(matchingTags) {
                                val baseTopics = listOf(
                                    "Popular" to Lucide.Crown,
                                    "Videos" to Lucide.Film,
                                    "Gradients" to Lucide.Palette,
                                    "Photos" to Lucide.Image,
                                    "3D Meshes" to Lucide.Box,
                                    "Minimal" to Lucide.Sparkles,
                                    "Aurora" to Lucide.Sun,
                                    "Cyberpunk" to Lucide.Zap,
                                    "Neon" to Lucide.Flame,
                                    "Abstract" to Lucide.Layers
                                )
                                val extraTagEntries = matchingTags
                                    .map { it.removePrefix("#").replaceFirstChar { ch -> ch.uppercase() } }
                                    .filter { tag -> baseTopics.none { it.first.equals(tag, ignoreCase = true) } }
                                    .take(4)
                                    .map { it to Lucide.Compass }
                                (baseTopics + extraTagEntries).take(10)
                            }
                            OneUiHigFocusBlock(
                                cornerRadius = 24.dp,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier.padding(horizontal = 16.dp)
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    topicEntries.chunked(2).forEach { pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            pair.forEach { (label, iconVector) ->
                                                Row(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .clickable {
                                                            searchQuery = label
                                                            recordTextQuery(label)
                                                        }
                                                        .padding(horizontal = 10.dp, vertical = 11.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = iconVector,
                                                        contentDescription = null,
                                                        tint = textPrimary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Text(
                                                        text = label,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Normal,
                                                        color = textPrimary,
                                                        fontFamily = InterFontFamily,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            if (pair.size == 1) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (selectedScope == SearchScope.ALL || selectedScope == SearchScope.CREATORS) {
                            accountsSuggestionsSection(
                                keyPrefix = "search_suggestions",
                                accounts = visibleSuggestedAccounts,
                                followingUserIds = followingUserIds,
                                isDark = isDark,
                                textMuted = textMuted,
                                activeAccent = activeAccent,
                                hasDismissed = dismissedSuggestionIds.isNotEmpty(),
                                onResetDismissed = ::handleResetSuggestions,
                                onCardClick = ::handleUserClick,
                                onFollowClick = ::handleToggleSuggestionFollow,
                                onRemoveClick = ::handleDismissSuggestion
                            )
                        }
                        if (selectedScope == SearchScope.ALL || selectedScope == SearchScope.TEMPLATES) {
                            if (selectedScope == SearchScope.TEMPLATES && filteredTemplates.isEmpty() && filteredStoryTemplates.isEmpty()) {
                                item(key = "search_templates_empty_blank") {
                                    val emptyState = rememberAppleGraphicAnimationState()
                                    AppleEmptyTabState(
                                        graphic = {
                                            AppleTrendingFireGraphic(
                                                modifier = Modifier.size(140.dp),
                                                state = emptyState,
                                                enableClickToAnimate = true
                                            )
                                        },
                                        title = "No Community Templates",
                                        subtitle = "Published video and story templates from creators will appear here."
                                    )
                                }
                            } else {
                                if (filteredStoryTemplates.isNotEmpty()) {
                                    item(key = "search_blank_story_templates_rail") {
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = 16.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            items(filteredStoryTemplates, key = { "sb_stpl_${it.id}" }) { stpl ->
                                                Box(
                                                    modifier = Modifier
                                                        .width(120.dp)
                                                        .aspectRatio(9f / 16f)
                                                        .clip(RoundedCornerShape(16.dp))
                                                        .background(Brush.linearGradient(discoverGradientForKey(stpl.id)))
                                                        .clickable { openTemplateScrollFeed(stpl.id, storyFirst = true) }
                                                ) {
                                                    if (stpl.previewImageUrl.isNotBlank()) {
                                                        AsyncImage(
                                                            model = stpl.previewImageUrl,
                                                            contentDescription = stpl.title,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier.fillMaxSize()
                                                        )
                                                    }
                                                    Column(
                                                        modifier = Modifier
                                                            .align(Alignment.BottomStart)
                                                            .fillMaxWidth()
                                                            .background(Color.Black.copy(alpha = 0.56f))
                                                            .padding(8.dp)
                                                    ) {
                                                        Text(stpl.title, color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        Text("Story Template", color = Color(0xFF93C5FD), fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                videoTemplatesSection(
                                    keyPrefix = "search_empty_templates",
                                    templates = filteredTemplates,
                                    isDark = isDark,
                                    textMuted = textMuted,
                                    activeAccent = activeAccent,
                                    showAsGrid = (selectedScope == SearchScope.TEMPLATES),
                                    onSeeAllClick = if (selectedScope == SearchScope.ALL) {
                                        { selectedScope = SearchScope.TEMPLATES }
                                    } else null,
                                    onTemplateClick = { tpl -> openTemplateScrollFeed(tpl.id, storyFirst = false) }
                                )
                            }
                        }
                    }

                    if (searchQuery.isNotBlank() && (selectedScope == SearchScope.ALL || selectedScope == SearchScope.TEMPLATES)) {
                        if (selectedScope == SearchScope.TEMPLATES && filteredTemplates.isEmpty() && filteredStoryTemplates.isEmpty()) {
                            item(key = "search_templates_empty_query") {
                                val emptyState = rememberAppleGraphicAnimationState()
                                AppleEmptyTabState(
                                    graphic = {
                                        AppleTrendingFireGraphic(
                                            modifier = Modifier.size(140.dp),
                                            state = emptyState,
                                            enableClickToAnimate = true
                                        )
                                    },
                                    title = "No Templates Found",
                                    subtitle = "No community template matched \"$searchQuery\"."
                                )
                            }
                        } else {
                            if (filteredStoryTemplates.isNotEmpty()) {
                                item(key = "search_query_story_templates_rail") {
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        items(filteredStoryTemplates, key = { "sq_stpl_${it.id}" }) { stpl ->
                                            Box(
                                                modifier = Modifier
                                                    .width(120.dp)
                                                    .aspectRatio(9f / 16f)
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .background(Brush.linearGradient(discoverGradientForKey(stpl.id)))
                                                    .clickable { openTemplateScrollFeed(stpl.id, storyFirst = true) }
                                            ) {
                                                if (stpl.previewImageUrl.isNotBlank()) {
                                                    AsyncImage(
                                                        model = stpl.previewImageUrl,
                                                        contentDescription = stpl.title,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                                Column(
                                                    modifier = Modifier
                                                        .align(Alignment.BottomStart)
                                                        .fillMaxWidth()
                                                        .background(Color.Black.copy(alpha = 0.56f))
                                                        .padding(8.dp)
                                                ) {
                                                    Text(stpl.title, color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text("Story Template", color = Color(0xFF93C5FD), fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            videoTemplatesSection(
                                keyPrefix = "search_query_templates",
                                templates = filteredTemplates,
                                isDark = isDark,
                                textMuted = textMuted,
                                activeAccent = activeAccent,
                                showAsGrid = (selectedScope == SearchScope.TEMPLATES),
                                onTemplateClick = { tpl -> openTemplateScrollFeed(tpl.id, storyFirst = false) }
                            )
                        }
                    }

                    // ── Search Mode: Creators Section (Borderless Apple Card + HR Lines) ──
                    if (selectedScope == SearchScope.ALL || selectedScope == SearchScope.CREATORS) {
                        if (isSearchingUsers && userResults.isEmpty()) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = activeAccent,
                                        modifier = Modifier.size(24.dp),
                                        strokeWidth = 2.dp
                                    )
                                }
                            }
                        } else if (userResults.isNotEmpty()) {
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 20.dp, top = 4.dp, bottom = 2.dp, end = 20.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "CREATORS (${userResults.size})",
                                        fontSize = 12.sp,
                                        letterSpacing = 0.6.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = textMuted,
                                        fontFamily = InterFontFamily
                                    )
                                    if (isSearchingUsers) {
                                        CircularProgressIndicator(
                                            color = activeAccent,
                                            modifier = Modifier.size(14.dp),
                                            strokeWidth = 1.5.dp
                                        )
                                    }
                                }
                            }
                            item(key = "search_users_inset_group") {
                                OneUiHigFocusBlock(
                                    cornerRadius = 24.dp,
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                ) {
                                    userResults.forEachIndexed { index, user ->
                                        CreatorSearchResultCard(
                                            user = user,
                                            searchQuery = searchQuery,
                                            colors = colors,
                                            accentColor = activeAccent,
                                            groupedRow = true,
                                            onClick = { handleUserClick(user) }
                                        )
                                        if (index < userResults.lastIndex) {
                                            OscellionHairlineDivider(insetStart = 72.dp)
                                        }
                                    }
                                }
                            }
                        } else if (selectedScope == SearchScope.CREATORS && !isSearchingUsers && searchQuery.isNotBlank()) {
                            item {
                                val emptyState = rememberAppleGraphicAnimationState()
                                AppleEmptyTabState(
                                    graphic = {
                                        AppleHeartHandshakeGraphic(
                                            modifier = Modifier.size(140.dp),
                                            state = emptyState,
                                            enableClickToAnimate = true
                                        )
                                    },
                                    title = "No Creators Found",
                                    subtitle = "No creator matched \"$searchQuery\""
                                )
                            }
                        }
                    }

                    // ── Search Mode: Matching Tags (3 * N Apple Table Card + HR Lines) ──
                    if ((selectedScope == SearchScope.ALL || selectedScope == SearchScope.TAGS) && matchingTags.isNotEmpty() && searchQuery.isNotBlank()) {
                        item {
                            OneUiHigFocusBlock(
                                cornerRadius = 22.dp,
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.padding(horizontal = 16.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "TAGS & TOPICS",
                                        fontSize = 11.5.sp,
                                        letterSpacing = 0.6.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = textMuted,
                                        fontFamily = InterFontFamily
                                    )
                                    Text(
                                        text = "${matchingTags.size}",
                                        fontSize = 11.5.sp,
                                        color = textMuted,
                                        fontFamily = InterFontFamily,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                }
                                OscellionHairlineDivider(insetStart = 0.dp)
                                AppleThreeColumnTagTable(
                                    items = matchingTags.take(9),
                                    accentColor = activeAccent,
                                    searchQuery = searchQuery,
                                    prefixHash = true,
                                    onItemClick = { cleanTag ->
                                        searchQuery = cleanTag
                                        recordTextQuery(cleanTag)
                                    }
                                )
                            }
                        }
                    }

                    // ── Search Mode: Artworks Header & 3 * N Instagram Grid ──
                    if ((selectedScope == SearchScope.ALL || selectedScope == SearchScope.ARTWORKS) && (searchQuery.isNotBlank() || selectedScope == SearchScope.ARTWORKS)) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Artworks (${filteredArtworks.size})",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = textMuted,
                                        fontFamily = InterFontFamily
                                    )
                                    if (selectedCategory != "All") {
                                        Row(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(activeAccent.copy(alpha = if (isDark) 0.18f else 0.10f))
                                                .clickable { selectedCategory = "All" }
                                                .padding(horizontal = 9.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = selectedCategory,
                                                color = activeAccent,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Icon(
                                                imageVector = Lucide.X,
                                                contentDescription = "Clear category",
                                                tint = activeAccent,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                    }
                                }
                                Box {
                                    Row(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(higColors.fillTertiary)
                                            .clickable { showSortMenu = true }
                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Lucide.ArrowUpDown,
                                            contentDescription = "Sort order",
                                            tint = activeAccent,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = sortOrder.label,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = activeAccent,
                                            fontFamily = InterFontFamily
                                        )
                                    }
                                    IosDropdownMenu(
                                        expanded = showSortMenu,
                                        onDismissRequest = { showSortMenu = false },
                                        minWidth = 188.dp
                                    ) {
                                        OneUiSortOrder.entries.forEachIndexed { idx, order ->
                                            IosDropdownMenuItem(
                                                text = order.label,
                                                isSelected = order == sortOrder,
                                                accentColor = activeAccent,
                                                onClick = {
                                                    sortOrder = order
                                                    prefs.edit().putString("oneui_search_sort_order", order.name).apply()
                                                    showSortMenu = false
                                                }
                                            )
                                            if (idx < OneUiSortOrder.entries.lastIndex) {
                                                IosDropdownMenuDivider()
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (filteredArtworks.isEmpty() && !isSearchingUsers && userResults.isEmpty() && selectedScope == SearchScope.ALL && searchQuery.isNotBlank()) {
                            item {
                                val emptyState = rememberAppleGraphicAnimationState()
                                AppleEmptyTabState(
                                    graphic = {
                                        AppleTrendingFireGraphic(
                                            modifier = Modifier.size(140.dp),
                                            state = emptyState,
                                            enableClickToAnimate = true
                                        )
                                    },
                                    title = "No Results Found",
                                    subtitle = "We couldn't find anything matching \"$searchQuery\""
                                )
                            }
                        } else if (filteredArtworks.isEmpty() && selectedScope == SearchScope.ARTWORKS && searchQuery.isNotBlank()) {
                            item {
                                val emptyState = rememberAppleGraphicAnimationState()
                                AppleEmptyTabState(
                                    graphic = {
                                        AppleTrendingFireGraphic(
                                            modifier = Modifier.size(140.dp),
                                            state = emptyState,
                                            enableClickToAnimate = true
                                        )
                                    },
                                    title = "No Artworks Found",
                                    subtitle = "Try searching for different keywords or styles."
                                )
                            }
                        } else {
                            exploreArtworkTableRows(
                                keyPrefix = "search_art",
                                artworks = filteredArtworks,
                                repository = repository,
                                likedWorkIds = likedWorkIds,
                                searchQuery = searchQuery,
                                accentColor = activeAccent,
                                onCardClick = { work ->
                                    recordTextQuery(searchQuery)
                                    val title = searchQuery.trim().let { q ->
                                        if (q.isNotBlank()) "Results for \"$q\"" else "Explore"
                                    }
                                    openSectionScrollFeed(title, filteredArtworks, work.id)
                                },
                                onDoubleTapLike = { work ->
                                    val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
                                    if (!uid.isNullOrBlank()) {
                                        discoverVm.toggleLike(work.id, uid, forceLike = true)
                                    }
                                }
                            )
                        }
                    }
                } else {
                    // ── 5B. In Explore Mode: Clean System-Blue Category Capsules ──
                    item(key = "explore_category_chips") {
                        val chipBorder = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFE5E7EB)
                        val activeChipBlue = if (isDark) Color(0xFF007AFF) else Color(0xFF0066C0)
                        val inactiveChipBg = if (isDark) higColors.fillTertiary else Color(0xFFF8FAFC)
                        val iconTintInactive = if (isDark) Color(0xFF38BDF8) else Color(0xFF007AFF)

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier.padding(top = 2.dp, bottom = 6.dp)
                        ) {
                            items(EXPLORE_CATEGORIES) { filter ->
                                val isSelected = filter == selectedCategory
                                val chipBg = if (isSelected) activeChipBlue else inactiveChipBg
                                val chipIcon = when (filter) {
                                    "All" -> Lucide.Sparkles
                                    "Flash" -> Lucide.Zap
                                    "Templates" -> Lucide.Layers
                                    "Audio" -> Lucide.Music
                                    "Creators" -> Lucide.UserPlus
                                    "Following" -> Lucide.Users
                                    "Photos" -> Lucide.Image
                                    "Newest" -> Lucide.Clock
                                    "Trending" -> Lucide.Flame
                                    else -> null
                                }
                                Box(
                                    modifier = Modifier
                                        .height(30.dp)
                                        .clip(CircleShape)
                                        .background(chipBg)
                                        .then(
                                            if (!isSelected) Modifier.border(1.dp, chipBorder, CircleShape)
                                            else Modifier
                                        )
                                        .clickable {
                                            selectedCategory = filter
                                            SoundManager.playTap(context)
                                        }
                                        .padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (chipIcon != null) {
                                            Icon(
                                                imageVector = chipIcon,
                                                contentDescription = null,
                                                tint = if (isSelected) Color.White else iconTintInactive,
                                                modifier = Modifier.size(12.5.dp)
                                            )
                                        }
                                        Text(
                                            text = filter,
                                            color = if (isSelected) Color.White else textDark,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                            fontFamily = InterFontFamily
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (selectedCategory == "All") {
                        // ── Structured 7-Section Discover Feed Layout ──────────────
                        // 1. Trending Flash (9:16)
                        exploreVerticalCardsRailSection(
                            keyPrefix = "discover_flash",
                            title = "Trending Flash",
                            icon = Lucide.Zap,
                            items = discoverSections.flashItems,
                            playingAudioId = playingAudioId,
                            isDark = isDark,
                            onSeeAllClick = { selectedCategory = "Flash" },
                            onCardClick = { clickedItem ->
                                val posts = discoverSections.flashItems.mapNotNull { it.post }
                                val targetId = clickedItem.post?.id
                                if (targetId != null && posts.isNotEmpty()) {
                                    openSectionScrollFeed("Trending Flash", posts, targetId)
                                } else {
                                    selectedDiscoverPreviewItem = clickedItem
                                }
                            }
                        )

                        // 2. Suggested Accounts — Top Compact 4:3 Rail (184x138 dp)
                        exploreSuggestedAccounts4x3RailSection(
                            keyPrefix = "discover_top_accounts",
                            accounts = discoverSections.topSuggestedAccounts,
                            dismissedIds = dismissedSuggestionIds,
                            followingUserIds = followingUserIds,
                            isDark = isDark,
                            hasAnyDismissed = discoverSections.topSuggestedAccounts.any { it.uid in dismissedSuggestionIds },
                            onSeeAllClick = { selectedCategory = "Creators" },
                            onRestoreClick = ::handleResetSuggestions,
                            onCardClick = ::handleUserClick,
                            onFollowToggle = ::handleToggleSuggestionFollow,
                            onRemoveClick = ::handleDismissSuggestion
                        )

                        // 3. Trending Audio (9:16 with inline Play/Pause & equalizer)
                        exploreVerticalCardsRailSection(
                            keyPrefix = "discover_audio",
                            title = "Trending Audio",
                            icon = Lucide.Music,
                            items = discoverSections.audioItems,
                            playingAudioId = playingAudioId,
                            isDark = isDark,
                            onSeeAllClick = { selectedCategory = "Audio" },
                            onCardClick = ::openAudioScrollFeed,
                            onAudioToggle = ::toggleDiscoverAudioPreview
                        )

                        // 4. Trending Templates (9:16)
                        exploreVerticalCardsRailSection(
                            keyPrefix = "discover_templates",
                            title = "Trending Templates",
                            icon = Lucide.Layers,
                            items = discoverSections.templateItems,
                            playingAudioId = playingAudioId,
                            isDark = isDark,
                            onSeeAllClick = { selectedCategory = "Templates" },
                            onCardClick = { item ->
                                item.template?.let { openTemplateScrollFeed(it.id, storyFirst = false) }
                                    ?: item.storyTemplate?.let { openTemplateScrollFeed(it.id, storyFirst = true) }
                                    ?: run { selectedDiscoverPreviewItem = item }
                            }
                        )

                        // 5. Latest Updates from your followers (9:16)
                        exploreVerticalCardsRailSection(
                            keyPrefix = "discover_followers",
                            title = "Latest Updates from your followers",
                            icon = Lucide.Users,
                            items = discoverSections.followerItems,
                            playingAudioId = playingAudioId,
                            isDark = isDark,
                            onSeeAllClick = { selectedCategory = "Following" },
                            onCardClick = { clickedItem ->
                                val posts = discoverSections.followerItems.mapNotNull { it.post }
                                val targetId = clickedItem.post?.id
                                if (targetId != null && posts.isNotEmpty()) {
                                    openSectionScrollFeed("Followers Updates", posts, targetId)
                                } else {
                                    selectedDiscoverPreviewItem = clickedItem
                                }
                            }
                        )

                        // 6. Newest Updates (9:16)
                        exploreVerticalCardsRailSection(
                            keyPrefix = "discover_newest",
                            title = "Newest Updates",
                            icon = Lucide.Sparkles,
                            items = discoverSections.newestItems,
                            playingAudioId = playingAudioId,
                            isDark = isDark,
                            onSeeAllClick = { selectedCategory = "Newest" },
                            onCardClick = { clickedItem ->
                                val posts = discoverSections.newestItems.mapNotNull { it.post }
                                val targetId = clickedItem.post?.id
                                if (targetId != null && posts.isNotEmpty()) {
                                    openSectionScrollFeed("Newest Updates", posts, targetId)
                                } else {
                                    selectedDiscoverPreviewItem = clickedItem
                                }
                            }
                        )

                        // 7. Suggested Accounts — Bottom Compact 4:3 Rail (184x138 dp)
                        exploreSuggestedAccounts4x3RailSection(
                            keyPrefix = "discover_bottom_accounts",
                            accounts = discoverSections.bottomSuggestedAccounts,
                            dismissedIds = dismissedSuggestionIds,
                            followingUserIds = followingUserIds,
                            isDark = isDark,
                            hasAnyDismissed = discoverSections.bottomSuggestedAccounts.any { it.uid in dismissedSuggestionIds },
                            onSeeAllClick = { selectedCategory = "Creators" },
                            onRestoreClick = ::handleResetSuggestions,
                            onCardClick = ::handleUserClick,
                            onFollowToggle = ::handleToggleSuggestionFollow,
                            onRemoveClick = ::handleDismissSuggestion
                        )
                    } else if (selectedCategory == "Trending") {
                        accountsSuggestionsSection(
                            keyPrefix = "explore_suggestions",
                            accounts = visibleSuggestedAccounts,
                            followingUserIds = followingUserIds,
                            isDark = isDark,
                            textMuted = textMuted,
                            activeAccent = activeAccent,
                            hasDismissed = dismissedSuggestionIds.isNotEmpty(),
                            onResetDismissed = ::handleResetSuggestions,
                            onCardClick = ::handleUserClick,
                            onFollowClick = ::handleToggleSuggestionFollow,
                            onRemoveClick = ::handleDismissSuggestion
                        )
                        videoTemplatesSection(
                            keyPrefix = "explore_trending_templates",
                            templates = communityVideoTemplates,
                            isDark = isDark,
                            textMuted = textMuted,
                            activeAccent = activeAccent,
                            showAsGrid = false,
                            onSeeAllClick = { selectedCategory = "Templates" },
                            onTemplateClick = { tpl -> openTemplateScrollFeed(tpl.id, storyFirst = false) }
                        )
                    } else if (selectedCategory == "Templates") {
                        val templateFilterOptions = listOf(
                            "All", "Video", "Story", "Trending", "Flash", "Cinematic", "Velocity", "Retro", "Travel", "Aesthetic"
                        )
                        val visibleStoryTemplates = when (selectedTemplateFilterChip) {
                            "Video" -> emptyList()
                            "All", "Story" -> communityStoryTemplates
                            else -> communityStoryTemplates.filter {
                                it.category.equals(selectedTemplateFilterChip, ignoreCase = true) ||
                                    it.title.contains(selectedTemplateFilterChip, ignoreCase = true)
                            }
                        }
                        val visibleVideoTemplates = when (selectedTemplateFilterChip) {
                            "Story" -> emptyList()
                            "All", "Video" -> communityVideoTemplates
                            else -> communityVideoTemplates.filter { tpl ->
                                tpl.category.equals(selectedTemplateFilterChip, ignoreCase = true) ||
                                    tpl.tags.any { t -> t.equals(selectedTemplateFilterChip, ignoreCase = true) }
                            }
                        }
                        item(key = "templates_filter_bar") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(activeAccent)
                                        .clickable(onClick = onOpenVideoTemplateEditor)
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Lucide.Sparkles, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                    Text("Create", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    items(templateFilterOptions) { chip ->
                                        val selected = selectedTemplateFilterChip == chip
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(
                                                    if (selected) activeAccent.copy(alpha = 0.18f)
                                                    else if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFE5E5EA)
                                                )
                                                .border(
                                                    0.75.dp,
                                                    if (selected) activeAccent else Color.Transparent,
                                                    CircleShape
                                                )
                                                .clickable { selectedTemplateFilterChip = chip }
                                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                        ) {
                                            Text(
                                                text = chip,
                                                fontSize = 12.sp,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                color = if (selected) activeAccent else if (isDark) Color.White else Color(0xFF1C1C1E)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (visibleStoryTemplates.isEmpty() && visibleVideoTemplates.isEmpty()) {
                            item(key = "explore_templates_empty_state") {
                                val emptyState = rememberAppleGraphicAnimationState()
                                AppleEmptyTabState(
                                    graphic = {
                                        AppleTrendingFireGraphic(
                                            modifier = Modifier.size(150.dp),
                                            state = emptyState,
                                            enableClickToAnimate = true
                                        )
                                    },
                                    title = "No Community Templates Yet",
                                    subtitle = "Creator-published story and video templates will appear here."
                                )
                            }
                        } else {
                            if (visibleStoryTemplates.isNotEmpty()) {
                                item(key = "story_templates_header") {
                                    ExploreDiscoverSectionHeader(
                                        title = "Story Templates (Photo & Short Video)",
                                        icon = Lucide.Sparkles,
                                        isDark = isDark,
                                        actionLabel = "Create Story",
                                        onSeeAllClick = onOpenStoryTemplateEditor
                                    )
                                }
                                item(key = "story_templates_rail") {
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        items(visibleStoryTemplates, key = { "stpl_${it.id}" }) { stpl ->
                                            Box(
                                                modifier = Modifier
                                                    .width(126.dp)
                                                    .aspectRatio(9f / 16f)
                                                    .clip(RoundedCornerShape(18.dp))
                                                    .background(
                                                        Brush.linearGradient(discoverGradientForKey(stpl.id))
                                                    )
                                                    .clickable {
                                                        openTemplateScrollFeed(stpl.id, storyFirst = true)
                                                    }
                                            ) {
                                                if (stpl.previewImageUrl.isNotBlank()) {
                                                    AsyncImage(
                                                        model = stpl.previewImageUrl,
                                                        contentDescription = stpl.title,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .background(
                                                            Brush.verticalGradient(
                                                                listOf(
                                                                    Color.Black.copy(alpha = 0.25f),
                                                                    Color.Transparent,
                                                                    Color.Black.copy(alpha = 0.80f)
                                                                )
                                                            )
                                                        )
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopStart)
                                                        .padding(8.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(0xFF007AFF))
                                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = "Story",
                                                        color = Color.White,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                                Column(
                                                    modifier = Modifier
                                                        .align(Alignment.BottomStart)
                                                        .padding(10.dp),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Text(
                                                        text = stpl.title,
                                                        color = Color.White,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "Use · Photo/Video",
                                                        color = Color(0xFF93C5FD),
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            videoTemplatesSection(
                                keyPrefix = "explore_templates",
                                templates = visibleVideoTemplates,
                                isDark = isDark,
                                textMuted = textMuted,
                                activeAccent = activeAccent,
                                showAsGrid = true,
                                onSeeAllClick = null,
                                onTemplateClick = { tpl -> openTemplateScrollFeed(tpl.id, storyFirst = false) }
                            )
                        }
                    } else if (selectedCategory == "Creators") {
                        item(key = "creators_see_all_header") {
                            ExploreDiscoverSectionHeader(
                                title = "Suggested Accounts",
                                icon = Lucide.UserPlus,
                                isDark = isDark,
                                showRestore = dismissedSuggestionIds.isNotEmpty(),
                                actionLabel = "All Discover",
                                showActionChevron = false,
                                onSeeAllClick = { selectedCategory = "All" },
                                onRestoreClick = ::handleResetSuggestions
                            )
                        }
                        if (visibleSuggestedAccounts.isEmpty()) {
                            item(key = "creators_empty_state") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(if (isDark) Color(0xFF1E1E24) else Color(0xFFF8FAFC))
                                        .border(1.dp, dividerColor, RoundedCornerShape(18.dp))
                                        .padding(20.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "No suggested accounts left",
                                            color = textPrimary,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = InterFontFamily
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(Color(0xFF0066C0))
                                                .clickable(onClick = ::handleResetSuggestions)
                                                .padding(horizontal = 16.dp, vertical = 7.dp)
                                        ) {
                                            Text(
                                                text = "Restore Accounts",
                                                color = Color.White,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                fontFamily = InterFontFamily
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            items(visibleSuggestedAccounts.chunked(2), key = { row -> "creators_row_${row.first().uid}" }) { rowAccounts ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowAccounts.forEach { account ->
                                        val isFollowing = followingUserIds.contains(account.uid)
                                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                            ExploreCompactProfileCard4x3(
                                                user = account,
                                                isFollowing = isFollowing,
                                                isDark = isDark,
                                                onCardClick = { handleUserClick(account) },
                                                onFollowClick = { handleToggleSuggestionFollow(account, isFollowing) },
                                                onRemoveClick = { handleDismissSuggestion(account) },
                                                cardWidth = androidx.compose.ui.unit.Dp.Unspecified,
                                                cardHeight = 156.dp
                                            )
                                        }
                                    }
                                    if (rowAccounts.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    } else if (selectedCategory == "Audio") {
                        item(key = "audio_see_all_header") {
                            ExploreDiscoverSectionHeader(
                                title = "Trending Audio",
                                icon = Lucide.Music,
                                isDark = isDark,
                                actionLabel = "All Discover",
                                showActionChevron = false,
                                onSeeAllClick = { selectedCategory = "All" }
                            )
                        }
                        items(discoverSections.audioItems, key = { "audio_full_${it.id}" }) { audioItem ->
                            val isPlaying = playingAudioId == audioItem.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (isDark) Color(0xFF17171A) else Color(0xFFF8FAFC))
                                    .border(1.dp, if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFE5E7EB), RoundedCornerShape(16.dp))
                                    .clickable { openAudioScrollFeed(audioItem) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Brush.linearGradient(audioItem.gradientColors))
                                        .clickable { toggleDiscoverAudioPreview(audioItem) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (audioItem.imageUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = audioItem.imageUrl,
                                            contentDescription = audioItem.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(if (isPlaying) Color(0xFF007AFF) else Color.Black.copy(alpha = 0.50f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isPlaying) Lucide.Pause else Lucide.Play,
                                            contentDescription = if (isPlaying) "Pause" else "Play",
                                            tint = Color.White,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = audioItem.title,
                                        color = textPrimary,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = InterFontFamily,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${audioItem.meta} · ${audioItem.badge}",
                                        color = textMuted,
                                        fontSize = 11.5.sp,
                                        fontFamily = InterFontFamily,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color(0xFF007AFF))
                                        .clickable {
                                            audioItem.musicTrack?.let {
                                                PendingMusicHandoff.set(it.toAttachedSelection())
                                                ToastManager.showToast("Using \"${it.title}\" — ready in Studio!")
                                            } ?: run {
                                                selectedDiscoverPreviewItem = audioItem
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "Use Audio",
                                        color = Color.White,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = InterFontFamily
                                    )
                                }
                            }
                        }
                    }

                    if (selectedCategory == "Flash") {
                        // Dedicated sharp-corner 2-column Flash Video grid matching the 5px card spacing
                        val flashGridWorks = filteredArtworks.filter { com.chroma.studio.ui.components.isDiscoverVideoPost(it) }
                            .ifEmpty { filteredArtworks }
                        if (flashGridWorks.isEmpty()) {
                            item {
                                val emptyState = rememberAppleGraphicAnimationState()
                                AppleEmptyTabState(
                                    graphic = {
                                        AppleTrendingFireGraphic(
                                            modifier = Modifier.size(150.dp),
                                            state = emptyState,
                                            enableClickToAnimate = true
                                        )
                                    },
                                    title = "No Flash Videos",
                                    subtitle = "No Flash videos found right now."
                                )
                            }
                        } else {
                            val flashRows = flashGridWorks.chunked(2)
                            itemsIndexed(
                                items = flashRows,
                                key = { idx, row -> "explore_flash_row_${idx}_${row.firstOrNull()?.id ?: ""}" }
                            ) { rowIndex, rowWorks ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowWorks.forEachIndexed { colIdx, post ->
                                        val handle = post.authorUsername.ifBlank { post.authorDisplayName.ifBlank { "creator" } }
                                        val viewsOrLikes = maxOf(post.likesCount + post.shareCount * 3 + post.downloadCount * 2, post.likesCount)
                                        val durSec = if (post.musicDurationSec > 0) post.musicDurationSec else 15
                                        com.chroma.studio.ui.components.ExploreFlashVideoCard(
                                            title = post.title.ifBlank { "Flash by @$handle" },
                                            authorUsername = "@$handle",
                                            authorAvatarUrl = post.authorAvatarUrl.takeIf { it.isNotBlank() },
                                            authorVerified = post.authorVerified,
                                            authorVerifiedTone = post.authorVerifiedTone,
                                            authorId = post.creatorId,
                                            viewsLabel = com.chroma.studio.ui.components.formatCompactMetric(viewsOrLikes),
                                            durationLabel = com.chroma.studio.ui.components.formatDurationClock(durSec),
                                            imageUrl = com.chroma.studio.ui.components.resolvePostCoverUrl(post),
                                            gradientColors = com.chroma.studio.ui.components.discoverGradientForKey(post.id),
                                            isDark = isDark,
                                            paletteIndex = rowIndex * 2 + colIdx,
                                            modifier = Modifier.weight(1f),
                                            onClick = { openSectionScrollFeed("Flash", flashGridWorks, post.id) }
                                        )
                                    }
                                    if (rowWorks.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                                if (rowIndex < flashRows.lastIndex) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                }
                            }
                        }
                    } else if (selectedCategory != "Templates" && selectedCategory != "Creators" && selectedCategory != "Audio") {
                    // ── Explore Mode: Unified Grid Header & Compact Sort Capsule ──
                    item(key = "explore_grid_section_header") {
                        val gridTitle = if (selectedCategory == "All") "More to Explore" else selectedCategory
                        val gridIcon = when (selectedCategory) {
                            "Flash" -> Lucide.Zap
                            "Following" -> Lucide.Users
                            "Newest" -> Lucide.Sparkles
                            "Trending" -> Lucide.Flame
                            "Photos" -> Lucide.Image
                            else -> Lucide.LayoutGrid
                        }
                        val gridBadgeTint = if (isDark) Color(0xFF0066C0).copy(alpha = 0.24f) else Color(0xFFE8F2FC)
                        val sortPillBg = if (isDark) higColors.fillTertiary else Color(0xFFF8FAFC)
                        val sortPillBorder = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFE5E7EB)
                        val sortBlue = if (isDark) Color(0xFF38BDF8) else Color(0xFF0066C0)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(gridBadgeTint),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = gridIcon,
                                        contentDescription = null,
                                        tint = Color(0xFF007AFF),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    text = gridTitle,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = (-0.15).sp,
                                    color = textPrimary,
                                    fontFamily = InterFontFamily
                                )
                                Text(
                                    text = "${filteredArtworks.size}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = textMuted,
                                    fontFamily = InterFontFamily,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                            }
                            Box {
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(sortPillBg)
                                        .border(1.dp, sortPillBorder, CircleShape)
                                        .clickable { showSortMenu = true }
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Lucide.ArrowUpDown,
                                        contentDescription = "Sort order",
                                        tint = sortBlue,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = sortOrder.label,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = sortBlue,
                                        fontFamily = InterFontFamily
                                    )
                                }
                                IosDropdownMenu(
                                    expanded = showSortMenu,
                                    onDismissRequest = { showSortMenu = false },
                                    minWidth = 188.dp
                                ) {
                                    OneUiSortOrder.entries.forEachIndexed { idx, order ->
                                        IosDropdownMenuItem(
                                            text = order.label,
                                            isSelected = order == sortOrder,
                                            accentColor = activeAccent,
                                            onClick = {
                                                sortOrder = order
                                                prefs.edit().putString("oneui_search_sort_order", order.name).apply()
                                                showSortMenu = false
                                            }
                                        )
                                        if (idx < OneUiSortOrder.entries.lastIndex) {
                                            IosDropdownMenuDivider()
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ── Explore Mode: Instagram-Style 3 * N Media Grid ───────────────────
                    if (isWorksLoading && filteredArtworks.isEmpty()) {
                        item {
                            ExploreSkeletonGrid()
                        }
                    } else if (filteredArtworks.isEmpty()) {
                        item {
                            val emptyState = rememberAppleGraphicAnimationState()
                            AppleEmptyTabState(
                                graphic = {
                                    if (selectedCategory.equals("Photos", ignoreCase = true)) {
                                        ApplePhotosGraphic(
                                            modifier = Modifier.size(150.dp),
                                            state = emptyState,
                                            enableClickToAnimate = true
                                        )
                                    } else {
                                        AppleTrendingFireGraphic(
                                            modifier = Modifier.size(150.dp),
                                            state = emptyState,
                                            enableClickToAnimate = true
                                        )
                                    }
                                },
                                title = "No Creations Here",
                                subtitle = "No creations found in category \"$selectedCategory\"."
                            )
                        }
                    } else {
                        exploreArtworkTableRows(
                            keyPrefix = "explore_work",
                            artworks = filteredArtworks,
                            repository = repository,
                            likedWorkIds = likedWorkIds,
                            searchQuery = searchQuery,
                            accentColor = activeAccent,
                            onCardClick = { work ->
                                val title = if (selectedCategory == "All") "Explore" else selectedCategory
                                openSectionScrollFeed(title, filteredArtworks, work.id)
                            },
                            onDoubleTapLike = { work ->
                                val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
                                if (!uid.isNullOrBlank()) {
                                    discoverVm.toggleLike(work.id, uid, forceLike = true)
                                }
                            }
                        )
                    }
                    }
                }
            }
        }

        // ── Floating Back-to-Top Control (One UI Scroll Jump Pill) ──────────
        AnimatedVisibility(
            visible = showScrollToTop,
            enter = fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.85f),
            exit = fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.85f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 96.dp)
        ) {
            Row(
                modifier = Modifier
                    .shadow(6.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.12f), spotColor = Color.Black.copy(alpha = 0.12f))
                    .clip(CircleShape)
                    .background(higColors.bgElevated)
                    .clickable {
                        SoundManager.playTap(context)
                        coroutineScope.launch {
                            gridState.animateScrollToItem(0)
                            animateSnapTo(0f)
                        }
                    }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Lucide.ArrowUp,
                    contentDescription = "Back to top",
                    tint = activeAccent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Top",
                    color = textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = InterFontFamily
                )
            }
        }

        if (showClearHistoryConfirmDialog) {
            com.chroma.studio.ui.components.IosAlertDialog(
                title = "Clear Search History?",
                message = "Remove all recent searches from this device?",
                confirmText = "Clear History",
                isDestructive = true,
                onConfirm = {
                    showClearHistoryConfirmDialog = false
                    historyManager.clearHistory()
                    searchHistory = emptyList()
                    recentTextQueries = emptyList()
                    prefs.edit().remove("oneui_search_recent_queries").apply()
                },
                dismissText = "Cancel",
                onDismiss = { showClearHistoryConfirmDialog = false }
            )
        }

        selectedDiscoverPreviewItem?.let { previewItem ->
            val postId = previewItem.post?.id
            val isItemLiked = postId != null && likedWorkIds.contains(postId)
            ExploreVerticalCardPreviewDialog(
                item = previewItem,
                isLiked = isItemLiked,
                isAudioPlaying = playingAudioId == previewItem.id,
                onDismiss = {
                    if (playingAudioId == previewItem.id) {
                        stopInlineAudioPreview()
                    }
                    selectedDiscoverPreviewItem = null
                },
                onToggleLike = {
                    val uid = FirebaseAuth.getInstance().currentUser?.uid
                    if (uid.isNullOrBlank() || com.chroma.studio.data.SavedAccountManager.isGuest(context)) {
                        onRequireLogin()
                    } else if (postId != null) {
                        SoundManager.playReaction()
                        discoverVm.toggleLike(postId, uid)
                    } else {
                        SoundManager.playReaction()
                        ToastManager.showToast("Liked \"${previewItem.title}\"")
                    }
                },
                onToggleAudioPlayback = { toggleDiscoverAudioPreview(previewItem) },
                onPrimaryAction = {
                    when (previewItem.category) {
                        ExploreFeedCategory.TEMPLATES -> {
                            selectedDiscoverPreviewItem = null
                            previewItem.template?.let { openTemplateScrollFeed(it.id, storyFirst = false) }
                                ?: previewItem.storyTemplate?.let { openTemplateScrollFeed(it.id, storyFirst = true) }
                        }
                        ExploreFeedCategory.AUDIO -> {
                            selectedDiscoverPreviewItem = null
                            openAudioScrollFeed(previewItem)
                        }
                        ExploreFeedCategory.FLASH,
                        ExploreFeedCategory.FOLLOWERS,
                        ExploreFeedCategory.NEWEST -> {
                            val targetPost = previewItem.post
                            val sectionList = when (previewItem.category) {
                                ExploreFeedCategory.FLASH -> discoverSections.flashItems.mapNotNull { it.post }
                                ExploreFeedCategory.FOLLOWERS -> discoverSections.followerItems.mapNotNull { it.post }
                                ExploreFeedCategory.NEWEST -> discoverSections.newestItems.mapNotNull { it.post }
                                else -> emptyList()
                            }
                            selectedDiscoverPreviewItem = null
                            if (targetPost != null) {
                                openSectionScrollFeed(
                                    title = previewItem.category.label,
                                    posts = sectionList.ifEmpty { listOf(targetPost) },
                                    initialPostId = targetPost.id
                                )
                            }
                        }
                    }
                }
            )
        }

        // ── Full-Screen Flash-Style Section Vertical Scroll Feed ──
        activeSectionFeed?.let { feedState ->
            val convertedVideos = remember(feedState.posts) {
                feedState.posts.map(::convertDiscoverPostToFlashVideo)
            }
            val sourcePostsById = remember(feedState.posts) {
                feedState.posts.associateBy { it.id }
            }
            val effectiveFlashVm = flashViewModel ?: viewModel<FlashViewModel>()
            val effectiveCommentVm = viewModel<FlashCommentViewModel>()
            Dialog(
                onDismissRequest = { activeSectionFeed = null },
                properties = DialogProperties(
                    usePlatformDefaultWidth = false,
                    decorFitsSystemWindows = false
                )
            ) {
                ConfigureDialogEdgeToEdge(
                    isDark = true,
                    systemBarColor = Color.Black,
                    isBottomSheet = false,
                    clearPlatformDim = true
                )
                FlashFeedScreen(
                    flashVm = effectiveFlashVm,
                    commentVm = effectiveCommentVm,
                    initialVideoId = feedState.initialPostId,
                    customTitle = feedState.title,
                    customFeed = convertedVideos,
                    sourcePostsById = sourcePostsById,
                    communityLikedIds = likedWorkIds,
                    communitySavedIds = savedWorkIds,
                    onToggleCommunityLike = { post ->
                        val uid = FirebaseAuth.getInstance().currentUser?.uid
                        if (uid.isNullOrBlank() || SavedAccountManager.isGuest(context)) {
                            activeSectionFeed = null
                            onRequireLogin()
                        } else {
                            discoverVm.toggleLike(post.id, uid)
                        }
                    },
                    onToggleCommunitySave = { post ->
                        val uid = FirebaseAuth.getInstance().currentUser?.uid
                        if (uid.isNullOrBlank() || SavedAccountManager.isGuest(context)) {
                            activeSectionFeed = null
                            onRequireLogin()
                        } else {
                            discoverVm.toggleSave(post.id)
                        }
                    },
                    onRemixCommunityWork = { post ->
                        activeSectionFeed = null
                        onRemixWork?.invoke(post)
                    },
                    onCreatePostWithAudio = {
                        activeSectionFeed = null
                        onCreatePostWithAudio()
                    },
                    onNavigateToOldHome = { activeSectionFeed = null },
                    onNavigateToProfile = { userId ->
                        activeSectionFeed = null
                        onNavigateToProfile(userId)
                    },
                    onNavigateToFlashPicker = {
                        activeSectionFeed = null
                        onCreateFlashWithAudio()
                    },
                    onOpenVideoTemplateEditor = {
                        activeSectionFeed = null
                        onOpenVideoTemplateEditor()
                    },
                    onRemixRequested = { uri, postId, authorUsername ->
                        activeSectionFeed = null
                        if (onRemixRequested != null) {
                            onRemixRequested(uri, postId, authorUsername)
                        } else {
                            onOpenVideoTemplateEditor()
                        }
                    },
                    onRemixVideo = if (onRemixVideo != null) {
                        { targetFlash ->
                            activeSectionFeed = null
                            onRemixVideo(targetFlash)
                        }
                    } else null,
                    onNavigateToPost = { postId ->
                        val post = sourcePostsById[postId]
                        activeSectionFeed = null
                        if (post != null && onNavigateToPost != null) {
                            onNavigateToPost(post.creatorId, post.id)
                        } else if (post != null) {
                            selectedPreviewPost = post
                        }
                    },
                    onRequireLogin = {
                        activeSectionFeed = null
                        onRequireLogin()
                    }
                )
            }
        }

        // ── Full-Screen Flash-Style Trending Audio Scroll Feed ──
        activeAudioScrollIndex?.let { startIndex ->
            Dialog(
                onDismissRequest = { activeAudioScrollIndex = null },
                properties = DialogProperties(
                    usePlatformDefaultWidth = false,
                    decorFitsSystemWindows = false
                )
            ) {
                ConfigureDialogEdgeToEdge(
                    isDark = true,
                    systemBarColor = Color.Black,
                    isBottomSheet = false,
                    clearPlatformDim = true
                )
                ExploreAudioScrollFeedScreen(
                    audioItems = discoverSections.audioItems,
                    initialIndex = startIndex,
                    allWorks = allWorks,
                    discoverViewModel = discoverVm,
                    onClose = { activeAudioScrollIndex = null },
                    onCreatePostWithAudio = {
                        activeAudioScrollIndex = null
                        onCreatePostWithAudio()
                    },
                    onUseAudioInFlash = {
                        activeAudioScrollIndex = null
                        onCreateFlashWithAudio()
                    },
                    onNavigateToPost = { creatorId, postId ->
                        activeAudioScrollIndex = null
                        if (onNavigateToPost != null) {
                            onNavigateToPost(creatorId, postId)
                        } else {
                            selectedPreviewPost = allWorks.firstOrNull { it.id == postId }
                        }
                    },
                    onNavigateToProfile = { userId ->
                        activeAudioScrollIndex = null
                        onNavigateToProfile(userId)
                    },
                    onRequireLogin = {
                        activeAudioScrollIndex = null
                        onRequireLogin()
                    }
                )
            }
        }

        // ── Full-Screen Flash-Style Explore Templates Scroll Feed ──
        activeTemplateScrollConfig?.let { (initialTemplateId, storyFirst) ->
            val scrollItems = remember(communityVideoTemplates, communityStoryTemplates, storyFirst) {
                if (storyFirst) {
                    communityStoryTemplates.map { ExploreTemplateScrollItem.StoryTemplate(it) } +
                        communityVideoTemplates.map { ExploreTemplateScrollItem.VideoTemplate(it) }
                } else {
                    communityVideoTemplates.map { ExploreTemplateScrollItem.VideoTemplate(it) } +
                        communityStoryTemplates.map { ExploreTemplateScrollItem.StoryTemplate(it) }
                }
            }
            if (scrollItems.isNotEmpty()) {
                Dialog(
                    onDismissRequest = { activeTemplateScrollConfig = null },
                    properties = DialogProperties(
                        usePlatformDefaultWidth = false,
                        decorFitsSystemWindows = false
                    )
                ) {
                    ConfigureDialogEdgeToEdge(
                        isDark = true,
                        systemBarColor = Color.Black,
                        isBottomSheet = false,
                        clearPlatformDim = true
                    )
                    ExploreTemplateScrollFeedScreen(
                        items = scrollItems,
                        initialTemplateId = initialTemplateId,
                        storyFirst = storyFirst,
                        onClose = { activeTemplateScrollConfig = null },
                        onToggleLike = { item, forceLike ->
                            val uid = FirebaseAuth.getInstance().currentUser?.uid
                            if (uid.isNullOrBlank() || com.chroma.studio.data.SavedAccountManager.isGuest(context)) {
                                activeTemplateScrollConfig = null
                                onRequireLogin()
                            } else {
                                coroutineScope.launch {
                                    when (item) {
                                        is ExploreTemplateScrollItem.VideoTemplate ->
                                            templateRepo.toggleLike(item.id, uid, forceLike = forceLike)
                                        is ExploreTemplateScrollItem.StoryTemplate ->
                                            storyTemplateRepo.toggleLike(item.id, uid, forceLike = forceLike)
                                    }
                                }
                            }
                        },
                        onToggleSave = { item ->
                            val uid = FirebaseAuth.getInstance().currentUser?.uid
                            if (uid.isNullOrBlank() || com.chroma.studio.data.SavedAccountManager.isGuest(context)) {
                                activeTemplateScrollConfig = null
                                onRequireLogin()
                            } else {
                                coroutineScope.launch {
                                    when (item) {
                                        is ExploreTemplateScrollItem.VideoTemplate -> {
                                            templateRepo.toggleSave(item.id, uid)
                                        }
                                        is ExploreTemplateScrollItem.StoryTemplate -> {
                                            storyTemplateRepo.toggleSave(item.id, uid)
                                        }
                                    }
                                }
                            }
                        },
                        onUseTemplate = { item ->
                            activeTemplateScrollConfig = null
                            when (item) {
                                is ExploreTemplateScrollItem.VideoTemplate -> {
                                    selectedTemplateForUse = item.record
                                }
                                is ExploreTemplateScrollItem.StoryTemplate -> {
                                    selectedStoryTemplateTarget = item.record
                                    storyTemplateMediaPicker.launch()
                                }
                            }
                        },
                        onNavigateToProfile = { userId ->
                            activeTemplateScrollConfig = null
                            onNavigateToProfile(userId)
                        },
                        onDeleteTemplate = { item ->
                            coroutineScope.launch {
                                val delRes = when (item) {
                                    is ExploreTemplateScrollItem.VideoTemplate ->
                                        templateRepo.deleteTemplate(context, item.id)
                                    is ExploreTemplateScrollItem.StoryTemplate ->
                                        storyTemplateRepo.deleteStoryTemplate(context, item.id)
                                }
                                delRes.onSuccess {
                                    ToastManager.showToast("Template deleted")
                                }.onFailure { err ->
                                    ToastManager.showToast(err.message ?: "Could not delete template")
                                }
                            }
                        },
                        onRequireLogin = {
                            activeTemplateScrollConfig = null
                            onRequireLogin()
                        }
                    )
                }
            } else {
                activeTemplateScrollConfig = null
            }
        }

        selectedTemplateForUse?.let { tpl ->
            VideoTemplateUseDialog(
                template = tpl,
                isDark = isDark,
                onDismiss = { selectedTemplateForUse = null },
                onApplyAndOpenEditor = {
                    selectedTemplateForUse = null
                    onOpenVideoTemplateEditor()
                }
            )
        }

        // ── Artwork Quick Look & Action Sheet Modal ────────────────────────────
        if (selectedPreviewPost != null) {
            val post = selectedPreviewPost!!
            val isLiked = likedWorkIds.contains(post.id)
            ExploreQuickLookSheet(
                post = post,
                repository = repository,
                isLiked = isLiked,
                onToggleLike = {
                    val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
                    if (!uid.isNullOrBlank() && !com.chroma.studio.data.SavedAccountManager.isGuest(context)) {
                        val willBeLiked = !likedWorkIds.contains(post.id)
                        discoverVm.toggleLike(post.id, uid)
                        selectedPreviewPost = selectedPreviewPost?.let { p ->
                            if (p.id == post.id) {
                                val newLikedBy = if (willBeLiked) (p.likedBy + uid).distinct() else (p.likedBy - uid)
                                p.copy(
                                    likesCount = maxOf(0, p.likesCount + if (willBeLiked) 1 else -1),
                                    likedBy = newLikedBy
                                )
                            } else p
                        }
                    } else {
                        onRequireLogin()
                    }
                },
                onForceLike = {
                    val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
                    if (!uid.isNullOrBlank() && !com.chroma.studio.data.SavedAccountManager.isGuest(context)) {
                        discoverVm.toggleLike(post.id, uid, forceLike = true)
                        selectedPreviewPost = selectedPreviewPost?.let { p ->
                            if (p.id == post.id) {
                                val newLikedBy = (p.likedBy + uid).distinct()
                                val delta = if (p.likedBy.contains(uid)) 0 else 1
                                p.copy(
                                    likesCount = p.likesCount + delta,
                                    likedBy = newLikedBy
                                )
                            } else p
                        }
                    } else {
                        onRequireLogin()
                    }
                },
                onDismiss = { selectedPreviewPost = null },
                onNavigateToProfile = {
                    val uid = post.creatorId
                    selectedPreviewPost = null
                    onNavigateToProfile(uid)
                },
                onNavigateToPost = {
                    val creatorId = post.creatorId
                    val postId = post.id
                    selectedPreviewPost = null
                    onNavigateToPost?.invoke(creatorId, postId)
                },
                onRemix = {
                    val workToRemix = post
                    selectedPreviewPost = null
                    if (com.chroma.studio.data.SavedAccountManager.isGuest(context)) {
                        onRequireLogin()
                    } else {
                        onRemixWork?.invoke(workToRemix)
                    }
                }
            )
        }
        }
    }
}

// ── Creator Search Result Row / Card (Apple HIG Inset Row + Live Highlighting) ──
@Composable
private fun CreatorSearchResultCard(
    user: UserProfile,
    searchQuery: String = "",
    colors: com.chroma.studio.ui.theme.OscellionPalette,
    accentColor: Color = OneUiBlueLight,
    groupedRow: Boolean = false,
    onClick: () -> Unit
) {
    val higColors = OscellionHigTheme.colors
    val displayName = user.displayName.ifBlank { user.username }
    val cardShape = RoundedCornerShape(colors.sheetCornerRadius)
    val rowModifier = if (groupedRow) {
        Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 11.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .then(
                if (!higColors.isDark) {
                    Modifier.shadow(
                        elevation = 2.dp,
                        shape = cardShape,
                        ambientColor = Color.Black.copy(alpha = 0.05f),
                        spotColor = Color.Black.copy(alpha = 0.05f)
                    )
                } else {
                    Modifier
                }
            )
            .clip(cardShape)
            .background(higColors.bgSurface)
            .clickable { onClick() }
            .padding(15.dp)
    }
    Box(modifier = rowModifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                val searchUserPresence = com.chroma.studio.data.OnlineStatusManager.rememberUserPresence(user.uid)
                val searchUserIsOnline = searchUserPresence.online && user.showOnlineStatus
                IosAvatarView(
                    name = user.displayName,
                    avatarUrl = user.avatarUrl,
                    size = 44.dp,
                    isOnline = searchUserIsOnline
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = rememberHighlightedText(displayName, searchQuery, accentColor),
                        color = higColors.labelPrimary,
                        fontWeight = FontWeight.Medium,
                        fontSize = 15.sp,
                        lineHeight = 18.sp,
                        fontFamily = InterFontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (user.verified) {
                        VerifiedBadge(
                            size = 14.dp,
                            tone = user.verifiedTone,
                            userId = user.uid
                        )
                    }
                }
            }

            Icon(
                imageVector = Lucide.ChevronRight,
                contentDescription = "Open profile",
                tint = higColors.labelTertiary,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

// ── Spotlight Creator Banner (Borderless Flat Apple Section) ────────────────
@Composable
private fun SpotlightCreatorBanner(
    post: DiscoverPost,
    colors: com.chroma.studio.ui.theme.OscellionPalette,
    accentColor: Color = OneUiBlueLight,
    onClick: () -> Unit
) {
    val higColors = OscellionHigTheme.colors

    OneUiHigFocusBlock(
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier.clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(higColors.orange, Color(0xFFFF2D55), accentColor)
                            )
                        )
                        .padding(2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    IosAvatarView(
                        name = post.authorDisplayName,
                        avatarUrl = post.authorAvatarUrl,
                        size = 44.dp
                    )
                }

                Column(modifier = Modifier.padding(end = 8.dp)) {
                    Text(
                        text = "FEATURED CREATOR",
                        color = accentColor,
                        fontSize = 10.sp,
                        letterSpacing = 0.7.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = InterFontFamily
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = post.authorDisplayName.ifBlank { post.authorUsername },
                            color = higColors.labelPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            fontFamily = InterFontFamily,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (post.authorVerified) {
                            Spacer(Modifier.width(4.dp))
                            VerifiedBadge(
                                size = 14.dp,
                                tone = post.authorVerifiedTone,
                                userId = post.creatorId
                            )
                        }
                    }
                    Text(
                        text = "@${post.authorUsername} • ${post.title.ifBlank { "Studio Masterwork" }}",
                        color = higColors.labelSecondary,
                        fontSize = 12.sp,
                        fontFamily = InterFontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = if (higColors.isDark) 0.18f else 0.11f))
                    .clickable { onClick() }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "Studio",
                    color = accentColor,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = InterFontFamily
                )
                Icon(
                    imageVector = Lucide.ChevronRight,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
fun ExploreQuickLookSheet(
    post: DiscoverPost,
    repository: WorkRepository?,
    onDismiss: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToPost: () -> Unit,
    onRemix: () -> Unit,
    isLiked: Boolean = false,
    onToggleLike: (() -> Unit)? = null,
    onForceLike: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val colors = LocalOscellionColors.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var localIsLiked by remember(post.id, isLiked) { mutableStateOf(isLiked) }
    LaunchedEffect(post.id, isLiked) {
        localIsLiked = isLiked
    }

    val effectiveJson = remember(post.jsonUrl, post.workUrls) {
        post.jsonUrl.ifBlank { post.workUrls.firstOrNull().orEmpty() }
    }
    var workspaceDoc by remember(effectiveJson) {
        mutableStateOf<com.chroma.studio.model.ParsedWorkspaceWork?>(LayerCache.getWorkspace(effectiveJson))
    }
    val doubleTapLikeState = rememberDoubleTapLikeState()

    val mediaSlides = remember(post) { resolvePostMediaSlides(post) }
    val isVideo = remember(post) { isVideoPost(post) }
    val hasMultiSlides = mediaSlides.size > 1
    var isFeedMuted by remember { mutableStateOf(false) }

    var showOverlayChrome by remember { mutableStateOf(true) }
    var showDetailsDrawer by remember { mutableStateOf(false) }
    var isFitContent by remember { mutableStateOf(true) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var dismissDragOffsetY by remember { mutableFloatStateOf(0f) }

    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val nextScale = (zoomScale * zoomChange).coerceIn(1f, 4f)
        zoomScale = nextScale
        panOffset = if (nextScale > 1.02f) {
            panOffset + panChange
        } else {
            Offset.Zero
        }
    }

    var isVisible by remember { mutableStateOf(false) }
    var isClosing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        isVisible = true
    }

    val closeWithAnimation: (action: (() -> Unit)?) -> Unit = { action ->
        if (!isClosing) {
            isClosing = true
            isVisible = false
            scope.launch {
                delay(180)
                onDismiss()
                action?.invoke()
            }
        }
    }

    BackHandler {
        if (showDetailsDrawer) {
            showDetailsDrawer = false
        } else if (zoomScale > 1.05f) {
            zoomScale = 1f
            panOffset = Offset.Zero
        } else {
            closeWithAnimation(null)
        }
    }

    val contentAlpha by animateFloatAsState(
        targetValue = if (isVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
        label = "fullScreenAlpha"
    )
    val contentScale by animateFloatAsState(
        targetValue = if (isVisible) 1f else 0.94f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "fullScreenScale"
    )

    var likeBounced by remember { mutableStateOf(false) }
    val likeScale by animateFloatAsState(
        targetValue = if (likeBounced) 1.28f else 1f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMedium),
        finishedListener = { likeBounced = false },
        label = "likeScale"
    )

    LaunchedEffect(effectiveJson) {
        if (workspaceDoc == null && effectiveJson.isNotBlank() && repository != null) {
            workspaceDoc = withContext(Dispatchers.IO) {
                val parsed = repository.deserializeWorkspace(effectiveJson)
                LayerCache.putWorkspace(effectiveJson, parsed)
                parsed
            }
        }
    }

    val cleanTitle = remember(post.title) {
        val t = post.title.trim()
        if (t.isNotBlank()) t else "Untitled Masterwork"
    }

    val isRemixPost = remember(post.title, post.remixedFromAuthorUsername, post.remixedFromAuthorDisplayName) {
        !post.remixedFromAuthorUsername.isNullOrBlank() ||
            !post.remixedFromAuthorDisplayName.isNullOrBlank() ||
            post.title.startsWith("Remix", ignoreCase = true)
    }

    val displaySubtitle = remember(post.trendingTag, post.postType, isRemixPost, isVideo) {
        when {
            !post.trendingTag.isNullOrBlank() -> post.trendingTag
            isRemixPost -> "Studio Remix"
            isVideo -> "Flash Video"
            post.postType == "image" -> "Photography"
            else -> "Studio Creation"
        }
    }

    val displayDesc = remember(post.description) {
        post.description.trim()
    }

    val currentUserId = remember { com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid }
    val effectiveLikes = remember(post.likesCount, post.likedBy, localIsLiked, currentUserId) {
        val hasUserLikedInPost = !currentUserId.isNullOrBlank() && post.likedBy.contains(currentUserId)
        val delta = when {
            localIsLiked && !hasUserLikedInPost -> 1
            !localIsLiked && hasUserLikedInPost -> -1
            else -> 0
        }
        maxOf(0, post.likesCount + delta)
    }

    val resolvedImageUrl = remember(post) {
        post.imageUrl?.takeIf { it.isNotBlank() }
            ?: post.imageUrls.firstOrNull()?.takeIf { it.isNotBlank() }
            ?: post.thumbnailUrl?.takeIf { it.isNotBlank() }
            ?: post.workUrls.firstOrNull { it.startsWith("http") && !it.endsWith(".json") }
    }

    val triggerDoubleTapLike: (Offset) -> Unit = { offset ->
        if (!localIsLiked) {
            localIsLiked = true
            likeBounced = true
            if (onForceLike != null) {
                onForceLike()
            } else {
                onToggleLike?.invoke()
            }
        }
        doubleTapLikeState.trigger(offset)
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    Dialog(
        onDismissRequest = { closeWithAnimation(null) },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        com.chroma.studio.ui.components.ConfigureDialogEdgeToEdge(
            isDark = true,
            lightStatusBars = false,
            lightNavigationBars = false,
            clearPlatformDim = true
        )
        // Pure Full-Bleed Dark Gallery Viewer Stage (#000000 edge-to-edge)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = contentAlpha))
                .graphicsLayer {
                    alpha = contentAlpha
                    scaleX = contentScale
                    scaleY = contentScale
                    translationY = dismissDragOffsetY
                }
        ) {
            // ── 1. TRUE FULL-SCREEN MEDIA VIEWPORT ────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (!isVideo && !hasMultiSlides && !resolvedImageUrl.isNullOrBlank()) {
                            Modifier.transformable(state = transformState)
                        } else Modifier
                    )
                    .pointerInput(post.id, zoomScale, showDetailsDrawer) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (dismissDragOffsetY > 140f && zoomScale <= 1.02f) {
                                    closeWithAnimation(null)
                                } else {
                                    dismissDragOffsetY = 0f
                                }
                            },
                            onDragCancel = { dismissDragOffsetY = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                if (zoomScale <= 1.02f && !showDetailsDrawer && (dragAmount > 0f || dismissDragOffsetY > 0f)) {
                                    dismissDragOffsetY = (dismissDragOffsetY + dragAmount).coerceAtLeast(0f)
                                }
                            }
                        )
                    }
                    .pointerInput(post.id, isVideo, hasMultiSlides) {
                        detectTapGestures(
                            onTap = {
                                if (showDetailsDrawer) {
                                    showDetailsDrawer = false
                                } else {
                                    showOverlayChrome = !showOverlayChrome
                                }
                            },
                            onDoubleTap = { offset ->
                                if (zoomScale > 1.05f && !isVideo && !hasMultiSlides && !resolvedImageUrl.isNullOrBlank()) {
                                    zoomScale = 1f
                                    panOffset = Offset.Zero
                                } else {
                                    triggerDoubleTapLike(offset)
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                if ((isVideo || hasMultiSlides) && repository != null && mediaSlides.isNotEmpty()) {
                    val pagerState = rememberPagerState(pageCount = { mediaSlides.size })
                    PostMediaCarousel(
                        work = post,
                        slides = mediaSlides,
                        pagerState = pagerState,
                        repository = repository,
                        colors = colors,
                        doubleTapLikeState = doubleTapLikeState,
                        onDoubleTap = triggerDoubleTapLike,
                        onVideoClick = {
                            if (showDetailsDrawer) showDetailsDrawer = false
                            else showOverlayChrome = !showOverlayChrome
                        },
                        isInViewport = true,
                        isFeedMuted = isFeedMuted,
                        onToggleFeedMute = { isFeedMuted = !isFeedMuted },
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (!resolvedImageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(resolvedImageUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = cleanTitle,
                        contentScale = if (isFitContent) ContentScale.Fit else ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = zoomScale
                                scaleY = zoomScale
                                translationX = panOffset.x
                                translationY = panOffset.y
                            }
                    )
                } else if (repository != null && effectiveJson.isNotBlank()) {
                    com.chroma.studio.ui.components.PostWorkSlideView(
                        jsonUrl = effectiveJson,
                        repository = repository,
                        isInViewport = true,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (workspaceDoc != null && workspaceDoc!!.layers.isNotEmpty()) {
                    val doc = workspaceDoc!!
                    val liveFx = com.chroma.studio.data.WorkspaceCodec.resolveLiveFeedFx(doc.layers, doc.fx)
                    CanvasPreview(
                        layers = doc.layers,
                        shape = "full",
                        borderColor = Color.Transparent,
                        colorBlindMode = liveFx.colorBlindMode,
                        postFxMode = liveFx.postFxMode,
                        animStatus = liveFx.animStatus,
                        animStyle = liveFx.animStyle,
                        animSpeed = liveFx.animSpeed,
                        animAmount = liveFx.animAmount,
                        textContent = liveFx.textContent,
                        isStatic = false,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF0A0C10)),
                        contentAlignment = Alignment.Center
                    ) {
                        OscellionLoadingSpinner(color = colors.primary, modifier = Modifier.size(30.dp))
                    }
                }

                FlatDoubleTapHeartOverlay(
                    state = doubleTapLikeState,
                    modifier = Modifier.fillMaxSize(),
                    heartSize = 104.dp
                )
            }

            // ── 2. MINIMAL FLOATING TOP UTILITY BAR (Auto-hides on tap) ─────
            AnimatedVisibility(
                visible = showOverlayChrome && !showDetailsDrawer,
                enter = fadeIn(tween(180)) + slideInVertically { -it / 2 },
                exit = fadeOut(tween(150)) + slideOutVertically { -it / 2 },
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.56f), Color.Transparent)
                            )
                        )
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Back / Close icon button
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.42f))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                closeWithAnimation(null)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Lucide.ArrowLeft,
                            contentDescription = "Close full screen",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    // Right Controls: Fit/Fill Toggle (single images) + Info + Share
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!isVideo && !hasMultiSlides && !resolvedImageUrl.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.42f))
                                    .clickable {
                                        if (zoomScale > 1.05f) {
                                            zoomScale = 1f
                                            panOffset = Offset.Zero
                                        } else {
                                            isFitContent = !isFitContent
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isFitContent && zoomScale <= 1.05f) Lucide.Maximize2 else Lucide.Minimize2,
                                    contentDescription = if (isFitContent) "Fill screen" else "Fit screen",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.42f))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showDetailsDrawer = true
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Lucide.Info,
                                contentDescription = "Artwork info",
                                tint = Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.42f))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            android.content.Intent.EXTRA_TEXT,
                                            "Check out '${post.title}' by @${post.authorUsername} on Oscellion: https://oscellion.vercel.app/post/${post.id}"
                                        )
                                    }
                                    context.startActivity(android.content.Intent.createChooser(shareIntent, "Share Masterwork"))
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Lucide.Share2,
                                contentDescription = "Share",
                                tint = Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }

            // ── 3. CLEAN BOTTOM GALLERY DOCK ────────────────────────────────
            AnimatedVisibility(
                visible = showOverlayChrome && !showDetailsDrawer,
                enter = fadeIn(tween(180)) + slideInVertically { it / 2 },
                exit = fadeOut(tween(150)) + slideOutVertically { it / 2 },
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f), Color.Black.copy(alpha = 0.88f))
                            )
                        )
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Title & Optional Caption Preview (tap for details)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { showDetailsDrawer = true },
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = cleanTitle,
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp,
                            fontFamily = InterFontFamily,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (displayDesc.isNotEmpty()) {
                            Text(
                                text = displayDesc,
                                color = Color.White.copy(alpha = 0.74f),
                                fontSize = 13.sp,
                                fontFamily = InterFontFamily,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Creator Identity + Clean Balanced Action Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    closeWithAnimation { onNavigateToProfile() }
                                }
                                .padding(vertical = 2.dp, horizontal = 2.dp)
                        ) {
                            IosAvatarView(
                                name = post.authorDisplayName.ifBlank { post.authorUsername },
                                avatarUrl = post.authorAvatarUrl,
                                size = 34.dp
                            )
                            Column(verticalArrangement = Arrangement.spacedBy((-1).dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = post.authorDisplayName.ifBlank { post.authorUsername.ifBlank { "Creator" } },
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = InterFontFamily,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (post.authorVerified) {
                                        Spacer(Modifier.width(4.dp))
                                        VerifiedBadge(
                                            size = 13.dp,
                                            tone = post.authorVerifiedTone,
                                            userId = post.creatorId
                                        )
                                    }
                                }
                                Text(
                                    text = "@${post.authorUsername.ifBlank { "creator" }}",
                                    color = Color.White.copy(alpha = 0.65f),
                                    fontSize = 11.5.sp,
                                    fontFamily = InterFontFamily,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(Modifier.width(8.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Like button + tabular count
                            Row(
                                modifier = Modifier
                                    .height(40.dp)
                                    .graphicsLayer {
                                        scaleX = likeScale
                                        scaleY = likeScale
                                    }
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.14f))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        localIsLiked = !localIsLiked
                                        likeBounced = true
                                        onToggleLike?.invoke()
                                    }
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (localIsLiked) ChromaIcons.HeartFilled else Lucide.Heart,
                                    contentDescription = "Like",
                                    tint = if (localIsLiked) Color(0xFFFF2D55) else Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = effectiveLikes.toString(),
                                    color = if (localIsLiked) Color(0xFFFF2D55) else Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = InterFontFamily,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                            }

                            // Comments / Post Detail icon button
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.14f))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        closeWithAnimation { onNavigateToPost() }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Lucide.MessageCircle,
                                    contentDescription = "View post & comments",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            // Primary Remix CTA
                            Row(
                                modifier = Modifier
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.primary)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        closeWithAnimation { onRemix() }
                                    }
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = rememberLucideHeartHandshakeIcon(
                                        isRemixed = false,
                                        strokeColor = colors.onPrimary,
                                        heartFillColor = null
                                    ),
                                    contentDescription = null,
                                    tint = Color.Unspecified,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Remix",
                                    color = colors.onPrimary,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = InterFontFamily
                                )
                            }
                        }
                    }
                }
            }

            // Scrim behind Details sheet
            if (showDetailsDrawer) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.42f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { showDetailsDrawer = false }
                )
            }

            // ── 4. CLEAN ONE UI DETAILS SHEET OVERLAY ───────────────────────
            AnimatedVisibility(
                visible = showDetailsDrawer,
                enter = slideInVertically { it } + fadeIn(tween(180)),
                exit = slideOutVertically { it } + fadeOut(tween(150)),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(
                        topStart = colors.sheetCornerRadius,
                        topEnd = colors.sheetCornerRadius
                    ),
                    color = colors.cardSurface
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                            .navigationBarsPadding(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Drag Handle + Close
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .width(36.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(colors.textMuted.copy(alpha = 0.35f))
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(colors.inputBg)
                                    .clickable { showDetailsDrawer = false },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Lucide.X, "Close details", tint = colors.textMain, modifier = Modifier.size(15.dp))
                            }
                        }

                        // Creator Profile Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    closeWithAnimation { onNavigateToProfile() }
                                }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                IosAvatarView(
                                    name = post.authorDisplayName.ifBlank { post.authorUsername },
                                    avatarUrl = post.authorAvatarUrl,
                                    size = 44.dp
                                )
                                Column(verticalArrangement = Arrangement.spacedBy((-2).dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = post.authorDisplayName.ifBlank { post.authorUsername.ifBlank { "Creator" } },
                                            color = colors.textMain,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = InterFontFamily
                                        )
                                        if (post.authorVerified) {
                                            Spacer(Modifier.width(4.dp))
                                            VerifiedBadge(
                                                size = 14.dp,
                                                tone = post.authorVerifiedTone,
                                                userId = post.creatorId
                                            )
                                        }
                                    }
                                    Text(
                                        text = "@${post.authorUsername.ifBlank { "creator" }}",
                                        color = colors.textMuted,
                                        fontSize = 12.5.sp,
                                        fontFamily = InterFontFamily
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "View Profile",
                                    color = colors.primary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = InterFontFamily
                                )
                                Icon(
                                    imageVector = Lucide.ChevronRight,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }

                        // Title & Subtitle
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = cleanTitle,
                                color = colors.textMain,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = InterFontFamily
                            )
                            Text(
                                text = displaySubtitle,
                                color = colors.textMuted,
                                fontSize = 12.5.sp,
                                fontFamily = InterFontFamily
                            )
                        }

                        // Engagement Stats
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val statShape = RoundedCornerShape(12.dp)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(statShape)
                                    .background(colors.inputBg)
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(ChromaIcons.HeartFilled, null, tint = Color(0xFFFF2D55), modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "$effectiveLikes ${if (effectiveLikes == 1) "Like" else "Likes"}",
                                        color = colors.textMain,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(statShape)
                                    .background(colors.inputBg)
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Lucide.MessageCircle, null, tint = colors.primary, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "${post.effectiveCommentsCount} ${if (post.effectiveCommentsCount == 1) "Comment" else "Comments"}",
                                        color = colors.textMain,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(statShape)
                                    .background(colors.inputBg)
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = rememberLucideHeartHandshakeIcon(
                                            isRemixed = false,
                                            strokeColor = colors.primary,
                                            heartFillColor = null
                                        ),
                                        contentDescription = null,
                                        tint = Color.Unspecified,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "${post.remixCount} ${if (post.remixCount == 1) "Remix" else "Remixes"}",
                                        color = colors.textMain,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                }
                            }
                        }

                        if (displayDesc.isNotEmpty()) {
                            Text(
                                text = displayDesc,
                                color = colors.textMain.copy(alpha = 0.85f),
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp,
                                fontFamily = InterFontFamily
                            )
                        }

                        if (post.tags.isNotEmpty()) {
                            val tagShape = RoundedCornerShape(8.dp)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                items(post.tags) { tag ->
                                    val cleanTag = tag.removePrefix("#")
                                    Box(
                                        modifier = Modifier
                                            .clip(tagShape)
                                            .background(colors.inputBg)
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = "#$cleanTag",
                                            color = colors.primary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = InterFontFamily
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.inputBg)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        closeWithAnimation { onNavigateToPost() }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "View Full Post",
                                    color = colors.textMain,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = InterFontFamily
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.primary)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        closeWithAnimation { onRemix() }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Remix Creation",
                                    color = colors.onPrimary,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = InterFontFamily
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── Reusable 3-Column Apple Table Grid of Borderless Capsules / Cells ────────
@Composable
private fun AppleThreeColumnTagTable(
    items: List<String>,
    accentColor: Color,
    searchQuery: String = "",
    prefixHash: Boolean = false,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onItemClick: (String) -> Unit
) {
    val higColors = OscellionHigTheme.colors
    val rows = items.chunked(3)
    Column(modifier = Modifier.fillMaxWidth()) {
        rows.forEachIndexed { rowIndex, rowItems ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (colIndex in 0 until 3) {
                    val rawItem = rowItems.getOrNull(colIndex)
                    if (rawItem != null) {
                        val cleanLabel = rawItem.removePrefix("#")
                        val displayLabel = if (prefixHash) "#$cleanLabel" else cleanLabel
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable { onItemClick(cleanLabel) }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(accentColor.copy(alpha = if (higColors.isDark) 0.14f else 0.08f))
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (leadingIcon != null) {
                                    Icon(
                                        imageVector = leadingIcon,
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                                Text(
                                    text = if (searchQuery.isNotBlank()) {
                                        rememberHighlightedText(displayLabel, searchQuery, accentColor)
                                    } else {
                                        androidx.compose.ui.text.AnnotatedString(displayLabel)
                                    },
                                    color = if (prefixHash && searchQuery.isBlank()) higColors.labelPrimary else accentColor,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = InterFontFamily,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    if (colIndex < 2) {
                        Box(
                            modifier = Modifier
                                .width(0.5.dp)
                                .fillMaxHeight()
                                .padding(vertical = 8.dp)
                                .background(higColors.separator)
                        )
                    }
                }
            }
            if (rowIndex < rows.lastIndex) {
                OscellionHairlineDivider(insetStart = 0.dp)
            }
        }
    }
}

// ── Compact Metric Formatter (e.g. 913, 1.2K, 16.6M) ─────────────────────────
private fun formatCompactMetric(count: Int): String = when {
    count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000f).replace(".0M", "M")
    count >= 1_000 -> String.format("%.1fK", count / 1_000f).replace(".0K", "K")
    else -> count.toString()
}

// ── Instagram-Style 3 * N Media-First Table Rows ─────────────────────────────
private fun androidx.compose.foundation.lazy.LazyListScope.exploreArtworkTableRows(
    keyPrefix: String,
    artworks: List<DiscoverPost>,
    repository: WorkRepository?,
    likedWorkIds: Set<String>,
    searchQuery: String,
    accentColor: Color,
    onCardClick: (DiscoverPost) -> Unit,
    onDoubleTapLike: (DiscoverPost) -> Unit
) {
    val rows = artworks.chunked(3)
    itemsIndexed(
        items = rows,
        key = { rowIndex, row -> "${keyPrefix}_row_${rowIndex}_${row.firstOrNull()?.id ?: "empty"}" }
    ) { rowIndex, rowWorks ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.Top
        ) {
            rowWorks.forEach { work ->
                Box(modifier = Modifier.weight(1f)) {
                    ExploreWorkGridCard(
                        work = work,
                        aspectRatio = 0.76f,
                        repository = repository,
                        isLiked = likedWorkIds.contains(work.id),
                        searchQuery = searchQuery,
                        accentColor = accentColor,
                        onClick = { onCardClick(work) },
                        onDoubleTapLike = { onDoubleTapLike(work) }
                    )
                }
            }
            repeat(3 - rowWorks.size) {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
        if (rowIndex < rows.lastIndex) {
            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}

// ── Skeleton Loader for Instagram-Style 3 * 3 Grid ───────────────────────────
@Composable
private fun ExploreSkeletonGrid() {
    val higColors = OscellionHigTheme.colors
    val infiniteTransition = rememberInfiniteTransition(label = "sk_explore")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sk_alpha"
    )
    val tileShape = RoundedCornerShape(2.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        repeat(3) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(0.76f)
                            .clip(tileShape)
                            .background(higColors.fillTertiary.copy(alpha = alpha))
                    )
                }
            }
        }
    }
}

@Composable
fun ExploreWorkGridCard(
    work: DiscoverPost,
    aspectRatio: Float,
    repository: WorkRepository?,
    isLiked: Boolean = false,
    searchQuery: String = "",
    accentColor: Color = OneUiBlueLight,
    onClick: () -> Unit,
    onDoubleTapLike: (() -> Unit)? = null
) {
    val colors = LocalOscellionColors.current
    val higColors = OscellionHigTheme.colors
    val haptic = LocalHapticFeedback.current
    val doubleTapLikeState = rememberDoubleTapLikeState()
    var localIsLiked by remember(work.id, isLiked) { mutableStateOf(isLiked) }
    var isPressed by remember { mutableStateOf(false) }
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.978f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "cardPressScale"
    )
    var workspaceDoc by remember(work.jsonUrl) {
        mutableStateOf<com.chroma.studio.model.ParsedWorkspaceWork?>(LayerCache.getWorkspace(work.jsonUrl))
    }
    val isVideo = remember(work) { isVideoPost(work) }
    val thumbUrl = remember(work) {
        work.thumbnailUrl?.takeIf { it.isNotBlank() }
            ?: work.imageUrl?.takeIf { it.isNotBlank() }
            ?: work.imageUrls.firstOrNull()?.takeIf { it.isNotBlank() }
    }
    LaunchedEffect(work.id, isLiked) {
        localIsLiked = isLiked
    }

    LaunchedEffect(work.jsonUrl) {
        if (workspaceDoc == null && work.jsonUrl.isNotBlank() && repository != null) {
            workspaceDoc = withContext(Dispatchers.IO) {
                val parsed = repository.deserializeWorkspace(work.jsonUrl)
                LayerCache.putWorkspace(work.jsonUrl, parsed)
                parsed
            }
        }
    }

    val tileShape = RoundedCornerShape(2.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(tileShape)
            .background(higColors.fillTertiary)
            .pointerInput(work.id) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        tryAwaitRelease()
                        isPressed = false
                    },
                    onTap = { onClick() },
                    onDoubleTap = { offset ->
                        if (!localIsLiked) {
                            localIsLiked = true
                            onDoubleTapLike?.invoke()
                        }
                        doubleTapLikeState.trigger(offset)
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                )
            }
    ) {
        if (isVideo && !thumbUrl.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(thumbUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = work.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (work.postType == "image" && !thumbUrl.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(thumbUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = work.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (workspaceDoc != null && workspaceDoc!!.layers.isNotEmpty()) {
            val doc = workspaceDoc!!
            val fx = doc.fx
            CanvasPreview(
                layers = doc.layers,
                shape = "full",
                borderColor = Color.Transparent,
                colorBlindMode = fx.colorBlindMode,
                postFxMode = fx.postFxMode,
                animStyle = fx.animStyle,
                animSpeed = fx.animSpeed,
                animAmount = fx.animAmount,
                textContent = fx.textContent,
                isStatic = true,
                timeMillisOverride = 5000L,
                modifier = Modifier.fillMaxSize()
            )
        } else if (!thumbUrl.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(thumbUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = work.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            listOf(colors.primary.copy(alpha = 0.55f), Color(0xFF5856D6).copy(alpha = 0.55f))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                AiWaveSphereIcon(modifier = Modifier.size(28.dp))
            }
        }

        // Top-right media indicator (Video / Carousel)
        if (isVideo) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Lucide.Play,
                    contentDescription = "Flash Video",
                    tint = Color.White,
                    modifier = Modifier.size(10.dp)
                )
            }
        } else if (work.imageUrls.size > 1 || work.workUrls.size > 1) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Lucide.Layers,
                    contentDescription = "Carousel",
                    tint = Color.White,
                    modifier = Modifier.size(10.dp)
                )
            }
        }

        // Subtle bottom-left Instagram-style metric / search highlight scrim overlay
        val currentUserId = remember { com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid }
        val effectiveLikes = remember(work.likesCount, work.likedBy, localIsLiked, currentUserId) {
            val hasUserLikedInPost = !currentUserId.isNullOrBlank() && work.likedBy.contains(currentUserId)
            val delta = when {
                localIsLiked && !hasUserLikedInPost -> 1
                !localIsLiked && hasUserLikedInPost -> -1
                else -> 0
            }
            maxOf(0, work.likesCount + delta)
        }

        if (effectiveLikes > 0 || localIsLiked || searchQuery.isNotBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.56f))
                        )
                    )
                    .padding(horizontal = 6.dp, vertical = 5.dp)
            ) {
                if (searchQuery.isNotBlank()) {
                    Text(
                        text = work.title.ifBlank { "@${work.authorUsername.ifBlank { "creator" }}" },
                        color = Color.White,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = InterFontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = if (localIsLiked) ChromaIcons.HeartFilled else Lucide.Heart,
                            contentDescription = null,
                            tint = if (localIsLiked) Color(0xFFFF2D55) else Color.White,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = formatCompactMetric(effectiveLikes),
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = InterFontFamily,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                }
            }
        }

        FlatDoubleTapHeartOverlay(
            state = doubleTapLikeState,
            modifier = Modifier.fillMaxSize(),
            heartSize = 56.dp
        )
    }
}