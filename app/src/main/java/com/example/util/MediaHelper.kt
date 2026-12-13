package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Base64
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.concurrent.TimeUnit

object MediaHelper {

    suspend fun compressImageUriToDataUrl(
        context: Context,
        uri: Uri,
        maxDimension: Int = 720,
        quality: Int = 72
    ): String? = withContext(Dispatchers.IO) {
        try {
            val resolver = context.applicationContext.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

            var sampleSize = 1
            while (bounds.outWidth / sampleSize > maxDimension * 2 ||
                bounds.outHeight / sampleSize > maxDimension * 2
            ) {
                sampleSize *= 2
            }

            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return@withContext null

            val ratio = minOf(
                maxDimension.toFloat() / decoded.width,
                maxDimension.toFloat() / decoded.height,
                1f
            )
            val scaled = if (ratio < 1f) {
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * ratio).toInt().coerceAtLeast(1),
                    (decoded.height * ratio).toInt().coerceAtLeast(1),
                    true
                ).also { if (it !== decoded) decoded.recycle() }
            } else {
                decoded
            }

            val out = ByteArrayOutputStream()
            var q = quality
            scaled.compress(Bitmap.CompressFormat.JPEG, q, out)
            while (out.size() > 140_000 && q > 35) {
                out.reset()
                q -= 10
                scaled.compress(Bitmap.CompressFormat.JPEG, q, out)
            }
            scaled.recycle()

            val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            "data:image/jpeg;base64,$b64"
        } catch (_: Exception) {
            null
        }
    }

    data class PreparedVideo(
        val localPlayableUri: String,
        val thumbnailDataUrl: String
    )

    suspend fun prepareVideoFromUri(
        context: Context,
        uri: Uri
    ): PreparedVideo? = withContext(Dispatchers.IO) {
        try {
            val appCtx = context.applicationContext
            val videosDir = File(appCtx.filesDir, "vyro_videos").apply { mkdirs() }
            val destFile = File(videosDir, "vid_${UUID.randomUUID()}.mp4")
            appCtx.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null

            val retriever = MediaMetadataRetriever()
            var thumbDataUrl = ""
            try {
                retriever.setDataSource(destFile.absolutePath)
                val frame = retriever.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: retriever.frameAtTime
                if (frame != null) {
                    val ratio = minOf(640f / frame.width, 640f / frame.height, 1f)
                    val scaled = Bitmap.createScaledBitmap(
                        frame,
                        (frame.width * ratio).toInt().coerceAtLeast(1),
                        (frame.height * ratio).toInt().coerceAtLeast(1),
                        true
                    )
                    if (scaled !== frame) frame.recycle()
                    val out = ByteArrayOutputStream()
                    scaled.compress(Bitmap.CompressFormat.JPEG, 70, out)
                    scaled.recycle()
                    thumbDataUrl = "data:image/jpeg;base64,${Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)}"
                }
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {
                }
            }

            PreparedVideo(
                localPlayableUri = Uri.fromFile(destFile).toString(),
                thumbnailDataUrl = thumbDataUrl
            )
        } catch (_: Exception) {
            null
        }
    }

    fun extractHashtags(text: String): List<String> =
        Regex("#([A-Za-z0-9_]{1,40})")
            .findAll(text)
            .map { it.groupValues[1].lowercase() }
            .distinct()
            .take(15)
            .toList()

    fun extractMentions(text: String): List<String> =
        Regex("@([A-Za-z0-9_.]{3,30})")
            .findAll(text)
            .map { it.groupValues[1].lowercase() }
            .distinct()
            .take(15)
            .toList()

    fun formatRelativeTime(ts: Timestamp?): String {
        if (ts == null) return "Baru saja"
        val diffMs = (System.currentTimeMillis() - ts.toDate().time).coerceAtLeast(0L)
        val mins = TimeUnit.MILLISECONDS.toMinutes(diffMs)
        val hours = TimeUnit.MILLISECONDS.toHours(diffMs)
        val days = TimeUnit.MILLISECONDS.toDays(diffMs)
        return when {
            mins < 1 -> "Baru saja"
            mins < 60 -> "${mins}m"
            hours < 24 -> "${hours}j"
            days < 7 -> "${days}h"
            else -> "${days / 7}mg"
        }
    }

    fun formatCompactCount(count: Long): String {
        return when {
            count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000.0)
            count >= 1_000 -> String.format("%.1fK", count / 1_000.0)
            else -> count.toString()
        }
    }
}
