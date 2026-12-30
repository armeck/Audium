package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AudiumDao {

    // ---------- Folders ----------

    @Query("SELECT * FROM folders ORDER BY sortOrder ASC, createdAtMs ASC")
    fun observeAllFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders ORDER BY sortOrder ASC, createdAtMs ASC")
    suspend fun getAllFoldersOnce(): List<FolderEntity>

    @Query("SELECT * FROM folders WHERE id = :folderId")
    fun observeFolder(folderId: Long): Flow<FolderEntity?>

    @Query("SELECT * FROM folders WHERE id = :folderId")
    suspend fun getFolderOnce(folderId: Long): FolderEntity?

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM folders")
    suspend fun getMaxFolderSortOrder(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertFolder(folder: FolderEntity): Long

    @Update
    suspend fun updateFolder(folder: FolderEntity)

    @Query("DELETE FROM folders WHERE id = :folderId")
    suspend fun deleteFolder(folderId: Long)

    @Query("UPDATE folders SET sortOrder = :sortOrder WHERE id = :folderId")
    suspend fun updateFolderSortOrder(folderId: Long, sortOrder: Int)

    // ---------- Podcasts ----------

    @Query("SELECT * FROM podcasts ORDER BY title COLLATE NOCASE ASC")
    fun observeAllPodcasts(): Flow<List<PodcastEntity>>

    @Query("SELECT * FROM podcasts ORDER BY title COLLATE NOCASE ASC")
    suspend fun getAllPodcastsOnce(): List<PodcastEntity>

    @Query("SELECT * FROM podcasts WHERE id = :podcastId")
    fun observePodcast(podcastId: Long): Flow<PodcastEntity?>

    @Query("SELECT * FROM podcasts WHERE id = :podcastId")
    suspend fun getPodcastOnce(podcastId: Long): PodcastEntity?

    @Query("SELECT * FROM podcasts WHERE feedUrl = :feedUrl LIMIT 1")
    suspend fun getPodcastByFeedUrl(feedUrl: String): PodcastEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPodcast(podcast: PodcastEntity): Long

    @Update
    suspend fun updatePodcast(podcast: PodcastEntity)

    @Query("DELETE FROM podcasts WHERE id = :podcastId")
    suspend fun deletePodcast(podcastId: Long)

    @Query("UPDATE podcasts SET introSkipSeconds = :seconds WHERE id = :podcastId")
    suspend fun updatePodcastIntroSkip(podcastId: Long, seconds: Int)

    @Query(
        """
        SELECT p.*
        FROM podcasts p
        INNER JOIN folder_podcast_cross_ref fp ON fp.podcastId = p.id
        WHERE fp.folderId = :folderId
        ORDER BY p.title COLLATE NOCASE ASC
        """,
    )
    suspend fun getPodcastsInFolderOnce(folderId: Long): List<PodcastEntity>

    @Query(
        """
        SELECT
            (SELECT COUNT(*) FROM podcasts) AS podcastCount,
            (SELECT COUNT(*) FROM folders) AS folderCount,
            (SELECT COUNT(*) FROM episodes WHERE isListened = 1) AS listenedEpisodeCount,
            (SELECT COUNT(*) FROM episodes WHERE isListened = 0) AS unlistenedEpisodeCount,
            (SELECT COUNT(*) FROM episodes WHERE downloadStatus = 'DOWNLOADED' AND localFilePath IS NOT NULL) AS downloadedEpisodeCount,
            (SELECT COALESCE(SUM(fileSizeBytes), 0) FROM episodes WHERE downloadStatus = 'DOWNLOADED' AND localFilePath IS NOT NULL) AS downloadedBytes
        """,
    )
    fun observeLibraryStats(): Flow<LibraryStatsRow>

    // ---------- Folder <-> Podcast CrossRef ----------

    @Query("SELECT * FROM folder_podcast_cross_ref")
    fun observeAllFolderPodcastRefs(): Flow<List<FolderPodcastCrossRef>>

    @Query("SELECT * FROM folder_podcast_cross_ref")
    suspend fun getAllFolderPodcastRefsOnce(): List<FolderPodcastCrossRef>

    @Query("SELECT podcastId FROM folder_podcast_cross_ref WHERE folderId = :folderId")
    fun observePodcastIdsInFolder(folderId: Long): Flow<List<Long>>

    @Query("SELECT folderId FROM folder_podcast_cross_ref WHERE podcastId = :podcastId")
    fun observeFolderIdsForPodcast(podcastId: Long): Flow<List<Long>>

    @Query("SELECT folderId FROM folder_podcast_cross_ref WHERE podcastId = :podcastId")
    suspend fun getFolderIdsForPodcastOnce(podcastId: Long): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFolderPodcastRef(ref: FolderPodcastCrossRef)

    @Query("DELETE FROM folder_podcast_cross_ref WHERE folderId = :folderId AND podcastId = :podcastId")
    suspend fun deleteFolderPodcastRef(folderId: Long, podcastId: Long)

    @Query("DELETE FROM folder_podcast_cross_ref WHERE podcastId = :podcastId")
    suspend fun clearFoldersForPodcast(podcastId: Long)

    // ---------- Episodes ----------

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEpisodesIgnore(episodes: List<EpisodeEntity>): List<Long>

    @Query(
        """
        SELECT e.*, p.title AS podcastTitle, p.author AS podcastAuthor, p.artworkUrl AS podcastArtworkUrl
        FROM episodes e
        INNER JOIN podcasts p ON e.podcastId = p.id
        ORDER BY e.publishedAtMs DESC
        """,
    )
    fun observeAllEpisodesWithPodcast(): Flow<List<EpisodeWithPodcast>>

    @Query(
        """
        SELECT f.id AS folderId,
               COUNT(DISTINCT fp.podcastId) AS podcastCount,
               COUNT(DISTINCT CASE
                 WHEN e.id IS NOT NULL AND e.isListened = 0 AND ex.episodeId IS NULL THEN e.id
               END) AS unlistenedCount,
               COUNT(DISTINCT CASE
                 WHEN e.id IS NOT NULL AND e.isListened = 0 AND ex.episodeId IS NULL
                      AND e.downloadStatus = 'DOWNLOADED' AND e.localFilePath IS NOT NULL THEN e.id
               END) AS downloadedCount,
               COALESCE(MAX(CASE
                 WHEN e.id IS NOT NULL AND e.isListened = 0 AND ex.episodeId IS NULL THEN e.publishedAtMs
               END), 0) AS latestEpisodeAtMs
        FROM folders f
        LEFT JOIN folder_podcast_cross_ref fp ON fp.folderId = f.id
        LEFT JOIN episodes e ON e.podcastId = fp.podcastId
        LEFT JOIN folder_episode_exclusions ex ON ex.folderId = f.id AND ex.episodeId = e.id
        GROUP BY f.id
        """,
    )
    fun observeFolderStats(): Flow<List<FolderStatRow>>

    @Query(
        """
        SELECT p.id AS podcastId,
               COUNT(CASE WHEN e.id IS NOT NULL AND e.isListened = 0 THEN 1 END) AS unlistenedCount,
               COUNT(e.id) AS totalCount
        FROM podcasts p
        LEFT JOIN episodes e ON e.podcastId = p.id
        GROUP BY p.id
        """,
    )
    fun observePodcastStats(): Flow<List<PodcastStatRow>>

    @Query(
        """
        SELECT e.*, p.title AS podcastTitle, p.author AS podcastAuthor, p.artworkUrl AS podcastArtworkUrl
        FROM episodes e
        INNER JOIN podcasts p ON e.podcastId = p.id
        INNER JOIN folder_podcast_cross_ref fp ON fp.podcastId = e.podcastId
        WHERE fp.folderId = :folderId
          AND e.isListened = 0
          AND NOT EXISTS (
            SELECT 1 FROM folder_episode_exclusions ex
            WHERE ex.folderId = :folderId AND ex.episodeId = e.id
          )
        ORDER BY e.publishedAtMs DESC
        LIMIT 150
        """,
    )
    fun observeFolderEpisodes(folderId: Long): Flow<List<EpisodeWithPodcast>>

    @Query(
        """
        SELECT e.*, p.title AS podcastTitle, p.author AS podcastAuthor, p.artworkUrl AS podcastArtworkUrl
        FROM episodes e
        INNER JOIN podcasts p ON e.podcastId = p.id
        INNER JOIN folder_podcast_cross_ref fp ON fp.podcastId = e.podcastId
        WHERE fp.folderId = :folderId
          AND e.isListened = 0
          AND NOT EXISTS (
            SELECT 1 FROM folder_episode_exclusions ex
            WHERE ex.folderId = :folderId AND ex.episodeId = e.id
          )
        ORDER BY e.publishedAtMs DESC
        LIMIT 100
        """,
    )
    suspend fun getFolderEpisodesOnce(folderId: Long): List<EpisodeWithPodcast>

    @Query(
        """
        SELECT e.*, p.title AS podcastTitle, p.author AS podcastAuthor, p.artworkUrl AS podcastArtworkUrl
        FROM episodes e
        INNER JOIN podcasts p ON e.podcastId = p.id
        WHERE e.podcastId = :podcastId
        ORDER BY e.publishedAtMs DESC
        LIMIT 200
        """,
    )
    fun observePodcastEpisodes(podcastId: Long): Flow<List<EpisodeWithPodcast>>

    @Query(
        """
        SELECT e.*, p.title AS podcastTitle, p.author AS podcastAuthor, p.artworkUrl AS podcastArtworkUrl
        FROM episodes e
        INNER JOIN podcasts p ON e.podcastId = p.id
        WHERE e.podcastId = :podcastId
        ORDER BY e.publishedAtMs DESC
        LIMIT 200
        """,
    )
    suspend fun getPodcastEpisodesOnce(podcastId: Long): List<EpisodeWithPodcast>

    @Query(
        """
        SELECT e.*, p.title AS podcastTitle, p.author AS podcastAuthor, p.artworkUrl AS podcastArtworkUrl
        FROM episodes e
        INNER JOIN podcasts p ON e.podcastId = p.id
        WHERE e.downloadStatus IN ('DOWNLOADED', 'DOWNLOADING', 'QUEUED', 'FAILED')
        ORDER BY e.publishedAtMs DESC
        LIMIT 200
        """,
    )
    fun observeDownloadQueueEpisodes(): Flow<List<EpisodeWithPodcast>>

    @Query(
        """
        SELECT e.*, p.title AS podcastTitle, p.author AS podcastAuthor, p.artworkUrl AS podcastArtworkUrl
        FROM episodes e
        INNER JOIN podcasts p ON e.podcastId = p.id
        WHERE e.downloadStatus = 'DOWNLOADED' AND e.isListened = 0
        ORDER BY e.publishedAtMs DESC
        LIMIT 100
        """,
    )
    suspend fun getDownloadedUnlistenedEpisodesOnce(): List<EpisodeWithPodcast>

    @Query(
        """
        SELECT e.*, p.title AS podcastTitle, p.author AS podcastAuthor, p.artworkUrl AS podcastArtworkUrl
        FROM episodes e
        INNER JOIN podcasts p ON e.podcastId = p.id
        WHERE e.isListened = 0 AND e.playbackPositionMs > 0
        ORDER BY e.publishedAtMs DESC
        LIMIT 10
        """,
    )
    fun observeContinueListeningEpisodes(): Flow<List<EpisodeWithPodcast>>

    @Query(
        """
        SELECT e.*, p.title AS podcastTitle, p.author AS podcastAuthor, p.artworkUrl AS podcastArtworkUrl
        FROM episodes e
        INNER JOIN podcasts p ON e.podcastId = p.id
        WHERE e.isListened = 0
        ORDER BY e.publishedAtMs DESC
        LIMIT 12
        """,
    )
    fun observeLatestUnlistenedEpisodes(): Flow<List<EpisodeWithPodcast>>

    @Query(
        """
        SELECT e.*, p.title AS podcastTitle, p.author AS podcastAuthor, p.artworkUrl AS podcastArtworkUrl
        FROM episodes e
        INNER JOIN podcasts p ON e.podcastId = p.id
        WHERE e.id = :episodeId
        LIMIT 1
        """,
    )
    fun observeEpisodeWithPodcast(episodeId: Long): Flow<EpisodeWithPodcast?>

    @Query(
        """
        SELECT e.*, p.title AS podcastTitle, p.author AS podcastAuthor, p.artworkUrl AS podcastArtworkUrl
        FROM episodes e
        INNER JOIN podcasts p ON e.podcastId = p.id
        WHERE e.id = :episodeId
        LIMIT 1
        """,
    )
    suspend fun getEpisodeWithPodcastOnce(episodeId: Long): EpisodeWithPodcast?

    @Query(
        """
        SELECT e.*, p.title AS podcastTitle, p.author AS podcastAuthor, p.artworkUrl AS podcastArtworkUrl
        FROM episodes e
        INNER JOIN podcasts p ON e.podcastId = p.id
        WHERE e.title LIKE '%' || :query || '%'
           OR p.title LIKE '%' || :query || '%'
           OR p.author LIKE '%' || :query || '%'
        ORDER BY e.publishedAtMs DESC
        LIMIT 30
        """,
    )
    suspend fun searchLocalEpisodes(query: String): List<EpisodeWithPodcast>

    @Query("SELECT * FROM episodes WHERE id = :episodeId LIMIT 1")
    suspend fun getEpisodeOnce(episodeId: Long): EpisodeEntity?

    @Query("SELECT * FROM episodes WHERE downloadStatus = 'DOWNLOADED'")
    suspend fun getDownloadedEpisodesOnce(): List<EpisodeEntity>

    @Query("SELECT * FROM episodes WHERE downloadStatus = 'DOWNLOADED' AND isListened = 1")
    suspend fun getListenedDownloadedEpisodesOnce(): List<EpisodeEntity>

    @Query("SELECT * FROM episodes WHERE downloadStatus = 'DOWNLOADED' AND publishedAtMs > 0 AND publishedAtMs < :cutoffMs")
    suspend fun getExpiredDownloadedEpisodesOnce(cutoffMs: Long): List<EpisodeEntity>

    @Query("UPDATE episodes SET playbackPositionMs = :positionMs WHERE id = :episodeId")
    suspend fun updatePlaybackPosition(episodeId: Long, positionMs: Long)

    @Query("UPDATE episodes SET isListened = :isListened, playbackPositionMs = CASE WHEN :isListened THEN 0 ELSE playbackPositionMs END WHERE id = :episodeId")
    suspend fun updateListenedState(episodeId: Long, isListened: Boolean)

    @Query("UPDATE episodes SET downloadStatus = :status, downloadProgress = :progress, localFilePath = :localFilePath, fileSizeBytes = :fileSizeBytes WHERE id = :episodeId")
    suspend fun updateDownloadState(
        episodeId: Long,
        status: String,
        progress: Int,
        localFilePath: String?,
        fileSizeBytes: Long,
    )

    @Query("UPDATE episodes SET downloadStatus = :status, downloadProgress = :progress WHERE id = :episodeId")
    suspend fun updateDownloadProgress(episodeId: Long, status: String, progress: Int)

    // ---------- Folder Episode Exclusions ----------

    @Query("SELECT * FROM folder_episode_exclusions")
    fun observeAllExclusions(): Flow<List<FolderEpisodeExclusionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExclusion(exclusion: FolderEpisodeExclusionEntity)

    @Query("DELETE FROM folder_episode_exclusions WHERE folderId = :folderId AND episodeId = :episodeId")
    suspend fun deleteExclusion(folderId: Long, episodeId: Long)

    @Query("DELETE FROM folder_episode_exclusions WHERE episodeId = :episodeId")
    suspend fun deleteExclusionsForEpisode(episodeId: Long)
}
