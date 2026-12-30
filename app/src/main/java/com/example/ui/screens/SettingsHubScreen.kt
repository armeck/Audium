package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.ImportExport
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.local.AudiumPreferences
import com.example.data.local.FolderSummary
import com.example.data.local.LibraryStatsRow
import com.example.data.local.ThemeMode
import com.example.ui.viewmodel.OpmlTransferState

enum class SettingsSection(
    val routeKey: String,
    val title: String,
    val icon: ImageVector,
) {
    APPEARANCE("appearance", "Appearance", Icons.Filled.Palette),
    NAVIGATION("navigation", "Navigation Bar", Icons.Filled.Tune),
    DOWNLOADS("downloads", "Offline Downloads", Icons.Filled.DownloadForOffline),
    PLAYBACK("playback", "Playback", Icons.Filled.Speed),
    ANDROID_AUTO("android_auto", "Android Auto", Icons.Filled.DirectionsCar),
    STATISTICS("statistics", "Statistics", Icons.Filled.BarChart),
    BACKUP("backup", "Subscriptions & Backup", Icons.Filled.ImportExport),
    ABOUT("about", "About", Icons.Filled.Info);

    companion object {
        fun fromRouteKey(key: String?): SettingsSection? =
            entries.firstOrNull { it.routeKey == key }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsHubScreen(
    preferences: AudiumPreferences,
    libraryStats: LibraryStatsRow,
    folderSummaries: List<FolderSummary>,
    opmlState: OpmlTransferState,
    bottomPaddingDp: Int,
    onBackClick: () -> Unit,
    onSectionClick: (SettingsSection) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            windowInsets = WindowInsets(0, 0, 0, 0),
            title = { Text(stringResource(R.string.action_settings)) },
            navigationIcon = {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier.testTag("settings_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                    )
                }
            },
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = (bottomPaddingDp + 24).dp,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(
                    items = SettingsSection.entries,
                    key = { it.routeKey },
                ) { section ->
                    SettingsCategoryCard(
                        section = section,
                        summary = sectionSummary(
                            section = section,
                            preferences = preferences,
                            libraryStats = libraryStats,
                            folderSummaries = folderSummaries,
                            opmlState = opmlState,
                        ),
                        onClick = { onSectionClick(section) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsCategoryCard(
    section: SettingsSection,
    summary: String,
    onClick: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("settings_section_${section.routeKey}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = section.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = section.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun sectionSummary(
    section: SettingsSection,
    preferences: AudiumPreferences,
    libraryStats: LibraryStatsRow,
    folderSummaries: List<FolderSummary>,
    opmlState: OpmlTransferState,
): String = when (section) {
    SettingsSection.APPEARANCE -> {
        val themeText = when {
            preferences.themeMode == ThemeMode.TRUE_BLACK -> "True Black"
            (preferences.themeMode == ThemeMode.SYSTEM || preferences.themeMode == ThemeMode.DARK) &&
                preferences.useTrueBlackInDarkMode -> "${preferences.themeMode.label} (True Black)"
            else -> preferences.themeMode.label
        }
        val colorText = if (preferences.useDynamicColor) "Dynamic colors" else "Audium colors"
        "$themeText · $colorText"
    }

    SettingsSection.NAVIGATION -> {
        val visibleCount = preferences.navTabOrder.count { it !in preferences.hiddenNavTabs }
        "$visibleCount of ${preferences.navTabOrder.size} tabs visible"
    }

    SettingsSection.DOWNLOADS -> {
        val mode = if (preferences.wifiAutoDownloadEnabled) "Wi-Fi auto" else "Manual"
        val delete = if (preferences.autoDeletePlayedDownloads) "Auto-delete" else "Keep played"
        val keep = if (preferences.downloadRetention.maxAgeMs == null) "Keep all" else preferences.downloadRetention.label
        "$mode · $delete · $keep"
    }

    SettingsSection.PLAYBACK ->
        "${preferences.defaultPlaybackSpeed}x · Back ${preferences.skipBackSeconds}s / Fwd ${preferences.skipForwardSeconds}s"

    SettingsSection.STATISTICS -> {
        val listened = formatListeningTime(preferences.totalListenedSeconds)
        val showLabel = if (libraryStats.podcastCount == 1) "show" else "shows"
        "$listened listened · ${libraryStats.podcastCount} $showLabel"
    }

    SettingsSection.BACKUP -> when (opmlState) {
        is OpmlTransferState.Importing -> "Importing OPML…"
        is OpmlTransferState.Exporting -> "Exporting OPML…"
        is OpmlTransferState.Idle -> "Import or export OPML"
    }

    SettingsSection.ANDROID_AUTO -> if (folderSummaries.isEmpty()) {
        "Car browse order · ${preferences.autoFolderSortOrder.label}"
    } else {
        val folderLabel = if (folderSummaries.size == 1) "folder" else "folders"
        "${folderSummaries.size} $folderLabel · ${preferences.autoFolderSortOrder.label}"
    }

    SettingsSection.ABOUT -> "Version ${BuildConfig.VERSION_NAME} · GPLv3"
}
