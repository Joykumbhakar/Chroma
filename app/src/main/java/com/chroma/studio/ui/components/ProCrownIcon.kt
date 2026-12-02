package com.chroma.studio.ui.components

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Classic Apple-gold Lucide-style Crown with pedestal bar matching pro_icon.html (#1 Classic Crown).
 */
object ProCrownIcons {

    private const val CROWN_BODY_PATH =
        "M11.45 4.05 a0.6 0.6 0 0 1 1.1 0 l2.85 5.3 a1 1 0 0 0 1.52 0.28 l3.75 -3.2 a0.6 0.6 0 0 1 0.97 0.62 l-2.45 9.15 a1.2 1.2 0 0 1 -1.16 0.88 H5.97 a1.2 1.2 0 0 1 -1.16 -0.88 L2.36 7.05 a0.6 0.6 0 0 1 0.97 -0.62 l3.75 3.2 a1 1 0 0 0 1.52 -0.28 Z"

    private const val CROWN_PEDESTAL_PATH =
        "M6.575 18.35 H17.425 A1.175 1.175 0 0 1 17.425 20.7 H6.575 A1.175 1.175 0 0 1 6.575 18.35 Z"

    val ClassicCrown: ImageVector by lazy {
        val goldGrad = Brush.linearGradient(
            0.00f to Color(0xFFFFE24D),
            0.52f to Color(0xFFFFB800),
            1.00f to Color(0xFFF28C00),
            start = Offset(12f, 3f),
            end = Offset(12f, 20.5f)
        )
        val goldDeepGrad = Brush.linearGradient(
            0.00f to Color(0xFFF5A60A),
            1.00f to Color(0xFFDC7600),
            start = Offset(12f, 18f),
            end = Offset(12f, 21.2f)
        )
        ImageVector.Builder(
            name = "ProCrownIcons.ClassicCrown",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            addPath(
                pathData = addPathNodes(CROWN_BODY_PATH),
                fill = goldGrad
            )
            addPath(
                pathData = addPathNodes(CROWN_PEDESTAL_PATH),
                fill = goldDeepGrad
            )
        }.build()
    }
}

@Composable
fun ProCrownBadgeIcon(
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    Image(
        imageVector = ProCrownIcons.ClassicCrown,
        contentDescription = contentDescription,
        modifier = modifier
    )
}
