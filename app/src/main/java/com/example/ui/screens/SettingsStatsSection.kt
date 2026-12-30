package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.LibraryStatsRow
import com.example.ui.theme.FolderColorSwatch
import com.example.ui.theme.folderColorSwatch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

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
        formatStorageValue(libraryStats.downloadedBytes)
    }
    val totalEpisodes = (libraryStats.listenedEpisodeCount + libraryStats.unlistenedEpisodeCount).coerceAtLeast(1)
    val offlineFractionTarget = if (libraryStats.downloadedEpisodeCount <= 0) {
        0f
    } else {
        (libraryStats.downloadedEpisodeCount.toFloat() / totalEpisodes.toFloat()).coerceIn(0.06f, 1f)
    }
    val offlineFraction by animateFloatAsState(
        targetValue = offlineFractionTarget,
        animationSpec = tween(durationMillis = 480),
        label = "offline_ratio",
    )

    val oceanSwatch = folderColorSwatch("blue")
    val emeraldSwatch = folderColorSwatch("green")
    val plumSwatch = folderColorSwatch("purple")
    val amberSwatch = folderColorSwatch("orange")
    val tealSwatch = folderColorSwatch("teal")
    val roseSwatch = folderColorSwatch("pink")

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Headphones,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Your listening snapshot",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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

        // Segmented Library Breakdown bar (Concept 2)
        LibraryBreakdownCard(
            finishedCount = libraryStats.listenedEpisodeCount,
            unlistenedCount = libraryStats.unlistenedEpisodeCount,
            downloadedCount = libraryStats.downloadedEpisodeCount,
            finishedColor = emeraldSwatch.iconTint,
            unlistenedColor = roseSwatch.iconTint,
            downloadedColor = tealSwatch.iconTint,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("stat_library_breakdown"),
        )

        // Hero card — Time listened with flowing waveform ribbon
        BentoStatCard(
            swatch = oceanSwatch,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 148.dp)
                .testTag("stat_time_listened"),
            watermark = { color ->
                drawWaveformRibbon(color)
            },
        ) {
            Text(
                text = listeningTimeText,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = oceanSwatch.iconTint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Time listened",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (totalListenedSeconds > 0L) "Tracked playback" else "Start playing to track",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(28.dp))
        }

        // Middle equal row — Episodes finished & Shows subscribed
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BentoStatCard(
                swatch = emeraldSwatch,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .heightIn(min = 142.dp)
                    .testTag("stat_episodes_finished"),
                watermark = { color ->
                    drawCheckmarkWatermark(color)
                },
            ) {
                Text(
                    text = libraryStats.listenedEpisodeCount.toString(),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = emeraldSwatch.iconTint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Episodes\nfinished",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            BentoStatCard(
                swatch = plumSwatch,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .heightIn(min = 142.dp)
                    .testTag("stat_shows_subscribed"),
                watermark = { color ->
                    drawBroadcastWatermark(color)
                },
            ) {
                Text(
                    text = libraryStats.podcastCount.toString(),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = plumSwatch.iconTint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Shows\nsubscribed",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Asymmetric row — Folders & Offline episodes
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BentoStatCard(
                swatch = amberSwatch,
                modifier = Modifier
                    .weight(0.38f)
                    .fillMaxHeight()
                    .heightIn(min = 136.dp)
                    .testTag("stat_folders_count"),
                watermark = { color ->
                    drawFolderWatermark(color)
                },
            ) {
                Text(
                    text = libraryStats.folderCount.toString(),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = amberSwatch.iconTint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Folders",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            BentoStatCard(
                swatch = tealSwatch,
                modifier = Modifier
                    .weight(0.62f)
                    .fillMaxHeight()
                    .heightIn(min = 136.dp)
                    .testTag("stat_offline_episodes"),
                watermark = { color ->
                    drawCloudWatermark(color)
                },
            ) {
                Text(
                    text = offlineSizeText,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = tealSwatch.iconTint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                val epWord = if (libraryStats.downloadedEpisodeCount == 1) "episode" else "episodes"
                Text(
                    text = "${libraryStats.downloadedEpisodeCount} offline $epWord",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(14.dp))
                // Capsule storage/library ratio meter
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(tealSwatch.iconTint.copy(alpha = 0.2f)),
                ) {
                    if (offlineFraction > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(offlineFraction)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(999.dp))
                                .background(tealSwatch.iconTint),
                        )
                    }
                }
            }
        }

        // Bottom full-width card — Unlistened queue
        BentoStatCard(
            swatch = roseSwatch,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 112.dp)
                .testTag("stat_unlistened_queue"),
            watermark = { color ->
                drawQueueWatermark(color)
            },
        ) {
            Text(
                text = libraryStats.unlistenedEpisodeCount.toString(),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = roseSwatch.iconTint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Unlistened queue",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "Ready to play",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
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
private fun LibraryBreakdownCard(
    finishedCount: Int,
    unlistenedCount: Int,
    downloadedCount: Int,
    finishedColor: Color,
    unlistenedColor: Color,
    downloadedColor: Color,
    modifier: Modifier = Modifier,
) {
    val total = finishedCount + unlistenedCount + downloadedCount
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Library breakdown",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            if (total <= 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                )
            } else {
                val finishedFrac = finishedCount.toFloat() / total.toFloat()
                val unlistenedFrac = unlistenedCount.toFloat() / total.toFloat()
                val downloadedFrac = downloadedCount.toFloat() / total.toFloat()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    if (finishedCount > 0) {
                        Box(
                            modifier = Modifier
                                .weight(finishedFrac.coerceAtLeast(0.05f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(999.dp))
                                .background(finishedColor),
                        )
                    }
                    if (unlistenedCount > 0) {
                        Box(
                            modifier = Modifier
                                .weight(unlistenedFrac.coerceAtLeast(0.05f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(999.dp))
                                .background(unlistenedColor),
                        )
                    }
                    if (downloadedCount > 0) {
                        Box(
                            modifier = Modifier
                                .weight(downloadedFrac.coerceAtLeast(0.05f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(999.dp))
                                .background(downloadedColor),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                BreakdownLegendItem(
                    color = finishedColor,
                    label = "Finished",
                    count = finishedCount,
                )
                BreakdownLegendItem(
                    color = unlistenedColor,
                    label = "Unlistened",
                    count = unlistenedCount,
                )
                BreakdownLegendItem(
                    color = downloadedColor,
                    label = "Offline",
                    count = downloadedCount,
                )
            }
        }
    }
}

@Composable
private fun BreakdownLegendItem(
    color: Color,
    label: String,
    count: Int,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(color),
        )
        Text(
            text = "$label $count",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun BentoStatCard(
    swatch: FolderColorSwatch,
    modifier: Modifier = Modifier,
    watermark: DrawScope.(Color) -> Unit,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = swatch.containerColor,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.matchParentSize()) {
                watermark(swatch.iconTint)
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 18.dp),
            ) {
                content()
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(swatch.iconTint.copy(alpha = 0.85f)),
            )
        }
    }
}

private fun DrawScope.drawWaveformRibbon(color: Color) {
    val strandCount = 5
    val baseY = size.height * 0.78f
    val maxAmp = size.height * 0.14f
    val steps = 72
    for (s in 0 until strandCount) {
        val phase = s * 0.42f
        val ampScale = 0.65f + s * 0.1f
        val path = Path()
        for (i in 0..steps) {
            val t = i.toFloat() / steps.toFloat()
            val x = t * size.width
            val envelope = 0.45f + 0.55f * sin(t * PI).toFloat()
            val y = baseY +
                sin(t * PI * 3.2 + phase).toFloat() * maxAmp * ampScale * envelope +
                sin(t * PI * 6.4 - phase * 0.5).toFloat() * (maxAmp * 0.25f)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = color.copy(alpha = 0.10f + s * 0.03f),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}

private fun DrawScope.drawCheckmarkWatermark(color: Color) {
    val wmColor = color.copy(alpha = 0.16f)
    val radius = size.minDimension * 0.34f
    val center = Offset(size.width * 0.86f, size.height * 0.86f)
    val stroke = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawCircle(color = wmColor, radius = radius, center = center, style = stroke)
    val check = Path().apply {
        moveTo(center.x - radius * 0.38f, center.y + radius * 0.02f)
        lineTo(center.x - radius * 0.08f, center.y + radius * 0.30f)
        lineTo(center.x + radius * 0.42f, center.y - radius * 0.24f)
    }
    drawPath(path = check, color = wmColor, style = stroke)
}

private fun DrawScope.drawBroadcastWatermark(color: Color) {
    val wmColor = color.copy(alpha = 0.16f)
    val center = Offset(size.width * 0.84f, size.height * 0.86f)
    val strokeW = 7.dp.toPx()
    drawCircle(color = wmColor, radius = 9.dp.toPx(), center = center)
    for (i in 1..3) {
        val r = 20.dp.toPx() + i * 16.dp.toPx()
        drawCircle(
            color = wmColor.copy(alpha = (0.18f - i * 0.03f).coerceAtLeast(0.08f)),
            radius = r,
            center = center,
            style = Stroke(width = strokeW, cap = StrokeCap.Round),
        )
    }
}

private fun DrawScope.drawFolderWatermark(color: Color) {
    val wmColor = color.copy(alpha = 0.16f)
    val w = size.width * 0.72f
    val h = size.height * 0.44f
    val left = size.width * 0.24f
    val top = size.height * 0.62f
    val stroke = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    val path = Path().apply {
        moveTo(left, top + h * 0.18f)
        lineTo(left, top)
        lineTo(left + w * 0.36f, top)
        lineTo(left + w * 0.46f, top + h * 0.18f)
        lineTo(left + w, top + h * 0.18f)
        lineTo(left + w, top + h)
        lineTo(left, top + h)
        close()
    }
    drawPath(path = path, color = wmColor, style = stroke)
}

private fun DrawScope.drawCloudWatermark(color: Color) {
    val wmColor = color.copy(alpha = 0.16f)
    val stroke = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    val w = 78.dp.toPx()
    val h = 44.dp.toPx()
    val left = size.width - w - 10.dp.toPx()
    val bottom = size.height - 16.dp.toPx()
    val path = Path().apply {
        moveTo(left + w * 0.22f, bottom)
        lineTo(left + w * 0.80f, bottom)
        cubicTo(
            left + w * 1.00f, bottom,
            left + w * 1.02f, bottom - h * 0.56f,
            left + w * 0.78f, bottom - h * 0.60f,
        )
        cubicTo(
            left + w * 0.74f, bottom - h * 1.08f,
            left + w * 0.30f, bottom - h * 1.08f,
            left + w * 0.26f, bottom - h * 0.56f,
        )
        cubicTo(
            left + w * 0.00f, bottom - h * 0.54f,
            left + w * 0.00f, bottom,
            left + w * 0.22f, bottom,
        )
        close()
    }
    drawPath(path = path, color = wmColor, style = stroke)
}

private fun DrawScope.drawQueueWatermark(color: Color) {
    val wmColor = color.copy(alpha = 0.18f)
    val barWidth = 76.dp.toPx()
    val barHeight = 8.dp.toPx()
    val rightX = size.width - 18.dp.toPx()
    val startX = rightX - barWidth
    val topY = size.height * 0.28f
    val gap = 16.dp.toPx()
    drawRoundRect(
        color = wmColor,
        topLeft = Offset(startX, topY),
        size = Size(barWidth, barHeight),
        cornerRadius = CornerRadius(4.dp.toPx()),
    )
    drawRoundRect(
        color = wmColor,
        topLeft = Offset(startX, topY + gap),
        size = Size(barWidth, barHeight),
        cornerRadius = CornerRadius(4.dp.toPx()),
    )
    drawRoundRect(
        color = wmColor,
        topLeft = Offset(startX, topY + gap * 2f),
        size = Size(barWidth * 0.6f, barHeight),
        cornerRadius = CornerRadius(4.dp.toPx()),
    )
    val playX = startX + barWidth * 0.68f
    val playY = topY + gap * 2f + barHeight * 0.5f
    val tri = Path().apply {
        moveTo(playX, playY - 12.dp.toPx())
        lineTo(playX + 20.dp.toPx(), playY)
        lineTo(playX, playY + 12.dp.toPx())
        close()
    }
    drawPath(path = tri, color = wmColor)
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

private fun formatStorageValue(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024.0) {
        String.format(Locale.getDefault(), "%.1f GB", mb / 1024.0)
    } else {
        String.format(Locale.getDefault(), "%.1f MB", mb)
    }
}
