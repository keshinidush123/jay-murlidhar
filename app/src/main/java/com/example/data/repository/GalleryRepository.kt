package com.example.data.repository

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.media.ExifInterface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.local.AlbumEntity
import com.example.data.local.AlbumWithPhotos
import com.example.data.local.GalleryDao
import com.example.data.local.MusicTrackEntity
import com.example.data.local.NotePageEntity
import com.example.data.local.PhotoAlbumCrossRef
import com.example.data.local.PhotoEntity
import com.example.data.local.PhotoSourceType
import com.example.data.local.StoryEntity
import com.example.data.local.VideoEntity
import com.example.ui.util.CollageBitmapUtils
import com.example.ui.util.CollageRenderConfig
import com.example.ui.util.MediaMetadataUtils
import com.example.ui.util.PdfGenerationResult
import com.example.ui.util.PdfGeneratorUtils
import com.example.ui.util.PdfMargin
import com.example.ui.util.PdfOrientation
import com.example.ui.util.PdfPageSize
import com.example.ui.util.PhotoEditAdjustments
import com.example.ui.util.StoryAudioEngine
import com.example.ui.util.StoryTrackOption
import com.example.ui.util.buildAndroidColorMatrix
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class GalleryRepository(
    private val context: Context,
    private val dao: GalleryDao
) {
    private val prefs = context.getSharedPreferences("lumina_gallery_prefs", Context.MODE_PRIVATE)
    private val mediaDir = File(context.filesDir, "gallery_media").apply { mkdirs() }
    private val videoDir = File(context.filesDir, "gallery_videos").apply { mkdirs() }
    private val videoThumbDir = File(context.filesDir, "video_thumbs").apply { mkdirs() }
    private val musicDir = File(context.filesDir, "music_audio").apply { mkdirs() }
    private val musicArtDir = File(context.filesDir, "music_art").apply { mkdirs() }
    private val wallpaperDir = File(context.filesDir, "app_wallpapers").apply { mkdirs() }
    private val shareCacheDir = File(context.cacheDir, "shared_cache").apply { mkdirs() }

    val activePhotos: Flow<List<PhotoEntity>> = dao.observeActivePhotos()
    val favoritePhotos: Flow<List<PhotoEntity>> = dao.observeFavoritePhotos()
    val lockedPhotos: Flow<List<PhotoEntity>> = dao.observeLockedPhotos()
    val trashedPhotos: Flow<List<PhotoEntity>> = dao.observeTrashedPhotos()
    val albumsWithPhotos: Flow<List<AlbumWithPhotos>> = dao.observeAlbumsWithPhotos()
    val stories: Flow<List<StoryEntity>> = dao.observeStories()
    val notePages: Flow<List<NotePageEntity>> = dao.observeNotePages()
    val videos: Flow<List<VideoEntity>> = dao.observeVideos()
    val musicTracks: Flow<List<MusicTrackEntity>> = dao.observeMusicTracks()

    fun observePhotoById(photoId: Long): Flow<PhotoEntity?> = dao.observePhotoById(photoId)
    fun observePhotosInAlbum(albumId: Long): Flow<List<PhotoEntity>> = dao.observePhotosInAlbum(albumId)
    fun observeAlbumById(albumId: Long): Flow<AlbumEntity?> = dao.observeAlbumById(albumId)
    fun observeStoryById(storyId: Long): Flow<StoryEntity?> = dao.observeStoryById(storyId)
    fun observeNotePageById(pageId: Long): Flow<NotePageEntity?> = dao.observeNotePageById(pageId)
    fun observeVideoById(videoId: Long): Flow<VideoEntity?> = dao.observeVideoById(videoId)

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (prefs.getBoolean(KEY_SEEDED_V1, false)) return@withContext
        if (dao.getTotalPhotoCount() > 0) {
            prefs.edit().putBoolean(KEY_SEEDED_V1, true).apply()
            return@withContext
        }

        val now = System.currentTimeMillis()
        val curatedSpecs = listOf(
            CuratedSeed(
                resId = R.drawable.img_gallery_alpine_1797342022039,
                title = "Alpine Sunrise Reflection",
                caption = "First golden light over the glacier lake and pine ridge.",
                isFavorite = true,
                offsetMs = 0L
            ),
            CuratedSeed(
                resId = R.drawable.img_gallery_arch_1797342022795,
                title = "Travertine Arches",
                caption = "Late afternoon colonnade shadows across warm terracotta stone.",
                isFavorite = true,
                offsetMs = 3_600_000L * 5
            ),
            CuratedSeed(
                resId = R.drawable.img_gallery_botanical_1797342024767,
                title = "Morning Dew Monstera",
                caption = "Soft window light on emerald botanical foliage.",
                isFavorite = false,
                offsetMs = 3_600_000L * 24
            ),
            CuratedSeed(
                resId = R.drawable.img_gallery_coastal_1797342025608,
                title = "Twilight Lighthouse Cliffs",
                caption = "Pastel dusk clouds above sapphire ocean swells.",
                isFavorite = true,
                offsetMs = 3_600_000L * 48
            )
        )

        val entities = curatedSpecs.map { spec ->
            val bounds = readDrawableBounds(spec.resId)
            val byteSize = readDrawableSize(spec.resId)
            PhotoEntity(
                title = spec.title,
                caption = spec.caption,
                uriString = "android.resource://${context.packageName}/${spec.resId}",
                sourceType = PhotoSourceType.CURATED,
                width = bounds.first,
                height = bounds.second,
                sizeBytes = byteSize,
                dateAdded = now - spec.offsetMs,
                isFavorite = spec.isFavorite
            )
        }

        val insertedIds = dao.insertPhotos(entities)
        val natureAlbumId = dao.insertAlbum(AlbumEntity(name = "Nature & Coast", createdAt = now))
        val designAlbumId = dao.insertAlbum(AlbumEntity(name = "Light & Form", createdAt = now - 60_000L))

        val refs = buildList {
            if (insertedIds.size >= 4) {
                add(PhotoAlbumCrossRef(photoId = insertedIds[0], albumId = natureAlbumId))
                add(PhotoAlbumCrossRef(photoId = insertedIds[3], albumId = natureAlbumId))
                add(PhotoAlbumCrossRef(photoId = insertedIds[1], albumId = designAlbumId))
                add(PhotoAlbumCrossRef(photoId = insertedIds[2], albumId = designAlbumId))
            }
        }
        dao.addPhotosToAlbum(refs)
        prefs.edit().putBoolean(KEY_SEEDED_V1, true).apply()
    }

    suspend fun importPickedUris(uris: List<Uri>, isLocked: Boolean = false): Int = withContext(Dispatchers.IO) {
        if (uris.isEmpty()) return@withContext 0
        val imported = mutableListOf<PhotoEntity>()
        val now = System.currentTimeMillis()

        uris.forEachIndexed { index, uri ->
            val displayName = resolveDisplayName(uri) ?: "Photo_${now + index}"
            val cleanTitle = displayName.substringBeforeLast('.').ifBlank { "Imported Photo" }
            val destFile = File(mediaDir, "import_${UUID.randomUUID()}.jpg")

            val copied = copyAndNormalizeUri(uri, destFile)
            if (copied) {
                val (width, height) = readFileBounds(destFile)
                imported.add(
                    PhotoEntity(
                        title = cleanTitle,
                        caption = "",
                        uriString = Uri.fromFile(destFile).toString(),
                        sourceType = PhotoSourceType.DEVICE_IMPORT,
                        width = width,
                        height = height,
                        sizeBytes = destFile.length(),
                        dateAdded = now - index,
                        isLocked = isLocked
                    )
                )
            }
        }

        if (imported.isNotEmpty()) {
            dao.insertPhotos(imported)
        }
        imported.size
    }

    suspend fun setFavorite(photoIds: List<Long>, isFavorite: Boolean) = withContext(Dispatchers.IO) {
        if (photoIds.isNotEmpty()) {
            dao.setFavorite(photoIds, isFavorite)
        }
    }

    suspend fun setLocked(photoIds: List<Long>, isLocked: Boolean) = withContext(Dispatchers.IO) {
        if (photoIds.isNotEmpty()) {
            dao.setLocked(photoIds, isLocked)
        }
    }

    suspend fun updateMetadata(photoId: Long, title: String, caption: String) = withContext(Dispatchers.IO) {
        dao.updatePhotoMetadata(photoId, title.trim(), caption.trim())
    }

    suspend fun moveToTrash(photoIds: List<Long>) = withContext(Dispatchers.IO) {
        if (photoIds.isNotEmpty()) {
            dao.moveToTrash(photoIds)
        }
    }

    suspend fun restoreFromTrash(photoIds: List<Long>) = withContext(Dispatchers.IO) {
        if (photoIds.isNotEmpty()) {
            dao.restoreFromTrash(photoIds)
        }
    }

    suspend fun deletePermanently(photoIds: List<Long>) = withContext(Dispatchers.IO) {
        if (photoIds.isEmpty()) return@withContext
        photoIds.forEach { id ->
            val photo = dao.getPhotoById(id)
            if (photo != null) {
                deleteLocalFileIfOwned(photo.uriString)
            }
        }
        dao.deletePhotosPermanently(photoIds)
    }

    suspend fun emptyTrash() = withContext(Dispatchers.IO) {
        val trashed = dao.getTrashedPhotosOnce()
        trashed.forEach { deleteLocalFileIfOwned(it.uriString) }
        dao.emptyTrash()
    }

    suspend fun createAlbum(name: String, initialPhotoIds: List<Long> = emptyList()): Long = withContext(Dispatchers.IO) {
        val albumId = dao.insertAlbum(AlbumEntity(name = name.trim()))
        if (initialPhotoIds.isNotEmpty()) {
            dao.addPhotosToAlbum(initialPhotoIds.map { PhotoAlbumCrossRef(photoId = it, albumId = albumId) })
        }
        albumId
    }

    suspend fun renameAlbum(albumId: Long, name: String) = withContext(Dispatchers.IO) {
        dao.renameAlbum(albumId, name.trim())
    }

    suspend fun deleteAlbum(albumId: Long) = withContext(Dispatchers.IO) {
        dao.deleteAlbum(albumId)
    }

    suspend fun addPhotosToAlbum(albumId: Long, photoIds: List<Long>) = withContext(Dispatchers.IO) {
        if (photoIds.isEmpty()) return@withContext
        dao.addPhotosToAlbum(photoIds.map { PhotoAlbumCrossRef(photoId = it, albumId = albumId) })
    }

    suspend fun removePhotosFromAlbum(albumId: Long, photoIds: List<Long>) = withContext(Dispatchers.IO) {
        if (photoIds.isEmpty()) return@withContext
        dao.removePhotosFromAlbum(albumId, photoIds)
    }

    suspend fun insertStory(story: StoryEntity): Long = withContext(Dispatchers.IO) {
        dao.insertStory(story)
    }

    suspend fun deleteStory(storyId: Long) = withContext(Dispatchers.IO) {
        dao.deleteStory(storyId)
    }

    suspend fun saveNotePage(page: NotePageEntity): Long = withContext(Dispatchers.IO) {
        dao.insertOrUpdateNotePage(page)
    }

    suspend fun deleteNotePage(pageId: Long) = withContext(Dispatchers.IO) {
        dao.deleteNotePage(pageId)
    }

    suspend fun importVideoUris(uris: List<Uri>): Int = withContext(Dispatchers.IO) {
        if (uris.isEmpty()) return@withContext 0
        val imported = uris.mapIndexedNotNull { index, uri ->
            MediaMetadataUtils.importVideo(
                context = context,
                sourceUri = uri,
                videoDir = videoDir,
                thumbDir = videoThumbDir,
                indexOffset = index
            )
        }
        if (imported.isNotEmpty()) {
            dao.insertVideos(imported)
        }
        imported.size
    }

    suspend fun deleteVideo(videoId: Long) = withContext(Dispatchers.IO) {
        val video = dao.getVideoById(videoId)
        if (video != null) {
            deleteOwnedFile(video.uriString, videoDir)
            deleteOwnedFile(video.thumbnailUriString, videoThumbDir)
        }
        dao.deleteVideo(videoId)
    }

    suspend fun getShareableVideoUri(video: VideoEntity): Uri? = withContext(Dispatchers.IO) {
        val uri = Uri.parse(video.uriString)
        val authority = "${context.packageName}.fileprovider"
        if (uri.scheme == "file" && uri.path != null) {
            val file = File(uri.path!!)
            if (file.exists()) {
                return@withContext FileProvider.getUriForFile(context, authority, file)
            }
        }
        null
    }

    suspend fun ensureMusicLibrarySeeded() = withContext(Dispatchers.IO) {
        if (prefs.getBoolean(KEY_MUSIC_SEEDED_V1, false)) return@withContext
        if (dao.getMusicTrackCount() > 0) {
            prefs.edit().putBoolean(KEY_MUSIC_SEEDED_V1, true).apply()
            return@withContext
        }
        val files = StoryAudioEngine.ensureBuiltInTracks(context)
        val titles = listOf(
            context.getString(R.string.story_track_flute),
            context.getString(R.string.story_track_acoustic),
            context.getString(R.string.story_track_lofi),
            context.getString(R.string.story_track_festive)
        )
        val now = System.currentTimeMillis()
        val tracks = files.mapIndexed { idx, file ->
            MediaMetadataUtils.extractTrackMetadata(
                file = file,
                fallbackTitle = titles.getOrElse(idx) { "Offline Sound ${idx + 1}" },
                fallbackArtist = context.getString(R.string.music_builtin_artist),
                artDir = null,
                isBuiltIn = true,
                dateAdded = now - idx * 1000L
            )
        }
        if (tracks.isNotEmpty()) {
            dao.insertMusicTracks(tracks)
        }
        prefs.edit().putBoolean(KEY_MUSIC_SEEDED_V1, true).apply()
    }

    suspend fun importMusicUris(uris: List<Uri>): Int = withContext(Dispatchers.IO) {
        if (uris.isEmpty()) return@withContext 0
        val imported = uris.mapIndexedNotNull { index, uri ->
            MediaMetadataUtils.importMusicTrack(
                context = context,
                sourceUri = uri,
                musicDir = musicDir,
                artDir = musicArtDir,
                indexOffset = index
            )
        }
        if (imported.isNotEmpty()) {
            dao.insertMusicTracks(imported)
        }
        imported.size
    }

    suspend fun deleteMusicTrack(trackId: Long) = withContext(Dispatchers.IO) {
        val track = dao.getMusicTrackById(trackId)
        if (track != null && !track.isBuiltIn) {
            deleteOwnedFile(track.uriString, musicDir)
            deleteOwnedFile(track.artworkUriString, musicArtDir)
        }
        dao.deleteMusicTrack(trackId)
    }

    private fun deleteOwnedFile(uriString: String, expectedParent: File) {
        if (uriString.isBlank()) return
        val uri = Uri.parse(uriString)
        if (uri.scheme == "file" && uri.path != null) {
            val file = File(uri.path!!)
            if (file.parentFile?.absolutePath == expectedParent.absolutePath && file.exists()) {
                file.delete()
            }
        }
    }

    suspend fun ensureBuiltInAudioTracks(): List<StoryTrackOption> {
        val files = StoryAudioEngine.ensureBuiltInTracks(context)
        val specs = listOf(
            "flute_serene" to R.string.story_track_flute,
            "golden_acoustic" to R.string.story_track_acoustic,
            "chill_lofi" to R.string.story_track_lofi,
            "festive_joy" to R.string.story_track_festive
        )
        return files.mapIndexed { idx, file ->
            val (id, titleRes) = specs.getOrElse(idx) { "track_$idx" to R.string.story_track_flute }
            StoryTrackOption(
                id = id,
                titleRes = titleRes,
                uriString = Uri.fromFile(file).toString(),
                isDeviceImport = false
            )
        }
    }

    suspend fun importStoryAudio(uri: Uri): Pair<String, String>? {
        return StoryAudioEngine.importDeviceAudio(context, uri)
    }

    suspend fun saveEditedPhoto(
        sourcePhoto: PhotoEntity,
        adjustments: PhotoEditAdjustments
    ): PhotoEntity? = withContext(Dispatchers.IO) {
        val sourceBitmap = decodeBitmapFromUriString(sourcePhoto.uriString) ?: return@withContext null
        try {
            val rotation = ((adjustments.rotationDegrees % 360) + 360) % 360
            val rotWidth = if (rotation == 90 || rotation == 270) sourceBitmap.height else sourceBitmap.width
            val rotHeight = if (rotation == 90 || rotation == 270) sourceBitmap.width else sourceBitmap.height

            val transformedBitmap = Bitmap.createBitmap(rotWidth, rotHeight, Bitmap.Config.ARGB_8888)
            val transformCanvas = Canvas(transformedBitmap)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(buildAndroidColorMatrix(adjustments))
            }

            val sx = if (adjustments.flipHorizontal) -1f else 1f
            val sy = if (adjustments.flipVertical) -1f else 1f
            val matrix = Matrix().apply {
                postTranslate(-sourceBitmap.width / 2f, -sourceBitmap.height / 2f)
                postRotate(rotation.toFloat())
                postScale(sx, sy)
                postTranslate(rotWidth / 2f, rotHeight / 2f)
            }
            transformCanvas.drawBitmap(sourceBitmap, matrix, paint)

            // Apply center aspect crop if selected
            val targetRatio = adjustments.cropAspect.ratio
            val finalBitmap = if (targetRatio != null && rotWidth > 0 && rotHeight > 0) {
                val currentRatio = rotWidth.toFloat() / rotHeight.toFloat()
                val cropW: Int
                val cropH: Int
                if (currentRatio > targetRatio) {
                    cropH = rotHeight
                    cropW = (rotHeight * targetRatio).toInt().coerceIn(1, rotWidth)
                } else {
                    cropW = rotWidth
                    cropH = (rotWidth / targetRatio).toInt().coerceIn(1, rotHeight)
                }
                val startX = ((rotWidth - cropW) / 2).coerceAtLeast(0)
                val startY = ((rotHeight - cropH) / 2).coerceAtLeast(0)
                val cropped = Bitmap.createBitmap(transformedBitmap, startX, startY, cropW, cropH)
                if (cropped != transformedBitmap) {
                    transformedBitmap.recycle()
                }
                cropped
            } else {
                transformedBitmap
            }

            // Apply subtle vignette overlay if enabled
            if (adjustments.vignette > 0.01f) {
                val vCanvas = Canvas(finalBitmap)
                val cx = finalBitmap.width / 2f
                val cy = finalBitmap.height / 2f
                val radius = maxOf(cx, cy) * 1.15f
                val edgeAlpha = (adjustments.vignette.coerceIn(0f, 0.85f) * 255).toInt()
                val vignettePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        cx,
                        cy,
                        radius.coerceAtLeast(1f),
                        intArrayOf(
                            AndroidColor.TRANSPARENT,
                            AndroidColor.TRANSPARENT,
                            AndroidColor.argb(edgeAlpha, 0, 0, 0)
                        ),
                        floatArrayOf(0f, 0.45f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                vCanvas.drawRect(0f, 0f, finalBitmap.width.toFloat(), finalBitmap.height.toFloat(), vignettePaint)
            }

            val outWidth = finalBitmap.width
            val outHeight = finalBitmap.height
            val destFile = File(mediaDir, "edited_${UUID.randomUUID()}.jpg")
            FileOutputStream(destFile).use { out ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            finalBitmap.recycle()

            val newTitle = "${sourcePhoto.title} (Edit)"
            val newEntity = PhotoEntity(
                title = newTitle,
                caption = sourcePhoto.caption,
                uriString = Uri.fromFile(destFile).toString(),
                sourceType = PhotoSourceType.EDITED_COPY,
                width = outWidth,
                height = outHeight,
                sizeBytes = destFile.length(),
                dateAdded = System.currentTimeMillis(),
                isFavorite = sourcePhoto.isFavorite
            )
            val newId = dao.insertPhoto(newEntity)
            newEntity.copy(id = newId)
        } finally {
            sourceBitmap.recycle()
        }
    }

    suspend fun loadBitmapForEditing(uriString: String): Bitmap? = withContext(Dispatchers.IO) {
        decodeBitmapFromUriString(uriString)
    }

    suspend fun saveCompositePhoto(
        sourcePhoto: PhotoEntity,
        compositeBitmap: Bitmap
    ): PhotoEntity? = withContext(Dispatchers.IO) {
        try {
            val destFile = File(mediaDir, "cutout_${UUID.randomUUID()}.jpg")
            FileOutputStream(destFile).use { out ->
                compositeBitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            val newEntity = PhotoEntity(
                title = "${sourcePhoto.title} (Cut & Paste)",
                caption = sourcePhoto.caption,
                uriString = Uri.fromFile(destFile).toString(),
                sourceType = PhotoSourceType.EDITED_COPY,
                width = compositeBitmap.width,
                height = compositeBitmap.height,
                sizeBytes = destFile.length(),
                dateAdded = System.currentTimeMillis(),
                isFavorite = sourcePhoto.isFavorite
            )
            val newId = dao.insertPhoto(newEntity)
            newEntity.copy(id = newId)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun saveCollagePhoto(
        config: CollageRenderConfig,
        title: String
    ): PhotoEntity? = withContext(Dispatchers.IO) {
        val rendered = CollageBitmapUtils.renderCollageBitmap(context, config) ?: return@withContext null
        try {
            val destFile = File(mediaDir, "collage_${UUID.randomUUID()}.jpg")
            FileOutputStream(destFile).use { out ->
                rendered.compress(Bitmap.CompressFormat.JPEG, 94, out)
            }
            val cleanTitle = title.trim().ifBlank { "Collage Frame" }
            val newEntity = PhotoEntity(
                title = cleanTitle,
                caption = context.getString(R.string.collage_saved_caption, config.photoUris.size),
                uriString = Uri.fromFile(destFile).toString(),
                sourceType = PhotoSourceType.EDITED_COPY,
                width = rendered.width,
                height = rendered.height,
                sizeBytes = destFile.length(),
                dateAdded = System.currentTimeMillis(),
                isFavorite = false
            )
            val newId = dao.insertPhoto(newEntity)
            newEntity.copy(id = newId)
        } catch (_: Exception) {
            null
        } finally {
            rendered.recycle()
        }
    }

    suspend fun copyCutoutToSystemClipboard(bitmap: Bitmap): Boolean = withContext(Dispatchers.IO) {
        try {
            val authority = "${context.packageName}.fileprovider"
            val clipFile = File(shareCacheDir, "clipboard_cutout_${System.currentTimeMillis()}.png")
            FileOutputStream(clipFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val clipUri = FileProvider.getUriForFile(context, authority, clipFile)
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            if (clipboard != null) {
                val clip = ClipData.newUri(context.contentResolver, "Gallery Cutout", clipUri)
                clipboard.setPrimaryClip(clip)
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    suspend fun getShareablePdfUri(pdfFile: File): Uri? = withContext(Dispatchers.IO) {
        try {
            if (!pdfFile.exists()) return@withContext null
            val authority = "${context.packageName}.fileprovider"
            FileProvider.getUriForFile(context, authority, pdfFile)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun generatePdfFromPhotos(
        photoUriStrings: List<String>,
        fileName: String,
        pageSize: PdfPageSize,
        orientation: PdfOrientation,
        margin: PdfMargin
    ): PdfGenerationResult? {
        return PdfGeneratorUtils.generatePdfFromPhotos(
            context = context,
            photoUriStrings = photoUriStrings,
            fileName = fileName,
            pageSize = pageSize,
            orientation = orientation,
            margin = margin
        )
    }

    suspend fun exportPdfToUri(pdfFile: File, destUri: Uri): Boolean {
        return PdfGeneratorUtils.copyFileToUri(context, pdfFile, destUri)
    }

    suspend fun saveBackgroundWallpaperImage(uri: Uri): String? = withContext(Dispatchers.IO) {
        val destFile = File(wallpaperDir, "bg_${UUID.randomUUID()}.jpg")
        val ok = copyAndNormalizeUri(uri, destFile)
        if (ok) {
            wallpaperDir.listFiles()?.forEach { existing ->
                if (existing.absolutePath != destFile.absolutePath) {
                    existing.delete()
                }
            }
            Uri.fromFile(destFile).toString()
        } else {
            destFile.delete()
            null
        }
    }

    suspend fun getShareableUri(photo: PhotoEntity): Uri? = withContext(Dispatchers.IO) {
        val uri = Uri.parse(photo.uriString)
        val authority = "${context.packageName}.fileprovider"

        if (uri.scheme == "file" && uri.path != null) {
            val file = File(uri.path!!)
            if (file.exists()) {
                return@withContext FileProvider.getUriForFile(context, authority, file)
            }
        }

        // Copy curated drawable or content URI to cache so FileProvider can share safely
        val safeName = photo.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32)
        val cacheFile = File(shareCacheDir, "${safeName}_${photo.id}.jpg")
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(cacheFile).use { output ->
                    input.copyTo(output)
                }
            }
            if (cacheFile.exists()) {
                FileProvider.getUriForFile(context, authority, cacheFile)
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun copyAndNormalizeUri(sourceUri: Uri, destFile: File): Boolean {
        return try {
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
            if (!destFile.exists() || destFile.length() == 0L) return false

            // Respect EXIF orientation if needed by rotating pixel data only if rotated
            val exif = ExifInterface(destFile.absolutePath)
            val orientation = exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
            val degrees = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            if (degrees != 0f) {
                val original = BitmapFactory.decodeFile(destFile.absolutePath)
                if (original != null) {
                    val m = Matrix().apply { postRotate(degrees) }
                    val rotated = Bitmap.createBitmap(
                        original, 0, 0, original.width, original.height, m, true
                    )
                    FileOutputStream(destFile).use { out ->
                        rotated.compress(Bitmap.CompressFormat.JPEG, 92, out)
                    }
                    if (rotated != original) rotated.recycle()
                    original.recycle()
                }
            }
            true
        } catch (_: Exception) {
            destFile.delete()
            false
        }
    }

    private fun decodeBitmapFromUriString(uriString: String): Bitmap? {
        return try {
            val uri = Uri.parse(uriString)
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
            val maxDim = 2048
            var sampleSize = 1
            while (opts.outWidth / sampleSize > maxDim || opts.outHeight / sampleSize > maxDim) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun readDrawableBounds(resId: Int): Pair<Int, Int> {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, opts)
        return opts.outWidth to opts.outHeight
    }

    private fun readDrawableSize(resId: Int): Long {
        return try {
            context.resources.openRawResourceFd(resId).use { it.length }
        } catch (_: Exception) {
            0L
        }
    }

    private fun readFileBounds(file: File): Pair<Int, Int> {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, opts)
        return opts.outWidth.coerceAtLeast(0) to opts.outHeight.coerceAtLeast(0)
    }

    private fun resolveDisplayName(uri: Uri): String? {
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

    private fun deleteLocalFileIfOwned(uriString: String) {
        val uri = Uri.parse(uriString)
        if (uri.scheme == "file" && uri.path != null) {
            val file = File(uri.path!!)
            if (file.parentFile?.absolutePath == mediaDir.absolutePath && file.exists()) {
                file.delete()
            }
        }
    }

    private data class CuratedSeed(
        val resId: Int,
        val title: String,
        val caption: String,
        val isFavorite: Boolean,
        val offsetMs: Long
    )

    companion object {
        private const val KEY_SEEDED_V1 = "gallery_seeded_v1"
        private const val KEY_MUSIC_SEEDED_V1 = "gallery_music_seeded_v1"
    }
}
