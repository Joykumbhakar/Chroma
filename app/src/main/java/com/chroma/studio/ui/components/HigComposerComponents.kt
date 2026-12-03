package com.chroma.studio.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Stable
data class HigColorPalette(
    val isDark: Boolean,
    val bgGrouped: Color,
    val bgCard: Color,
    val bgElevated: Color,
    val bgFillTertiary: Color,
    val bgFillQuaternary: Color,
    val bgNavGlass: Color,
    val bgBarGlass: Color,
    val labelPrimary: Color,
    val labelSecondary: Color,
    val labelTertiary: Color,
    val separator: Color,
    val sysBlue: Color,
    val sysBlueTint: Color,
    val sysGreen: Color,
    val sysPink: Color,
    val sysOrange: Color,
    val sysRed: Color,
    val switchOff: Color,
    val segmentThumbTop: Color,
    val segmentThumbBottom: Color,
    val btnPrimaryColors: List<Color>,
    val btnPrimaryShadow: Color,
    val btnSecondaryColors: List<Color>,
    val btnTintedColors: List<Color>,
    val topHighlightColor: Color,
    val bottomBevelColor: Color
)

val LightHigColors = HigColorPalette(
    isDark = false,
    bgGrouped = Color(0xFFF2F2F7),
    bgCard = Color(0xFFFFFFFF),
    bgElevated = Color(0xFFFFFFFF),
    bgFillTertiary = Color(0x1F767680),
    bgFillQuaternary = Color(0x14747480),
    bgNavGlass = Color(0xE8F2F2F7),
    bgBarGlass = Color(0xECF9F9FB),
    labelPrimary = Color(0xFF000000),
    labelSecondary = Color(0x9E3C3C43),
    labelTertiary = Color(0x573C3C43),
    separator = Color(0x243C3C43),
    sysBlue = Color(0xFF007AFF),
    sysBlueTint = Color(0x1C007AFF),
    sysGreen = Color(0xFF34C759),
    sysPink = Color(0xFFFF2D55),
    sysOrange = Color(0xFFFF9500),
    sysRed = Color(0xFFFF3B30),
    switchOff = Color(0x3D787880),
    segmentThumbTop = Color(0xFFFFFFFF),
    segmentThumbBottom = Color(0xFFF8F8FA),
    btnPrimaryColors = listOf(Color(0xFF2191FF), Color(0xFF007AFF), Color(0xFF0066E0)),
    btnPrimaryShadow = Color(0x47007AFF),
    btnSecondaryColors = listOf(Color(0xFFF7F7FA), Color(0xFFE8E8ED)),
    btnTintedColors = listOf(Color(0x29007AFF), Color(0x17007AFF)),
    topHighlightColor = Color(0x66FFFFFF),
    bottomBevelColor = Color(0x18000000)
)

val DarkHigColors = HigColorPalette(
    isDark = true,
    bgGrouped = Color(0xFF000000),
    bgCard = Color(0xFF1C1C1E),
    bgElevated = Color(0xFF2C2C2E),
    bgFillTertiary = Color(0x3D767680),
    bgFillQuaternary = Color(0x2E767680),
    bgNavGlass = Color(0xE0000000),
    bgBarGlass = Color(0xE61C1C1E),
    labelPrimary = Color(0xFFFFFFFF),
    labelSecondary = Color(0x9EEBEBF5),
    labelTertiary = Color(0x57EBEBF5),
    separator = Color(0x80545458),
    sysBlue = Color(0xFF0A84FF),
    sysBlueTint = Color(0x330A84FF),
    sysGreen = Color(0xFF30D158),
    sysPink = Color(0xFFFF375F),
    sysOrange = Color(0xFFFF9F0A),
    sysRed = Color(0xFFFF453A),
    switchOff = Color(0x5C787880),
    segmentThumbTop = Color(0xFF6E6E73),
    segmentThumbBottom = Color(0xFF58585C),
    btnPrimaryColors = listOf(Color(0xFF2C9BFF), Color(0xFF0A84FF), Color(0xFF006CE0)),
    btnPrimaryShadow = Color(0x570A84FF),
    btnSecondaryColors = listOf(Color(0xFF3A3A3D), Color(0xFF2C2C2E)),
    btnTintedColors = listOf(Color(0x470A84FF), Color(0x290A84FF)),
    topHighlightColor = Color(0x38FFFFFF),
    bottomBevelColor = Color(0x38000000)
)

val LocalHigColors = compositionLocalOf { LightHigColors }

@Composable
fun HigTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkHigColors else LightHigColors
    CompositionLocalProvider(LocalHigColors provides palette) {
        content()
    }
}

enum class FrameRatio(val ratioString: String, val ratioFloat: Float, val contentDesc: String) {
    PORTRAIT_4_5("4:5", 4f / 5f, "Portrait 4 by 5"),
    SQUARE_1_1("1:1", 1f, "Square 1 by 1"),
    TALL_3_4("3:4", 3f / 4f, "Tall Portrait 3 by 4"),
    LANDSCAPE_16_9("16:9", 16f / 9f, "Landscape 16 by 9"),
    CLASSIC_4_3("4:3", 4f / 3f, "Classic 4 by 3")
}

@Composable
fun HigCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalHigColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.bgCard),
        content = content
    )
}

@Composable
fun HigHairlineDivider(
    startIndent: Dp = 16.dp
) {
    val colors = LocalHigColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = startIndent)
            .height(0.5.dp)
            .background(colors.separator)
    )
}

@Composable
fun HigSectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalHigColors.current
    Text(
        text = title.uppercase(),
        color = colors.labelSecondary,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.5.sp,
        modifier = modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 7.dp)
    )
}

@Composable
fun Hig3DCapsuleButton(
    onClick: () -> Unit,
    gradientColors: List<Color>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shadowColor: Color = Color.Transparent,
    elevation: Dp = 0.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp),
    content: @Composable () -> Unit
) {
    val colors = LocalHigColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.965f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "capsuleScale"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .scale(scale)
            .alpha(if (enabled) 1f else 0.6f)
            .then(
                if (elevation > 0.dp && enabled) {
                    Modifier.shadow(
                        elevation = elevation,
                        shape = CircleShape,
                        ambientColor = shadowColor,
                        spotColor = shadowColor
                    )
                } else Modifier
            )
            .clip(CircleShape)
            .background(Brush.verticalGradient(gradientColors))
            .drawWithContent {
                drawContent()
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        0.0f to colors.topHighlightColor,
                        0.28f to Color.Transparent,
                        0.82f to Color.Transparent,
                        1.0f to colors.bottomBevelColor
                    ),
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(contentPadding)
    ) {
        content()
    }
}

@Composable
fun HigSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalHigColors.current
    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.sysGreen else colors.switchOff,
        animationSpec = tween(220),
        label = "switchTrack"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
        label = "switchThumb"
    )

    Box(
        modifier = modifier
            .size(width = 51.dp, height = 31.dp)
            .clip(CircleShape)
            .background(trackColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) }
            )
            .padding(2.dp)
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(27.dp)
                .shadow(elevation = 3.dp, shape = CircleShape, spotColor = Color(0x33000000))
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

@Composable
fun <T> HigSegmentedControl(
    items: List<T>,
    selectedIndex: Int,
    onSelect: (Int, T) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 36.dp,
    itemContent: @Composable (item: T, isSelected: Boolean) -> Unit
) {
    val colors = LocalHigColors.current
    val safeIndex = selectedIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
    BoxWithConstraints(
        modifier = modifier
            .height(height)
            .clip(CircleShape)
            .background(colors.bgFillTertiary)
            .padding(3.dp)
    ) {
        val segmentWidth = maxWidth / items.size.coerceAtLeast(1)
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * safeIndex,
            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
            label = "segmentSlide"
        )

        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .shadow(
                    elevation = if (colors.isDark) 4.dp else 2.dp,
                    shape = CircleShape,
                    spotColor = Color(0x28000000)
                )
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(colors.segmentThumbTop, colors.segmentThumbBottom)))
        )

        Row(modifier = Modifier.fillMaxSize()) {
            items.forEachIndexed { index, item ->
                val isSelected = index == safeIndex
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelect(index, item) }
                        )
                ) {
                    itemContent(item, isSelected)
                }
            }
        }
    }
}

@Composable
fun AspectRatioShapeIcon(
    ratio: FrameRatio,
    tint: Color,
    modifier: Modifier = Modifier.size(18.dp),
    strokeWidth: Dp = 1.65.dp,
    fillAlpha: Float = 0.16f
) {
    Canvas(modifier = modifier) {
        val u = size.minDimension / 20f
        val (x, y, w, h, r) = when (ratio) {
            FrameRatio.PORTRAIT_4_5 -> floatArrayOf(4f, 3f, 12f, 14f, 2.4f)
            FrameRatio.SQUARE_1_1 -> floatArrayOf(3.75f, 3.75f, 12.5f, 12.5f, 2.4f)
            FrameRatio.TALL_3_4 -> floatArrayOf(5.5f, 2f, 9f, 16f, 2.2f)
            FrameRatio.LANDSCAPE_16_9 -> floatArrayOf(2f, 5.5f, 16f, 9f, 2.2f)
            FrameRatio.CLASSIC_4_3 -> floatArrayOf(2.5f, 4.25f, 15f, 11.5f, 2.2f)
        }
        val topLeft = Offset(x * u, y * u)
        val rectSize = Size(w * u, h * u)
        val corner = CornerRadius(r * u, r * u)

        drawRoundRect(color = tint.copy(alpha = fillAlpha), topLeft = topLeft, size = rectSize, cornerRadius = corner)
        drawRoundRect(
            color = tint,
            topLeft = topLeft,
            size = rectSize,
            cornerRadius = corner,
            style = Stroke(width = strokeWidth.toPx())
        )
    }
}

@Composable
fun HigIconBadge(
    gradientColors: List<Color>,
    content: @Composable () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Brush.verticalGradient(gradientColors))
            .drawWithContent {
                drawContent()
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        0f to Color.White.copy(alpha = 0.28f),
                        0.4f to Color.Transparent
                    ),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                    style = Stroke(width = 0.8.dp.toPx())
                )
            }
    ) {
        content()
    }
}

@Composable
fun HigCapsuleTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onDone: () -> Unit = {}
) {
    val colors = LocalHigColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .height(38.dp)
            .clip(CircleShape)
            .background(if (isFocused) colors.bgFillTertiary else colors.bgFillQuaternary)
            .drawBehind {
                if (isFocused) {
                    drawRoundRect(
                        color = colors.sysBlueTint,
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }
            .padding(horizontal = 16.dp)
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                color = colors.labelTertiary,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            interactionSource = interactionSource,
            cursorBrush = SolidColor(colors.sysBlue),
            textStyle = TextStyle(color = colors.labelPrimary, fontSize = 15.sp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun HigSettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalHigColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, color = colors.labelPrimary, fontSize = 16.sp)
            Text(
                text = subtitle,
                color = colors.labelSecondary,
                fontSize = 12.5.sp,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        HigSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun HigTopNavBar(
    inlineTitle: String,
    isScrolled: Boolean,
    onBack: () -> Unit,
    onDraft: (() -> Unit)? = null
) {
    val colors = LocalHigColors.current
    val titleAlpha by animateFloatAsState(if (isScrolled) 1f else 0f, tween(200), label = "titleAlpha")
    val stepsAlpha by animateFloatAsState(if (isScrolled) 0f else 1f, tween(200), label = "stepsAlpha")
    val borderColor by animateColorAsState(
        if (isScrolled) colors.separator else Color.Transparent,
        tween(200),
        label = "navBorder"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.bgNavGlass)
            .statusBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .clip(CircleShape)
                    .clickable(onClick = onBack)
                    .padding(horizontal = 4.dp, vertical = 8.dp)
            ) {
                HigIcons.ChevronLeft(color = colors.sysBlue, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(2.dp))
                Text(text = "Back", color = colors.sysBlue, fontSize = 17.sp)
            }

            Box(contentAlignment = Alignment.Center, modifier = Modifier.align(Alignment.Center)) {
                Text(
                    text = inlineTitle,
                    color = colors.labelPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.alpha(titleAlpha)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.alpha(stepsAlpha)
                ) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(colors.labelTertiary))
                    Box(Modifier.size(6.dp).clip(CircleShape).background(colors.labelTertiary))
                    Box(Modifier.size(width = 16.dp, height = 6.dp).clip(CircleShape).background(colors.sysBlue))
                }
            }

            if (onDraft != null) {
                Text(
                    text = "Draft",
                    color = colors.sysBlue,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .clip(CircleShape)
                        .clickable(onClick = onDraft)
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                )
            }
        }
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(borderColor))
    }
}

@Composable
fun HigBottomActionBar(
    primaryLabel: String,
    isVideo: Boolean,
    isPublishing: Boolean = false,
    uploadProgress: Float = 0f,
    onDraft: (() -> Unit)? = null,
    onPrimaryClick: () -> Unit
) {
    val colors = LocalHigColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.bgBarGlass)
            .navigationBarsPadding()
    ) {
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.separator))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            if (onDraft != null) {
                Hig3DCapsuleButton(
                    onClick = onDraft,
                    enabled = !isPublishing,
                    gradientColors = colors.btnSecondaryColors,
                    elevation = 2.dp,
                    shadowColor = Color(0x18000000),
                    modifier = Modifier.height(50.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HigIcons.SaveFloppy(color = colors.labelPrimary, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Draft",
                            color = colors.labelPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Hig3DCapsuleButton(
                onClick = onPrimaryClick,
                enabled = !isPublishing,
                gradientColors = colors.btnPrimaryColors,
                elevation = 8.dp,
                shadowColor = colors.btnPrimaryShadow,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) {
                if (isPublishing) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(17.dp)
                        )
                        val progressText = if (isVideo && uploadProgress > 0f) {
                            "Publishing ${(uploadProgress * 100).toInt()}%..."
                        } else {
                            "Publishing..."
                        }
                        Text(
                            text = progressText,
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (isVideo) {
                            HigIcons.FilmStrip(color = Color.White, modifier = Modifier.size(17.dp))
                        } else {
                            HigIcons.PhotoFrame(color = Color.White, modifier = Modifier.size(17.dp))
                        }
                        Text(
                            text = primaryLabel,
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

object HigIcons {
    @Composable
    fun ChevronLeft(color: Color, modifier: Modifier = Modifier) = Canvas(modifier) {
        val stroke = Stroke(width = size.minDimension * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val p = Path().apply {
            moveTo(size.width * 0.62f, size.height * 0.22f)
            lineTo(size.width * 0.34f, size.height * 0.50f)
            lineTo(size.width * 0.62f, size.height * 0.78f)
        }
        drawPath(p, color, style = stroke)
    }

    @Composable
    fun ChevronRight(color: Color, modifier: Modifier = Modifier) = Canvas(modifier) {
        val stroke = Stroke(width = size.minDimension * 0.13f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val p = Path().apply {
            moveTo(size.width * 0.38f, size.height * 0.22f)
            lineTo(size.width * 0.66f, size.height * 0.50f)
            lineTo(size.width * 0.38f, size.height * 0.78f)
        }
        drawPath(p, color, style = stroke)
    }

    @Composable
    fun Plus(color: Color, modifier: Modifier = Modifier) = Canvas(modifier) {
        val sw = size.minDimension * 0.12f
        drawLine(color, Offset(size.width * 0.5f, size.height * 0.22f), Offset(size.width * 0.5f, size.height * 0.78f), sw, StrokeCap.Round)
        drawLine(color, Offset(size.width * 0.22f, size.height * 0.5f), Offset(size.width * 0.78f, size.height * 0.5f), sw, StrokeCap.Round)
    }

    @Composable
    fun Close(color: Color, modifier: Modifier = Modifier) = Canvas(modifier) {
        val sw = size.minDimension * 0.16f
        drawLine(color, Offset(size.width * 0.22f, size.height * 0.22f), Offset(size.width * 0.78f, size.height * 0.78f), sw, StrokeCap.Round)
        drawLine(color, Offset(size.width * 0.78f, size.height * 0.22f), Offset(size.width * 0.22f, size.height * 0.78f), sw, StrokeCap.Round)
    }

    @Composable
    fun Check(color: Color, modifier: Modifier = Modifier) = Canvas(modifier) {
        val stroke = Stroke(width = size.minDimension * 0.16f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val p = Path().apply {
            moveTo(size.width * 0.18f, size.height * 0.52f)
            lineTo(size.width * 0.42f, size.height * 0.74f)
            lineTo(size.width * 0.84f, size.height * 0.26f)
        }
        drawPath(p, color, style = stroke)
    }

    @Composable
    fun MusicNote(color: Color, modifier: Modifier = Modifier) = Canvas(modifier) {
        val sw = size.minDimension * 0.11f
        val p = Path().apply {
            moveTo(size.width * 0.36f, size.height * 0.74f)
            lineTo(size.width * 0.36f, size.height * 0.24f)
            lineTo(size.width * 0.82f, size.height * 0.16f)
            lineTo(size.width * 0.82f, size.height * 0.66f)
        }
        drawPath(p, color, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(color, radius = size.minDimension * 0.13f, center = Offset(size.width * 0.25f, size.height * 0.75f))
        drawCircle(color, radius = size.minDimension * 0.13f, center = Offset(size.width * 0.71f, size.height * 0.67f))
    }

    @Composable
    fun Users(color: Color, modifier: Modifier = Modifier) = Canvas(modifier) {
        val sw = size.minDimension * 0.10f
        drawCircle(color, radius = size.minDimension * 0.16f, center = Offset(size.width * 0.40f, size.height * 0.32f), style = Stroke(sw))
        val body = Path().apply {
            moveTo(size.width * 0.14f, size.height * 0.84f)
            quadraticBezierTo(size.width * 0.40f, size.height * 0.56f, size.width * 0.66f, size.height * 0.84f)
        }
        drawPath(body, color, style = Stroke(sw, cap = StrokeCap.Round))
        val secondHead = Path().apply {
            moveTo(size.width * 0.66f, size.height * 0.22f)
            quadraticBezierTo(size.width * 0.80f, size.height * 0.32f, size.width * 0.66f, size.height * 0.44f)
        }
        drawPath(secondHead, color, style = Stroke(sw, cap = StrokeCap.Round))
        val secondBody = Path().apply {
            moveTo(size.width * 0.72f, size.height * 0.62f)
            quadraticBezierTo(size.width * 0.86f, size.height * 0.68f, size.width * 0.88f, size.height * 0.84f)
        }
        drawPath(secondBody, color, style = Stroke(sw, cap = StrokeCap.Round))
    }

    @Composable
    fun LocationPin(color: Color, modifier: Modifier = Modifier) = Canvas(modifier) {
        val sw = size.minDimension * 0.10f
        val p = Path().apply {
            moveTo(size.width * 0.5f, size.height * 0.88f)
            cubicTo(size.width * 0.20f, size.height * 0.62f, size.width * 0.18f, size.height * 0.38f, size.width * 0.26f, size.height * 0.25f)
            cubicTo(size.width * 0.34f, size.height * 0.12f, size.width * 0.66f, size.height * 0.12f, size.width * 0.74f, size.height * 0.25f)
            cubicTo(size.width * 0.82f, size.height * 0.38f, size.width * 0.80f, size.height * 0.62f, size.width * 0.5f, size.height * 0.88f)
            close()
        }
        drawPath(p, color, style = Stroke(sw, join = StrokeJoin.Round))
        drawCircle(color, radius = size.minDimension * 0.12f, center = Offset(size.width * 0.5f, size.height * 0.40f), style = Stroke(sw))
    }

    @Composable
    fun Sliders(color: Color, modifier: Modifier = Modifier) = Canvas(modifier) {
        val sw = size.minDimension * 0.12f
        val xs = listOf(0.22f, 0.50f, 0.78f)
        val knobs = listOf(0.58f, 0.34f, 0.66f)
        xs.forEachIndexed { i, xf ->
            drawLine(color, Offset(size.width * xf, size.height * 0.14f), Offset(size.width * xf, size.height * 0.86f), sw, StrokeCap.Round)
            drawLine(color, Offset(size.width * (xf - 0.11f), size.height * knobs[i]), Offset(size.width * (xf + 0.11f), size.height * knobs[i]), sw * 1.15f, StrokeCap.Round)
        }
    }

    @Composable
    fun PhotoFrame(color: Color, modifier: Modifier = Modifier) = Canvas(modifier) {
        val sw = size.minDimension * 0.10f
        drawRoundRect(
            color = color,
            topLeft = Offset(size.width * 0.12f, size.height * 0.14f),
            size = Size(size.width * 0.76f, size.height * 0.72f),
            cornerRadius = CornerRadius(size.minDimension * 0.14f, size.minDimension * 0.14f),
            style = Stroke(sw)
        )
        drawCircle(color, radius = size.minDimension * 0.08f, center = Offset(size.width * 0.35f, size.height * 0.36f))
        val mtn = Path().apply {
            moveTo(size.width * 0.22f, size.height * 0.82f)
            lineTo(size.width * 0.64f, size.height * 0.46f)
            lineTo(size.width * 0.86f, size.height * 0.66f)
        }
        drawPath(mtn, color, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    @Composable
    fun FilmStrip(color: Color, modifier: Modifier = Modifier) = Canvas(modifier) {
        val sw = size.minDimension * 0.10f
        drawRoundRect(
            color = color,
            topLeft = Offset(size.width * 0.10f, size.height * 0.12f),
            size = Size(size.width * 0.80f, size.height * 0.76f),
            cornerRadius = CornerRadius(size.minDimension * 0.14f, size.minDimension * 0.14f),
            style = Stroke(sw)
        )
        drawLine(color, Offset(size.width * 0.30f, size.height * 0.12f), Offset(size.width * 0.30f, size.height * 0.88f), sw)
        drawLine(color, Offset(size.width * 0.70f, size.height * 0.12f), Offset(size.width * 0.70f, size.height * 0.88f), sw)
        drawLine(color, Offset(size.width * 0.10f, size.height * 0.50f), Offset(size.width * 0.90f, size.height * 0.50f), sw)
    }

    @Composable
    fun SaveFloppy(color: Color, modifier: Modifier = Modifier) = Canvas(modifier) {
        val sw = size.minDimension * 0.10f
        val p = Path().apply {
            moveTo(size.width * 0.16f, size.height * 0.16f)
            lineTo(size.width * 0.68f, size.height * 0.16f)
            lineTo(size.width * 0.84f, size.height * 0.32f)
            lineTo(size.width * 0.84f, size.height * 0.84f)
            lineTo(size.width * 0.16f, size.height * 0.84f)
            close()
        }
        drawPath(p, color, style = Stroke(sw, join = StrokeJoin.Round))
        drawRect(color, topLeft = Offset(size.width * 0.32f, size.height * 0.54f), size = Size(size.width * 0.36f, size.height * 0.30f), style = Stroke(sw))
        drawRect(color, topLeft = Offset(size.width * 0.32f, size.height * 0.16f), size = Size(size.width * 0.30f, size.height * 0.20f), style = Stroke(sw))
    }

    @Composable
    fun Scissors(color: Color, modifier: Modifier = Modifier) = Canvas(modifier) {
        val sw = size.minDimension * 0.10f
        drawCircle(color, radius = size.minDimension * 0.13f, center = Offset(size.width * 0.26f, size.height * 0.28f), style = Stroke(sw))
        drawCircle(color, radius = size.minDimension * 0.13f, center = Offset(size.width * 0.26f, size.height * 0.72f), style = Stroke(sw))
        drawLine(color, Offset(size.width * 0.36f, size.height * 0.65f), Offset(size.width * 0.84f, size.height * 0.20f), sw, StrokeCap.Round)
        drawLine(color, Offset(size.width * 0.36f, size.height * 0.35f), Offset(size.width * 0.84f, size.height * 0.80f), sw, StrokeCap.Round)
    }

    @Composable
    fun PlayTriangle(color: Color, modifier: Modifier = Modifier) = Canvas(modifier) {
        val p = Path().apply {
            moveTo(size.width * 0.26f, size.height * 0.16f)
            lineTo(size.width * 0.84f, size.height * 0.50f)
            lineTo(size.width * 0.26f, size.height * 0.84f)
            close()
        }
        drawPath(p, color)
    }
}
