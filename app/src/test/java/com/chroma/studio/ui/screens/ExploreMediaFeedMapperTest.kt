package com.chroma.studio.ui.screens

import com.chroma.studio.data.CatalogMusicTrack
import com.chroma.studio.model.CollabParticipant
import com.chroma.studio.model.DiscoverPost
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExploreMediaFeedMapperTest {

    @Test
    fun convertDiscoverPostToFlashVideo_preservesVideoMetadataMusicAndCollaborators() {
        val collab = CollabParticipant(uid = "c1", username = "collab1", displayName = "Collab One")
        val post = DiscoverPost(
            id = "flash_42",
            creatorId = "u_creator",
            authorUsername = "studio_lead",
            authorDisplayName = "Studio Lead",
            authorAvatarUrl = "https://cdn.example.com/a.jpg",
            authorVerified = true,
            authorVerifiedTone = "gold",
            title = "Midnight Waves",
            description = "Shot at dusk",
            videoUrl = "https://cdn.example.com/video.mp4",
            thumbnailUrl = "https://cdn.example.com/thumb.jpg",
            postType = "video",
            tags = listOf("flash", "sunset"),
            collaborators = listOf(collab),
            collaboratorIds = listOf("c1"),
            likesCount = 128,
            commentsCount = 14,
            shareCount = 9,
            saveCount = 22,
            remixedFromPostId = "orig_9",
            remixedFromAuthorUsername = "orig_user",
            musicTrackId = "trk_1",
            musicTitle = "Drift",
            musicArtist = "Oscellion",
            musicAudioUrl = "https://cdn.example.com/drift.mp3",
            musicStartSec = 5,
            musicDurationSec = 18
        )

        val converted = convertDiscoverPostToFlashVideo(post)

        assertEquals("flash_42", converted.id)
        assertEquals("u_creator", converted.creatorId)
        assertEquals("https://cdn.example.com/video.mp4", converted.videoUrl)
        assertEquals("https://cdn.example.com/thumb.jpg", converted.thumbnailUrl)
        assertEquals("Midnight Waves\nShot at dusk", converted.caption)
        assertEquals(listOf("flash", "sunset"), converted.hashtags)
        assertEquals(14, converted.commentCount)
        assertEquals(128, converted.likesCount)
        assertEquals("gold", converted.authorVerifiedTone)
        assertEquals("trk_1", converted.musicTrackId)
        assertEquals(18, converted.musicDurationSec)
        assertEquals("orig_9", converted.remixedFromPostId)
        assertEquals(listOf("c1"), converted.collaboratorIds)
    }

    @Test
    fun convertDiscoverPostToFlashVideo_handlesPhotoPostWithBlankVideoUrl() {
        val post = DiscoverPost(
            id = "photo_7",
            creatorId = "u_photo",
            authorUsername = "photographer",
            title = "Skyline Study",
            description = "Skyline Study",
            imageUrl = "https://cdn.example.com/photo.jpg",
            postType = "image",
            videoUrl = null
        )

        val converted = convertDiscoverPostToFlashVideo(post)

        assertEquals("", converted.videoUrl)
        assertEquals("https://cdn.example.com/photo.jpg", converted.thumbnailUrl)
        assertEquals("Skyline Study", converted.caption)
    }

    @Test
    fun resolveAudioOriginInfo_selectsEarliestOriginalPostAndCreatorAttribution() {
        val track = CatalogMusicTrack(
            id = "post_audio_p1",
            title = "Original audio · maya",
            artist = "Maya Lin",
            audioUrl = "https://cdn.example.com/orig.mp3",
            durationSec = 20
        )
        val newerCopy = DiscoverPost(
            id = "p2",
            creatorId = "u_remix",
            authorUsername = "remixer",
            authorDisplayName = "Remixer",
            title = "Remixed clip",
            timestamp = 2_000_000L,
            musicTrackId = "post_audio_p1",
            musicAudioUrl = "https://cdn.example.com/orig.mp3"
        )
        val earliestOriginal = DiscoverPost(
            id = "p1",
            creatorId = "u_maya",
            authorUsername = "maya_lin",
            authorDisplayName = "Maya Lin",
            authorAvatarUrl = "https://cdn.example.com/maya.jpg",
            authorVerified = true,
            authorVerifiedTone = "emerald",
            title = "First Sunset Guitar",
            timestamp = 1_000_000L,
            musicTrackId = "post_audio_p1",
            musicAudioUrl = "https://cdn.example.com/orig.mp3"
        )

        val origin = resolveAudioOriginInfo(
            track = track,
            fallbackPost = newerCopy,
            allWorks = listOf(newerCopy, earliestOriginal)
        )

        assertTrue(origin.isOriginalAudio)
        assertNotNull(origin.firstOriginalPost)
        assertEquals("p1", origin.firstOriginalPost?.id)
        assertEquals("u_maya", origin.creatorId)
        assertEquals("Maya Lin", origin.creatorName)
        assertEquals("maya_lin", origin.creatorHandle)
        assertEquals("emerald", origin.creatorVerifiedTone)
        assertTrue(origin.creatorVerified)
    }

    @Test
    fun resolveAudioOriginInfo_identifiesCatalogAudioNonOriginalWhenDistinctArtist() {
        val catalogTrack = CatalogMusicTrack(
            id = "cat_99",
            title = "Solaris Beat",
            artist = "Neon Lab",
            audioUrl = "https://cdn.example.com/solaris.mp3",
            durationSec = 30
        )
        val postUsingTrack = DiscoverPost(
            id = "p_user",
            creatorId = "u_fan",
            authorUsername = "fan_creator",
            authorDisplayName = "Fan Creator",
            timestamp = 5_000_000L,
            musicTrackId = "cat_99",
            musicAudioUrl = "https://cdn.example.com/solaris.mp3"
        )

        val origin = resolveAudioOriginInfo(
            track = catalogTrack,
            fallbackPost = null,
            allWorks = listOf(postUsingTrack)
        )

        assertFalse(origin.isOriginalAudio)
        assertEquals("p_user", origin.firstOriginalPost?.id)
        assertEquals("Fan Creator", origin.creatorName)
    }
}
