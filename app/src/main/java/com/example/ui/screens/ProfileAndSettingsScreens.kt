package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.FollowEdge
import com.example.model.Post
import com.example.model.ThemeModePreference
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.PostCard
import com.example.ui.components.UserAvatar
import com.example.ui.components.UserBadgesRow
import com.example.ui.components.sharePostExternally
import com.example.ui.theme.VyroCrimson
import com.example.ui.theme.VyroNeonPurple
import com.example.ui.theme.VyroNeonPurpleBright
import com.example.ui.viewmodel.MainViewModel
import com.example.util.MediaHelper
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    viewModel: MainViewModel,
    currentUser: UserProfile,
    targetUserId: String,
    isSecondaryRoute: Boolean,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenOwnerDashboard: () -> Unit,
    onOpenChat: (String) -> Unit,
    onOpenProfile: (String) -> Unit,
    onOpenReels: (String?) -> Unit
) {
    if (isSecondaryRoute) {
        BackHandler { onBack() }
    }

    val context = LocalContext.current
    val allUsers by viewModel.activeUsers.collectAsStateWithLifecycle()
    val postsState by viewModel.postsState.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedPostIds.collectAsStateWithLifecycle()
    val followingEdges by viewModel.followingEdges.collectAsStateWithLifecycle()

    val isOwnProfile = targetUserId == currentUser.userId
    val profileUser = remember(isOwnProfile, currentUser, allUsers, targetUserId) {
        if (isOwnProfile) currentUser
        else allUsers.firstOrNull { it.userId == targetUserId } ?: UserProfile(userId = targetUserId, username = "pengguna", displayName = "Pengguna VYRO")
    }

    val followersList by viewModel.observeFollowers(profileUser.userId).collectAsStateWithLifecycle(initialValue = emptyList())
    val followingList by viewModel.observeFollowing(profileUser.userId).collectAsStateWithLifecycle(initialValue = emptyList())

    var selectedTab by remember { mutableStateOf("POSTS") }
    var showFollowDialogTitle by remember { mutableStateOf<String?>(null) }
    var followDialogItems by remember { mutableStateOf<List<FollowEdge>>(emptyList()) }
    var activeCommentPost by remember { mutableStateOf<Post?>(null) }
    var showReportUser by remember { mutableStateOf(false) }

    val allPosts = (postsState as? UiState.Success)?.data ?: emptyList()
    val userPosts = remember(allPosts, profileUser.userId, selectedTab, bookmarks) {
        when (selectedTab) {
            "VIDEOS" -> allPosts.filter { it.authorId == profileUser.userId && it.mediaType == "VIDEO" }
            "BOOKMARKS" -> {
                val bookmarkedIds = bookmarks.map { it.postId }.toSet()
                allPosts.filter { it.id in bookmarkedIds }
            }
            else -> allPosts.filter { it.authorId == profileUser.userId }
        }
    }

    val isFollowing = followingEdges.any { it.peerId == profileUser.userId }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .let { if (isSecondaryRoute) it.statusBarsPadding().navigationBarsPadding() else it },
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Box(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                Image(
                    painter = painterResource(id = R.drawable.img_vyro_hero_banner_1797144209162),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    alpha = 0.7f
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, MaterialTheme.colorScheme.background)))
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (isSecondaryRoute) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Color.White)
                        }
                    } else {
                        Spacer(Modifier.width(8.dp))
                    }
                    Row {
                        if (isOwnProfile && currentUser.superOwner) {
                            IconButton(
                                onClick = onOpenOwnerDashboard,
                                modifier = Modifier.testTag("open_owner_dashboard_button")
                            ) {
                                Icon(Icons.Filled.AdminPanelSettings, contentDescription = "Dashboard Super Owner", tint = VyroNeonPurpleBright)
                            }
                        }
                        if (isOwnProfile) {
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("open_settings_button")
                            ) {
                                Icon(Icons.Filled.Settings, contentDescription = "Pengaturan", tint = Color.White)
                            }
                        } else {
                            IconButton(onClick = { showReportUser = true }) {
                                Icon(Icons.Filled.Flag, contentDescription = "Laporkan akun", tint = Color.White)
                            }
                        }
                    }
                }
            }

            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    UserAvatar(
                        avatarUrl = profileUser.avatarUrl,
                        displayName = profileUser.displayName,
                        size = 80.dp,
                        hasNeonRing = profileUser.ownerBadge || profileUser.vipBadge || profileUser.verifiedBlue
                    )
                    Spacer(Modifier.width(14.dp))
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ProfileStatItem("Post", profileUser.postsCount) {}
                        ProfileStatItem("Video", profileUser.videosCount) {}
                        ProfileStatItem("Pengikut", followersList.size.toLong().coerceAtLeast(profileUser.followersCount)) {
                            followDialogItems = followersList
                            showFollowDialogTitle = "Pengikut (${followersList.size})"
                        }
                        ProfileStatItem("Mengikuti", followingList.size.toLong().coerceAtLeast(profileUser.followingCount)) {
                            followDialogItems = followingList
                            showFollowDialogTitle = "Mengikuti (${followingList.size})"
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(profileUser.displayName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    UserBadgesRow(
                        verifiedBlue = profileUser.verifiedBlue,
                        vipBadge = profileUser.vipBadge,
                        starBadge = profileUser.starBadge,
                        ownerBadge = profileUser.ownerBadge,
                        customBadges = profileUser.customBadges
                    )
                }
                Text("@${profileUser.username}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (profileUser.bio.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(profileUser.bio, style = MaterialTheme.typography.bodyMedium)
                }

                Spacer(Modifier.height(14.dp))
                if (isOwnProfile) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onOpenSettings, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Edit & Pengaturan")
                        }
                        if (currentUser.superOwner) {
                            Button(
                                onClick = onOpenOwnerDashboard,
                                colors = ButtonDefaults.buttonColors(containerColor = VyroNeonPurple),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Owner Panel")
                            }
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { viewModel.toggleFollow(currentUser, profileUser) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isFollowing) MaterialTheme.colorScheme.surfaceVariant else VyroNeonPurple
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isFollowing) "Mengikuti" else "Ikuti")
                        }
                        OutlinedButton(
                            onClick = { onOpenChat(profileUser.userId) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pesan")
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = selectedTab == "POSTS", onClick = { selectedTab = "POSTS" }, label = { Text("Postingan") })
                    FilterChip(selected = selectedTab == "VIDEOS", onClick = { selectedTab = "VIDEOS" }, label = { Text("Video") })
                    if (isOwnProfile) {
                        FilterChip(selected = selectedTab == "BOOKMARKS", onClick = { selectedTab = "BOOKMARKS" }, label = { Text("Tersimpan") })
                    }
                }
            }
        }

        if (userPosts.isEmpty()) {
            item {
                Text(
                    text = "Belum ada konten di tab ini.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(24.dp)
                )
            }
        } else {
            items(userPosts, key = { it.id }) { post ->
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
                    onReportClick = {},
                    onDeleteClick = { viewModel.deleteOwnPost(post.id) }
                )
            }
        }
    }

    showFollowDialogTitle?.let { title ->
        AlertDialog(
            onDismissRequest = { showFollowDialogTitle = null },
            title = { Text(title) },
            text = {
                if (followDialogItems.isEmpty()) {
                    Text("Belum ada daftar pengguna.")
                } else {
                    LazyColumn(modifier = Modifier.height(260.dp)) {
                        items(followDialogItems, key = { it.peerId }) { edge ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showFollowDialogTitle = null
                                        onOpenProfile(edge.peerId)
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UserAvatar(avatarUrl = edge.peerAvatarUrl, displayName = edge.peerDisplayName, size = 36.dp)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(edge.peerDisplayName, style = MaterialTheme.typography.titleSmall)
                                    Text("@${edge.peerUsername}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFollowDialogTitle = null }) { Text("Tutup") }
            }
        )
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

    if (showReportUser) {
        ReportDialog(
            title = "Laporkan Akun @${profileUser.username}",
            onSubmit = { reason ->
                viewModel.submitReport(currentUser, "USER", profileUser.userId, "@${profileUser.username}", reason)
                showReportUser = false
            },
            onDismiss = { showReportUser = false }
        )
    }
}

@Composable
private fun ProfileStatItem(label: String, value: Long, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable { onClick() }
            .padding(4.dp)
    ) {
        Text(MediaHelper.formatCompactCount(value), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    currentUser: UserProfile,
    currentThemeMode: ThemeModePreference,
    onChangeThemeMode: (ThemeModePreference) -> Unit,
    onBack: () -> Unit,
    onSignOut: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val privateInfo by viewModel.privateInfo.collectAsStateWithLifecycle()
    val allUsers by viewModel.activeUsers.collectAsStateWithLifecycle()

    var displayName by remember(currentUser.displayName) { mutableStateOf(currentUser.displayName) }
    var username by remember(currentUser.username) { mutableStateOf(currentUser.username) }
    var bio by remember(currentUser.bio) { mutableStateOf(currentUser.bio) }
    var avatarUrl by remember(currentUser.avatarUrl) { mutableStateOf(currentUser.avatarUrl) }
    var privateAccount by remember(currentUser.privateAccount) { mutableStateOf(currentUser.privateAccount) }

    var email by remember(privateInfo?.email) { mutableStateOf(privateInfo?.email.orEmpty()) }
    var notifyLikes by remember(privateInfo?.notifyLikes) { mutableStateOf(privateInfo?.notifyLikes ?: true) }
    var notifyComments by remember(privateInfo?.notifyComments) { mutableStateOf(privateInfo?.notifyComments ?: true) }
    var notifyFollows by remember(privateInfo?.notifyFollows) { mutableStateOf(privateInfo?.notifyFollows ?: true) }
    var notifyMessages by remember(privateInfo?.notifyMessages) { mutableStateOf(privateInfo?.notifyMessages ?: true) }
    var notifySystem by remember(privateInfo?.notifySystem) { mutableStateOf(privateInfo?.notifySystem ?: true) }

    var currentOwnerPass by remember { mutableStateOf("") }
    var newOwnerPass by remember { mutableStateOf("") }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val compressed = MediaHelper.compressImageUriToDataUrl(context, uri, maxDimension = 420)
                if (compressed != null) avatarUrl = compressed
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
            Text("Pengaturan VYRO", style = MaterialTheme.typography.titleLarge)
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Text("Edit Profil", style = MaterialTheme.typography.titleMedium, color = VyroNeonPurpleBright)
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                UserAvatar(
                    avatarUrl = avatarUrl,
                    displayName = displayName,
                    size = 64.dp,
                    onClick = {
                        avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                )
                Spacer(Modifier.width(12.dp))
                OutlinedButton(onClick = {
                    avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) {
                    Text("Ubah Foto Profil")
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(value = displayName, onValueChange = { displayName = it.take(50) }, label = { Text("Nama Tampilan") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = username,
                onValueChange = { username = it.lowercase().filter { ch -> ch.isLetterOrDigit() || ch == '_' || ch == '.' }.take(30) },
                label = { Text("Username") },
                enabled = !currentUser.superOwner,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = bio, onValueChange = { bio = it.take(250) }, label = { Text("Bio") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("Akun Privat", modifier = Modifier.weight(1f))
                Switch(checked = privateAccount, onCheckedChange = { privateAccount = it })
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    viewModel.updateProfile(currentUser, displayName, username, bio, avatarUrl, privateAccount)
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Simpan Profil") }

            HorizontalDivider(modifier = Modifier.padding(vertical = 18.dp))

            Text("Tampilan Tema", style = MaterialTheme.typography.titleMedium, color = VyroNeonPurpleBright)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = currentThemeMode == ThemeModePreference.DARK, onClick = { onChangeThemeMode(ThemeModePreference.DARK) }, label = { Text("Dark Mode") })
                FilterChip(selected = currentThemeMode == ThemeModePreference.LIGHT, onClick = { onChangeThemeMode(ThemeModePreference.LIGHT) }, label = { Text("Light Mode") })
                FilterChip(selected = currentThemeMode == ThemeModePreference.SYSTEM, onClick = { onChangeThemeMode(ThemeModePreference.SYSTEM) }, label = { Text("Sistem") })
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 18.dp))

            Text("Email & Pengaturan Notifikasi", style = MaterialTheme.typography.titleMedium, color = VyroNeonPurpleBright)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = email, onValueChange = { email = it.take(200) }, label = { Text("Email Kontak Akun") }, modifier = Modifier.fillMaxWidth())
            ToggleRow("Notifikasi Suka", notifyLikes) { notifyLikes = it }
            ToggleRow("Notifikasi Komentar", notifyComments) { notifyComments = it }
            ToggleRow("Notifikasi Pengikut Baru", notifyFollows) { notifyFollows = it }
            ToggleRow("Notifikasi Pesan Baru", notifyMessages) { notifyMessages = it }
            ToggleRow("Pengumuman & Badge", notifySystem) { notifySystem = it }
            Button(
                onClick = {
                    viewModel.updatePrivateSettings(email, notifyLikes, notifyComments, notifyFollows, notifyMessages, notifySystem)
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Simpan Preferensi") }

            if (currentUser.superOwner) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 18.dp))
                Text("Keamanan Super Owner", style = MaterialTheme.typography.titleMedium, color = VyroNeonPurpleBright)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = currentOwnerPass,
                    onValueChange = { currentOwnerPass = it },
                    label = { Text("Password Owner Saat Ini") },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = newOwnerPass,
                    onValueChange = { newOwnerPass = it },
                    label = { Text("Password Owner Baru (min 8 karakter)") },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        viewModel.changeOwnerPasscode(currentOwnerPass, newOwnerPass) {
                            currentOwnerPass = ""
                            newOwnerPass = ""
                        }
                    },
                    enabled = currentOwnerPass.isNotBlank() && newOwnerPass.length >= 8,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Ubah Password Owner") }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 18.dp))
            Text("Akun Diblokir", style = MaterialTheme.typography.titleMedium, color = VyroNeonPurpleBright)
            val blockedList = privateInfo?.blockedUserIds.orEmpty()
            if (blockedList.isEmpty()) {
                Text("Tidak ada akun yang diblokir.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 6.dp))
            } else {
                blockedList.forEach { bId ->
                    val bUser = allUsers.firstOrNull { it.userId == bId }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Block, contentDescription = null, tint = VyroCrimson, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(bUser?.let { "@${it.username}" } ?: bId, modifier = Modifier.weight(1f))
                        TextButton(onClick = { viewModel.toggleBlockUser(bId) }) { Text("Buka Blokir") }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onSignOut,
                colors = ButtonDefaults.buttonColors(containerColor = VyroCrimson),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("logout_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Keluar dari VYRO")
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
