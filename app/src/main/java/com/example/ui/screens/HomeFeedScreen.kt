package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.Bookmark
import com.example.model.Comment
import com.example.model.FollowEdge
import com.example.model.Post
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.PostCard
import com.example.ui.components.UserAvatar
import com.example.ui.components.UserBadgesRow
import com.example.ui.components.VyroBrandMark
import com.example.ui.components.sharePostExternally
import com.example.ui.theme.VyroCrimson
import com.example.ui.theme.VyroNeonPurple
import com.example.ui.theme.VyroNeonPurpleBright
import com.example.ui.viewmodel.MainViewModel
import com.example.util.MediaHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeFeedScreen(
    viewModel: MainViewModel,
    currentUser: UserProfile,
    blockedIds: List<String>,
    unreadMessagesCount: Int,
    onOpenReels: (String?) -> Unit,
    onOpenMessages: () -> Unit,
    onOpenProfile: (String) -> Unit,
    onOpenExploreTag: (String) -> Unit
) {
    val context = LocalContext.current
    val postsState by viewModel.postsState.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedPostIds.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val following by viewModel.followingEdges.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf("TERBARU") }
    var activeCommentPost by remember { mutableStateOf<Post?>(null) }
    var reportTargetPost by remember { mutableStateOf<Post?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VyroBrandMark(size = 34.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "VYRO",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Connect • Share • Discover",
                            style = MaterialTheme.typography.labelSmall,
                            color = VyroNeonPurpleBright
                        )
                    }
                    IconButton(
                        onClick = { onOpenReels(null) },
                        modifier = Modifier.testTag("home_reels_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayCircle,
                            contentDescription = "Video Pendek Reels",
                            tint = VyroNeonPurpleBright
                        )
                    }
                    IconButton(
                        onClick = onOpenMessages,
                        modifier = Modifier.testTag("home_messages_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadMessagesCount > 0) {
                                    Badge { Text("$unreadMessagesCount") }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Chat,
                                contentDescription = "Pesan Pribadi"
                            )
                        }
                    }
                }

                // Feed Filter Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "TERBARU" to "Terbaru",
                        "REKOMENDASI" to "Rekomendasi",
                        "MENGIKUTI" to "Mengikuti"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = selectedTab == key,
                            onClick = { selectedTab = key },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        if (currentUser.banned || currentUser.restricted) {
            Surface(
                color = VyroCrimson.copy(alpha = 0.16f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = VyroCrimson)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (currentUser.banned) {
                            "Akun Anda diblokir oleh VYRO Official. Anda tidak dapat memposting."
                        } else {
                            "Akun Anda sedang dibatasi sementara (${currentUser.warningCount} peringatan)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = VyroCrimson
                    )
                }
            }
        }

        when (val state = postsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = VyroNeonPurple)
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(state.message, color = VyroCrimson)
                }
            }
            is UiState.Success -> {
                val visiblePosts = remember(state.data, selectedTab, following, blockedIds) {
                    val unblocked = state.data.filter { it.authorId !in blockedIds }
                    when (selectedTab) {
                        "MENGIKUTI" -> {
                            val followingIds = following.map { it.peerId }.toSet() + currentUser.userId
                            unblocked.filter { it.authorId in followingIds }
                        }
                        "REKOMENDASI" -> {
                            unblocked.sortedByDescending {
                                (it.likesCount * 3) + (it.commentsCount * 4) + (it.repostsCount * 5) + it.viewsCount
                            }
                        }
                        else -> unblocked
                    }
                }

                if (visiblePosts.isEmpty()) {
                    EmptyFeedPlaceholder()
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        items(visiblePosts, key = { it.id }) { post ->
                            LaunchedEffect(post.id) {
                                viewModel.refreshLikeState(post.id)
                            }
                            PostCard(
                                post = post,
                                currentUserId = currentUser.userId,
                                isLiked = post.id in likedIds,
                                isBookmarked = bookmarks.any { it.postId == post.id },
                                onAuthorClick = onOpenProfile,
                                onLikeClick = { viewModel.toggleLike(post, currentUser) },
                                onCommentClick = {
                                    viewModel.incrementViews(post.id)
                                    activeCommentPost = post
                                },
                                onRepostClick = { viewModel.repost(post, currentUser) },
                                onBookmarkClick = { viewModel.toggleBookmark(post.id) },
                                onShareClick = { sharePostExternally(context, post) },
                                onOpenVideo = {
                                    viewModel.incrementViews(post.id)
                                    onOpenReels(post.id)
                                },
                                onReportClick = { reportTargetPost = post },
                                onDeleteClick = { viewModel.deleteOwnPost(post.id) },
                                onHashtagClick = onOpenExploreTag
                            )
                        }
                    }
                }
            }
        }
    }

    activeCommentPost?.let { post ->
        CommentsBottomSheet(
            viewModel = viewModel,
            post = post,
            currentUser = currentUser,
            onAuthorClick = { uid ->
                activeCommentPost = null
                onOpenProfile(uid)
            },
            onDismiss = { activeCommentPost = null }
        )
    }

    reportTargetPost?.let { post ->
        ReportDialog(
            title = "Laporkan Postingan @${post.authorUsername}",
            onSubmit = { reason ->
                viewModel.submitReport(
                    reporter = currentUser,
                    targetType = "POST",
                    targetId = post.id,
                    targetSummary = post.caption.ifBlank { post.mediaType },
                    reason = reason
                )
                reportTargetPost = null
            },
            onDismiss = { reportTargetPost = null }
        )
    }
}

@Composable
private fun EmptyFeedPlaceholder() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = CircleShape,
            color = VyroNeonPurple.copy(alpha = 0.14f),
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.DynamicFeed,
                    contentDescription = null,
                    tint = VyroNeonPurpleBright,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("Belum ada postingan di feed ini", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        Text(
            "Tekan tombol (+) di navigasi bawah untuk membuat postingan teks, foto, atau video pendek pertama Anda.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsBottomSheet(
    viewModel: MainViewModel,
    post: Post,
    currentUser: UserProfile,
    onAuthorClick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val comments by viewModel.observeComments(post.id).collectAsStateWithLifecycle(initialValue = emptyList())
    var commentText by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Komentar (${comments.size})",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(10.dp))

            if (comments.isEmpty()) {
                Text(
                    text = "Belum ada komentar. Mulai diskusi sekarang!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 20.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(comments, key = { it.id }) { comment ->
                        CommentRow(comment = comment, onAuthorClick = onAuthorClick)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = commentText,
                    onValueChange = { commentText = it.take(1000) },
                    placeholder = { Text("Tulis komentar...") },
                    modifier = Modifier.weight(1f),
                    maxLines = 3
                )
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (commentText.isNotBlank()) {
                            viewModel.addComment(post, currentUser, commentText) {
                                commentText = ""
                            }
                        }
                    },
                    enabled = commentText.isNotBlank()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Kirim komentar",
                        tint = VyroNeonPurple
                    )
                }
            }
        }
    }
}

@Composable
private fun CommentRow(comment: Comment, onAuthorClick: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onAuthorClick(comment.authorId) },
        verticalAlignment = Alignment.Top
    ) {
        UserAvatar(
            avatarUrl = comment.authorAvatarUrl,
            displayName = comment.authorDisplayName,
            size = 34.dp
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "@${comment.authorUsername}",
                    style = MaterialTheme.typography.labelLarge
                )
                UserBadgesRow(
                    verifiedBlue = comment.authorVerifiedBlue,
                    vipBadge = comment.authorVipBadge,
                    starBadge = comment.authorStarBadge,
                    ownerBadge = comment.authorOwnerBadge,
                    customBadges = comment.authorCustomBadges,
                    compact = true
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = MediaHelper.formatRelativeTime(comment.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(text = comment.text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun ReportDialog(
    title: String,
    onSubmit: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column {
                Text(
                    "Jelaskan pelanggaran (spam, ujaran kebencian, penipuan, dll):",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(500) },
                    placeholder = { Text("Tulis alasan laporan...") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (reason.trim().length >= 3) onSubmit(reason) },
                enabled = reason.trim().length >= 3
            ) {
                Text("Kirim Laporan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
