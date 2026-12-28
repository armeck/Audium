package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.FolderEntity
import com.example.data.local.PodcastEntity
import com.example.data.local.PodcastWithMeta
import com.example.ui.components.PodcastArtwork
import com.example.ui.theme.folderColorSwatch
import com.example.ui.theme.onUnreadBadgeColor
import com.example.ui.theme.unreadBadgeColor

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalLayoutApi::class,
    ExperimentalFoundationApi::class,
)
@Composable
fun ShowsScreen(
    shows: List<PodcastWithMeta>,
    folders: List<FolderEntity>,
    isRefreshing: Boolean,
    isGridView: Boolean,
    bottomPaddingDp: Int,
    onToggleViewMode: (Boolean) -> Unit,
    onShowClick: (Long) -> Unit,
    onAssignFoldersClick: (PodcastEntity) -> Unit,
    onRefreshClick: () -> Unit,
    onDiscoverClick: () -> Unit,
    onSettingsClick: () -> Unit,
) {
    val folderMap = folders.associateBy { it.id }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            windowInsets = WindowInsets(0, 0, 0, 0),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Podcasts,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        text = stringResource(R.string.nav_shows),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                }
            },
            actions = {
                if (shows.isNotEmpty()) {
                    IconButton(
                        onClick = { onToggleViewMode(!isGridView) },
                        modifier = Modifier.testTag("shows_view_toggle_button"),
                    ) {
                        Icon(
                            imageVector = if (isGridView) {
                                Icons.AutoMirrored.Filled.ViewList
                            } else {
                                Icons.Filled.GridView
                            },
                            contentDescription = if (isGridView) {
                                "Switch to list view"
                            } else {
                                "Switch to grid view"
                            },
                        )
                    }
                }
                IconButton(
                    onClick = onRefreshClick,
                    modifier = Modifier.testTag("shows_refresh_button"),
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
                    modifier = Modifier.testTag("shows_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = stringResource(R.string.action_settings),
                    )
                }
            },
        )

        if (shows.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Podcasts,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                    modifier = Modifier.size(64.dp),
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.empty_shows_title),
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.empty_shows_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onDiscoverClick,
                    modifier = Modifier.testTag("shows_empty_discover_button"),
                ) {
                    Text("Discover podcasts")
                }
            }
        } else {
            AnimatedContent(
                targetState = isGridView,
                transitionSpec = {
                    (fadeIn(tween(200)) + scaleIn(initialScale = 0.96f, animationSpec = tween(220))) togetherWith
                        fadeOut(tween(150))
                },
                label = "shows_view_mode",
            ) { gridMode ->
                if (gridMode) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 112.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("shows_grid"),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 6.dp,
                            bottom = (bottomPaddingDp + 24).dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        items(shows, key = { it.podcast.id }) { item ->
                            ShowGridTile(
                                item = item,
                                assignedFolders = item.folderIds.mapNotNull { folderMap[it] },
                                onClick = { onShowClick(item.podcast.id) },
                                onLongClick = { onAssignFoldersClick(item.podcast) },
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("shows_list"),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 6.dp,
                    bottom = (bottomPaddingDp + 24).dp,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(shows, key = { it.podcast.id }) { item ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onShowClick(item.podcast.id) }
                            .testTag("show_card_${item.podcast.id}"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(modifier = Modifier.size(68.dp)) {
                                PodcastArtwork(
                                    url = item.podcast.artworkUrl,
                                    contentDescription = item.podcast.title,
                                    size = 62.dp,
                                    cornerRadius = 14.dp,
                                    modifier = Modifier.align(Alignment.BottomStart),
                                )
                                if (item.unlistenedCount > 0) {
                                    Surface(
                                        shape = CircleShape,
                                        color = unreadBadgeColor(),
                                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surfaceContainerLow),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .testTag("shows_unread_badge_${item.podcast.id}"),
                                    ) {
                                        Text(
                                            text = if (item.unlistenedCount > 99) "99+" else item.unlistenedCount.toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = onUnreadBadgeColor(),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.podcast.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${item.unlistenedCount} unlistened · ${item.podcast.author}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (item.unlistenedCount > 0) {
                                        unreadBadgeColor()
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (item.folderIds.isNotEmpty()) {
                                    Spacer(Modifier.height(6.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        item.folderIds.mapNotNull { folderMap[it] }.forEach { assignedFolder ->
                                            val swatch = folderColorSwatch(assignedFolder.colorKey)
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = swatch.containerColor,
                                            ) {
                                                Text(
                                                    text = assignedFolder.name,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = swatch.onContainerColor,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            IconButton(
                                onClick = { onAssignFoldersClick(item.podcast) },
                                modifier = Modifier.testTag("assign_folders_button_${item.podcast.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DriveFileMove,
                                    contentDescription = "Assign ${item.podcast.title} to folders",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    }
                }
            }
        }
    }
}
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ShowGridTile(
    item: PodcastWithMeta,
    assignedFolders: List<FolderEntity>,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .testTag("show_grid_card_${item.podcast.id}"),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val tileWidth = maxWidth
            val artSize = (tileWidth - 6.dp).coerceAtLeast(80.dp)
            Box(modifier = Modifier.size(tileWidth)) {
                PodcastArtwork(
                    url = item.podcast.artworkUrl,
                    contentDescription = item.podcast.title,
                    size = artSize,
                    cornerRadius = 18.dp,
                    modifier = Modifier.align(Alignment.BottomStart),
                )
                if (item.unlistenedCount > 0) {
                    Surface(
                        shape = CircleShape,
                        color = unreadBadgeColor(),
                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .testTag("shows_grid_unread_badge_${item.podcast.id}"),
                    ) {
                        Text(
                            text = if (item.unlistenedCount > 99) "99+" else item.unlistenedCount.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = onUnreadBadgeColor(),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        Text(
            text = item.podcast.title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp),
        )

        if (assignedFolders.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 2.dp),
            ) {
                assignedFolders.take(4).forEach { folder ->
                    val swatch = folderColorSwatch(folder.colorKey)
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(swatch.iconTint),
                    )
                }
            }
        }
    }
}
