package com.chroma.studio.ui.components

import com.chroma.studio.data.CatalogMusicTrack
import com.chroma.studio.data.StoryTemplateRecord
import com.chroma.studio.model.DiscoverPost
import com.chroma.studio.model.UserProfile
import com.chroma.studio.model.VideoTemplateRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExploreDiscoverFeedSectionsTest {

    @Test
    fun splitSuggestedAccountsForSlots_keepsSmallListsInTopAndSplitsLargerLists() {
        val threeUsers = (1..3).map { UserProfile(uid = "u$it", username = "user$it") }
        val (topSmall, bottomSmall) = splitSuggestedAccountsForSlots(threeUsers)
        assertEquals(3, topSmall.size)
        assertTrue(bottomSmall.isEmpty())

        val sixUsers = (1..6).map { UserProfile(uid = "u$it", username = "user$it") }
        val (topLarge, bottomLarge) = splitSuggestedAccountsForSlots(sixUsers)
        assertEquals(listOf("u1", "u2", "u3"), topLarge.map { it.uid })
        assertEquals(listOf("u4", "u5", "u6"), bottomLarge.map { it.uid })
    }

    @Test
    fun formatters_renderCompactCountsDurationsAndRelativeTimes() {
        assertEquals("0", formatCompactMetric(-5))
        assertEquals("420", formatCompactMetric(420))
        assertEquals("1.2K", formatCompactMetric(1200))
        assertEquals("2K", formatCompactMetric(2000))
        assertEquals("2.5M", formatCompactMetric(2_500_000))

        assertEquals("0:05", formatDurationClock(5))
        assertEquals("1:15", formatDurationClock(75))

        val now = 1_700_000_000_000L
        assertEquals("Just now", formatRelativeTimeLabel(now - 30_000L, now))
        assertEquals("14m ago", formatRelativeTimeLabel(now - 14 * 60_000L, now))
        assertEquals("3h ago", formatRelativeTimeLabel(now - 3 * 3_600_000L, now))
        assertEquals("2d ago", formatRelativeTimeLabel(now - 2 * 86_400_000L, now))
        assertEquals("2w ago", formatRelativeTimeLabel(now - 14 * 86_400_000L, now))
    }

    @Test
    fun buildExploreDiscoverSections_populatesAllSevenRealFeedSectionsCorrectly() {
        val now = 1_700_000_000_000L
        val followedUid = "creator_followed"
        val otherUid = "creator_other"

        val flashPost = DiscoverPost(
            id = "p_flash",
            creatorId = otherUid,
            authorUsername = "flashmaster",
            title = "Neon Drift",
            postType = "video",
            videoUrl = "https://cdn.example.com/neon.mp4",
            thumbnailUrl = "https://cdn.example.com/neon.jpg",
            likesCount = 1200,
            musicDurationSec = 18,
            timestamp = now - 600_000L
        )
        val archivedFlash = DiscoverPost(
            id = "p_archived",
            creatorId = otherUid,
            postType = "video",
            videoUrl = "https://cdn.example.com/hidden.mp4",
            isArchived = true,
            timestamp = now - 100_000L
        )
        val followedPost = DiscoverPost(
            id = "p_fol",
            creatorId = followedUid,
            authorUsername = "ananya",
            authorAvatarUrl = "https://cdn.example.com/ananya.jpg",
            title = "Pastel Shader",
            postType = "image",
            imageUrl = "https://cdn.example.com/pastel.jpg",
            musicAudioUrl = "http://res.cloudinary.com/demo/video/upload/v1/same.mp3",
            musicTrackId = "track_1",
            timestamp = now - 7_200_000L
        )
        val extraAudioPost = DiscoverPost(
            id = "p_extra_audio",
            creatorId = otherUid,
            authorUsername = "beatmaker",
            title = "Ambient Pulse",
            postType = "work",
            imageUrl = "https://cdn.example.com/ambient.jpg",
            musicTrackId = "track_post_only",
            musicTitle = "Ambient Pulse Beat",
            musicArtist = "BeatMaker",
            musicAudioUrl = "http://res.cloudinary.com/demo/video/upload/v1/ambient.mp3",
            musicDurationSec = 22,
            timestamp = now - 120_000L
        )

        val catalogTracks = listOf(
            CatalogMusicTrack(
                id = "track_1",
                title = "Midnight Waves",
                artist = "Synth Lab",
                coverUrl = "https://cdn.example.com/wave.jpg",
                audioUrl = "http://res.cloudinary.com/demo/video/upload/v1/same.mp3",
                durationSec = 30,
                useCount = 3400
            )
        )

        val templates = listOf(
            VideoTemplateRecord(
                id = "tpl_1",
                title = "Velocity Beats",
                authorUsername = "kiran",
                slotCount = 4,
                totalDurationSec = 12f,
                useCount = 920
            ),
            VideoTemplateRecord(
                id = "tpl_2",
                title = "Solo Reveal",
                authorUsername = "meera",
                slotCount = 1,
                totalDurationSec = 6f,
                useCount = 1500
            ),
            VideoTemplateRecord(
                id = "builtin_velocity_beat_sync",
                title = "Placeholder Built-In",
                authorUsername = "oscellion",
                creatorId = "system_oscellion",
                isBuiltIn = true,
                slotCount = 3,
                totalDurationSec = 7f,
                useCount = 9999
            )
        )

        val accounts = (1..6).map { UserProfile(uid = "acc_$it", username = "creator$it") }

        val result = buildExploreDiscoverSections(
            allWorks = listOf(flashPost, archivedFlash, followedPost, extraAudioPost),
            trendingWorks = listOf(flashPost, archivedFlash),
            catalogTracks = catalogTracks,
            allTemplates = templates,
            visibleSuggestedAccounts = accounts,
            followingUserIds = setOf(followedUid),
            nowMs = now
        )

        assertEquals(listOf("flash_p_flash"), result.flashItems.map { it.id })
        assertEquals("0:18", result.flashItems.first().badge)
        assertEquals("1.2K", result.flashItems.first().meta)

        assertEquals(3, result.topSuggestedAccounts.size)
        assertEquals(3, result.bottomSuggestedAccounts.size)

        assertEquals(listOf("audio_track_1", "audio_track_post_only"), result.audioItems.map { it.id })
        assertTrue(result.audioItems.all { it.audioUrl?.startsWith("https://") == true })

        assertEquals(listOf("template_tpl_2", "template_tpl_1"), result.templateItems.map { it.id })
        assertEquals("1 Clip", result.templateItems[0].badge)
        assertEquals("4 Clips", result.templateItems[1].badge)

        assertEquals(listOf("follower_p_fol"), result.followerItems.map { it.id })
        assertEquals("2h ago", result.followerItems.first().meta)

        assertEquals(
            listOf("newest_p_extra_audio", "newest_p_flash", "newest_p_fol"),
            result.newestItems.map { it.id }
        )
        assertTrue(result.newestItems.all { it.badge == "NEW" })
    }

    @Test
    fun appleMusicShelfMapping_rotatesPalettesAndFormatsLiveMetadataCleanly() {
        assertEquals(11, AppleMusicCardPalettes.size)
        assertEquals("apple-red", paletteForAudioRailIndex(0).id)
        assertEquals("pacific-blue", paletteForAudioRailIndex(1).id)
        assertEquals("apple-red", paletteForAudioRailIndex(11).id)
        assertEquals("deep-forest-pine", paletteForAudioRailIndex(-1).id)

        val catalogTrack = CatalogMusicTrack(
            id = "t_1",
            title = "Dekhechi Rupsagore",
            artist = "Mahtim Shakib",
            audioUrl = "https://cdn.example.com/song.mp3",
            durationSec = 192,
            useCount = 100_000
        )
        val itemWithTrack = ExploreFeedCardItem(
            id = "audio_t_1",
            category = ExploreFeedCategory.AUDIO,
            title = catalogTrack.title,
            subtitle = catalogTrack.artist,
            meta = "${catalogTrack.artist} · 3:12",
            badge = "100K uses",
            actionLabel = "Use Audio",
            imageUrl = "",
            audioUrl = catalogTrack.audioUrl,
            gradientColors = emptyList(),
            musicTrack = catalogTrack
        )
        val resolved = resolveAppleMusicDisplayMeta(itemWithTrack)
        assertEquals("100K", resolved.usesCount)
        assertEquals("Mahtim Shakib", resolved.artist)
        assertEquals("3:12", resolved.duration)
    }

    @Test
    fun buildExploreDiscoverSections_blendsVideoAndStoryTemplatesByPopularityAndExcludesBuiltIns() {
        val videoTemplates = listOf(
            VideoTemplateRecord(id = "vt_1", title = "V1", authorUsername = "alex", useCount = 40),
            VideoTemplateRecord(id = "builtin_v", title = "BuiltIn", isBuiltIn = true, creatorId = "system_oscellion", useCount = 9999)
        )
        val storyTemplates = listOf(
            StoryTemplateRecord(id = "st_1", title = "Sunday Recap", authorUsername = "lina", useCount = 120),
            StoryTemplateRecord(id = "builtin_story_1", title = "BuiltInStory", isBuiltIn = true, creatorId = "system_oscellion", useCount = 5000)
        )

        val result = buildExploreDiscoverSections(
            allWorks = emptyList(),
            trendingWorks = emptyList(),
            catalogTracks = emptyList(),
            allTemplates = videoTemplates,
            visibleSuggestedAccounts = emptyList(),
            followingUserIds = emptySet(),
            allStoryTemplates = storyTemplates
        )

        assertEquals(listOf("story_template_st_1", "template_vt_1"), result.templateItems.map { it.id })
        assertEquals("Story", result.templateItems[0].badge)
        assertEquals("st_1", result.templateItems[0].storyTemplate?.id)
        assertEquals("vt_1", result.templateItems[1].template?.id)
    }
}
