package com.chroma.studio.ui.components

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ============================================================================
// 1. EXACT DESIGN TOKENS â€” LIGHT (1:1 HTML SPEC) & ENHANCED DARK MODE
// ============================================================================

/**
 * Complete color token set for [ProfileEmptyState] and [GlassEmptyStateIcon].
 * Keeps Light Mode 1:1 with the HTML design while providing a balanced,
 * low-glare frosted dark-slate glass palette for Dark Mode.
 */
@Immutable
data class EmptyStatePalette(
    val background: Color,
    val pedestalTop: Color,
    val pedestalBottom: Color,
    val pedestalBorder: Color,
    val heading: Color,
    val subtext: Color,
    val glassStart: Color,
    val glassEnd: Color,
    val hairlineEdge: Color,
    val sheenStart: Color,
    val sheenMid: Color,
    val flashSheenStart: Color,
    val flashSheenMid: Color,
    val softRimStart: Color,
    val softRimEnd: Color,
    val crispRimStart: Color,
    val crispRimEnd: Color,
    val postsSun: Color,
    val postsPeakTop: Color,
    val postsPeakBottom: Color,
    val flashLightCatch: Color,
    val remixesStroke: Color,
    val savedPill: Color,
    val activeButtonBackground: Color,
    val activeButtonBorder: Color,
    val divider: Color
)

object EmptyStateDesignTokens {
    /** Exact 1:1 Light Mode palette matching the HTML/Tailwind specification. */
    val Light = EmptyStatePalette(
        background = Color(0xFFFFFFFF),
        pedestalTop = Color(0xFFF8FAFC).copy(alpha = 0.90f),
        pedestalBottom = Color(0xFFF1F5F9).copy(alpha = 0.55f),
        pedestalBorder = Color(0xFFE2E8F0).copy(alpha = 0.60f),
        heading = Color(0xFF1E293B),
        subtext = Color(0xFF94A3B8),
        glassStart = Color(0xFFEEF1F5),
        glassEnd = Color(0xFFD5DCE5),
        hairlineEdge = Color(0xFFC8D0DC).copy(alpha = 0.65f),
        sheenStart = Color.White.copy(alpha = 0.82f),
        sheenMid = Color.White.copy(alpha = 0.12f),
        flashSheenStart = Color.White.copy(alpha = 0.85f),
        flashSheenMid = Color.White.copy(alpha = 0.14f),
        softRimStart = Color.White.copy(alpha = 0.98f),
        softRimEnd = Color.White.copy(alpha = 0.28f),
        crispRimStart = Color.White.copy(alpha = 0.98f),
        crispRimEnd = Color.White.copy(alpha = 0.30f),
        postsSun = Color.White.copy(alpha = 0.96f),
        postsPeakTop = Color.White.copy(alpha = 0.95f),
        postsPeakBottom = Color.White.copy(alpha = 0.62f),
        flashLightCatch = Color.White.copy(alpha = 0.32f),
        remixesStroke = Color.White.copy(alpha = 0.96f),
        savedPill = Color.White.copy(alpha = 0.92f),
        activeButtonBackground = Color(0xFFF8FAFC),
        activeButtonBorder = Color(0xFFE2E8F0).copy(alpha = 0.80f),
        divider = Color(0xFFF1F5F9)
    )

    /** Refined single-tone frosted dark-slate glass palette for Dark Mode. */
    val Dark = EmptyStatePalette(
        background = Color(0xFF0B0F17),
        pedestalTop = Color(0xFF1E293B).copy(alpha = 0.62f),
        pedestalBottom = Color(0xFF0F172A).copy(alpha = 0.85f),
        pedestalBorder = Color(0xFF334155).copy(alpha = 0.55f),
        heading = Color(0xFFF1F5F9),
        subtext = Color(0xFF64748B),
        glassStart = Color(0xFF334155),
        glassEnd = Color(0xFF1E293B),
        hairlineEdge = Color(0xFF475569).copy(alpha = 0.65f),
        sheenStart = Color.White.copy(alpha = 0.16f),
        sheenMid = Color.White.copy(alpha = 0.04f),
        flashSheenStart = Color.White.copy(alpha = 0.20f),
        flashSheenMid = Color.White.copy(alpha = 0.05f),
        softRimStart = Color.White.copy(alpha = 0.26f),
        softRimEnd = Color.White.copy(alpha = 0.05f),
        crispRimStart = Color.White.copy(alpha = 0.28f),
        crispRimEnd = Color.White.copy(alpha = 0.06f),
        postsSun = Color(0xFFF1F5F9).copy(alpha = 0.85f),
        postsPeakTop = Color(0xFFE2E8F0).copy(alpha = 0.44f),
        postsPeakBottom = Color(0xFFCBD5E1).copy(alpha = 0.18f),
        flashLightCatch = Color.White.copy(alpha = 0.09f),
        remixesStroke = Color(0xFFF1F5F9).copy(alpha = 0.80f),
        savedPill = Color(0xFFF1F5F9).copy(alpha = 0.72f),
        activeButtonBackground = Color(0xFF1E293B).copy(alpha = 0.68f),
        activeButtonBorder = Color(0xFF334155).copy(alpha = 0.75f),
        divider = Color(0xFF1E293B)
    )

    fun palette(darkTheme: Boolean): EmptyStatePalette = if (darkTheme) Dark else Light
}

/**
 * Enumerates all five profile tab empty states with their exact default
 * heading, sub-text, and accessibility labels.
 */
@Immutable
enum class ProfileEmptyStateType(
    val label: String,
    val defaultHeading: String,
    val defaultSubtext: String
) {
    ALL_POSTS(
        label = "All Posts",
        defaultHeading = "Nothing here yet",
        defaultSubtext = "Create a post"
    ),
    POSTS(
        label = "Posts",
        defaultHeading = "No posts yet",
        defaultSubtext = "Create a post"
    ),
    FLASH(
        label = "Flash",
        defaultHeading = "No flashes yet",
        defaultSubtext = "Share a quick flash"
    ),
    REMIXES(
        label = "Remixes",
        defaultHeading = "No remixes yet",
        defaultSubtext = "Remix a post to start"
    ),
    SAVED(
        label = "Saved",
        defaultHeading = "Nothing saved yet",
        defaultSubtext = "Save posts for later"
    )
}

// ============================================================================
// 2. DROP-IN EMPTY STATE COMPOSABLE (EXACT DESIGN, ZERO OUTER SHADOWS)
// ============================================================================

/**
 * Exact empty state component matching the HTML specification in Light Mode
 * and seamlessly adapting to frosted dark-slate glass in Dark Mode:
 * - 96dp frosted-halo pedestal (`28dp` corner radius, vertical gradient,
 *   `1dp` hairline border, zero drop shadow)
 * - Centered 56dp single-tone frosted glass vector icon (zero drop shadow)
 * - 16dp vertical gap -> 17sp SemiBold heading (`-0.015em` tracking)
 * - 4dp vertical gap -> 14sp Regular sub-text
 *
 * Automatically follows [isSystemInDarkTheme] unless [darkTheme] or [palette]
 * is explicitly provided.
 *
 * Usage in your screen:
 * ```kotlin
 * ProfileEmptyState(type = ProfileEmptyStateType.POSTS)
 * ```
 */
@Composable
fun ProfileEmptyState(
    type: ProfileEmptyStateType,
    modifier: Modifier = Modifier,
    heading: String = type.defaultHeading,
    subtext: String = type.defaultSubtext,
    darkTheme: Boolean = isSystemInDarkTheme(),
    palette: EmptyStatePalette = EmptyStateDesignTokens.palette(darkTheme)
) {
    val pedestalShape = remember { RoundedCornerShape(28.dp) }
    val pedestalBrush = remember(palette) {
        Brush.verticalGradient(
            colors = listOf(
                palette.pedestalTop,
                palette.pedestalBottom
            )
        )
    }

    Column(
        modifier = modifier.widthIn(max = 320.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Airy Frosted Halo Pedestal around Icon (No Outer Shadow)
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(pedestalShape)
                .background(brush = pedestalBrush)
                .border(
                    width = 1.dp,
                    color = palette.pedestalBorder,
                    shape = pedestalShape
                ),
            contentAlignment = Alignment.Center
        ) {
            GlassEmptyStateIcon(
                type = type,
                size = 56.dp,
                contentDescription = null,
                darkTheme = darkTheme,
                palette = palette
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Short Heading (17sp SemiBold, -0.015em tracking = -0.255sp)
        Text(
            text = heading,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.255).sp,
            color = palette.heading,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(4.dp))

        // Simple Sub-text (14sp Normal)
        Text(
            text = subtext,
            fontSize = 14.sp,
            fontWeight = FontWeight.Normal,
            color = palette.subtext,
            textAlign = TextAlign.Center
        )
    }
}

// ============================================================================
// 3. PIXEL-EXACT 24x24 FROSTED GLASS VECTOR ICONS (CANVAS RENDERED)
//    All coordinates, linear gradient vectors, clip paths, corner radii,
//    and specular stroke widths match the SVG viewBox="0 0 24 24" 1:1.
// ============================================================================

/**
 * Renders any of the five single-tone frosted glass icons at any [size]
 * with crisp vector precision, automatic Light/Dark mode colors, and
 * zero outer shadow.
 */
@Composable
fun GlassEmptyStateIcon(
    type: ProfileEmptyStateType,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    contentDescription: String? = type.label,
    darkTheme: Boolean = isSystemInDarkTheme(),
    palette: EmptyStatePalette = EmptyStateDesignTokens.palette(darkTheme)
) {
    // Cache parsed SVG paths once and rebuild brushes only if the palette changes
    val paths = rememberGlassIconPaths()
    val brushes = rememberGlassIconBrushes(palette)

    val semanticModifier = if (contentDescription != null) {
        Modifier.semantics { this.contentDescription = contentDescription }
    } else {
        Modifier
    }

    Canvas(
        modifier = modifier
            .size(size)
            .then(semanticModifier)
    ) {
        if (this.size.width <= 0f || this.size.height <= 0f) return@Canvas

        // Scale the DrawScope from a 24x24 SVG user-space coordinate system
        // so all offsets, linearGradients, cornerRadii, and strokes match 1:1.
        scale(
            scaleX = this.size.width / 24f,
            scaleY = this.size.height / 24f,
            pivot = Offset.Zero
        ) {
            when (type) {
                ProfileEmptyStateType.ALL_POSTS -> drawAllPostsIcon(brushes, palette)
                ProfileEmptyStateType.POSTS -> drawPostsIcon(paths, brushes, palette)
                ProfileEmptyStateType.FLASH -> drawFlashIcon(paths, brushes, palette)
                ProfileEmptyStateType.REMIXES -> drawRemixesIcon(paths, brushes, palette)
                ProfileEmptyStateType.SAVED -> drawSavedIcon(paths, brushes, palette)
            }
        }
    }
}

/**
 * Holds theme-independent SVG Paths cached once in 24x24 coordinate space.
 */
private class GlassIconPaths(
    val postsFrameClipPath: Path,
    val postsMountainPath: Path,
    val flashBoltPath: Path,
    val flashLightCatchPath: Path,
    val remixesHeartPath: Path,
    val remixesHandshakeMainPath: Path,
    val remixesHandshakeFinger1Path: Path,
    val remixesHandshakeFinger2Path: Path,
    val savedBookmarkPath: Path
)

/**
 * Holds theme-aware Brushes cached per [EmptyStatePalette].
 */
private class GlassIconBrushes(
    val glassBrush: Brush,
    val standardSheenBrush: Brush,
    val flashSheenBrush: Brush,
    val softRimBrush: Brush,
    val crispRimBrush: Brush,
    val postsPeakBrush: Brush
)

@Composable
private fun rememberGlassIconPaths(): GlassIconPaths = remember {
    GlassIconPaths(
        postsFrameClipPath = Path().apply {
            addRoundRect(
                RoundRect(
                    left = 2.5f,
                    top = 2.5f,
                    right = 21.5f,
                    bottom = 21.5f,
                    cornerRadius = CornerRadius(4.5f, 4.5f)
                )
            )
        },
        postsMountainPath = parseSvgPathSafe(
            "M 4.8 21.6 L 13.75 12.65 a 2.1 2.1 0 0 1 2.97 0 L 21.8 17.7 V 22 H 4.8 Z"
        ),
        flashBoltPath = parseSvgPathSafe(
            "M 4 14 a 1 1 0 0 1 -0.78 -1.63 l 9.9 -10.2 a 0.5 0.5 0 0 1 0.86 0.46 " +
                "l -1.92 6.02 A 1 1 0 0 0 13 10 h 7 a 1 1 0 0 1 0.78 1.63 " +
                "l -9.9 10.2 a 0.5 0.5 0 0 1 -0.86 -0.46 l 1.92 -6.02 A 1 1 0 0 0 11 14 Z"
        ),
        flashLightCatchPath = parseSvgPathSafe("M 2 1 H 22 V 10.5 L 2 14 Z"),
        remixesHeartPath = parseSvgPathSafe(
            "M 19 14 c 1.49 -1.46 3 -3.21 3 -5.5 A 5.5 5.5 0 0 0 16.5 3 " +
                "c -1.76 0 -3 0.5 -4.5 2 c -1.5 -1.5 -2.74 -2 -4.5 -2 " +
                "A 5.5 5.5 0 0 0 2 8.5 c 0 2.3 1.5 4.05 3 5.5 l 7 7 Z"
        ),
        remixesHandshakeMainPath = parseSvgPathSafe(
            "M 12 5 L 9.04 7.96 a 2.17 2.17 0 0 0 0 3.08 c 0.82 0.82 2.13 0.85 3 0.07 " +
                "l 2.07 -1.9 a 2.82 2.82 0 0 1 3.79 0 l 2.96 2.66"
        ),
        remixesHandshakeFinger1Path = parseSvgPathSafe("M 18 15 L 16 13"),
        remixesHandshakeFinger2Path = parseSvgPathSafe("M 15 18 L 13 16"),
        savedBookmarkPath = parseSvgPathSafe(
            "M 19 20.65 a 0.55 0.55 0 0 1 -0.84 0.47 L 12 17.35 l -6.16 3.77 " +
                "a 0.55 0.55 0 0 1 -0.84 -0.47 V 5 a 2.3 2.3 0 0 1 2.3 -2.3 h 9.4 " +
                "A 2.3 2.3 0 0 1 19 5 v 15.65 Z"
        )
    )
}

@Composable
private fun rememberGlassIconBrushes(palette: EmptyStatePalette): GlassIconBrushes =
    remember(palette) {
        GlassIconBrushes(
            // Base glass gradient: (2, 2) -> (22, 22)
            glassBrush = Brush.linearGradient(
                colors = listOf(palette.glassStart, palette.glassEnd),
                start = Offset(2f, 2f),
                end = Offset(22f, 22f)
            ),
            // Standard top-left diagonal sheen: (2, 1.5) -> (17, 17)
            standardSheenBrush = Brush.linearGradient(
                colorStops = arrayOf(
                    0.00f to palette.sheenStart,
                    0.48f to palette.sheenMid,
                    0.68f to Color.White.copy(alpha = 0.00f)
                ),
                start = Offset(2f, 1.5f),
                end = Offset(17f, 17f)
            ),
            // Slightly brighter sheen for Flash bolt: (2, 1.5) -> (17, 17)
            flashSheenBrush = Brush.linearGradient(
                colorStops = arrayOf(
                    0.00f to palette.flashSheenStart,
                    0.48f to palette.flashSheenMid,
                    0.68f to Color.White.copy(alpha = 0.00f)
                ),
                start = Offset(2f, 1.5f),
                end = Offset(17f, 17f)
            ),
            // Specular inner rim for rectangular icons (All Posts, Posts)
            softRimBrush = Brush.linearGradient(
                colors = listOf(palette.softRimStart, palette.softRimEnd),
                start = Offset(2f, 2f),
                end = Offset(22f, 22f)
            ),
            // Specular inner rim for shaped icons (Flash, Remixes, Saved)
            crispRimBrush = Brush.linearGradient(
                colors = listOf(palette.crispRimStart, palette.crispRimEnd),
                start = Offset(2f, 2f),
                end = Offset(22f, 22f)
            ),
            // Posts mountain translucent gradient: (12, 12) -> (12, 22)
            postsPeakBrush = Brush.linearGradient(
                colors = listOf(palette.postsPeakTop, palette.postsPeakBottom),
                start = Offset(12f, 12f),
                end = Offset(12f, 22f)
            )
        )
    }

/**
 * Safely parses an SVG path string into a Compose [Path].
 */
private fun parseSvgPathSafe(pathData: String): Path {
    return try {
        PathParser().parsePathString(pathData).toPath()
    } catch (_: Exception) {
        Path()
    }
}

/**
 * 1. All Posts (layout-grid): Four uniform frosted glass tiles.
 */
private fun DrawScope.drawAllPostsIcon(
    brushes: GlassIconBrushes,
    palette: EmptyStatePalette
) {
    val tileOrigins = listOf(
        Offset(2.5f, 2.5f),
        Offset(13f, 2.5f),
        Offset(2.5f, 13f),
        Offset(13f, 13f)
    )
    val tileSize = Size(8.5f, 8.5f)
    val outerRadius = CornerRadius(2.5f, 2.5f)
    val innerSize = Size(7.4f, 7.4f)
    val innerRadius = CornerRadius(1.95f, 1.95f)

    tileOrigins.forEach { origin ->
        // Base glass fill + hairline edge
        drawRoundRect(
            brush = brushes.glassBrush,
            topLeft = origin,
            size = tileSize,
            cornerRadius = outerRadius
        )
        drawRoundRect(
            color = palette.hairlineEdge,
            topLeft = origin,
            size = tileSize,
            cornerRadius = outerRadius,
            style = Stroke(width = 0.6f)
        )
        // Diagonal specular sheen
        drawRoundRect(
            brush = brushes.standardSheenBrush,
            topLeft = origin,
            size = tileSize,
            cornerRadius = outerRadius
        )
        // Inner specular rim
        drawRoundRect(
            brush = brushes.softRimBrush,
            topLeft = Offset(origin.x + 0.55f, origin.y + 0.55f),
            size = innerSize,
            cornerRadius = innerRadius,
            style = Stroke(width = 0.75f)
        )
    }
}

/**
 * 2. Posts (image): Frosted glass frame with luminous sun orb & peak.
 */
private fun DrawScope.drawPostsIcon(
    paths: GlassIconPaths,
    brushes: GlassIconBrushes,
    palette: EmptyStatePalette
) {
    val frameOrigin = Offset(2.5f, 2.5f)
    val frameSize = Size(19f, 19f)
    val frameRadius = CornerRadius(4.5f, 4.5f)

    // Uniform frosted glass frame
    drawRoundRect(
        brush = brushes.glassBrush,
        topLeft = frameOrigin,
        size = frameSize,
        cornerRadius = frameRadius
    )

    // Clipped interior elements
    clipPath(paths.postsFrameClipPath) {
        // Frosted sun orb
        drawCircle(
            color = palette.postsSun,
            radius = 2.05f,
            center = Offset(8.6f, 8.5f)
        )
        // Soft translucent mountain peak
        drawPath(
            path = paths.postsMountainPath,
            brush = brushes.postsPeakBrush
        )
        // Top-left glass sheen
        drawRoundRect(
            brush = brushes.standardSheenBrush,
            topLeft = frameOrigin,
            size = frameSize,
            cornerRadius = frameRadius
        )
    }

    // Crisp hairline outer edge
    drawRoundRect(
        color = palette.hairlineEdge,
        topLeft = frameOrigin,
        size = frameSize,
        cornerRadius = frameRadius,
        style = Stroke(width = 0.6f)
    )
    // Inner specular rim
    drawRoundRect(
        brush = brushes.softRimBrush,
        topLeft = Offset(3.1f, 3.1f),
        size = Size(17.8f, 17.8f),
        cornerRadius = CornerRadius(3.9f, 3.9f),
        style = Stroke(width = 0.8f)
    )
}

/**
 * 3. Flash (zap): Uniform frosted glass bolt with angled light catch.
 */
private fun DrawScope.drawFlashIcon(
    paths: GlassIconPaths,
    brushes: GlassIconBrushes,
    palette: EmptyStatePalette
) {
    // Base glass fill + outer hairline stroke
    drawPath(
        path = paths.flashBoltPath,
        brush = brushes.glassBrush
    )
    drawPath(
        path = paths.flashBoltPath,
        color = palette.hairlineEdge,
        style = Stroke(width = 0.6f, join = StrokeJoin.Round)
    )

    clipPath(paths.flashBoltPath) {
        // Soft angled frosted light catch
        drawPath(
            path = paths.flashLightCatchPath,
            color = palette.flashLightCatch
        )
        // Diagonal specular sheen
        drawRect(
            brush = brushes.flashSheenBrush,
            topLeft = Offset(2f, 1f),
            size = Size(20f, 22f)
        )
        // Inner specular rim (clipped to interior half of 1.4f stroke)
        drawPath(
            path = paths.flashBoltPath,
            brush = brushes.crispRimBrush,
            style = Stroke(width = 1.4f, join = StrokeJoin.Round)
        )
    }
}

/**
 * 4. Remixes (heart-handshake): Uniform glass heart with etched clasp lines.
 */
private fun DrawScope.drawRemixesIcon(
    paths: GlassIconPaths,
    brushes: GlassIconBrushes,
    palette: EmptyStatePalette
) {
    // Base glass fill + outer hairline stroke
    drawPath(
        path = paths.remixesHeartPath,
        brush = brushes.glassBrush
    )
    drawPath(
        path = paths.remixesHeartPath,
        color = palette.hairlineEdge,
        style = Stroke(width = 0.6f, join = StrokeJoin.Round)
    )

    clipPath(paths.remixesHeartPath) {
        // Top-left glass sheen
        drawRect(
            brush = brushes.standardSheenBrush,
            topLeft = Offset(1f, 2f),
            size = Size(22f, 20f)
        )
        // Clean etched handshake lines
        val handshakeStroke = Stroke(
            width = 1.65f,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        drawPath(paths.remixesHandshakeMainPath, color = palette.remixesStroke, style = handshakeStroke)
        drawPath(paths.remixesHandshakeFinger1Path, color = palette.remixesStroke, style = handshakeStroke)
        drawPath(paths.remixesHandshakeFinger2Path, color = palette.remixesStroke, style = handshakeStroke)

        // Inner specular rim
        drawPath(
            path = paths.remixesHeartPath,
            brush = brushes.crispRimBrush,
            style = Stroke(width = 1.4f, join = StrokeJoin.Round)
        )
    }
}

/**
 * 5. Saved (bookmark): Uniform glass bookmark with minimal frosted accent pill.
 */
private fun DrawScope.drawSavedIcon(
    paths: GlassIconPaths,
    brushes: GlassIconBrushes,
    palette: EmptyStatePalette
) {
    // Base glass fill + outer hairline stroke
    drawPath(
        path = paths.savedBookmarkPath,
        brush = brushes.glassBrush
    )
    drawPath(
        path = paths.savedBookmarkPath,
        color = palette.hairlineEdge,
        style = Stroke(width = 0.6f, join = StrokeJoin.Round)
    )

    clipPath(paths.savedBookmarkPath) {
        // Diagonal specular sheen
        drawRect(
            brush = brushes.standardSheenBrush,
            topLeft = Offset(4f, 2f),
            size = Size(16f, 20f)
        )
        // Minimal frosted accent pill
        drawRoundRect(
            color = palette.savedPill,
            topLeft = Offset(8.6f, 6.8f),
            size = Size(6.8f, 1.55f),
            cornerRadius = CornerRadius(0.78f, 0.78f)
        )
        // Inner specular rim
        drawPath(
            path = paths.savedBookmarkPath,
            brush = brushes.crispRimBrush,
            style = Stroke(width = 1.4f, join = StrokeJoin.Round)
        )
    }
}

