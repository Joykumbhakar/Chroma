package com.chroma.studio.data

import com.chroma.studio.ui.components.computeThoughtBubbleOffsetPx
import com.chroma.studio.ui.components.parseProfileThoughtNoteContent
import com.chroma.studio.ui.components.toggleProfileNoteLikeList
import com.chroma.studio.ui.screens.ProfileAvatarRingTier
import com.chroma.studio.ui.screens.resolveProfileAvatarRingTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileIdentityHelpersTest {

    @Test
    fun `isPrivilegedAccountRole identifies Admin Moderator and SuperAdmin`() {
        assertTrue(isPrivilegedAccountRole("Admin"))
        assertTrue(isPrivilegedAccountRole("Moderator"))
        assertTrue(isPrivilegedAccountRole("SuperAdmin"))
        assertFalse(isPrivilegedAccountRole("Creator"))
        assertFalse(isPrivilegedAccountRole("Developer"))
        assertFalse(isPrivilegedAccountRole(null))
    }

    @Test
    fun `resolveSafeProfileRole permits creator professions and preserves staff roles`() {
        assertEquals("Developer", resolveSafeProfileRole("Creator", "Developer"))
        assertEquals("Content Creator", resolveSafeProfileRole("Creator", "Content Creator"))
        assertEquals("Android Developer", resolveSafeProfileRole("Content Creator", "Android Developer"))
        assertEquals("Designer", resolveSafeProfileRole("", "Designer"))
        assertEquals("Admin", resolveSafeProfileRole("Admin", "Developer"))
        assertEquals("Moderator", resolveSafeProfileRole("Moderator", "Creator"))
        assertEquals("VIP", resolveSafeProfileRole("VIP", "Creator"))
        assertEquals("Creator", resolveSafeProfileRole("Creator", "Admin"))
        assertEquals("Creator", resolveSafeProfileRole("", "SuperAdmin"))
    }

    @Test
    fun `validateProfileHandleUpdate validates display name and handle format`() {
        assertNull(validateProfileHandleUpdate("Joy Kumbhakar", "joy.studio_1"))
        assertEquals("Display name cannot be empty", validateProfileHandleUpdate("   ", "joy"))
        assertEquals("Username must be between 3 and 30 characters", validateProfileHandleUpdate("Joy", "ab"))
        assertEquals(
            "Username can only contain lowercase letters, numbers, periods, and underscores",
            validateProfileHandleUpdate("Joy", "joy@invalid!")
        )
    }

    @Test
    fun `resolveProfileAvatarRingTier prioritizes Golden ring for Pro and Verified users`() {
        assertEquals(
            ProfileAvatarRingTier.GOLD_ACTIVE,
            resolveProfileAvatarRingTier(
                isUploadFailed = false,
                isUploading = false,
                isVerified = true,
                isPro = false,
                hasActiveStories = true,
                isStorySeen = false,
                isOnlyFriendStory = true
            )
        )
        assertEquals(
            ProfileAvatarRingTier.INACTIVE_GRAY,
            resolveProfileAvatarRingTier(
                isUploadFailed = false,
                isUploading = false,
                isVerified = false,
                isPro = true,
                hasActiveStories = false,
                isStorySeen = false,
                isOnlyFriendStory = false
            )
        )
        assertEquals(
            ProfileAvatarRingTier.INACTIVE_GRAY,
            resolveProfileAvatarRingTier(
                isUploadFailed = false,
                isUploading = false,
                isVerified = true,
                isPro = true,
                hasActiveStories = true,
                isStorySeen = true,
                isOnlyFriendStory = false
            )
        )
        assertEquals(
            ProfileAvatarRingTier.ONLY_FRIEND_GREEN,
            resolveProfileAvatarRingTier(
                isUploadFailed = false,
                isUploading = false,
                isVerified = false,
                isPro = false,
                hasActiveStories = true,
                isStorySeen = false,
                isOnlyFriendStory = true
            )
        )
    }

    @Test
    fun `parseProfileThoughtNoteContent detects music notes and emoji-only statuses`() {
        val emptyNote = parseProfileThoughtNoteContent("", "   ")
        assertTrue(emptyNote.isEmpty)
        assertFalse(emptyNote.isMusic)

        val emojiOnly = parseProfileThoughtNoteContent("✨", "")
        assertFalse(emojiOnly.isEmpty)
        assertTrue(emojiOnly.isEmojiOnly)
        assertEquals("✨", emojiOnly.emoji)

        val textNote = parseProfileThoughtNoteContent("🌿", "Building Oscellion")
        assertFalse(textNote.isEmpty)
        assertFalse(textNote.isMusic)
        assertEquals("🌿", textNote.emoji)
        assertEquals("Building Oscellion", textNote.primaryText)

        val songArtistNote = parseProfileThoughtNoteContent("🎧", "Ik Mulaqaat - Meet Bros")
        assertTrue(songArtistNote.isMusic)
        assertEquals("Ik Mulaqaat", songArtistNote.primaryText)
        assertEquals("Meet Bros", songArtistNote.subtitleText)
        assertEquals("🎧", songArtistNote.emoji)

        val listeningNote = parseProfileThoughtNoteContent("🌿", "Listening Music")
        assertTrue(listeningNote.isMusic)
        assertEquals("Listening Music", listeningNote.primaryText)
    }

    @Test
    fun `toggleProfileNoteLikeList adds uniquely and removes cleanly`() {
        val added = toggleProfileNoteLikeList(listOf("u1"), "u2", shouldLike = true)
        assertEquals(listOf("u1", "u2"), added)

        val idempotent = toggleProfileNoteLikeList(added, "u2", shouldLike = true)
        assertEquals(listOf("u1", "u2"), idempotent)

        val removed = toggleProfileNoteLikeList(idempotent, "u1", shouldLike = false)
        assertEquals(listOf("u2"), removed)
    }

    @Test
    fun `computeThoughtBubbleOffsetPx horizontally centers bubble above expanded avatar`() {
        val (expandedX, expandedY) = computeThoughtBubbleOffsetPx(
            innerWidthPx = 350f,
            avatarDxPx = (350f - 96f) / 2f,
            avatarSizePx = 96f,
            avatarYOffsetPx = -42f,
            avatarZoom = 1.09f,
            bubbleWidthPx = 156,
            bubbleHeightPx = 64,
            showBackButton = false,
            bannerEase = 1f,
            overlapIntoAvatarPx = 2,
            minCollapsedWithBackPx = 34,
            minScreenEdgeOverflowPx = 10
        )
        assertEquals(97, expandedX)
        assertEquals(-108, expandedY)

        val (collapsedX, _) = computeThoughtBubbleOffsetPx(
            innerWidthPx = 350f,
            avatarDxPx = 0f,
            avatarSizePx = 96f,
            avatarYOffsetPx = -46f,
            avatarZoom = 1f,
            bubbleWidthPx = 156,
            bubbleHeightPx = 64,
            showBackButton = false,
            bannerEase = 0f,
            overlapIntoAvatarPx = 2,
            minCollapsedWithBackPx = 34,
            minScreenEdgeOverflowPx = 10
        )
        assertEquals(-10, collapsedX)
    }
}
