package com.chroma.studio.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class MainNavFilledIconsTest {

    @Test
    fun allFiveMainNavFilledIconsBuildCleanly() {
        val vectors = listOf(
            MainNavFilledIcons.Home,
            MainNavFilledIcons.Search,
            MainNavFilledIcons.Globe,
            MainNavFilledIcons.MessageCircle,
            MainNavFilledIcons.User,
            ProCrownIcons.ClassicCrown
        )
        vectors.forEach { vector ->
            assertNotNull(vector)
            assertEquals(24f, vector.viewportWidth)
            assertEquals(24f, vector.viewportHeight)
        }
    }
}
