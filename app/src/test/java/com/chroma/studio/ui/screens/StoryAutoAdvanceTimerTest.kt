package com.chroma.studio.ui.screens

import com.chroma.studio.model.Story
import com.chroma.studio.model.UserProfile
import com.chroma.studio.model.UserStoryGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryAutoAdvanceTimerTest {

    @Test
    fun `short photo or text stories use 5s base duration`() {
        assertEquals(
            StoryAutoAdvanceDefaults.MIN_DURATION_MS,
            computeStoryAutoAdvanceDurationMs(hasVisualMedia = true, textContent = "")
        )
        assertEquals(
            StoryAutoAdvanceDefaults.MIN_DURATION_MS,
            computeStoryAutoAdvanceDurationMs(hasVisualMedia = false, textContent = "Quick morning update")
        )
    }

    @Test
    fun `long text stories extend reading duration and clamp at max`() {
        val mediumText = List(20) { "word" }.joinToString(" ")
        val mediumDuration = computeStoryAutoAdvanceDurationMs(
            hasVisualMedia = false,
            textContent = mediumText
        )
        // 5000 + (20 - 8) * 220 = 7640ms
        assertEquals(7640L, mediumDuration)

        val veryLongText = List(100) { "word" }.joinToString(" ")
        val cappedDuration = computeStoryAutoAdvanceDurationMs(
            hasVisualMedia = false,
            textContent = veryLongText
        )
        assertEquals(StoryAutoAdvanceDefaults.MAX_DURATION_MS, cappedDuration)
    }

    @Test
    fun `interactive widgets grant bonus viewing time`() {
        val formatJson = """{"widgets":[{"type":"poll","question":"Coffee or Tea?"}]}"""
        assertTrue(hasInteractiveStoryWidgets(formatJson))
        assertFalse(hasInteractiveStoryWidgets("""{"font":"serif"}"""))

        val withPoll = computeStoryAutoAdvanceDurationMs(
            hasVisualMedia = true,
            textContent = "",
            hasInteractiveWidgets = true
        )
        assertEquals(7000L, withPoll)
    }

    @Test
    fun `advanceStoryProgress preserves progress across pause and resume`() {
        val duration = 5000L
        val afterFirstBurst = advanceStoryProgress(0f, deltaMs = 2000L, totalDurationMs = duration)
        assertEquals(0.4f, afterFirstBurst, 0.0001f)

        // Simulated pause (0ms delta) leaves progress intact
        val whilePaused = advanceStoryProgress(afterFirstBurst, deltaMs = 0L, totalDurationMs = duration)
        assertEquals(0.4f, whilePaused, 0.0001f)

        // Resuming advances smoothly to completion
        val afterResume = advanceStoryProgress(whilePaused, deltaMs = 3000L, totalDurationMs = duration)
        assertEquals(1.0f, afterResume, 0.0001f)
        assertTrue(isStoryProgressComplete(afterResume))
    }

    @Test
    fun `computeRemainingStoryDurationMs scales accurately without resetting`() {
        assertEquals(5000, computeRemainingStoryDurationMs(0f, 5000L))
        assertEquals(2500, computeRemainingStoryDurationMs(0.5f, 5000L))
        assertEquals(0, computeRemainingStoryDurationMs(1.0f, 5000L))
        assertEquals(0, computeRemainingStoryDurationMs(0.9995f, 5000L))
    }

    @Test
    fun `findStartingStoryPageIndex skips already seen slides for friend stories`() {
        val g0 = UserStoryGroup(
            userId = "friend_a",
            userProfile = UserProfile(uid = "friend_a", displayName = "Alice"),
            stories = listOf(
                Story(id = "a1", userId = "friend_a", viewedBy = listOf("me_uid")),
                Story(id = "a2", userId = "friend_a", viewedBy = emptyList())
            )
        )
        val g1 = UserStoryGroup(
            userId = "friend_b",
            userProfile = UserProfile(uid = "friend_b", displayName = "Bob"),
            stories = listOf(
                Story(id = "b1", userId = "friend_b", viewedBy = emptyList()),
                Story(id = "b2", userId = "friend_b", viewedBy = emptyList())
            )
        )
        val flat = listOf(
            FlatStoryItem(g0, g0.stories[0], groupIndex = 0, indexInGroup = 0, totalInGroup = 2),
            FlatStoryItem(g0, g0.stories[1], groupIndex = 0, indexInGroup = 1, totalInGroup = 2),
            FlatStoryItem(g1, g1.stories[0], groupIndex = 1, indexInGroup = 0, totalInGroup = 2),
            FlatStoryItem(g1, g1.stories[1], groupIndex = 1, indexInGroup = 1, totalInGroup = 2)
        )

        assertEquals(
            1,
            findStartingStoryPageIndex(flat, targetGroupIndex = 0, initialStoryId = null, currentUserId = "me_uid", isHighlightViewer = false)
        )
        assertEquals(
            0,
            findStartingStoryPageIndex(flat, targetGroupIndex = 0, initialStoryId = null, currentUserId = "me_uid", isHighlightViewer = true)
        )
        assertEquals(
            3,
            findStartingStoryPageIndex(flat, targetGroupIndex = 0, initialStoryId = "b2", currentUserId = "me_uid", isHighlightViewer = false)
        )
        assertEquals(2, findNextStoryGroupStartPage(flat, currentGroupIndex = 0))
        assertNull(findNextStoryGroupStartPage(flat, currentGroupIndex = 1))
        assertEquals(0, findPreviousStoryGroupStartPage(flat, currentGroupIndex = 1))
        assertNull(findPreviousStoryGroupStartPage(flat, currentGroupIndex = 0))
    }

    @Test
    fun `shouldPauseStoryAutoAdvance respects auto skip toggle and loading`() {
        assertFalse(
            shouldPauseStoryAutoAdvance(
                isAutoSkipEnabled = true,
                isManualPaused = false,
                isMediaLoading = false,
                isScrollInProgress = false,
                hasBlockingOverlay = false,
                isReplying = false,
                isUploadingOrFailed = false,
                isLifecycleResumed = true
            )
        )
        assertTrue(
            shouldPauseStoryAutoAdvance(
                isAutoSkipEnabled = false,
                isManualPaused = false,
                isMediaLoading = false,
                isScrollInProgress = false,
                hasBlockingOverlay = false,
                isReplying = false,
                isUploadingOrFailed = false,
                isLifecycleResumed = true
            )
        )
        assertTrue(
            shouldPauseStoryAutoAdvance(
                isAutoSkipEnabled = true,
                isManualPaused = false,
                isMediaLoading = true,
                isScrollInProgress = false,
                hasBlockingOverlay = false,
                isReplying = false,
                isUploadingOrFailed = false,
                isLifecycleResumed = true
            )
        )
    }

    @Test
    fun `computeStoryMorphFrame interpolates cleanly from origin avatar circle to fullscreen`() {
        val origin = androidx.compose.ui.geometry.Rect(
            left = 40f,
            top = 300f,
            right = 240f,
            bottom = 500f
        ) // 200x200 at center (140, 400)
        val containerW = 1000f
        val containerH = 2000f

        val start = computeStoryMorphFrame(
            morphFraction = 0f,
            containerWidth = containerW,
            containerHeight = containerH,
            originBounds = origin
        )
        assertEquals(0.2f, start.scale, 0.0001f)
        assertEquals(140f - 500f, start.translationX, 0.01f)
        assertEquals(400f - 1000f, start.translationY, 0.01f)
        assertEquals(containerW, start.clipHeightPx, 0.01f)
        assertEquals(containerW / 2f, start.cornerRadiusPx, 0.01f)
        assertEquals(0f, start.backdropAlpha, 0.001f)
        assertEquals(1f, start.avatarOverlayAlpha, 0.001f)

        val mid = computeStoryMorphFrame(
            morphFraction = 0.5f,
            containerWidth = containerW,
            containerHeight = containerH,
            originBounds = origin
        )
        assertTrue(mid.scale in 0.21f..0.99f)
        assertEquals(1500f, mid.clipHeightPx, 0.01f)
        assertEquals(250f, mid.cornerRadiusPx, 0.01f)
        assertEquals(1f, mid.contentAlpha, 0.001f)
        assertEquals(0f, mid.avatarOverlayAlpha, 0.001f)

        val end = computeStoryMorphFrame(
            morphFraction = 1f,
            containerWidth = containerW,
            containerHeight = containerH,
            originBounds = origin
        )
        assertEquals(1f, end.scale, 0.0001f)
        assertEquals(0f, end.translationX, 0.001f)
        assertEquals(0f, end.translationY, 0.001f)
        assertEquals(containerH, end.clipHeightPx, 0.01f)
        assertEquals(0f, end.cornerRadiusPx, 0.001f)
        assertEquals(1f, end.backdropAlpha, 0.001f)
    }
}
