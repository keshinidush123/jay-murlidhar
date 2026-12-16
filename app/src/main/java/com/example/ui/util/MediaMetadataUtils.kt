package com.example.ui.util

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.local.MusicTrackEntity
import com.example.data.local.VideoEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID

object MediaMetadataUtils {

    fun formatDuration(durationMs: Long): String {
        if (durationMs <= 0L) return "0:00"
        val totalSeconds = durationMs / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%d:%02d", minutes, seconds)
        }
    }

    suspend fun importVideo(
        context: Context,
        sourceUri: Uri,
        videoDir: File,
        thumbDir: File,
        indexOffset: Int = 0
    ): VideoEntity? = withContext(Dispatchers.IO) {
        try {
            val now = System.currentTimeMillis()
            val rawName = resolveDisplayName(context, sourceUri) ?: "Video_${now + indexOffset}"
            val cleanTitle = rawName.substringBeforeLast('.').ifBlank { "Video" }
            val ext = rawName.substringAfterLast('.', "mp4").lowercase(Locale.US)
                .takeIf { it.length in 2..5 && it.all(Char::isLetterOrDigit) } ?: "mp4"
            val destFile = File(videoDir, "vid_${UUID.randomUUID()}.$ext")

            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
            if (!destFile.exists() || destFile.length() == 0L) {
                destFile.delete()
                return@withContext null
            }

            var durationMs = 0L
            var width = 0
            var height = 0
            var thumbUriString = ""

            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(destFile.absolutePath)
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L
                width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                    ?.toIntOrNull() ?: 0
                height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                    ?.toIntOrNull() ?: 0

                val frameTimeUs = if (durationMs > 1000L) 500_000L else 0L
                val frame = retriever.getFrameAtTime(frameTimeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: retriever.frameAtTime
                if (frame != null) {
                    val thumbFile = File(thumbDir, "thumb_${UUID.randomUUID()}.jpg")
                    FileOutputStream(thumbFile).use { out ->
                        frame.compress(Bitmap.CompressFormat.JPEG, 86, out)
                    }
                    frame.recycle()
                    if (thumbFile.exists() && thumbFile.length() > 0L) {
                        thumbUriString = Uri.fromFile(thumbFile).toString()
                    }
                }
            } catch (_: Exception) {
                // Keep video even if thumbnail/metadata extraction fails on an unusual codec
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {
                }
            }

            VideoEntity(
                title = cleanTitle,
                uriString = Uri.fromFile(destFile).toString(),
                thumbnailUriString = thumbUriString,
                durationMs = durationMs,
                width = width,
                height = height,
                sizeBytes = destFile.length(),
                dateAdded = now - indexOffset
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun importMusicTrack(
        context: Context,
        sourceUri: Uri,
        musicDir: File,
        artDir: File,
        indexOffset: Int = 0
    ): MusicTrackEntity? = withContext(Dispatchers.IO) {
        try {
            val now = System.currentTimeMillis()
            val rawName = resolveDisplayName(context, sourceUri) ?: "Track_${now + indexOffset}"
            val fallbackTitle = rawName.substringBeforeLast('.').ifBlank { "My Song" }
            val ext = rawName.substringAfterLast('.', "mp3").lowercase(Locale.US)
                .takeIf { it.length in 2..5 && it.all(Char::isLetterOrDigit) } ?: "mp3"
            val destFile = File(musicDir, "music_${UUID.randomUUID()}.$ext")

            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
            if (!destFile.exists() || destFile.length() == 0L) {
                destFile.delete()
                return@withContext null
            }

            extractTrackMetadata(
                file = destFile,
                fallbackTitle = fallbackTitle,
                fallbackArtist = "",
                artDir = artDir,
                isBuiltIn = false,
                dateAdded = now - indexOffset
            )
        } catch (_: Exception) {
            null
        }
    }

    fun extractTrackMetadata(
        file: File,
        fallbackTitle: String,
        fallbackArtist: String,
        artDir: File?,
        isBuiltIn: Boolean,
        dateAdded: Long
    ): MusicTrackEntity {
        var title = fallbackTitle
        var artist = fallbackArtist
        var durationMs = 0L
        var artworkUriString = ""

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(file.absolutePath)
            val metaTitle = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
            val metaArtist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            if (!metaTitle.isNullOrBlank()) title = metaTitle.trim()
            if (!metaArtist.isNullOrBlank()) artist = metaArtist.trim()

            val pic = retriever.embeddedPicture
            if (pic != null && pic.isNotEmpty() && artDir != null) {
                val artFile = File(artDir, "art_${UUID.randomUUID()}.jpg")
                FileOutputStream(artFile).use { out -> out.write(pic) }
                if (artFile.exists() && artFile.length() > 0L) {
                    artworkUriString = Uri.fromFile(artFile).toString()
                }
            }
        } catch (_: Exception) {
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }

        return MusicTrackEntity(
            title = title,
            artist = artist,
            uriString = Uri.fromFile(file).toString(),
            artworkUriString = artworkUriString,
            durationMs = durationMs,
            sizeBytes = file.length(),
            isBuiltIn = isBuiltIn,
            dateAdded = dateAdded
        )
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        } catch (_: Exception) {
            null
        }
    }
}
