package com.example.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import androidx.mediarouter.media.MediaRouteSelector
import androidx.mediarouter.media.MediaRouter
import com.example.data.local.EpisodeWithPodcast
import com.example.data.repository.PodcastRepository
import com.google.android.gms.cast.MediaInfo
import com.google.android.gms.cast.MediaLoadRequestData
import com.google.android.gms.cast.MediaStatus
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.CastSession
import com.google.android.gms.cast.framework.SessionManagerListener
import com.google.android.gms.cast.framework.media.RemoteMediaClient
import com.google.android.gms.common.images.WebImage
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
import com.google.android.gms.cast.MediaMetadata as CastMediaMetadata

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
    val isCasting: Boolean = false,
    val castDeviceName: String? = null,
)

private data class PendingPlayRequest(
    val episode: EpisodeWithPodcast,
    val queue: List<EpisodeWithPodcast>,
    val folderId: Long?,
)

class PlaybackController(
    context: Context,
    private val repository: PodcastRepository,
) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var progressJob: Job? = null
    private var pendingPlayRequest: PendingPlayRequest? = null

    private var castContext: CastContext? = null
    private var activeCastSession: CastSession? = null
    private var castListenerRegistered = false
    private var lastCastPersistMs: Long = 0L
    private var endingCastPositionMs: Long? = null

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            if (!_state.value.isCasting) {
                syncFromPlayer(player)
            }
        }
    }

    private val remoteMediaCallback = object : RemoteMediaClient.Callback() {
        override fun onStatusUpdated() {
            syncFromCast()
        }

        override fun onMetadataUpdated() {
            syncFromCast()
        }
    }

    private val castSessionListener = object : SessionManagerListener<CastSession> {
        override fun onSessionStarting(session: CastSession) = Unit

        override fun onSessionStarted(session: CastSession, sessionId: String) {
            onCastConnected(session, loadActiveEpisode = true)
        }

        override fun onSessionStartFailed(session: CastSession, error: Int) {
            Log.w(TAG, "Cast session start failed: $error")
            clearCastState()
        }

        override fun onSessionEnding(session: CastSession) {
            endingCastPositionMs = session.remoteMediaClient?.approximateStreamPosition?.takeIf { it >= 0L }
            val epId = _state.value.activeEpisodeId
            val pos = endingCastPositionMs
            if (epId != null && pos != null) {
                scope.launch { repository.savePlaybackPosition(epId, pos) }
            }
        }

        override fun onSessionEnded(session: CastSession, error: Int) {
            val resumePos = endingCastPositionMs
            endingCastPositionMs = null
            detachCastClient(session)
            clearCastState()
            if (resumePos != null) {
                mediaController?.takeIf { it.isConnected }?.let { controller ->
                    runCatching {
                        controller.seekTo(resumePos)
                        _state.update { it.copy(positionMs = resumePos) }
                    }
                }
            }
            mediaController?.takeIf { it.isConnected }?.let(::syncFromPlayer)
        }

        override fun onSessionResuming(session: CastSession, sessionId: String) = Unit

        override fun onSessionResumed(session: CastSession, wasSuspended: Boolean) {
            onCastConnected(session, loadActiveEpisode = false)
        }

        override fun onSessionResumeFailed(session: CastSession, error: Int) {
            clearCastState()
        }

        override fun onSessionSuspended(session: CastSession, reason: Int) {
            endingCastPositionMs = session.remoteMediaClient?.approximateStreamPosition?.takeIf { it >= 0L }
            clearCastState()
        }
    }

    fun connect() {
        initCastIfNeeded()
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
                    if (!_state.value.isCasting) {
                        syncFromPlayer(controller)
                    }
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

    private fun initCastIfNeeded() {
        if (castListenerRegistered) return
        runCatching {
            val ctx = CastContext.getSharedInstance(appContext)
            castContext = ctx
            ctx.sessionManager.addSessionManagerListener(castSessionListener, CastSession::class.java)
            castListenerRegistered = true
            ctx.sessionManager.currentCastSession?.takeIf { it.isConnected }?.let { existing ->
                onCastConnected(existing, loadActiveEpisode = false)
            }
        }.onFailure { err ->
            Log.w(TAG, "Google Cast unavailable on this device: ${err.message}")
        }
    }

    fun getCastSelector(): MediaRouteSelector? {
        initCastIfNeeded()
        return runCatching { castContext?.mergedSelector }.getOrNull()
    }

    fun connectCastRoute(route: MediaRouter.RouteInfo) {
        initCastIfNeeded()
        runCatching {
            MediaRouter.getInstance(appContext).selectRoute(route)
        }.onFailure { err ->
            Log.w(TAG, "Failed to select Cast route: ${err.message}")
        }
    }

    fun disconnectCast() {
        runCatching {
            castContext?.sessionManager?.endCurrentSession(true)
        }
    }

    private fun onCastConnected(session: CastSession, loadActiveEpisode: Boolean) {
        activeCastSession = session
        session.remoteMediaClient?.registerCallback(remoteMediaCallback)

        val deviceName = session.castDevice?.friendlyName ?: "Cast device"
        val currentState = _state.value
        val wasPlaying = currentState.isPlaying
        val currentPos = mediaController?.takeIf { it.isConnected }?.currentPosition?.coerceAtLeast(0L)
            ?: currentState.positionMs
        val currentSpeed = currentState.playbackSpeed

        _state.update {
            it.copy(
                isCasting = true,
                castDeviceName = deviceName,
            )
        }

        // Pause local phone playback immediately during handoff
        mediaController?.takeIf { it.isConnected && it.isPlaying }?.let { controller ->
            runCatching { controller.pause() }
        }

        if (loadActiveEpisode && currentState.activeEpisodeId != null) {
            val epId = currentState.activeEpisodeId
            scope.launch {
                val ep = repository.getEpisodeWithPodcastOnce(epId)
                if (ep != null) {
                    loadEpisodeOnCast(
                        session = session,
                        episode = ep,
                        startPositionMs = currentPos,
                        autoPlay = wasPlaying,
                        speed = currentSpeed,
                    )
                }
            }
        } else {
            syncFromCast()
        }

        if (progressJob?.isActive != true) startProgressTicker()
    }

    private fun detachCastClient(session: CastSession) {
        runCatching {
            session.remoteMediaClient?.unregisterCallback(remoteMediaCallback)
        }
        if (activeCastSession == session) {
            activeCastSession = null
        }
    }

    private fun clearCastState() {
        activeCastSession?.let { session ->
            runCatching { session.remoteMediaClient?.unregisterCallback(remoteMediaCallback) }
        }
        activeCastSession = null
        _state.update {
            it.copy(
                isCasting = false,
                castDeviceName = null,
            )
        }
    }

    /**
     * Always loads the episode's online remote URL onto Chromecast, even if a local
     * offline copy exists on the phone, resuming cleanly from startPositionMs.
     */
    private fun loadEpisodeOnCast(
        session: CastSession,
        episode: EpisodeWithPodcast,
        startPositionMs: Long,
        autoPlay: Boolean,
        speed: Float,
    ) {
        val remoteUrl = episode.audioUrl.trim()
        if (remoteUrl.isBlank() || (!remoteUrl.startsWith("http://") && !remoteUrl.startsWith("https://"))) {
            Log.w(TAG, "Cannot cast episode without a valid remote audio URL")
            return
        }
        val remoteClient = session.remoteMediaClient ?: return

        val metadata = CastMediaMetadata(CastMediaMetadata.MEDIA_TYPE_GENERIC).apply {
            putString(CastMediaMetadata.KEY_TITLE, episode.title.take(180))
            putString(CastMediaMetadata.KEY_SUBTITLE, episode.podcastTitle.take(120))
            putString(CastMediaMetadata.KEY_ARTIST, episode.podcastTitle.take(120))
            episode.resolvedArtworkUrl.takeIf { it.isNotBlank() }?.let { art ->
                runCatching { addImage(WebImage(Uri.parse(art))) }
            }
        }

        val mediaInfo = MediaInfo.Builder(remoteUrl)
            .setStreamType(MediaInfo.STREAM_TYPE_BUFFERED)
            .setContentType(inferAudioMimeType(remoteUrl))
            .setMetadata(metadata)
            .apply {
                if (episode.durationMs > 0L) setStreamDuration(episode.durationMs)
            }
            .build()

        val clampedRate = speed.toDouble().coerceIn(0.5, 2.0)
        val request = MediaLoadRequestData.Builder()
            .setMediaInfo(mediaInfo)
            .setAutoplay(autoPlay)
            .setCurrentTime(startPositionMs.coerceAtLeast(0L))
            .setPlaybackRate(clampedRate)
            .build()

        _state.update {
            it.copy(
                activeEpisodeId = episode.id,
                title = episode.title,
                podcastTitle = episode.podcastTitle,
                artworkUrl = episode.resolvedArtworkUrl,
                positionMs = startPositionMs.coerceAtLeast(0L),
                durationMs = episode.durationMs.takeIf { d -> d > 0L } ?: it.durationMs,
                isBuffering = true,
                playbackSpeed = clampedRate.toFloat(),
            )
        }

        runCatching { remoteClient.load(request) }
    }

    fun playEpisode(
        episode: EpisodeWithPodcast,
        queue: List<EpisodeWithPodcast>,
        folderId: Long?,
    ) {
        val castSession = activeCastSession?.takeIf { it.isConnected && _state.value.isCasting }
        if (castSession != null) {
            _state.update { it.copy(activeFolderId = folderId) }
            loadEpisodeOnCast(
                session = castSession,
                episode = episode,
                startPositionMs = episode.playbackPositionMs.coerceAtLeast(0L),
                autoPlay = true,
                speed = _state.value.playbackSpeed,
            )
            return
        }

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
        val remote = activeCastSession?.takeIf { _state.value.isCasting }?.remoteMediaClient
        if (remote != null) {
            runCatching { remote.togglePlayback() }
            return
        }
        val controller = mediaController?.takeIf { it.isConnected } ?: return
        runCatching {
            if (controller.isPlaying) controller.pause() else controller.play()
        }
    }

    fun seekBack() {
        val increment = mediaController?.takeIf { it.isConnected }?.seekBackIncrement ?: 10_000L
        val remote = activeCastSession?.takeIf { _state.value.isCasting }?.remoteMediaClient
        if (remote != null) {
            val target = (remote.approximateStreamPosition - increment).coerceAtLeast(0L)
            seekTo(target)
            return
        }
        val controller = mediaController?.takeIf { it.isConnected } ?: return
        runCatching {
            val target = (controller.currentPosition - controller.seekBackIncrement).coerceAtLeast(0L)
            controller.seekBack()
            _state.update { it.copy(positionMs = target) }
            if (progressJob?.isActive != true) startProgressTicker()
        }
    }

    fun seekForward() {
        val increment = mediaController?.takeIf { it.isConnected }?.seekForwardIncrement ?: 30_000L
        val remote = activeCastSession?.takeIf { _state.value.isCasting }?.remoteMediaClient
        if (remote != null) {
            val dur = remote.streamDuration.takeIf { it > 0L } ?: _state.value.durationMs
            val raw = remote.approximateStreamPosition + increment
            val target = if (dur > 0L) raw.coerceAtMost(dur) else raw
            seekTo(target)
            return
        }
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
        val clamped = positionMs.coerceAtLeast(0L)
        val remote = activeCastSession?.takeIf { _state.value.isCasting }?.remoteMediaClient
        if (remote != null) {
            runCatching {
                remote.seek(clamped)
                _state.update { it.copy(positionMs = clamped) }
                _state.value.activeEpisodeId?.let { epId ->
                    scope.launch { repository.savePlaybackPosition(epId, clamped) }
                }
            }
            return
        }
        val controller = mediaController?.takeIf { it.isConnected } ?: return
        runCatching {
            controller.seekTo(clamped)
            _state.update { it.copy(positionMs = clamped) }
            if (progressJob?.isActive != true) startProgressTicker()
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val remote = activeCastSession?.takeIf { _state.value.isCasting }?.remoteMediaClient
        if (remote != null) {
            val clamped = speed.toDouble().coerceIn(0.5, 2.0)
            runCatching {
                remote.setPlaybackRate(clamped)
                _state.update { it.copy(playbackSpeed = clamped.toFloat()) }
            }
            return
        }
        val controller = mediaController?.takeIf { it.isConnected } ?: return
        runCatching {
            controller.setPlaybackSpeed(speed)
            _state.update { it.copy(playbackSpeed = speed) }
        }
    }

    fun markListenedAndRemove(episodeId: Long, folderId: Long?) {
        val remote = activeCastSession?.takeIf { _state.value.isCasting }?.remoteMediaClient
        if (remote != null && _state.value.activeEpisodeId == episodeId) {
            runCatching { remote.stop() }
        }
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
                if (_state.value.isCasting) {
                    syncFromCast(persistIfDue = true)
                } else {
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
                }
                delay(250L)
            }
        }
    }

    private fun syncFromCast(persistIfDue: Boolean = false) {
        val remote = activeCastSession?.remoteMediaClient ?: return
        runCatching {
            val status = remote.mediaStatus
            val playerState = status?.playerState ?: MediaStatus.PLAYER_STATE_UNKNOWN
            val isPlaying = playerState == MediaStatus.PLAYER_STATE_PLAYING
            val isBuffering = playerState == MediaStatus.PLAYER_STATE_BUFFERING ||
                playerState == MediaStatus.PLAYER_STATE_LOADING
            val pos = remote.approximateStreamPosition.coerceAtLeast(0L)
            val dur = remote.streamDuration.takeIf { it > 0L }
            val rate = status?.playbackRate?.toFloat()
            _state.update { prev ->
                prev.copy(
                    isPlaying = isPlaying,
                    isBuffering = isBuffering,
                    positionMs = pos,
                    durationMs = dur ?: prev.durationMs,
                    playbackSpeed = rate?.takeIf { it in 0.5f..2.0f } ?: prev.playbackSpeed,
                    isCasting = true,
                    castDeviceName = activeCastSession?.castDevice?.friendlyName ?: prev.castDeviceName,
                )
            }
            if (persistIfDue && isPlaying) {
                val now = System.currentTimeMillis()
                val epId = _state.value.activeEpisodeId
                if (epId != null && now - lastCastPersistMs >= CAST_PERSIST_INTERVAL_MS) {
                    lastCastPersistMs = now
                    scope.launch { repository.savePlaybackPosition(epId, pos) }
                }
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
        private const val TAG = "AudiumCast"
        private const val MAX_QUEUE_IPC_SIZE = 20
        private const val CAST_PERSIST_INTERVAL_MS = 5_000L
    }
}
