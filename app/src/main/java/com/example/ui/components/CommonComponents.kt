package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SentimentVerySatisfied
import androidx.compose.material.icons.filled.SportsBasketball
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.DownloadStatus
import com.example.data.local.EpisodeWithPodcast
import com.example.ui.theme.AudiumMotion
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

fun folderIconForKey(key: String): ImageVector = when (key) {
    "news" -> Icons.Filled.Newspaper
    "history" -> Icons.Filled.AccountBalance
    "sports" -> Icons.Filled.SportsBasketball
    "tech" -> Icons.Filled.Memory
    "science" -> Icons.Filled.Science
    "comedy" -> Icons.Filled.SentimentVerySatisfied
    "music" -> Icons.Filled.MusicNote
    "business" -> Icons.Filled.BusinessCenter
    "travel" -> Icons.Filled.DirectionsCar
    "books" -> Icons.AutoMirrored.Filled.MenuBook
    "health" -> Icons.Filled.Favorite
    else -> Icons.Filled.Folder
}

fun formatDurationMs(ms: Long): String {
    if (ms <= 0L) return ""
    val totalSeconds = ms / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return when {
        hours > 0 -> String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        else -> String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

fun adjustDurationForSpeed(ms: Long, speed: Float): Long {
    if (ms <= 0L) return 0L
    val safeSpeed = speed.takeIf { it > 0.1f } ?: 1.0f
    return (ms / safeSpeed).toLong().coerceAtLeast(0L)
}

fun formatDurationLabel(ms: Long): String {
    if (ms <= 0L) return ""
    val minutes = (ms / 60_000L).coerceAtLeast(1L)
    val hours = minutes / 60L
    val remMin = minutes % 60L
    return if (hours > 0) "${hours}h ${remMin}m" else "${minutes} min"
}

fun formatRelativeDate(epochMs: Long): String {
    if (epochMs <= 0L) return ""
    val now = System.currentTimeMillis()
    val diff = now - epochMs
    val hours = TimeUnit.MILLISECONDS.toHours(diff)
    val days = TimeUnit.MILLISECONDS.toDays(diff)
    return when {
        hours < 1 -> "Just now"
        hours < 24 -> "${hours}h ago"
        days == 1L -> "Yesterday"
        days < 7 -> "${days}d ago"
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(epochMs))
    }
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return ""
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024.0) {
        String.format(Locale.US, "%.1f GB", mb / 1024.0)
    } else {
        String.format(Locale.US, "%.1f MB", mb)
    }
}

@Composable
fun PodcastArtwork(
    url: String,
    contentDescription: String,
    size: Dp,
    cornerRadius: Dp = 12.dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.Podcasts,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.55f),
            modifier = Modifier.size(size * 0.45f),
        )
        if (url.isNotBlank()) {
            AsyncImage(
                model = url,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
fun BundledIllustration(
    drawableRes: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(drawableRes)
    } else {
        null
    }
    AsyncImage(
        model = drawableRes,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = ContentScale.Fit,
        modifier = modifier
            .clip(RoundedCornerShape(24.dp)),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeableFolderEpisodeRow(
    episode: EpisodeWithPodcast,
    isActive: Boolean,
    isPlaying: Boolean,
    onPlayClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onCancelDownloadClick: () -> Unit,
    onDeleteDownloadClick: () -> Unit,
    onMarkListenedRemoveClick: () -> Unit,
    activePositionMs: Long? = null,
    playbackSpeed: Float = 1.0f,
    modifier: Modifier = Modifier,
) {
    val dismissState = rememberSwipeToDismissBoxState()
    LaunchedEffect(dismissState.currentValue) {
        if (dismissState.currentValue == SwipeToDismissBoxValue.EndToStart ||
            dismissState.currentValue == SwipeToDismissBoxValue.StartToEnd
        ) {
            onMarkListenedRemoveClick()
            dismissState.snapTo(SwipeToDismissBoxValue.Settled)
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        backgroundContent = {
            val bgColor by animateColorAsState(
                targetValue = if (dismissState.targetValue == SwipeToDismissBoxValue.Settled) {
                    MaterialTheme.colorScheme.surfaceVariant
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                },
                label = "swipe_bg",
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(20.dp))
                    .background(bgColor)
                    .padding(horizontal = 24.dp),
                contentAlignment = if (dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd) {
                    Alignment.CenterStart
                } else {
                    Alignment.CenterEnd
                },
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_mark_listened_remove),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        },
        content = {
            EpisodeCardRow(
                episode = episode,
                isActive = isActive,
                isPlaying = isPlaying,
                showMarkListenedRemove = true,
                onPlayClick = onPlayClick,
                onDownloadClick = onDownloadClick,
                onCancelDownloadClick = onCancelDownloadClick,
                onDeleteDownloadClick = onDeleteDownloadClick,
                onMarkListenedRemoveClick = onMarkListenedRemoveClick,
                activePositionMs = activePositionMs,
                playbackSpeed = playbackSpeed,
            )
        },
    )
}

@Composable
fun EpisodeCardRow(
    episode: EpisodeWithPodcast,
    isActive: Boolean,
    isPlaying: Boolean,
    showMarkListenedRemove: Boolean,
    onPlayClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onCancelDownloadClick: () -> Unit,
    onDeleteDownloadClick: () -> Unit,
    onMarkListenedRemoveClick: () -> Unit,
    activePositionMs: Long? = null,
    playbackSpeed: Float = 1.0f,
    modifier: Modifier = Modifier,
) {
    val containerColor by animateColorAsState(
        targetValue = if (isActive) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        label = "episode_card_bg",
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onPlayClick)
            .testTag("episode_card_${episode.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                PodcastArtwork(
                    url = episode.resolvedArtworkUrl,
                    contentDescription = episode.podcastTitle,
                    size = 60.dp,
                    cornerRadius = 14.dp,
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = episode.podcastTitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        val relDate = formatRelativeDate(episode.publishedAtMs)
                        if (relDate.isNotBlank()) {
                            Text(
                                text = "· $relDate",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = episode.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (episode.isListened) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (episode.description.isNotBlank()) {
                        var isDescriptionExpanded by remember(episode.id) { mutableStateOf(false) }
                        var canExpandDescription by remember(episode.id) { mutableStateOf(false) }

                        Spacer(Modifier.height(3.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateContentSize(animationSpec = AudiumMotion.spatialSpring())
                                .then(
                                    if (canExpandDescription || isDescriptionExpanded) {
                                        Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { isDescriptionExpanded = !isDescriptionExpanded }
                                    } else {
                                        Modifier
                                    },
                                )
                                .testTag("episode_description_toggle_${episode.id}"),
                        ) {
                            Text(
                                text = episode.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = if (isDescriptionExpanded) Int.MAX_VALUE else 2,
                                overflow = TextOverflow.Ellipsis,
                                onTextLayout = { result ->
                                    if (!isDescriptionExpanded && result.hasVisualOverflow) {
                                        canExpandDescription = true
                                    }
                                },
                            )
                            if (canExpandDescription || isDescriptionExpanded) {
                                Text(
                                    text = if (isDescriptionExpanded) "Show less" else "Show more",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                                )
                            }
                        }
                    }
                }
            }

            val effectivePositionMs = if (isActive && activePositionMs != null) {
                activePositionMs.coerceAtLeast(0L)
            } else {
                episode.playbackPositionMs.coerceAtLeast(0L)
            }
            if ((effectivePositionMs > 0L || isActive) && episode.durationMs > 0L && !episode.isListened) {
                Spacer(Modifier.height(10.dp))
                val progress = (effectivePositionMs.toFloat() / episode.durationMs.toFloat())
                    .coerceIn(0.02f, 1f)
                if (isActive && isPlaying) {
                    SquigglyProgressBar(
                        progress = progress,
                        isAnimating = true,
                        strokeWidth = 2.6.dp,
                        amplitude = 1.8.dp,
                        wavelength = 16.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(CircleShape),
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Play / Pause pill + duration metadata
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val playPillCorner by animateDpAsState(
                        targetValue = if (isActive && isPlaying) 12.dp else 22.dp,
                        animationSpec = AudiumMotion.morphCornerSpring(),
                        label = "episode_play_pill_corner",
                    )
                    val playPillColor by animateColorAsState(
                        targetValue = if (isActive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                        label = "episode_play_pill_color",
                    )
                    Surface(
                        onClick = onPlayClick,
                        shape = RoundedCornerShape(playPillCorner),
                        color = playPillColor,
                        modifier = Modifier.testTag("play_episode_button_${episode.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = when {
                                    isActive && isPlaying -> Icons.Filled.Pause
                                    isActive -> Icons.Filled.GraphicEq
                                    else -> Icons.Filled.PlayArrow
                                },
                                contentDescription = if (isActive && isPlaying) {
                                    stringResource(R.string.action_pause)
                                } else {
                                    stringResource(R.string.action_play)
                                },
                                tint = if (isActive) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                },
                                modifier = Modifier.size(18.dp),
                            )
                            val dur = if (effectivePositionMs > 0L && episode.durationMs > effectivePositionMs) {
                                val adjustedLeft = adjustDurationForSpeed(
                                    episode.durationMs - effectivePositionMs,
                                    playbackSpeed,
                                )
                                "${formatDurationLabel(adjustedLeft)} left"
                            } else {
                                formatDurationLabel(adjustDurationForSpeed(episode.durationMs, playbackSpeed))
                            }
                            if (dur.isNotBlank()) {
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = dur,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isActive) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    },
                                )
                            }
                        }
                    }

                    if (episode.isDownloaded) {
                        val sizeText = formatFileSize(episode.fileSizeBytes)
                        if (sizeText.isNotBlank()) {
                            Text(
                                text = sizeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }

                // Trailing download + mark listened actions (48dp touch targets preserved)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    when (episode.statusEnum) {
                        DownloadStatus.NOT_DOWNLOADED -> {
                            IconButton(
                                onClick = onDownloadClick,
                                modifier = Modifier.testTag("download_episode_button_${episode.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DownloadForOffline,
                                    contentDescription = stringResource(R.string.action_download),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        DownloadStatus.QUEUED, DownloadStatus.DOWNLOADING -> {
                            IconButton(
                                onClick = onCancelDownloadClick,
                                modifier = Modifier.testTag("cancel_download_button_${episode.id}"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(
                                        progress = { (episode.downloadProgress / 100f).coerceIn(0.08f, 1f) },
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(24.dp),
                                    )
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = stringResource(R.string.action_cancel_download),
                                        modifier = Modifier.size(12.dp),
                                    )
                                }
                            }
                        }
                        DownloadStatus.DOWNLOADED -> {
                            IconButton(
                                onClick = onDeleteDownloadClick,
                                modifier = Modifier.testTag("delete_download_button_${episode.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CloudDone,
                                    contentDescription = stringResource(R.string.action_delete_download),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        DownloadStatus.FAILED -> {
                            IconButton(
                                onClick = onDownloadClick,
                                modifier = Modifier.testTag("retry_download_button_${episode.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ErrorOutline,
                                    contentDescription = "Retry download",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }

                    if (showMarkListenedRemove) {
                        IconButton(
                            onClick = onMarkListenedRemoveClick,
                            modifier = Modifier.testTag("mark_listened_button_${episode.id}"),
                        ) {
                            Icon(
                                imageVector = if (episode.isListened) {
                                    Icons.Filled.CheckCircle
                                } else {
                                    Icons.Outlined.CheckCircle
                                },
                                contentDescription = stringResource(R.string.action_mark_listened_remove),
                                tint = if (episode.isListened) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    } else if (episode.isDownloaded) {
                        IconButton(
                            onClick = onDeleteDownloadClick,
                            modifier = Modifier.testTag("remove_file_button_${episode.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = stringResource(R.string.action_delete_download),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
