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
    val latestEpisodeAtMs: Long = 0L,
)

data class PodcastWithMeta(
    val podcast: PodcastEntity,
    val unlistenedCount: Int,
    val totalCount: Int,
    val folderIds: List<Long>,
)

enum class ThemeMode(val label: String) {
    SYSTEM("Match device"),
    LIGHT("Light"),
    DARK("Dark"),
    TRUE_BLACK("True Black"),
}

enum class AutoFolderSortOrder(val label: String) {
    NEWEST_FIRST("Newest first"),
    ALPHABETICAL("Alphabetical"),
    MANUAL("Manual"),
}

enum class DownloadRetention(
    val label: String,
    val maxAgeMs: Long?,
) {
    LAST_2_DAYS("Last 2 days", 2L * 24 * 60 * 60 * 1000L),
    LAST_7_DAYS("Last 7 days", 7L * 24 * 60 * 60 * 1000L),
    LAST_30_DAYS("Last 30 days", 30L * 24 * 60 * 60 * 1000L),
    ALL("All", null),
}

fun sortFolderSummaries(
    summaries: List<FolderSummary>,
    sortOrder: AutoFolderSortOrder,
): List<FolderSummary> = when (sortOrder) {
    AutoFolderSortOrder.NEWEST_FIRST -> summaries.sortedWith(
        compareByDescending<FolderSummary> { it.latestEpisodeAtMs }
            .thenByDescending { it.folder.createdAtMs }
            .thenBy { it.folder.name.lowercase() },
    )
    AutoFolderSortOrder.ALPHABETICAL -> summaries.sortedBy { it.folder.name.lowercase() }
    AutoFolderSortOrder.MANUAL -> summaries.sortedWith(
        compareBy<FolderSummary> { it.folder.sortOrder }
            .thenBy { it.folder.createdAtMs },
    )
}

data class FolderStatRow(
    val folderId: Long,
    val podcastCount: Int,
    val unlistenedCount: Int,
    val downloadedCount: Int,
    val latestEpisodeAtMs: Long = 0L,
)

data class PodcastStatRow(
    val podcastId: Long,
    val unlistenedCount: Int,
    val totalCount: Int,
)

data class LibraryStatsRow(
    val podcastCount: Int = 0,
    val folderCount: Int = 0,
    val listenedEpisodeCount: Int = 0,
    val unlistenedEpisodeCount: Int = 0,
    val downloadedEpisodeCount: Int = 0,
    val downloadedBytes: Long = 0L,
)

enum class NavTab(val route: String, val label: String) {
    HOME("home", "Home"),
    FOLDERS("folders", "Folders"),
    DISCOVER("discover", "Discover"),
    SHOWS("shows", "Shows"),
    DOWNLOADS("downloads", "Downloads");

    companion object {
        val DEFAULT_ORDER: List<NavTab> = listOf(HOME, FOLDERS, DISCOVER, SHOWS, DOWNLOADS)
        const val MIN_VISIBLE_TABS = 2

        fun fromStorageKey(key: String): NavTab? =
            entries.firstOrNull { it.name.equals(key.trim(), ignoreCase = true) }

        fun parseOrder(raw: String?): List<NavTab> {
            val parsed = raw
                ?.split(',')
                ?.mapNotNull(::fromStorageKey)
                ?.distinct()
                .orEmpty()
            return (parsed + DEFAULT_ORDER).distinct()
        }

        fun parseHidden(raw: String?): Set<NavTab> =
            raw?.split(',')
                ?.mapNotNull(::fromStorageKey)
                ?.toSet()
                .orEmpty()
        }
}

data class AudiumPreferences(
    val wifiAutoDownloadEnabled: Boolean = false,
    val autoDeletePlayedDownloads: Boolean = true,
    val downloadRetention: DownloadRetention = DownloadRetention.ALL,
    val defaultPlaybackSpeed: Float = 1.0f,
    val keepScreenAwakeInPlayer: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val useTrueBlackInDarkMode: Boolean = false,
    val useDynamicColor: Boolean = false,
    val showsGridView: Boolean = false,
    val foldersGridView: Boolean = false,
    val autoFolderSortOrder: AutoFolderSortOrder = AutoFolderSortOrder.NEWEST_FIRST,
    val navTabOrder: List<NavTab> = NavTab.DEFAULT_ORDER,
    val hiddenNavTabs: Set<NavTab> = emptySet(),
    val skipBackSeconds: Int = 10,
    val skipForwardSeconds: Int = 30,
    val autoPlayNextEpisode: Boolean = false,
    val totalListenedSeconds: Long = 0L,
) {
    val visibleNavTabs: List<NavTab>
        get() {
            val visible = navTabOrder.filter { it !in hiddenNavTabs }
            return if (visible.size >= NavTab.MIN_VISIBLE_TABS) {
                visible
            } else {
                (visible + navTabOrder).distinct().take(NavTab.MIN_VISIBLE_TABS)
            }
        }
}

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

object FolderColors {
    val options: List<Pair<String, String>> = listOf(
        "default" to "Theme",
        "red" to "Crimson",
        "orange" to "Amber",
        "yellow" to "Gold",
        "green" to "Emerald",
        "teal" to "Teal",
        "blue" to "Ocean",
        "indigo" to "Indigo",
        "purple" to "Plum",
        "pink" to "Rose",
    )
}
