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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AudiumPreferences
import com.example.data.local.FolderSummary
import com.example.data.local.LibraryStatsRow
import com.example.data.local.NavTab
import com.example.data.local.ThemeMode
import com.example.playback.PlaybackSpeeds
import com.example.ui.components.folderIconForKey
import com.example.ui.theme.AudiumMotion
import com.example.ui.theme.folderColorSwatch
import com.example.ui.theme.unreadBadgeColor
import com.example.ui.viewmodel.OpmlTransferState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    preferences: AudiumPreferences,
    libraryStats: LibraryStatsRow,
    folderSummaries: List<FolderSummary>,
    opmlState: OpmlTransferState,
    bottomPaddingDp: Int,
    onBackClick: () -> Unit,
    onWifiAutoDownloadChange: (Boolean) -> Unit,
    onAutoDeletePlayedChange: (Boolean) -> Unit,
    onDefaultSpeedChange: (Float) -> Unit,
    onSkipBackSecondsChange: (Int) -> Unit,
    onSkipForwardSecondsChange: (Int) -> Unit,
    onAutoPlayNextChange: (Boolean) -> Unit,
    onKeepScreenAwakeChange: (Boolean) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onUseDynamicColorChange: (Boolean) -> Unit,
    onMoveNavTabUp: (NavTab) -> Unit,
    onMoveNavTabDown: (NavTab) -> Unit,
    onSetNavTabVisible: (NavTab, Boolean) -> Unit,
    onResetNavTabs: () -> Unit,
    onOpenNavTab: (NavTab) -> Unit,
    onResetListeningTime: () -> Unit,
    onImportOpmlClick: () -> Unit,
    onExportOpmlClick: () -> Unit,
) {
    val speedOptions = PlaybackSpeeds.OPTIONS
    val skipBackOptions = listOf(5, 10, 15, 30)
    val skipForwardOptions = listOf(15, 30, 45, 60)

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

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = (bottomPaddingDp + 24).dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    text = "Appearance",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }

            item {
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
                            text = "True Black uses pure black (#000000) backgrounds for OLED displays.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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

            item {
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Navigation bar",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    TextButton(
                        onClick = onResetNavTabs,
                        modifier = Modifier.testTag("settings_reset_nav_tabs_button"),
                    ) {
                        Text("Reset")
                    }
                }
            }

            item {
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
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Choose which tabs appear in the bottom bar and reorder them. At least ${NavTab.MIN_VISIBLE_TABS} tabs stay visible.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                        )

                        preferences.navTabOrder.forEachIndexed { index, tab ->
                            val isVisible = tab !in preferences.hiddenNavTabs
                            val canHide = !isVisible || visibleCount > NavTab.MIN_VISIBLE_TABS
                            val tabIcon = when (tab) {
                                NavTab.HOME -> Icons.Filled.Home
                                NavTab.FOLDERS -> Icons.Filled.Folder
                                NavTab.DISCOVER -> Icons.Filled.Explore
                                NavTab.SHOWS -> Icons.Filled.Podcasts
                                NavTab.DOWNLOADS -> Icons.Filled.DownloadForOffline
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(
                                    onClick = { onMoveNavTabUp(tab) },
                                    enabled = index > 0,
                                    modifier = Modifier.testTag("nav_tab_move_up_${tab.name.lowercase()}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ArrowUpward,
                                        contentDescription = "Move ${tab.label} up",
                                    )
                                }
                                IconButton(
                                    onClick = { onMoveNavTabDown(tab) },
                                    enabled = index < preferences.navTabOrder.lastIndex,
                                    modifier = Modifier.testTag("nav_tab_move_down_${tab.name.lowercase()}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ArrowDownward,
                                        contentDescription = "Move ${tab.label} down",
                                    )
                                }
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

            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Offline downloads",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }

            item {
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
                        SettingSwitchRow(
                            title = "Auto-delete listened downloads",
                            subtitle = "Free up device storage after an episode is marked listened",
                            checked = preferences.autoDeletePlayedDownloads,
                            onCheckedChange = onAutoDeletePlayedChange,
                            testTag = "setting_autodelete_switch",
                        )
                    }
                }
            }

            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Playback",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }

            item {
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
                                )
                            }
                        }

                        Spacer(Modifier.height(2.dp))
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

                        Spacer(Modifier.height(2.dp))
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

                        SettingSwitchRow(
                            title = "Auto-play next episode",
                            subtitle = "Automatically advance to the next episode in the queue when one finishes",
                            checked = preferences.autoPlayNextEpisode,
                            onCheckedChange = onAutoPlayNextChange,
                            testTag = "setting_autoplay_next_switch",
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

            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Statistics",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }

            item {
                SettingsStatsCard(
                    totalListenedSeconds = preferences.totalListenedSeconds,
                    libraryStats = libraryStats,
                    onResetListeningTime = onResetListeningTime,
                )
            }

            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Subscriptions & backup (OPML)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }

            item {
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
                                            progress = { (opmlState.current.toFloat() / opmlState.total.toFloat()).coerceIn(0f, 1f) },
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

            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Android Auto",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }

            item {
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
                        Text(
                            text = "Audium exposes these folders directly to Android Auto with unlistened episodes ordered newest to oldest, plus a one-tap Mark Listened & Remove control.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                        )

                        if (folderSummaries.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                folderSummaries.forEachIndexed { idx, summary ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = "${idx + 1}.",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.width(22.dp),
                                        )
                                        val swatch = folderColorSwatch(summary.folder.colorKey)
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
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.settings_about_heading),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }

            item {
                SettingsAboutCard()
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
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 10.dp),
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
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}
