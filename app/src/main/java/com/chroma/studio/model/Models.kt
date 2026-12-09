package com.chroma.studio.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import java.util.UUID

// ──────────────────────────────────────────────────────
// Social Features / Firestore Models
// ──────────────────────────────────────────────────────
@com.google.firebase.firestore.IgnoreExtraProperties
@Immutable
data class UserProfile(
    val uid: String = "",
    val username: String = "",
    val displayName: String = "",
    val bio: String = "",
    val avatarUrl: String = "",
    val publicKey: String = "",
    val webPublicKey: String = "",
    val socialLinks: Map<String, String> = emptyMap(),
    val dob: Long? = null,
    val followersCount: Int = 0,
    val followingCount: Int = 0,
    val role: String = "",
    val location: String = "",
    val officeLocation: String = "",
    val homeLocation: String = "",
    val countryLocation: String = "",
    val verified: Boolean = false,
    val verifiedTone: String? = null,
    val isPro: Boolean = false,
    val online: Boolean = false,
    val showLocation: Boolean = false,
    val lastSeen: Long? = null,
    val bannerUrl: String = "",
    val bannerWorkId: String? = null,
    val createdAt: Any? = null,
    val dateOfBirth: Any? = null,
    val interests: List<String> = emptyList(),
    val gender: String = "",
    val statusEmoji: String? = null,
    val statusText: String? = null,
    val statusLikedBy: List<String> = emptyList(),
    val statusUpdatedAt: Long? = null,
    val agreedToTermsAt: Long? = null,
    val email: String = "",
    val customEmail: String = "",
    val googleId: String = "",
    @get:com.google.firebase.firestore.PropertyName("isOnboarded")
    @set:com.google.firebase.firestore.PropertyName("isOnboarded")
    var isOnboarded: Boolean = true,
    
    // Account Center Preferences
    @get:com.google.firebase.firestore.PropertyName("privateAccount")
    @set:com.google.firebase.firestore.PropertyName("privateAccount")
    var isPrivateAccount: Boolean = false,
    val allowTagging: Boolean = true,
    val showOnlineStatus: Boolean = true,
    val pushNotificationsEnabled: Boolean = true,
    val emailNotificationsEnabled: Boolean = true,
    val quietModeEnabled: Boolean = false,
    val unrecognizedLoginsEnabled: Boolean = false,
    val contentTags: List<String> = emptyList(),
    val dataVisibility: Map<String, String> = emptyMap(),
    val onlyFriends: List<String> = emptyList(),
    val mutedUserIds: List<String> = emptyList(),
    val restrictedUserIds: List<String> = emptyList(),
    val hiddenWords: List<String> = emptyList(),
    val followedHashtags: List<String> = emptyList(),
    val hideOffensiveComments: Boolean = false,
    val sendReadReceipts: Boolean = true,
    val showTypingIndicators: Boolean = true,
    val twoFactorEnabled: Boolean = false,
    // Pinned Profile Song (synced in users/{uid}, validated by isValidMusicAttachment)
    val musicTrackId: String? = null,
    val musicTitle: String? = null,
    val musicArtist: String? = null,
    val musicAlbum: String? = null,
    val musicCoverUrl: String? = null,
    val musicAudioUrl: String? = null,
    val musicStartSec: Int = 0,
    val musicDurationSec: Int = 15,
    val musicShowLyrics: Boolean = true,
    // In-App CallerTune (Online Music Library track heard by callers while ringing)
    val callertuneTrackId: String? = null,
    val callertuneTitle: String? = null,
    val callertuneArtist: String? = null,
    val callertuneAlbum: String? = null,
    val callertuneCoverUrl: String? = null,
    val callertuneAudioUrl: String? = null,
    val callertuneStartSec: Int = 0,
    val callertuneDurationSec: Int = 20
) {
    @get:com.google.firebase.firestore.Exclude
    val createdAtAsLong: Long?
        get() = when (createdAt) {
            is Long -> createdAt
            is Double -> createdAt.toLong()
            is com.google.firebase.Timestamp -> createdAt.seconds * 1000 + createdAt.nanoseconds / 1000000
            is java.util.Date -> createdAt.time
            else -> null
        }

    @get:com.google.firebase.firestore.Exclude
    val dateOfBirthAsLong: Long?
        get() {
            val d = dateOfBirth ?: dob
            return when (d) {
                is Long -> d
                is Double -> d.toLong()
                is com.google.firebase.Timestamp -> d.seconds * 1000 + d.nanoseconds / 1000000
                is java.util.Date -> d.time
                else -> null
            }
        }

    @get:com.google.firebase.firestore.Exclude
    val effectiveDob: Long?
        get() = dateOfBirthAsLong

}

@Immutable
data class DiscoverPost(
    val id: String = "",
    val creatorId: String = "",
    val authorUsername: String = "",
    val authorDisplayName: String = "",
    val authorAvatarUrl: String = "",
    val authorVerified: Boolean = false,
    val authorVerifiedTone: String? = null,
    val title: String = "",
    val description: String = "",
    val aspectRatio: String = "4:3",
    val likesCount: Int = 0,
    val likedBy: List<String> = emptyList(),
    val remixCount: Int = 0,
    val remixedBy: List<String> = emptyList(),
    val downloadCount: Int = 0,
    val downloadedBy: List<String> = emptyList(),
    val shareCount: Int = 0,
    val sharedBy: List<String> = emptyList(),
    val saveCount: Int = 0,
    val savedBy: List<String> = emptyList(),
    val commentsCount: Int = 0,
    val commentCount: Int = 0,
    val jsonUrl: String = "",
    val imageUrl: String? = null,
    val imageUrls: List<String> = emptyList(),
    val workUrls: List<String> = emptyList(),
    val videoUrl: String? = null,       // For postType = "video" community posts
    val thumbnailUrl: String? = null,   // Poster frame for video posts
    val postType: String = "work", // "work" for JSON, "image" for photos, "video" for video posts
    val tags: List<String> = emptyList(),
    val mentions: List<String> = emptyList(),
    val collaborators: List<CollabParticipant> = emptyList(),
    val pendingCollaboratorIds: List<String> = emptyList(),
    val collaboratorIds: List<String> = emptyList(),
    val trendingTag: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val audienceVisibility: String = "public", // "public" | "followers" | "only_friends"
    val allowedViewerIds: List<String> = emptyList(),
    val location: String = "",
    val allowDownload: Boolean = true,
    val toolsUsed: List<String> = emptyList(),
    val category: String = "",
    
    // Privacy & Visibility Controls for Action Counters
    val hideLikesCount: Boolean = false,
    val hideSharesCount: Boolean = false,
    val hideRemixesCount: Boolean = false,
    val hideDownloadsCount: Boolean = false,
    val hideSavesCount: Boolean = false,
    val turnOffComments: Boolean = false,
    val turnOffRemix: Boolean = false,
    
    // Remix Metadata
    val remixedFromPostId: String? = null,
    val remixedFromAuthorId: String? = null,
    val remixedFromAuthorUsername: String? = null,
    val remixedFromAuthorDisplayName: String? = null,
    val remixedFromAuthorAvatar: String? = null,
    val remixedFromAuthorVerified: Boolean = false,
    val remixedFromVideoUrl: String? = null,
    val remixMode: String? = null,
    val stitchTrimStartMs: Long = 0L,
    val stitchTrimEndMs: Long = 0L,
    val allowVisualRemix: Boolean = true,
    val allowAudioRemix: Boolean = true,
    val allowStitch: Boolean = true,
    
    // Archive & Trending Curation state
    @get:com.google.firebase.firestore.PropertyName("archived")
    @set:com.google.firebase.firestore.PropertyName("archived")
    var isArchived: Boolean = false,
    @get:com.google.firebase.firestore.PropertyName("isTrending")
    @set:com.google.firebase.firestore.PropertyName("isTrending")
    var isTrending: Boolean = false,
    val trendingExcluded: Boolean = false,
    val trendingOrder: Int? = null,
    @get:com.google.firebase.firestore.PropertyName("isFeatured")
    @set:com.google.firebase.firestore.PropertyName("isFeatured")
    var isFeatured: Boolean = false,
    @get:com.google.firebase.firestore.PropertyName("isTakedown")
    @set:com.google.firebase.firestore.PropertyName("isTakedown")
    var isTakedown: Boolean = false,

    // Music Attachment Metadata (Firebase text metadata pointing to Music Cloudinary audio)
    val musicTrackId: String? = null,
    val musicTitle: String? = null,
    val musicArtist: String? = null,
    val musicAlbum: String? = null,
    val musicCoverUrl: String? = null,
    val musicAudioUrl: String? = null,
    val musicStartSec: Int = 0,
    val musicDurationSec: Int = 15,
    val musicShowLyrics: Boolean = true,
    val musicMixedInVideo: Boolean = false,
    val templateId: String? = null,
    val templateTitle: String? = null,
    val templateCreatorUsername: String? = null,
    val viewsCount: Long = 0L,
    val totalWatchTimeMs: Long = 0L,
    val completionsCount: Long = 0L,
    val authorIsPrivate: Boolean = false,
    @get:com.google.firebase.firestore.PropertyName("isPinnedToProfile")
    @set:com.google.firebase.firestore.PropertyName("isPinnedToProfile")
    var isPinnedToProfile: Boolean = false,
    val pinnedAt: Long = 0L
) {
    @get:com.google.firebase.firestore.Exclude
    val effectiveCommentsCount: Int
        get() = maxOf(commentsCount, commentCount)

    @get:com.google.firebase.firestore.Exclude
    val isTrendingMasterwork: Boolean
        get() = !isTakedown && !trendingExcluded && (isTrending || (likesCount > 100 && effectiveCommentsCount >= 5))
}

data class TrendingConfig(
    val mode: String = "curated_first", // "curated_first" | "curated_only"
    val maxSpotlight: Int = 6
)

data class CreatorPostDraft(
    val id: String = java.util.UUID.randomUUID().toString(),
    val mode: String = "post", // "post", "flash", "work"
    val title: String = "",
    val description: String = "",
    val aspectRatio: String = "4:3",
    val categoryTag: String? = null,
    val hashtags: List<String> = emptyList(),
    val mentions: List<String> = emptyList(),
    val hideLikeCount: Boolean = false,
    val turnOffComments: Boolean = false,
    val turnOffRemix: Boolean = false,
    val remixedFromPostId: String? = null,
    val remixedFromAuthorId: String? = null,
    val remixedFromAuthorUsername: String? = null,
    val remixedFromVideoUrl: String? = null,
    val remixMode: String? = null,
    val stitchTrimStartMs: Long = 0L,
    val stitchTrimEndMs: Long = 0L,
    val allowVisualRemix: Boolean = true,
    val allowAudioRemix: Boolean = true,
    val allowStitch: Boolean = true,
    val imageUris: List<String> = emptyList(),
    val videoUri: String? = null,
    val workIds: List<String> = emptyList(),
    val flashTrimStartMs: Long = 0L,
    val flashTrimEndMs: Long = 15000L,
    val timestamp: Long = System.currentTimeMillis(),
    val customCoverUri: String? = null,
    val selectedCoverFrameMs: Long = 0L,
    val audienceVisibility: String = "public",
    val includeOriginalAudio: Boolean = true,
    val allowDownloads: Boolean = true,
    val highQualityUpload: Boolean = true,
    val collaborators: List<CollabParticipant> = emptyList(),
    val location: String = "",
    val workCategory: String = "Digital Art",
    val workToolsUsed: List<String> = emptyList(),
    val storyHeadline: String = "",
    val storyBody: String = "",
    val storyGradientIndex: Int = 0,
    val useGradientCanvas: Boolean = false,
    val musicTrackId: String? = null,
    val musicTitle: String? = null,
    val musicArtist: String? = null,
    val musicAlbum: String? = null,
    val musicCoverUrl: String? = null,
    val musicAudioUrl: String? = null,
    val musicStartSec: Int = 0,
    val musicDurationSec: Int = 15,
    val musicShowLyrics: Boolean = false
)

@Immutable
data class CollabParticipant(
    val uid: String = "",
    val username: String = "",
    val displayName: String = "",
    val avatarUrl: String = "",
    val verified: Boolean = false,
    val verifiedTone: String? = null,
    val status: String = "pending", // "pending" | "accepted" | "declined"
    val invitedAt: Long = System.currentTimeMillis(),
    val respondedAt: Long? = null
)

data class ChatRoom(
    val id: String = "",
    val name: String? = null,
    @get:com.google.firebase.firestore.PropertyName("isGroup")
    @set:com.google.firebase.firestore.PropertyName("isGroup")
    var isGroup: Boolean = false,
    val avatarUrl: String? = null,
    val participants: List<String> = emptyList(),
    val admins: List<String> = emptyList(),
    val createdBy: String? = null,
    val groupDescription: String? = null,
    val lastMessage: String = "",
    val lastSender: String? = null,
    val lastMessageTime: Long = 0L,
    val lastMessageId: String? = null,
    val lastMessageIsRead: Boolean = false,
    val lastMessageIsDelivered: Boolean = false,
    val unreadCount: Map<String, Int> = emptyMap(),
    val favoritedBy: List<String> = emptyList(),
    val archivedBy: List<String> = emptyList(),
    val deletedBy: List<String> = emptyList(),
    // Per-user deletion timestamp: uid -> timestamp when they deleted the chat
    // Messages before this timestamp are hidden for that user
    val deletedAt: Map<String, Long> = emptyMap(),
    val pinnedMessageId: String? = null,
    val pinnedMessageText: String? = null,
    val pinnedBy: Any? = null, // Web stores pinned conversations as List<String>, legacy Android stored String?
    val pinnedMessageBy: String? = null,
    val pinnedAt: Long = 0L,
    @get:com.google.firebase.firestore.PropertyName("onlyAdminsCanPost")
    @set:com.google.firebase.firestore.PropertyName("onlyAdminsCanPost")
    var onlyAdminsCanPost: Boolean = false,
    val disappearingHours: Int = 0,
    val inviteCode: String? = null,
    @get:com.google.firebase.firestore.PropertyName("isPublicGroup")
    @set:com.google.firebase.firestore.PropertyName("isPublicGroup")
    var isPublicGroup: Boolean = false,
    @get:com.google.firebase.firestore.PropertyName("editInfoAdminsOnly")
    @set:com.google.firebase.firestore.PropertyName("editInfoAdminsOnly")
    var editInfoAdminsOnly: Boolean = true
)

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val senderId: String = "",
    val text: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    @get:com.google.firebase.firestore.PropertyName("isRead")
    @set:com.google.firebase.firestore.PropertyName("isRead")
    var isRead: Boolean = false,
    @get:com.google.firebase.firestore.PropertyName("isDelivered")
    @set:com.google.firebase.firestore.PropertyName("isDelivered")
    var isDelivered: Boolean = false,
    val imageUrl: String? = null,
    val mediaUrl: String? = null,
    val mediaType: String? = null, // e.g., "video/mp4", "audio/mpeg", "image/jpeg"
    val workId: String? = null,
    @get:com.google.firebase.firestore.Exclude
    val isPending: Boolean = false,
    @get:com.google.firebase.firestore.Exclude
    val isError: Boolean = false,
    @get:com.google.firebase.firestore.Exclude
    val uploadProgress: Int? = null,
    val messageType: String = "text", // "text", "image", "video", "audio", "system"
    val iv: String = "", // Initialization Vector for AES
    val encryptedAesKeys: Map<String, String> = emptyMap(), // participantId -> RSA Encrypted AES Key
    val reactions: Map<String, String> = emptyMap(), // Maps userId -> emoji (e.g. "❤️", "👍")
    val durationSeconds: Int? = null, // For audio voice notes
    val replyToMessageId: String? = null,
    val pollVotes: Map<String, String> = emptyMap(), // userId -> comma-separated option indexes e.g. "0" or "0,2"
    @get:com.google.firebase.firestore.PropertyName("isEdited")
    @set:com.google.firebase.firestore.PropertyName("isEdited")
    var isEdited: Boolean = false,
    val deletedFor: List<String> = emptyList(), // User IDs who have deleted this message for themselves
    @get:com.google.firebase.firestore.PropertyName("isPollClosed")
    @set:com.google.firebase.firestore.PropertyName("isPollClosed")
    var isPollClosed: Boolean = false,
    @get:com.google.firebase.firestore.PropertyName("isForwarded")
    @set:com.google.firebase.firestore.PropertyName("isForwarded")
    var isForwarded: Boolean = false,
    val storyId: String? = null,
    val storyThumbnailUrl: String? = null,
    val flashVideoId: String? = null,
    val flashVideoThumbnailUrl: String? = null,
    val flashVideoUrl: String? = null,
    val flashVideoCaption: String? = null,
    val flashVideoAuthorUsername: String? = null,
    val flashVideoAuthorAvatarUrl: String? = null,
    val flashVideoDurationMs: Long? = null,
    val callDuration: String? = null,
    val callType: String? = null,
    val deliveredTo: Map<String, Long> = emptyMap(), // userId -> delivery timestamp
    val readBy: Map<String, Long> = emptyMap(),      // userId -> read timestamp
    val fontStyle: String? = null,                   // Optional chat font style key
    val fileName: String? = null,
    val fileSizeBytes: Long? = null,
    val fileExtension: String? = null,
    val musicTrackId: String? = null,
    val musicTitle: String? = null,
    val musicArtist: String? = null,
    val musicAlbum: String? = null,
    val musicCoverUrl: String? = null,
    val musicAudioUrl: String? = null,
    val musicStartSec: Int = 0,
    val musicDurationSec: Int = 15,
    val viewOnce: Boolean = false,
    val viewedOnceBy: Map<String, Long> = emptyMap(),
    val expiresAt: Long? = null,
    val e2eeVersion: Int = 1,
    val locationLat: Double? = null,
    val locationLng: Double? = null,
    val locationLabel: String? = null,
    @get:com.google.firebase.firestore.Exclude
    val errorReason: String? = null
)

@kotlinx.serialization.Serializable
data class EncryptedPayload(
    val encryptedText: String,
    val iv: String,
    val encryptedAesKeys: Map<String, String>,
    val imageUrl: String? = null
)

data class Story(
    val id: String = UUID.randomUUID().toString(),
    val userId: String = "",
    val mediaUrl: String = "",
    val textContent: String = "",
    val textFormat: String = "{}", // JSON of text formatting
    val backgroundColor: String = "",
    val audienceType: String = "public", // "public", "followers", "custom"
    val customAudienceIds: List<String> = emptyList(),
    val timestamp: Long = System.currentTimeMillis(),
    val expiresAt: Long = System.currentTimeMillis() + 86400000, // 24h
    val views: Int = 0,
    val likes: Int = 0,
    val shares: Int = 0,
    val viewedBy: List<String> = emptyList(),
    val likedBy: List<String> = emptyList(),
    @get:com.google.firebase.firestore.PropertyName("isHighlight")
    @set:com.google.firebase.firestore.PropertyName("isHighlight")
    var isHighlight: Boolean = false,
    val highlightId: String = "",
    val highlightTitle: String = "",
    val highlightCoverUrl: String = "",
    val mentionedUserIds: List<String> = emptyList(),
    val mentionedUsernames: List<String> = emptyList(),
    val repostedFromStoryId: String = "",
    val repostedFromUserId: String = "",
    val repostedFromUsername: String = "",
    val repostedFromDisplayName: String = "",
    val musicTrackId: String? = null,
    val musicTitle: String? = null,
    val musicArtist: String? = null,
    val musicAlbum: String? = null,
    val musicCoverUrl: String? = null,
    val musicAudioUrl: String? = null,
    val musicStartSec: Int = 0,
    val musicDurationSec: Int = 15,
    val musicShowLyrics: Boolean = true,
    val overlayUrl: String = "",
    val mediaType: String = "image", // "image" | "video" | "text"
    val videoDurationMs: Long = 0L,
    @get:com.google.firebase.firestore.PropertyName("isTemplate")
    @set:com.google.firebase.firestore.PropertyName("isTemplate")
    var isTemplate: Boolean = false,
    val templateId: String = "",
    val templateTitle: String = "",
    @get:com.google.firebase.firestore.Exclude
    val isUploading: Boolean = false,
    @get:com.google.firebase.firestore.Exclude
    val uploadProgress: Float = 0f,
    @get:com.google.firebase.firestore.Exclude
    val isFailed: Boolean = false
) {
    @get:com.google.firebase.firestore.Exclude
    val decompressedTextFormat: String
        get() = com.chroma.studio.utils.DataCompressionUtils.decompressText(textFormat)
}

data class UserStoryGroup(
    val userId: String = "",
    val userProfile: UserProfile = UserProfile(),
    val stories: List<Story> = emptyList(),
    val allSeen: Boolean = false
)

data class StoryHighlight(
    val id: String = UUID.randomUUID().toString(),
    val userId: String = "",
    val title: String = "Highlights",
    val coverUrl: String = "",
    val storyIds: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// ────────────────────────────────────────────────────────────────────────────
// Notifications & Activity Models
// ────────────────────────────────────────────────────────────────────────────

enum class NotificationActionType {
    LIKE,
    COMMENT,
    FOLLOW,
    MESSAGE,
    REMIX,
    MENTION,
    SYSTEM_DROP,
    PROJECT_EXPORT,
    PROJECT_COLLAB,
    LIKE_COMMENT,
    REPLY,
    FOLLOW_REQUEST,
    STORY_LIKE,
    STORY_REPLY,
    STORY_REACTION
}

data class ChromaNotification(
    val id: String = UUID.randomUUID().toString(),
    val type: NotificationActionType = NotificationActionType.LIKE,
    val actorUid: String = "",
    val actorName: String = "",
    val actorHandle: String = "",
    val actorAvatarUrl: String? = null,
    val actorGender: String? = null,
    val isVerified: Boolean = false,
    val actorVerifiedTone: String? = null,
    val actionText: String = "",
    val detailText: String? = null,
    val targetPreviewUrl: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false,
    val targetId: String? = null,
    val following: Boolean = false,
    val likedComment: Boolean = false,
    val likedBack: Boolean = false
) {
    val isUnread: Boolean get() = !isRead

    fun toMap(): Map<String, Any?> = mapOf(
        "type" to type.name,
        "actorUid" to actorUid,
        "actorName" to actorName,
        "actorHandle" to actorHandle,
        "actorAvatarUrl" to actorAvatarUrl,
        "actorGender" to actorGender,
        "isVerified" to isVerified,
        "actionText" to actionText,
        "detailText" to detailText,
        "targetPreviewUrl" to targetPreviewUrl,
        "timestamp" to timestamp,
        "isRead" to isRead,
        "targetId" to targetId
    )
}

// ──────────────────────────────────────────────────────
// Flash Feed — Short video / photo posts (≤30 s)
// ──────────────────────────────────────────────────────

enum class FlashMediaType { VIDEO, PHOTO, SLIDESHOW }

data class FlashComment(
    val id: String = UUID.randomUUID().toString(),
    val videoId: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val avatarUrl: String = "",
    val verified: Boolean = false,
    val verifiedTone: String? = null,
    val text: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val likesCount: Int = 0,
    val likedBy: List<String> = emptyList(),
    val dislikedBy: List<String> = emptyList(),
    @get:com.google.firebase.firestore.PropertyName("isPinned")
    @set:com.google.firebase.firestore.PropertyName("isPinned")
    var isPinned: Boolean = false,
    @get:com.google.firebase.firestore.PropertyName("isCreatorHearted")
    @set:com.google.firebase.firestore.PropertyName("isCreatorHearted")
    var isCreatorHearted: Boolean = false,
    val replyToCommentId: String? = null,
    val replyToUsername: String? = null,
    val replyCount: Int = 0,
    val replyFlashVideoUrl: String? = null,
    val edited: Boolean = false,
    val reactions: Map<String, List<String>> = emptyMap(),
    val isPending: Boolean = false,
    val isError: Boolean = false
)

@com.google.firebase.firestore.IgnoreExtraProperties
data class FlashVideo(
    val id: String = "",
    val creatorId: String = "",
    val authorUsername: String = "",
    val authorDisplayName: String = "",
    val authorAvatarUrl: String = "",
    val authorVerified: Boolean = false,
    val authorVerifiedTone: String? = null,
    val videoUrl: String = "",      // Cloudinary optimised URL
    val thumbnailUrl: String = "",  // Cloudinary image URL
    val caption: String = "",
    val hashtags: List<String> = emptyList(),
    val mentions: List<String> = emptyList(),
    val collaborators: List<CollabParticipant> = emptyList(),
    val pendingCollaboratorIds: List<String> = emptyList(),
    val collaboratorIds: List<String> = emptyList(),
    val likesCount: Int = 0,
    val likedBy: List<String> = emptyList(),
    val commentCount: Int = 0,
    val remixCount: Int = 0,
    val remixedBy: List<String> = emptyList(),
    val shareCount: Int = 0,
    val sharedBy: List<String> = emptyList(),
    val saveCount: Int = 0,
    val savedBy: List<String> = emptyList(),
    val duration: Long = 0L,       // ms, capped at 60 000
    val remixedFromPostId: String? = null,
    val remixedFromAuthorId: String? = null,
    val remixedFromAuthorUsername: String? = null,
    val remixedFromVideoUrl: String? = null,
    val remixMode: String? = null,
    val stitchTrimStartMs: Long = 0L,
    val stitchTrimEndMs: Long = 0L,
    val timestamp: Long = System.currentTimeMillis(),
    val hideLikesCount: Boolean = false,
    val turnOffComments: Boolean = false,
    val turnOffRemix: Boolean = false,
    val allowVisualRemix: Boolean = true,
    val allowAudioRemix: Boolean = true,
    val allowStitch: Boolean = true,
    val audienceVisibility: String = "public", // "public" | "followers" | "only_friends"
    val allowedViewerIds: List<String> = emptyList(),
    val location: String = "",
    @get:com.google.firebase.firestore.PropertyName("archived")
    @set:com.google.firebase.firestore.PropertyName("archived")
    var isArchived: Boolean = false,
    @get:com.google.firebase.firestore.PropertyName("isTrending")
    @set:com.google.firebase.firestore.PropertyName("isTrending")
    var isTrending: Boolean = false,
    val trendingExcluded: Boolean = false,
    val trendingOrder: Int? = null,
    val trendingTag: String? = null,
    @get:com.google.firebase.firestore.PropertyName("isFeatured")
    @set:com.google.firebase.firestore.PropertyName("isFeatured")
    var isFeatured: Boolean = false,
    @get:com.google.firebase.firestore.PropertyName("isTakedown")
    @set:com.google.firebase.firestore.PropertyName("isTakedown")
    var isTakedown: Boolean = false,

    // Music Attachment Metadata
    val musicTrackId: String? = null,
    val musicTitle: String? = null,
    val musicArtist: String? = null,
    val musicAlbum: String? = null,
    val musicCoverUrl: String? = null,
    val musicAudioUrl: String? = null,
    val musicStartSec: Int = 0,
    val musicDurationSec: Int = 15,
    val musicShowLyrics: Boolean = true,
    val musicMixedInVideo: Boolean = false,
    val templateId: String? = null,
    val templateTitle: String? = null,
    val templateCreatorUsername: String? = null,
    val viewsCount: Long = 0L,
    val totalWatchTimeMs: Long = 0L,
    val completionsCount: Long = 0L,
    val authorIsPrivate: Boolean = false,
    val captionsJson: String? = null,
    @get:com.google.firebase.firestore.PropertyName("isPinnedToProfile")
    @set:com.google.firebase.firestore.PropertyName("isPinnedToProfile")
    var isPinnedToProfile: Boolean = false,
    val pinnedAt: Long = 0L
)

/** Locally persisted draft before publishing a Flash. */
data class FlashDraft(
    val id: String = UUID.randomUUID().toString(),
    val localUri: String = "",           // content:// URI string
    val mediaType: FlashMediaType = FlashMediaType.VIDEO,
    val thumbnailUri: String = "",
    val caption: String = "",
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 0L,
    val filterName: String = "None",
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val saturation: Float = 1f,
    val hue: Float = 0f,
    val createdAt: Long = System.currentTimeMillis(),
    val remixedFromPostId: String? = null,
    val remixedFromAuthorId: String? = null,
    val remixedFromAuthorUsername: String? = null,
    val remixedFromVideoUrl: String? = null,
    val remixMode: String? = null,
    val stitchTrimStartMs: Long = 0L,
    val stitchTrimEndMs: Long = 0L
)

/** Visual & audio Remix modes supported for Oscellion Flash Videos. */
enum class FlashRemixMode(val key: String, val displayLabel: String) {
    SIDE_BY_SIDE("duet_side", "Side by Side"),
    TOP_BOTTOM("duet_top_bottom", "Top & Bottom"),
    PIP_REACT("pip_react", "Reaction"),
    GREEN_SCREEN("green_screen", "Green Screen"),
    SEQUENCE_AFTER("sequence_after", "After Original"),
    STITCH("stitch", "Stitch"),
    AUDIO_ONLY("audio_only", "Use Audio");

    val isVisualComposite: Boolean
        get() = this != AUDIO_ONLY

    val isSimultaneousSplitOrOverlay: Boolean
        get() = this == SIDE_BY_SIDE || this == TOP_BOTTOM || this == PIP_REACT || this == GREEN_SCREEN

    val isSequential: Boolean
        get() = this == SEQUENCE_AFTER || this == STITCH

    companion object {
        fun fromKey(key: String?): FlashRemixMode? {
            val clean = key?.trim()?.lowercase()?.takeIf { it.isNotBlank() } ?: return null
            return entries.firstOrNull { it.key == clean || it.name.lowercase() == clean }
        }
    }
}

/** Configuration describing how an original Flash video is remixed into a new video. */
@Immutable
data class FlashRemixConfig(
    val sourcePostId: String,
    val sourceVideoUrl: String,
    val sourceLocalVideoUri: String,
    val sourceDurationMs: Long,
    val sourceHasAudio: Boolean = true,
    val sourceAuthorId: String = "",
    val sourceAuthorUsername: String = "",
    val sourceAuthorDisplayName: String = "",
    val sourceAuthorAvatar: String? = null,
    val sourceThumbnailUrl: String = "",
    val sourceMusicLabel: String = "",
    val mode: FlashRemixMode = FlashRemixMode.SIDE_BY_SIDE,
    val swapPanels: Boolean = false,
    val fitInsteadOfCrop: Boolean = false,
    val pipNormalizedX: Float = 0.64f,
    val pipNormalizedY: Float = 0.08f,
    val pipScale: Float = 0.30f,
    val pipShape: String = "rounded",
    val stitchTrimStartMs: Long = 0L,
    val stitchTrimEndMs: Long = 5000L,
    val originalAudioVolume: Float = 1.0f,
    val creatorMicVolume: Float = 1.0f,
    val loopOriginalToMatchCreator: Boolean = true,
    val alreadyBakedVideoUri: String? = null
) {
    /**
     * Returns true only when this remix requires compositing [sourceLocalVideoUri] during editor
     * preview/export, preventing accidental double-compositing when returning to edit an already
     * exported remix video (`alreadyBakedVideoUri`).
     */
    fun shouldRenderVisualComposite(currentClipUriStrings: Collection<String>): Boolean {
        if (!mode.isVisualComposite || sourceLocalVideoUri.isBlank()) return false
        val baked = alreadyBakedVideoUri?.takeIf { it.isNotBlank() } ?: return true
        return currentClipUriStrings.none { it == baked }
    }
}

object FlashRemixPolicy {
    const val MIN_STITCH_DURATION_MS = 1_000L
    const val MAX_STITCH_DURATION_MS = 5_000L

    fun clampStitchWindow(
        sourceDurationMs: Long,
        startMs: Long,
        endMs: Long
    ): Pair<Long, Long> {
        val safeTotal = sourceDurationMs.coerceAtLeast(MIN_STITCH_DURATION_MS)
        val clampedStart = startMs.coerceIn(0L, (safeTotal - MIN_STITCH_DURATION_MS).coerceAtLeast(0L))
        val desiredDur = (endMs - clampedStart).coerceIn(MIN_STITCH_DURATION_MS, MAX_STITCH_DURATION_MS)
        val clampedEnd = (clampedStart + desiredDur).coerceAtMost(safeTotal)
        val finalStart = if (clampedEnd - clampedStart < MIN_STITCH_DURATION_MS && safeTotal >= MIN_STITCH_DURATION_MS) {
            (clampedEnd - MIN_STITCH_DURATION_MS).coerceAtLeast(0L)
        } else {
            clampedStart
        }
        return finalStart to clampedEnd
    }

    fun canVisualRemix(video: FlashVideo): Boolean = !video.turnOffRemix && video.allowVisualRemix
    fun canStitchRemix(video: FlashVideo): Boolean = !video.turnOffRemix && video.allowStitch
    fun canAudioRemix(video: FlashVideo): Boolean = !video.turnOffRemix && video.allowAudioRemix
    fun canAnyRemix(video: FlashVideo): Boolean = canVisualRemix(video) || canStitchRemix(video) || canAudioRemix(video)

    fun attributionLabel(remixModeKey: String?, authorUsername: String?): String? {
        val handle = authorUsername?.trim()?.removePrefix("@")?.takeIf { it.isNotBlank() } ?: return null
        return when (FlashRemixMode.fromKey(remixModeKey)) {
            FlashRemixMode.SIDE_BY_SIDE, FlashRemixMode.TOP_BOTTOM -> "Duet with @$handle"
            FlashRemixMode.STITCH -> "Stitched with @$handle"
            FlashRemixMode.PIP_REACT -> "Reacted to @$handle"
            FlashRemixMode.GREEN_SCREEN -> "Green Screen @$handle"
            FlashRemixMode.SEQUENCE_AFTER -> "Remix after @$handle"
            else -> "Remixed from @$handle"
        }
    }
}

// ──────────────────────────────────────────────────────
// Persisted work (saved locally in SharedPreferences)
// ──────────────────────────────────────────────────────
data class ChromaWork(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Untitled",
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val lastModifiedAt: Long = System.currentTimeMillis(),
    val layersJson: String = "[]",  // Gson-serialized List<GradientLayer>
    val canvasShape: String = "rounded",
    val isHomeBackground: Boolean = false,
    val isDeleted: Boolean = false,
    
    // Remix Metadata
    val remixedFromPostId: String? = null,
    val remixedFromAuthorId: String? = null,
    val remixedFromAuthorUsername: String? = null,
    val remixedFromAuthorDisplayName: String? = null,
    val remixedFromAuthorAvatar: String? = null,
    val remixedFromAuthorVerified: Boolean = false
)
enum class LayerType(val label: String, val icon: String) {
    LINEAR("Linear", "ph-arrow-up-right"),
    RADIAL("Radial", "ph-circle"),
    CONIC("Conic", "ph-cone"),
    MESH("Mesh", "ph-grid-four"),
    BLOB("Blob", "ph-drop"),
    AURORA("Aurora", "ph-sparkle"),
    LIQUID("Liquid", "ph-drop")
}

enum class ChromaBlendMode(val label: String, val compose: BlendMode) {
    NORMAL("Normal", BlendMode.SrcOver),
    MULTIPLY("Multiply", BlendMode.Multiply),
    SCREEN("Screen", BlendMode.Screen),
    OVERLAY("Overlay", BlendMode.Overlay),
    DARKEN("Darken", BlendMode.Darken),
    LIGHTEN("Lighten", BlendMode.Lighten),
    COLOR_DODGE("Color Dodge", BlendMode.ColorDodge),
    DIFFERENCE("Difference", BlendMode.Difference)
}

enum class ColorBlindMode(val label: String) {
    NONE("Normal Vision"),
    PROTANOPIA("Protanopia (Red-Blind)"),
    DEUTERANOPIA("Deuteranopia (Green-Blind)"),
    TRITANOPIA("Tritanopia (Blue-Blind)")
}

enum class PostProcessingFx(val label: String) {
    NONE("None (Clean)"),
    GRAIN("Film Grain"),
    HALFTONE("Retro Halftone"),
    DITHER("Brutalist Dither")
}

enum class AnimStyle(val label: String) {
    DRIFT("Drift (Pan Position)"),
    PULSE("Pulse (Scale & Opacity)"),
    HUE("Hue Shift (Color Rotation)"),
    BREATHE("Breathe (Size Expansion)")
}

enum class AnimStatus { STOPPED, PLAYING, PAUSED }

@Immutable
data class WorkspaceFxConfig(
    val animStatus: AnimStatus = AnimStatus.STOPPED,
    val animStyle: AnimStyle = AnimStyle.DRIFT,
    val animSpeed: Float = 50f,
    val animAmount: Float = 50f,
    val postFxMode: PostProcessingFx = PostProcessingFx.NONE,
    val colorBlindMode: ColorBlindMode = ColorBlindMode.NONE,
    val mouseReactivity: Boolean = false,
    val canvasShape: String = "rounded",
    val textContent: String = "CHROMA"
) {
    fun hasCustomSettings(): Boolean =
        animStatus != AnimStatus.STOPPED ||
            animStyle != AnimStyle.DRIFT ||
            animSpeed != 50f ||
            animAmount != 50f ||
            postFxMode != PostProcessingFx.NONE ||
            colorBlindMode != ColorBlindMode.NONE ||
            mouseReactivity ||
            canvasShape != "rounded" ||
            textContent != "CHROMA"
}

@Immutable
data class ParsedWorkspaceWork(
    val layers: List<GradientLayer> = emptyList(),
    val fx: WorkspaceFxConfig = WorkspaceFxConfig()
)


data class ColorStop(
    val id: String = UUID.randomUUID().toString(),
    val color: Color,
    val position: Float // 0f..100f, matches `pos` in the JS stop model
)

/**
 * Mirrors the JS blob object: { x, y, width, height, feather, opacity }
 * x/y are % positions (0..100), width/height are % of canvas size (10..200),
 * feather is 0..100, opacity is 0..1, rotation is degrees.
 */
data class BlobPoint(
    val x: Float = 50f,
    val y: Float = 50f,
    val width: Float = 40f,
    val height: Float = 40f,
    val feather: Float = 100f,
    val opacity: Float = 1f,
    val rotation: Float = 0f    // degrees, applied via canvas transform
)

data class GradientLayer(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val type: LayerType = LayerType.LINEAR,
    val blendMode: ChromaBlendMode = ChromaBlendMode.NORMAL,
    val opacity: Float = 1f,       // 0..1
    val angle: Float = 90f,        // degrees, used for LINEAR
    val centerX: Float = 50f,      // % , used for RADIAL/CONIC
    val centerY: Float = 50f,      // %
    val visible: Boolean = true,
    val expanded: Boolean = false,
    val animated: Boolean = false,
    val animSpeed: Float = 50f,     // 1..100
    val animIntensity: Float = 50f, // 0..100
    val repeatPattern: Boolean = false,
    val width: Float = 70f,         // for RADIAL width
    val height: Float = 70f,        // for RADIAL height
    val feather: Float = 100f,      // global fallback
    val waveSpeed: Float = 50f,
    val complexity: Float = 50f,
    val brightness: Float = 50f,
    val columns: Int = 3,
    val rows: Int = 3,
    val hasBaseBackground: Boolean = false,
    val blobBgColor: Color = Color.Black,
    val activeBlobIdx: Int = 0,
    // Per-blob settings matching the JS { x, y, width, height, feather, opacity } structure
    val blobs: List<BlobPoint> = listOf(
        BlobPoint(x = 25f, y = 40f, width = 40f, height = 40f),
        BlobPoint(x = 75f, y = 60f, width = 40f, height = 40f)
    ),
    // Mesh control points (non-blob layers still use this)
    val meshPoints: List<androidx.compose.ui.geometry.Offset> = listOf(
        androidx.compose.ui.geometry.Offset(25f, 40f),
        androidx.compose.ui.geometry.Offset(75f, 60f)
    ),
    val stops: List<ColorStop> = listOf(
        ColorStop(color = Color(0xFF4F46E5), position = 0f),
        ColorStop(color = Color(0xFF818CF8), position = 100f)
    )
)

// Apple-style presets, ported from the `preset-grid` data in index.html's JS
data class GradientPreset(val name: String, val colors: List<Color>, val type: LayerType)

val ApplePresets = listOf(
    GradientPreset("Sunset", listOf(Color(0xFFFF7E5F), Color(0xFFFEB47B)), LayerType.LINEAR),
    GradientPreset("Ocean", listOf(Color(0xFF2E3192), Color(0xFF1BFFFF)), LayerType.LINEAR),
    GradientPreset("Candy", listOf(Color(0xFFFC466B), Color(0xFF3F5EFB)), LayerType.LINEAR),
    GradientPreset("Mint", listOf(Color(0xFF00B09B), Color(0xFF96C93D)), LayerType.LINEAR),
    GradientPreset("Peach", listOf(Color(0xFFFFECD2), Color(0xFFFCB69F)), LayerType.RADIAL),
    GradientPreset("Aurora", listOf(Color(0xFF00C9FF), Color(0xFF92FE9D)), LayerType.AURORA),
    GradientPreset("Grape", listOf(Color(0xFF7F00FF), Color(0xFFE100FF)), LayerType.CONIC),
    GradientPreset("Fire", listOf(Color(0xFFF83600), Color(0xFFF9D423)), LayerType.LINEAR)
)
