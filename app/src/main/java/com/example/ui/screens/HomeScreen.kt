package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.EpisodeWithPodcast
import com.example.data.remote.ItunesPodcastDto
import com.example.playback.PlaybackUiState
import com.example.ui.components.BundledIllustration
import com.example.ui.components.EpisodeCardRow
import com.example.ui.components.PodcastArtwork
import com.example.ui.components.SquigglyProgressBar
import com.example.ui.components.adjustDurationForSpeed
import com.example.ui.components.formatDurationLabel
import com.example.ui.viewmodel.PodcastPreviewState
import com.example.ui.viewmodel.RecommendationsUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    hasSubscribedShows: Boolean,
    continueListening: List<EpisodeWithPodcast>,
    latestEpisodes: List<EpisodeWithPodcast>,
    recommendationsState: RecommendationsUiState,
    previewState: PodcastPreviewState,
    subscribedFeedUrls: Set<String>,
    subscribingFeedUrl: String?,
    playbackState: PlaybackUiState,
    isRefreshing: Boolean,
    bottomPaddingDp: Int,
    onEnsureRecommendations: () -> Unit,
    onRefreshRecommendations: () -> Unit,
    onRefreshFeedsClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onDiscoverClick: () -> Unit,
    onImportOpmlClick: () -> Unit,
    onPlayEpisode: (EpisodeWithPodcast, List<EpisodeWithPodcast>) -> Unit,
    onDownloadEpisode: (Long) -> Unit,
    onCancelDownload: (Long) -> Unit,
    onDeleteDownload: (Long) -> Unit,
    onMarkListenedRemove: (Long) -> Unit,
    onPreviewPodcast: (ItunesPodcastDto) -> Unit,
    onDismissPreview: () -> Unit,
    onSubscribeClick: (feedUrl: String, artworkUrl: String) -> Unit,
) {
    LaunchedEffect(hasSubscribedShows) {
        if (hasSubscribedShows) {
            onEnsureRecommendations()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            windowInsets = WindowInsets(0, 0, 0, 0),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Home,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        text = stringResource(R.string.nav_home),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                }
            },
            actions = {
                IconButton(
                    onClick = onRefreshFeedsClick,
                    modifier = Modifier.testTag("home_refresh_button"),
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.action_refresh),
                        )
                    }
                }
                IconButton(
                    onClick = onSettingsClick,
                    modifier = Modifier.testTag("home_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = stringResource(R.string.action_settings),
                    )
                }
            },
        )

        if (!hasSubscribedShows) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                BundledIllustration(
                    drawableRes = R.drawable.img_empty_folders_1798419079701,
                    contentDescription = "Welcome to Audium",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp),
                )
                Spacer(Modifier.height(20.dp))
                Text(
                    text = "Welcome to Audium",
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Subscribe to a few podcasts to see your in-progress queue, latest drops, and tailored recommendations right here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(22.dp))
                Button(
                    onClick = onDiscoverClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_empty_discover_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Explore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Discover podcasts")
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onImportOpmlClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_empty_import_opml_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.FileUpload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Import OPML")
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("home_feed_list"),
                contentPadding = PaddingValues(
                    top = 4.dp,
                    bottom = (bottomPaddingDp + 28).dp,
                ),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // 1. Continue Listening
                if (continueListening.isNotEmpty()) {
                    item(key = "home_continue_listening") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Continue listening",
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.testTag("home_continue_listening_row"),
                            ) {
                                items(continueListening, key = { "cl_${it.id}" }) { episode ->
                                    val isActive = playbackState.activeEpisodeId == episode.id
                                    ContinueListeningCard(
                                        episode = episode,
                                        isActive = isActive,
                                        isPlaying = isActive && playbackState.isPlaying,
                                        activePositionMs = if (isActive) playbackState.positionMs else null,
                                        playbackSpeed = playbackState.playbackSpeed,
                                        onPlayClick = { onPlayEpisode(episode, continueListening) },
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Recommended for you (powered by real iTunes directory queries from user's library)
                item(key = "home_recommendations") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Suggested for you",
                                    style = MaterialTheme.typography.titleLarge,
                                )
                                if (recommendationsState is RecommendationsUiState.Success) {
                                    Text(
                                        text = "Based on ${recommendationsState.basisLabel}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            TextButton(
                                onClick = onRefreshRecommendations,
                                modifier = Modifier.testTag("home_refresh_recommendations_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Shuffle")
                            }
                        }

                        when (recommendationsState) {
                            is RecommendationsUiState.Idle,
                            is RecommendationsUiState.Loading,
                            -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 18.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "Finding podcasts based on your library...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            is RecommendationsUiState.Error -> {
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "Couldn't load suggestions right now.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f),
                                        )
                                        TextButton(onClick = onRefreshRecommendations) {
                                            Text("Retry")
                                        }
                                    }
                                }
                            }
                            is RecommendationsUiState.Success -> {
                                if (recommendationsState.results.isEmpty()) {
                                    Text(
                                        text = "You're already following the top matches. Tap Shuffle for more ideas.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                    )
                                } else {
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.testTag("home_recommendations_row"),
                                    ) {
                                        items(
                                            items = recommendationsState.results,
                                            key = { it.feedUrl ?: it.collectionId.toString() },
                                        ) { dto ->
                                            val feedUrl = dto.feedUrl.orEmpty()
                                            RecommendationCard(
                                                podcast = dto,
                                                isSubscribed = feedUrl in subscribedFeedUrls,
                                                isSubscribing = subscribingFeedUrl == feedUrl,
                                                onPreviewClick = { onPreviewPodcast(dto) },
                                                onSubscribeClick = {
                                                    if (feedUrl.isNotBlank()) {
                                                        onSubscribeClick(feedUrl, dto.bestArtworkUrl)
                                                    }
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Latest episodes across subscribed shows
                if (latestEpisodes.isNotEmpty()) {
                    item(key = "home_latest_header") {
                        Text(
                            text = "Latest episodes",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    items(latestEpisodes, key = { "latest_${it.id}" }) { episode ->
                        val isActive = playbackState.activeEpisodeId == episode.id
                        EpisodeCardRow(
                            episode = episode,
                            isActive = isActive,
                            isPlaying = isActive && playbackState.isPlaying,
                            showMarkListenedRemove = true,
                            activePositionMs = if (isActive) playbackState.positionMs else null,
                            playbackSpeed = playbackState.playbackSpeed,
                            onPlayClick = { onPlayEpisode(episode, latestEpisodes) },
                            onDownloadClick = { onDownloadEpisode(episode.id) },
                            onCancelDownloadClick = { onCancelDownload(episode.id) },
                            onDeleteDownloadClick = { onDeleteDownload(episode.id) },
                            onMarkListenedRemoveClick = { onMarkListenedRemove(episode.id) },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
            }
        }
    }

    if (previewState !is PodcastPreviewState.Idle) {
        val previewPodcast = when (previewState) {
            is PodcastPreviewState.Loading -> previewState.podcast
            is PodcastPreviewState.Loaded -> previewState.podcast
            is PodcastPreviewState.Error -> previewState.podcast
            PodcastPreviewState.Idle -> null
        }
        if (previewPodcast != null) {
            val feedUrl = previewPodcast.feedUrl.orEmpty()
            DiscoverPodcastPreviewSheet(
                previewState = previewState,
                podcast = previewPodcast,
                isSubscribed = feedUrl in subscribedFeedUrls,
                isSubscribing = subscribingFeedUrl == feedUrl,
                onDismiss = onDismissPreview,
                onSubscribeClick = {
                    if (feedUrl.isNotBlank()) {
                        onSubscribeClick(feedUrl, previewPodcast.bestArtworkUrl)
                    }
                },
            )
        }
    }
}

@Composable
private fun ContinueListeningCard(
    episode: EpisodeWithPodcast,
    isActive: Boolean,
    isPlaying: Boolean,
    activePositionMs: Long?,
    playbackSpeed: Float,
    onPlayClick: () -> Unit,
) {
    val effectivePos = if (isActive && activePositionMs != null) {
        activePositionMs.coerceAtLeast(0L)
    } else {
        episode.playbackPositionMs.coerceAtLeast(0L)
    }
    val progress = if (episode.durationMs > 0L) {
        (effectivePos.toFloat() / episode.durationMs.toFloat()).coerceIn(0.03f, 1f)
    } else {
        0.05f
    }
    val remaining = if (episode.durationMs > effectivePos) {
        val adjustedLeft = adjustDurationForSpeed(episode.durationMs - effectivePos, playbackSpeed)
        "${formatDurationLabel(adjustedLeft)} left"
    } else {
        "In progress"
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isActive) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .width(284.dp)
            .clickable(onClick = onPlayClick)
            .testTag("home_continue_card_${episode.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PodcastArtwork(
                    url = episode.resolvedArtworkUrl,
                    contentDescription = episode.podcastTitle,
                    size = 56.dp,
                    cornerRadius = 14.dp,
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = episode.podcastTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = episode.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(6.dp))
                FilledIconButton(
                    onClick = onPlayClick,
                    shape = CircleShape,
                    modifier = Modifier.testTag("home_continue_play_${episode.id}"),
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) {
                            stringResource(R.string.action_pause)
                        } else {
                            stringResource(R.string.action_play)
                        },
                    )
                }
            }
            if (isActive && isPlaying) {
                SquigglyProgressBar(
                    progress = progress,
                    isAnimating = true,
                    strokeWidth = 3.dp,
                    amplitude = 2.dp,
                    wavelength = 16.dp,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.5.dp)
                        .clip(CircleShape),
                )
            }
            Text(
                text = remaining,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RecommendationCard(
    podcast: ItunesPodcastDto,
    isSubscribed: Boolean,
    isSubscribing: Boolean,
    onPreviewClick: () -> Unit,
    onSubscribeClick: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .width(156.dp)
            .clickable(onClick = onPreviewClick)
            .testTag("home_rec_card_${podcast.collectionId ?: 0}"),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PodcastArtwork(
                url = podcast.bestArtworkUrl,
                contentDescription = podcast.collectionName.orEmpty(),
                size = 136.dp,
                cornerRadius = 16.dp,
            )
            Text(
                text = podcast.collectionName.orEmpty(),
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = podcast.primaryGenreName?.ifBlank { null } ?: podcast.artistName.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (isSubscribing) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    }
                }
            } else if (isSubscribed) {
                FilledTonalButton(
                    onClick = onPreviewClick,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Added")
                }
            } else {
                FilledTonalButton(
                    onClick = onSubscribeClick,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_rec_add_${podcast.collectionId ?: 0}"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }
    }
}
