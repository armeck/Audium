package com.example.ui.screens

import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AudiumPreferences
import com.example.data.local.AutoFolderSortOrder
import com.example.data.local.DownloadRetention
import com.example.data.local.FolderSummary
import com.example.data.local.LibraryStatsRow
import com.example.data.local.NavTab
import com.example.data.local.ThemeMode
import com.example.data.local.sortFolderSummaries
import com.example.playback.PlaybackSpeeds
import com.example.ui.components.ReorderableColumn
import com.example.ui.components.folderIconForKey
import com.example.ui.theme.AudiumMotion
import com.example.ui.theme.folderColorSwatch
import com.example.ui.theme.unreadBadgeColor
import com.example.ui.viewmodel.OpmlTransferState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSectionScreen(
    section: SettingsSection,
    preferences: AudiumPreferences,
    libraryStats: LibraryStatsRow,
    folderSummaries: List<FolderSummary>,
    opmlState: OpmlTransferState,
    bottomPaddingDp: Int,
    onBackClick: () -> Unit,
    onWifiAutoDownloadChange: (Boolean) -> Unit,
    onAutoDeletePlayedChange: (Boolean) -> Unit,
    onDownloadRetentionChange: (DownloadRetention) -> Unit,
    onDefaultSpeedChange: (Float) -> Unit,
    onSkipBackSecondsChange: (Int) -> Unit,
    onSkipForwardSecondsChange: (Int) -> Unit,
    onAutoPlayNextChange: (Boolean) -> Unit,
    onKeepScreenAwakeChange: (Boolean) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onUseTrueBlackInDarkModeChange: (Boolean) -> Unit,
    onUseDynamicColorChange: (Boolean) -> Unit,
    onSaveNavTabOrder: (List<NavTab>) -> Unit,
    onSetNavTabVisible: (NavTab, Boolean) -> Unit,
    onResetNavTabs: () -> Unit,
    onOpenNavTab: (NavTab) -> Unit,
    onResetListeningTime: () -> Unit,
    onImportOpmlClick: () -> Unit,
    onExportOpmlClick: () -> Unit,
    onAutoFolderSortOrderChange: (AutoFolderSortOrder) -> Unit,
    onSaveFolderOrder: (List<Long>) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            windowInsets = WindowInsets(0, 0, 0, 0),
            title = { Text(section.title) },
            navigationIcon = {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier.testTag("settings_section_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                    )
                }
            },
            actions = {
                if (section == SettingsSection.NAVIGATION) {
                    TextButton(
                        onClick = onResetNavTabs,
                        modifier = Modifier.testTag("settings_reset_nav_tabs_button"),
                    ) {
                        Text("Reset")
                    }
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
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    when (section) {
                        SettingsSection.APPEARANCE -> AppearanceSettingsContent(
                            preferences = preferences,
                            onThemeModeChange = onThemeModeChange,
                            onUseTrueBlackInDarkModeChange = onUseTrueBlackInDarkModeChange,
                            onUseDynamicColorChange = onUseDynamicColorChange,
                        )

                        SettingsSection.NAVIGATION -> NavigationSettingsContent(
                            preferences = preferences,
                            onSaveNavTabOrder = onSaveNavTabOrder,
                            onSetNavTabVisible = onSetNavTabVisible,
                            onOpenNavTab = onOpenNavTab,
                        )

                        SettingsSection.DOWNLOADS -> DownloadsSettingsContent(
                            preferences = preferences,
                            onWifiAutoDownloadChange = onWifiAutoDownloadChange,
                            onAutoDeletePlayedChange = onAutoDeletePlayedChange,
                            onDownloadRetentionChange = onDownloadRetentionChange,
                        )

                        SettingsSection.PLAYBACK -> PlaybackSettingsContent(
                            preferences = preferences,
                            onDefaultSpeedChange = onDefaultSpeedChange,
                            onSkipBackSecondsChange = onSkipBackSecondsChange,
                            onSkipForwardSecondsChange = onSkipForwardSecondsChange,
                            onAutoPlayNextChange = onAutoPlayNextChange,
                            onKeepScreenAwakeChange = onKeepScreenAwakeChange,
                        )

                        SettingsSection.STATISTICS -> SettingsStatsCard(
                            totalListenedSeconds = preferences.totalListenedSeconds,
                            libraryStats = libraryStats,
                            onResetListeningTime = onResetListeningTime,
                        )

                        SettingsSection.BACKUP -> BackupSettingsContent(
                            opmlState = opmlState,
                            onImportOpmlClick = onImportOpmlClick,
                            onExportOpmlClick = onExportOpmlClick,
                        )

                        SettingsSection.ANDROID_AUTO -> AndroidAutoSettingsContent(
                            folderSummaries = folderSummaries,
                            sortOrder = preferences.autoFolderSortOrder,
                            onSortOrderChange = onAutoFolderSortOrderChange,
                            onSaveFolderOrder = onSaveFolderOrder,
                        )

                        SettingsSection.ABOUT -> SettingsAboutCard()
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceSettingsContent(
    preferences: AudiumPreferences,
    onThemeModeChange: (ThemeMode) -> Unit,
    onUseTrueBlackInDarkModeChange: (Boolean) -> Unit,
    onUseDynamicColorChange: (Boolean) -> Unit,
) {
    val isForcedTrueBlack = preferences.themeMode == ThemeMode.TRUE_BLACK
    val trueBlackSubtitle = when (preferences.themeMode) {
        ThemeMode.TRUE_BLACK -> "Always active while True Black is selected above"
        ThemeMode.SYSTEM -> "Use pure black (#000000) OLED backgrounds when your device is in dark mode"
        ThemeMode.DARK -> "Use pure black (#000000) OLED backgrounds for Dark mode"
        ThemeMode.LIGHT -> "Applies when you switch to Match device or Dark mode"
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Palette,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Color theme",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ThemeMode.entries.forEach { mode ->
                    val icon = when (mode) {
                        ThemeMode.SYSTEM -> Icons.Filled.BrightnessAuto
                        ThemeMode.LIGHT -> Icons.Filled.LightMode
                        ThemeMode.DARK -> Icons.Filled.DarkMode
                        ThemeMode.TRUE_BLACK -> Icons.Filled.Contrast
                    }
                    FilterChip(
                        selected = preferences.themeMode == mode,
                        onClick = { onThemeModeChange(mode) },
                        leadingIcon = {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                            )
                        },
                        label = { Text(mode.label) },
                        modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}"),
                    )
                }
            }
            Text(
                text = "Choose True Black to use pure black (#000000) all the time, or turn on the option below to pair it with Match device or Dark mode.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            )

            SettingSwitchRow(
                title = "Use True Black for dark theme",
                subtitle = trueBlackSubtitle,
                checked = isForcedTrueBlack || preferences.useTrueBlackInDarkMode,
                enabled = !isForcedTrueBlack,
                onCheckedChange = onUseTrueBlackInDarkModeChange,
                testTag = "setting_true_black_dark_switch",
            )

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            )

            SettingSwitchRow(
                title = "Use wallpaper colors (Material You)",
                subtitle = "Turn off to use Audium's slate & coral icon palette",
                checked = preferences.useDynamicColor,
                onCheckedChange = onUseDynamicColorChange,
                testTag = "setting_dynamic_color_switch",
            )
        }
    }
}

@Composable
private fun NavigationSettingsContent(
    preferences: AudiumPreferences,
    onSaveNavTabOrder: (List<NavTab>) -> Unit,
    onSetNavTabVisible: (NavTab, Boolean) -> Unit,
    onOpenNavTab: (NavTab) -> Unit,
) {
    val visibleCount = preferences.navTabOrder.count { it !in preferences.hiddenNavTabs }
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
                .animateContentSize(animationSpec = AudiumMotion.spatialSpring())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Long-press and drag any tab to reorder the bottom Navigation Bar. At least ${NavTab.MIN_VISIBLE_TABS} tabs stay visible.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            ReorderableColumn(
                items = preferences.navTabOrder,
                itemKey = { it },
                onOrderChange = onSaveNavTabOrder,
            ) { _, tab, isDragging ->
                val isVisible = tab !in preferences.hiddenNavTabs
                val canHide = !isVisible || visibleCount > NavTab.MIN_VISIBLE_TABS
                val tabIcon = when (tab) {
                    NavTab.HOME -> Icons.Filled.Home
                    NavTab.FOLDERS -> Icons.Filled.Folder
                    NavTab.DISCOVER -> Icons.Filled.Explore
                    NavTab.SHOWS -> Icons.Filled.Podcasts
                    NavTab.DOWNLOADS -> Icons.Filled.DownloadForOffline
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isDragging) {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    shadowElevation = if (isDragging) 6.dp else 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("nav_tab_row_${tab.name.lowercase()}"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DragIndicator,
                            contentDescription = "Drag to reorder ${tab.label}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Icon(
                            imageVector = tabIcon,
                            contentDescription = null,
                            tint = if (isVisible) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            },
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (isVisible) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.weight(1f),
                        )
                        if (!isVisible) {
                            IconButton(
                                onClick = { onOpenNavTab(tab) },
                                modifier = Modifier.testTag("nav_tab_open_${tab.name.lowercase()}"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = "Open ${tab.label}",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        Switch(
                            checked = isVisible,
                            enabled = canHide,
                            onCheckedChange = { checked -> onSetNavTabVisible(tab, checked) },
                            modifier = Modifier.testTag("nav_tab_toggle_${tab.name.lowercase()}"),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DownloadsSettingsContent(
    preferences: AudiumPreferences,
    onWifiAutoDownloadChange: (Boolean) -> Unit,
    onAutoDeletePlayedChange: (Boolean) -> Unit,
    onDownloadRetentionChange: (DownloadRetention) -> Unit,
) {
    val retentionSubtitle = when (preferences.downloadRetention) {
        DownloadRetention.ALL -> "Keep all downloaded episodes until you delete them or they finish playing."
        else -> "Keep episodes published within the ${preferences.downloadRetention.label.lowercase()}. Older downloads are removed and skipped during auto-download."
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            SettingSwitchRow(
                title = "Auto-download on Wi-Fi",
                subtitle = "Download new episodes automatically when on an unmetered network",
                checked = preferences.wifiAutoDownloadEnabled,
                onCheckedChange = onWifiAutoDownloadChange,
                testTag = "setting_wifi_autodownload_switch",
            )
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            )
            SettingSwitchRow(
                title = "Auto-delete listened downloads",
                subtitle = "Free up device storage after an episode is marked listened",
                checked = preferences.autoDeletePlayedDownloads,
                onCheckedChange = onAutoDeletePlayedChange,
                testTag = "setting_autodelete_switch",
            )
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            )
            Column(
                modifier = Modifier.padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Keep downloaded episodes",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    DownloadRetention.entries.forEach { option ->
                        FilterChip(
                            selected = preferences.downloadRetention == option,
                            onClick = { onDownloadRetentionChange(option) },
                            label = { Text(option.label) },
                            modifier = Modifier.testTag("setting_download_retention_${option.name.lowercase()}"),
                        )
                    }
                }
                Text(
                    text = retentionSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaybackSettingsContent(
    preferences: AudiumPreferences,
    onDefaultSpeedChange: (Float) -> Unit,
    onSkipBackSecondsChange: (Int) -> Unit,
    onSkipForwardSecondsChange: (Int) -> Unit,
    onAutoPlayNextChange: (Boolean) -> Unit,
    onKeepScreenAwakeChange: (Boolean) -> Unit,
) {
    val speedOptions = PlaybackSpeeds.OPTIONS
    val skipBackOptions = listOf(5, 10, 15, 30)
    val skipForwardOptions = listOf(15, 30, 45, 60)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Speed,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Default playback speed",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                speedOptions.forEach { speed ->
                    FilterChip(
                        selected = preferences.defaultPlaybackSpeed == speed,
                        onClick = { onDefaultSpeedChange(speed) },
                        label = { Text("${speed}x") },
                        modifier = Modifier.testTag("setting_speed_$speed"),
                    )
                }
            }

            Spacer(Modifier.width(0.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.FastRewind,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Skip back interval",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                skipBackOptions.forEach { sec ->
                    FilterChip(
                        selected = preferences.skipBackSeconds == sec,
                        onClick = { onSkipBackSecondsChange(sec) },
                        label = { Text("${sec}s") },
                        modifier = Modifier.testTag("setting_skip_back_$sec"),
                    )
                }
            }

            Spacer(Modifier.width(0.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.FastForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Skip forward interval",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                skipForwardOptions.forEach { sec ->
                    FilterChip(
                        selected = preferences.skipForwardSeconds == sec,
                        onClick = { onSkipForwardSecondsChange(sec) },
                        label = { Text("${sec}s") },
                        modifier = Modifier.testTag("setting_skip_forward_$sec"),
                    )
                }
            }

            Text(
                text = "Applies to both the phone player and Android Auto skip controls. Set intro-skip times individually on each show's page.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            )

            SettingSwitchRow(
                title = "Auto-play next episode",
                subtitle = "Automatically advance to the next episode in the queue when one finishes",
                checked = preferences.autoPlayNextEpisode,
                onCheckedChange = onAutoPlayNextChange,
                testTag = "setting_autoplay_next_switch",
            )

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            )

            SettingSwitchRow(
                title = "Keep screen awake in player",
                subtitle = "Useful when docked on a desk or mount",
                checked = preferences.keepScreenAwakeInPlayer,
                onCheckedChange = onKeepScreenAwakeChange,
                testTag = "setting_keep_awake_switch",
            )
        }
    }
}

@Composable
private fun BackupSettingsContent(
    opmlState: OpmlTransferState,
    onImportOpmlClick: () -> Unit,
    onExportOpmlClick: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Import or export your podcast list as an OPML file. Custom folders and show groupings are preserved in both directions.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            when (opmlState) {
                is OpmlTransferState.Importing -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (opmlState.total > 0) {
                            LinearProgressIndicator(
                                progress = {
                                    (opmlState.current.toFloat() / opmlState.total.toFloat()).coerceIn(0f, 1f)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text(
                                text = "Importing ${opmlState.current} of ${opmlState.total}: ${opmlState.currentTitle}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text(
                                text = opmlState.currentTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }

                is OpmlTransferState.Exporting -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text(
                            text = "Exporting subscriptions...",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                is OpmlTransferState.Idle -> Unit
            }

            val isBusy = opmlState !is OpmlTransferState.Idle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FilledTonalButton(
                    onClick = onImportOpmlClick,
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_import_opml_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.FileUpload,
                        contentDescription = null,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Import")
                }
                Button(
                    onClick = onExportOpmlClick,
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_export_opml_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.FileDownload,
                        contentDescription = null,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Export")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AndroidAutoSettingsContent(
    folderSummaries: List<FolderSummary>,
    sortOrder: AutoFolderSortOrder,
    onSortOrderChange: (AutoFolderSortOrder) -> Unit,
    onSaveFolderOrder: (List<Long>) -> Unit,
) {
    val sortedFolders = remember(folderSummaries, sortOrder) {
        sortFolderSummaries(folderSummaries, sortOrder)
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.DirectionsCar,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Car browse order",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                AutoFolderSortOrder.entries.forEach { option ->
                    val icon = when (option) {
                        AutoFolderSortOrder.NEWEST_FIRST -> Icons.Filled.Schedule
                        AutoFolderSortOrder.ALPHABETICAL -> Icons.Filled.SortByAlpha
                        AutoFolderSortOrder.MANUAL -> Icons.Filled.DragIndicator
                    }
                    FilterChip(
                        selected = sortOrder == option,
                        onClick = { onSortOrderChange(option) },
                        leadingIcon = {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                            )
                        },
                        label = { Text(option.label) },
                        modifier = Modifier.testTag("auto_sort_${option.name.lowercase()}"),
                    )
                }
            }

            Text(
                text = when (sortOrder) {
                    AutoFolderSortOrder.NEWEST_FIRST ->
                        "Folders with the newest unlistened episodes appear first across Android Auto tabs."
                    AutoFolderSortOrder.ALPHABETICAL ->
                        "Folders appear A–Z across Android Auto tabs."
                    AutoFolderSortOrder.MANUAL ->
                        "Long-press and drag any folder below to arrange the exact order shown in Android Auto."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
            )

            if (sortedFolders.isNotEmpty()) {
                ReorderableColumn(
                    items = sortedFolders,
                    itemKey = { it.folder.id },
                    enabled = sortOrder == AutoFolderSortOrder.MANUAL,
                    onOrderChange = { reordered ->
                        onSaveFolderOrder(reordered.map { it.folder.id })
                    },
                ) { idx, summary, isDragging ->
                    val folderId = summary.folder.id
                    val swatch = folderColorSwatch(summary.folder.colorKey)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isDragging) {
                            MaterialTheme.colorScheme.surfaceContainerHighest
                        } else {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.45f)
                        },
                        shadowElevation = if (isDragging) 6.dp else 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auto_folder_row_$folderId"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = "${idx + 1}.",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.width(24.dp),
                            )
                            Icon(
                                imageVector = folderIconForKey(summary.folder.iconKey),
                                contentDescription = null,
                                tint = swatch.iconTint,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = summary.folder.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.weight(1f),
                            )
                            if (summary.folder.autoDownloadEnabled) {
                                Icon(
                                    imageVector = Icons.Filled.Wifi,
                                    contentDescription = "Auto-download on Wi-Fi",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(
                                text = "${summary.unlistenedCount} new",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (summary.unlistenedCount > 0) {
                                    unreadBadgeColor()
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                },
                            )
                            if (sortOrder == AutoFolderSortOrder.MANUAL) {
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Filled.DragIndicator,
                                    contentDescription = "Drag to reorder ${summary.folder.name}",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    enabled: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(vertical = 8.dp)
            .alpha(if (enabled) 1f else 0.6f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}
