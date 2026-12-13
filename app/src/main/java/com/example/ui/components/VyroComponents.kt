package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.VideoView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Hexagon
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.Post
import com.example.ui.theme.VyroCrimson
import com.example.ui.theme.VyroNeonPurple
import com.example.ui.theme.VyroNeonPurpleBright
import com.example.ui.theme.VyroNeonPurpleDeep
import com.example.ui.theme.VyroObsidianCard
import com.example.ui.theme.VyroStarPink
import com.example.ui.theme.VyroVerifiedBlue
import com.example.ui.theme.VyroVipGold
import com.example.util.MediaHelper

@Composable
fun VyroBrandMark(size: Dp = 32.dp) {
    Image(
        painter = painterResource(id = R.drawable.img_vyro_icon_fg_1797144208654),
        contentDescription = "Logo VYRO",
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .border(1.dp, VyroNeonPurple.copy(alpha = 0.6f), RoundedCornerShape(size * 0.28f)),
        contentScale = ContentScale.Crop
    )
}

@Composable
fun UserAvatar(
    avatarUrl: String,
    displayName: String,
    size: Dp = 44.dp,
    hasNeonRing: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val ringModifier = if (hasNeonRing) {
        Modifier.border(
            width = 2.dp,
            brush = Brush.linearGradient(listOf(VyroNeonPurple, VyroVerifiedBlue)),
            shape = CircleShape
        )
    } else {
        Modifier.border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
    }

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .then(ringModifier)
            .background(VyroObsidianCard)
            .let { if (onClick != null) it.clickable { onClick() } else it },
        contentAlignment = Alignment.Center
    ) {
        if (avatarUrl.isNotBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(context).data(avatarUrl).crossfade(true).build(),
                contentDescription = "Foto profil $displayName",
                modifier = Modifier.fillMaxSize().clip(CircleShape),
                contentScale = ContentScale.Crop
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.img_vyro_default_avatar_1797144208110),
                contentDescription = "Avatar $displayName",
                modifier = Modifier.fillMaxSize().clip(CircleShape),
                contentScale = ContentScale.Crop
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UserBadgesRow(
    verifiedBlue: Boolean,
    vipBadge: Boolean,
    starBadge: Boolean,
    ownerBadge: Boolean,
    customBadges: List<String>,
    compact: Boolean = false
) {
    if (!verifiedBlue && !vipBadge && !starBadge && !ownerBadge && customBadges.isEmpty()) return

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier.padding(start = 4.dp)
    ) {
        if (verifiedBlue) {
            Icon(
                imageVector = Icons.Filled.Verified,
                contentDescription = "Centang Biru",
                tint = VyroVerifiedBlue,
                modifier = Modifier.size(if (compact) 15.dp else 17.dp)
            )
        }
        if (ownerBadge) {
            BadgePill(
                label = "OWNER",
                color = VyroNeonPurple,
                icon = Icons.Filled.Shield,
                compact = compact
            )
        }
        if (vipBadge) {
            BadgePill(
                label = "VIP",
                color = VyroVipGold,
                icon = Icons.Filled.WorkspacePremium,
                compact = compact
            )
        }
        if (starBadge) {
            BadgePill(
                label = "STAR",
                color = VyroStarPink,
                icon = Icons.Filled.Star,
                compact = compact
            )
        }
        customBadges.take(if (compact) 2 else 5).forEach { token ->
            val parts = token.split("|")
            val name = parts.getOrNull(0).orEmpty()
            val color = parseHexColor(parts.getOrNull(1), VyroNeonPurpleBright)
            val shape = parts.getOrNull(2).orEmpty()
            val icon = when (shape) {
                "STAR" -> Icons.Filled.Star
                "DIAMOND" -> Icons.Filled.Diamond
                "CROWN" -> Icons.Filled.WorkspacePremium
                "HEX" -> Icons.Filled.Hexagon
                else -> Icons.Filled.Shield
            }
            if (name.isNotBlank()) {
                BadgePill(label = name, color = color, icon = icon, compact = compact)
            }
        }
    }
}

@Composable
private fun BadgePill(
    label: String,
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    compact: Boolean
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.16f),
        border = androidx.compose.foundation.BorderStroke(0.8.dp, color.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 5.dp else 7.dp, vertical = 1.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = color,
                modifier = Modifier.size(if (compact) 10.dp else 12.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compact) 9.sp else 10.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = color,
                maxLines = 1
            )
        }
    }
}

fun parseHexColor(hex: String?, fallback: Color): Color {
    if (hex.isNullOrBlank()) return fallback
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        fallback
    }
}

@Composable
fun PostCard(
    post: Post,
    currentUserId: String,
    isLiked: Boolean,
    isBookmarked: Boolean,
    onAuthorClick: (String) -> Unit,
    onLikeClick: () -> Unit,
    onCommentClick: () -> Unit,
    onRepostClick: () -> Unit,
    onBookmarkClick: () -> Unit,
    onShareClick: () -> Unit,
    onOpenVideo: () -> Unit,
    onReportClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onHashtagClick: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var showMenu by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("post_card_${post.id}"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            if (!post.repostAuthorUsername.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Repeat,
                        contentDescription = "Repost",
                        tint = VyroNeonPurpleBright,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Direpost dari @${post.repostAuthorUsername}",
                        style = MaterialTheme.typography.labelSmall,
                        color = VyroNeonPurpleBright
                    )
                }
            }

            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                UserAvatar(
                    avatarUrl = post.authorAvatarUrl,
                    displayName = post.authorDisplayName,
                    size = 42.dp,
                    hasNeonRing = post.authorOwnerBadge || post.authorVipBadge,
                    onClick = { onAuthorClick(post.authorId) }
                )
                Spacer(Modifier.width(10.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onAuthorClick(post.authorId) }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = post.authorDisplayName.ifBlank { post.authorUsername },
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        UserBadgesRow(
                            verifiedBlue = post.authorVerifiedBlue,
                            vipBadge = post.authorVipBadge,
                            starBadge = post.authorStarBadge,
                            ownerBadge = post.authorOwnerBadge,
                            customBadges = post.authorCustomBadges,
                            compact = true
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "@${post.authorUsername}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = " • ${MediaHelper.formatRelativeTime(post.createdAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "Opsi postingan",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        if (post.authorId == currentUserId) {
                            DropdownMenuItem(
                                text = { Text("Hapus Postingan", color = VyroCrimson) },
                                onClick = {
                                    showMenu = false
                                    onDeleteClick()
                                }
                            )
                        } else {
                            DropdownMenuItem(
                                text = { Text("Laporkan Postingan") },
                                leadingIcon = { Icon(Icons.Filled.Flag, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    onReportClick()
                                }
                            )
                        }
                    }
                }
            }

            // Caption with highlighted hashtags & mentions
            if (post.caption.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                HighlightedSocialText(
                    text = post.caption,
                    onTagClick = onHashtagClick
                )
            }

            // Media Attachments
            if (post.mediaType == "IMAGE" || post.mediaType == "MULTI_IMAGE") {
                if (post.mediaUrls.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    val pagerState = rememberPagerState(pageCount = { post.mediaUrls.size })
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.15f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(VyroObsidianCard)
                    ) {
                        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { idx ->
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(post.mediaUrls[idx])
                                    .crossfade(true)
                                    .build(),
                                contentDescription = "Foto postingan ${idx + 1}",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                        if (post.mediaUrls.size > 1) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.Black.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = "${pagerState.currentPage + 1}/${post.mediaUrls.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            } else if (post.mediaType == "VIDEO") {
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(VyroObsidianCard)
                        .clickable { onOpenVideo() },
                    contentAlignment = Alignment.Center
                ) {
                    if (post.videoThumbnailUrl.isNotBlank()) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(post.videoThumbnailUrl)
                                .crossfade(true)
                                .build(),
                            contentDescription = "Thumbnail video",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(listOf(VyroNeonPurpleDeep, VyroObsidianCard))
                                )
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = VyroNeonPurple.copy(alpha = 0.88f),
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Putar video",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = VyroNeonPurpleBright,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("VYRO REEL", style = MaterialTheme.typography.labelSmall, color = Color.White)
                        }
                    }
                }
            }

            // Action Bar
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ActionMetricButton(
                    icon = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    count = post.likesCount,
                    tint = if (isLiked) VyroCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                    contentDesc = "Suka",
                    onClick = onLikeClick
                )
                ActionMetricButton(
                    icon = Icons.Filled.ChatBubbleOutline,
                    count = post.commentsCount,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    contentDesc = "Komentar",
                    onClick = onCommentClick
                )
                ActionMetricButton(
                    icon = Icons.Filled.Repeat,
                    count = post.repostsCount,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    contentDesc = "Repost",
                    onClick = onRepostClick
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Visibility,
                        contentDescription = "Tayangan",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = MediaHelper.formatCompactCount(post.viewsCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(onClick = onBookmarkClick, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = "Bookmark",
                            tint = if (isBookmarked) VyroNeonPurple else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onShareClick, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Bagikan",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionMetricButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    count: Long,
    tint: Color,
    contentDesc: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = contentDesc, tint = tint, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(4.dp))
        Text(
            text = MediaHelper.formatCompactCount(count),
            style = MaterialTheme.typography.labelMedium,
            color = tint
        )
    }
}

@Composable
fun HighlightedSocialText(text: String, onTagClick: (String) -> Unit = {}) {
    val tokens = text.split(Regex("(?<=\\s)|(?=\\s)"))
    val annotated = buildAnnotatedString {
        tokens.forEach { part ->
            when {
                part.startsWith("#") && part.length > 1 -> {
                    withStyle(SpanStyle(color = VyroNeonPurpleBright, fontWeight = FontWeight.SemiBold)) {
                        append(part)
                    }
                }
                part.startsWith("@") && part.length > 1 -> {
                    withStyle(SpanStyle(color = VyroVerifiedBlue, fontWeight = FontWeight.SemiBold)) {
                        append(part)
                    }
                }
                else -> append(part)
            }
        }
    }
    Text(
        text = annotated,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.clickable(enabled = text.contains("#")) {
            val firstTag = MediaHelper.extractHashtags(text).firstOrNull()
            if (firstTag != null) onTagClick(firstTag)
        }
    )
}

@Composable
fun VyroVideoPlayer(
    videoUri: String,
    thumbnailUrl: String,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isPlaying by remember(videoUri, isActive) { mutableStateOf(isActive) }
    var isMuted by remember { mutableStateOf(false) }
    var hasError by remember(videoUri) { mutableStateOf(false) }
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }

    DisposableEffect(videoUri, isActive) {
        onDispose {
            try {
                videoViewRef?.stopPlayback()
            } catch (_: Exception) {
            }
        }
    }

    Box(
        modifier = modifier
            .background(Color.Black)
            .clickable {
                val vv = videoViewRef
                if (vv != null && !hasError) {
                    if (isPlaying) {
                        vv.pause()
                        isPlaying = false
                    } else {
                        vv.start()
                        isPlaying = true
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (videoUri.isNotBlank() && !hasError) {
            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        setVideoURI(Uri.parse(videoUri))
                        setOnPreparedListener { mp ->
                            mp.isLooping = true
                            val vol = if (isMuted) 0f else 1f
                            mp.setVolume(vol, vol)
                            if (isActive) {
                                start()
                                isPlaying = true
                            }
                        }
                        setOnErrorListener { _, _, _ ->
                            hasError = true
                            true
                        }
                        videoViewRef = this
                    }
                },
                update = { vv ->
                    if (!isActive && vv.isPlaying) {
                        vv.pause()
                        isPlaying = false
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else if (thumbnailUrl.isNotBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(context).data(thumbnailUrl).build(),
                contentDescription = "Pratinjau video",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }

        if (!isPlaying || hasError) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.6f),
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (hasError) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                        contentDescription = "Status video",
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
        }

        IconButton(
            onClick = { isMuted = !isMuted },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 48.dp, end = 12.dp)
        ) {
            Icon(
                imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = "Toggle suara",
                tint = Color.White
            )
        }
    }
}

fun sharePostExternally(context: Context, post: Post) {
    val shareText = buildString {
        append("${post.authorDisplayName} (@${post.authorUsername}) di VYRO:\n\n")
        if (post.caption.isNotBlank()) append("${post.caption}\n\n")
        append("Connect • Share • Discover on VYRO")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    context.startActivity(Intent.createChooser(intent, "Bagikan postingan VYRO"))
}
