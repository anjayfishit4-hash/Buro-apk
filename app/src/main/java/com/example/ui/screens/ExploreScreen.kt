package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.Post
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.PostCard
import com.example.ui.components.UserAvatar
import com.example.ui.components.UserBadgesRow
import com.example.ui.components.sharePostExternally
import com.example.ui.theme.VyroNeonPurple
import com.example.ui.theme.VyroNeonPurpleBright
import com.example.ui.theme.VyroObsidianCard
import com.example.ui.viewmodel.MainViewModel
import com.example.util.MediaHelper

@Composable
fun ExploreScreen(
    viewModel: MainViewModel,
    currentUser: UserProfile,
    blockedIds: List<String>,
    initialTag: String?,
    onOpenProfile: (String) -> Unit,
    onOpenReels: (String?) -> Unit
) {
    val context = LocalContext.current
    val users by viewModel.activeUsers.collectAsStateWithLifecycle()
    val postsState by viewModel.postsState.collectAsStateWithLifecycle()
    val trendingTopics by viewModel.trendingTopics.collectAsStateWithLifecycle()
    val followingEdges by viewModel.followingEdges.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedPostIds.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()

    var query by remember(initialTag) { mutableStateOf(initialTag?.let { "#$it" } ?: "") }
    var activeCommentPost by remember { mutableStateOf<Post?>(null) }
    var reportTargetPost by remember { mutableStateOf<Post?>(null) }

    val allPosts = remember(postsState, blockedIds) {
        ((postsState as? UiState.Success)?.data ?: emptyList()).filter { it.authorId !in blockedIds }
    }

    val cleanQuery = query.trim().lowercase()
    val matchedUsers = remember(users, cleanQuery, blockedIds) {
        users.filter { u ->
            u.userId != currentUser.userId && u.userId !in blockedIds && (
                cleanQuery.isBlank() ||
                    u.username.lowercase().contains(cleanQuery.removePrefix("@")) ||
                    u.displayName.lowercase().contains(cleanQuery)
                )
        }.sortedByDescending { (if (it.verifiedBlue) 50L else 0L) + it.followersCount }
    }

    val matchedPosts = remember(allPosts, cleanQuery) {
        if (cleanQuery.isBlank()) {
            allPosts.sortedByDescending { it.likesCount + it.viewsCount }
        } else if (cleanQuery.startsWith("#")) {
            val tag = cleanQuery.removePrefix("#")
            allPosts.filter { post ->
                post.hashtags.any { it.contains(tag) } || post.caption.lowercase().contains(cleanQuery)
            }
        } else {
            allPosts.filter { post ->
                post.caption.lowercase().contains(cleanQuery) ||
                    post.authorUsername.lowercase().contains(cleanQuery) ||
                    post.hashtags.any { it.contains(cleanQuery) }
            }
        }
    }

    val trendingVideos = remember(allPosts) {
        allPosts.filter { it.mediaType == "VIDEO" }
            .sortedByDescending { it.viewsCount + it.likesCount * 2 }
            .take(8)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Banner + Search Bar
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_vyro_hero_banner_1797144209162),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    alpha = 0.6f
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, MaterialTheme.colorScheme.background)
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text("Explore VYRO", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("Temukan kreator, topik hangat, dan video viral", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Cari @pengguna, #hashtag, atau postingan...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Bersihkan")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("explore_search_input")
            )
        }

        // Trending Topics
        if (trendingTopics.isNotEmpty()) {
            item {
                SectionHeader("Trending Topic", Icons.Filled.LocalFireDepartment)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(trendingTopics.take(12), key = { it.tag }) { topic ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (topic.pinnedByOwner) VyroNeonPurple else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier.clickable { query = "#${topic.tag}" }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (topic.pinnedByOwner) {
                                    Icon(
                                        imageVector = Icons.Filled.PushPin,
                                        contentDescription = "Disematkan Owner",
                                        tint = VyroNeonPurpleBright,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                }
                                Column {
                                    Text("#${topic.tag}", style = MaterialTheme.typography.titleSmall, color = VyroNeonPurpleBright)
                                    Text("${topic.postsCount} postingan", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Trending Videos
        if (trendingVideos.isNotEmpty() && cleanQuery.isBlank()) {
            item {
                SectionHeader("Trending Video", Icons.Filled.PlayArrow)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(trendingVideos, key = { it.id }) { vid ->
                        Box(
                            modifier = Modifier
                                .width(132.dp)
                                .height(190.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(VyroObsidianCard)
                                .clickable { onOpenReels(vid.id) }
                        ) {
                            if (vid.videoThumbnailUrl.isNotBlank()) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context).data(vid.videoThumbnailUrl).build(),
                                    contentDescription = vid.caption,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))))
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(10.dp)
                            ) {
                                Text("@${vid.authorUsername}", style = MaterialTheme.typography.labelSmall, color = Color.White, maxLines = 1)
                                Text("${MediaHelper.formatCompactCount(vid.viewsCount)} views", style = MaterialTheme.typography.labelSmall, color = VyroNeonPurpleBright)
                            }
                        }
                    }
                }
            }
        }

        // Recommended / Searched Users
        if (matchedUsers.isNotEmpty()) {
            item {
                SectionHeader(
                    if (cleanQuery.isBlank()) "Rekomendasi Kreator" else "Pengguna Ditemukan",
                    null
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(matchedUsers.take(15), key = { it.userId }) { person ->
                        val isFollowing = followingEdges.any { it.peerId == person.userId }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .width(168.dp)
                                .clickable { onOpenProfile(person.userId) }
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                UserAvatar(
                                    avatarUrl = person.avatarUrl,
                                    displayName = person.displayName,
                                    size = 54.dp,
                                    hasNeonRing = person.ownerBadge || person.vipBadge
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = person.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    UserBadgesRow(
                                        verifiedBlue = person.verifiedBlue,
                                        vipBadge = person.vipBadge,
                                        starBadge = person.starBadge,
                                        ownerBadge = person.ownerBadge,
                                        customBadges = emptyList(),
                                        compact = true
                                    )
                                }
                                Text(
                                    text = "@${person.username}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                                Spacer(Modifier.height(8.dp))
                                if (isFollowing) {
                                    OutlinedButton(
                                        onClick = { viewModel.toggleFollow(currentUser, person) },
                                        modifier = Modifier.fillMaxWidth().height(36.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp)
                                    ) {
                                        Text("Mengikuti", style = MaterialTheme.typography.labelSmall)
                                    }
                                } else {
                                    Button(
                                        onClick = { viewModel.toggleFollow(currentUser, person) },
                                        colors = ButtonDefaults.buttonColors(containerColor = VyroNeonPurple),
                                        modifier = Modifier.fillMaxWidth().height(36.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp)
                                    ) {
                                        Text("Ikuti", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Content Results
        item {
            SectionHeader(
                if (cleanQuery.isBlank()) "Rekomendasi Konten" else "Hasil Postingan (${matchedPosts.size})",
                null
            )
        }

        items(matchedPosts, key = { it.id }) { post ->
            PostCard(
                post = post,
                currentUserId = currentUser.userId,
                isLiked = post.id in likedIds,
                isBookmarked = bookmarks.any { it.postId == post.id },
                onAuthorClick = onOpenProfile,
                onLikeClick = { viewModel.toggleLike(post, currentUser) },
                onCommentClick = { activeCommentPost = post },
                onRepostClick = { viewModel.repost(post, currentUser) },
                onBookmarkClick = { viewModel.toggleBookmark(post.id) },
                onShareClick = { sharePostExternally(context, post) },
                onOpenVideo = { onOpenReels(post.id) },
                onReportClick = { reportTargetPost = post },
                onDeleteClick = { viewModel.deleteOwnPost(post.id) },
                onHashtagClick = { tag -> query = "#$tag" }
            )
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
                viewModel.submitReport(currentUser, "POST", post.id, post.caption, reason)
                reportTargetPost = null
            },
            onDismiss = { reportTargetPost = null }
        )
    }
}

@Composable
private fun SectionHeader(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector?) {
    Row(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = VyroNeonPurpleBright, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}
