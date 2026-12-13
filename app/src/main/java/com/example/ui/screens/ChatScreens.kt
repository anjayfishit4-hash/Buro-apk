package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.model.ChatMessage
import com.example.model.UserProfile
import com.example.ui.components.UserAvatar
import com.example.ui.components.UserBadgesRow
import com.example.ui.components.VyroVideoPlayer
import com.example.ui.theme.VyroCrimson
import com.example.ui.theme.VyroNeonPurple
import com.example.ui.theme.VyroNeonPurpleBright
import com.example.ui.theme.VyroVerifiedBlue
import com.example.ui.viewmodel.MainViewModel
import com.example.util.MediaHelper
import kotlinx.coroutines.launch

@Composable
fun ChatListScreen(
    viewModel: MainViewModel,
    currentUser: UserProfile,
    blockedIds: List<String>,
    onBack: () -> Unit,
    onOpenChat: (String) -> Unit
) {
    BackHandler { onBack() }

    val chats by viewModel.chats.collectAsStateWithLifecycle()
    val allUsers by viewModel.activeUsers.collectAsStateWithLifecycle()
    var search by remember { mutableStateOf("") }

    val availableUsers = remember(allUsers, search, blockedIds) {
        allUsers.filter { u ->
            u.userId != currentUser.userId && u.userId !in blockedIds && (
                search.isBlank() ||
                    u.username.contains(search.trim().lowercase()) ||
                    u.displayName.lowercase().contains(search.trim().lowercase())
                )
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
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
            Text("Pesan VYRO", style = MaterialTheme.typography.titleLarge)
        }

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Cari pengguna untuk chat...") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        )

        if (availableUsers.isNotEmpty()) {
            Text(
                text = "Mulai Percakapan",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(availableUsers.take(15), key = { it.userId }) { user ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(68.dp)
                            .clickable { onOpenChat(user.userId) }
                    ) {
                        UserAvatar(avatarUrl = user.avatarUrl, displayName = user.displayName, size = 50.dp)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "@${user.username}",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = "Percakapan Terbaru",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
        )

        val visibleChats = chats.filter { thread ->
            val peerId = if (thread.participantAId == currentUser.userId) thread.participantBId else thread.participantAId
            peerId !in blockedIds
        }

        if (visibleChats.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, tint = VyroNeonPurpleBright, modifier = Modifier.size(56.dp))
                Spacer(Modifier.height(10.dp))
                Text("Belum ada pesan", style = MaterialTheme.typography.titleMedium)
                Text("Pilih pengguna di atas untuk memulai percakapan pribadi.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(visibleChats, key = { it.id }) { thread ->
                    val isA = thread.participantAId == currentUser.userId
                    val peerId = if (isA) thread.participantBId else thread.participantAId
                    val peerName = if (isA) thread.participantBName else thread.participantAName
                    val peerAvatar = if (isA) thread.participantBAvatar else thread.participantAAvatar

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenChat(peerId) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UserAvatar(avatarUrl = peerAvatar, displayName = peerName, size = 48.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(peerName.ifBlank { "Pengguna VYRO" }, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = thread.lastMessageText.ifBlank { "Mulai mengobrol..." },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        Text(
                            text = MediaHelper.formatRelativeTime(thread.lastMessageAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ChatDetailScreen(
    viewModel: MainViewModel,
    currentUser: UserProfile,
    peerUserId: String,
    blockedIds: List<String>,
    onBack: () -> Unit,
    onOpenProfile: (String) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val allUsers by viewModel.activeUsers.collectAsStateWithLifecycle()
    val peer = remember(allUsers, peerUserId) {
        allUsers.firstOrNull { it.userId == peerUserId } ?: UserProfile(userId = peerUserId, username = "pengguna", displayName = "Pengguna VYRO")
    }
    val chatId = remember(currentUser.userId, peerUserId) {
        viewModel.deterministicChatId(currentUser.userId, peerUserId)
    }
    val messages by viewModel.observeMessages(chatId).collectAsStateWithLifecycle(initialValue = emptyList())

    var messageText by remember { mutableStateOf("") }
    var showMenu by remember { mutableStateOf(false) }
    var showReport by remember { mutableStateOf(false) }
    var playingVideoUri by remember { mutableStateOf<String?>(null) }

    val isBlocked = peerUserId in blockedIds

    LaunchedEffect(messages) {
        if (messages.isNotEmpty()) {
            viewModel.markMessagesRead(chatId, messages)
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val compressed = MediaHelper.compressImageUriToDataUrl(context, uri, maxDimension = 720)
                if (compressed != null) {
                    viewModel.sendMessage(currentUser, peer, "", mediaType = "IMAGE", mediaUrl = compressed)
                }
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val prepared = MediaHelper.prepareVideoFromUri(context, uri)
                if (prepared != null) {
                    viewModel.sendMessage(
                        currentUser,
                        peer,
                        prepared.localPlayableUri,
                        mediaType = "VIDEO",
                        mediaUrl = prepared.thumbnailDataUrl
                    )
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Header
        Surface(tonalElevation = 2.dp, color = MaterialTheme.colorScheme.surface) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenProfile(peer.userId) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    UserAvatar(avatarUrl = peer.avatarUrl, displayName = peer.displayName, size = 38.dp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(peer.displayName, style = MaterialTheme.typography.titleSmall)
                            UserBadgesRow(
                                verifiedBlue = peer.verifiedBlue,
                                vipBadge = peer.vipBadge,
                                starBadge = peer.starBadge,
                                ownerBadge = peer.ownerBadge,
                                customBadges = peer.customBadges,
                                compact = true
                            )
                        }
                        Text("@${peer.username}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Box {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Opsi chat")
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        DropdownMenuItem(
                            text = { Text(if (isBlocked) "Buka Blokir Pengguna" else "Blokir Pengguna", color = VyroCrimson) },
                            leadingIcon = { Icon(Icons.Filled.Block, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                viewModel.toggleBlockUser(peerUserId)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Laporkan Pengguna") },
                            leadingIcon = { Icon(Icons.Filled.Flag, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                showReport = true
                            }
                        )
                    }
                }
            }
        }

        // Messages
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                ChatBubble(
                    msg = msg,
                    isMe = msg.senderId == currentUser.userId,
                    onPlayVideo = { playingVideoUri = it }
                )
            }
        }

        // Input Bar
        if (isBlocked) {
            Surface(color = VyroCrimson.copy(alpha = 0.14f), modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Anda memblokir pengguna ini. Buka blokir untuk mengirim pesan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VyroCrimson,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            Surface(tonalElevation = 3.dp, color = MaterialTheme.colorScheme.surface) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Icon(Icons.Filled.Image, contentDescription = "Kirim foto", tint = VyroNeonPurpleBright)
                    }
                    IconButton(onClick = {
                        videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    }) {
                        Icon(Icons.Filled.VideoFile, contentDescription = "Kirim video", tint = VyroNeonPurpleBright)
                    }
                    OutlinedTextField(
                        value = messageText,
                        onValueChange = { messageText = it.take(2000) },
                        placeholder = { Text("Tulis pesan...") },
                        maxLines = 4,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(20.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    IconButton(
                        onClick = {
                            if (messageText.isNotBlank()) {
                                viewModel.sendMessage(currentUser, peer, messageText) {
                                    messageText = ""
                                }
                            }
                        },
                        enabled = messageText.isNotBlank()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Kirim pesan", tint = VyroNeonPurple)
                    }
                }
            }
        }
    }

    if (showReport) {
        ReportDialog(
            title = "Laporkan @${peer.username}",
            onSubmit = { reason ->
                viewModel.submitReport(currentUser, "USER", peer.userId, "@${peer.username}", reason)
                showReport = false
            },
            onDismiss = { showReport = false }
        )
    }

    playingVideoUri?.let { uri ->
        androidx.compose.ui.window.Dialog(onDismissRequest = { playingVideoUri = null }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(420.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.Black)
            ) {
                VyroVideoPlayer(videoUri = uri, thumbnailUrl = "", isActive = true, modifier = Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
private fun ChatBubble(msg: ChatMessage, isMe: Boolean, onPlayVideo: (String) -> Unit) {
    val context = LocalContext.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isMe) 18.dp else 4.dp,
                bottomEnd = if (isMe) 4.dp else 18.dp
            ),
            color = if (isMe) VyroNeonPurple else MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                if (msg.mediaType == "IMAGE" && msg.mediaUrl.isNotBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(msg.mediaUrl).build(),
                        contentDescription = "Foto pesan",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )
                } else if (msg.mediaType == "VIDEO") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black)
                            .clickable { if (msg.text.isNotBlank()) onPlayVideo(msg.text) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (msg.mediaUrl.isNotBlank()) {
                            AsyncImage(
                                model = ImageRequest.Builder(context).data(msg.mediaUrl).build(),
                                contentDescription = "Video pesan",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                        Icon(Icons.Filled.PlayArrow, contentDescription = "Putar", tint = Color.White, modifier = Modifier.size(44.dp))
                    }
                } else {
                    Text(
                        text = msg.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isMe) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = MediaHelper.formatRelativeTime(msg.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isMe) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isMe) {
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Filled.DoneAll,
                            contentDescription = msg.status,
                            tint = if (msg.status == "READ") VyroVerifiedBlue else Color.White.copy(alpha = 0.75f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}
