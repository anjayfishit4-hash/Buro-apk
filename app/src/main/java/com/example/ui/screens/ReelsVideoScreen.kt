package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.Post
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.UserAvatar
import com.example.ui.components.UserBadgesRow
import com.example.ui.components.VyroVideoPlayer
import com.example.ui.components.sharePostExternally
import com.example.ui.theme.VyroCrimson
import com.example.ui.theme.VyroNeonPurple
import com.example.ui.theme.VyroNeonPurpleBright
import com.example.ui.viewmodel.MainViewModel
import com.example.util.MediaHelper

@Composable
fun ReelsVideoScreen(
    viewModel: MainViewModel,
    currentUser: UserProfile,
    initialPostId: String?,
    onBack: () -> Unit,
    onCreateVideo: () -> Unit,
    onOpenProfile: (String) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val postsState by viewModel.postsState.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedPostIds.collectAsStateWithLifecycle()
    val followingEdges by viewModel.followingEdges.collectAsStateWithLifecycle()
    val allUsers by viewModel.activeUsers.collectAsStateWithLifecycle()

    var commentPost by remember { mutableStateOf<Post?>(null) }

    val videos = remember(postsState) {
        (postsState as? UiState.Success)?.data?.filter { it.mediaType == "VIDEO" } ?: emptyList()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (videos.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.VideoLibrary,
                    contentDescription = null,
                    tint = VyroNeonPurpleBright,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(Modifier.height(14.dp))
                Text("Belum ada VYRO Video", style = MaterialTheme.typography.titleLarge, color = Color.White)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Unggah video pendek pertama Anda dari galeri sekarang.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFBDB3D6)
                )
                Spacer(Modifier.height(20.dp))
                Button(onClick = onCreateVideo) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Upload Video")
                }
            }
        } else {
            val startIndex = remember(videos, initialPostId) {
                videos.indexOfFirst { it.id == initialPostId }.coerceAtLeast(0)
            }
            val pagerState = rememberPagerState(initialPage = startIndex, pageCount = { videos.size })

            VerticalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                val videoPost = videos[page]
                val isActive = pagerState.currentPage == page
                val isLiked = videoPost.id in likedIds
                val isFollowing = followingEdges.any { it.peerId == videoPost.authorId }
                val authorObj = allUsers.firstOrNull { it.userId == videoPost.authorId }

                LaunchedEffect(videoPost.id, isActive) {
                    if (isActive) {
                        viewModel.refreshLikeState(videoPost.id)
                        viewModel.incrementViews(videoPost.id)
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    VyroVideoPlayer(
                        videoUri = videoPost.mediaUrls.firstOrNull().orEmpty(),
                        thumbnailUrl = videoPost.videoThumbnailUrl,
                        isActive = isActive,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Bottom gradient overlay
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .align(Alignment.BottomCenter)
                            .background(
                                Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)))
                            )
                    )

                    // Right action rail
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .navigationBarsPadding()
                            .padding(end = 14.dp, bottom = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(onClick = { viewModel.toggleLike(videoPost, currentUser) }) {
                                Icon(
                                    imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = "Suka video",
                                    tint = if (isLiked) VyroCrimson else Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Text(MediaHelper.formatCompactCount(videoPost.likesCount), color = Color.White, style = MaterialTheme.typography.labelSmall)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(onClick = { commentPost = videoPost }) {
                                Icon(
                                    imageVector = Icons.Filled.ChatBubbleOutline,
                                    contentDescription = "Komentar video",
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Text(MediaHelper.formatCompactCount(videoPost.commentsCount), color = Color.White, style = MaterialTheme.typography.labelSmall)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(onClick = { sharePostExternally(context, videoPost) }) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = "Bagikan video",
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Text("Bagikan", color = Color.White, style = MaterialTheme.typography.labelSmall)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Filled.Visibility,
                                contentDescription = "Views",
                                tint = Color(0xFFD0C7E6),
                                modifier = Modifier.size(22.dp)
                            )
                            Text(MediaHelper.formatCompactCount(videoPost.viewsCount), color = Color(0xFFD0C7E6), style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    // Bottom left creator & caption
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .navigationBarsPadding()
                            .padding(start = 16.dp, end = 84.dp, bottom = 24.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            UserAvatar(
                                avatarUrl = videoPost.authorAvatarUrl,
                                displayName = videoPost.authorDisplayName,
                                size = 40.dp,
                                hasNeonRing = true,
                                onClick = { onOpenProfile(videoPost.authorId) }
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.clickable { onOpenProfile(videoPost.authorId) }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "@${videoPost.authorUsername}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White
                                    )
                                    UserBadgesRow(
                                        verifiedBlue = videoPost.authorVerifiedBlue,
                                        vipBadge = videoPost.authorVipBadge,
                                        starBadge = videoPost.authorStarBadge,
                                        ownerBadge = videoPost.authorOwnerBadge,
                                        customBadges = videoPost.authorCustomBadges,
                                        compact = true
                                    )
                                }
                            }
                            if (videoPost.authorId != currentUser.userId && authorObj != null) {
                                Spacer(Modifier.width(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isFollowing) Color.White.copy(alpha = 0.2f) else VyroNeonPurple,
                                    modifier = Modifier.clickable { viewModel.toggleFollow(currentUser, authorObj) }
                                ) {
                                    Text(
                                        text = if (isFollowing) "Mengikuti" else "Ikuti",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                        if (videoPost.caption.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = videoPost.caption,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                maxLines = 3
                            )
                        }
                    }
                }
            }
        }

        // Top Bar overlay
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Color.White)
            }
            Text("VYRO Reels", style = MaterialTheme.typography.titleLarge, color = Color.White, modifier = Modifier.weight(1f))
            IconButton(onClick = onCreateVideo) {
                Icon(Icons.Filled.Add, contentDescription = "Upload video baru", tint = VyroNeonPurpleBright)
            }
        }
    }

    commentPost?.let { post ->
        CommentsBottomSheet(
            viewModel = viewModel,
            post = post,
            currentUser = currentUser,
            onAuthorClick = { uid ->
                commentPost = null
                onOpenProfile(uid)
            },
            onDismiss = { commentPost = null }
        )
    }
}
