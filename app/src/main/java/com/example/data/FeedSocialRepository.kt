package com.example.data

import com.example.model.Bookmark
import com.example.model.Comment
import com.example.model.FollowEdge
import com.example.model.Post
import com.example.model.TrendingTopic
import com.example.model.UserProfile
import com.example.util.MediaHelper
import com.example.util.OperationType
import com.example.util.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class FeedSocialRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")

    fun observePublicPosts(): Flow<List<Post>> = flow {
        requireUserId()
        val query = db.collection("posts").whereEqualTo("visibility", "PUBLIC")
        emitAll(
            query.snapshots()
                .map { snap -> snap.toObjects(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, "posts")
                    throw error
                }
        )
    }

    fun observeComments(postId: String): Flow<List<Comment>> = flow {
        requireUserId()
        val query = db.collection("posts").document(postId)
            .collection("comments")
            .whereEqualTo("postId", postId)
        emitAll(
            query.snapshots()
                .map { snap -> snap.toObjects(Comment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, "posts/$postId/comments")
                    throw error
                }
        )
    }

    fun observeBookmarks(userId: String): Flow<List<Bookmark>> = flow {
        requireUserId()
        val ref = db.collection("users").document(userId).collection("bookmarks")
        emitAll(
            ref.snapshots()
                .map { snap -> snap.toObjects(Bookmark::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, "users/$userId/bookmarks")
                    throw error
                }
        )
    }

    fun observeFollowers(userId: String): Flow<List<FollowEdge>> = flow {
        requireUserId()
        val query = db.collection("users").document(userId).collection("followers")
            .whereEqualTo("userId", userId)
        emitAll(
            query.snapshots()
                .map { snap -> snap.toObjects(FollowEdge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, "users/$userId/followers")
                    throw error
                }
        )
    }

    fun observeFollowing(userId: String): Flow<List<FollowEdge>> = flow {
        requireUserId()
        val query = db.collection("users").document(userId).collection("following")
            .whereEqualTo("userId", userId)
        emitAll(
            query.snapshots()
                .map { snap -> snap.toObjects(FollowEdge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, "users/$userId/following")
                    throw error
                }
        )
    }

    fun observeTrendingTopics(): Flow<List<TrendingTopic>> = flow {
        requireUserId()
        val query = db.collection("trending_topics").whereGreaterThanOrEqualTo("postsCount", 0L)
        emitAll(
            query.snapshots()
                .map { snap -> snap.toObjects(TrendingTopic::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, "trending_topics")
                    throw error
                }
        )
    }

    suspend fun createPost(
        author: UserProfile,
        mediaType: String,
        caption: String,
        mediaUrls: List<String>,
        videoThumbnailUrl: String = "",
        visibility: String = "PUBLIC",
        allUsers: List<UserProfile> = emptyList()
    ): Result<String> {
        return try {
            val uid = requireUserId()
            check(author.userId == uid)
            if (author.banned) return Result.failure(IllegalStateException("Akun Anda diblokir"))
            if (author.restricted) return Result.failure(IllegalStateException("Akun Anda sedang dibatasi sementara"))

            val trimmedCaption = caption.trim().take(2200)
            require(trimmedCaption.isNotEmpty() || mediaUrls.isNotEmpty()) {
                "Isi caption atau tambahkan foto/video terlebih dahulu"
            }

            val hashtags = MediaHelper.extractHashtags(trimmedCaption)
            val mentions = MediaHelper.extractMentions(trimmedCaption)
            val postId = "post_${UUID.randomUUID().toString().replace("-", "").take(16)}"

            val payload = mapOf(
                "authorId" to uid,
                "authorUsername" to author.username,
                "authorDisplayName" to author.displayName,
                "authorAvatarUrl" to author.avatarUrl,
                "authorVerifiedBlue" to author.verifiedBlue,
                "authorVipBadge" to author.vipBadge,
                "authorStarBadge" to author.starBadge,
                "authorOwnerBadge" to author.ownerBadge,
                "authorCustomBadges" to author.customBadges.take(10),
                "mediaType" to mediaType,
                "caption" to trimmedCaption,
                "mediaUrls" to mediaUrls.take(4),
                "videoThumbnailUrl" to videoThumbnailUrl,
                "hashtags" to hashtags,
                "mentions" to mentions,
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "repostsCount" to 0L,
                "viewsCount" to 1L,
                "visibility" to visibility,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("posts").document(postId).set(payload).await()

            val userUpdates = mutableMapOf<String, Any>(
                "postsCount" to FieldValue.increment(1L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (mediaType == "VIDEO") {
                userUpdates["videosCount"] = FieldValue.increment(1L)
            }
            db.collection("users").document(uid).update(userUpdates).await()

            // Update trending hashtags
            hashtags.forEach { tag ->
                val tagRef = db.collection("trending_topics").document(tag)
                val snap = tagRef.get().await()
                if (!snap.exists()) {
                    tagRef.set(
                        mapOf(
                            "tag" to tag,
                            "postsCount" to 1L,
                            "pinnedByOwner" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    tagRef.update(
                        mapOf(
                            "postsCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            // Send mention notifications
            mentions.forEach { mentionedUsername ->
                val targetUser = allUsers.firstOrNull { it.username == mentionedUsername && it.userId != uid }
                if (targetUser != null) {
                    sendNotification(
                        recipientId = targetUser.userId,
                        actor = author,
                        type = "MENTION",
                        title = "Anda disebut oleh @${author.username}",
                        body = trimmedCaption.take(120),
                        targetPostId = postId
                    )
                }
            }
            Result.success(postId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "posts")
            Result.failure(e)
        }
    }

    suspend fun toggleLike(post: Post, actor: UserProfile): Result<Boolean> {
        return try {
            val uid = requireUserId()
            val likeRef = db.collection("posts").document(post.id).collection("likes").document(uid)
            val snap = likeRef.get().await()
            val nowLiked: Boolean
            if (snap.exists()) {
                likeRef.delete().await()
                if (post.likesCount > 0) {
                    db.collection("posts").document(post.id).update(
                        mapOf(
                            "likesCount" to FieldValue.increment(-1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                nowLiked = false
            } else {
                likeRef.set(
                    mapOf(
                        "userId" to uid,
                        "postId" to post.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                db.collection("posts").document(post.id).update(
                    mapOf(
                        "likesCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                if (post.authorId != uid) {
                    sendNotification(
                        recipientId = post.authorId,
                        actor = actor,
                        type = "LIKE",
                        title = "@${actor.username} menyukai postingan Anda",
                        body = post.caption.ifBlank { "Menyukai media Anda" }.take(100),
                        targetPostId = post.id
                    )
                }
                nowLiked = true
            }
            Result.success(nowLiked)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "posts/${post.id}/likes")
            Result.failure(e)
        }
    }

    suspend fun isPostLikedByUser(postId: String, userId: String): Boolean {
        return try {
            db.collection("posts").document(postId).collection("likes").document(userId).get().await().exists()
        } catch (_: Exception) {
            false
        }
    }

    suspend fun addComment(post: Post, actor: UserProfile, textRaw: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            val text = textRaw.trim()
            require(text.length in 1..1000) { "Komentar harus 1-1000 karakter" }
            val commentId = "cmt_${UUID.randomUUID().toString().replace("-", "").take(16)}"

            db.collection("posts").document(post.id).collection("comments").document(commentId).set(
                mapOf(
                    "postId" to post.id,
                    "authorId" to uid,
                    "authorUsername" to actor.username,
                    "authorDisplayName" to actor.displayName,
                    "authorAvatarUrl" to actor.avatarUrl,
                    "authorVerifiedBlue" to actor.verifiedBlue,
                    "authorVipBadge" to actor.vipBadge,
                    "authorStarBadge" to actor.starBadge,
                    "authorOwnerBadge" to actor.ownerBadge,
                    "authorCustomBadges" to actor.customBadges.take(10),
                    "text" to text,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("posts").document(post.id).update(
                mapOf(
                    "commentsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (post.authorId != uid) {
                sendNotification(
                    recipientId = post.authorId,
                    actor = actor,
                    type = "COMMENT",
                    title = "@${actor.username} berkomentar",
                    body = text.take(120),
                    targetPostId = post.id
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "posts/${post.id}/comments")
            Result.failure(e)
        }
    }

    suspend fun repost(original: Post, actor: UserProfile): Result<Unit> {
        return try {
            val uid = requireUserId()
            val newId = "post_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val payload = mapOf(
                "authorId" to uid,
                "authorUsername" to actor.username,
                "authorDisplayName" to actor.displayName,
                "authorAvatarUrl" to actor.avatarUrl,
                "authorVerifiedBlue" to actor.verifiedBlue,
                "authorVipBadge" to actor.vipBadge,
                "authorStarBadge" to actor.starBadge,
                "authorOwnerBadge" to actor.ownerBadge,
                "authorCustomBadges" to actor.customBadges.take(10),
                "mediaType" to original.mediaType,
                "caption" to original.caption,
                "mediaUrls" to original.mediaUrls,
                "videoThumbnailUrl" to original.videoThumbnailUrl,
                "hashtags" to original.hashtags,
                "mentions" to original.mentions,
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "repostsCount" to 0L,
                "viewsCount" to 1L,
                "visibility" to "PUBLIC",
                "repostOfPostId" to original.id,
                "repostAuthorUsername" to original.authorUsername,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("posts").document(newId).set(payload).await()
            db.collection("posts").document(original.id).update(
                mapOf(
                    "repostsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (original.authorId != uid) {
                sendNotification(
                    recipientId = original.authorId,
                    actor = actor,
                    type = "REPOST",
                    title = "@${actor.username} merepost postingan Anda",
                    body = original.caption.ifBlank { "Postingan media" }.take(100),
                    targetPostId = original.id
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "posts")
            Result.failure(e)
        }
    }

    suspend fun incrementViews(postId: String) {
        try {
            requireUserId()
            db.collection("posts").document(postId).update(
                mapOf(
                    "viewsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
        }
    }

    suspend fun toggleBookmark(postId: String, currentlyBookmarked: Boolean): Result<Boolean> {
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("bookmarks").document(postId)
            if (currentlyBookmarked) {
                ref.delete().await()
                Result.success(false)
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "postId" to postId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/bookmarks/$postId")
            Result.failure(e)
        }
    }

    suspend fun toggleFollow(actor: UserProfile, target: UserProfile, currentlyFollowing: Boolean): Result<Boolean> {
        return try {
            val uid = requireUserId()
            require(actor.userId == uid && target.userId != uid)
            val followerRef = db.collection("users").document(target.userId).collection("followers").document(uid)
            val followingRef = db.collection("users").document(uid).collection("following").document(target.userId)
            val nowFollowing: Boolean
            if (currentlyFollowing) {
                followerRef.delete().await()
                followingRef.delete().await()
                if (target.followersCount > 0) {
                    db.collection("users").document(target.userId).update(
                        mapOf("followersCount" to FieldValue.increment(-1L), "updatedAt" to FieldValue.serverTimestamp())
                    ).await()
                }
                if (actor.followingCount > 0) {
                    db.collection("users").document(uid).update(
                        mapOf("followingCount" to FieldValue.increment(-1L), "updatedAt" to FieldValue.serverTimestamp())
                    ).await()
                }
                nowFollowing = false
            } else {
                followerRef.set(
                    mapOf(
                        "userId" to target.userId,
                        "peerId" to uid,
                        "peerUsername" to actor.username,
                        "peerDisplayName" to actor.displayName,
                        "peerAvatarUrl" to actor.avatarUrl,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                followingRef.set(
                    mapOf(
                        "userId" to uid,
                        "peerId" to target.userId,
                        "peerUsername" to target.username,
                        "peerDisplayName" to target.displayName,
                        "peerAvatarUrl" to target.avatarUrl,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                db.collection("users").document(target.userId).update(
                    mapOf("followersCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
                ).await()
                db.collection("users").document(uid).update(
                    mapOf("followingCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
                ).await()
                sendNotification(
                    recipientId = target.userId,
                    actor = actor,
                    type = "FOLLOW",
                    title = "Pengikut baru!",
                    body = "@${actor.username} mulai mengikuti Anda",
                    targetPostId = null
                )
                nowFollowing = true
            }
            Result.success(nowFollowing)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/${target.userId}/followers")
            Result.failure(e)
        }
    }

    suspend fun deleteOwnPost(postId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("posts").document(postId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "posts/$postId")
            Result.failure(e)
        }
    }

    suspend fun sendNotification(
        recipientId: String,
        actor: UserProfile,
        type: String,
        title: String,
        body: String,
        targetPostId: String?
    ) {
        try {
            val uid = auth.currentUser?.uid ?: return
            val notifId = "ntf_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val payload = mapOf(
                "recipientId" to recipientId,
                "actorId" to uid,
                "actorUsername" to actor.username,
                "actorDisplayName" to actor.displayName,
                "actorAvatarUrl" to actor.avatarUrl,
                "type" to type,
                "title" to title.take(100),
                "body" to body.take(300),
                "targetPostId" to targetPostId,
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("users").document(recipientId).collection("notifications").document(notifId)
                .set(payload).await()
        } catch (_: Exception) {
        }
    }
}
