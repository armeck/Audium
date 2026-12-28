package com.example.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.EpisodeWithPodcast
import com.example.data.local.FolderEntity
import com.example.data.local.PodcastEntity
import com.example.playback.PlaybackUiState
import com.example.ui.components.EpisodeCardRow
import com.example.ui.components.PodcastArtwork

private enum class ShowFilter(val label: String) {
    UNLISTENED("Unlistened"),
    ALL("All"),
    DOWNLOADED("Offline"),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ShowDetailScreen(
    podcast: PodcastEntity?,
    episodes: List<EpisodeWithPodcast>,
    assignedFolderIds: Set<Long>,
    allFolders: List<FolderEntity>,
    playbackState: PlaybackUiState,
    bottomPaddingDp: Int,
    onBackClick: () -> Unit,
    onAssignFoldersClick: () -> Unit,
    onUnsubscribeClick: () -> Unit,
    onPlayEpisode: (EpisodeWithPodcast) -> Unit,
    onDownloadEpisode: (Long) -> Unit,
    onCancelDownload: (Long) -> Unit,
    onDeleteDownload: (Long) -> Unit,
    onToggleListened: (episodeId: Long, isListened: Boolean) -> Unit,
) {
    var filter by remember { mutableStateOf(ShowFilter.UNLISTENED) }
    var showUnsubscribeConfirm by remember { mutableStateOf(false) }

    val filteredEpisodes = remember(episodes, filter) {
        when (filter) {
            ShowFilter.UNLISTENED -> episodes.filter { !it.isListened }
            ShowFilter.ALL -> episodes
            ShowFilter.DOWNLOADED -> episodes.filter { it.isDownloaded }
        }
    }

    val folderNames = remember(allFolders, assignedFolderIds) {
        allFolders.filter { it.id in assignedFolderIds }.map { it.name }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            windowInsets = WindowInsets(0, 0, 0, 0),
            title = {
                Text(
                    text = podcast?.title ?: "Show",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier.testTag("show_detail_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                    )
                }
            },
            actions = {
                IconButton(
                    onClick = { showUnsubscribeConfirm = true },
                    modifier = Modifier.testTag("unsubscribe_podcast_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = stringResource(R.string.action_unsubscribe),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            },
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = (bottomPaddingDp + 24).dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (podcast != null) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PodcastArtwork(
                                url = podcast.artworkUrl,
                                contentDescription = podcast.title,
                                size = 88.dp,
                                cornerRadius = 18.dp,
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = podcast.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = podcast.author,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(Modifier.height(6.dp))
                                FilledTonalButton(
                                    onClick = onAssignFoldersClick,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("show_detail_folders_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DriveFileMove,
                                        contentDescription = null,
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (folderNames.isEmpty()) "Add to folder"
                                        else folderNames.joinToString(", "),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }

                        if (podcast.description.isNotBlank()) {
                            var isShowDescExpanded by remember(podcast.id) { mutableStateOf(false) }
                            var canExpandShowDesc by remember(podcast.id) { mutableStateOf(false) }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateContentSize()
                                    .then(
                                        if (canExpandShowDesc || isShowDescExpanded) {
                                            Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { isShowDescExpanded = !isShowDescExpanded }
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .testTag("show_description_toggle"),
                            ) {
                                Text(
                                    text = podcast.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = if (isShowDescExpanded) Int.MAX_VALUE else 4,
                                    overflow = TextOverflow.Ellipsis,
                                    onTextLayout = { result ->
                                        if (!isShowDescExpanded && result.hasVisualOverflow) {
                                            canExpandShowDesc = true
                                        }
                                    },
                                )
                                if (canExpandShowDesc || isShowDescExpanded) {
                                    Text(
                                        text = if (isShowDescExpanded) "Show less" else "Show more",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(top = 4.dp),
                                    )
                                }
                            }
                        }

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ShowFilter.entries.forEach { option ->
                                FilterChip(
                                    selected = filter == option,
                                    onClick = { filter = option },
                                    label = { Text(option.label) },
                                    modifier = Modifier.testTag("show_filter_${option.name.lowercase()}"),
                                )
                            }
                        }
                    }
                }
            }

            items(filteredEpisodes, key = { it.id }) { episode ->
                val isActive = playbackState.activeEpisodeId == episode.id
                EpisodeCardRow(
                    episode = episode,
                    isActive = isActive,
                    isPlaying = isActive && playbackState.isPlaying,
                    showMarkListenedRemove = true,
                    onPlayClick = { onPlayEpisode(episode) },
                    onDownloadClick = { onDownloadEpisode(episode.id) },
                    onCancelDownloadClick = { onCancelDownload(episode.id) },
                    onDeleteDownloadClick = { onDeleteDownload(episode.id) },
                    onMarkListenedRemoveClick = {
                        onToggleListened(episode.id, !episode.isListened)
                    },
                )
            }
        }
    }

    if (showUnsubscribeConfirm && podcast != null) {
        AlertDialog(
            onDismissRequest = { showUnsubscribeConfirm = false },
            title = { Text("Unsubscribe?") },
            text = {
                Text("Remove \"${podcast.title}\" and delete any downloaded episodes on this device?")
            },
            dismissButton = {
                TextButton(onClick = { showUnsubscribeConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showUnsubscribeConfirm = false
                        onUnsubscribeClick()
                    },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Text(stringResource(R.string.action_unsubscribe))
                }
            },
        )
    }
}
