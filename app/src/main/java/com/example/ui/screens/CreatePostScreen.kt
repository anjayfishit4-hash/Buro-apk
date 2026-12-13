package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PostAdd
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.model.UserProfile
import com.example.ui.components.UserAvatar
import com.example.ui.theme.VyroNeonPurple
import com.example.ui.theme.VyroNeonPurpleBright
import com.example.ui.theme.VyroObsidianCard
import com.example.ui.viewmodel.MainViewModel
import com.example.util.MediaHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreatePostScreen(
    viewModel: MainViewModel,
    currentUser: UserProfile,
    initialMode: String = "TEXT",
    onPostPublished: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var mode by remember(initialMode) { mutableStateOf(initialMode) } // TEXT, IMAGE, VIDEO
    var caption by remember { mutableStateOf("") }
    var imageDataUrls by remember { mutableStateOf<List<String>>(emptyList()) }
    var videoPlayableUri by remember { mutableStateOf("") }
    var videoThumbUrl by remember { mutableStateOf("") }
    var externalVideoUrl by remember { mutableStateOf("") }
    var visibility by remember { mutableStateOf("PUBLIC") }
    var isProcessingMedia by remember { mutableStateOf(false) }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(4)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                isProcessingMedia = true
                val compressed = uris.take(4).mapNotNull {
                    MediaHelper.compressImageUriToDataUrl(context, it, maxDimension = 720)
                }
                imageDataUrls = compressed
                if (compressed.isNotEmpty()) mode = "IMAGE"
                isProcessingMedia = false
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isProcessingMedia = true
                val prepared = MediaHelper.prepareVideoFromUri(context, uri)
                if (prepared != null) {
                    videoPlayableUri = prepared.localPlayableUri
                    videoThumbUrl = prepared.thumbnailDataUrl
                    mode = "VIDEO"
                } else {
                    viewModel.showMessage("Gagal memproses video yang dipilih")
                }
                isProcessingMedia = false
            }
        }
    }

    val parsedHashtags = remember(caption) { MediaHelper.extractHashtags(caption) }
    val parsedMentions = remember(caption) { MediaHelper.extractMentions(caption) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("Buat Konten VYRO", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            "Bagikan pemikiran, multi-foto, atau video pendek Reels ke komunitas.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = mode == "TEXT",
                onClick = { mode = "TEXT" },
                label = { Text("Teks") },
                leadingIcon = { Icon(Icons.Filled.PostAdd, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )
            FilterChip(
                selected = mode == "IMAGE",
                onClick = { mode = "IMAGE" },
                label = { Text("Foto (1-4)") },
                leadingIcon = { Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )
            FilterChip(
                selected = mode == "VIDEO",
                onClick = { mode = "VIDEO" },
                label = { Text("Video Reel") },
                leadingIcon = { Icon(Icons.Filled.VideoFile, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )
        }

        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            UserAvatar(avatarUrl = currentUser.avatarUrl, displayName = currentUser.displayName, size = 40.dp)
            Spacer(Modifier.width(10.dp))
            Column {
                Text(currentUser.displayName, style = MaterialTheme.typography.titleSmall)
                Text("@${currentUser.username}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = caption,
            onValueChange = { caption = it.take(2200) },
            label = { Text("Caption / Status (dukung #hashtag & @mention)") },
            placeholder = { Text("Apa yang sedang terjadi? Gunakan #vyro atau @username...") },
            minLines = 4,
            maxLines = 8,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("create_caption_input")
        )

        if (parsedHashtags.isNotEmpty() || parsedMentions.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                parsedHashtags.forEach { tag ->
                    Surface(shape = RoundedCornerShape(999.dp), color = VyroNeonPurple.copy(alpha = 0.16f)) {
                        Text("#$tag", style = MaterialTheme.typography.labelSmall, color = VyroNeonPurpleBright, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                }
                parsedMentions.forEach { m ->
                    Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                        Text("@$m", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        if (mode == "IMAGE") {
            OutlinedButton(
                onClick = {
                    multiPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Image, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (imageDataUrls.isEmpty()) "Pilih 1–4 Foto dari Galeri" else "Ganti Pilihan Foto (${imageDataUrls.size}/4)")
            }

            if (imageDataUrls.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(imageDataUrls) { idx, dataUrl ->
                        Box(
                            modifier = Modifier
                                .size(120.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(VyroObsidianCard)
                        ) {
                            AsyncImage(
                                model = ImageRequest.Builder(context).data(dataUrl).build(),
                                contentDescription = "Foto terpilih ${idx + 1}",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.7f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(24.dp)
                            ) {
                                IconButton(
                                    onClick = { imageDataUrls = imageDataUrls.filterIndexed { i, _ -> i != idx } },
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "Hapus", tint = Color.White, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
            }
        } else if (mode == "VIDEO") {
            OutlinedButton(
                onClick = {
                    videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.VideoFile, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (videoPlayableUri.isBlank()) "Pilih Video dari Galeri" else "Ganti Video Galeri")
            }

            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = externalVideoUrl,
                onValueChange = { externalVideoUrl = it.trim() },
                label = { Text("Atau URL Video MP4 Publik (opsional)") },
                placeholder = { Text("https://...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (videoThumbUrl.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(14.dp))
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(videoThumbUrl).build(),
                        contentDescription = "Thumbnail video",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
            }
        }

        if (isProcessingMedia) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text("Memproses media...", style = MaterialTheme.typography.bodySmall)
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Visibilitas:", style = MaterialTheme.typography.labelLarge)
            FilterChip(
                selected = visibility == "PUBLIC",
                onClick = { visibility = "PUBLIC" },
                label = { Text("Publik") }
            )
            FilterChip(
                selected = visibility == "FOLLOWERS",
                onClick = { visibility = "FOLLOWERS" },
                label = { Text("Pengikut") }
            )
        }

        Spacer(Modifier.height(20.dp))
        Button(
            onClick = {
                val finalMediaType: String
                val finalMediaUrls: List<String>
                when (mode) {
                    "IMAGE" -> {
                        finalMediaUrls = imageDataUrls
                        finalMediaType = if (imageDataUrls.size > 1) "MULTI_IMAGE" else if (imageDataUrls.size == 1) "IMAGE" else "TEXT"
                    }
                    "VIDEO" -> {
                        val chosenUrl = externalVideoUrl.ifBlank { videoPlayableUri }
                        finalMediaUrls = if (chosenUrl.isNotBlank()) listOf(chosenUrl) else emptyList()
                        finalMediaType = if (finalMediaUrls.isNotEmpty()) "VIDEO" else "TEXT"
                    }
                    else -> {
                        finalMediaUrls = emptyList()
                        finalMediaType = "TEXT"
                    }
                }
                viewModel.createPost(
                    author = currentUser,
                    mediaType = finalMediaType,
                    caption = caption,
                    mediaUrls = finalMediaUrls,
                    videoThumbnailUrl = videoThumbUrl,
                    visibility = visibility,
                    onCreated = onPostPublished
                )
            },
            enabled = !isProcessingMedia && (caption.isNotBlank() || imageDataUrls.isNotEmpty() || videoPlayableUri.isNotBlank() || externalVideoUrl.isNotBlank()),
            colors = ButtonDefaults.buttonColors(containerColor = VyroNeonPurple),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("publish_post_button")
        ) {
            Text("Terbitkan ke VYRO", style = MaterialTheme.typography.labelLarge)
        }
    }
}
