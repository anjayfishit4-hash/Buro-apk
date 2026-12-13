package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.UserAvatar
import com.example.ui.components.UserBadgesRow
import com.example.ui.components.parseHexColor
import com.example.ui.theme.VyroCrimson
import com.example.ui.theme.VyroEmerald
import com.example.ui.theme.VyroNeonPurple
import com.example.ui.theme.VyroNeonPurpleBright
import com.example.ui.theme.VyroVerifiedBlue
import com.example.ui.theme.VyroVipGold
import com.example.ui.viewmodel.MainViewModel
import com.example.util.MediaHelper

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SuperOwnerDashboardScreen(
    viewModel: MainViewModel,
    currentUser: UserProfile,
    onBack: () -> Unit,
    onOpenProfile: (String) -> Unit
) {
    BackHandler { onBack() }

    if (!currentUser.superOwner) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = VyroCrimson, modifier = Modifier.size(56.dp))
                Spacer(Modifier.height(12.dp))
                Text("Akses Ditolak", style = MaterialTheme.typography.headlineMedium, color = VyroCrimson)
                Text("Hanya akun SUPER OWNER (@vyro_official) yang dapat membuka dashboard ini.", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(16.dp))
                Button(onClick = onBack) { Text("Kembali") }
            }
        }
        return
    }

    val unlocked by viewModel.ownerDashboardUnlocked.collectAsStateWithLifecycle()
    var passcodeInput by remember { mutableStateOf("") }

    if (!unlocked) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, VyroNeonPurple),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = VyroNeonPurpleBright, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("Verifikasi SUPER OWNER", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(6.dp))
                    Text("Masukkan password dashboard @vyro_official untuk melanjutkan.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(14.dp))
                    OutlinedTextField(
                        value = passcodeInput,
                        onValueChange = { passcodeInput = it },
                        label = { Text("Password Super Owner") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("owner_passcode_input")
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) { Text("Kembali") }
                        Button(
                            onClick = { viewModel.verifyOwnerPasscode(passcodeInput) {} },
                            enabled = passcodeInput.isNotBlank(),
                            modifier = Modifier.weight(1f).testTag("owner_unlock_button")
                        ) { Text("Buka Panel") }
                    }
                }
            }
        }
        return
    }

    val allUsers by viewModel.ownerAllUsers.collectAsStateWithLifecycle()
    val postsState by viewModel.postsState.collectAsStateWithLifecycle()
    val customBadges by viewModel.customBadges.collectAsStateWithLifecycle()
    val trendingTopics by viewModel.trendingTopics.collectAsStateWithLifecycle()
    val reports by viewModel.ownerReports.collectAsStateWithLifecycle()
    val adminLogs by viewModel.ownerAdminLogs.collectAsStateWithLifecycle()

    val posts = (postsState as? UiState.Success)?.data ?: emptyList()
    val videosCount = posts.count { it.mediaType == "VIDEO" }
    val activeUsersCount = allUsers.count { !it.banned }
    val openReportsCount = reports.count { it.status == "OPEN" }

    var tab by remember { mutableStateOf("STATS") }
    var userSearch by remember { mutableStateOf("") }
    var managingUser by remember { mutableStateOf<UserProfile?>(null) }

    var announceTitle by remember { mutableStateOf("") }
    var announceBody by remember { mutableStateOf("") }

    var badgeName by remember { mutableStateOf("") }
    var badgeColor by remember { mutableStateOf("#A855F7") }
    var badgeShape by remember { mutableStateOf("CROWN") }
    var newTagInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = VyroNeonPurpleBright)
            Spacer(Modifier.width(8.dp))
            Text("Dashboard SUPER OWNER", style = MaterialTheme.typography.titleLarge)
        }

        FlowRow(
            modifier = Modifier.padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "STATS" to "Statistik",
                "USERS" to "Pengguna (${allUsers.size})",
                "BADGES" to "Badge & Trend",
                "MODERATION" to "Laporan ($openReportsCount)",
                "LOGS" to "Riwayat Log"
            ).forEach { (key, label) ->
                FilterChip(selected = tab == key, onClick = { tab = key }, label = { Text(label) })
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (tab) {
                "STATS" -> {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            StatCard("Total Pengguna", allUsers.size.toString(), VyroNeonPurpleBright, Modifier.weight(1f))
                            StatCard("Pengguna Aktif", activeUsersCount.toString(), VyroEmerald, Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            StatCard("Total Postingan", posts.size.toString(), VyroVerifiedBlue, Modifier.weight(1f))
                            StatCard("Total Video", videosCount.toString(), VyroVipGold, Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(16.dp))
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Campaign, contentDescription = null, tint = VyroNeonPurpleBright)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Kirim Pengumuman Aplikasi", style = MaterialTheme.typography.titleMedium)
                                }
                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(value = announceTitle, onValueChange = { announceTitle = it.take(100) }, label = { Text("Judul Pengumuman") }, modifier = Modifier.fillMaxWidth())
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(value = announceBody, onValueChange = { announceBody = it.take(300) }, label = { Text("Isi Pengumuman") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = {
                                        viewModel.ownerBroadcastAnnouncement(currentUser, announceTitle, announceBody)
                                        announceTitle = ""
                                        announceBody = ""
                                    },
                                    enabled = announceTitle.isNotBlank() && announceBody.isNotBlank(),
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Broadcast ke Semua Pengguna") }
                            }
                        }
                    }
                }

                "USERS" -> {
                    item {
                        OutlinedTextField(
                            value = userSearch,
                            onValueChange = { userSearch = it },
                            placeholder = { Text("Cari username atau nama...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    val filteredUsers = allUsers.filter {
                        userSearch.isBlank() ||
                            it.username.contains(userSearch.trim().lowercase()) ||
                            it.displayName.lowercase().contains(userSearch.trim().lowercase())
                    }
                    items(filteredUsers, key = { it.userId }) { u ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(1.dp, if (u.banned) VyroCrimson else MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                UserAvatar(avatarUrl = u.avatarUrl, displayName = u.displayName, size = 44.dp, onClick = { onOpenProfile(u.userId) })
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(u.displayName, style = MaterialTheme.typography.titleSmall)
                                        UserBadgesRow(u.verifiedBlue, u.vipBadge, u.starBadge, u.ownerBadge, u.customBadges, compact = true)
                                    }
                                    Text(
                                        "@${u.username} • ${if (u.banned) "DIBLOKIR" else if (u.restricted) "DIBATASI" else u.role}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (u.banned) VyroCrimson else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(onClick = { managingUser = u }) { Text("Kelola") }
                            }
                        }
                    }
                }

                "BADGES" -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("Buat Custom Badge Baru", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(value = badgeName, onValueChange = { badgeName = it.take(32) }, label = { Text("Nama Badge (mis. CREATOR, OG)") }, modifier = Modifier.fillMaxWidth())
                                Spacer(Modifier.height(8.dp))
                                Text("Pilih Warna & Bentuk:", style = MaterialTheme.typography.labelMedium)
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    listOf("#A855F7", "#38BDF8", "#FBBF24", "#F472B6", "#10B981", "#F43F5E").forEach { hex ->
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(parseHexColor(hex, VyroNeonPurple))
                                                .border(2.dp, if (badgeColor == hex) Color.White else Color.Transparent, CircleShape)
                                                .clickable { badgeColor = hex }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("SHIELD", "STAR", "DIAMOND", "CROWN", "HEX").forEach { sh ->
                                        FilterChip(selected = badgeShape == sh, onClick = { badgeShape = sh }, label = { Text(sh) })
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        viewModel.ownerCreateCustomBadge(currentUser, badgeName, badgeColor, badgeShape)
                                        badgeName = ""
                                    },
                                    enabled = badgeName.isNotBlank(),
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Simpan Custom Badge") }
                            }
                        }
                    }

                    items(customBadges, key = { it.id }) { badge ->
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(16.dp).clip(CircleShape).background(parseHexColor(badge.colorHex, VyroNeonPurple)))
                                Spacer(Modifier.width(10.dp))
                                Text("${badge.name} (${badge.shape})", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                                IconButton(onClick = { viewModel.ownerDeleteCustomBadge(currentUser, badge) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Hapus badge", tint = VyroCrimson)
                                }
                            }
                        }
                    }

                    item {
                        Spacer(Modifier.height(8.dp))
                        Text("Kelola Hashtag Trending", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = newTagInput,
                                onValueChange = { newTagInput = it },
                                placeholder = { Text("Tambah #hashtag trending...") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    viewModel.ownerToggleTrendingPin(currentUser, newTagInput, false, 1L)
                                    newTagInput = ""
                                },
                                enabled = newTagInput.isNotBlank()
                            ) { Text("Pin") }
                        }
                    }

                    items(trendingTopics, key = { it.tag }) { topic ->
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("#${topic.tag} (${topic.postsCount})", modifier = Modifier.weight(1f))
                                IconButton(onClick = { viewModel.ownerToggleTrendingPin(currentUser, topic.tag, topic.pinnedByOwner, topic.postsCount) }) {
                                    Icon(
                                        Icons.Filled.PushPin,
                                        contentDescription = "Pin",
                                        tint = if (topic.pinnedByOwner) VyroNeonPurpleBright else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                "MODERATION" -> {
                    if (reports.isEmpty()) {
                        item { Text("Tidak ada laporan saat ini.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                    items(reports, key = { it.id }) { report ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(1.dp, if (report.status == "OPEN") VyroCrimson else MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("${report.targetType} • Status: ${report.status}", style = MaterialTheme.typography.labelLarge, color = if (report.status == "OPEN") VyroCrimson else VyroEmerald)
                                Text("Pelapor: @${report.reporterUsername}", style = MaterialTheme.typography.labelSmall)
                                Spacer(Modifier.height(4.dp))
                                Text("Target: ${report.targetSummary}", style = MaterialTheme.typography.bodySmall)
                                Text("Alasan: ${report.reason}", style = MaterialTheme.typography.bodyMedium)
                                if (report.status == "OPEN") {
                                    Spacer(Modifier.height(10.dp))
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (report.targetType == "POST") {
                                            Button(
                                                onClick = {
                                                    viewModel.ownerDeletePost(currentUser, report.targetId, report.reason)
                                                    viewModel.ownerResolveReport(currentUser, report, "RESOLVED", "Konten dihapus")
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = VyroCrimson)
                                            ) { Text("Hapus Konten") }
                                        }
                                        OutlinedButton(onClick = {
                                            viewModel.ownerResolveReport(currentUser, report, "DISMISSED", "Tidak melanggar")
                                        }) { Text("Abaikan") }
                                        Button(onClick = {
                                            viewModel.ownerResolveReport(currentUser, report, "RESOLVED", "Ditindaklanjuti Owner")
                                        }) { Text("Selesaikan") }
                                    }
                                }
                            }
                        }
                    }
                }

                "LOGS" -> {
                    if (adminLogs.isEmpty()) {
                        item { Text("Belum ada riwayat aktivitas admin.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                    items(adminLogs, key = { it.id }) { log ->
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(log.action, style = MaterialTheme.typography.labelLarge, color = VyroNeonPurpleBright)
                                    Text(MediaHelper.formatRelativeTime(log.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(log.details, style = MaterialTheme.typography.bodySmall)
                                Text("Target: ${log.targetType} (${log.targetId})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    managingUser?.let { target ->
        var verifiedBlue by remember(target.userId) { mutableStateOf(target.verifiedBlue) }
        var vipBadge by remember(target.userId) { mutableStateOf(target.vipBadge) }
        var starBadge by remember(target.userId) { mutableStateOf(target.starBadge) }
        var banned by remember(target.userId) { mutableStateOf(target.banned) }
        var restricted by remember(target.userId) { mutableStateOf(target.restricted) }
        var selectedCustom by remember(target.userId) { mutableStateOf(target.customBadges.toSet()) }
        var warnNote by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { managingUser = null },
            title = { Text("Kelola @${target.username}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Centang Biru (Blue Verified)", modifier = Modifier.weight(1f))
                        Switch(checked = verifiedBlue, onCheckedChange = { verifiedBlue = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Badge VIP", modifier = Modifier.weight(1f))
                        Switch(checked = vipBadge, onCheckedChange = { vipBadge = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Badge Bintang (Star)", modifier = Modifier.weight(1f))
                        Switch(checked = starBadge, onCheckedChange = { starBadge = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Batasi Akun", modifier = Modifier.weight(1f))
                        Switch(checked = restricted, onCheckedChange = { restricted = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Blokir Akun (Ban)", modifier = Modifier.weight(1f), color = VyroCrimson)
                        Switch(checked = banned, onCheckedChange = { banned = it })
                    }
                    if (customBadges.isNotEmpty()) {
                        Text("Custom Badges:", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            customBadges.forEach { badge ->
                                val token = badge.encodedToken()
                                val checked = token in selectedCustom
                                FilterChip(
                                    selected = checked,
                                    onClick = {
                                        selectedCustom = if (checked) selectedCustom - token else selectedCustom + token
                                    },
                                    label = { Text(badge.name) }
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = warnNote,
                        onValueChange = { warnNote = it.take(200) },
                        label = { Text("Kirim Peringatan (opsional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val delta = if (warnNote.isNotBlank()) 1L else 0L
                    val detailText = warnNote.ifBlank {
                        "Update badge/status @${target.username}: verified=$verifiedBlue, vip=$vipBadge, star=$starBadge, banned=$banned, restricted=$restricted"
                    }
                    viewModel.ownerUpdateUserPrivileges(
                        owner = currentUser,
                        target = target,
                        verifiedBlue = verifiedBlue,
                        vipBadge = vipBadge,
                        starBadge = starBadge,
                        customBadges = selectedCustom.toList(),
                        banned = banned,
                        restricted = restricted,
                        warningDelta = delta,
                        actionLabel = "MANAGE_USER",
                        details = detailText
                    )
                    managingUser = null
                }) { Text("Terapkan") }
            },
            dismissButton = {
                TextButton(onClick = { managingUser = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun StatCard(title: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, color = accent, fontWeight = FontWeight.Bold)
        }
    }
}
