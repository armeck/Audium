package com.example.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.example.data.local.EpisodeWithPodcast
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlaybackUiState(
    val activeEpisodeId: Long? = null,
    val activeFolderId: Long? = null,
    val title: String = "",
    val podcastTitle: String = "",
    val artworkUrl: String = "",
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val hasNext: Boolean = false,
)

private data class PendingPlayRequest(
    val episode: EpisodeWithPodcast,
    val queue: List<EpisodeWithPodcast>,
    val folderId: Long?,
)

class PlaybackController(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var progressJob: Job? = null
    private var pendingPlayRequest: PendingPlayRequest? = null

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncFromPlayer(player)
        }
    }

    fun connect() {
        if (mediaController?.isConnected == true) {
            if (progressJob?.isActive != true) startProgressTicker()
            return
        }
        if (controllerFuture != null) return

        val token = SessionToken(
            appContext,
            ComponentName(appContext, PodcastMediaLibraryService::class.java),
        )
        val future = MediaController.Builder(appContext, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching {
                    val controller = future.get()
                    mediaController = controller
                    controller.addListener(listener)
                    syncFromPlayer(controller)
                    startProgressTicker()
                    pendingPlayRequest?.let { req ->
                        pendingPlayRequest = null
                        dispatchPlay(controller, req.episode, req.queue, req.folderId)
                    }
                }.onFailure {
                    controllerFuture = null
                    mediaController = null
                }
            },
            ContextCompat.getMainExecutor(appContext),
        )
    }

    fun playEpisode(
        episode: EpisodeWithPodcast,
        queue: List<EpisodeWithPodcast>,
        folderId: Long?,
    ) {
        val controller = mediaController?.takeIf { it.isConnected }
        if (controller == null) {
            pendingPlayRequest = PendingPlayRequest(episode, queue, folderId)
            controllerFuture = null
            connect()
            return
        }
        dispatchPlay(controller, episode, queue, folderId)
    }

    private fun dispatchPlay(
        controller: MediaController,
        episode: EpisodeWithPodcast,
        queue: List<EpisodeWithPodcast>,
        folderId: Long?,
    ) {
        // Keep IPC payload compact (max 20 items starting from tapped episode) to avoid TransactionTooLargeException
        val items = if (queue.isNotEmpty()) queue else listOf(episode)
        val startIndex = items.indexOfFirst { it.id == episode.id }.coerceAtLeast(0)
        val windowed = items.drop(startIndex).take(MAX_QUEUE_IPC_SIZE)

        val mediaItems = windowed.map { ep ->
            MediaItem.Builder()
                .setMediaId(MediaIds.episode(ep.id, folderId))
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(ep.title.take(180))
                        .setArtist(ep.podcastTitle.take(120))
                        .setAlbumTitle(ep.podcastTitle.take(120))
                        .setArtworkUri(ep.resolvedArtworkUrl.takeIf { it.isNotBlank() }?.let { runCatching { Uri.parse(it) }.getOrNull() })
                        .setIsPlayable(true)
                        .setMediaType(MediaMetadata.MEDIA_TYPE_PODCAST_EPISODE)
                        .build(),
                )
                .build()
        }
        runCatching {
            controller.setMediaItems(mediaItems, 0, episode.playbackPositionMs.coerceAtLeast(0L))
            controller.prepare()
            controller.play()
        }
    }

    fun togglePlayPause() {
        val controller = mediaController?.takeIf { it.isConnected } ?: return
        runCatching {
            if (controller.isPlaying) controller.pause() else controller.play()
        }
    }

    fun seekBack() {
        val controller = mediaController?.takeIf { it.isConnected } ?: return
        runCatching {
            val target = (controller.currentPosition - controller.seekBackIncrement).coerceAtLeast(0L)
            controller.seekBack()
            _state.update { it.copy(positionMs = target) }
            if (progressJob?.isActive != true) startProgressTicker()
        }
    }

    fun seekForward() {
        val controller = mediaController?.takeIf { it.isConnected } ?: return
        runCatching {
            val dur = controller.duration.takeIf { it > 0L } ?: _state.value.durationMs
            val rawTarget = controller.currentPosition + controller.seekForwardIncrement
            val target = if (dur > 0L) rawTarget.coerceAtMost(dur) else rawTarget
            controller.seekForward()
            _state.update { it.copy(positionMs = target) }
            if (progressJob?.isActive != true) startProgressTicker()
        }
    }

    fun seekTo(positionMs: Long) {
        val controller = mediaController?.takeIf { it.isConnected } ?: return
        runCatching {
            val clamped = positionMs.coerceAtLeast(0L)
            controller.seekTo(clamped)
            _state.update { it.copy(positionMs = clamped) }
            if (progressJob?.isActive != true) startProgressTicker()
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val controller = mediaController?.takeIf { it.isConnected } ?: return
        runCatching {
            controller.setPlaybackSpeed(speed)
            _state.update { it.copy(playbackSpeed = speed) }
        }
    }

    fun markListenedAndRemove(episodeId: Long, folderId: Long?) {
        val controller = mediaController?.takeIf { it.isConnected } ?: return
        val args = Bundle().apply {
            putLong(PlaybackCommands.EXTRA_EPISODE_ID, episodeId)
            if (folderId != null && folderId > 0L) {
                putLong(PlaybackCommands.EXTRA_FOLDER_ID, folderId)
            }
        }
        runCatching {
            controller.sendCustomCommand(
                SessionCommand(PlaybackCommands.ACTION_MARK_LISTENED_REMOVE, Bundle.EMPTY),
                args,
            )
        }
    }

    fun disconnectSafely() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val controller = mediaController
                if (controller != null && controller.isConnected &&
                    (controller.isPlaying || controller.playWhenReady)
                ) {
                    runCatching {
                        val livePos = controller.currentPosition.coerceAtLeast(0L)
                        val liveDur = controller.duration.takeIf { d -> d > 0L }
                        _state.update { prev ->
                            prev.copy(
                                positionMs = livePos,
                                durationMs = liveDur ?: prev.durationMs,
                                isPlaying = controller.isPlaying,
                                isBuffering = controller.playbackState == Player.STATE_BUFFERING,
                                playbackSpeed = controller.playbackParameters.speed,
                            )
                        }
                    }
                }
                delay(250L)
            }
        }
    }

    private fun syncFromPlayer(player: Player) {
        runCatching {
            val item = player.currentMediaItem
            val metadata = item?.mediaMetadata
            val episodeId = item?.mediaId?.let(MediaIds::parseEpisodeId)
            val folderId = item?.mediaId?.let(MediaIds::parseEpisodeFolderId)
            val reportedDuration = player.duration.takeIf { d -> d > 0L }
            _state.update { prev ->
                val sameEpisode = prev.activeEpisodeId != null && prev.activeEpisodeId == episodeId
                prev.copy(
                    activeEpisodeId = episodeId,
                    activeFolderId = folderId,
                    title = metadata?.title?.toString().orEmpty(),
                    podcastTitle = metadata?.artist?.toString().orEmpty(),
                    artworkUrl = metadata?.artworkUri?.toString().orEmpty(),
                    isPlaying = player.isPlaying,
                    isBuffering = player.playbackState == Player.STATE_BUFFERING,
                    positionMs = player.currentPosition.coerceAtLeast(0L),
                    // Preserve known duration while ExoPlayer briefly reports TIME_UNSET during seek/buffering
                    durationMs = reportedDuration ?: if (sameEpisode) prev.durationMs else 0L,
                    playbackSpeed = player.playbackParameters.speed,
                    hasNext = player.hasNextMediaItem(),
                )
            }
        }
    }

    companion object {
        private const val MAX_QUEUE_IPC_SIZE = 20
    }
}
