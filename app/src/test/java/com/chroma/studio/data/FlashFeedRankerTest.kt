package com.chroma.studio.data

import com.chroma.studio.model.FlashVideo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FlashFeedRankerTest {

    private val now = 1_796_600_000_000L

    private fun sampleVideo(
        id: String,
        creatorId: String = "creator_$id",
        timestamp: Long = now - 3_600_000L,
        likesCount: Int = 10,
        likedBy: List<String> = emptyList(),
        hashtags: List<String> = emptyList(),
        templateId: String? = null
    ) = FlashVideo(
        id = id,
        creatorId = creatorId,
        timestamp = timestamp,
        likesCount = likesCount,
        likedBy = likedBy,
        hashtags = hashtags,
        templateId = templateId
    )

    @Test
    fun unseenVideos_alwaysRankAboveSeenVideos() {
        val seenVideo = sampleVideo(id = "seen_hot", timestamp = now - 60_000L, likesCount = 500)
        val unseenVideo = sampleVideo(id = "unseen_new", timestamp = now - 86_400_000L, likesCount = 2)

        val ranked = FlashFeedRanker.rank(
            candidates = listOf(seenVideo, unseenVideo),
            signals = FlashFeedRankingSignals(
                seenFlashIds = setOf("seen_hot"),
                nowMs = now,
                refreshSeed = 42L
            )
        )

        assertEquals(listOf("unseen_new", "seen_hot"), ranked.map { it.id })
    }

    @Test
    fun refreshWithPreviousFirstId_guaranteesDifferentOpenerWhenEligible() {
        val pool = (1..8).map { i ->
            sampleVideo(
                id = "v_$i",
                creatorId = "c_$i",
                timestamp = now - i * 3_600_000L,
                likesCount = 20 - i
            )
        }

        val initial = FlashFeedRanker.rank(
            candidates = pool,
            signals = FlashFeedRankingSignals(nowMs = now, refreshSeed = 101L)
        )
        val refreshed = FlashFeedRanker.rank(
            candidates = pool,
            signals = FlashFeedRankingSignals(
                nowMs = now,
                refreshSeed = 202L,
                previousFirstId = initial.first().id
            )
        )

        assertNotEquals(
            "Expected pull-to-refresh to surface a different opener than ${initial.first().id}",
            initial.first().id,
            refreshed.first().id
        )
    }

    @Test
    fun ownFreshUpload_staysPinnedAtFirstPositionEvenOnRefresh() {
        val myFresh = sampleVideo(id = "my_fresh", creatorId = "me", timestamp = now - 30_000L, likesCount = 0)
        val viral = sampleVideo(id = "viral", creatorId = "other", timestamp = now - 3_600_000L, likesCount = 999)

        val ranked = FlashFeedRanker.rank(
            candidates = listOf(viral, myFresh),
            signals = FlashFeedRankingSignals(
                currentUserId = "me",
                nowMs = now,
                refreshSeed = 999L,
                previousFirstId = "my_fresh"
            )
        )

        assertEquals("my_fresh", ranked.first().id)
    }

    @Test
    fun creatorDiversity_preventsAdjacentDuplicatesFromSameCreator() {
        val c1a = sampleVideo(id = "c1a", creatorId = "creator_1", likesCount = 100)
        val c1b = sampleVideo(id = "c1b", creatorId = "creator_1", likesCount = 98)
        val c2 = sampleVideo(id = "c2", creatorId = "creator_2", likesCount = 40)
        val c3 = sampleVideo(id = "c3", creatorId = "creator_3", likesCount = 35)

        val ranked = FlashFeedRanker.rank(
            candidates = listOf(c1a, c1b, c2, c3),
            signals = FlashFeedRankingSignals(nowMs = now, refreshSeed = 7L)
        )

        val creators = ranked.map { it.creatorId }
        for (i in 0 until creators.lastIndex) {
            assertNotEquals(
                "Found adjacent clips from ${creators[i]} in $creators",
                creators[i],
                creators[i + 1]
            )
        }
    }

    @Test
    fun likedHashtagsAndTemplates_boostMatchingUnseenCandidates() {
        val likedPrev = sampleVideo(
            id = "liked_prev",
            hashtags = listOf("#cinematic", "neon"),
            templateId = "tpl_cyber",
            timestamp = now - 72_000_000L
        )
        val matchingNew = sampleVideo(
            id = "matching_new",
            creatorId = "c_match",
            hashtags = listOf("Cinematic", "Neon"),
            templateId = "tpl_cyber",
            timestamp = now - 7_200_000L,
            likesCount = 5
        )
        val unrelatedNew = sampleVideo(
            id = "unrelated_new",
            creatorId = "c_other",
            hashtags = listOf("cooking"),
            timestamp = now - 7_200_000L,
            likesCount = 5
        )

        val tags = FlashFeedRanker.extractPreferredHashtags(
            videos = listOf(likedPrev),
            likedIds = setOf("liked_prev"),
            currentUserId = "u1"
        )
        val tpls = FlashFeedRanker.extractPreferredTemplateIds(
            videos = listOf(likedPrev),
            likedIds = setOf("liked_prev"),
            currentUserId = "u1"
        )

        val ranked = FlashFeedRanker.rank(
            candidates = listOf(unrelatedNew, matchingNew),
            signals = FlashFeedRankingSignals(
                preferredHashtags = tags,
                preferredTemplateIds = tpls,
                seenFlashIds = setOf("liked_prev"),
                nowMs = now,
                refreshSeed = 11L
            )
        )

        assertTrue(tags.contains("cinematic"))
        assertTrue(tpls.contains("tpl_cyber"))
        assertEquals("matching_new", ranked.first().id)
    }

    @Test
    fun recentOpenerIds_preventsPingPongAcrossRepeatedRefreshes() {
        val pool = (1..5).map { i ->
            sampleVideo(id = "v_$i", creatorId = "c_$i", likesCount = 50 - i * 3)
        }

        val seenOpeners = mutableListOf<String>()
        repeat(4) { step ->
            val ranked = FlashFeedRanker.rank(
                candidates = pool,
                signals = FlashFeedRankingSignals(
                    seenFlashIds = setOf("v_1", "v_2", "v_3", "v_4", "v_5"),
                    nowMs = now,
                    refreshSeed = 1000L + step * 7919L,
                    recentOpenerIds = seenOpeners.toList()
                )
            )
            val opener = ranked.first().id
            assertTrue(
                "Opener $opener repeated earlier openers $seenOpeners at step $step",
                opener !in seenOpeners
            )
            seenOpeners.add(opener)
        }
    }
}
