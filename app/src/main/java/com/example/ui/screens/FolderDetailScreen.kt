package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.EpisodeWithPodcast
import com.example.data.local.FolderEntity
import com.example.playback.PlaybackUiState
import com.example.ui.components.SwipeableFolderEpisodeRow
import com.example.ui.components.folderIconForKey
import com.example.ui.theme.folderColorSwatch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderDetailScreen(
    folder: FolderEntity?,
    episodes: List<EpisodeWithPodcast>,
    assignedPodcastCount: Int,
    playbackState: PlaybackUiState,
    bottomPaddingDp: Int,
    onBackClick: () -> Unit,
    onManageShowsClick: () -> Unit,
    onEditFolderClick: () -> Unit,
    onPlayEpisode: (EpisodeWithPodcast) -> Unit,
    onDownloadEpisode: (Long) -> Unit,
    onCancelDownload: (Long) -> Unit,
    onDeleteDownload: (Long) -> Unit,
    onMarkListenedRemove: (Long) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            windowInsets = WindowInsets(0, 0, 0, 0),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (folder != null) {
                        val swatch = folderColorSwatch(folder.colorKey)
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(swatch.containerColor),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = folderIconForKey(folder.iconKey),
                                contentDescription = null,
                                tint = swatch.onContainerColor,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Column {
                        Text(
                            text = folder?.name ?: "Folder",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = when (episodes.size) {
                                0 -> "Newest first · All caught up"
                                1 -> "Newest first · 1 episode"
                                else -> "Newest first · ${episodes.size} episodes"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
            navigationIcon = {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier.testTag("folder_detail_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                    )
                }
            },
            actions = {
                IconButton(
                    onClick = onManageShowsClick,
                    modifier = Modifier.testTag("manage_folder_shows_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.LibraryAdd,
                        contentDescription = stringResource(R.string.action_manage_shows),
                    )
                }
                IconButton(
                    onClick = onEditFolderClick,
                    modifier = Modifier.testTag("folder_detail_edit_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Edit folder",
                    )
                }
            },
        )

        if (folder?.autoDownloadEnabled == true) {
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Wifi,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Wi-Fi auto-download is active for this folder.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                }
            }
        }

        if (episodes.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                    modifier = Modifier.size(56.dp),
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = if (assignedPodcastCount == 0) {
                        "No shows in this folder yet"
                    } else {
                        stringResource(R.string.empty_folder_episodes_title)
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (assignedPodcastCount == 0) {
                        "Add one or more subscribed podcasts to populate this newest-first queue."
                    } else {
                        stringResource(R.string.empty_folder_episodes_subtitle)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onManageShowsClick,
                    modifier = Modifier.testTag("empty_folder_add_shows_button"),
                ) {
                    Text(stringResource(R.string.action_manage_shows))
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = (bottomPaddingDp + 24).dp,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item {
                    Text(
                        text = "Swipe any episode or tap ✓ to mark listened & remove from this group.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    )
                }

                items(
                    items = episodes,
                    key = { it.id },
                ) { episode ->
                    val isActive = playbackState.activeEpisodeId == episode.id
                    SwipeableFolderEpisodeRow(
                        episode = episode,
                        isActive = isActive,
                        isPlaying = isActive && playbackState.isPlaying,
                        activePositionMs = if (isActive) playbackState.positionMs else null,
                        playbackSpeed = playbackState.playbackSpeed,
                        onPlayClick = { onPlayEpisode(episode) },
                        onDownloadClick = { onDownloadEpisode(episode.id) },
                        onCancelDownloadClick = { onCancelDownload(episode.id) },
                        onDeleteDownloadClick = { onDeleteDownload(episode.id) },
                        onMarkListenedRemoveClick = { onMarkListenedRemove(episode.id) },
                    )
                }
            }
        }
    }
}
