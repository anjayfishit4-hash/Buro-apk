package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class ThemeModePreference {
    DARK, LIGHT, SYSTEM
}

@Keep
@IgnoreExtraProperties
data class OwnerConfig(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val username: String = "vyro_official",
    val displayName: String = "VYRO OFFICIAL",
    @ServerTimestamp val initializedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val bio: String = "",
    val avatarUrl: String = "",
    val role: String = "USER",
    val verifiedBlue: Boolean = false,
    val vipBadge: Boolean = false,
    val starBadge: Boolean = false,
    val ownerBadge: Boolean = false,
    val customBadges: List<String> = emptyList(),
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val postsCount: Long = 0L,
    val videosCount: Long = 0L,
    val warningCount: Long = 0L,
    val banned: Boolean = false,
    val restricted: Boolean = false,
    val privateAccount: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val superOwner: Boolean get() = role == "SUPER_OWNER"
}

@Keep
@IgnoreExtraProperties
data class UserPrivateInfo(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val notifyLikes: Boolean = true,
    val notifyComments: Boolean = true,
    val notifyFollows: Boolean = true,
    val notifyMessages: Boolean = true,
    val notifySystem: Boolean = true,
    val blockedUserIds: List<String> = emptyList(),
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Post(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorUsername: String = "",
    val authorDisplayName: String = "",
    val authorAvatarUrl: String = "",
    val authorVerifiedBlue: Boolean = false,
    val authorVipBadge: Boolean = false,
    val authorStarBadge: Boolean = false,
    val authorOwnerBadge: Boolean = false,
    val authorCustomBadges: List<String> = emptyList(),
    val mediaType: String = "TEXT",
    val caption: String = "",
    val mediaUrls: List<String> = emptyList(),
    val videoThumbnailUrl: String = "",
    val hashtags: List<String> = emptyList(),
    val mentions: List<String> = emptyList(),
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val repostsCount: Long = 0L,
    val viewsCount: Long = 0L,
    val visibility: String = "PUBLIC",
    val repostOfPostId: String? = null,
    val repostAuthorUsername: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Comment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorUsername: String = "",
    val authorDisplayName: String = "",
    val authorAvatarUrl: String = "",
    val authorVerifiedBlue: Boolean = false,
    val authorVipBadge: Boolean = false,
    val authorStarBadge: Boolean = false,
    val authorOwnerBadge: Boolean = false,
    val authorCustomBadges: List<String> = emptyList(),
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Bookmark(
    @DocumentId val id: String = "",
    val userId: String = "",
    val postId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FollowEdge(
    @DocumentId val id: String = "",
    val userId: String = "",
    val peerId: String = "",
    val peerUsername: String = "",
    val peerDisplayName: String = "",
    val peerAvatarUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatThread(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val participantAId: String = "",
    val participantAName: String = "",
    val participantAAvatar: String = "",
    val participantBId: String = "",
    val participantBName: String = "",
    val participantBAvatar: String = "",
    val lastMessageText: String = "",
    val lastMessageSenderId: String = "",
    @ServerTimestamp val lastMessageAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val chatId: String = "",
    val memberUids: List<String> = emptyList(),
    val senderId: String = "",
    val text: String = "",
    val mediaType: String = "TEXT",
    val mediaUrl: String = "",
    val status: String = "SENT",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val recipientId: String = "",
    val actorId: String = "",
    val actorUsername: String = "",
    val actorDisplayName: String = "",
    val actorAvatarUrl: String = "",
    val type: String = "LIKE",
    val title: String = "",
    val body: String = "",
    val targetPostId: String? = null,
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomBadge(
    @DocumentId val id: String = "",
    val name: String = "",
    val colorHex: String = "#A855F7",
    val shape: String = "SHIELD",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun encodedToken(): String = "$name|$colorHex|$shape"
}

@Keep
@IgnoreExtraProperties
data class TrendingTopic(
    @DocumentId val id: String = "",
    val tag: String = "",
    val postsCount: Long = 0L,
    val pinnedByOwner: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReportItem(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val reporterUsername: String = "",
    val targetType: String = "POST",
    val targetId: String = "",
    val targetSummary: String = "",
    val reason: String = "",
    val status: String = "OPEN",
    val actionTaken: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminLog(
    @DocumentId val id: String = "",
    val actorId: String = "",
    val actorUsername: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
