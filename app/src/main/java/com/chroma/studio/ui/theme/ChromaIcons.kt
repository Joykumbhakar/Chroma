package com.chroma.studio.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object ChromaIcons {
    private var _heartFilled: ImageVector? = null
    private var _bookmarkFilled: ImageVector? = null
    private var _houseFilled: ImageVector? = null
    private var _searchFilled: ImageVector? = null
    private var _globeFilled: ImageVector? = null
    private var _flameFilled: ImageVector? = null
    private var _filmFilled: ImageVector? = null
    private var _clockFilled: ImageVector? = null
    private var _layoutGridFilled: ImageVector? = null
    private var _sendFilled: ImageVector? = null
    private var _shareFilled: ImageVector? = null
    private var _starFilled: ImageVector? = null
    private var _heartHandshakeFilled: ImageVector? = null
    private var _thumbsUpFilled: ImageVector? = null
    private var _thumbsDownFilled: ImageVector? = null
    private var _pinFilled: ImageVector? = null

    val HeartFilled: ImageVector
        get() {
            if (_heartFilled != null) return _heartFilled!!
            _heartFilled = ImageVector.Builder(
                name = "HeartFilled",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    pathFillType = PathFillType.NonZero
                ) {
                    moveTo(12.0f, 21.35f)
                    lineTo(10.55f, 20.03f)
                    curveTo(5.4f, 15.36f, 2.0f, 12.28f, 2.0f, 8.5f)
                    curveTo(2.0f, 5.42f, 4.42f, 3.0f, 7.5f, 3.0f)
                    curveTo(9.24f, 3.0f, 10.91f, 3.81f, 12.0f, 5.09f)
                    curveTo(13.09f, 3.81f, 14.76f, 3.0f, 16.5f, 3.0f)
                    curveTo(19.58f, 3.0f, 22.0f, 5.42f, 22.0f, 8.5f)
                    curveTo(22.0f, 12.28f, 18.6f, 15.36f, 13.45f, 20.04f)
                    lineTo(12.0f, 21.35f)
                    close()
                }
            }.build()
            return _heartFilled!!
        }

    val ThumbsUpFilled: ImageVector
        get() {
            if (_thumbsUpFilled != null) return _thumbsUpFilled!!
            _thumbsUpFilled = ImageVector.Builder(
                name = "ThumbsUpFilled",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(1f, 21f)
                    horizontalLineTo(5f)
                    verticalLineTo(9f)
                    horizontalLineTo(1f)
                    verticalLineTo(21f)
                    close()
                    moveTo(23f, 10f)
                    curveTo(23f, 8.9f, 22.1f, 8f, 21f, 8f)
                    horizontalLineTo(14.69f)
                    lineTo(15.64f, 3.43f)
                    lineTo(15.67f, 3.11f)
                    curveTo(15.67f, 2.7f, 15.5f, 2.32f, 15.23f, 2.05f)
                    lineTo(14.17f, 1f)
                    lineTo(7.59f, 7.59f)
                    curveTo(7.22f, 7.95f, 7f, 8.45f, 7f, 9f)
                    verticalLineTo(19f)
                    curveTo(7f, 20.1f, 7.9f, 21f, 9f, 21f)
                    horizontalLineTo(18f)
                    curveTo(18.83f, 21f, 19.54f, 20.5f, 19.84f, 19.78f)
                    lineTo(22.86f, 12.73f)
                    curveTo(22.95f, 12.5f, 23f, 12.26f, 23f, 12f)
                    verticalLineTo(10f)
                    close()
                }
            }.build()
            return _thumbsUpFilled!!
        }

    val ThumbsDownFilled: ImageVector
        get() {
            if (_thumbsDownFilled != null) return _thumbsDownFilled!!
            _thumbsDownFilled = ImageVector.Builder(
                name = "ThumbsDownFilled",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(22f, 3f)
                    horizontalLineTo(18f)
                    verticalLineTo(15f)
                    horizontalLineTo(22f)
                    verticalLineTo(3f)
                    close()
                    moveTo(1f, 14f)
                    curveTo(1f, 15.1f, 1.9f, 16f, 3f, 16f)
                    horizontalLineTo(9.31f)
                    lineTo(8.36f, 20.57f)
                    lineTo(8.33f, 20.89f)
                    curveTo(8.33f, 21.3f, 8.5f, 21.68f, 8.77f, 21.95f)
                    lineTo(9.83f, 23f)
                    lineTo(16.41f, 16.41f)
                    curveTo(16.78f, 16.05f, 17f, 15.55f, 17f, 15f)
                    verticalLineTo(5f)
                    curveTo(17f, 3.9f, 16.1f, 3f, 15f, 3f)
                    horizontalLineTo(6f)
                    curveTo(5.17f, 3f, 4.46f, 3.5f, 4.16f, 4.22f)
                    lineTo(1.14f, 11.27f)
                    curveTo(1.05f, 11.5f, 1f, 11.74f, 1f, 12f)
                    verticalLineTo(14f)
                    close()
                }
            }.build()
            return _thumbsDownFilled!!
        }

    val PinFilled: ImageVector
        get() {
            if (_pinFilled != null) return _pinFilled!!
            _pinFilled = ImageVector.Builder(
                name = "PinFilled",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(16f, 12f)
                    verticalLineTo(4f)
                    horizontalLineTo(17f)
                    verticalLineTo(2f)
                    horizontalLineTo(7f)
                    verticalLineTo(4f)
                    horizontalLineTo(8f)
                    verticalLineTo(12f)
                    lineTo(5.5f, 14f)
                    verticalLineTo(16f)
                    horizontalLineTo(11.2f)
                    verticalLineTo(22f)
                    lineTo(12f, 23f)
                    lineTo(12.8f, 22f)
                    verticalLineTo(16f)
                    horizontalLineTo(18.5f)
                    verticalLineTo(14f)
                    lineTo(16f, 12f)
                    close()
                }
            }.build()
            return _pinFilled!!
        }

    /** Solid rounded-corner, soft-notch bookmark matching active saved UI states. */
    val BookmarkFilled: ImageVector
        get() {
            if (_bookmarkFilled != null) return _bookmarkFilled!!
            _bookmarkFilled = ImageVector.Builder(
                name = "BookmarkFilled",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    pathFillType = PathFillType.NonZero
                ) {
                    moveTo(5.0f, 5.5f)
                    arcTo(2.5f, 2.5f, 0f, false, true, 7.5f, 3.0f)
                    horizontalLineTo(16.5f)
                    arcTo(2.5f, 2.5f, 0f, false, true, 19.0f, 5.5f)
                    verticalLineTo(19.55f)
                    curveTo(19.0f, 20.85f, 17.75f, 21.45f, 16.7f, 20.85f)
                    lineTo(13.35f, 18.25f)
                    quadTo(12.0f, 17.2f, 10.65f, 18.25f)
                    lineTo(7.3f, 20.85f)
                    curveTo(6.25f, 21.45f, 5.0f, 20.85f, 5.0f, 19.55f)
                    close()
                }
            }.build()
            return _bookmarkFilled!!
        }

    /** Solid house with doorway cut-out for active Home navigation tab. */
    val HouseFilled: ImageVector
        get() {
            if (_houseFilled != null) return _houseFilled!!
            _houseFilled = ImageVector.Builder(
                name = "HouseFilled",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    pathFillType = PathFillType.EvenOdd
                ) {
                    moveTo(10.7f, 2.65f)
                    arcTo(2.0f, 2.0f, 0f, false, true, 13.3f, 2.65f)
                    lineTo(20.3f, 8.65f)
                    arcTo(2.0f, 2.0f, 0f, false, true, 21.0f, 10.17f)
                    verticalLineTo(19.5f)
                    arcTo(2.0f, 2.0f, 0f, false, true, 19.0f, 21.5f)
                    horizontalLineTo(5.0f)
                    arcTo(2.0f, 2.0f, 0f, false, true, 3.0f, 19.5f)
                    verticalLineTo(10.17f)
                    arcTo(2.0f, 2.0f, 0f, false, true, 3.7f, 8.65f)
                    close()

                    // Doorway cutout
                    moveTo(9.5f, 14.0f)
                    arcTo(1.2f, 1.2f, 0f, false, true, 10.7f, 12.8f)
                    horizontalLineTo(13.3f)
                    arcTo(1.2f, 1.2f, 0f, false, true, 14.5f, 14.0f)
                    verticalLineTo(21.5f)
                    horizontalLineTo(9.5f)
                    close()
                }
            }.build()
            return _houseFilled!!
        }

    /** Bold filled-ring magnifying glass for active Explore/Search tab. */
    val SearchFilled: ImageVector
        get() {
            if (_searchFilled != null) return _searchFilled!!
            _searchFilled = ImageVector.Builder(
                name = "SearchFilled",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    pathFillType = PathFillType.EvenOdd
                ) {
                    // Outer lens circle (cx=10.5, cy=10.5, r=8.0)
                    moveTo(10.5f, 2.5f)
                    arcTo(8.0f, 8.0f, 0f, true, true, 10.5f, 18.5f)
                    arcTo(8.0f, 8.0f, 0f, true, true, 10.5f, 2.5f)
                    close()

                    // Inner aperture cutout (cx=10.5, cy=10.5, r=4.3)
                    moveTo(10.5f, 6.2f)
                    arcTo(4.3f, 4.3f, 0f, true, true, 10.5f, 14.8f)
                    arcTo(4.3f, 4.3f, 0f, true, true, 10.5f, 6.2f)
                    close()
                }
                path(
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 3.2f,
                    strokeLineCap = StrokeCap.Round
                ) {
                    moveTo(16.2f, 16.2f)
                    lineTo(20.8f, 20.8f)
                }
            }.build()
            return _searchFilled!!
        }

    /** Solid globe with equator and curved meridian segments for active Community tab. */
    val GlobeFilled: ImageVector
        get() {
            if (_globeFilled != null) return _globeFilled!!
            _globeFilled = ImageVector.Builder(
                name = "GlobeFilled",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    pathFillType = PathFillType.EvenOdd
                ) {
                    // Outer sphere
                    moveTo(12.0f, 2.0f)
                    arcTo(10.0f, 10.0f, 0f, true, true, 12.0f, 22.0f)
                    arcTo(10.0f, 10.0f, 0f, true, true, 12.0f, 2.0f)
                    close()

                    // Equator slit (full horizontal band)
                    moveTo(2.0f, 11.2f)
                    horizontalLineTo(22.0f)
                    verticalLineTo(12.8f)
                    horizontalLineTo(2.0f)
                    close()

                    // Upper meridian crescent cutouts (non-overlapping with equator)
                    moveTo(10.6f, 2.4f)
                    curveTo(7.4f, 4.4f, 6.6f, 8.2f, 6.6f, 11.2f)
                    horizontalLineTo(8.1f)
                    curveTo(8.1f, 8.2f, 8.9f, 4.8f, 11.4f, 2.5f)
                    close()

                    moveTo(13.4f, 2.4f)
                    curveTo(16.6f, 4.4f, 17.4f, 8.2f, 17.4f, 11.2f)
                    horizontalLineTo(15.9f)
                    curveTo(15.9f, 8.2f, 15.1f, 4.8f, 12.6f, 2.5f)
                    close()

                    // Lower meridian crescent cutouts (non-overlapping with equator)
                    moveTo(10.6f, 21.6f)
                    curveTo(7.4f, 19.6f, 6.6f, 15.8f, 6.6f, 12.8f)
                    horizontalLineTo(8.1f)
                    curveTo(8.1f, 15.8f, 8.9f, 19.2f, 11.4f, 21.5f)
                    close()

                    moveTo(13.4f, 21.6f)
                    curveTo(16.6f, 19.6f, 17.4f, 15.8f, 17.4f, 12.8f)
                    horizontalLineTo(15.9f)
                    curveTo(15.9f, 15.8f, 15.1f, 19.2f, 12.6f, 21.5f)
                    close()
                }
            }.build()
            return _globeFilled!!
        }

    /** Solid flame for active Trending states. */
    val FlameFilled: ImageVector
        get() {
            if (_flameFilled != null) return _flameFilled!!
            _flameFilled = ImageVector.Builder(
                name = "FlameFilled",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(12.0f, 2.2f)
                    curveTo(12.0f, 2.2f, 16.5f, 6.1f, 16.5f, 10.2f)
                    curveTo(17.9f, 9.2f, 18.6f, 7.6f, 18.6f, 7.6f)
                    curveTo(19.6f, 9.4f, 20.0f, 11.5f, 20.0f, 13.5f)
                    curveTo(20.0f, 18.2f, 16.4f, 21.8f, 12.0f, 21.8f)
                    curveTo(7.6f, 21.8f, 4.0f, 18.2f, 4.0f, 13.5f)
                    curveTo(4.0f, 9.8f, 6.4f, 6.4f, 9.4f, 4.2f)
                    curveTo(10.4f, 3.5f, 11.4f, 2.8f, 12.0f, 2.2f)
                    close()
                }
            }.build()
            return _flameFilled!!
        }

    /** Solid film strip with sprocket frame cutouts for active Flash filter. */
    val FilmFilled: ImageVector
        get() {
            if (_filmFilled != null) return _filmFilled!!
            _filmFilled = ImageVector.Builder(
                name = "FilmFilled",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    pathFillType = PathFillType.EvenOdd
                ) {
                    moveTo(4.5f, 3.0f)
                    horizontalLineTo(19.5f)
                    arcTo(2.0f, 2.0f, 0f, false, true, 21.5f, 5.0f)
                    verticalLineTo(19.0f)
                    arcTo(2.0f, 2.0f, 0f, false, true, 19.5f, 21.0f)
                    horizontalLineTo(4.5f)
                    arcTo(2.0f, 2.0f, 0f, false, true, 2.5f, 19.0f)
                    verticalLineTo(5.0f)
                    arcTo(2.0f, 2.0f, 0f, false, true, 4.5f, 3.0f)
                    close()

                    // Left sprockets
                    moveTo(4.2f, 5.5f); horizontalLineTo(6.6f); verticalLineTo(8.5f); horizontalLineTo(4.2f); close()
                    moveTo(4.2f, 10.5f); horizontalLineTo(6.6f); verticalLineTo(13.5f); horizontalLineTo(4.2f); close()
                    moveTo(4.2f, 15.5f); horizontalLineTo(6.6f); verticalLineTo(18.5f); horizontalLineTo(4.2f); close()

                    // Right sprockets
                    moveTo(17.4f, 5.5f); horizontalLineTo(19.8f); verticalLineTo(8.5f); horizontalLineTo(17.4f); close()
                    moveTo(17.4f, 10.5f); horizontalLineTo(19.8f); verticalLineTo(13.5f); horizontalLineTo(17.4f); close()
                    moveTo(17.4f, 15.5f); horizontalLineTo(19.8f); verticalLineTo(18.5f); horizontalLineTo(17.4f); close()

                    // Center divider bar
                    moveTo(8.2f, 11.2f); horizontalLineTo(15.8f); verticalLineTo(12.8f); horizontalLineTo(8.2f); close()
                }
            }.build()
            return _filmFilled!!
        }

    /** Solid clock with hand cutout for active Latest/Recent sort states. */
    val ClockFilled: ImageVector
        get() {
            if (_clockFilled != null) return _clockFilled!!
            _clockFilled = ImageVector.Builder(
                name = "ClockFilled",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    pathFillType = PathFillType.EvenOdd
                ) {
                    moveTo(12.0f, 2.5f)
                    arcTo(9.5f, 9.5f, 0f, true, true, 12.0f, 21.5f)
                    arcTo(9.5f, 9.5f, 0f, true, true, 12.0f, 2.5f)
                    close()

                    // Continuous L-hand cutout
                    moveTo(11.1f, 6.8f)
                    horizontalLineTo(12.9f)
                    verticalLineTo(11.6f)
                    horizontalLineTo(16.6f)
                    verticalLineTo(13.4f)
                    horizontalLineTo(11.1f)
                    close()
                }
            }.build()
            return _clockFilled!!
        }

    /** Solid 2x2 rounded grid tiles for active All filter chips. */
    val LayoutGridFilled: ImageVector
        get() {
            if (_layoutGridFilled != null) return _layoutGridFilled!!
            _layoutGridFilled = ImageVector.Builder(
                name = "LayoutGridFilled",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    // Top-left
                    moveTo(4.5f, 3.0f); horizontalLineTo(9.0f)
                    arcTo(1.5f, 1.5f, 0f, false, true, 10.5f, 4.5f)
                    verticalLineTo(9.0f)
                    arcTo(1.5f, 1.5f, 0f, false, true, 9.0f, 10.5f)
                    horizontalLineTo(4.5f)
                    arcTo(1.5f, 1.5f, 0f, false, true, 3.0f, 9.0f)
                    verticalLineTo(4.5f)
                    arcTo(1.5f, 1.5f, 0f, false, true, 4.5f, 3.0f)
                    close()

                    // Top-right
                    moveTo(15.0f, 3.0f); horizontalLineTo(19.5f)
                    arcTo(1.5f, 1.5f, 0f, false, true, 21.0f, 4.5f)
                    verticalLineTo(9.0f)
                    arcTo(1.5f, 1.5f, 0f, false, true, 19.5f, 10.5f)
                    horizontalLineTo(15.0f)
                    arcTo(1.5f, 1.5f, 0f, false, true, 13.5f, 9.0f)
                    verticalLineTo(4.5f)
                    arcTo(1.5f, 1.5f, 0f, false, true, 15.0f, 3.0f)
                    close()

                    // Bottom-left
                    moveTo(4.5f, 13.5f); horizontalLineTo(9.0f)
                    arcTo(1.5f, 1.5f, 0f, false, true, 10.5f, 15.0f)
                    verticalLineTo(19.5f)
                    arcTo(1.5f, 1.5f, 0f, false, true, 9.0f, 21.0f)
                    horizontalLineTo(4.5f)
                    arcTo(1.5f, 1.5f, 0f, false, true, 3.0f, 19.5f)
                    verticalLineTo(15.0f)
                    arcTo(1.5f, 1.5f, 0f, false, true, 4.5f, 13.5f)
                    close()

                    // Bottom-right
                    moveTo(15.0f, 13.5f); horizontalLineTo(19.5f)
                    arcTo(1.5f, 1.5f, 0f, false, true, 21.0f, 15.0f)
                    verticalLineTo(19.5f)
                    arcTo(1.5f, 1.5f, 0f, false, true, 19.5f, 21.0f)
                    horizontalLineTo(15.0f)
                    arcTo(1.5f, 1.5f, 0f, false, true, 13.5f, 19.5f)
                    verticalLineTo(15.0f)
                    arcTo(1.5f, 1.5f, 0f, false, true, 15.0f, 13.5f)
                    close()
                }
            }.build()
            return _layoutGridFilled!!
        }

    /** Solid paper plane for active Messages filter / Send states. */
    val SendFilled: ImageVector
        get() {
            if (_sendFilled != null) return _sendFilled!!
            _sendFilled = ImageVector.Builder(
                name = "SendFilled",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(21.4f, 2.6f)
                    arcTo(1.0f, 1.0f, 0f, false, true, 22.0f, 3.8f)
                    lineTo(15.4f, 21.4f)
                    arcTo(1.0f, 1.0f, 0f, false, true, 13.6f, 21.5f)
                    lineTo(10.3f, 15.0f)
                    lineTo(16.8f, 7.2f)
                    lineTo(9.0f, 13.7f)
                    lineTo(2.5f, 10.4f)
                    arcTo(1.0f, 1.0f, 0f, false, true, 2.6f, 8.6f)
                    lineTo(20.2f, 2.0f)
                    arcTo(1.0f, 1.0f, 0f, false, true, 21.4f, 2.6f)
                    close()
                }
            }.build()
            return _sendFilled!!
        }

    /** Solid share nodes for active Shared filter tab. */
    val ShareFilled: ImageVector
        get() {
            if (_shareFilled != null) return _shareFilled!!
            _shareFilled = ImageVector.Builder(
                name = "ShareFilled",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 2.2f,
                    strokeLineCap = StrokeCap.Round
                ) {
                    moveTo(8.5f, 13.5f); lineTo(15.5f, 17.5f)
                    moveTo(15.5f, 6.5f); lineTo(8.5f, 10.5f)
                }
                path(fill = SolidColor(Color.Black)) {
                    moveTo(18.0f, 2.0f); arcTo(3.2f, 3.2f, 0f, true, true, 18.0f, 8.4f); arcTo(3.2f, 3.2f, 0f, true, true, 18.0f, 2.0f); close()
                    moveTo(6.0f, 8.8f); arcTo(3.2f, 3.2f, 0f, true, true, 6.0f, 15.2f); arcTo(3.2f, 3.2f, 0f, true, true, 6.0f, 8.8f); close()
                    moveTo(18.0f, 15.6f); arcTo(3.2f, 3.2f, 0f, true, true, 18.0f, 22.0f); arcTo(3.2f, 3.2f, 0f, true, true, 18.0f, 15.6f); close()
                }
            }.build()
            return _shareFilled!!
        }

    /** Solid rounded 5-point star for active Favorite / Close Friends states. */
    val StarFilled: ImageVector
        get() {
            if (_starFilled != null) return _starFilled!!
            _starFilled = ImageVector.Builder(
                name = "StarFilled",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(12.0f, 2.3f)
                    lineTo(14.95f, 8.28f)
                    lineTo(21.55f, 9.24f)
                    lineTo(16.77f, 13.9f)
                    lineTo(17.9f, 20.47f)
                    lineTo(12.0f, 17.37f)
                    lineTo(6.1f, 20.47f)
                    lineTo(7.23f, 13.9f)
                    lineTo(2.45f, 9.24f)
                    lineTo(9.05f, 8.28f)
                    close()
                }
            }.build()
            return _starFilled!!
        }

    /** Solid heart with sculpted handshake cutout for active Remix states. */
    val HeartHandshakeFilled: ImageVector
        get() {
            if (_heartHandshakeFilled != null) return _heartHandshakeFilled!!
            _heartHandshakeFilled = ImageVector.Builder(
                name = "HeartHandshakeFilled",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f
            ).apply {
                path(
                    fill = SolidColor(Color.Black),
                    pathFillType = PathFillType.EvenOdd
                ) {
                    // Heart outer silhouette
                    moveTo(19.0f, 14.0f)
                    curveTo(20.49f, 12.54f, 22.0f, 10.79f, 22.0f, 8.5f)
                    arcTo(5.5f, 5.5f, 0f, false, false, 16.5f, 3.0f)
                    curveTo(14.74f, 3.0f, 13.5f, 3.5f, 12.0f, 5.0f)
                    curveTo(10.5f, 3.5f, 9.26f, 3.0f, 7.5f, 3.0f)
                    arcTo(5.5f, 5.5f, 0f, false, false, 2.0f, 8.5f)
                    curveTo(2.0f, 10.8f, 3.5f, 12.55f, 5.0f, 14.0f)
                    lineTo(12.0f, 21.0f)
                    close()

                    // Inner handshake ribbon cutout (single non-overlapping stroke-like cutout)
                    moveTo(12.0f, 5.2f)
                    lineTo(8.5f, 8.7f)
                    curveTo(7.7f, 9.5f, 7.7f, 10.8f, 8.5f, 11.6f)
                    curveTo(9.3f, 12.4f, 10.6f, 12.4f, 11.4f, 11.6f)
                    lineTo(13.8f, 9.4f)
                    curveTo(14.6f, 8.7f, 15.8f, 8.7f, 16.5f, 9.4f)
                    lineTo(19.3f, 12.0f)
                    lineTo(20.3f, 10.9f)
                    lineTo(17.5f, 8.3f)
                    curveTo(16.2f, 7.1f, 14.2f, 7.1f, 12.8f, 8.3f)
                    lineTo(10.4f, 10.5f)
                    curveTo(10.1f, 10.8f, 9.6f, 10.8f, 9.4f, 10.5f)
                    curveTo(9.1f, 10.2f, 9.1f, 9.8f, 9.4f, 9.5f)
                    lineTo(13.0f, 5.9f)
                    close()
                }
            }.build()
            return _heartHandshakeFilled!!
        }
}
