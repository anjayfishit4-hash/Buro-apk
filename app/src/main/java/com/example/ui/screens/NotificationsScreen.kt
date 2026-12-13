package com.example.ui.screens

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
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.NotificationItem
import com.example.ui.components.UserAvatar
import com.example.ui.theme.VyroCrimson
import com.example.ui.theme.VyroEmerald
import com.example.ui.theme.VyroNeonPurple
import com.example.ui.theme.VyroNeonPurpleBright
import com.example.ui.theme.VyroVerifiedBlue
import com.example.ui.theme.VyroVipGold
import com.example.ui.viewmodel.MainViewModel
import com.example.util.MediaHelper

@Composable
fun NotificationsScreen(
    viewModel: MainViewModel,
    onOpenProfile: (String) -> Unit,
    onOpenChat: (String) -> Unit
) {
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    var filter by remember { mutableStateOf("ALL") }

    val filtered = remember(notifications, filter) {
        when (filter) {
            "SOCIAL" -> notifications.filter { it.type in listOf("LIKE", "COMMENT", "FOLLOW", "REPOST", "MENTION") }
            "MESSAGE" -> notifications.filter { it.type == "MESSAGE" }
            "SYSTEM" -> notifications.filter { it.type in listOf("BADGE", "VERIFIED", "ANNOUNCEMENT") }
            else -> notifications
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Notifikasi", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            if (notifications.any { !it.read }) {
                TextButton(onClick = { viewModel.markAllNotificationsRead() }) {
                    Icon(Icons.Filled.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Tandai Dibaca")
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("ALL" to "Semua", "SOCIAL" to "Interaksi", "MESSAGE" to "Pesan", "SYSTEM" to "Sistem").forEach { (k, label) ->
                FilterChip(selected = filter == k, onClick = { filter = k }, label = { Text(label) })
            }
        }

        if (filtered.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Filled.NotificationsNone, contentDescription = null, tint = VyroNeonPurpleBright, modifier = Modifier.size(56.dp))
                Spacer(Modifier.height(10.dp))
                Text("Belum ada notifikasi", style = MaterialTheme.typography.titleMedium)
                Text("Semua aktivitas suka, komentar, pengikut baru, pesan, dan badge akan tampil di sini.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.id }) { item ->
                    NotificationRow(
                        item = item,
                        onClick = {
                            if (!item.read) viewModel.markNotificationRead(item.id)
                            if (item.type == "MESSAGE") onOpenChat(item.actorId)
                            else if (item.actorId.isNotBlank()) onOpenProfile(item.actorId)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationRow(item: NotificationItem, onClick: () -> Unit) {
    val (icon, tint) = when (item.type) {
        "LIKE" -> Icons.Filled.Favorite to VyroCrimson
        "COMMENT" -> Icons.Filled.ChatBubble to VyroNeonPurpleBright
        "FOLLOW" -> Icons.Filled.PersonAdd to VyroEmerald
        "REPOST" -> Icons.Filled.Repeat to VyroNeonPurple
        "MENTION" -> Icons.Filled.AlternateEmail to VyroVerifiedBlue
        "MESSAGE" -> Icons.AutoMirrored.Filled.Chat to VyroNeonPurpleBright
        "VERIFIED" -> Icons.Filled.Verified to VyroVerifiedBlue
        "BADGE" -> Icons.Filled.WorkspacePremium to VyroVipGold
        else -> Icons.Filled.Campaign to VyroNeonPurple
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (item.read) MaterialTheme.colorScheme.surface else VyroNeonPurple.copy(alpha = 0.12f),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (item.read) MaterialTheme.colorScheme.outline.copy(alpha = 0.6f) else VyroNeonPurple.copy(alpha = 0.5f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                UserAvatar(avatarUrl = item.actorAvatarUrl, displayName = item.actorDisplayName, size = 42.dp)
                Surface(shape = CircleShape, color = tint, modifier = Modifier.size(18.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.title, style = MaterialTheme.typography.titleSmall)
                Text(item.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                Spacer(Modifier.height(2.dp))
                Text(MediaHelper.formatRelativeTime(item.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
