package com.example.data

import com.example.model.AdminLog
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.CustomBadge
import com.example.model.NotificationItem
import com.example.model.ReportItem
import com.example.model.UserProfile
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

class ChatAdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")

    fun deterministicChatId(uidA: String, uidB: String): String =
        if (uidA < uidB) "${uidA}_${uidB}" else "${uidB}_${uidA}"

    fun observeChats(userId: String): Flow<List<ChatThread>> = flow {
        requireUserId()
        val query = db.collection("chats").whereArrayContains("memberUids", userId)
        emitAll(
            query.snapshots()
                .map { snap -> snap.toObjects(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, "chats")
                    throw error
                }
        )
    }

    fun observeMessages(chatId: String, currentUserId: String): Flow<List<ChatMessage>> = flow {
        requireUserId()
        val query = db.collection("chats").document(chatId)
            .collection("messages")
            .whereArrayContains("memberUids", currentUserId)
        emitAll(
            query.snapshots()
                .map { snap -> snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, "chats/$chatId/messages")
                    throw error
                }
        )
    }

    suspend fun sendMessage(
        sender: UserProfile,
        recipient: UserProfile,
        text: String,
        mediaType: String = "TEXT",
        mediaUrl: String = ""
    ): Result<String> {
        return try {
            val uid = requireUserId()
            check(sender.userId == uid)
            val chatId = deterministicChatId(uid, recipient.userId)
            val chatRef = db.collection("chats").document(chatId)
            val memberUids = listOf(uid, recipient.userId).sorted()
            val preview = when (mediaType) {
                "IMAGE" -> "📷 Foto"
                "VIDEO" -> "🎬 Video"
                else -> text.trim().take(200)
            }

            val existing = chatRef.get().await()
            if (!existing.exists()) {
                val (a, b) = if (uid < recipient.userId) sender to recipient else recipient to sender
                chatRef.set(
                    mapOf(
                        "memberUids" to memberUids,
                        "participantAId" to a.userId,
                        "participantAName" to a.displayName,
                        "participantAAvatar" to a.avatarUrl,
                        "participantBId" to b.userId,
                        "participantBName" to b.displayName,
                        "participantBAvatar" to b.avatarUrl,
                        "lastMessageText" to preview,
                        "lastMessageSenderId" to uid,
                        "lastMessageAt" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                chatRef.update(
                    mapOf(
                        "lastMessageText" to preview,
                        "lastMessageSenderId" to uid,
                        "lastMessageAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val msgId = "msg_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            chatRef.collection("messages").document(msgId).set(
                mapOf(
                    "chatId" to chatId,
                    "memberUids" to memberUids,
                    "senderId" to uid,
                    "text" to text.trim().take(2000),
                    "mediaType" to mediaType,
                    "mediaUrl" to mediaUrl,
                    "status" to "SENT",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val notifId = "ntf_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            db.collection("users").document(recipient.userId).collection("notifications").document(notifId).set(
                mapOf(
                    "recipientId" to recipient.userId,
                    "actorId" to uid,
                    "actorUsername" to sender.username,
                    "actorDisplayName" to sender.displayName,
                    "actorAvatarUrl" to sender.avatarUrl,
                    "type" to "MESSAGE",
                    "title" to "Pesan baru dari @${sender.username}",
                    "body" to preview,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(chatId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "chats")
            Result.failure(e)
        }
    }

    suspend fun markMessagesRead(chatId: String, messages: List<ChatMessage>, currentUserId: String) {
        try {
            requireUserId()
            messages.filter { it.senderId != currentUserId && it.status != "READ" }.forEach { msg ->
                db.collection("chats").document(chatId).collection("messages").document(msg.id)
                    .update(mapOf("status" to "READ")).await()
            }
        } catch (_: Exception) {
        }
    }

    fun observeNotifications(userId: String): Flow<List<NotificationItem>> = flow {
        requireUserId()
        emitAll(
            db.collection("users").document(userId).collection("notifications").snapshots()
                .map { snap -> snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, "users/$userId/notifications")
                    throw error
                }
        )
    }

    suspend fun markNotificationRead(userId: String, notifId: String) {
        try {
            requireUserId()
            db.collection("users").document(userId).collection("notifications").document(notifId)
                .update(mapOf("read" to true)).await()
        } catch (_: Exception) {
        }
    }

    suspend fun markAllNotificationsRead(userId: String, notifs: List<NotificationItem>) {
        try {
            requireUserId()
            notifs.filter { !it.read }.forEach { item ->
                db.collection("users").document(userId).collection("notifications").document(item.id)
                    .update(mapOf("read" to true)).await()
            }
        } catch (_: Exception) {
        }
    }

    fun observeCustomBadges(): Flow<List<CustomBadge>> = flow {
        requireUserId()
        val query = db.collection("custom_badges").whereNotEqualTo("createdBy", "")
        emitAll(
            query.snapshots()
                .map { snap -> snap.toObjects(CustomBadge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, "custom_badges")
                    throw error
                }
        )
    }

    suspend fun submitReport(
        reporter: UserProfile,
        targetType: String,
        targetId: String,
        targetSummary: String,
        reason: String
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            require(reason.trim().length in 3..500) { "Alasan laporan minimal 3 karakter" }
            val reportId = "rpt_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            db.collection("reports").document(reportId).set(
                mapOf(
                    "reporterId" to uid,
                    "reporterUsername" to reporter.username,
                    "targetType" to targetType,
                    "targetId" to targetId,
                    "targetSummary" to targetSummary.take(200),
                    "reason" to reason.trim().take(500),
                    "status" to "OPEN",
                    "actionTaken" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "reports")
            Result.failure(e)
        }
    }

    fun observeReportsForOwner(): Flow<List<ReportItem>> = flow {
        requireUserId()
        emitAll(
            db.collection("reports").snapshots()
                .map { snap -> snap.toObjects(ReportItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, "reports")
                    throw error
                }
        )
    }

    fun observeAdminLogs(): Flow<List<AdminLog>> = flow {
        requireUserId()
        emitAll(
            db.collection("admin_logs").snapshots()
                .map { snap -> snap.toObjects(AdminLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(fsErr ?: error, OperationType.LIST, "admin_logs")
                    throw error
                }
        )
    }

    suspend fun ownerUpdateUserPrivileges(
        owner: UserProfile,
        target: UserProfile,
        verifiedBlue: Boolean,
        vipBadge: Boolean,
        starBadge: Boolean,
        customBadges: List<String>,
        banned: Boolean,
        restricted: Boolean,
        warningDelta: Long = 0L,
        actionLabel: String,
        details: String
    ): Result<Unit> {
        return try {
            requireUserId()
            check(owner.superOwner) { "Hanya SUPER OWNER yang dapat melakukan tindakan ini" }
            val updates = mutableMapOf<String, Any>(
                "verifiedBlue" to verifiedBlue,
                "vipBadge" to vipBadge,
                "starBadge" to starBadge,
                "customBadges" to customBadges.take(10),
                "banned" to banned,
                "restricted" to restricted,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (warningDelta > 0L) {
                updates["warningCount"] = FieldValue.increment(warningDelta)
            }
            db.collection("users").document(target.userId).update(updates).await()

            logAdminAction(owner, actionLabel, "USER", target.userId, details)

            // Notify target on badge / verification / warning
            if (verifiedBlue && !target.verifiedBlue) {
                sendOwnerNotif(target.userId, owner, "VERIFIED", "Centang Biru Diberikan!", "Selamat! Akun Anda kini terverifikasi resmi di VYRO.")
            }
            if ((vipBadge && !target.vipBadge) || (starBadge && !target.starBadge) || customBadges.size > target.customBadges.size) {
                sendOwnerNotif(target.userId, owner, "BADGE", "Badge Baru Diterima!", "Anda mendapatkan badge spesial dari VYRO Official.")
            }
            if (warningDelta > 0L) {
                sendOwnerNotif(target.userId, owner, "ANNOUNCEMENT", "Peringatan Moderasi", details)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${target.userId}")
            Result.failure(e)
        }
    }

    suspend fun ownerCreateCustomBadge(owner: UserProfile, name: String, colorHex: String, shape: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            check(owner.superOwner)
            val cleanName = name.trim()
            require(cleanName.length in 1..32) { "Nama badge harus 1-32 karakter" }
            val badgeId = "bdg_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            db.collection("custom_badges").document(badgeId).set(
                mapOf(
                    "name" to cleanName,
                    "colorHex" to colorHex,
                    "shape" to shape,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAdminAction(owner, "CREATE_CUSTOM_BADGE", "BADGE", badgeId, "Membuat custom badge '$cleanName' ($colorHex, $shape)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "custom_badges")
            Result.failure(e)
        }
    }

    suspend fun ownerDeleteCustomBadge(owner: UserProfile, badge: CustomBadge): Result<Unit> {
        return try {
            requireUserId()
            check(owner.superOwner)
            db.collection("custom_badges").document(badge.id).delete().await()
            logAdminAction(owner, "DELETE_CUSTOM_BADGE", "BADGE", badge.id, "Menghapus custom badge '${badge.name}'")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "custom_badges/${badge.id}")
            Result.failure(e)
        }
    }

    suspend fun ownerDeletePost(owner: UserProfile, postId: String, reason: String): Result<Unit> {
        return try {
            requireUserId()
            check(owner.superOwner)
            db.collection("posts").document(postId).delete().await()
            logAdminAction(owner, "DELETE_POST", "POST", postId, reason.ifBlank { "Menghapus konten melanggar aturan" })
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "posts/$postId")
            Result.failure(e)
        }
    }

    suspend fun ownerResolveReport(owner: UserProfile, report: ReportItem, status: String, actionTaken: String): Result<Unit> {
        return try {
            requireUserId()
            check(owner.superOwner)
            db.collection("reports").document(report.id).update(
                mapOf(
                    "status" to status,
                    "actionTaken" to actionTaken.take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAdminAction(owner, "RESOLVE_REPORT", "REPORT", report.id, "Status -> $status: $actionTaken")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "reports/${report.id}")
            Result.failure(e)
        }
    }

    suspend fun ownerToggleTrendingPin(owner: UserProfile, tag: String, currentlyPinned: Boolean, currentCount: Long): Result<Unit> {
        return try {
            requireUserId()
            check(owner.superOwner)
            val cleanTag = tag.trim().removePrefix("#").lowercase()
            require(cleanTag.isNotBlank())
            val ref = db.collection("trending_topics").document(cleanTag)
            if (ref.get().await().exists()) {
                ref.update(
                    mapOf(
                        "pinnedByOwner" to !currentlyPinned,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "tag" to cleanTag,
                        "postsCount" to currentCount.coerceAtLeast(1L),
                        "pinnedByOwner" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            logAdminAction(owner, "MANAGE_TRENDING", "TRENDING", cleanTag, if (!currentlyPinned) "Pin #$cleanTag" else "Unpin #$cleanTag")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "trending_topics")
            Result.failure(e)
        }
    }

    suspend fun ownerBroadcastAnnouncement(owner: UserProfile, allUsers: List<UserProfile>, title: String, message: String): Result<Unit> {
        return try {
            requireUserId()
            check(owner.superOwner)
            require(title.isNotBlank() && message.isNotBlank())
            allUsers.filter { it.userId != owner.userId }.forEach { user ->
                sendOwnerNotif(user.userId, owner, "ANNOUNCEMENT", title, message)
            }
            logAdminAction(owner, "BROADCAST_ANNOUNCEMENT", "SYSTEM", "ALL_USERS", "$title: $message")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "notifications")
            Result.failure(e)
        }
    }

    private suspend fun sendOwnerNotif(recipientId: String, owner: UserProfile, type: String, title: String, body: String) {
        val notifId = "ntf_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        db.collection("users").document(recipientId).collection("notifications").document(notifId).set(
            mapOf(
                "recipientId" to recipientId,
                "actorId" to owner.userId,
                "actorUsername" to owner.username,
                "actorDisplayName" to owner.displayName,
                "actorAvatarUrl" to owner.avatarUrl,
                "type" to type,
                "title" to title.take(100),
                "body" to body.take(300),
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    private suspend fun logAdminAction(
        owner: UserProfile,
        action: String,
        targetType: String,
        targetId: String,
        details: String
    ) {
        val logId = "log_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        db.collection("admin_logs").document(logId).set(
            mapOf(
                "actorId" to owner.userId,
                "actorUsername" to owner.username,
                "action" to action.take(64),
                "targetType" to targetType.take(32),
                "targetId" to targetId.take(128),
                "details" to details.take(400),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }
}
