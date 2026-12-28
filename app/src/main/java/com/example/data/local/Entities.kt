package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class DownloadStatus {
    NOT_DOWNLOADED,
    QUEUED,
    DOWNLOADING,
    DOWNLOADED,
    FAILED,
}

@Entity(
    tableName = "podcasts",
    indices = [Index(value = ["feedUrl"], unique = true)],
)
data class PodcastEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val author: String,
    val description: String,
    val feedUrl: String,
    val artworkUrl: String,
    val lastRefreshedAtMs: Long = System.currentTimeMillis(),
    val introSkipSeconds: Int = 0,
)

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val iconKey: String = "folder",
    val colorKey: String = "default",
    val sortOrder: Int = 0,
    val autoDownloadEnabled: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "folder_podcast_cross_ref",
    primaryKeys = ["folderId", "podcastId"],
    foreignKeys = [
        ForeignKey(
            entity = FolderEntity::class,
            parentColumns = ["id"],
            childColumns = ["folderId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = PodcastEntity::class,
            parentColumns = ["id"],
            childColumns = ["podcastId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("podcastId"), Index("folderId")],
)
data class FolderPodcastCrossRef(
    val folderId: Long,
    val podcastId: Long,
)

@Entity(
    tableName = "episodes",
    foreignKeys = [
        ForeignKey(
            entity = PodcastEntity::class,
            parentColumns = ["id"],
            childColumns = ["podcastId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("podcastId"),
        Index(value = ["podcastId", "guid"], unique = true),
        Index("publishedAtMs"),
    ],
)
data class EpisodeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val podcastId: Long,
    val guid: String,
    val title: String,
    val description: String,
    val audioUrl: String,
    val artworkUrl: String,
    val publishedAtMs: Long,
    val durationMs: Long,
    val playbackPositionMs: Long = 0L,
    val isListened: Boolean = false,
    val localFilePath: String? = null,
    val downloadStatus: String = DownloadStatus.NOT_DOWNLOADED.name,
    val downloadProgress: Int = 0,
    val fileSizeBytes: Long = 0L,
)

@Entity(
    tableName = "folder_episode_exclusions",
    primaryKeys = ["folderId", "episodeId"],
    foreignKeys = [
        ForeignKey(
            entity = FolderEntity::class,
            parentColumns = ["id"],
            childColumns = ["folderId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = EpisodeEntity::class,
            parentColumns = ["id"],
            childColumns = ["episodeId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("episodeId"), Index("folderId")],
)
data class FolderEpisodeExclusionEntity(
    val folderId: Long,
    val episodeId: Long,
    val removedAtMs: Long = System.currentTimeMillis(),
)
