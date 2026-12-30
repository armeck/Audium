package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Forward30
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.mediarouter.media.MediaRouteSelector
import androidx.mediarouter.media.MediaRouter
import com.example.R
import com.example.data.local.DownloadStatus
import com.example.data.local.EpisodeWithPodcast
import com.example.playback.PlaybackSpeeds
import com.example.playback.PlaybackUiState
import com.example.ui.theme.AudiumMotion

@Composable
fun MiniPlayerBar(
    playbackState: PlaybackUiState,
    onExpandClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onMarkListenedClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (playbackState.activeEpisodeId == null) return

    val progress = if (playbackState.durationMs > 0L) {
        (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val miniPlayCorner by animateDpAsState(
        targetValue = if (playbackState.isPlaying) 11.dp else 19.dp,
        animationSpec = AudiumMotion.morphCornerSpring(),
        label = "mini_play_corner",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clickable(onClick = onExpandClick)
            .testTag("mini_player_bar"),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 4.dp,
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PodcastArtwork(
                    url = playbackState.artworkUrl,
                    contentDescription = playbackState.podcastTitle,
                    size = 44.dp,
                    cornerRadius = 12.dp,
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = playbackState.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = playbackState.podcastTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(
                    onClick = onMarkListenedClick,
                    modifier = Modifier.testTag("mini_player_mark_listened_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = stringResource(R.string.action_mark_listened_remove),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                }
                IconButton(
                    onClick = onPlayPauseClick,
                    modifier = Modifier.testTag("mini_player_play_pause_button"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(miniPlayCorner))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (playbackState.isBuffering) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp),
                            )
                        } else {
                            AnimatedContent(
                                targetState = playbackState.isPlaying,
                                transitionSpec = {
                                    (fadeIn() + scaleIn(initialScale = 0.7f)) togetherWith
                                        (fadeOut() + scaleOut(targetScale = 0.7f))
                                },
                                label = "mini_play_icon",
                            ) { playing ->
                                Icon(
                                    imageVector = if (playing) {
                                        Icons.Filled.Pause
                                    } else {
                                        Icons.Filled.PlayArrow
                                    },
                                    contentDescription = if (playing) {
                                        stringResource(R.string.action_pause)
                                    } else {
                                        stringResource(R.string.action_play)
                                    },
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                }
            }
            SquigglyProgressBar(
                progress = progress,
                isAnimating = playbackState.isPlaying && !playbackState.isBuffering,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullPlayerSheet(
    playbackState: PlaybackUiState,
    activeEpisode: EpisodeWithPodcast?,
    skipBackSeconds: Int = 10,
    skipForwardSeconds: Int = 30,
    getCastSelector: () -> MediaRouteSelector? = { null },
    onSelectCastRoute: (MediaRouter.RouteInfo) -> Unit = {},
    onDisconnectCast: () -> Unit = {},
    onDismiss: () -> Unit,
    onPlayPause: () -> Unit,
    onSeekBack: () -> Unit,
    onSeekForward: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onDownloadClick: () -> Unit,
    onDeleteDownloadClick: () -> Unit,
    onMarkListenedRemove: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubValue by remember { mutableFloatStateOf(0f) }
    var showCastSheet by remember { mutableStateOf(false) }

    val totalMs = playbackState.durationMs.takeIf { it > 0L } ?: activeEpisode?.durationMs ?: 0L
    val currentFraction = if (isScrubbing) {
        scrubValue
    } else if (totalMs > 0L) {
        (playbackState.positionMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top bar with active Cast badge and Cast / Audio Output button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (playbackState.isCasting) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        onClick = { showCastSheet = true },
                        modifier = Modifier.testTag("full_player_casting_pill"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CastConnected,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = playbackState.castDeviceName ?: "Casting",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                } else {
                    Spacer(Modifier.width(48.dp))
                }

                IconButton(
                    onClick = { showCastSheet = true },
                    modifier = Modifier.testTag("full_player_cast_button"),
                ) {
                    Icon(
                        imageVector = if (playbackState.isCasting) {
                            Icons.Filled.CastConnected
                        } else {
                            Icons.Filled.Cast
                        },
                        contentDescription = if (playbackState.isCasting) {
                            "Casting to ${playbackState.castDeviceName ?: "device"}. Manage cast and audio output"
                        } else {
                            "Cast or switch audio output"
                        },
                        tint = if (playbackState.isCasting) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }

            val artworkScale by animateFloatAsState(
                targetValue = if (playbackState.isPlaying) 1.0f else 0.92f,
                animationSpec = AudiumMotion.scaleSpring(),
                label = "artwork_scale",
            )
            PodcastArtwork(
                url = playbackState.artworkUrl.ifBlank { activeEpisode?.resolvedArtworkUrl.orEmpty() },
                contentDescription = playbackState.podcastTitle,
                size = 220.dp,
                cornerRadius = 30.dp,
                modifier = Modifier.graphicsLayer {
                    scaleX = artworkScale
                    scaleY = artworkScale
                },
            )

            Spacer(Modifier.height(20.dp))

            Text(
                text = playbackState.title,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = playbackState.podcastTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(Modifier.height(20.dp))

            SquigglySeekBar(
                value = currentFraction,
                isPlaying = playbackState.isPlaying && !playbackState.isBuffering,
                isScrubbing = isScrubbing,
                onValueChange = {
                    isScrubbing = true
                    scrubValue = it
                },
                onValueChangeFinished = {
                    if (totalMs > 0L) {
                        onSeekTo((scrubValue * totalMs).toLong())
                    }
                    isScrubbing = false
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("full_player_seek_slider"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val displayedPos = if (isScrubbing && totalMs > 0L) {
                    (scrubValue * totalMs).toLong()
                } else {
                    playbackState.positionMs
                }
                Text(
                    text = formatDurationMs(displayedPos).ifBlank { "0:00" },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val remainingText = if (totalMs > 0L) {
                    val remainingRawMs = (totalMs - displayedPos).coerceAtLeast(0L)
                    val adjustedRemainingMs = adjustDurationForSpeed(remainingRawMs, playbackState.playbackSpeed)
                    val formatted = formatDurationMs(adjustedRemainingMs).ifBlank { "0:00" }
                    if (kotlin.math.abs(playbackState.playbackSpeed - 1.0f) >= 0.01f) {
                        "-$formatted (${playbackState.playbackSpeed}x)"
                    } else {
                        "-$formatted"
                    }
                } else {
                    "--:--"
                }
                Text(
                    text = remainingText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(20.dp))

            // Expressive morphing primary transport controls
            val playCorner by animateDpAsState(
                targetValue = if (playbackState.isPlaying) 22.dp else 38.dp,
                animationSpec = AudiumMotion.morphCornerSpring(),
                label = "full_player_play_corner",
            )
            val playWidth by animateDpAsState(
                targetValue = if (playbackState.isPlaying) 88.dp else 76.dp,
                animationSpec = AudiumMotion.morphCornerSpring(),
                label = "full_player_play_width",
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val rewindDesc = stringResource(R.string.action_skip_back_seconds, skipBackSeconds)
                Surface(
                    onClick = onSeekBack,
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .size(width = 72.dp, height = 56.dp)
                        .testTag("full_player_rewind_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "-${skipBackSeconds}s",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.semantics { contentDescription = rewindDesc },
                        )
                    }
                }

                FilledIconButton(
                    onClick = onPlayPause,
                    shape = RoundedCornerShape(playCorner),
                    modifier = Modifier
                        .size(width = playWidth, height = 74.dp)
                        .testTag("full_player_play_pause_button"),
                ) {
                    if (playbackState.isBuffering) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(28.dp),
                        )
                    } else {
                        AnimatedContent(
                            targetState = playbackState.isPlaying,
                            transitionSpec = {
                                (fadeIn() + scaleIn(initialScale = 0.72f)) togetherWith
                                    (fadeOut() + scaleOut(targetScale = 0.72f))
                            },
                            label = "full_player_play_icon",
                        ) { playing ->
                            Icon(
                                imageVector = if (playing) {
                                    Icons.Filled.Pause
                                } else {
                                    Icons.Filled.PlayArrow
                                },
                                contentDescription = if (playing) {
                                    stringResource(R.string.action_pause)
                                } else {
                                    stringResource(R.string.action_play)
                                },
                                modifier = Modifier.size(38.dp),
                            )
                        }
                    }
                }

                val forwardDesc = stringResource(R.string.action_skip_forward_seconds, skipForwardSeconds)
                Surface(
                    onClick = onSeekForward,
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .size(width = 72.dp, height = 56.dp)
                        .testTag("full_player_forward_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "+${skipForwardSeconds}s",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.semantics { contentDescription = forwardDesc },
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // Speed & Download row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FilledTonalButton(
                    onClick = {
                        onSelectSpeed(PlaybackSpeeds.next(playbackState.playbackSpeed))
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("full_player_speed_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Speed,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("${playbackState.playbackSpeed}x", maxLines = 1)
                }

                val isDownloaded = activeEpisode?.isDownloaded == true
                val isDownloading = activeEpisode?.statusEnum == DownloadStatus.DOWNLOADING ||
                    activeEpisode?.statusEnum == DownloadStatus.QUEUED

                FilledTonalButton(
                    onClick = {
                        if (isDownloaded) onDeleteDownloadClick() else onDownloadClick()
                    },
                    enabled = activeEpisode != null && !isDownloading,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("full_player_download_button"),
                ) {
                    Icon(
                        imageVector = if (isDownloaded) {
                            Icons.Filled.CloudDone
                        } else {
                            Icons.Outlined.DownloadForOffline
                        },
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = when {
                            isDownloaded -> "Offline"
                            isDownloading -> "${activeEpisode?.downloadProgress ?: 0}%"
                            else -> "Download"
                        },
                        maxLines = 1,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Primary Mark Listened & Remove CTA
            Button(
                onClick = {
                    onMarkListenedRemove()
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("full_player_mark_listened_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_mark_listened_remove),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    if (showCastSheet) {
        val castSelector = remember { getCastSelector() }
        CastOutputSheet(
            isCasting = playbackState.isCasting,
            castDeviceName = playbackState.castDeviceName,
            isActiveEpisodeDownloaded = activeEpisode?.isDownloaded == true,
            castSelector = castSelector,
            onSelectCastRoute = onSelectCastRoute,
            onDisconnectCast = onDisconnectCast,
            onDismiss = { showCastSheet = false },
        )
    }
}
