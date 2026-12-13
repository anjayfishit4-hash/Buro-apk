package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AuthProfileRepository
import com.example.data.ChatAdminRepository
import com.example.data.FeedSocialRepository
import com.example.model.AdminLog
import com.example.model.Bookmark
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.Comment
import com.example.model.CustomBadge
import com.example.model.FollowEdge
import com.example.model.NotificationItem
import com.example.model.OwnerConfig
import com.example.model.Post
import com.example.model.ReportItem
import com.example.model.TrendingTopic
import com.example.model.UiState
import com.example.model.UserPrivateInfo
import com.example.model.UserProfile
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val authRepo: AuthProfileRepository,
    private val feedRepo: FeedSocialRepository,
    private val chatAdminRepo: ChatAdminRepository,
    val currentUserId: String
) : ViewModel() {

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _likedPostIds = MutableStateFlow<Set<String>>(emptySet())
    val likedPostIds: StateFlow<Set<String>> = _likedPostIds.asStateFlow()

    private val _ownerDashboardUnlocked = MutableStateFlow(false)
    val ownerDashboardUnlocked: StateFlow<Boolean> = _ownerDashboardUnlocked.asStateFlow()

    val ownerConfig: StateFlow<OwnerConfig?> = authRepo.observeOwnerConfig()
        .safeCatchNull("ownerConfig")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val currentProfileState: StateFlow<UiState<UserProfile?>> = authRepo.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = unwrapFirestoreError(error)
            if (fsErr == null && error is CancellationException) throw error
            emit(UiState.Error((fsErr ?: error).message ?: "Gagal memuat profil"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val privateInfo: StateFlow<UserPrivateInfo?> = authRepo.observePrivateInfo(currentUserId)
        .safeCatchNull("privateInfo")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val activeUsers: StateFlow<List<UserProfile>> = authRepo.observeActiveUsers()
        .safeCatchList("activeUsers")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val postsState: StateFlow<UiState<List<Post>>> = feedRepo.observePublicPosts()
        .map<List<Post>, UiState<List<Post>>> { posts ->
            val sorted = posts.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            UiState.Success(sorted)
        }
        .catch { error ->
            val fsErr = unwrapFirestoreError(error)
            if (fsErr == null && error is CancellationException) throw error
            emit(UiState.Error((fsErr ?: error).message ?: "Gagal memuat beranda"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val bookmarks: StateFlow<List<Bookmark>> = feedRepo.observeBookmarks(currentUserId)
        .safeCatchList("bookmarks")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val followingEdges: StateFlow<List<FollowEdge>> = feedRepo.observeFollowing(currentUserId)
        .safeCatchList("following")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val chats: StateFlow<List<ChatThread>> = chatAdminRepo.observeChats(currentUserId)
        .map { list -> list.sortedByDescending { it.lastMessageAt ?: it.createdAt ?: Timestamp(0, 0) } }
        .safeCatchList("chats")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val notifications: StateFlow<List<NotificationItem>> = chatAdminRepo.observeNotifications(currentUserId)
        .map { list -> list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) } }
        .safeCatchList("notifications")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val trendingTopics: StateFlow<List<TrendingTopic>> = feedRepo.observeTrendingTopics()
        .map { list ->
            list.sortedWith(
                compareByDescending<TrendingTopic> { it.pinnedByOwner }
                    .thenByDescending { it.postsCount }
            )
        }
        .safeCatchList("trending")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val customBadges: StateFlow<List<CustomBadge>> = chatAdminRepo.observeCustomBadges()
        .safeCatchList("customBadges")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val isSuperOwnerFlow: Flow<Boolean> = currentProfileState.map {
        (it as? UiState.Success)?.data?.superOwner == true
    }

    val ownerAllUsers: StateFlow<List<UserProfile>> = isSuperOwnerFlow
        .flatMapLatest { isOwner -> if (isOwner) authRepo.observeAllUsersForOwner() else flowOf(emptyList()) }
        .safeCatchList("ownerAllUsers")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val ownerReports: StateFlow<List<ReportItem>> = isSuperOwnerFlow
        .flatMapLatest { isOwner ->
            if (isOwner) chatAdminRepo.observeReportsForOwner().map { list ->
                list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            } else flowOf(emptyList())
        }
        .safeCatchList("ownerReports")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val ownerAdminLogs: StateFlow<List<AdminLog>> = isSuperOwnerFlow
        .flatMapLatest { isOwner ->
            if (isOwner) chatAdminRepo.observeAdminLogs().map { list ->
                list.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            } else flowOf(emptyList())
        }
        .safeCatchList("ownerAdminLogs")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun clearMessage() {
        _actionMessage.value = null
    }

    fun showMessage(msg: String) {
        _actionMessage.value = msg
    }

    fun observeComments(postId: String): Flow<List<Comment>> =
        feedRepo.observeComments(postId)
            .map { it.sortedBy { c -> c.createdAt ?: Timestamp(0, 0) } }
            .safeCatchList("comments_$postId")

    fun observeFollowers(userId: String): Flow<List<FollowEdge>> =
        feedRepo.observeFollowers(userId).safeCatchList("followers_$userId")

    fun observeFollowing(userId: String): Flow<List<FollowEdge>> =
        feedRepo.observeFollowing(userId).safeCatchList("following_$userId")

    fun observeMessages(chatId: String): Flow<List<ChatMessage>> =
        chatAdminRepo.observeMessages(chatId, currentUserId)
            .map { it.sortedBy { m -> m.createdAt ?: Timestamp(0, 0) } }
            .safeCatchList("messages_$chatId")

    fun createProfile(
        username: String,
        displayName: String,
        bio: String,
        avatarUrl: String,
        email: String
    ) = launchAction("Profil VYRO berhasil dibuat!") {
        authRepo.createInitialProfile(username, displayName, bio, avatarUrl, email)
    }

    fun claimSuperOwner(
        passcode: String,
        bio: String,
        avatarUrl: String,
        email: String
    ) = launchAction("Akun Super Owner VYRO OFFICIAL aktif!") {
        val res = authRepo.claimInitialSuperOwner(passcode, bio, avatarUrl, email)
        if (res.isSuccess) _ownerDashboardUnlocked.value = true
        res
    }

    fun verifyOwnerPasscode(passcode: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = authRepo.verifyOwnerPasscode(passcode)
            _isBusy.value = false
            res.onSuccess { valid ->
                if (valid) _ownerDashboardUnlocked.value = true
                else _actionMessage.value = "Password Super Owner salah"
                onResult(valid)
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Gagal memverifikasi password"
                onResult(false)
            }
        }
    }

    fun changeOwnerPasscode(currentPasscode: String, newPasscode: String, onSuccess: () -> Unit) {
        launchAction("Password Super Owner berhasil diperbarui") {
            val res = authRepo.changeOwnerPasscode(currentPasscode, newPasscode)
            if (res.isSuccess) onSuccess()
            res
        }
    }

    fun updateProfile(
        current: UserProfile,
        displayName: String,
        username: String,
        bio: String,
        avatarUrl: String,
        privateAccount: Boolean,
        onDone: () -> Unit = {}
    ) = launchAction("Profil diperbarui") {
        val res = authRepo.updateProfile(current, displayName, username, bio, avatarUrl, privateAccount)
        if (res.isSuccess) onDone()
        res
    }

    fun updatePrivateSettings(
        email: String,
        notifyLikes: Boolean,
        notifyComments: Boolean,
        notifyFollows: Boolean,
        notifyMessages: Boolean,
        notifySystem: Boolean
    ) = launchAction("Pengaturan disimpan") {
        authRepo.updatePrivateSettings(email, notifyLikes, notifyComments, notifyFollows, notifyMessages, notifySystem)
    }

    fun toggleBlockUser(targetUserId: String) {
        val currentBlocked = privateInfo.value?.blockedUserIds ?: emptyList()
        val wasBlocked = targetUserId in currentBlocked
        launchAction(if (wasBlocked) "Blokir pengguna dibuka" else "Pengguna diblokir") {
            authRepo.toggleBlockUser(targetUserId, currentBlocked)
        }
    }

    fun createPost(
        author: UserProfile,
        mediaType: String,
        caption: String,
        mediaUrls: List<String>,
        videoThumbnailUrl: String = "",
        visibility: String = "PUBLIC",
        onCreated: () -> Unit = {}
    ) = launchAction("Postingan berhasil diterbitkan!") {
        val res = feedRepo.createPost(
            author = author,
            mediaType = mediaType,
            caption = caption,
            mediaUrls = mediaUrls,
            videoThumbnailUrl = videoThumbnailUrl,
            visibility = visibility,
            allUsers = activeUsers.value
        )
        if (res.isSuccess) onCreated()
        res.map { }
    }

    fun refreshLikeState(postId: String) {
        viewModelScope.launch {
            val liked = feedRepo.isPostLikedByUser(postId, currentUserId)
            _likedPostIds.value = if (liked) _likedPostIds.value + postId else _likedPostIds.value - postId
        }
    }

    fun toggleLike(post: Post, actor: UserProfile) {
        viewModelScope.launch {
            val res = feedRepo.toggleLike(post, actor)
            res.onSuccess { nowLiked ->
                _likedPostIds.value = if (nowLiked) _likedPostIds.value + post.id else _likedPostIds.value - post.id
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Gagal menyukai postingan"
            }
        }
    }

    fun addComment(post: Post, actor: UserProfile, text: String, onDone: () -> Unit = {}) {
        launchAction("Komentar terkirim") {
            val res = feedRepo.addComment(post, actor, text)
            if (res.isSuccess) onDone()
            res
        }
    }

    fun repost(post: Post, actor: UserProfile) {
        launchAction("Berhasil direpost ke beranda Anda!") {
            feedRepo.repost(post, actor)
        }
    }

    fun incrementViews(postId: String) {
        viewModelScope.launch { feedRepo.incrementViews(postId) }
    }

    fun toggleBookmark(postId: String) {
        val isBookmarked = bookmarks.value.any { it.postId == postId }
        launchAction(if (isBookmarked) "Dihapus dari bookmark" else "Disimpan ke bookmark") {
            feedRepo.toggleBookmark(postId, isBookmarked).map { }
        }
    }

    fun toggleFollow(actor: UserProfile, target: UserProfile) {
        val isFollowing = followingEdges.value.any { it.peerId == target.userId }
        launchAction(if (isFollowing) "Berhenti mengikuti @${target.username}" else "Mengikuti @${target.username}") {
            feedRepo.toggleFollow(actor, target, isFollowing).map { }
        }
    }

    fun deleteOwnPost(postId: String) {
        launchAction("Postingan dihapus") { feedRepo.deleteOwnPost(postId) }
    }

    fun sendMessage(
        sender: UserProfile,
        recipient: UserProfile,
        text: String,
        mediaType: String = "TEXT",
        mediaUrl: String = "",
        onSent: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = chatAdminRepo.sendMessage(sender, recipient, text, mediaType, mediaUrl)
            res.onSuccess { onSent() }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Gagal mengirim pesan" }
        }
    }

    fun markMessagesRead(chatId: String, messages: List<ChatMessage>) {
        viewModelScope.launch { chatAdminRepo.markMessagesRead(chatId, messages, currentUserId) }
    }

    fun markNotificationRead(notifId: String) {
        viewModelScope.launch { chatAdminRepo.markNotificationRead(currentUserId, notifId) }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            chatAdminRepo.markAllNotificationsRead(currentUserId, notifications.value)
        }
    }

    fun submitReport(reporter: UserProfile, targetType: String, targetId: String, targetSummary: String, reason: String) {
        launchAction("Laporan berhasil dikirim untuk ditinjau Super Owner") {
            chatAdminRepo.submitReport(reporter, targetType, targetId, targetSummary, reason)
        }
    }

    fun ownerUpdateUserPrivileges(
        owner: UserProfile,
        target: UserProfile,
        verifiedBlue: Boolean = target.verifiedBlue,
        vipBadge: Boolean = target.vipBadge,
        starBadge: Boolean = target.starBadge,
        customBadges: List<String> = target.customBadges,
        banned: Boolean = target.banned,
        restricted: Boolean = target.restricted,
        warningDelta: Long = 0L,
        actionLabel: String,
        details: String
    ) {
        launchAction("Pembaruan akun @${target.username} diterapkan") {
            chatAdminRepo.ownerUpdateUserPrivileges(
                owner, target, verifiedBlue, vipBadge, starBadge, customBadges,
                banned, restricted, warningDelta, actionLabel, details
            )
        }
    }

    fun ownerCreateCustomBadge(owner: UserProfile, name: String, colorHex: String, shape: String) {
        launchAction("Custom badge '$name' dibuat") {
            chatAdminRepo.ownerCreateCustomBadge(owner, name, colorHex, shape)
        }
    }

    fun ownerDeleteCustomBadge(owner: UserProfile, badge: CustomBadge) {
        launchAction("Custom badge dihapus") { chatAdminRepo.ownerDeleteCustomBadge(owner, badge) }
    }

    fun ownerDeletePost(owner: UserProfile, postId: String, reason: String) {
        launchAction("Konten dihapus oleh Super Owner") { chatAdminRepo.ownerDeletePost(owner, postId, reason) }
    }

    fun ownerResolveReport(owner: UserProfile, report: ReportItem, status: String, actionTaken: String) {
        launchAction("Laporan ditandai $status") { chatAdminRepo.ownerResolveReport(owner, report, status, actionTaken) }
    }

    fun ownerToggleTrendingPin(owner: UserProfile, tag: String, currentlyPinned: Boolean, count: Long) {
        launchAction("Hashtag #$tag diperbarui") {
            chatAdminRepo.ownerToggleTrendingPin(owner, tag, currentlyPinned, count)
        }
    }

    fun ownerBroadcastAnnouncement(owner: UserProfile, title: String, message: String) {
        launchAction("Pengumuman dikirim ke seluruh pengguna") {
            chatAdminRepo.ownerBroadcastAnnouncement(owner, ownerAllUsers.value, title, message)
        }
    }

    fun deterministicChatId(uidA: String, uidB: String): String =
        chatAdminRepo.deterministicChatId(uidA, uidB)

    private fun launchAction(successMsg: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = block()
            _isBusy.value = false
            res.onSuccess { _actionMessage.value = successMsg }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Terjadi kesalahan" }
        }
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()

    private fun <T> Flow<List<T>>.safeCatchList(tag: String): Flow<List<T>> = catch { error ->
        val fsErr = unwrapFirestoreError(error)
        if (fsErr == null && error is CancellationException) throw error
        Log.w("MainViewModel", "Stream error in $tag", fsErr ?: error)
        emit(emptyList())
    }

    private fun <T> Flow<T?>.safeCatchNull(tag: String): Flow<T?> = catch { error ->
        val fsErr = unwrapFirestoreError(error)
        if (fsErr == null && error is CancellationException) throw error
        Log.w("MainViewModel", "Stream error in $tag", fsErr ?: error)
        emit(null)
    }
}
