package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.LibraryStatsRow
import java.util.Locale

@Composable
fun SettingsStatsCard(
    totalListenedSeconds: Long,
    libraryStats: LibraryStatsRow,
    onResetListeningTime: () -> Unit,
) {
    var showResetConfirm by remember { mutableStateOf(false) }

    val listeningTimeText = remember(totalListenedSeconds) {
        formatListeningTime(totalListenedSeconds)
    }
    val offlineSizeText = remember(libraryStats.downloadedBytes) {
        formatStorageSize(libraryStats.downloadedBytes)
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Headphones,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Your listening snapshot",
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
                TextButton(
                    onClick = { showResetConfirm = true },
                    enabled = totalListenedSeconds > 0L,
                    modifier = Modifier.testTag("settings_reset_stats_button"),
                ) {
                    Text("Reset time")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatTile(
                    icon = Icons.Filled.Schedule,
                    value = listeningTimeText,
                    label = "Time listened",
                    subtitle = if (totalListenedSeconds > 0L) "Tracked playback" else "Start playing to track",
                    modifier = Modifier.weight(1f).testTag("stat_time_listened"),
                )
                StatTile(
                    icon = Icons.Filled.CheckCircle,
                    value = libraryStats.listenedEpisodeCount.toString(),
                    label = "Episodes finished",
                    subtitle = "Marked listened",
                    modifier = Modifier.weight(1f).testTag("stat_episodes_finished"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatTile(
                    icon = Icons.Filled.Podcasts,
                    value = libraryStats.podcastCount.toString(),
                    label = "Shows subscribed",
                    subtitle = "Active RSS feeds",
                    modifier = Modifier.weight(1f).testTag("stat_shows_subscribed"),
                )
                StatTile(
                    icon = Icons.Filled.Folder,
                    value = libraryStats.folderCount.toString(),
                    label = "Folders",
                    subtitle = "Synced to Android Auto",
                    modifier = Modifier.weight(1f).testTag("stat_folders_count"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatTile(
                    icon = Icons.Filled.CloudDone,
                    value = libraryStats.downloadedEpisodeCount.toString(),
                    label = "Offline episodes",
                    subtitle = offlineSizeText,
                    modifier = Modifier.weight(1f).testTag("stat_offline_episodes"),
                )
                StatTile(
                    icon = Icons.Filled.QueueMusic,
                    value = libraryStats.unlistenedEpisodeCount.toString(),
                    label = "Unlistened queue",
                    subtitle = "Ready to play",
                    modifier = Modifier.weight(1f).testTag("stat_unlistened_queue"),
                )
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset listening time?") },
            text = {
                Text("This resets your tracked listening time back to 0m. Your podcasts, folders, and finished episodes stay untouched.")
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        onResetListeningTime()
                    },
                    modifier = Modifier.testTag("confirm_reset_stats_button"),
                ) {
                    Text("Reset")
                }
            },
        )
    }
}

@Composable
private fun StatTile(
    icon: ImageVector,
    value: String,
    label: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

internal fun formatListeningTime(totalSeconds: Long): String {
    if (totalSeconds <= 0L) return "0m"
    if (totalSeconds < 60L) return "< 1m"
    val totalMinutes = totalSeconds / 60L
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return when {
        hours >= 100L -> "${hours}h"
        hours > 0L && minutes > 0L -> "${hours}h ${minutes}m"
        hours > 0L -> "${hours}h"
        else -> "${minutes}m"
    }
}

private fun formatStorageSize(bytes: Long): String {
    if (bytes <= 0L) return "0 MB on device"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024.0) {
        String.format(Locale.getDefault(), "%.1f GB on device", mb / 1024.0)
    } else {
        String.format(Locale.getDefault(), "%.1f MB on device", mb)
    }
}
