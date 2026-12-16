package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Junction
import androidx.room.PrimaryKey
import androidx.room.Relation

object PhotoSourceType {
    const val CURATED = "CURATED"
    const val DEVICE_IMPORT = "DEVICE_IMPORT"
    const val EDITED_COPY = "EDITED_COPY"
}

@Entity(tableName = "photos")
data class PhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val caption: String = "",
    val uriString: String,
    val sourceType: String = PhotoSourceType.DEVICE_IMPORT,
    val width: Int = 0,
    val height: Int = 0,
    val sizeBytes: Long = 0L,
    val dateAdded: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false,
    val isTrashed: Boolean = false,
    val trashedAt: Long? = null,
    val isLocked: Boolean = false
)

@Entity(tableName = "albums")
data class AlbumEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "photo_album_cross_ref",
    primaryKeys = ["photoId", "albumId"],
    foreignKeys = [
        ForeignKey(
            entity = PhotoEntity::class,
            parentColumns = ["id"],
            childColumns = ["photoId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = AlbumEntity::class,
            parentColumns = ["id"],
            childColumns = ["albumId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["photoId"]),
        Index(value = ["albumId"])
    ]
)
data class PhotoAlbumCrossRef(
    val photoId: Long,
    val albumId: Long
)

data class AlbumWithPhotos(
    @Embedded val album: AlbumEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = PhotoAlbumCrossRef::class,
            parentColumn = "albumId",
            entityColumn = "photoId"
        )
    )
    val photos: List<PhotoEntity>
) {
    val activePhotos: List<PhotoEntity>
        get() = photos.filter { !it.isTrashed && !it.isLocked }.sortedByDescending { it.dateAdded }

    val coverUri: String?
        get() = activePhotos.firstOrNull()?.uriString

    val activeCount: Int
        get() = activePhotos.size
}

@Entity(tableName = "stories")
data class StoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val photoIdsCsv: String,
    val songTitle: String = "",
    val songUriString: String = "",
    val secondsPerSlide: Int = 3,
    val transitionStyle: String = "KEN_BURNS",
    val createdAt: Long = System.currentTimeMillis()
) {
    val photoIds: List<Long>
        get() = photoIdsCsv.split(",").mapNotNull { it.trim().toLongOrNull() }
}

@Entity(tableName = "note_pages")
data class NotePageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String = "",
    val content: String = "",
    val paperColorArgb: Long? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "videos")
data class VideoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val uriString: String,
    val thumbnailUriString: String = "",
    val durationMs: Long = 0L,
    val width: Int = 0,
    val height: Int = 0,
    val sizeBytes: Long = 0L,
    val dateAdded: Long = System.currentTimeMillis()
)

@Entity(tableName = "music_tracks")
data class MusicTrackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val artist: String = "",
    val uriString: String,
    val artworkUriString: String = "",
    val durationMs: Long = 0L,
    val sizeBytes: Long = 0L,
    val isBuiltIn: Boolean = false,
    val dateAdded: Long = System.currentTimeMillis()
)

