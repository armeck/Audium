package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Podcasts
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.FolderEntity
import com.example.data.local.PodcastEntity
import com.example.ui.components.AddRssUrlDialog
import com.example.ui.components.AssignPodcastToFoldersSheet
import com.example.ui.components.FolderEditorDialog
import com.example.ui.components.FullPlayerSheet
import com.example.ui.components.ManageFolderShowsSheet
import com.example.ui.components.MiniPlayerBar
import com.example.ui.navigation.Routes
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.FolderDetailScreen
import com.example.ui.screens.FoldersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShowDetailScreen
import com.example.ui.screens.ShowsScreen
import com.example.ui.theme.AudiumTheme
import com.example.ui.viewmodel.AudiumViewModel
import com.example.ui.viewmodel.UiMessageEvent

private data class TopLevelDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val topLevelDestinations = listOf(
    TopLevelDestination(
        route = Routes.FOLDERS,
        label = "Folders",
        selectedIcon = Icons.Filled.Folder,
        unselectedIcon = Icons.Outlined.Folder,
        testTag = "nav_tab_folders",
    ),
    TopLevelDestination(
        route = Routes.DISCOVER,
        label = "Discover",
        selectedIcon = Icons.Filled.Explore,
        unselectedIcon = Icons.Outlined.Explore,
        testTag = "nav_tab_discover",
    ),
    TopLevelDestination(
        route = Routes.SHOWS,
        label = "Shows",
        selectedIcon = Icons.Filled.Podcasts,
        unselectedIcon = Icons.Outlined.Podcasts,
        testTag = "nav_tab_shows",
    ),
    TopLevelDestination(
        route = Routes.DOWNLOADS,
        label = "Downloads",
        selectedIcon = Icons.Filled.DownloadForOffline,
        unselectedIcon = Icons.Outlined.DownloadForOffline,
        testTag = "nav_tab_downloads",
    ),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AudiumTheme {
                AudiumApp(activity = this)
            }
        }
    }
}

@Composable
private fun AudiumApp(
    activity: ComponentActivity,
    viewModel: AudiumViewModel = viewModel(),
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val folderSummaries by viewModel.folderSummaries.collectAsStateWithLifecycle()
    val podcastsWithMeta by viewModel.podcastsWithMeta.collectAsStateWithLifecycle()
    val subscribedUrls by viewModel.subscribedFeedUrls.collectAsStateWithLifecycle()
    val downloadQueue by viewModel.downloadQueueEpisodes.collectAsStateWithLifecycle()
    val allEpisodes by viewModel.allEpisodes.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val discoverState by viewModel.discoverState.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val subscribingFeedUrl by viewModel.isSubscribingFeed.collectAsStateWithLifecycle()
    val opmlState by viewModel.opmlState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var editingFolder by remember { mutableStateOf<FolderEntity?>(null) }
    var showAddRssDialog by remember { mutableStateOf(false) }
    var assigningPodcast by remember { mutableStateOf<PodcastEntity?>(null) }
    var managingFolderShows by remember { mutableStateOf<FolderEntity?>(null) }
    var showFullPlayer by remember { mutableStateOf(false) }

    // Graceful runtime notification permission request on Android 13+ when needed
    val notificationPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Zero-permission SAF launchers for OPML import and export
    val importOpmlLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.importOpmlFromUri(uri)
    }

    val exportOpmlLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/x-opml"),
    ) { uri ->
        if (uri != null) viewModel.exportOpmlToUri(uri)
    }

    fun launchOpmlImport() {
        importOpmlLauncher.launch(
            arrayOf("text/x-opml", "text/xml", "application/xml", "application/octet-stream", "*/*"),
        )
    }

    fun launchOpmlExport() {
        exportOpmlLauncher.launch("audium_subscriptions.opml")
    }

    // Keep screen awake when full player is open and setting is enabled
    DisposableEffect(showFullPlayer, preferences.keepScreenAwakeInPlayer) {
        if (showFullPlayer && preferences.keepScreenAwakeInPlayer) {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Observe one-shot snackbar & subscribe events
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiMessageEvent.Info -> {
                    snackbarHostState.showSnackbar(
                        message = event.message,
                        duration = SnackbarDuration.Short,
                    )
                }
                is UiMessageEvent.RemovalWithUndo -> {
                    val result = snackbarHostState.showSnackbar(
                        message = event.message,
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Long,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.undoRemoval(event.undo)
                    }
                }
                is UiMessageEvent.PodcastSubscribed -> {
                    assigningPodcast = event.podcast
                    snackbarHostState.showSnackbar(
                        message = "Subscribed to ${event.podcast.title}",
                        duration = SnackbarDuration.Short,
                    )
                }
            }
        }
    }

    val isTopLevel = topLevelDestinations.any { it.route == currentRoute }
    val miniPlayerVisible = playbackState.activeEpisodeId != null
    val activeEpisode = remember(allEpisodes, playbackState.activeEpisodeId) {
        allEpisodes.firstOrNull { it.id == playbackState.activeEpisodeId }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp
        val contentBottomPadding = if (miniPlayerVisible) 80 else 0

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
                        if (miniPlayerVisible) {
                            MiniPlayerBar(
                                playbackState = playbackState,
                                onExpandClick = { showFullPlayer = true },
                                onPlayPauseClick = { viewModel.togglePlayPause() },
                                onMarkListenedClick = {
                                    playbackState.activeEpisodeId?.let { id ->
                                        viewModel.markListenedAndRemove(id, playbackState.activeFolderId)
                                    }
                                },
                            )
                        }
                        if (isTopLevel) {
                            NavigationBar {
                                topLevelDestinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            navController.navigate(dest.route) {
                                                popUpTo(Routes.FOLDERS) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label,
                                            )
                                        },
                                        label = { Text(dest.label) },
                                        modifier = Modifier.testTag(dest.testTag),
                                    )
                                }
                            }
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail && isTopLevel) {
                    NavigationRail {
                        topLevelDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(Routes.FOLDERS) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label,
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.FOLDERS,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        composable(Routes.FOLDERS) {
                            FoldersScreen(
                                folderSummaries = folderSummaries,
                                podcasts = podcastsWithMeta,
                                isRefreshing = isRefreshing,
                                bottomPaddingDp = if (useNavRail && miniPlayerVisible) 84 else 0,
                                onFolderClick = { folderId ->
                                    navController.navigate(Routes.folderDetail(folderId))
                                },
                                onShowClick = { podcastId ->
                                    navController.navigate(Routes.showDetail(podcastId))
                                },
                                onManageFolderShowsClick = { managingFolderShows = it },
                                onCreateFolderClick = { showCreateFolderDialog = true },
                                onQuickPresetClick = { name, iconKey ->
                                    viewModel.createFolder(name, iconKey, autoDownloadEnabled = false)
                                },
                                onEditFolderClick = { editingFolder = it },
                                onMoveFolderUp = viewModel::moveFolderUp,
                                onMoveFolderDown = viewModel::moveFolderDown,
                                onRefreshClick = viewModel::refreshAllFeeds,
                                onSettingsClick = { navController.navigate(Routes.SETTINGS) },
                                onDiscoverClick = {
                                    navController.navigate(Routes.DISCOVER) {
                                        popUpTo(Routes.FOLDERS) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                            )
                        }

                        composable(
                            route = Routes.FOLDER_DETAIL,
                            arguments = listOf(navArgument("folderId") { type = NavType.LongType }),
                        ) { entry ->
                            val folderId = entry.arguments?.getLong("folderId") ?: return@composable
                            val folder by viewModel.observeFolder(folderId)
                                .collectAsStateWithLifecycle(initialValue = null)
                            val episodes by viewModel.observeFolderEpisodes(folderId)
                                .collectAsStateWithLifecycle(initialValue = emptyList())
                            val assignedIds by viewModel.observePodcastIdsInFolder(folderId)
                                .collectAsStateWithLifecycle(initialValue = emptyList())

                            FolderDetailScreen(
                                folder = folder,
                                episodes = episodes,
                                assignedPodcastCount = assignedIds.size,
                                playbackState = playbackState,
                                bottomPaddingDp = contentBottomPadding,
                                onBackClick = { navController.popBackStack() },
                                onManageShowsClick = { folder?.let { managingFolderShows = it } },
                                onEditFolderClick = { folder?.let { editingFolder = it } },
                                onPlayEpisode = { episode ->
                                    ensureNotificationPermission()
                                    viewModel.playEpisode(episode, episodes, folderId)
                                },
                                onDownloadEpisode = { epId ->
                                    ensureNotificationPermission()
                                    viewModel.downloadEpisode(epId)
                                },
                                onCancelDownload = viewModel::cancelDownload,
                                onDeleteDownload = viewModel::deleteDownload,
                                onMarkListenedRemove = { epId ->
                                    viewModel.markListenedAndRemove(epId, folderId)
                                },
                            )
                        }

                        composable(Routes.DISCOVER) {
                            DiscoverScreen(
                                discoverState = discoverState,
                                subscribedFeedUrls = subscribedUrls,
                                subscribingFeedUrl = subscribingFeedUrl,
                                bottomPaddingDp = if (useNavRail && miniPlayerVisible) 84 else 0,
                                onSearch = viewModel::searchDirectory,
                                onSubscribeClick = { feedUrl, artwork ->
                                    viewModel.subscribeByFeedUrl(feedUrl, artwork)
                                },
                                onAddRssUrlClick = { showAddRssDialog = true },
                                onImportOpmlClick = ::launchOpmlImport,
                            )
                        }

                        composable(Routes.SHOWS) {
                            ShowsScreen(
                                shows = podcastsWithMeta,
                                folders = folders,
                                isRefreshing = isRefreshing,
                                bottomPaddingDp = if (useNavRail && miniPlayerVisible) 84 else 0,
                                onShowClick = { podcastId ->
                                    navController.navigate(Routes.showDetail(podcastId))
                                },
                                onAssignFoldersClick = { assigningPodcast = it },
                                onRefreshClick = viewModel::refreshAllFeeds,
                                onDiscoverClick = {
                                    navController.navigate(Routes.DISCOVER) {
                                        popUpTo(Routes.FOLDERS) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                            )
                        }

                        composable(
                            route = Routes.SHOW_DETAIL,
                            arguments = listOf(navArgument("podcastId") { type = NavType.LongType }),
                        ) { entry ->
                            val podcastId = entry.arguments?.getLong("podcastId") ?: return@composable
                            val podcast by viewModel.observePodcast(podcastId)
                                .collectAsStateWithLifecycle(initialValue = null)
                            val episodes by viewModel.observePodcastEpisodes(podcastId)
                                .collectAsStateWithLifecycle(initialValue = emptyList())
                            val assignedFolderIds by viewModel.observeFolderIdsForPodcast(podcastId)
                                .collectAsStateWithLifecycle(initialValue = emptyList())

                            ShowDetailScreen(
                                podcast = podcast,
                                episodes = episodes,
                                assignedFolderIds = assignedFolderIds.toSet(),
                                allFolders = folders,
                                playbackState = playbackState,
                                bottomPaddingDp = contentBottomPadding,
                                onBackClick = { navController.popBackStack() },
                                onAssignFoldersClick = { podcast?.let { assigningPodcast = it } },
                                onUnsubscribeClick = {
                                    podcast?.let {
                                        viewModel.unsubscribePodcast(it.id, it.title)
                                        navController.popBackStack()
                                    }
                                },
                                onPlayEpisode = { episode ->
                                    ensureNotificationPermission()
                                    viewModel.playEpisode(episode, episodes, folderId = null)
                                },
                                onDownloadEpisode = { epId ->
                                    ensureNotificationPermission()
                                    viewModel.downloadEpisode(epId)
                                },
                                onCancelDownload = viewModel::cancelDownload,
                                onDeleteDownload = viewModel::deleteDownload,
                                onToggleListened = viewModel::toggleEpisodeListened,
                            )
                        }

                        composable(Routes.DOWNLOADS) {
                            DownloadsScreen(
                                episodes = downloadQueue,
                                playbackState = playbackState,
                                bottomPaddingDp = if (useNavRail && miniPlayerVisible) 84 else 0,
                                onPlayEpisode = { episode ->
                                    ensureNotificationPermission()
                                    viewModel.playEpisode(
                                        episode,
                                        downloadQueue.filter { it.isDownloaded },
                                        folderId = null,
                                    )
                                },
                                onDownloadEpisode = { epId ->
                                    ensureNotificationPermission()
                                    viewModel.downloadEpisode(epId)
                                },
                                onCancelDownload = viewModel::cancelDownload,
                                onDeleteDownload = viewModel::deleteDownload,
                                onMarkListenedRemove = { epId ->
                                    viewModel.markListenedAndRemove(epId, folderId = null)
                                },
                                onClearListenedClick = viewModel::clearListenedDownloads,
                                onSettingsClick = { navController.navigate(Routes.SETTINGS) },
                            )
                        }

                        composable(Routes.SETTINGS) {
                            SettingsScreen(
                                preferences = preferences,
                                folderSummaries = folderSummaries,
                                opmlState = opmlState,
                                bottomPaddingDp = contentBottomPadding,
                                onBackClick = { navController.popBackStack() },
                                onWifiAutoDownloadChange = viewModel::setWifiAutoDownload,
                                onAutoDeletePlayedChange = viewModel::setAutoDeletePlayed,
                                onDefaultSpeedChange = viewModel::setPlaybackSpeed,
                                onKeepScreenAwakeChange = viewModel::setKeepScreenAwake,
                                onImportOpmlClick = ::launchOpmlImport,
                                onExportOpmlClick = ::launchOpmlExport,
                            )
                        }
                    }

                    if (useNavRail && miniPlayerVisible) {
                        MiniPlayerBar(
                            playbackState = playbackState,
                            onExpandClick = { showFullPlayer = true },
                            onPlayPauseClick = { viewModel.togglePlayPause() },
                            onMarkListenedClick = {
                                playbackState.activeEpisodeId?.let { id ->
                                    viewModel.markListenedAndRemove(id, playbackState.activeFolderId)
                                }
                            },
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )
                    }
                }
            }
        }
    }

    // ---------- Dialogs & Sheets ----------

    if (showCreateFolderDialog) {
        FolderEditorDialog(
            onDismiss = { showCreateFolderDialog = false },
            onSave = { name, iconKey, autoDl ->
                viewModel.createFolder(name, iconKey, autoDl)
                showCreateFolderDialog = false
            },
        )
    }

    editingFolder?.let { folder ->
        FolderEditorDialog(
            initialFolder = folder,
            onDismiss = { editingFolder = null },
            onSave = { name, iconKey, autoDl ->
                viewModel.updateFolder(
                    folder.copy(name = name, iconKey = iconKey, autoDownloadEnabled = autoDl),
                )
                editingFolder = null
            },
            onDelete = {
                viewModel.deleteFolder(folder)
                editingFolder = null
                if (currentRoute == Routes.FOLDER_DETAIL) {
                    navController.popBackStack()
                }
            },
        )
    }

    if (showAddRssDialog) {
        AddRssUrlDialog(
            onDismiss = { showAddRssDialog = false },
            onAdd = { url ->
                showAddRssDialog = false
                viewModel.subscribeByFeedUrl(url)
            },
        )
    }

    assigningPodcast?.let { podcast ->
        val currentFolderIds by viewModel.observeFolderIdsForPodcast(podcast.id)
            .collectAsStateWithLifecycle(initialValue = emptyList())
        AssignPodcastToFoldersSheet(
            podcastTitle = podcast.title,
            folders = folders,
            initialSelectedIds = currentFolderIds.toSet(),
            onDismiss = { assigningPodcast = null },
            onSave = { selected ->
                viewModel.setPodcastFolders(podcast.id, selected)
                assigningPodcast = null
            },
            onCreateNewFolder = {
                showCreateFolderDialog = true
            },
        )
    }

    managingFolderShows?.let { folder ->
        val currentPodcastIds by viewModel.observePodcastIdsInFolder(folder.id)
            .collectAsStateWithLifecycle(initialValue = emptyList())
        val allPodcasts = remember(podcastsWithMeta) { podcastsWithMeta.map { it.podcast } }
        ManageFolderShowsSheet(
            folderName = folder.name,
            allPodcasts = allPodcasts,
            initialSelectedIds = currentPodcastIds.toSet(),
            onDismiss = { managingFolderShows = null },
            onSave = { selected ->
                viewModel.setFolderPodcasts(folder.id, selected)
                managingFolderShows = null
            },
        )
    }

    if (showFullPlayer && playbackState.activeEpisodeId != null) {
        FullPlayerSheet(
            playbackState = playbackState,
            activeEpisode = activeEpisode,
            onDismiss = { showFullPlayer = false },
            onPlayPause = viewModel::togglePlayPause,
            onSeekBack15 = viewModel::seekBack15,
            onSeekForward30 = viewModel::seekForward30,
            onSeekTo = viewModel::seekTo,
            onSelectSpeed = viewModel::setPlaybackSpeed,
            onDownloadClick = {
                ensureNotificationPermission()
                activeEpisode?.let { viewModel.downloadEpisode(it.id) }
            },
            onDeleteDownloadClick = {
                activeEpisode?.let { viewModel.deleteDownload(it.id) }
            },
            onMarkListenedRemove = {
                playbackState.activeEpisodeId?.let { id ->
                    viewModel.markListenedAndRemove(id, playbackState.activeFolderId)
                }
            },
        )
    }
}
