package com.chroma.studio.ui.components

import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.TransformOrigin
import org.junit.Assert.assertEquals
import org.junit.Test

class IosDropdownMenuTest {

    @Test
    fun topEndAlignmentProducesTopRightTransformOrigin() {
        val origin = IosMenuPlacementHelpers.resolveTransformOrigin(Alignment.TopEnd)
        assertEquals(TransformOrigin(0.92f, 0f), origin)
    }

    @Test
    fun topStartAlignmentProducesTopLeftTransformOrigin() {
        val origin = IosMenuPlacementHelpers.resolveTransformOrigin(Alignment.TopStart)
        assertEquals(TransformOrigin(0.08f, 0f), origin)
    }

    @Test
    fun bottomStartAndBottomEndAlignmentsAnchorAtBottomCorners() {
        assertEquals(
            TransformOrigin(0.08f, 1f),
            IosMenuPlacementHelpers.resolveTransformOrigin(Alignment.BottomStart)
        )
        assertEquals(
            TransformOrigin(0.92f, 1f),
            IosMenuPlacementHelpers.resolveTransformOrigin(Alignment.BottomEnd)
        )
    }
}
