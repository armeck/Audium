package com.example.data.local

import androidx.room.ColumnInfo

data class EpisodeWithPodcast(
    val id: Long,
    val podcastId: Long,
    val guid: String,
    val title: String,
    val description: String,
    val audioUrl: String,
    val artworkUrl: String,
    val publishedAtMs: Long,
    val durationMs: Long,
    val playbackPositionMs: Long,
    val isListened: Boolean,
    val localFilePath: String?,
    val downloadStatus: String,
    val downloadProgress: Int,
    val fileSizeBytes: Long,
    @ColumnInfo(name = "podcastTitle") val podcastTitle: String,
    @ColumnInfo(name = "podcastAuthor") val podcastAuthor: String,
    @ColumnInfo(name = "podcastArtworkUrl") val podcastArtworkUrl: String,
) {
    val resolvedArtworkUrl: String
        get() = artworkUrl.ifBlank { podcastArtworkUrl }

    val statusEnum: DownloadStatus
        get() = runCatching { DownloadStatus.valueOf(downloadStatus) }
            .getOrDefault(DownloadStatus.NOT_DOWNLOADED)

    val isDownloaded: Boolean
        get() = statusEnum == DownloadStatus.DOWNLOADED && !localFilePath.isNullOrBlank()
}

data class FolderSummary(
    val folder: FolderEntity,
    val podcastCount: Int,
    val unlistenedCount: Int,
    val downloadedCount: Int,
    val previewArtworks: List<String>,
)

data class PodcastWithMeta(
    val podcast: PodcastEntity,
    val unlistenedCount: Int,
    val totalCount: Int,
    val folderIds: List<Long>,
)

data class AudiumPreferences(
    val wifiAutoDownloadEnabled: Boolean = false,
    val autoDeletePlayedDownloads: Boolean = true,
    val defaultPlaybackSpeed: Float = 1.0f,
    val keepScreenAwakeInPlayer: Boolean = false,
)

data class FolderRemovalUndo(
    val episodeId: Long,
    val episodeTitle: String,
    val folderId: Long?,
    val previousIsListened: Boolean,
)

object FolderIcons {
    val options: List<Pair<String, String>> = listOf(
        "folder" to "General",
        "news" to "News",
        "history" to "History",
        "sports" to "Sports",
        "tech" to "Tech",
        "science" to "Science",
        "comedy" to "Comedy",
        "music" to "Music",
        "business" to "Business",
        "travel" to "Drive",
        "books" to "Books",
        "health" to "Wellness",
    )

    val quickPresets: List<Pair<String, String>> = listOf(
        "News" to "news",
        "History" to "history",
        "Sports" to "sports",
        "Tech" to "tech",
    )
}
