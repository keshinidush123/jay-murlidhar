package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface GalleryDao {

    @Query("SELECT * FROM photos WHERE isTrashed = 0 AND isLocked = 0 ORDER BY dateAdded DESC")
    fun observeActivePhotos(): Flow<List<PhotoEntity>>

    @Query("SELECT * FROM photos WHERE isTrashed = 0 AND isLocked = 0 ORDER BY dateAdded DESC")
    suspend fun getActivePhotosOnce(): List<PhotoEntity>

    @Query("SELECT * FROM photos WHERE isTrashed = 0 AND isLocked = 0 AND isFavorite = 1 ORDER BY dateAdded DESC")
    fun observeFavoritePhotos(): Flow<List<PhotoEntity>>

    @Query("SELECT * FROM photos WHERE isTrashed = 0 AND isLocked = 0 AND isFavorite = 1 ORDER BY dateAdded DESC")
    suspend fun getFavoritePhotosOnce(): List<PhotoEntity>

    @Query("SELECT * FROM photos WHERE isTrashed = 0 AND isLocked = 1 ORDER BY dateAdded DESC")
    fun observeLockedPhotos(): Flow<List<PhotoEntity>>

    @Query("SELECT * FROM photos WHERE isTrashed = 1 ORDER BY trashedAt DESC")
    fun observeTrashedPhotos(): Flow<List<PhotoEntity>>

    @Query("SELECT * FROM photos WHERE id = :photoId LIMIT 1")
    fun observePhotoById(photoId: Long): Flow<PhotoEntity?>

    @Query("SELECT * FROM photos WHERE id = :photoId LIMIT 1")
    suspend fun getPhotoById(photoId: Long): PhotoEntity?

    @Transaction
    @Query("SELECT * FROM albums ORDER BY createdAt DESC")
    fun observeAlbumsWithPhotos(): Flow<List<AlbumWithPhotos>>

    @Query(
        """
        SELECT p.* FROM photos p
        INNER JOIN photo_album_cross_ref r ON p.id = r.photoId
        WHERE r.albumId = :albumId AND p.isTrashed = 0 AND p.isLocked = 0
        ORDER BY p.dateAdded DESC
        """
    )
    fun observePhotosInAlbum(albumId: Long): Flow<List<PhotoEntity>>

    @Query("SELECT * FROM albums WHERE id = :albumId LIMIT 1")
    fun observeAlbumById(albumId: Long): Flow<AlbumEntity?>

    @Query("SELECT COUNT(*) FROM photos")
    suspend fun getTotalPhotoCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhoto(photo: PhotoEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhotos(photos: List<PhotoEntity>): List<Long>

    @Query("UPDATE photos SET isFavorite = :isFavorite WHERE id IN (:photoIds)")
    suspend fun setFavorite(photoIds: List<Long>, isFavorite: Boolean)

    @Query("UPDATE photos SET isLocked = :isLocked WHERE id IN (:photoIds)")
    suspend fun setLocked(photoIds: List<Long>, isLocked: Boolean)

    @Query("UPDATE photos SET title = :title, caption = :caption WHERE id = :photoId")
    suspend fun updatePhotoMetadata(photoId: Long, title: String, caption: String)

    @Query("UPDATE photos SET isTrashed = 1, isLocked = 0, trashedAt = :trashedAt WHERE id IN (:photoIds)")
    suspend fun moveToTrash(photoIds: List<Long>, trashedAt: Long = System.currentTimeMillis())

    @Query("UPDATE photos SET isTrashed = 0, trashedAt = NULL WHERE id IN (:photoIds)")
    suspend fun restoreFromTrash(photoIds: List<Long>)

    @Query("DELETE FROM photos WHERE id IN (:photoIds)")
    suspend fun deletePhotosPermanently(photoIds: List<Long>)

    @Query("SELECT * FROM photos WHERE isTrashed = 1")
    suspend fun getTrashedPhotosOnce(): List<PhotoEntity>

    @Query("DELETE FROM photos WHERE isTrashed = 1")
    suspend fun emptyTrash()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlbum(album: AlbumEntity): Long

    @Query("UPDATE albums SET name = :name WHERE id = :albumId")
    suspend fun renameAlbum(albumId: Long, name: String)

    @Query("DELETE FROM albums WHERE id = :albumId")
    suspend fun deleteAlbum(albumId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addPhotosToAlbum(refs: List<PhotoAlbumCrossRef>)

    @Query("DELETE FROM photo_album_cross_ref WHERE albumId = :albumId AND photoId IN (:photoIds)")
    suspend fun removePhotosFromAlbum(albumId: Long, photoIds: List<Long>)

    @Query("SELECT * FROM stories ORDER BY createdAt DESC")
    fun observeStories(): Flow<List<StoryEntity>>

    @Query("SELECT * FROM stories WHERE id = :storyId LIMIT 1")
    fun observeStoryById(storyId: Long): Flow<StoryEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStory(story: StoryEntity): Long

    @Query("DELETE FROM stories WHERE id = :storyId")
    suspend fun deleteStory(storyId: Long)

    @Query("SELECT * FROM note_pages ORDER BY updatedAt DESC")
    fun observeNotePages(): Flow<List<NotePageEntity>>

    @Query("SELECT * FROM note_pages WHERE id = :pageId LIMIT 1")
    fun observeNotePageById(pageId: Long): Flow<NotePageEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateNotePage(page: NotePageEntity): Long

    @Query("DELETE FROM note_pages WHERE id = :pageId")
    suspend fun deleteNotePage(pageId: Long)

    @Query("SELECT * FROM videos ORDER BY dateAdded DESC")
    fun observeVideos(): Flow<List<VideoEntity>>

    @Query("SELECT * FROM videos WHERE id = :videoId LIMIT 1")
    fun observeVideoById(videoId: Long): Flow<VideoEntity?>

    @Query("SELECT * FROM videos WHERE id = :videoId LIMIT 1")
    suspend fun getVideoById(videoId: Long): VideoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVideos(videos: List<VideoEntity>): List<Long>

    @Query("DELETE FROM videos WHERE id = :videoId")
    suspend fun deleteVideo(videoId: Long)

    @Query("SELECT * FROM music_tracks ORDER BY isBuiltIn ASC, dateAdded DESC")
    fun observeMusicTracks(): Flow<List<MusicTrackEntity>>

    @Query("SELECT COUNT(*) FROM music_tracks")
    suspend fun getMusicTrackCount(): Int

    @Query("SELECT * FROM music_tracks WHERE id = :trackId LIMIT 1")
    suspend fun getMusicTrackById(trackId: Long): MusicTrackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMusicTracks(tracks: List<MusicTrackEntity>): List<Long>

    @Query("DELETE FROM music_tracks WHERE id = :trackId")
    suspend fun deleteMusicTrack(trackId: Long)
}
