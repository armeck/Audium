package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.FolderEntity
import com.example.data.local.FolderIcons
import com.example.data.local.FolderSummary
import com.example.data.local.PodcastWithMeta
import com.example.ui.components.BundledIllustration
import com.example.ui.components.PodcastArtwork
import com.example.ui.components.folderIconForKey
import com.example.ui.theme.AudiumMotion
import com.example.ui.theme.folderColorSwatch
import com.example.ui.theme.onUnreadBadgeColor
import com.example.ui.theme.unreadBadgeColor
import com.example.data.remote.OpmlCodec

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FoldersScreen(
    folderSummaries: List<FolderSummary>,
    podcasts: List<PodcastWithMeta>,
    isRefreshing: Boolean,
    bottomPaddingDp: Int,
    onFolderClick: (Long) -> Unit,
    onShowClick: (Long) -> Unit,
    onManageFolderShowsClick: (FolderEntity) -> Unit,
    onCreateFolderClick: () -> Unit,
    onQuickPresetClick: (name: String, iconKey: String) -> Unit,
    onEditFolderClick: (FolderEntity) -> Unit,
    onMoveFolderUp: (Long) -> Unit,
    onMoveFolderDown: (Long) -> Unit,
    onRefreshClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onDiscoverClick: () -> Unit,
) {
    var isReordering by remember { mutableStateOf(false) }

    val showsByFolder = remember(folderSummaries, podcasts) {
        folderSummaries.associate { summary ->
            val inFolder = podcasts
                .filter { summary.folder.id in it.folderIds }
                .sortedWith(
                    compareByDescending<PodcastWithMeta> { it.unlistenedCount > 0 }
                        .thenByDescending { it.unlistenedCount }
                        .thenBy { it.podcast.title.lowercase() },
                )
            summary.folder.id to inFolder
        }
    }

    val unfiledShows = remember(podcasts) {
        podcasts
            .filter { it.folderIds.isEmpty() }
            .sortedWith(
                compareByDescending<PodcastWithMeta> { it.unlistenedCount > 0 }
                    .thenByDescending { it.unlistenedCount }
                    .thenBy { it.podcast.title.lowercase() },
            )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize(),
        ) {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Folder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp),
                        )
                        Text(
                            text = stringResource(R.string.nav_folders),
                            style = MaterialTheme.typography.headlineSmall,
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onRefreshClick,
                        modifier = Modifier.testTag("refresh_feeds_button"),
                    ) {
                        if (isRefreshing) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = stringResource(R.string.action_refresh),
                            )
                        }
                    }
                    IconButton(
                        onClick = onSettingsClick,
                        modifier = Modifier.testTag("open_settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.action_settings),
                        )
                    }
                },
            )

            if (folderSummaries.isEmpty() && podcasts.isEmpty()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 24.dp,
                        end = 24.dp,
                        top = 12.dp,
                        bottom = (bottomPaddingDp + 96).dp,
                    ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    item {
                        BundledIllustration(
                            drawableRes = R.drawable.img_empty_folders_1798419079701,
                            contentDescription = "Organized podcast listening folders",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp),
                        )
                        Spacer(Modifier.height(20.dp))
                        Text(
                            text = stringResource(R.string.empty_folders_title),
                            style = MaterialTheme.typography.headlineSmall,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.empty_folders_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(22.dp))
                        Text(
                            text = "Quick start folders",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            FolderIcons.quickPresets.forEach { (presetName, iconKey) ->
                                val presetSwatch = folderColorSwatch(OpmlCodec.inferFolderColorKey(presetName))
                                AssistChip(
                                    onClick = { onQuickPresetClick(presetName, iconKey) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = folderIconForKey(iconKey),
                                            contentDescription = null,
                                            tint = presetSwatch.iconTint,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    label = { Text("+ $presetName") },
                                    modifier = Modifier.testTag("preset_folder_${presetName.lowercase()}"),
                                )
                            }
                        }
                        Spacer(Modifier.height(24.dp))
                        Button(
                            onClick = onDiscoverClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("empty_state_discover_button"),
                        ) {
                            Text("Find podcasts to subscribe")
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = 0.dp,
                        bottom = (bottomPaddingDp + 100).dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    // Quick folder strip for instant jump straight into any folder queue
                    if (folderSummaries.isNotEmpty()) {
                        item(key = "quick_folder_strip") {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Folders",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (folderSummaries.size > 1) {
                                        TextButton(
                                            onClick = { isReordering = !isReordering },
                                            modifier = Modifier.testTag("toggle_folder_reorder_button"),
                                        ) {
                                            Icon(
                                                imageVector = if (isReordering) {
                                                    Icons.Filled.Check
                                                } else {
                                                    Icons.Filled.SwapVert
                                                },
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (isReordering) "Done" else "Reorder")
                                        }
                                    }
                                }

                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.testTag("quick_folder_strip_row"),
                                ) {
                                    items(
                                        items = folderSummaries,
                                        key = { "chip_${it.folder.id}" },
                                    ) { summary ->
                                        QuickFolderChip(
                                            summary = summary,
                                            onClick = { onFolderClick(summary.folder.id) },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Sectioned folder rows with horizontal cover-art tiles
                    itemsIndexed(
                        items = folderSummaries,
                        key = { _, item -> "section_${item.folder.id}" },
                    ) { index, summary ->
                        val sectionShows = showsByFolder[summary.folder.id].orEmpty()
                        FolderSection(
                            summary = summary,
                            shows = sectionShows,
                            showReorderControls = isReordering,
                            canMoveUp = index > 0,
                            canMoveDown = index < folderSummaries.lastIndex,
                            onFolderClick = { onFolderClick(summary.folder.id) },
                            onShowClick = onShowClick,
                            onManageShowsClick = { onManageFolderShowsClick(summary.folder) },
                            onEditFolderClick = { onEditFolderClick(summary.folder) },
                            onMoveUpClick = { onMoveFolderUp(summary.folder.id) },
                            onMoveDownClick = { onMoveFolderDown(summary.folder.id) },
                        )
                    }

                    // Unfiled podcasts section so subscribed shows are never hidden
                    if (unfiledShows.isNotEmpty()) {
                        item(key = "section_unfiled") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column {
                                        Text(
                                            text = "Unfiled",
                                            style = MaterialTheme.typography.titleLarge,
                                        )
                                        Text(
                                            text = if (unfiledShows.size == 1) {
                                                "1 show not yet in a folder (auto-grouped)"
                                            } else {
                                                "${unfiledShows.size} shows not yet in a folder (auto-grouped)"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    items(
                                        items = unfiledShows,
                                        key = { "unfiled_${it.podcast.id}" },
                                    ) { show ->
                                        PodcastCoverTile(
                                            show = show,
                                            onClick = { onShowClick(show.podcast.id) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = onCreateFolderClick,
            shape = RoundedCornerShape(20.dp),
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = { Text(stringResource(R.string.action_create_folder)) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = (bottomPaddingDp + 16).dp)
                .testTag("create_folder_fab"),
        )
    }
}

@Composable
private fun QuickFolderChip(
    summary: FolderSummary,
    onClick: () -> Unit,
) {
    val folder = summary.folder
    val swatch = folderColorSwatch(folder.colorKey)
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 1.dp,
        modifier = Modifier.testTag("quick_folder_chip_${folder.id}"),
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = folderIconForKey(folder.iconKey),
                contentDescription = null,
                tint = swatch.iconTint,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = folder.name,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (summary.unlistenedCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = unreadBadgeColor(),
                ) {
                    Text(
                        text = if (summary.unlistenedCount > 99) "99+" else summary.unlistenedCount.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = onUnreadBadgeColor(),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun FolderSection(
    summary: FolderSummary,
    shows: List<PodcastWithMeta>,
    showReorderControls: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onFolderClick: () -> Unit,
    onShowClick: (Long) -> Unit,
    onManageShowsClick: () -> Unit,
    onEditFolderClick: () -> Unit,
    onMoveUpClick: () -> Unit,
    onMoveDownClick: () -> Unit,
) {
    val folder = summary.folder
    val swatch = folderColorSwatch(folder.colorKey)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = AudiumMotion.spatialSpring())
            .testTag("folder_section_${folder.id}"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Section header — tapping title opens newest-first folder queue
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onFolderClick)
                .padding(start = 16.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(swatch.containerColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = folderIconForKey(folder.iconKey),
                    contentDescription = folder.name,
                    tint = swatch.onContainerColor,
                    modifier = Modifier.size(20.dp),
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = folder.name,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (folder.autoDownloadEnabled) {
                        Icon(
                            imageVector = Icons.Filled.Wifi,
                            contentDescription = "Auto-download on Wi-Fi enabled",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    if (summary.downloadedCount > 0) {
                        Icon(
                            imageVector = Icons.Filled.CloudDone,
                            contentDescription = "${summary.downloadedCount} offline episodes",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
                val epLabel = when (summary.unlistenedCount) {
                    0 -> "All caught up"
                    1 -> "1 unlistened"
                    else -> "${summary.unlistenedCount} unlistened"
                }
                Text(
                    text = epLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (summary.unlistenedCount > 0) {
                        unreadBadgeColor()
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }

            AnimatedVisibility(visible = showReorderControls) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onMoveUpClick,
                        enabled = canMoveUp,
                        modifier = Modifier.testTag("move_folder_up_${folder.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ArrowUpward,
                            contentDescription = "Move ${folder.name} up",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(
                        onClick = onMoveDownClick,
                        enabled = canMoveDown,
                        modifier = Modifier.testTag("move_folder_down_${folder.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ArrowDownward,
                            contentDescription = "Move ${folder.name} down",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            if (!showReorderControls) {
                IconButton(
                    onClick = onEditFolderClick,
                    modifier = Modifier.testTag("edit_folder_button_${folder.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Edit ${folder.name}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(
                    onClick = onFolderClick,
                    modifier = Modifier.testTag("open_folder_button_${folder.id}"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Open ${folder.name}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (shows.isEmpty()) {
            Surface(
                onClick = onManageShowsClick,
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("empty_folder_section_add_${folder.id}"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.LibraryAdd,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Add podcasts to ${folder.name}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.testTag("folder_tiles_row_${folder.id}"),
            ) {
                items(
                    items = shows,
                    key = { "tile_${folder.id}_${it.podcast.id}" },
                ) { show ->
                    PodcastCoverTile(
                        show = show,
                        onClick = { onShowClick(show.podcast.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PodcastCoverTile(
    show: PodcastWithMeta,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(116.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("home_podcast_tile_${show.podcast.id}"),
    ) {
        Box(modifier = Modifier.size(116.dp)) {
            PodcastArtwork(
                url = show.podcast.artworkUrl,
                contentDescription = show.podcast.title,
                size = 108.dp,
                cornerRadius = 18.dp,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(bottom = 0.dp, start = 0.dp),
            )

            if (show.unlistenedCount > 0) {
                val badgeText = if (show.unlistenedCount > 99) "99+" else show.unlistenedCount.toString()
                Surface(
                    shape = CircleShape,
                    color = unreadBadgeColor(),
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag("unread_badge_${show.podcast.id}"),
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = onUnreadBadgeColor(),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        Text(
            text = show.podcast.title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp),
        )
    }
}
