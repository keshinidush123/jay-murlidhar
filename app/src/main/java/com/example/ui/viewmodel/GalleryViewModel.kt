package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.local.AlbumEntity
import com.example.data.local.AlbumWithPhotos
import com.example.data.local.AppDatabase
import com.example.data.local.AppearancePrefs
import com.example.data.local.AppearanceSettings
import com.example.data.local.MusicTrackEntity
import com.example.data.local.NotePageEntity
import com.example.data.local.PhotoEntity
import com.example.data.local.PhotoSourceType
import com.example.data.local.SecureVaultPrefs
import com.example.data.local.StoryEntity
import com.example.data.local.VideoEntity
import com.example.data.repository.GalleryRepository
import com.example.media.SoundPlaybackController
import com.example.media.SoundPlayerState
import com.example.ui.util.CollageRenderConfig
import com.example.ui.util.CutoutSticker
import com.example.ui.util.PdfGenerationResult
import com.example.ui.util.PdfGeneratorUtils
import com.example.ui.util.PdfMargin
import com.example.ui.util.PdfOrientation
import com.example.ui.util.PdfPageSize
import com.example.ui.util.PhotoEditAdjustments
import com.example.ui.util.StoryTrackOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class PhotoFilter {
    ALL, FAVORITES, IMPORTED
}

data class UiFeedback(
    @StringRes val resId: Int,
    val formatArg: Any? = null
)

class GalleryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = GalleryRepository(
        context = application,
        dao = AppDatabase.getInstance(application).galleryDao()
    )
    private val vaultPrefs = SecureVaultPrefs(application)
    private val appearancePrefs = AppearancePrefs(application)
    private val soundController = SoundPlaybackController.getInstance(application)

    val appearanceSettings: StateFlow<AppearanceSettings> = appearancePrefs.settings
    val soundState: StateFlow<SoundPlayerState> = soundController.state

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activeFilter = MutableStateFlow(PhotoFilter.ALL)
    val activeFilter: StateFlow<PhotoFilter> = _activeFilter.asStateFlow()

    private val _gridColumns = MutableStateFlow(3)
    val gridColumns: StateFlow<Int> = _gridColumns.asStateFlow()

    private val _selectedPhotoIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedPhotoIds: StateFlow<Set<Long>> = _selectedPhotoIds.asStateFlow()

    private val _darkThemeOverride = MutableStateFlow(appearancePrefs.settings.value.darkThemeOverride)
    val darkThemeOverride: StateFlow<Boolean?> = _darkThemeOverride.asStateFlow()

    private val _isProcessing = MutableStateFlow(false)
    val isProcessing: StateFlow<Boolean> = _isProcessing.asStateFlow()

    private val _hasVaultPin = MutableStateFlow(vaultPrefs.hasPin())
    val hasVaultPin: StateFlow<Boolean> = _hasVaultPin.asStateFlow()

    private val _isVaultUnlocked = MutableStateFlow(false)
    val isVaultUnlocked: StateFlow<Boolean> = _isVaultUnlocked.asStateFlow()

    private val _cutoutTray = MutableStateFlow<List<CutoutSticker>>(emptyList())
    val cutoutTray: StateFlow<List<CutoutSticker>> = _cutoutTray.asStateFlow()

    private val _builtInTracks = MutableStateFlow<List<StoryTrackOption>>(emptyList())
    val builtInTracks: StateFlow<List<StoryTrackOption>> = _builtInTracks.asStateFlow()

    private val _feedback = MutableSharedFlow<UiFeedback>(extraBufferCapacity = 4)
    val feedback = _feedback.asSharedFlow()

    val allActivePhotos: StateFlow<List<PhotoEntity>> = repository.activePhotos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredPhotos: StateFlow<List<PhotoEntity>> = combine(
        repository.activePhotos,
        _searchQuery,
        _activeFilter
    ) { photos, query, filter ->
        val trimmed = query.trim().lowercase()
        photos.filter { photo ->
            val matchesFilter = when (filter) {
                PhotoFilter.ALL -> true
                PhotoFilter.FAVORITES -> photo.isFavorite
                PhotoFilter.IMPORTED -> photo.sourceType != PhotoSourceType.CURATED
            }
            val matchesQuery = trimmed.isEmpty() ||
                photo.title.lowercase().contains(trimmed) ||
                photo.caption.lowercase().contains(trimmed)
            matchesFilter && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoritePhotos: StateFlow<List<PhotoEntity>> = repository.favoritePhotos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredFavoritePhotos: StateFlow<List<PhotoEntity>> = combine(
        repository.favoritePhotos,
        _searchQuery
    ) { photos, query ->
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) photos
        else photos.filter {
            it.title.lowercase().contains(trimmed) || it.caption.lowercase().contains(trimmed)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lockedPhotos: StateFlow<List<PhotoEntity>> = repository.lockedPhotos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val trashedPhotos: StateFlow<List<PhotoEntity>> = repository.trashedPhotos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val albumsWithPhotos: StateFlow<List<AlbumWithPhotos>> = repository.albumsWithPhotos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredAlbumsWithPhotos: StateFlow<List<AlbumWithPhotos>> = combine(
        repository.albumsWithPhotos,
        _searchQuery
    ) { albums, query ->
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) albums
        else albums.filter { it.album.name.lowercase().contains(trimmed) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stories: StateFlow<List<StoryEntity>> = repository.stories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notePages: StateFlow<List<NotePageEntity>> = repository.notePages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val videos: StateFlow<List<VideoEntity>> = repository.videos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val musicTracks: StateFlow<List<MusicTrackEntity>> = repository.musicTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            _builtInTracks.value = repository.ensureBuiltInAudioTracks()
            repository.ensureMusicLibrarySeeded()
        }
        viewModelScope.launch {
            musicTracks.collect { list ->
                soundController.updateLibraryQueue(list)
            }
        }
    }

    fun observePhoto(photoId: Long): Flow<PhotoEntity?> = repository.observePhotoById(photoId)
    fun observeAlbum(albumId: Long): Flow<AlbumEntity?> = repository.observeAlbumById(albumId)
    fun observePhotosInAlbum(albumId: Long): Flow<List<PhotoEntity>> = repository.observePhotosInAlbum(albumId)
    fun observeStory(storyId: Long): Flow<StoryEntity?> = repository.observeStoryById(storyId)
    fun observeNotePage(pageId: Long): Flow<NotePageEntity?> = repository.observeNotePageById(pageId)

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilter(filter: PhotoFilter) {
        _activeFilter.value = filter
    }

    fun cycleGridColumns() {
        _gridColumns.value = when (_gridColumns.value) {
            2 -> 3
            3 -> 4
            else -> 2
        }
    }

    fun toggleDarkTheme(currentlyDark: Boolean) {
        val next = !currentlyDark
        _darkThemeOverride.value = next
        appearancePrefs.setDarkThemeOverride(next)
    }

    fun setThemeOverride(dark: Boolean?) {
        _darkThemeOverride.value = dark
        appearancePrefs.setDarkThemeOverride(dark)
    }

    fun setCustomBackgroundColor(argb: Long?) {
        appearancePrefs.setCustomBgColor(argb)
    }

    fun setBackgroundImageFromGallery(uriString: String) {
        appearancePrefs.setBgImageUri(uriString)
        _feedback.tryEmit(UiFeedback(R.string.msg_bg_updated))
    }

    fun importBackgroundWallpaper(uri: Uri) {
        viewModelScope.launch {
            _isProcessing.value = true
            val savedUri = repository.saveBackgroundWallpaperImage(uri)
            _isProcessing.value = false
            if (savedUri != null) {
                appearancePrefs.setBgImageUri(savedUri)
                _feedback.tryEmit(UiFeedback(R.string.msg_bg_updated))
            }
        }
    }

    fun clearBackgroundImage() {
        appearancePrefs.setBgImageUri("")
    }

    fun setBackgroundOverlayAlpha(alpha: Float) {
        appearancePrefs.setBgOverlayAlpha(alpha)
    }

    fun resetAppearance() {
        appearancePrefs.resetAll()
        _darkThemeOverride.value = null
        _feedback.tryEmit(UiFeedback(R.string.msg_bg_reset))
    }

    fun toggleSelection(photoId: Long) {
        val current = _selectedPhotoIds.value
        _selectedPhotoIds.value = if (photoId in current) current - photoId else current + photoId
    }

    fun selectAll(photoIds: List<Long>) {
        _selectedPhotoIds.value = photoIds.toSet()
    }

    fun clearSelection() {
        _selectedPhotoIds.value = emptySet()
    }

    fun importPickedUris(uris: List<Uri>, intoSecureFolder: Boolean = false) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isProcessing.value = true
            val count = repository.importPickedUris(uris, isLocked = intoSecureFolder)
            _isProcessing.value = false
            if (count > 0) {
                _feedback.tryEmit(UiFeedback(R.string.msg_imported_count, count))
            }
        }
    }

    fun toggleFavorite(photo: PhotoEntity) {
        viewModelScope.launch {
            repository.setFavorite(listOf(photo.id), !photo.isFavorite)
        }
    }

    fun favoriteSelected(isFavorite: Boolean) {
        val ids = _selectedPhotoIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.setFavorite(ids, isFavorite)
            _selectedPhotoIds.value = emptySet()
        }
    }

    fun moveToSecureFolder(photoIds: List<Long>) {
        if (photoIds.isEmpty()) return
        viewModelScope.launch {
            repository.setLocked(photoIds, true)
            _selectedPhotoIds.value = _selectedPhotoIds.value - photoIds.toSet()
            _feedback.tryEmit(UiFeedback(R.string.msg_moved_to_secure))
        }
    }

    fun removeFromSecureFolder(photoIds: List<Long>) {
        if (photoIds.isEmpty()) return
        viewModelScope.launch {
            repository.setLocked(photoIds, false)
            _feedback.tryEmit(UiFeedback(R.string.msg_removed_from_secure))
        }
    }

    fun setupVaultPin(pin: String) {
        vaultPrefs.setPin(pin)
        _hasVaultPin.value = true
        _isVaultUnlocked.value = true
    }

    fun unlockVault(pin: String): Boolean {
        val ok = vaultPrefs.verifyPin(pin)
        if (ok) {
            _isVaultUnlocked.value = true
        }
        return ok
    }

    fun lockVault() {
        _isVaultUnlocked.value = false
    }

    fun changeVaultPin(newPin: String) {
        vaultPrefs.setPin(newPin)
        _hasVaultPin.value = true
        _feedback.tryEmit(UiFeedback(R.string.msg_pin_updated))
    }

    fun moveToTrash(photoIds: List<Long>) {
        if (photoIds.isEmpty()) return
        viewModelScope.launch {
            repository.moveToTrash(photoIds)
            _selectedPhotoIds.value = _selectedPhotoIds.value - photoIds.toSet()
            _feedback.tryEmit(UiFeedback(R.string.msg_moved_to_trash))
        }
    }

    fun restoreFromTrash(photoIds: List<Long>) {
        if (photoIds.isEmpty()) return
        viewModelScope.launch {
            repository.restoreFromTrash(photoIds)
            _feedback.tryEmit(UiFeedback(R.string.msg_restored))
        }
    }

    fun deletePermanently(photoIds: List<Long>) {
        if (photoIds.isEmpty()) return
        viewModelScope.launch {
            repository.deletePermanently(photoIds)
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            repository.emptyTrash()
        }
    }

    fun createAlbum(name: String, initialPhotoIds: List<Long> = emptyList()) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createAlbum(name, initialPhotoIds)
            _selectedPhotoIds.value = emptySet()
            if (initialPhotoIds.isNotEmpty()) {
                _feedback.tryEmit(UiFeedback(R.string.msg_added_to_album, name.trim()))
            }
        }
    }

    fun renameAlbum(albumId: Long, name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.renameAlbum(albumId, name)
        }
    }

    fun deleteAlbum(albumId: Long) {
        viewModelScope.launch {
            repository.deleteAlbum(albumId)
        }
    }

    fun addPhotosToAlbum(albumId: Long, albumName: String, photoIds: List<Long>) {
        if (photoIds.isEmpty()) return
        viewModelScope.launch {
            repository.addPhotosToAlbum(albumId, photoIds)
            _selectedPhotoIds.value = emptySet()
            _feedback.tryEmit(UiFeedback(R.string.msg_added_to_album, albumName))
        }
    }

    fun updatePhotoMetadata(photoId: Long, title: String, caption: String) {
        viewModelScope.launch {
            repository.updateMetadata(photoId, title, caption)
        }
    }

    fun saveEditedCopy(
        sourcePhoto: PhotoEntity,
        adjustments: PhotoEditAdjustments,
        onComplete: (Long?) -> Unit
    ) {
        viewModelScope.launch {
            _isProcessing.value = true
            val saved = repository.saveEditedPhoto(sourcePhoto, adjustments)
            _isProcessing.value = false
            if (saved != null) {
                _feedback.tryEmit(UiFeedback(R.string.msg_saved_copy))
            }
            onComplete(saved?.id)
        }
    }

    fun prepareShareUri(photo: PhotoEntity, onReady: (Uri?) -> Unit) {
        viewModelScope.launch {
            val uri = repository.getShareableUri(photo)
            onReady(uri)
        }
    }

    suspend fun loadBitmapForCutout(uriString: String): Bitmap? {
        return repository.loadBitmapForEditing(uriString)
    }

    fun addCutoutToTray(sticker: CutoutSticker, copyToSystemClipboard: Boolean = false) {
        val current = _cutoutTray.value.filterNot { it.id == sticker.id }
        _cutoutTray.value = (listOf(sticker) + current).take(10)
        if (copyToSystemClipboard) {
            viewModelScope.launch {
                val ok = repository.copyCutoutToSystemClipboard(sticker.bitmap)
                if (ok) {
                    _feedback.tryEmit(UiFeedback(R.string.msg_cutout_copied))
                }
            }
        }
    }

    fun saveCompositeCutoutPhoto(
        sourcePhoto: PhotoEntity,
        compositeBitmap: Bitmap,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            _isProcessing.value = true
            val saved = repository.saveCompositePhoto(sourcePhoto, compositeBitmap)
            _isProcessing.value = false
            if (saved != null) {
                _feedback.tryEmit(UiFeedback(R.string.msg_saved_copy))
            }
            onComplete()
        }
    }

    fun saveCollagePhoto(
        config: CollageRenderConfig,
        title: String,
        onComplete: (Long?) -> Unit
    ) {
        if (config.photoUris.isEmpty()) {
            _feedback.tryEmit(UiFeedback(R.string.msg_collage_select_photo))
            onComplete(null)
            return
        }
        viewModelScope.launch {
            _isProcessing.value = true
            val saved = repository.saveCollagePhoto(config, title)
            _isProcessing.value = false
            if (saved != null) {
                _selectedPhotoIds.value = emptySet()
                _feedback.tryEmit(UiFeedback(R.string.msg_collage_saved))
            }
            onComplete(saved?.id)
        }
    }

    fun importCustomSong(uri: Uri, onImported: (StoryTrackOption) -> Unit) {
        viewModelScope.launch {
            _isProcessing.value = true
            val result = repository.importStoryAudio(uri)
            _isProcessing.value = false
            if (result != null) {
                val (title, savedUri) = result
                val option = StoryTrackOption(
                    id = "custom_${System.currentTimeMillis()}",
                    customTitle = title,
                    uriString = savedUri,
                    isDeviceImport = true
                )
                _feedback.tryEmit(UiFeedback(R.string.msg_song_added, title))
                onImported(option)
            } else {
                _feedback.tryEmit(UiFeedback(R.string.msg_song_import_failed))
            }
        }
    }

    fun createStory(
        title: String,
        photoIds: List<Long>,
        songTitle: String,
        songUriString: String,
        secondsPerSlide: Int,
        transitionStyle: String,
        onCreated: (Long) -> Unit
    ) {
        if (photoIds.isEmpty()) {
            _feedback.tryEmit(UiFeedback(R.string.msg_story_select_photo))
            return
        }
        viewModelScope.launch {
            val cleanTitle = title.trim().ifBlank {
                getApplication<Application>().getString(R.string.story_default_title)
            }
            val storyId = repository.insertStory(
                StoryEntity(
                    title = cleanTitle,
                    photoIdsCsv = photoIds.joinToString(","),
                    songTitle = songTitle.trim(),
                    songUriString = songUriString,
                    secondsPerSlide = secondsPerSlide.coerceIn(2, 10),
                    transitionStyle = transitionStyle
                )
            )
            _selectedPhotoIds.value = emptySet()
            _feedback.tryEmit(UiFeedback(R.string.msg_story_created))
            onCreated(storyId)
        }
    }

    fun deleteStory(storyId: Long) {
        viewModelScope.launch {
            repository.deleteStory(storyId)
            _feedback.tryEmit(UiFeedback(R.string.msg_story_deleted))
        }
    }

    fun generatePdf(
        photoUris: List<String>,
        fileName: String,
        pageSize: PdfPageSize,
        orientation: PdfOrientation,
        margin: PdfMargin,
        onGenerated: (PdfGenerationResult?) -> Unit
    ) {
        if (photoUris.isEmpty()) {
            _feedback.tryEmit(UiFeedback(R.string.msg_pdf_select_photo))
            onGenerated(null)
            return
        }
        viewModelScope.launch {
            _isProcessing.value = true
            val result = repository.generatePdfFromPhotos(
                photoUriStrings = photoUris,
                fileName = fileName,
                pageSize = pageSize,
                orientation = orientation,
                margin = margin
            )
            _isProcessing.value = false
            if (result != null) {
                _selectedPhotoIds.value = emptySet()
                _feedback.tryEmit(UiFeedback(R.string.msg_pdf_created, result.pageCount))
            } else {
                _feedback.tryEmit(UiFeedback(R.string.msg_pdf_failed))
            }
            onGenerated(result)
        }
    }

    fun exportPdfToDeviceUri(pdfFile: java.io.File, destUri: Uri) {
        viewModelScope.launch {
            _isProcessing.value = true
            val ok = repository.exportPdfToUri(pdfFile, destUri)
            _isProcessing.value = false
            _feedback.tryEmit(
                UiFeedback(if (ok) R.string.msg_pdf_saved_device else R.string.msg_pdf_failed)
            )
        }
    }

    fun prepareSharePdfUri(pdfFile: java.io.File, onReady: (Uri?) -> Unit) {
        viewModelScope.launch {
            val uri = repository.getShareablePdfUri(pdfFile)
            onReady(uri)
        }
    }

    fun saveNotePage(
        existingId: Long,
        title: String,
        content: String,
        paperColorArgb: Long?,
        createdAt: Long?,
        showSavedToast: Boolean = true,
        onSaved: (Long) -> Unit = {}
    ) {
        if (title.isBlank() && content.isBlank()) {
            onSaved(existingId)
            return
        }
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val savedId = repository.saveNotePage(
                NotePageEntity(
                    id = if (existingId > 0L) existingId else 0L,
                    title = title.trim(),
                    content = content,
                    paperColorArgb = paperColorArgb,
                    updatedAt = now,
                    createdAt = createdAt ?: now
                )
            )
            if (showSavedToast) {
                _feedback.tryEmit(UiFeedback(R.string.msg_page_saved))
            }
            onSaved(savedId)
        }
    }

    fun deleteNotePage(pageId: Long) {
        if (pageId <= 0L) return
        viewModelScope.launch {
            repository.deleteNotePage(pageId)
            _feedback.tryEmit(UiFeedback(R.string.msg_page_deleted))
        }
    }

    fun importVideos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isProcessing.value = true
            val count = repository.importVideoUris(uris)
            _isProcessing.value = false
            if (count > 0) {
                _feedback.tryEmit(UiFeedback(R.string.msg_videos_imported, count))
            }
        }
    }

    fun deleteVideo(videoId: Long) {
        viewModelScope.launch {
            repository.deleteVideo(videoId)
            _feedback.tryEmit(UiFeedback(R.string.msg_video_deleted))
        }
    }

    fun prepareShareVideoUri(video: VideoEntity, onReady: (Uri?) -> Unit) {
        viewModelScope.launch {
            val uri = repository.getShareableVideoUri(video)
            onReady(uri)
        }
    }

    fun importMusicTracks(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isProcessing.value = true
            val count = repository.importMusicUris(uris)
            _isProcessing.value = false
            if (count > 0) {
                _feedback.tryEmit(UiFeedback(R.string.msg_songs_imported, count))
            }
        }
    }

    fun deleteMusicTrack(trackId: Long) {
        viewModelScope.launch {
            if (soundController.state.value.currentTrack?.id == trackId) {
                soundController.stopAndDismissWidget()
            }
            repository.deleteMusicTrack(trackId)
            _feedback.tryEmit(UiFeedback(R.string.msg_song_deleted))
        }
    }

    fun playMusicTrack(track: MusicTrackEntity) {
        soundController.playTrack(track, musicTracks.value)
    }

    fun toggleMusicPlayPause() {
        soundController.togglePlayPause()
    }

    fun playNextTrack() {
        soundController.playNext()
    }

    fun playPreviousTrack() {
        soundController.playPrevious()
    }

    fun seekMusicTo(positionMs: Long) {
        soundController.seekTo(positionMs)
    }

    fun toggleMusicShuffle() {
        soundController.toggleShuffle()
    }

    fun cycleMusicRepeat() {
        soundController.cycleRepeatMode()
    }

    fun toggleMusicMute() {
        soundController.toggleMute()
    }

    fun pauseBackgroundSound() {
        soundController.pauseIfPlaying()
    }

    fun dismissSoundWidget() {
        soundController.stopAndDismissWidget()
    }
}
