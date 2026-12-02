package com.chroma.studio.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.unit.dp

/**
 * Apple-inspired filled Lucide navigation icons matching lucide_icons_display.html.
 * Built with viewport-space linear gradients and clipped vector silhouettes.
 */
object MainNavFilledIcons {

    private const val HOUSE_BODY_PATH =
        "M3 10 a2 2 0 0 1 0.709 -1.528 l7 -5.999 a2 2 0 0 1 2.582 0 l7 5.999 A2 2 0 0 1 21 10 v9 a2 2 0 0 1 -2 2 H5 a2 2 0 0 1 -2 -2 z"

    private const val HOUSE_DOORWAY_PATH =
        "M14.5 21.2 v-7.45 a1.25 1.25 0 0 0 -1.25 -1.25 h-2.5 a1.25 1.25 0 0 0 -1.25 1.25 v7.45 Z"

    private const val SEARCH_HANDLE_PATH = "M21 21 L16.7 16.7"
    private const val SEARCH_LENS_PATH = "M11 3 a8 8 0 1 0 0 16 a8 8 0 1 0 0 -16 z"

    private const val GLOBE_SPHERE_PATH = "M12 2.4 a9.6 9.6 0 1 0 0 19.2 a9.6 9.6 0 1 0 0 -19.2 z"
    private const val GLOBE_CLIP_PATH = "M12 3.15 a8.85 8.85 0 1 0 0 17.7 a8.85 8.85 0 1 0 0 -17.7 z"
    private const val GLOBE_EQUATOR_PATH = "M2 12 H22"
    private const val GLOBE_MERIDIAN_PATH = "M12 2 a14.5 14.5 0 0 0 0 20 a14.5 14.5 0 0 0 0 -20"

    private const val MESSAGE_CIRCLE_PATH =
        "M2.992 16.342 a2 2 0 0 1 0.094 1.167 l-1.065 3.29 a1 1 0 0 0 1.236 1.168 l3.413 -0.998 a2 2 0 0 1 1.099 0.092 a10 10 0 1 0 -4.777 -4.719"

    private const val USER_HEAD_PATH = "M12 2.75 a4.25 4.25 0 1 0 0 8.5 a4.25 4.25 0 1 0 0 -8.5 z"
    private const val USER_SHOULDERS_PATH =
        "M4.5 19.25 A5.75 5.75 0 0 1 10.25 13.5 h3.5 a5.75 5.75 0 0 1 5.75 5.75 v0.25 a1.5 1.5 0 0 1 -1.5 1.5 H6 a1.5 1.5 0 0 1 -1.5 -1.5 Z"

    val Home: ImageVector by lazy {
        val gradHome = Brush.linearGradient(
            colors = listOf(Color(0xFFFFAC33), Color(0xFFFF7300)),
            start = Offset(12f, 2f),
            end = Offset(12f, 21f)
        )
        ImageVector.Builder(
            name = "MainNavFilledIcons.Home",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            addPath(
                pathData = addPathNodes(HOUSE_BODY_PATH),
                fill = gradHome
            )
            // Clip doorway to house body so base edge stays flush without overflow on dark/glass bars
            group(clipPathData = addPathNodes(HOUSE_BODY_PATH)) {
                addPath(
                    pathData = addPathNodes(HOUSE_DOORWAY_PATH),
                    fill = SolidColor(Color.White)
                )
            }
        }.build()
    }

    val Search: ImageVector by lazy {
        val gradSearch = Brush.linearGradient(
            colors = listOf(Color(0xFF6E7785), Color(0xFF3A414C)),
            start = Offset(12f, 2f),
            end = Offset(12f, 22f)
        )
        val gradSearchLens = Brush.linearGradient(
            colors = listOf(Color(0xFFF6FAFF), Color(0xFFDCEBFF)),
            start = Offset(11f, 3f),
            end = Offset(11f, 19f)
        )
        ImageVector.Builder(
            name = "MainNavFilledIcons.Search",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Handle drawn behind lens ring so junction stays seamless
            addPath(
                pathData = addPathNodes(SEARCH_HANDLE_PATH),
                stroke = gradSearch,
                strokeLineWidth = 2.4f,
                strokeLineCap = StrokeCap.Round
            )
            addPath(
                pathData = addPathNodes(SEARCH_LENS_PATH),
                fill = gradSearchLens,
                stroke = gradSearch,
                strokeLineWidth = 2.2f
            )
        }.build()
    }

    val Globe: ImageVector by lazy {
        val gradGlobe = Brush.linearGradient(
            colors = listOf(Color(0xFF45B6FF), Color(0xFF007AFF)),
            start = Offset(12f, 2f),
            end = Offset(12f, 22f)
        )
        val meridianStroke = SolidColor(Color.White.copy(alpha = 0.92f))
        ImageVector.Builder(
            name = "MainNavFilledIcons.Globe",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            addPath(
                pathData = addPathNodes(GLOBE_SPHERE_PATH),
                fill = gradGlobe
            )
            group(clipPathData = addPathNodes(GLOBE_CLIP_PATH)) {
                addPath(
                    pathData = addPathNodes(GLOBE_EQUATOR_PATH),
                    stroke = meridianStroke,
                    strokeLineWidth = 1.35f,
                    strokeLineCap = StrokeCap.Butt
                )
                addPath(
                    pathData = addPathNodes(GLOBE_MERIDIAN_PATH),
                    stroke = meridianStroke,
                    strokeLineWidth = 1.35f,
                    strokeLineCap = StrokeCap.Butt
                )
            }
        }.build()
    }

    val MessageCircle: ImageVector by lazy {
        val gradChat = Brush.linearGradient(
            colors = listOf(Color(0xFF57E36A), Color(0xFF24C73D)),
            start = Offset(12f, 2f),
            end = Offset(12f, 22f)
        )
        ImageVector.Builder(
            name = "MainNavFilledIcons.MessageCircle",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            addPath(
                pathData = addPathNodes(MESSAGE_CIRCLE_PATH),
                fill = gradChat
            )
        }.build()
    }

    val User: ImageVector by lazy {
        val gradUser = Brush.linearGradient(
            colors = listOf(Color(0xFF7C7AFF), Color(0xFF5856D6)),
            start = Offset(12f, 2f),
            end = Offset(12f, 21f)
        )
        ImageVector.Builder(
            name = "MainNavFilledIcons.User",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            addPath(
                pathData = addPathNodes(USER_HEAD_PATH),
                fill = gradUser
            )
            addPath(
                pathData = addPathNodes(USER_SHOULDERS_PATH),
                fill = gradUser
            )
        }.build()
    }
}
