package com.example.data.repository

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.data.local.AudiumDao
import com.example.data.local.AudiumPreferences
import com.example.data.local.DownloadStatus
import com.example.data.local.EpisodeEntity
import com.example.data.local.EpisodeWithPodcast
import com.example.data.local.FolderEntity
import com.example.data.local.FolderEpisodeExclusionEntity
import com.example.data.local.FolderPodcastCrossRef
import com.example.data.local.FolderRemovalUndo
import com.example.data.local.FolderSummary
import com.example.data.local.LibraryStatsRow
import com.example.data.local.PodcastEntity
import com.example.data.local.PodcastWithMeta
import com.example.data.local.PreferencesRepository
import com.example.data.remote.ItunesApiService
import com.example.data.remote.ItunesPodcastDto
import com.example.data.remote.OpmlCodec
import com.example.data.remote.OpmlImportSummary
import com.example.data.remote.RssFeedParser
import com.example.playback.MediaIds
import com.example.workers.EpisodeDownloadWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import java.io.File

class PodcastRepository(
    private val context: Context,
    private val dao: AudiumDao,
    val preferencesRepository: PreferencesRepository,
    private val itunesApi: ItunesApiService,
    private val rssFeedParser: RssFeedParser,
) {
    private val workManager: WorkManager = WorkManager.getInstance(context)

    private val _libraryChanges = MutableSharedFlow<String>(extraBufferCapacity = 32)
    val libraryChanges: SharedFlow<String> = _libraryChanges.asSharedFlow()

    val preferences: Flow<AudiumPreferences> = preferencesRepository.preferences

    val folders: Flow<List<FolderEntity>> = dao.observeAllFolders()

    val allEpisodes: Flow<List<EpisodeWithPodcast>> = dao.observeAllEpisodesWithPodcast()

    val downloadQueueEpisodes: Flow<List<EpisodeWithPodcast>> = dao.observeDownloadQueueEpisodes()

    val continueListeningEpisodes: Flow<List<EpisodeWithPodcast>> = dao.observeContinueListeningEpisodes()

    val latestUnlistenedEpisodes: Flow<List<EpisodeWithPodcast>> = dao.observeLatestUnlistenedEpisodes()

    val libraryStats: Flow<LibraryStatsRow> = dao.observeLibraryStats()

    val folderSummaries: Flow<List<FolderSummary>> = combine(
        dao.observeAllFolders(),
        dao.observeFolderStats(),
        dao.observeAllFolderPodcastRefs(),
        dao.observeAllPodcasts(),
    ) { folders, stats, refs, podcasts ->
        val statsByFolder = stats.associateBy { it.folderId }
        val refsByFolder = refs.groupBy({ it.folderId }, { it.podcastId })
        val podcastById = podcasts.associateBy { it.id }

        folders.map { folder ->
            val st = statsByFolder[folder.id]
            val artworks = refsByFolder[folder.id].orEmpty()
                .mapNotNull { podcastById[it]?.artworkUrl }
                .filter { it.isNotBlank() }
                .distinct()
                .take(4)

            FolderSummary(
                folder = folder,
                podcastCount = st?.podcastCount ?: refsByFolder[folder.id]?.size ?: 0,
                unlistenedCount = st?.unlistenedCount ?: 0,
                downloadedCount = st?.downloadedCount ?: 0,
                previewArtworks = artworks,
                latestEpisodeAtMs = st?.latestEpisodeAtMs ?: 0L,
            )
        }
    }

    val podcastsWithMeta: Flow<List<PodcastWithMeta>> = combine(
        dao.observeAllPodcasts(),
        dao.observePodcastStats(),
        dao.observeAllFolderPodcastRefs(),
    ) { podcasts, stats, refs ->
        val statsByPodcast = stats.associateBy { it.podcastId }
        val foldersByPodcast = refs.groupBy({ it.podcastId }, { it.folderId })
        podcasts.map { podcast ->
            val st = statsByPodcast[podcast.id]
            PodcastWithMeta(
                podcast = podcast,
                unlistenedCount = st?.unlistenedCount ?: 0,
                totalCount = st?.totalCount ?: 0,
                folderIds = foldersByPodcast[podcast.id].orEmpty(),
            )
        }
    }

    fun observeEpisodeWithPodcast(episodeId: Long): Flow<EpisodeWithPodcast?> =
        dao.observeEpisodeWithPodcast(episodeId)

    fun observeFolder(folderId: Long): Flow<FolderEntity?> = dao.observeFolder(folderId)

    fun observeFolderEpisodes(folderId: Long): Flow<List<EpisodeWithPodcast>> =
        dao.observeFolderEpisodes(folderId)

    fun observePodcast(podcastId: Long): Flow<PodcastEntity?> = dao.observePodcast(podcastId)

    fun observePodcastEpisodes(podcastId: Long): Flow<List<EpisodeWithPodcast>> =
        dao.observePodcastEpisodes(podcastId)

    fun observePodcastIdsInFolder(folderId: Long): Flow<List<Long>> =
        dao.observePodcastIdsInFolder(folderId)

    fun observeFolderIdsForPodcast(podcastId: Long): Flow<List<Long>> =
        dao.observeFolderIdsForPodcast(podcastId)

    // ---------- Direct Suspend Reads (Android Auto & Workers) ----------

    suspend fun getAllFoldersOnce(): List<FolderEntity> = dao.getAllFoldersOnce()

    suspend fun getFolderOnce(folderId: Long): FolderEntity? = dao.getFolderOnce(folderId)

    suspend fun getFolderEpisodesOnce(folderId: Long): List<EpisodeWithPodcast> =
        dao.getFolderEpisodesOnce(folderId)

    suspend fun getAllPodcastsOnce(): List<PodcastEntity> = dao.getAllPodcastsOnce()

    suspend fun getPodcastsInFolderOnce(folderId: Long): List<PodcastEntity> =
        dao.getPodcastsInFolderOnce(folderId)

    suspend fun getPodcastOnce(podcastId: Long): PodcastEntity? = dao.getPodcastOnce(podcastId)

    suspend fun updatePodcastIntroSkip(podcastId: Long, seconds: Int) = withContext(Dispatchers.IO) {
        dao.updatePodcastIntroSkip(podcastId, seconds.coerceIn(0, 600))
    }

    suspend fun getPodcastEpisodesOnce(podcastId: Long): List<EpisodeWithPodcast> =
        dao.getPodcastEpisodesOnce(podcastId)

    suspend fun getDownloadedUnlistenedEpisodesOnce(): List<EpisodeWithPodcast> =
        dao.getDownloadedUnlistenedEpisodesOnce()

    suspend fun getEpisodeWithPodcastOnce(episodeId: Long): EpisodeWithPodcast? =
        dao.getEpisodeWithPodcastOnce(episodeId)

    suspend fun searchLocalEpisodes(query: String): List<EpisodeWithPodcast> =
        dao.searchLocalEpisodes(query.trim())

    // ---------- Discovery & RSS Subscriptions ----------

    suspend fun searchDirectory(query: String): List<ItunesPodcastDto> = withContext(Dispatchers.IO) {
        val cleaned = query.trim()
        if (cleaned.isEmpty()) return@withContext emptyList()
        itunesApi.searchPodcasts(term = cleaned).results.filter { !it.feedUrl.isNullOrBlank() }
    }

    suspend fun fetchRecommendedPodcasts(
        queryTerms: List<String>,
        excludedFeedUrls: Set<String>,
        limit: Int = 10,
    ): List<ItunesPodcastDto> = withContext(Dispatchers.IO) {
        val normalizedExcluded = excludedFeedUrls.map { it.trim().lowercase() }.toSet()
        val buckets = mutableListOf<List<ItunesPodcastDto>>()
        for (term in queryTerms.take(2)) {
            val cleaned = term.trim()
            if (cleaned.isEmpty()) continue
            val hits = runCatching {
                itunesApi.searchPodcasts(term = cleaned, limit = 12).results
            }.getOrDefault(emptyList())
                .filter { dto ->
                    val feed = dto.feedUrl?.trim()?.lowercase().orEmpty()
                    feed.isNotBlank() && feed !in normalizedExcluded
                }
            if (hits.isNotEmpty()) {
                buckets.add(hits)
            }
        }
        val merged = mutableListOf<ItunesPodcastDto>()
        val seenKeys = mutableSetOf<String>()
        val maxSize = buckets.maxOfOrNull { it.size } ?: 0
        for (idx in 0 until maxSize) {
            for (bucket in buckets) {
                if (idx < bucket.size) {
                    val candidate = bucket[idx]
                    val key = candidate.feedUrl?.trim()?.lowercase()
                        ?: candidate.collectionId?.toString()
                        ?: continue
                    if (seenKeys.add(key)) {
                        merged.add(candidate)
                        if (merged.size >= limit) return@withContext merged
                    }
                }
            }
        }
        merged
    }

    suspend fun previewPodcastFeed(feedUrl: String): com.example.data.remote.ParsedPodcastFeed =
        withContext(Dispatchers.IO) {
            rssFeedParser.fetchAndParse(feedUrl.trim())
        }

    suspend fun subscribeByFeedUrl(
        feedUrl: String,
        fallbackArtworkUrl: String = "",
    ): PodcastEntity = withContext(Dispatchers.IO) {
        val normalized = feedUrl.trim()
        val existing = dao.getPodcastByFeedUrl(normalized)
        if (existing != null) {
            refreshPodcastFeed(existing)
            return@withContext dao.getPodcastOnce(existing.id) ?: existing
        }

        val parsed = rssFeedParser.fetchAndParse(normalized)
        val podcastId = dao.insertPodcast(
            PodcastEntity(
                title = parsed.title,
                author = parsed.author,
                description = parsed.description,
                feedUrl = parsed.feedUrl,
                artworkUrl = parsed.artworkUrl.ifBlank { fallbackArtworkUrl },
                lastRefreshedAtMs = System.currentTimeMillis(),
            ),
        )

        val episodeEntities = parsed.episodes.map { ep ->
            EpisodeEntity(
                podcastId = podcastId,
                guid = ep.guid,
                title = ep.title,
                description = ep.description,
                audioUrl = ep.audioUrl,
                artworkUrl = ep.artworkUrl.ifBlank { parsed.artworkUrl.ifBlank { fallbackArtworkUrl } },
                publishedAtMs = ep.publishedAtMs,
                durationMs = ep.durationMs,
                fileSizeBytes = ep.fileSizeBytes,
            )
        }
        if (episodeEntities.isNotEmpty()) {
            dao.insertEpisodesIgnore(episodeEntities)
        }
        notifyLibraryChange(MediaIds.ROOT, MediaIds.SHOWS)
        dao.getPodcastOnce(podcastId)
            ?: throw IllegalStateException("Failed to load newly subscribed podcast.")
    }

    suspend fun unsubscribePodcast(podcastId: Long) = withContext(Dispatchers.IO) {
        val episodes = dao.getPodcastEpisodesOnce(podcastId)
        val folderIds = dao.getFolderIdsForPodcastOnce(podcastId)
        episodes.forEach { ep ->
            workManager.cancelUniqueWork(downloadWorkName(ep.id))
            deleteLocalAudioFile(ep.localFilePath)
        }
        dao.deletePodcast(podcastId)
        val targets = buildList {
            add(MediaIds.ROOT)
            add(MediaIds.SHOWS)
            add(MediaIds.DOWNLOADS)
            folderIds.forEach { add(MediaIds.folder(it)) }
        }
        notifyLibraryChange(*targets.toTypedArray())
    }

    suspend fun refreshAllFeeds(): Int = withContext(Dispatchers.IO) {
        val podcasts = dao.getAllPodcastsOnce()
        var newEpisodesTotal = 0
        for (podcast in podcasts) {
            runCatching {
                newEpisodesTotal += refreshPodcastFeed(podcast)
            }
        }
        newEpisodesTotal
    }

    suspend fun refreshPodcastFeed(podcast: PodcastEntity): Int = withContext(Dispatchers.IO) {
        val parsed = rssFeedParser.fetchAndParse(podcast.feedUrl)
        dao.updatePodcast(
            podcast.copy(
                title = parsed.title.ifBlank { podcast.title },
                author = parsed.author.ifBlank { podcast.author },
                description = parsed.description.ifBlank { podcast.description },
                artworkUrl = parsed.artworkUrl.ifBlank { podcast.artworkUrl },
                lastRefreshedAtMs = System.currentTimeMillis(),
            ),
        )
        val entities = parsed.episodes.map { ep ->
            EpisodeEntity(
                podcastId = podcast.id,
                guid = ep.guid,
                title = ep.title,
                description = ep.description,
                audioUrl = ep.audioUrl,
                artworkUrl = ep.artworkUrl.ifBlank { parsed.artworkUrl.ifBlank { podcast.artworkUrl } },
                publishedAtMs = ep.publishedAtMs,
                durationMs = ep.durationMs,
                fileSizeBytes = ep.fileSizeBytes,
            )
        }
        val insertResults = if (entities.isNotEmpty()) dao.insertEpisodesIgnore(entities) else emptyList()
        val newlyAddedPairs = entities.zip(insertResults).filter { (_, rowId) -> rowId > 0L }
        val newlyAddedIds = newlyAddedPairs.map { (_, rowId) -> rowId }

        val folderIds = dao.getFolderIdsForPodcastOnce(podcast.id)
        val prefs = preferencesRepository.getPreferencesOnce()
        val cutoffMs = prefs.downloadRetention.maxAgeMs?.let { System.currentTimeMillis() - it }

        if (newlyAddedPairs.isNotEmpty()) {
            val folders = folderIds.mapNotNull { dao.getFolderOnce(it) }
            val shouldAutoDownload = prefs.wifiAutoDownloadEnabled || folders.any { it.autoDownloadEnabled }
            if (shouldAutoDownload) {
                newlyAddedPairs
                    .filter { (ep, _) -> cutoffMs == null || ep.publishedAtMs == 0L || ep.publishedAtMs >= cutoffMs }
                    .take(3)
                    .forEach { (_, epId) ->
                        enqueueDownload(epId, requireUnmetered = true)
                    }
            }
        }
        if (cutoffMs != null) {
            pruneExpiredDownloads()
        }

        val targets = buildList {
            add(MediaIds.ROOT)
            add(MediaIds.show(podcast.id))
            folderIds.forEach { add(MediaIds.folder(it)) }
        }
        notifyLibraryChange(*targets.toTypedArray())
        newlyAddedIds.size
    }

    // ---------- Folders ----------

    suspend fun createFolder(
        name: String,
        iconKey: String,
        colorKey: String = "default",
        autoDownloadEnabled: Boolean,
    ): Long = withContext(Dispatchers.IO) {
        val nextSort = dao.getMaxFolderSortOrder() + 1
        val id = dao.insertFolder(
            FolderEntity(
                name = name.trim(),
                iconKey = iconKey,
                colorKey = colorKey,
                sortOrder = nextSort,
                autoDownloadEnabled = autoDownloadEnabled,
            ),
        )
        notifyLibraryChange(MediaIds.ROOT)
        id
    }

    suspend fun updateFolder(folder: FolderEntity) = withContext(Dispatchers.IO) {
        dao.updateFolder(folder.copy(name = folder.name.trim()))
        notifyLibraryChange(MediaIds.ROOT, MediaIds.folder(folder.id))
    }

    suspend fun deleteFolder(folderId: Long) = withContext(Dispatchers.IO) {
        dao.deleteFolder(folderId)
        notifyLibraryChange(MediaIds.ROOT)
    }

    suspend fun moveFolderOrder(orderedFolderIds: List<Long>) = withContext(Dispatchers.IO) {
        orderedFolderIds.forEachIndexed { index, folderId ->
            dao.updateFolderSortOrder(folderId, index)
        }
        notifyLibraryChange(MediaIds.ROOT)
    }

    suspend fun setPodcastFolders(podcastId: Long, folderIds: Set<Long>) = withContext(Dispatchers.IO) {
        val previous = dao.getFolderIdsForPodcastOnce(podcastId).toSet()
        dao.clearFoldersForPodcast(podcastId)
        folderIds.forEach { folderId ->
            dao.insertFolderPodcastRef(FolderPodcastCrossRef(folderId = folderId, podcastId = podcastId))
        }
        val affected = (previous + folderIds).map { MediaIds.folder(it) }
        notifyLibraryChange(MediaIds.ROOT, *affected.toTypedArray())
    }

    suspend fun setFolderPodcasts(folderId: Long, podcastIds: Set<Long>) = withContext(Dispatchers.IO) {
        val allPodcasts = dao.getAllPodcastsOnce()
        allPodcasts.forEach { podcast ->
            if (podcast.id in podcastIds) {
                dao.insertFolderPodcastRef(FolderPodcastCrossRef(folderId = folderId, podcastId = podcast.id))
            } else {
                dao.deleteFolderPodcastRef(folderId = folderId, podcastId = podcast.id)
            }
        }
        notifyLibraryChange(MediaIds.ROOT, MediaIds.folder(folderId))
    }

    // ---------- Episode Listened & Removal ----------

    suspend fun savePlaybackPosition(episodeId: Long, positionMs: Long) = withContext(Dispatchers.IO) {
        if (episodeId > 0L && positionMs >= 0L) {
            dao.updatePlaybackPosition(episodeId, positionMs)
        }
    }

    suspend fun markEpisodeListenedAndRemove(
        episodeId: Long,
        folderId: Long? = null,
    ): FolderRemovalUndo? = withContext(Dispatchers.IO) {
        val episode = dao.getEpisodeOnce(episodeId) ?: return@withContext null
        val previousListened = episode.isListened
        dao.updateListenedState(episodeId, true)

        val assignedFolderIds = dao.getFolderIdsForPodcastOnce(episode.podcastId)
        if (folderId != null) {
            dao.insertExclusion(FolderEpisodeExclusionEntity(folderId = folderId, episodeId = episodeId))
        } else {
            assignedFolderIds.forEach { fId ->
                dao.insertExclusion(FolderEpisodeExclusionEntity(folderId = fId, episodeId = episodeId))
            }
        }

        val prefs = preferencesRepository.getPreferencesOnce()
        if (prefs.autoDeletePlayedDownloads && !episode.localFilePath.isNullOrBlank()) {
            deleteEpisodeDownload(episodeId)
        }

        val targets = buildList {
            add(MediaIds.ROOT)
            add(MediaIds.DOWNLOADS)
            add(MediaIds.show(episode.podcastId))
            assignedFolderIds.forEach { add(MediaIds.folder(it)) }
        }
        notifyLibraryChange(*targets.toTypedArray())

        FolderRemovalUndo(
            episodeId = episode.id,
            episodeTitle = episode.title,
            folderId = folderId,
            previousIsListened = previousListened,
        )
    }

    suspend fun undoMarkListenedAndRemove(undo: FolderRemovalUndo) = withContext(Dispatchers.IO) {
        val episode = dao.getEpisodeOnce(undo.episodeId) ?: return@withContext
        dao.updateListenedState(undo.episodeId, undo.previousIsListened)
        if (undo.folderId != null) {
            dao.deleteExclusion(undo.folderId, undo.episodeId)
        } else {
            dao.deleteExclusionsForEpisode(undo.episodeId)
        }
        val folderIds = dao.getFolderIdsForPodcastOnce(episode.podcastId)
        val targets = buildList {
            add(MediaIds.ROOT)
            add(MediaIds.DOWNLOADS)
            add(MediaIds.show(episode.podcastId))
            folderIds.forEach { add(MediaIds.folder(it)) }
        }
        notifyLibraryChange(*targets.toTypedArray())
    }

    suspend fun toggleEpisodeListened(episodeId: Long, isListened: Boolean) = withContext(Dispatchers.IO) {
        val episode = dao.getEpisodeOnce(episodeId) ?: return@withContext
        dao.updateListenedState(episodeId, isListened)
        if (!isListened) {
            dao.deleteExclusionsForEpisode(episodeId)
        }
        val folderIds = dao.getFolderIdsForPodcastOnce(episode.podcastId)
        val targets = buildList {
            add(MediaIds.ROOT)
            add(MediaIds.DOWNLOADS)
            add(MediaIds.show(episode.podcastId))
            folderIds.forEach { add(MediaIds.folder(it)) }
        }
        notifyLibraryChange(*targets.toTypedArray())
    }

    // ---------- Offline Downloads ----------

    suspend fun enqueueDownload(
        episodeId: Long,
        requireUnmetered: Boolean = false,
    ) = withContext(Dispatchers.IO) {
        val episode = dao.getEpisodeOnce(episodeId) ?: return@withContext
        if (episode.downloadStatus == DownloadStatus.DOWNLOADED.name &&
            !episode.localFilePath.isNullOrBlank() &&
            File(episode.localFilePath).exists()
        ) {
            return@withContext
        }

        dao.updateDownloadProgress(
            episodeId = episodeId,
            status = DownloadStatus.QUEUED.name,
            progress = 0,
        )

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(
                if (requireUnmetered) NetworkType.UNMETERED else NetworkType.CONNECTED,
            )
            .build()

        val request = OneTimeWorkRequestBuilder<EpisodeDownloadWorker>()
            .setConstraints(constraints)
            .setInputData(workDataOf(EpisodeDownloadWorker.KEY_EPISODE_ID to episodeId))
            .addTag(EpisodeDownloadWorker.TAG_DOWNLOAD)
            .build()

        workManager.enqueueUniqueWork(
            downloadWorkName(episodeId),
            ExistingWorkPolicy.REPLACE,
            request,
        )
        notifyLibraryChange(MediaIds.DOWNLOADS)
    }

    suspend fun cancelDownload(episodeId: Long) = withContext(Dispatchers.IO) {
        workManager.cancelUniqueWork(downloadWorkName(episodeId))
        EpisodeDownloadWorker.cancelNotification(context, episodeId)
        val ep = dao.getEpisodeOnce(episodeId)
        deleteLocalAudioFile(ep?.localFilePath)
        dao.updateDownloadState(
            episodeId = episodeId,
            status = DownloadStatus.NOT_DOWNLOADED.name,
            progress = 0,
            localFilePath = null,
            fileSizeBytes = ep?.fileSizeBytes ?: 0L,
        )
        notifyLibraryChange(MediaIds.DOWNLOADS)
    }

    suspend fun deleteEpisodeDownload(episodeId: Long) = withContext(Dispatchers.IO) {
        workManager.cancelUniqueWork(downloadWorkName(episodeId))
        EpisodeDownloadWorker.cancelNotification(context, episodeId)
        val ep = dao.getEpisodeOnce(episodeId) ?: return@withContext
        deleteLocalAudioFile(ep.localFilePath)
        dao.updateDownloadState(
            episodeId = episodeId,
            status = DownloadStatus.NOT_DOWNLOADED.name,
            progress = 0,
            localFilePath = null,
            fileSizeBytes = ep.fileSizeBytes,
        )
        val folderIds = dao.getFolderIdsForPodcastOnce(ep.podcastId)
        notifyLibraryChange(
            MediaIds.DOWNLOADS,
            MediaIds.show(ep.podcastId),
            *folderIds.map { MediaIds.folder(it) }.toTypedArray(),
        )
    }

    suspend fun clearListenedDownloads(): Int = withContext(Dispatchers.IO) {
        val played = dao.getListenedDownloadedEpisodesOnce()
        played.forEach { deleteEpisodeDownload(it.id) }
        played.size
    }

    suspend fun pruneExpiredDownloads(): Int = withContext(Dispatchers.IO) {
        val maxAgeMs = preferencesRepository.getPreferencesOnce().downloadRetention.maxAgeMs
            ?: return@withContext 0
        val cutoffMs = System.currentTimeMillis() - maxAgeMs
        val expired = dao.getExpiredDownloadedEpisodesOnce(cutoffMs)
        expired.forEach { deleteEpisodeDownload(it.id) }
        expired.size
    }

    suspend fun notifyDownloadsChanged(episodeId: Long) = withContext(Dispatchers.IO) {
        val ep = dao.getEpisodeOnce(episodeId)
        val targets = buildList {
            add(MediaIds.ROOT)
            add(MediaIds.DOWNLOADS)
            if (ep != null) {
                add(MediaIds.show(ep.podcastId))
                dao.getFolderIdsForPodcastOnce(ep.podcastId).forEach { add(MediaIds.folder(it)) }
            }
        }
        notifyLibraryChange(*targets.toTypedArray())
    }

    // ---------- OPML Import / Export ----------

    suspend fun exportOpml(): String = withContext(Dispatchers.IO) {
        val folders = dao.getAllFoldersOnce()
        val podcasts = dao.getAllPodcastsOnce()
        val refs = dao.getAllFolderPodcastRefsOnce()
        OpmlCodec.serialize(folders, podcasts, refs)
    }

    suspend fun importOpml(
        xmlContent: String,
        onProgress: (current: Int, total: Int, title: String) -> Unit = { _, _, _ -> },
    ): OpmlImportSummary = withContext(Dispatchers.IO) {
        val document = OpmlCodec.parse(xmlContent)
        if (document.feeds.isEmpty() && document.folderNames.isEmpty()) {
            return@withContext OpmlImportSummary(0, 0, 0, 0)
        }

        val existingFolders = dao.getAllFoldersOnce().toMutableList()
        val folderIdByLowerName = existingFolders
            .associate { it.name.trim().lowercase() to it.id }
            .toMutableMap()
        var foldersCreated = 0

        for (folderName in document.folderNames) {
            val key = folderName.trim().lowercase()
            if (key.isNotEmpty() && key !in folderIdByLowerName) {
                val nextSort = dao.getMaxFolderSortOrder() + 1
                val newId = dao.insertFolder(
                    FolderEntity(
                        name = folderName.trim(),
                        iconKey = OpmlCodec.inferFolderIconKey(folderName),
                        colorKey = OpmlCodec.inferFolderColorKey(folderName),
                        sortOrder = nextSort,
                        autoDownloadEnabled = false,
                    ),
                )
                folderIdByLowerName[key] = newId
                foldersCreated++
            }
        }

        var imported = 0
        var alreadySubscribed = 0
        var failed = 0
        val affectedFolderIds = mutableSetOf<Long>()
        val total = document.feeds.size

        document.feeds.forEachIndexed { index, entry ->
            onProgress(index + 1, total, entry.title)
            val alreadyExists = dao.getPodcastByFeedUrl(entry.feedUrl) != null
            val result = runCatching {
                subscribeByFeedUrl(entry.feedUrl)
            }
            result.onSuccess { podcast ->
                if (alreadyExists) {
                    alreadySubscribed++
                } else {
                    imported++
                }
                for (folderName in entry.folderNames) {
                    val folderId = folderIdByLowerName[folderName.trim().lowercase()]
                    if (folderId != null) {
                        dao.insertFolderPodcastRef(
                            FolderPodcastCrossRef(folderId = folderId, podcastId = podcast.id),
                        )
                        affectedFolderIds.add(folderId)
                    }
                }
            }.onFailure {
                failed++
            }
        }

        val targets = buildList {
            add(MediaIds.ROOT)
            add(MediaIds.SHOWS)
            affectedFolderIds.forEach { add(MediaIds.folder(it)) }
        }
        notifyLibraryChange(*targets.toTypedArray())

        OpmlImportSummary(
            importedCount = imported,
            alreadySubscribedCount = alreadySubscribed,
            foldersCreatedCount = foldersCreated,
            failedCount = failed,
        )
    }

    fun getEpisodesDirectory(): File {
        return File(context.filesDir, "episodes").apply {
            if (!exists()) mkdirs()
        }
    }

    suspend fun reconcileMissingDownloads(): Int = withContext(Dispatchers.IO) {
        val downloaded = dao.getDownloadedEpisodesOnce()
        var resetCount = 0
        val affectedTargets = mutableSetOf<String>()
        for (episode in downloaded) {
            val path = episode.localFilePath
            val fileExists = !path.isNullOrBlank() && runCatching { File(path).exists() }.getOrDefault(false)
            if (!fileExists) {
                dao.updateDownloadState(
                    episodeId = episode.id,
                    status = DownloadStatus.NOT_DOWNLOADED.name,
                    progress = 0,
                    localFilePath = null,
                    fileSizeBytes = 0L,
                )
                affectedTargets.add(MediaIds.show(episode.podcastId))
                dao.getFolderIdsForPodcastOnce(episode.podcastId).forEach {
                    affectedTargets.add(MediaIds.folder(it))
                }
                resetCount++
            }
        }
        if (resetCount > 0) {
            affectedTargets.add(MediaIds.ROOT)
            affectedTargets.add(MediaIds.DOWNLOADS)
            notifyLibraryChange(*affectedTargets.toTypedArray())
        }
        resetCount
    }

    private fun deleteLocalAudioFile(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val file = File(path)
            if (file.exists()) file.delete()
        }
    }

    private fun downloadWorkName(episodeId: Long): String = "audium_download_$episodeId"

    private fun notifyLibraryChange(vararg parentIds: String) {
        parentIds.distinct().forEach { _libraryChanges.tryEmit(it) }
    }
}
