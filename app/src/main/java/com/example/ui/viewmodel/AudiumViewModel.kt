package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AudiumApplication
import com.example.data.local.AudiumPreferences
import com.example.data.local.EpisodeWithPodcast
import com.example.data.local.FolderEntity
import com.example.data.local.FolderRemovalUndo
import com.example.data.local.FolderSummary
import com.example.data.local.PodcastEntity
import com.example.data.local.PodcastWithMeta
import com.example.data.remote.ItunesPodcastDto
import com.example.playback.PlaybackUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface OpmlTransferState {
    data object Idle : OpmlTransferState
    data class Importing(val current: Int, val total: Int, val currentTitle: String) : OpmlTransferState
    data object Exporting : OpmlTransferState
}

sealed interface DiscoverUiState {
    data object Idle : DiscoverUiState
    data object Loading : DiscoverUiState
    data class Success(val query: String, val results: List<ItunesPodcastDto>) : DiscoverUiState
    data class Empty(val query: String) : DiscoverUiState
    data class Error(val message: String) : DiscoverUiState
}

sealed interface UiMessageEvent {
    data class Info(val message: String) : UiMessageEvent
    data class RemovalWithUndo(val message: String, val undo: FolderRemovalUndo) : UiMessageEvent
    data class PodcastSubscribed(val podcast: PodcastEntity) : UiMessageEvent
}

class AudiumViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as AudiumApplication
    private val repository = app.repository
    private val playbackController = app.playbackController

    val folders: StateFlow<List<FolderEntity>> = repository.folders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val folderSummaries: StateFlow<List<FolderSummary>> = repository.folderSummaries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val podcastsWithMeta: StateFlow<List<PodcastWithMeta>> = repository.podcastsWithMeta
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val subscribedFeedUrls: StateFlow<Set<String>> = podcastsWithMeta
        .map { list -> list.map { it.podcast.feedUrl }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val downloadQueueEpisodes: StateFlow<List<EpisodeWithPodcast>> = repository.downloadQueueEpisodes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allEpisodes: StateFlow<List<EpisodeWithPodcast>> = repository.allEpisodes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val preferences: StateFlow<AudiumPreferences> = repository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AudiumPreferences())

    val playbackState: StateFlow<PlaybackUiState> = playbackController.state

    private val _discoverState = MutableStateFlow<DiscoverUiState>(DiscoverUiState.Idle)
    val discoverState: StateFlow<DiscoverUiState> = _discoverState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _isSubscribingFeed = MutableStateFlow<String?>(null)
    val isSubscribingFeed: StateFlow<String?> = _isSubscribingFeed.asStateFlow()

    private val _opmlState = MutableStateFlow<OpmlTransferState>(OpmlTransferState.Idle)
    val opmlState: StateFlow<OpmlTransferState> = _opmlState.asStateFlow()

    private val _events = MutableSharedFlow<UiMessageEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<UiMessageEvent> = _events.asSharedFlow()

    private var searchJob: Job? = null

    init {
        playbackController.connect()
    }

    fun observeFolder(folderId: Long) = repository.observeFolder(folderId)

    fun observeFolderEpisodes(folderId: Long) = repository.observeFolderEpisodes(folderId)

    fun observePodcastIdsInFolder(folderId: Long) = repository.observePodcastIdsInFolder(folderId)

    fun observePodcast(podcastId: Long) = repository.observePodcast(podcastId)

    fun observePodcastEpisodes(podcastId: Long) = repository.observePodcastEpisodes(podcastId)

    fun observeFolderIdsForPodcast(podcastId: Long) = repository.observeFolderIdsForPodcast(podcastId)

    // ---------- Discovery & RSS ----------

    fun searchDirectory(query: String) {
        val trimmed = query.trim()
        searchJob?.cancel()
        if (trimmed.isEmpty()) {
            _discoverState.value = DiscoverUiState.Idle
            return
        }
        searchJob = viewModelScope.launch {
            _discoverState.value = DiscoverUiState.Loading
            runCatching {
                repository.searchDirectory(trimmed)
            }.onSuccess { results ->
                _discoverState.value = if (results.isEmpty()) {
                    DiscoverUiState.Empty(trimmed)
                } else {
                    DiscoverUiState.Success(trimmed, results)
                }
            }.onFailure { err ->
                _discoverState.value = DiscoverUiState.Error(
                    err.localizedMessage ?: "Couldn't reach the podcast directory. Check your connection.",
                )
            }
        }
    }

    fun subscribeByFeedUrl(feedUrl: String, fallbackArtworkUrl: String = "") {
        val trimmed = feedUrl.trim()
        if (trimmed.isEmpty()) {
            _events.tryEmit(UiMessageEvent.Info("Enter a valid RSS feed URL."))
            return
        }
        viewModelScope.launch {
            _isSubscribingFeed.value = trimmed
            runCatching {
                repository.subscribeByFeedUrl(trimmed, fallbackArtworkUrl)
            }.onSuccess { podcast ->
                _events.tryEmit(UiMessageEvent.PodcastSubscribed(podcast))
            }.onFailure { err ->
                _events.tryEmit(
                    UiMessageEvent.Info(err.localizedMessage ?: "Could not load that RSS feed."),
                )
            }
            _isSubscribingFeed.value = null
        }
    }

    fun unsubscribePodcast(podcastId: Long, title: String) {
        viewModelScope.launch {
            repository.unsubscribePodcast(podcastId)
            _events.tryEmit(UiMessageEvent.Info("Unsubscribed from $title"))
        }
    }

    fun refreshAllFeeds() {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            runCatching {
                repository.refreshAllFeeds()
            }.onSuccess { count ->
                val message = when (count) {
                    0 -> "All feeds are up to date"
                    1 -> "1 new episode added"
                    else -> "$count new episodes added"
                }
                _events.tryEmit(UiMessageEvent.Info(message))
            }.onFailure {
                _events.tryEmit(UiMessageEvent.Info("Couldn't refresh feeds right now."))
            }
            _isRefreshing.value = false
        }
    }

    // ---------- Folders ----------

    fun createFolder(name: String, iconKey: String, autoDownloadEnabled: Boolean) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.createFolder(trimmed, iconKey, autoDownloadEnabled)
            _events.tryEmit(UiMessageEvent.Info("Created folder \"$trimmed\""))
        }
    }

    fun updateFolder(folder: FolderEntity) {
        if (folder.name.isBlank()) return
        viewModelScope.launch {
            repository.updateFolder(folder)
            _events.tryEmit(UiMessageEvent.Info("Updated \"${folder.name}\""))
        }
    }

    fun deleteFolder(folder: FolderEntity) {
        viewModelScope.launch {
            repository.deleteFolder(folder.id)
            _events.tryEmit(UiMessageEvent.Info("Deleted folder \"${folder.name}\""))
        }
    }

    fun moveFolderUp(folderId: Long) {
        val current = folders.value.map { it.id }.toMutableList()
        val idx = current.indexOf(folderId)
        if (idx > 0) {
            val tmp = current[idx - 1]
            current[idx - 1] = current[idx]
            current[idx] = tmp
            viewModelScope.launch { repository.moveFolderOrder(current) }
        }
    }

    fun moveFolderDown(folderId: Long) {
        val current = folders.value.map { it.id }.toMutableList()
        val idx = current.indexOf(folderId)
        if (idx in 0 until current.lastIndex) {
            val tmp = current[idx + 1]
            current[idx + 1] = current[idx]
            current[idx] = tmp
            viewModelScope.launch { repository.moveFolderOrder(current) }
        }
    }

    fun setPodcastFolders(podcastId: Long, folderIds: Set<Long>) {
        viewModelScope.launch {
            repository.setPodcastFolders(podcastId, folderIds)
            _events.tryEmit(UiMessageEvent.Info("Folder assignments saved"))
        }
    }

    fun setFolderPodcasts(folderId: Long, podcastIds: Set<Long>) {
        viewModelScope.launch {
            repository.setFolderPodcasts(folderId, podcastIds)
            _events.tryEmit(UiMessageEvent.Info("Folder shows updated"))
        }
    }

    // ---------- Playback & Listened Removal ----------

    fun playEpisode(
        episode: EpisodeWithPodcast,
        queue: List<EpisodeWithPodcast>,
        folderId: Long? = null,
    ) {
        playbackController.playEpisode(episode, queue, folderId)
    }

    fun togglePlayPause() = playbackController.togglePlayPause()

    fun seekBack15() = playbackController.seekBack15()

    fun seekForward30() = playbackController.seekForward30()

    fun seekTo(positionMs: Long) = playbackController.seekTo(positionMs)

    fun setPlaybackSpeed(speed: Float) {
        playbackController.setPlaybackSpeed(speed)
        viewModelScope.launch { repository.preferencesRepository.setDefaultPlaybackSpeed(speed) }
    }

    fun markListenedAndRemove(episodeId: Long, folderId: Long?) {
        val isActive = playbackState.value.activeEpisodeId == episodeId
        viewModelScope.launch {
            if (isActive) {
                playbackController.markListenedAndRemove(episodeId, folderId)
                _events.tryEmit(
                    UiMessageEvent.RemovalWithUndo(
                        message = "Marked listened & removed",
                        undo = FolderRemovalUndo(
                            episodeId = episodeId,
                            episodeTitle = playbackState.value.title,
                            folderId = folderId,
                            previousIsListened = false,
                        ),
                    ),
                )
            } else {
                val undo = repository.markEpisodeListenedAndRemove(episodeId, folderId)
                if (undo != null) {
                    _events.tryEmit(
                        UiMessageEvent.RemovalWithUndo(
                            message = "Marked listened & removed",
                            undo = undo,
                        ),
                    )
                }
            }
        }
    }

    fun undoRemoval(undo: FolderRemovalUndo) {
        viewModelScope.launch {
            repository.undoMarkListenedAndRemove(undo)
            _events.tryEmit(UiMessageEvent.Info("Restored episode"))
        }
    }

    fun toggleEpisodeListened(episodeId: Long, isListened: Boolean) {
        viewModelScope.launch {
            repository.toggleEpisodeListened(episodeId, isListened)
        }
    }

    // ---------- Offline Downloads ----------

    fun downloadEpisode(episodeId: Long) {
        viewModelScope.launch {
            repository.enqueueDownload(episodeId, requireUnmetered = false)
            _events.tryEmit(UiMessageEvent.Info("Download queued"))
        }
    }

    fun cancelDownload(episodeId: Long) {
        viewModelScope.launch {
            repository.cancelDownload(episodeId)
        }
    }

    fun deleteDownload(episodeId: Long) {
        viewModelScope.launch {
            repository.deleteEpisodeDownload(episodeId)
            _events.tryEmit(UiMessageEvent.Info("Download deleted"))
        }
    }

    fun clearListenedDownloads() {
        viewModelScope.launch {
            val count = repository.clearListenedDownloads()
            val message = when (count) {
                0 -> "No listened downloads to clear"
                1 -> "Cleared 1 listened download"
                else -> "Cleared $count listened downloads"
            }
            _events.tryEmit(UiMessageEvent.Info(message))
        }
    }

    // ---------- Settings ----------

    fun setWifiAutoDownload(enabled: Boolean) {
        viewModelScope.launch { repository.preferencesRepository.setWifiAutoDownload(enabled) }
    }

    fun setAutoDeletePlayed(enabled: Boolean) {
        viewModelScope.launch { repository.preferencesRepository.setAutoDeletePlayed(enabled) }
    }

    fun setKeepScreenAwake(enabled: Boolean) {
        viewModelScope.launch { repository.preferencesRepository.setKeepScreenAwake(enabled) }
    }

    // ---------- OPML Import / Export ----------

    fun importOpmlFromUri(uri: Uri) {
        if (_opmlState.value !is OpmlTransferState.Idle) return
        viewModelScope.launch {
            _opmlState.value = OpmlTransferState.Importing(0, 0, "Reading OPML file...")
            runCatching {
                val xmlContent = withContext(Dispatchers.IO) {
                    app.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: throw IllegalStateException("Could not open the selected file.")
                }
                repository.importOpml(xmlContent) { current, total, title ->
                    _opmlState.value = OpmlTransferState.Importing(current, total, title)
                }
            }.onSuccess { summary ->
                _events.tryEmit(UiMessageEvent.Info(summary.toUserMessage()))
            }.onFailure { err ->
                _events.tryEmit(
                    UiMessageEvent.Info(err.localizedMessage ?: "Couldn't import that OPML file."),
                )
            }
            _opmlState.value = OpmlTransferState.Idle
        }
    }

    fun exportOpmlToUri(uri: Uri) {
        if (_opmlState.value !is OpmlTransferState.Idle) return
        viewModelScope.launch {
            _opmlState.value = OpmlTransferState.Exporting
            runCatching {
                val xml = repository.exportOpml()
                withContext(Dispatchers.IO) {
                    app.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(xml.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    } ?: throw IllegalStateException("Could not write to the selected location.")
                }
            }.onSuccess {
                _events.tryEmit(UiMessageEvent.Info("Exported subscriptions to OPML"))
            }.onFailure { err ->
                _events.tryEmit(
                    UiMessageEvent.Info(err.localizedMessage ?: "Couldn't export OPML file."),
                )
            }
            _opmlState.value = OpmlTransferState.Idle
        }
    }

    override fun onCleared() {
        playbackController.release()
        super.onCleared()
    }
}
