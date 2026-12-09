package com.chroma.studio.data

import com.chroma.studio.model.ChatMessage
import com.chroma.studio.model.ChatRoom
import com.chroma.studio.model.CreatorPostDraft
import com.chroma.studio.model.DiscoverPost
import com.chroma.studio.model.GradientLayer
import com.chroma.studio.model.UserProfile
import com.chroma.studio.model.UserStoryGroup
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.junit.Assert.assertEquals
import org.junit.Test

class GsonTypeTokenSafetyTest {

    private val gson = Gson()

    @Test
    fun getParameterizedTypeTokensDeserializeSafelyWithoutSubclassSignatureReflection() {
        val postListType = TypeToken.getParameterized(List::class.java, DiscoverPost::class.java).type
        val postsJson = gson.toJson(listOf(DiscoverPost(id = "p1", title = "Post 1")))
        val decodedPosts: List<DiscoverPost> = gson.fromJson(postsJson, postListType)
        assertEquals(1, decodedPosts.size)
        assertEquals("p1", decodedPosts.first().id)

        val profileListType = TypeToken.getParameterized(List::class.java, UserProfile::class.java).type
        val profilesJson = gson.toJson(listOf(UserProfile(uid = "u1", username = "creator")))
        val decodedProfiles: List<UserProfile> = gson.fromJson(profilesJson, profileListType)
        assertEquals("u1", decodedProfiles.first().uid)

        val storyListType = TypeToken.getParameterized(List::class.java, UserStoryGroup::class.java).type
        val storiesJson = gson.toJson(listOf(UserStoryGroup(userId = "u1")))
        val decodedStories: List<UserStoryGroup> = gson.fromJson(storiesJson, storyListType)
        assertEquals("u1", decodedStories.first().userId)

        val msgListType = TypeToken.getParameterized(List::class.java, ChatMessage::class.java).type
        val msgsJson = gson.toJson(listOf(ChatMessage(id = "m1", text = "hi")))
        val decodedMsgs: List<ChatMessage> = gson.fromJson(msgsJson, msgListType)
        assertEquals("m1", decodedMsgs.first().id)

        val roomListType = TypeToken.getParameterized(List::class.java, ChatRoom::class.java).type
        val roomsJson = gson.toJson(listOf(ChatRoom(id = "r1", participants = listOf("u1"))))
        val decodedRooms: List<ChatRoom> = gson.fromJson(roomsJson, roomListType)
        assertEquals("r1", decodedRooms.first().id)

        val mapType = TypeToken.getParameterized(Map::class.java, String::class.java, String::class.java).type
        val mapJson = gson.toJson(mapOf("k1" to "v1"))
        val decodedMap: Map<String, String> = gson.fromJson(mapJson, mapType)
        assertEquals("v1", decodedMap["k1"])

        val draftListType = TypeToken.getParameterized(List::class.java, CreatorPostDraft::class.java).type
        val savedListType = TypeToken.getParameterized(List::class.java, SavedAccount::class.java).type
        val pendingLikesType = TypeToken.getParameterized(List::class.java, PendingStoryLikeAction::class.java).type
        val layersType = TypeToken.getParameterized(List::class.java, GradientLayer::class.java).type
        assertEquals("java.util.List<com.chroma.studio.model.CreatorPostDraft>", draftListType.typeName)
        assertEquals("java.util.List<com.chroma.studio.data.SavedAccount>", savedListType.typeName)
        assertEquals("java.util.List<com.chroma.studio.data.PendingStoryLikeAction>", pendingLikesType.typeName)
        assertEquals("java.util.List<com.chroma.studio.model.GradientLayer>", layersType.typeName)
    }
}
