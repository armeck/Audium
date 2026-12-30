package com.example.playback

import android.app.PendingIntent
import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.annotation.DrawableRes
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.CommandButton
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaConstants
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import com.example.AudiumApplication
import com.example.MainActivity
import com.example.R
import com.example.data.local.AutoFolderSortOrder
import com.example.data.local.EpisodeWithPodcast
import com.example.data.repository.PodcastRepository
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.guava.future
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(UnstableApi::class)
class PodcastMediaLibraryService : MediaLibraryService() {

    private lateinit var repository: PodcastRepository
    private lateinit var exoPlayer: ExoPlayer
    private lateinit var player: ForwardingPlayer
    private var mediaLibrarySession: MediaLibrarySession? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var positionPersistJob: Job? = null
    private var lastAutoCompletedEpisodeId: Long = -1L
    private var lastPersistedEpisodeId: Long = -1L
    private var lastPersistedPositionMs: Long = -1L
    private var hasAppliedInitialSpeed: Boolean = false

    @Volatile
    private var skipBackSeconds: Int = 10

    @Volatile
    private var skipForwardSeconds: Int = 30

    @Volatile
    private var currentPlaybackSpeed: Float = 1.0f

    @Volatile
    private var autoFolderSortOrder: AutoFolderSortOrder = AutoFolderSortOrder.NEWEST_FIRST

    private val markListenedCommand = SessionCommand(PlaybackCommands.ACTION_MARK_LISTENED_REMOVE, Bundle.EMPTY)
    private val skipBackCommand = SessionCommand(PlaybackCommands.ACTION_SKIP_BACK, Bundle.EMPTY)
    private val skipForwardCommand = SessionCommand(PlaybackCommands.ACTION_SKIP_FORWARD, Bundle.EMPTY)
    private val cycleSpeedCommand = SessionCommand(PlaybackCommands.ACTION_CYCLE_SPEED, Bundle.EMPTY)

    private val markListenedButton: CommandButton by lazy {
        CommandButton.Builder(CommandButton.ICON_CHECK_CIRCLE_FILLED)
            .setDisplayName(getString(R.string.action_mark_listened_remove))
            .setSessionCommand(markListenedCommand)
            .build()
    }

    private fun buildSkipBackButton(seconds: Int): CommandButton {
        val icon = when (seconds) {
            5 -> CommandButton.ICON_SKIP_BACK_5
            10 -> CommandButton.ICON_SKIP_BACK_10
            15 -> CommandButton.ICON_SKIP_BACK_15
            30 -> CommandButton.ICON_SKIP_BACK_30
            else -> CommandButton.ICON_SKIP_BACK
        }
        return CommandButton.Builder(icon)
            .setDisplayName(getString(R.string.action_skip_back_seconds, seconds))
            .setSessionCommand(skipBackCommand)
            .build()
    }

    private fun buildSkipForwardButton(seconds: Int): CommandButton {
        val icon = when (seconds) {
            5 -> CommandButton.ICON_SKIP_FORWARD_5
            10 -> CommandButton.ICON_SKIP_FORWARD_10
            15 -> CommandButton.ICON_SKIP_FORWARD_15
            30 -> CommandButton.ICON_SKIP_FORWARD_30
            else -> CommandButton.ICON_SKIP_FORWARD
        }
        return CommandButton.Builder(icon)
            .setDisplayName(getString(R.string.action_skip_forward_seconds, seconds))
            .setSessionCommand(skipForwardCommand)
            .build()
    }

    private fun buildSpeedButton(speed: Float): CommandButton {
        val snapped = PlaybackSpeeds.nearest(speed)
        return CommandButton.Builder(CommandButton.ICON_UNDEFINED)
            .setCustomIconResId(speedAutoIconRes(snapped))
            .setDisplayName(getString(R.string.action_playback_speed_value, PlaybackSpeeds.formatLabel(snapped)))
            .setSessionCommand(cycleSpeedCommand)
            .build()
    }

    @DrawableRes
    private fun speedAutoIconRes(speed: Float): Int = when (PlaybackSpeeds.nearest(speed)) {
        0.75f -> R.drawable.ic_auto_speed_0_75
        1.25f -> R.drawable.ic_auto_speed_1_25
        1.5f -> R.drawable.ic_auto_speed_1_5
        1.75f -> R.drawable.ic_auto_speed_1_75
        2.0f -> R.drawable.ic_auto_speed_2_0
        else -> R.drawable.ic_auto_speed_1_0
    }

    private fun buildCustomLayout(): ImmutableList<CommandButton> = ImmutableList.of(
        buildSkipBackButton(skipBackSeconds),
        buildSkipForwardButton(skipForwardSeconds),
        markListenedButton,
        buildSpeedButton(currentPlaybackSpeed),
    )

    override fun onCreate() {
        super.onCreate()
        val app = applicationContext as AudiumApplication
        repository = app.repository

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
            .build()

        exoPlayer = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setSeekBackIncrementMs(skipBackSeconds * 1000L)
            .setSeekForwardIncrementMs(skipForwardSeconds * 1000L)
            .build()
        exoPlayer.pauseAtEndOfMediaItems = true

        player = object : ForwardingPlayer(exoPlayer) {
            override fun getSeekBackIncrement(): Long = skipBackSeconds * 1000L

            override fun getSeekForwardIncrement(): Long = skipForwardSeconds * 1000L

            override fun seekBack() {
                val target = (currentPosition - seekBackIncrement).coerceAtLeast(0L)
                seekTo(target)
            }

            override fun seekForward() {
                val dur = duration
                val rawTarget = currentPosition + seekForwardIncrement
                val target = if (dur > 0L) rawTarget.coerceAtMost(dur) else rawTarget
                seekTo(target)
            }
        }

        exoPlayer.addListener(playerListener)

        val sessionActivityIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            sessionActivityIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        mediaLibrarySession = MediaLibrarySession.Builder(this, player, libraryCallback)
            .setSessionActivity(sessionActivityPendingIntent)
            .setCustomLayout(buildCustomLayout())
            .setCommandButtonsForMediaItems(ImmutableList.of(markListenedButton))
            .build()

        serviceScope.launch {
            repository.preferences.collect { prefs ->
                val session = mediaLibrarySession ?: return@collect
                var layoutChanged = prefs.skipBackSeconds != skipBackSeconds ||
                    prefs.skipForwardSeconds != skipForwardSeconds
                skipBackSeconds = prefs.skipBackSeconds
                skipForwardSeconds = prefs.skipForwardSeconds
                exoPlayer.pauseAtEndOfMediaItems = !prefs.autoPlayNextEpisode
                if (!hasAppliedInitialSpeed) {
                    hasAppliedInitialSpeed = true
                    val initialSpeed = PlaybackSpeeds.nearest(prefs.defaultPlaybackSpeed)
                    if (kotlin.math.abs(initialSpeed - currentPlaybackSpeed) >= 0.01f) {
                        currentPlaybackSpeed = initialSpeed
                        layoutChanged = true
                    }
                    exoPlayer.setPlaybackSpeed(initialSpeed)
                }
                if (prefs.autoFolderSortOrder != autoFolderSortOrder) {
                    autoFolderSortOrder = prefs.autoFolderSortOrder
                    session.notifyChildrenChanged(MediaIds.ROOT, Int.MAX_VALUE, null)
                }
                if (layoutChanged) {
                    session.setCustomLayout(buildCustomLayout())
                }
            }
        }

        serviceScope.launch {
            repository.libraryChanges.collect { parentId ->
                mediaLibrarySession?.notifyChildrenChanged(parentId, Int.MAX_VALUE, null)
            }
        }

        startPositionPersistenceLoop()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? {
        return mediaLibrarySession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val currentPlayer = mediaLibrarySession?.player
        if (currentPlayer == null || !currentPlayer.playWhenReady || currentPlayer.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        persistCurrentPositionNow()
        positionPersistJob?.cancel()
        mediaLibrarySession?.run {
            exoPlayer.removeListener(playerListener)
            exoPlayer.release()
            release()
        }
        mediaLibrarySession = null
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun markFinishedEpisodeIfNeeded() {
        val finishedItem = exoPlayer.currentMediaItem ?: return
        val episodeId = MediaIds.parseEpisodeId(finishedItem.mediaId) ?: return
        val folderId = MediaIds.parseEpisodeFolderId(finishedItem.mediaId)
        if (episodeId != lastAutoCompletedEpisodeId) {
            lastAutoCompletedEpisodeId = episodeId
            serviceScope.launch {
                repository.markEpisodeListenedAndRemove(episodeId, folderId)
            }
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            when (playbackState) {
                Player.STATE_ENDED -> markFinishedEpisodeIfNeeded()
                Player.STATE_READY -> {
                    val currentEpId = exoPlayer.currentMediaItem?.mediaId?.let(MediaIds::parseEpisodeId)
                    if (currentEpId != null && currentEpId != lastAutoCompletedEpisodeId) {
                        lastAutoCompletedEpisodeId = -1L
                    }
                }
                else -> Unit
            }
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            if (!playWhenReady && reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM) {
                markFinishedEpisodeIfNeeded()
            }
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int,
        ) {
            if (reason == Player.DISCONTINUITY_REASON_SEEK) {
                persistCurrentPositionNow(force = true)
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (reason != Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) return
            val episodeId = mediaItem?.mediaId?.let(MediaIds::parseEpisodeId) ?: return
            serviceScope.launch {
                val ep = repository.getEpisodeWithPodcastOnce(episodeId) ?: return@launch
                val introSec = repository.getPodcastOnce(ep.podcastId)?.introSkipSeconds ?: 0
                val targetMs = resolveStartPositionMs(ep, 0L, introSec)
                if (targetMs > 0L &&
                    exoPlayer.currentMediaItem?.mediaId == mediaItem.mediaId &&
                    exoPlayer.currentPosition < 2_500L
                ) {
                    exoPlayer.seekTo(targetMs)
                }
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (!isPlaying) persistCurrentPositionNow(force = true)
        }

        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
            val snapped = PlaybackSpeeds.nearest(playbackParameters.speed)
            if (kotlin.math.abs(snapped - currentPlaybackSpeed) >= 0.01f) {
                currentPlaybackSpeed = snapped
                mediaLibrarySession?.setCustomLayout(buildCustomLayout())
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            // Keep service alive and avoid crashing on broken/unreachable RSS audio URLs
            android.util.Log.w("AudiumPlayback", "Playback error: ${error.errorCodeName} - ${error.message}")
            if (exoPlayer.hasNextMediaItem() && !exoPlayer.pauseAtEndOfMediaItems) {
                exoPlayer.seekToNextMediaItem()
                exoPlayer.prepare()
            } else {
                exoPlayer.pause()
            }
        }
    }

    private val libraryCallback = object : MediaLibrarySession.Callback {

        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): MediaSession.ConnectionResult {
            val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS
                .buildUpon()
                .add(markListenedCommand)
                .add(skipBackCommand)
                .add(skipForwardCommand)
                .add(cycleSpeedCommand)
                .build()
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(sessionCommands)
                .setAvailablePlayerCommands(MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS)
                .build()
        }

        override fun onGetLibraryRoot(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            params: LibraryParams?,
        ): ListenableFuture<LibraryResult<MediaItem>> = serviceScope.future {
            val root = MediaItem.Builder()
                .setMediaId(MediaIds.ROOT)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(getString(R.string.auto_root_title))
                        .setIsBrowsable(true)
                        .setIsPlayable(false)
                        .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)
                        .setExtras(buildGridBrowsableExtras())
                        .build(),
                )
                .build()
            val mergedExtras = Bundle(params?.extras ?: Bundle.EMPTY).apply {
                putAll(buildGridBrowsableExtras())
            }
            val rootParams = LibraryParams.Builder()
                .setExtras(mergedExtras)
                .build()
            LibraryResult.ofItem(root, rootParams)
        }

        override fun onGetChildren(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            parentId: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?,
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> = serviceScope.future {
            val items = when {
                parentId == MediaIds.ROOT -> buildRootItems()
                parentId == MediaIds.DOWNLOADS -> {
                    repository.getDownloadedUnlistenedEpisodesOnce()
                        .map { it.toMediaItem(folderId = null) }
                }
                parentId == MediaIds.SHOWS -> {
                    repository.getAllPodcastsOnce().map { podcast ->
                        podcast.toShowMediaItem(folderId = null)
                    }
                }
                MediaIds.parseFolderId(parentId) != null -> {
                    val folderId = MediaIds.parseFolderId(parentId)!!
                    // Show subscribed podcasts in this folder as a cover-art grid (matching Pocket Casts)
                    repository.getPodcastsInFolderOnce(folderId).map { podcast ->
                        podcast.toShowMediaItem(folderId = folderId)
                    }
                }
                MediaIds.parseShowId(parentId) != null -> {
                    val showId = MediaIds.parseShowId(parentId)!!
                    val folderId = MediaIds.parseShowFolderId(parentId)
                    repository.getPodcastEpisodesOnce(showId)
                        .filter { !it.isListened }
                        .map { it.toMediaItem(folderId = folderId) }
                }
                else -> emptyList()
            }
            val responseExtras = when {
                parentId == MediaIds.ROOT || parentId == MediaIds.SHOWS || MediaIds.parseFolderId(parentId) != null ->
                    buildGridBrowsableExtras()
                else -> buildListPlayableExtras()
            }
            val responseParams = LibraryParams.Builder()
                .setExtras(responseExtras)
                .build()
            LibraryResult.ofItemList(ImmutableList.copyOf(items), responseParams)
        }

        override fun onGetItem(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            mediaId: String,
        ): ListenableFuture<LibraryResult<MediaItem>> = serviceScope.future {
            val episodeId = MediaIds.parseEpisodeId(mediaId)
            val episodeFolderId = MediaIds.parseEpisodeFolderId(mediaId)
            if (episodeId != null) {
                val ep = repository.getEpisodeWithPodcastOnce(episodeId)
                if (ep != null) {
                    return@future LibraryResult.ofItem(ep.toMediaItem(episodeFolderId), null)
                }
            }
            val showId = MediaIds.parseShowId(mediaId)
            if (showId != null) {
                val showFolderId = MediaIds.parseShowFolderId(mediaId)
                val podcast = repository.getPodcastOnce(showId)
                if (podcast != null) {
                    return@future LibraryResult.ofItem(podcast.toShowMediaItem(showFolderId), null)
                }
            }
            val folderId = MediaIds.parseFolderId(mediaId)
            if (folderId != null) {
                val folder = repository.getFolderOnce(folderId)
                if (folder != null) {
                    return@future LibraryResult.ofItem(buildFolderTabItem(folder), null)
                }
            }
            LibraryResult.ofError(SessionError.ERROR_BAD_VALUE)
        }

        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>,
        ): ListenableFuture<MutableList<MediaItem>> = serviceScope.future {
            val resolved = mediaItems.mapNotNull { requested ->
                val epId = MediaIds.parseEpisodeId(requested.mediaId) ?: return@mapNotNull requested
                val folderId = MediaIds.parseEpisodeFolderId(requested.mediaId)
                repository.getEpisodeWithPodcastOnce(epId)?.toMediaItem(folderId, includeUri = true)
            }
            resolved.toMutableList()
        }

        override fun onSetMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>,
            startIndex: Int,
            startPositionMs: Long,
        ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> = serviceScope.future {
            // When Android Auto taps an episode inside a folder, queue up to 20 newest episodes from that point
            if (mediaItems.size == 1) {
                val single = mediaItems.first()
                val episodeId = MediaIds.parseEpisodeId(single.mediaId)
                val folderId = MediaIds.parseEpisodeFolderId(single.mediaId)
                if (episodeId != null && folderId != null) {
                    val folderQueue = repository.getFolderEpisodesOnce(folderId)
                    val targetIdx = folderQueue.indexOfFirst { it.id == episodeId }
                    if (targetIdx >= 0) {
                        val window = folderQueue.drop(targetIdx).take(MAX_IPC_QUEUE_SIZE)
                        val firstEp = window.first()
                        val introSec = repository.getPodcastOnce(firstEp.podcastId)?.introSkipSeconds ?: 0
                        val resumePos = resolveStartPositionMs(firstEp, startPositionMs, introSec)
                        val playableList = window.mapNotNull { it.toMediaItemOrNull(folderId, includeUri = true) }
                        if (playableList.isNotEmpty()) {
                            return@future MediaSession.MediaItemsWithStartPosition(
                                playableList,
                                0,
                                resumePos,
                            )
                        }
                    }
                }
                if (episodeId != null) {
                    val ep = repository.getEpisodeWithPodcastOnce(episodeId)
                    val item = ep?.toMediaItemOrNull(folderId, includeUri = true)
                    if (ep != null && item != null) {
                        val introSec = repository.getPodcastOnce(ep.podcastId)?.introSkipSeconds ?: 0
                        val resumePos = resolveStartPositionMs(ep, startPositionMs, introSec)
                        return@future MediaSession.MediaItemsWithStartPosition(
                            listOf(item),
                            0,
                            resumePos,
                        )
                    }
                }
            }

            val safeStart = startIndex.coerceIn(0, (mediaItems.size - 1).coerceAtLeast(0))
            val windowed = mediaItems.drop(safeStart).take(MAX_IPC_QUEUE_SIZE)
            var firstEpisode: EpisodeWithPodcast? = null
            val resolved = windowed.mapNotNull { item ->
                val epId = MediaIds.parseEpisodeId(item.mediaId) ?: return@mapNotNull item
                val folderId = MediaIds.parseEpisodeFolderId(item.mediaId)
                val ep = repository.getEpisodeWithPodcastOnce(epId)
                if (ep != null && firstEpisode == null) {
                    firstEpisode = ep
                }
                ep?.toMediaItemOrNull(folderId, includeUri = true)
            }
            val startPos = firstEpisode?.let { ep ->
                val introSec = repository.getPodcastOnce(ep.podcastId)?.introSkipSeconds ?: 0
                resolveStartPositionMs(ep, startPositionMs, introSec)
            } ?: if (startPositionMs == C.TIME_UNSET) 0L else startPositionMs

            MediaSession.MediaItemsWithStartPosition(
                resolved,
                0,
                startPos,
            )
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle,
        ): ListenableFuture<SessionResult> = serviceScope.future {
            when (customCommand.customAction) {
                PlaybackCommands.ACTION_SKIP_BACK -> {
                    player.seekBack()
                    SessionResult(SessionResult.RESULT_SUCCESS)
                }
                PlaybackCommands.ACTION_SKIP_FORWARD -> {
                    player.seekForward()
                    SessionResult(SessionResult.RESULT_SUCCESS)
                }
                PlaybackCommands.ACTION_CYCLE_SPEED -> {
                    val nextSpeed = PlaybackSpeeds.next(exoPlayer.playbackParameters.speed)
                    exoPlayer.setPlaybackSpeed(nextSpeed)
                    currentPlaybackSpeed = nextSpeed
                    mediaLibrarySession?.setCustomLayout(buildCustomLayout())
                    SessionResult(SessionResult.RESULT_SUCCESS)
                }
                PlaybackCommands.ACTION_MARK_LISTENED_REMOVE -> {
                    val explicitMediaId = args.getString(MediaConstants.EXTRA_KEY_MEDIA_ID)
                    val targetEpisodeId = when {
                        args.containsKey(PlaybackCommands.EXTRA_EPISODE_ID) ->
                            args.getLong(PlaybackCommands.EXTRA_EPISODE_ID).takeIf { it > 0L }
                        explicitMediaId != null -> MediaIds.parseEpisodeId(explicitMediaId)
                        else -> exoPlayer.currentMediaItem?.mediaId?.let(MediaIds::parseEpisodeId)
                    }
                    val targetFolderId = when {
                        args.containsKey(PlaybackCommands.EXTRA_FOLDER_ID) ->
                            args.getLong(PlaybackCommands.EXTRA_FOLDER_ID).takeIf { it > 0L }
                        explicitMediaId != null -> MediaIds.parseEpisodeFolderId(explicitMediaId)
                        else -> exoPlayer.currentMediaItem?.mediaId?.let(MediaIds::parseEpisodeFolderId)
                    }

                    if (targetEpisodeId != null) {
                        handleMarkListenedAndAdvance(targetEpisodeId, targetFolderId)
                        SessionResult(SessionResult.RESULT_SUCCESS)
                    } else {
                        SessionResult(SessionResult.RESULT_ERROR_BAD_VALUE)
                    }
                }
                else -> SessionResult(SessionResult.RESULT_ERROR_NOT_SUPPORTED)
            }
        }

        override fun onSearch(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            query: String,
            params: LibraryParams?,
        ): ListenableFuture<LibraryResult<Void>> = serviceScope.future {
            val count = repository.searchLocalEpisodes(query).size
            session.notifySearchResultChanged(browser, query, count, params)
            LibraryResult.ofVoid(params)
        }

        override fun onGetSearchResult(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            query: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?,
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> = serviceScope.future {
            val matches = repository.searchLocalEpisodes(query)
                .map { it.toMediaItem(folderId = null) }
            LibraryResult.ofItemList(ImmutableList.copyOf(matches), params)
        }
    }

    private suspend fun handleMarkListenedAndAdvance(episodeId: Long, folderId: Long?) {
        val currentIdx = player.currentMediaItemIndex
        val currentItem = player.currentMediaItem
        val currentEpId = currentItem?.mediaId?.let(MediaIds::parseEpisodeId)
        val wasPlayingCurrent = currentEpId == episodeId

        repository.markEpisodeListenedAndRemove(episodeId, folderId)

        if (wasPlayingCurrent && mediaLibrarySession != null) {
            runCatching {
                val shouldKeepPlaying = player.playWhenReady
                val hadNext = player.hasNextMediaItem()
                if (currentIdx in 0 until player.mediaItemCount) {
                    player.removeMediaItem(currentIdx)
                }
                if (hadNext && player.mediaItemCount > 0) {
                    player.prepare()
                    if (shouldKeepPlaying) player.play()
                } else {
                    player.pause()
                    player.stop()
                }
            }
        }
    }

    private suspend fun buildRootItems(): List<MediaItem> {
        val result = mutableListOf<MediaItem>()

        // Tab 1: Podcasts — full cover-art grid of all subscribed shows (matches Pocket Casts layout)
        result.add(
            MediaItem.Builder()
                .setMediaId(MediaIds.SHOWS)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(getString(R.string.auto_all_shows_title))
                        .setSubtitle(getString(R.string.auto_all_shows_subtitle))
                        .setArtworkUri(drawableResourceUri(R.drawable.ic_auto_podcasts))
                        .setIsBrowsable(true)
                        .setIsPlayable(false)
                        .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_PODCASTS)
                        .setExtras(buildGridBrowsableExtras())
                        .build(),
                )
                .build(),
        )

        // Tabs 2..N: User's custom folders sorted per Android Auto browse order preference
        val sortOrder = repository.preferencesRepository.getPreferencesOnce().autoFolderSortOrder
        autoFolderSortOrder = sortOrder
        val folders = repository.getAllFoldersOnce()
        val orderedFolders = when (sortOrder) {
            AutoFolderSortOrder.NEWEST_FIRST -> folders.map { folder ->
                val newestMs = repository.getFolderEpisodesOnce(folder.id)
                    .firstOrNull()?.publishedAtMs ?: 0L
                folder to newestMs
            }.sortedWith(
                compareByDescending<Pair<com.example.data.local.FolderEntity, Long>> { it.second }
                    .thenByDescending { it.first.createdAtMs }
                    .thenBy { it.first.name.lowercase() },
            ).map { it.first }
            AutoFolderSortOrder.ALPHABETICAL -> folders.sortedBy { it.name.lowercase() }
            AutoFolderSortOrder.MANUAL -> folders.sortedWith(
                compareBy<com.example.data.local.FolderEntity> { it.sortOrder }
                    .thenBy { it.createdAtMs },
            )
        }
        for (folder in orderedFolders) {
            result.add(buildFolderTabItem(folder))
        }

        // Last tab: Offline downloads list
        val downloadedCount = repository.getDownloadedUnlistenedEpisodesOnce().size
        result.add(
            MediaItem.Builder()
                .setMediaId(MediaIds.DOWNLOADS)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(getString(R.string.auto_downloads_title))
                        .setSubtitle("$downloadedCount offline episodes")
                        .setArtworkUri(drawableResourceUri(R.drawable.ic_auto_downloads))
                        .setIsBrowsable(true)
                        .setIsPlayable(false)
                        .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)
                        .setExtras(buildListPlayableExtras())
                        .build(),
                )
                .build(),
        )

        return result
    }

    private suspend fun buildFolderTabItem(folder: com.example.data.local.FolderEntity): MediaItem {
        val showCount = repository.getPodcastsInFolderOnce(folder.id).size
        val subtitle = when (showCount) {
            0 -> "No shows yet"
            1 -> "1 show"
            else -> "$showCount shows"
        }
        return MediaItem.Builder()
            .setMediaId(MediaIds.folder(folder.id))
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(folder.name)
                    .setSubtitle(subtitle)
                    .setArtworkUri(drawableResourceUri(folderAutoIconRes(folder.iconKey)))
                    .setIsBrowsable(true)
                    .setIsPlayable(false)
                    .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_PODCASTS)
                    .setExtras(buildGridBrowsableExtras())
                    .build(),
            )
            .build()
    }

    private suspend fun com.example.data.local.PodcastEntity.toShowMediaItem(
        folderId: Long?,
    ): MediaItem {
        val eps = repository.getPodcastEpisodesOnce(id)
        val unlistened = eps.count { !it.isListened }
        val subtitle = when (unlistened) {
            0 -> "All caught up"
            1 -> "1 new episode"
            else -> "$unlistened new episodes"
        }
        return MediaItem.Builder()
            .setMediaId(MediaIds.show(id, folderId))
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setSubtitle(subtitle)
                    .setArtist(author)
                    .setArtworkUri(artworkUrl.takeIf { it.isNotBlank() }?.let(Uri::parse))
                    .setIsBrowsable(true)
                    .setIsPlayable(false)
                    .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_PODCASTS)
                    .setExtras(buildListPlayableExtras())
                    .build(),
            )
            .build()
    }

    private fun buildGridBrowsableExtras(): Bundle = Bundle().apply {
        putBoolean(EXTRA_CONTENT_STYLE_SUPPORTED, true)
        putInt(EXTRA_CONTENT_STYLE_BROWSABLE_HINT, CONTENT_STYLE_GRID_ITEM_HINT_VALUE)
        putInt(EXTRA_CONTENT_STYLE_PLAYABLE_HINT, CONTENT_STYLE_LIST_ITEM_HINT_VALUE)
    }

    private fun buildListPlayableExtras(): Bundle = Bundle().apply {
        putBoolean(EXTRA_CONTENT_STYLE_SUPPORTED, true)
        putInt(EXTRA_CONTENT_STYLE_BROWSABLE_HINT, CONTENT_STYLE_LIST_ITEM_HINT_VALUE)
        putInt(EXTRA_CONTENT_STYLE_PLAYABLE_HINT, CONTENT_STYLE_LIST_ITEM_HINT_VALUE)
    }

    private fun drawableResourceUri(@DrawableRes resId: Int): Uri =
        Uri.Builder()
            .scheme(ContentResolver.SCHEME_ANDROID_RESOURCE)
            .authority(resources.getResourcePackageName(resId))
            .appendPath(resources.getResourceTypeName(resId))
            .appendPath(resources.getResourceEntryName(resId))
            .build()

    @DrawableRes
    private fun folderAutoIconRes(iconKey: String): Int = when (iconKey.lowercase(Locale.ROOT)) {
        "news" -> R.drawable.ic_auto_news
        "history" -> R.drawable.ic_auto_history
        "sports" -> R.drawable.ic_auto_sports
        "tech" -> R.drawable.ic_auto_tech
        "science" -> R.drawable.ic_auto_science
        "comedy" -> R.drawable.ic_auto_comedy
        "music" -> R.drawable.ic_auto_music
        "business" -> R.drawable.ic_auto_business
        "travel" -> R.drawable.ic_auto_travel
        "books" -> R.drawable.ic_auto_books
        "health" -> R.drawable.ic_auto_health
        else -> R.drawable.ic_auto_folder
    }

    private fun EpisodeWithPodcast.toMediaItem(
        folderId: Long?,
        includeUri: Boolean = false,
    ): MediaItem {
        val dateText = formatShortDate(publishedAtMs)
        val offlineTag = if (isDownloaded) " · Offline" else ""
        val subtitle = listOf(podcastTitle, dateText).filter { it.isNotBlank() }.joinToString(" · ") + offlineTag

        val extras = Bundle().apply {
            if (isDownloaded) {
                putString("android.media.browse.CONTENT_STYLE_GROUP_TITLE_HINT", "Offline")
            }
            putInt(
                "android.media.browse.CONTENT_STYLE_PLAYABLE_HINT",
                1, // CONTENT_STYLE_LIST_ITEM_HINT_VALUE
            )
        }

        val builder = MediaItem.Builder()
            .setMediaId(MediaIds.episode(id, folderId))
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(podcastTitle)
                    .setAlbumTitle(podcastTitle)
                    .setSubtitle(subtitle)
                    .setDescription(description.take(220))
                    .setArtworkUri(resolvedArtworkUrl.takeIf { it.isNotBlank() }?.let(Uri::parse))
                    .setIsBrowsable(false)
                    .setIsPlayable(true)
                    .setMediaType(MediaMetadata.MEDIA_TYPE_PODCAST_EPISODE)
                    .setSupportedCommands(ImmutableList.of(PlaybackCommands.ACTION_MARK_LISTENED_REMOVE))
                    .setExtras(extras)
                    .build(),
            )

        if (includeUri) {
            val resolvedUri = if (isDownloaded && !localFilePath.isNullOrBlank() && File(localFilePath).exists()) {
                Uri.fromFile(File(localFilePath))
            } else {
                Uri.parse(audioUrl)
            }
            builder.setUri(resolvedUri)
        }
        return builder.build()
    }

    private fun EpisodeWithPodcast.toMediaItemOrNull(
        folderId: Long?,
        includeUri: Boolean = false,
    ): MediaItem? {
        if (includeUri) {
            val hasLocal = isDownloaded && !localFilePath.isNullOrBlank() && File(localFilePath).exists()
            if (!hasLocal && audioUrl.isBlank()) return null
        }
        return toMediaItem(folderId, includeUri)
    }

    private fun resolveStartPositionMs(
        episode: EpisodeWithPodcast,
        requestedStartMs: Long,
        introSkipSeconds: Int,
    ): Long {
        if (episode.playbackPositionMs > 0L) return episode.playbackPositionMs
        if (requestedStartMs > 0L && requestedStartMs != C.TIME_UNSET) return requestedStartMs
        if (introSkipSeconds > 0) {
            val offsetMs = introSkipSeconds * 1000L
            val tooCloseToEnd = episode.durationMs > 0L && offsetMs >= episode.durationMs - 5_000L
            if (!tooCloseToEnd) return offsetMs
        }
        return 0L
    }

    private fun startPositionPersistenceLoop() {
        positionPersistJob?.cancel()
        positionPersistJob = serviceScope.launch {
            while (isActive) {
                delay(5_000L)
                if (mediaLibrarySession != null && exoPlayer.isPlaying) {
                    persistCurrentPositionNow(force = false)
                    runCatching { repository.preferencesRepository.addListenedSeconds(5L) }
                }
            }
        }
    }

    private fun persistCurrentPositionNow(force: Boolean = false) {
        if (mediaLibrarySession == null) return
        val item = runCatching { exoPlayer.currentMediaItem }.getOrNull() ?: return
        val episodeId = MediaIds.parseEpisodeId(item.mediaId) ?: return
        val pos = runCatching { exoPlayer.currentPosition }.getOrDefault(0L).coerceAtLeast(0L)
        if (!force && episodeId == lastPersistedEpisodeId && kotlin.math.abs(pos - lastPersistedPositionMs) < 2_000L) {
            return
        }
        lastPersistedEpisodeId = episodeId
        lastPersistedPositionMs = pos
        serviceScope.launch {
            runCatching { repository.savePlaybackPosition(episodeId, pos) }
        }
    }

    private fun formatShortDate(epochMs: Long): String {
        if (epochMs <= 0L) return ""
        return SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(epochMs))
    }

    companion object {
        private const val MAX_IPC_QUEUE_SIZE = 20
        private const val EXTRA_CONTENT_STYLE_SUPPORTED = "android.media.browse.CONTENT_STYLE_SUPPORTED"
        private const val EXTRA_CONTENT_STYLE_BROWSABLE_HINT = "android.media.browse.CONTENT_STYLE_BROWSABLE_HINT"
        private const val EXTRA_CONTENT_STYLE_PLAYABLE_HINT = "android.media.browse.CONTENT_STYLE_PLAYABLE_HINT"
        private const val CONTENT_STYLE_LIST_ITEM_HINT_VALUE = 1
        private const val CONTENT_STYLE_GRID_ITEM_HINT_VALUE = 2
    }
}
