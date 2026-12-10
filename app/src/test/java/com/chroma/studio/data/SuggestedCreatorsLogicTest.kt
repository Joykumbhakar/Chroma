package com.chroma.studio.data

import com.chroma.studio.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Test

class SuggestedCreatorsLogicTest {

    @Test
    fun rank_excludesViewerTargetFollowedBlockedAndDismissed() {
        val candidates = listOf(
            UserProfile(uid = "viewer", username = "me", followersCount = 500),
            UserProfile(uid = "target", username = "private_user", followersCount = 461),
            UserProfile(uid = "followed", username = "friend", followersCount = 200),
            UserProfile(uid = "blocked", username = "blocked_u", followersCount = 300),
            UserProfile(uid = "dismissed", username = "dismissed_u", followersCount = 350),
            UserProfile(uid = "u1", username = "prof_one", followersCount = 120),
            UserProfile(uid = "u1", username = "prof_one_dup", followersCount = 120),
            UserProfile(uid = "u2", username = "taniya", verified = true, followersCount = 80)
        )

        val ranked = ProfileSuggestedCreatorsRanker.rank(
            candidates = candidates,
            viewerUid = "viewer",
            targetProfileUid = "target",
            followingIds = setOf("followed"),
            blockedIds = setOf("blocked"),
            dismissedIds = setOf("dismissed")
        )

        assertEquals(listOf("u2", "u1"), ranked.map { it.uid })
    }

    @Test
    fun rank_prioritizesMutualFollowersBeforeGeneralSuggestions() {
        val mutual = UserProfile(uid = "m1", username = "mutual_creator", followersCount = 40)
        val popular = UserProfile(uid = "c1", username = "popular", verified = true, followersCount = 9000)

        val ranked = ProfileSuggestedCreatorsRanker.rank(
            candidates = listOf(popular, mutual),
            mutualFollowers = listOf(mutual),
            viewerUid = "viewer",
            targetProfileUid = "target"
        )

        assertEquals(listOf("m1", "c1"), ranked.map { it.uid })
    }
}
