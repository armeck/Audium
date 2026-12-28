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

class PlaybackController(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var progressJob: Job? = null

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncFromPlayer(player)
        }
    }

    fun connect() {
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
        val controller = mediaController ?: run {
            connect()
            return
        }
        val items = if (queue.isNotEmpty()) queue else listOf(episode)
        val startIndex = items.indexOfFirst { it.id == episode.id }.coerceAtLeast(0)
        val mediaItems = items.map { ep ->
            MediaItem.Builder()
                .setMediaId(MediaIds.episode(ep.id, folderId))
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(ep.title)
                        .setArtist(ep.podcastTitle)
                        .setAlbumTitle(ep.podcastTitle)
                        .setArtworkUri(ep.resolvedArtworkUrl.takeIf { it.isNotBlank() }?.let(Uri::parse))
                        .setIsPlayable(true)
                        .setMediaType(MediaMetadata.MEDIA_TYPE_PODCAST_EPISODE)
                        .build(),
                )
                .build()
        }
        controller.setMediaItems(mediaItems, startIndex, episode.playbackPositionMs.coerceAtLeast(0L))
        controller.prepare()
        controller.play()
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            controller.pause()
        } else {
            controller.play()
        }
    }

    fun seekBack15() {
        val controller = mediaController ?: return
        controller.seekBack()
        syncFromPlayer(controller)
    }

    fun seekForward30() {
        val controller = mediaController ?: return
        controller.seekForward()
        syncFromPlayer(controller)
    }

    fun seekTo(positionMs: Long) {
        val controller = mediaController ?: return
        controller.seekTo(positionMs.coerceAtLeast(0L))
        syncFromPlayer(controller)
    }

    fun setPlaybackSpeed(speed: Float) {
        val controller = mediaController ?: return
        controller.setPlaybackSpeed(speed)
        _state.update { it.copy(playbackSpeed = speed) }
    }

    fun markListenedAndRemove(episodeId: Long, folderId: Long?) {
        val controller = mediaController ?: return
        val args = Bundle().apply {
            putLong(PlaybackCommands.EXTRA_EPISODE_ID, episodeId)
            if (folderId != null && folderId > 0L) {
                putLong(PlaybackCommands.EXTRA_FOLDER_ID, folderId)
            }
        }
        controller.sendCustomCommand(
            SessionCommand(PlaybackCommands.ACTION_MARK_LISTENED_REMOVE, Bundle.EMPTY),
            args,
        )
    }

    fun release() {
        progressJob?.cancel()
        mediaController?.removeListener(listener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                mediaController?.let { controller ->
                    if (controller.isPlaying) {
                        _state.update {
                            it.copy(
                                positionMs = controller.currentPosition.coerceAtLeast(0L),
                                durationMs = controller.duration.takeIf { d -> d > 0L } ?: it.durationMs,
                            )
                        }
                    }
                }
                delay(500L)
            }
        }
    }

    private fun syncFromPlayer(player: Player) {
        val item = player.currentMediaItem
        val metadata = item?.mediaMetadata
        val episodeId = item?.mediaId?.let(MediaIds::parseEpisodeId)
        val folderId = item?.mediaId?.let(MediaIds::parseEpisodeFolderId)
        _state.update {
            it.copy(
                activeEpisodeId = episodeId,
                activeFolderId = folderId,
                title = metadata?.title?.toString().orEmpty(),
                podcastTitle = metadata?.artist?.toString().orEmpty(),
                artworkUrl = metadata?.artworkUri?.toString().orEmpty(),
                isPlaying = player.isPlaying,
                isBuffering = player.playbackState == Player.STATE_BUFFERING,
                positionMs = player.currentPosition.coerceAtLeast(0L),
                durationMs = player.duration.takeIf { d -> d > 0L } ?: 0L,
                playbackSpeed = player.playbackParameters.speed,
                hasNext = player.hasNextMediaItem(),
            )
        }
    }
}
