package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.FolderColors
import com.example.data.local.FolderEntity
import com.example.data.local.FolderIcons
import com.example.data.local.PodcastEntity
import com.example.ui.theme.folderColorSwatch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FolderEditorDialog(
    initialFolder: FolderEntity? = null,
    onDismiss: () -> Unit,
    onSave: (name: String, iconKey: String, colorKey: String, autoDownload: Boolean) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    var name by remember(initialFolder) { mutableStateOf(initialFolder?.name.orEmpty()) }
    var iconKey by remember(initialFolder) { mutableStateOf(initialFolder?.iconKey ?: "folder") }
    var colorKey by remember(initialFolder) { mutableStateOf(initialFolder?.colorKey ?: "default") }
    var autoDownload by remember(initialFolder) {
        mutableStateOf(initialFolder?.autoDownloadEnabled ?: false)
    }
    val previewSwatch = folderColorSwatch(colorKey)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(previewSwatch.containerColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = folderIconForKey(iconKey),
                        contentDescription = null,
                        tint = previewSwatch.onContainerColor,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Text(
                    text = if (initialFolder == null) "New folder" else "Edit folder",
                    style = MaterialTheme.typography.titleLarge,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Folder name") },
                    placeholder = { Text("News, History, Sports...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("folder_name_input"),
                )

                Text(
                    text = "Icon color",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    FolderColors.options.forEach { (key, label) ->
                        val swatch = folderColorSwatch(key)
                        val isSelected = colorKey == key
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.RadioButton) { colorKey = key }
                                .semantics {
                                    contentDescription = "$label folder icon color"
                                    selected = isSelected
                                }
                                .testTag("folder_color_$key"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(swatch.iconTint)
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(
                                                width = 2.5.dp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                shape = CircleShape,
                                            )
                                        } else {
                                            Modifier
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "Icon",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    FolderIcons.options.forEach { (key, label) ->
                        val isSelected = iconKey == key
                        FilterChip(
                            selected = isSelected,
                            onClick = { iconKey = key },
                            leadingIcon = {
                                Icon(
                                    imageVector = folderIconForKey(key),
                                    contentDescription = null,
                                    tint = if (isSelected) {
                                        previewSwatch.iconTint
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            label = { Text(label) },
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { autoDownload = !autoDownload }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Auto-download on Wi-Fi",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = "Fetch new episodes in this folder",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = autoDownload,
                        onCheckedChange = { autoDownload = it },
                        modifier = Modifier.testTag("folder_autodownload_switch"),
                    )
                }

                if (onDelete != null) {
                    Spacer(Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_folder_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Delete folder (keeps shows)")
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name.trim(), iconKey, colorKey, autoDownload) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("save_folder_button"),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
    )
}

@Composable
fun AddRssUrlDialog(
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit,
) {
    var url by remember { mutableStateOf("") }
    val isValid = url.trim().startsWith("http://") || url.trim().startsWith("https://")

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.RssFeed,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = { Text("Add RSS feed URL") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Paste any podcast RSS feed URL to subscribe directly and sync episodes locally.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Feed URL") },
                    placeholder = { Text("https://example.com/podcast.xml") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rss_url_input"),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(url.trim()) },
                enabled = isValid,
                modifier = Modifier.testTag("submit_rss_button"),
            ) {
                Text(stringResource(R.string.action_subscribe))
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssignPodcastToFoldersSheet(
    podcastTitle: String,
    folders: List<FolderEntity>,
    initialSelectedIds: Set<Long>,
    onDismiss: () -> Unit,
    onSave: (Set<Long>) -> Unit,
    onCreateNewFolder: () -> Unit,
) {
    var selected by remember(initialSelectedIds) { mutableStateOf(initialSelectedIds) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = "Add to folders",
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = podcastTitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(14.dp))

            if (folders.isEmpty()) {
                Text(
                    text = "You haven't created any folders yet. Create one like News, History, or Sports.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onCreateNewFolder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sheet_create_folder_button"),
                ) {
                    Text(stringResource(R.string.action_create_folder))
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((folders.size * 60).coerceAtMost(300).dp),
                ) {
                    items(folders, key = { it.id }) { folder ->
                        val checked = folder.id in selected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selected = if (checked) selected - folder.id else selected + folder.id
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val swatch = folderColorSwatch(folder.colorKey)
                            Icon(
                                imageVector = folderIconForKey(folder.iconKey),
                                contentDescription = null,
                                tint = swatch.iconTint,
                            )
                            Spacer(Modifier.width(14.dp))
                            Text(
                                text = folder.name,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f),
                            )
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    selected = if (checked) selected - folder.id else selected + folder.id
                                },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TextButton(
                        onClick = onCreateNewFolder,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.action_create_folder))
                    }
                    Button(
                        onClick = { onSave(selected) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_folder_assignment_button"),
                    ) {
                        Text(stringResource(R.string.action_save))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageFolderShowsSheet(
    folderName: String,
    allPodcasts: List<PodcastEntity>,
    initialSelectedIds: Set<Long>,
    onDismiss: () -> Unit,
    onSave: (Set<Long>) -> Unit,
) {
    var selected by remember(initialSelectedIds) { mutableStateOf(initialSelectedIds) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = "Shows in $folderName",
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = "Select podcasts whose newest unlistened episodes appear in this group.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))

            if (allPodcasts.isEmpty()) {
                Text(
                    text = "Subscribe to podcasts in the Discover tab first.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text("Done")
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((allPodcasts.size * 68).coerceAtMost(360).dp),
                ) {
                    items(allPodcasts, key = { it.id }) { podcast ->
                        val checked = podcast.id in selected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selected = if (checked) selected - podcast.id else selected + podcast.id
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PodcastArtwork(
                                url = podcast.artworkUrl,
                                contentDescription = podcast.title,
                                size = 44.dp,
                                cornerRadius = 10.dp,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = podcast.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = podcast.author,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    selected = if (checked) selected - podcast.id else selected + podcast.id
                                },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = { onSave(selected) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_folder_shows_button"),
                ) {
                    Text(stringResource(R.string.action_save))
                }
            }
        }
    }
}
