package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.FolderEntity
import com.example.data.local.NavTab
import com.example.data.local.PodcastEntity
import com.example.data.remote.OpmlCodec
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
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsHubScreen
import com.example.ui.screens.SettingsSection
import com.example.ui.screens.SettingsSectionScreen
import com.example.ui.screens.ShowDetailScreen
import com.example.ui.screens.ShowsScreen
import com.example.ui.theme.AudiumTheme
import com.example.ui.theme.isDarkThemeMode
import com.example.ui.viewmodel.AudiumViewModel
import com.example.ui.viewmodel.UiMessageEvent
import kotlinx.coroutines.flow.flowOf
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class TopLevelDestination(
    val tab: NavTab,
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val topLevelDestinationsByTab: Map<NavTab, TopLevelDestination> = mapOf(
    NavTab.HOME to TopLevelDestination(
        tab = NavTab.HOME,
        route = Routes.HOME,
        label = "Home",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_tab_home",
    ),
    NavTab.FOLDERS to TopLevelDestination(
        tab = NavTab.FOLDERS,
        route = Routes.FOLDERS,
        label = "Folders",
        selectedIcon = Icons.Filled.Folder,
        unselectedIcon = Icons.Outlined.Folder,
        testTag = "nav_tab_folders",
    ),
    NavTab.DISCOVER to TopLevelDestination(
        tab = NavTab.DISCOVER,
        route = Routes.DISCOVER,
        label = "Discover",
        selectedIcon = Icons.Filled.Explore,
        unselectedIcon = Icons.Outlined.Explore,
        testTag = "nav_tab_discover",
    ),
    NavTab.SHOWS to TopLevelDestination(
        tab = NavTab.SHOWS,
        route = Routes.SHOWS,
        label = "Shows",
        selectedIcon = Icons.Filled.Podcasts,
        unselectedIcon = Icons.Outlined.Podcasts,
        testTag = "nav_tab_shows",
    ),
    NavTab.DOWNLOADS to TopLevelDestination(
        tab = NavTab.DOWNLOADS,
        route = Routes.DOWNLOADS,
        label = "Downloads",
        selectedIcon = Icons.Filled.DownloadForOffline,
        unselectedIcon = Icons.Outlined.DownloadForOffline,
        testTag = "nav_tab_downloads",
    ),
)

private val allTopLevelRoutes: Set<String> = topLevelDestinationsByTab.values.map { it.route }.toSet()

class MainActivity : ComponentActivity() {

    private var pendingOpmlUri = mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        captureIncomingOpmlIntent(intent)
        setContent {
            val viewModel: AudiumViewModel = viewModel()
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()
            val isDark = isDarkThemeMode(preferences.themeMode)
            val incomingOpml by pendingOpmlUri

            LaunchedEffect(incomingOpml) {
                incomingOpml?.let { uri ->
                    pendingOpmlUri.value = null
                    viewModel.importOpmlFromUri(uri)
                }
            }

            LaunchedEffect(isDark) {
                val barStyle = if (isDark) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT,
                    )
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle,
                )
            }

            AudiumTheme(
                themeMode = preferences.themeMode,
                useTrueBlackInDarkMode = preferences.useTrueBlackInDarkMode,
                dynamicColor = preferences.useDynamicColor,
            ) {
                AudiumApp(activity = this, viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureIncomingOpmlIntent(intent)
    }

    private fun captureIncomingOpmlIntent(incoming: Intent?) {
        if (incoming == null) return
        val uri: Uri? = when (incoming.action) {
            Intent.ACTION_VIEW -> incoming.data
            Intent.ACTION_SEND -> IntentCompat.getParcelableExtra(incoming, Intent.EXTRA_STREAM, Uri::class.java)
            else -> null
        }
        if (uri == null) return
        pendingOpmlUri.value = uri
        // Clear so configuration changes don't re-trigger the same import
        incoming.action = null
        incoming.data = null
        incoming.removeExtra(Intent.EXTRA_STREAM)
    }
}

@Composable
private fun AudiumApp(
    activity: ComponentActivity,
    viewModel: AudiumViewModel,
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val folderSummaries by viewModel.folderSummaries.collectAsStateWithLifecycle()
    val podcastsWithMeta by viewModel.podcastsWithMeta.collectAsStateWithLifecycle()
    val subscribedUrls by viewModel.subscribedFeedUrls.collectAsStateWithLifecycle()
    val downloadQueue by viewModel.downloadQueueEpisodes.collectAsStateWithLifecycle()
    val continueListening by viewModel.continueListeningEpisodes.collectAsStateWithLifecycle()
    val latestEpisodes by viewModel.latestEpisodes.collectAsStateWithLifecycle()
    val recommendationsState by viewModel.recommendationsState.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val libraryStats by viewModel.libraryStats.collectAsStateWithLifecycle()
    val discoverState by viewModel.discoverState.collectAsStateWithLifecycle()
    val previewState by viewModel.previewState.collectAsStateWithLifecycle()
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
        val dateStamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        exportOpmlLauncher.launch("audium_subscriptions_$dateStamp.opml")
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

    val visibleDestinations = remember(preferences.navTabOrder, preferences.hiddenNavTabs) {
        preferences.visibleNavTabs.mapNotNull { topLevelDestinationsByTab[it] }
    }
    var hasAppliedInitialRoute by remember { mutableStateOf(false) }

    fun navigateToTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(preferences.navTabOrder, preferences.hiddenNavTabs) {
        if (!hasAppliedInitialRoute && visibleDestinations.isNotEmpty()) {
            hasAppliedInitialRoute = true
            val firstRoute = visibleDestinations.first().route
            if (currentRoute == Routes.HOME && NavTab.HOME in preferences.hiddenNavTabs && firstRoute != Routes.HOME) {
                navController.navigate(firstRoute) {
                    popUpTo(Routes.HOME) { inclusive = true }
                    launchSingleTop = true
                }
            }
        }
    }

    val isTopLevel = currentRoute in allTopLevelRoutes
    val miniPlayerVisible = playbackState.activeEpisodeId != null
    val activeEpisodeFlow = remember(playbackState.activeEpisodeId) {
        val id = playbackState.activeEpisodeId
        if (id != null) viewModel.observeEpisodeWithPodcast(id) else flowOf(null)
    }
    val activeEpisode by activeEpisodeFlow.collectAsStateWithLifecycle(initialValue = null)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp
        val contentBottomPadding = if (miniPlayerVisible) 80 else 0

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
                        AnimatedVisibility(
                            visible = miniPlayerVisible,
                            enter = slideInVertically(
                                initialOffsetY = { it / 2 },
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                    stiffness = Spring.StiffnessMediumLow,
                                ),
                            ) + fadeIn(tween(220)),
                            exit = slideOutVertically(
                                targetOffsetY = { it / 2 },
                                animationSpec = tween(180, easing = FastOutSlowInEasing),
                            ) + fadeOut(tween(150)),
                        ) {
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
                                visibleDestinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTopLevel(dest.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label,
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = dest.label,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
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
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding),
            ) {
                if (useNavRail && isTopLevel) {
                    NavigationRail {
                        visibleDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label,
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    val topLevelRoutes = allTopLevelRoutes
                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME,
                        modifier = Modifier.fillMaxSize(),
                        enterTransition = {
                            val switchingTabs =
                                initialState.destination.route in topLevelRoutes &&
                                    targetState.destination.route in topLevelRoutes
                            if (switchingTabs) {
                                fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                                    scaleIn(
                                        initialScale = 0.97f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMedium,
                                        ),
                                    )
                            } else {
                                fadeIn(animationSpec = tween(240, easing = FastOutSlowInEasing)) +
                                    slideInHorizontally(
                                        initialOffsetX = { it / 12 },
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMediumLow,
                                        ),
                                    )
                            }
                        },
                        exitTransition = {
                            val switchingTabs =
                                initialState.destination.route in topLevelRoutes &&
                                    targetState.destination.route in topLevelRoutes
                            if (switchingTabs) {
                                fadeOut(animationSpec = tween(160, easing = FastOutSlowInEasing))
                            } else {
                                fadeOut(animationSpec = tween(180, easing = FastOutSlowInEasing)) +
                                    scaleOut(
                                        targetScale = 0.96f,
                                        transformOrigin = TransformOrigin(0.5f, 0.5f),
                                        animationSpec = tween(220, easing = FastOutSlowInEasing),
                                    )
                            }
                        },
                        popEnterTransition = {
                            fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                                scaleIn(
                                    initialScale = 0.95f,
                                    transformOrigin = TransformOrigin(0.5f, 0.5f),
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow,
                                    ),
                                )
                        },
                        popExitTransition = {
                            fadeOut(animationSpec = tween(200, easing = FastOutSlowInEasing)) +
                                scaleOut(
                                    targetScale = 0.90f,
                                    transformOrigin = TransformOrigin(0.5f, 0.5f),
                                    animationSpec = tween(220, easing = FastOutSlowInEasing),
                                ) +
                                slideOutHorizontally(
                                    targetOffsetX = { it / 10 },
                                    animationSpec = tween(220, easing = FastOutSlowInEasing),
                                )
                        },
                    ) {
                        composable(Routes.HOME) {
                            HomeScreen(
                                hasSubscribedShows = podcastsWithMeta.isNotEmpty(),
                                continueListening = continueListening,
                                latestEpisodes = latestEpisodes,
                                recommendationsState = recommendationsState,
                                previewState = previewState,
                                subscribedFeedUrls = subscribedUrls,
                                subscribingFeedUrl = subscribingFeedUrl,
                                playbackState = playbackState,
                                isRefreshing = isRefreshing,
                                bottomPaddingDp = if (useNavRail && miniPlayerVisible) 84 else 0,
                                onEnsureRecommendations = viewModel::ensureRecommendationsLoaded,
                                onRefreshRecommendations = { viewModel.refreshRecommendations(advanceSeed = true) },
                                onRefreshFeedsClick = viewModel::refreshAllFeeds,
                                onSettingsClick = { navController.navigate(Routes.SETTINGS) },
                                onDiscoverClick = { navigateToTopLevel(Routes.DISCOVER) },
                                onImportOpmlClick = ::launchOpmlImport,
                                onPlayEpisode = { episode, queue ->
                                    ensureNotificationPermission()
                                    viewModel.playEpisode(episode, queue, folderId = null)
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
                                onPreviewPodcast = viewModel::openPodcastPreview,
                                onDismissPreview = viewModel::dismissPodcastPreview,
                                onSubscribeClick = { feedUrl, artwork ->
                                    viewModel.subscribeByFeedUrl(feedUrl, artwork)
                                },
                            )
                        }

                        composable(Routes.FOLDERS) {
                            FoldersScreen(
                                folderSummaries = folderSummaries,
                                podcasts = podcastsWithMeta,
                                isRefreshing = isRefreshing,
                                isGridView = preferences.foldersGridView,
                                bottomPaddingDp = if (useNavRail && miniPlayerVisible) 84 else 0,
                                onToggleViewMode = viewModel::setFoldersGridView,
                                onFolderClick = { folderId ->
                                    navController.navigate(Routes.folderDetail(folderId))
                                },
                                onShowClick = { podcastId ->
                                    navController.navigate(Routes.showDetail(podcastId))
                                },
                                onManageFolderShowsClick = { managingFolderShows = it },
                                onCreateFolderClick = { showCreateFolderDialog = true },
                                onQuickPresetClick = { name, iconKey ->
                                    viewModel.createFolder(
                                        name = name,
                                        iconKey = iconKey,
                                        colorKey = OpmlCodec.inferFolderColorKey(name),
                                        autoDownloadEnabled = false,
                                    )
                                },
                                onEditFolderClick = { editingFolder = it },
                                onMoveFolderUp = viewModel::moveFolderUp,
                                onMoveFolderDown = viewModel::moveFolderDown,
                                onRefreshClick = viewModel::refreshAllFeeds,
                                onSettingsClick = { navController.navigate(Routes.SETTINGS) },
                                onDiscoverClick = { navigateToTopLevel(Routes.DISCOVER) },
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
                                previewState = previewState,
                                subscribedFeedUrls = subscribedUrls,
                                subscribingFeedUrl = subscribingFeedUrl,
                                bottomPaddingDp = if (useNavRail && miniPlayerVisible) 84 else 0,
                                onSearch = viewModel::searchDirectory,
                                onPreviewPodcast = viewModel::openPodcastPreview,
                                onDismissPreview = viewModel::dismissPodcastPreview,
                                onSubscribeClick = { feedUrl, artwork ->
                                    viewModel.subscribeByFeedUrl(feedUrl, artwork)
                                },
                                onAddRssUrlClick = { showAddRssDialog = true },
                                onImportOpmlClick = ::launchOpmlImport,
                                onSettingsClick = { navController.navigate(Routes.SETTINGS) },
                            )
                        }

                        composable(Routes.SHOWS) {
                            ShowsScreen(
                                shows = podcastsWithMeta,
                                folders = folders,
                                isRefreshing = isRefreshing,
                                isGridView = preferences.showsGridView,
                                bottomPaddingDp = if (useNavRail && miniPlayerVisible) 84 else 0,
                                onToggleViewMode = viewModel::setShowsGridView,
                                onShowClick = { podcastId ->
                                    navController.navigate(Routes.showDetail(podcastId))
                                },
                                onAssignFoldersClick = { assigningPodcast = it },
                                onRefreshClick = viewModel::refreshAllFeeds,
                                onDiscoverClick = { navigateToTopLevel(Routes.DISCOVER) },
                                onSettingsClick = { navController.navigate(Routes.SETTINGS) },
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
                                onUpdateIntroSkip = { seconds ->
                                    viewModel.updatePodcastIntroSkip(podcastId, seconds)
                                },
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
                            SettingsHubScreen(
                                preferences = preferences,
                                libraryStats = libraryStats,
                                folderSummaries = folderSummaries,
                                opmlState = opmlState,
                                bottomPaddingDp = contentBottomPadding,
                                onBackClick = { navController.popBackStack() },
                                onSectionClick = { section ->
                                    navController.navigate(Routes.settingsSection(section.routeKey))
                                },
                            )
                        }

                        composable(
                            route = Routes.SETTINGS_SECTION,
                            arguments = listOf(navArgument("section") { type = NavType.StringType }),
                        ) { entry ->
                            val section = SettingsSection.fromRouteKey(
                                entry.arguments?.getString("section"),
                            ) ?: SettingsSection.APPEARANCE
                            SettingsSectionScreen(
                                section = section,
                                preferences = preferences,
                                libraryStats = libraryStats,
                                folderSummaries = folderSummaries,
                                opmlState = opmlState,
                                bottomPaddingDp = contentBottomPadding,
                                onBackClick = { navController.popBackStack() },
                                onWifiAutoDownloadChange = viewModel::setWifiAutoDownload,
                                onAutoDeletePlayedChange = viewModel::setAutoDeletePlayed,
                                onDownloadRetentionChange = viewModel::setDownloadRetention,
                                onDefaultSpeedChange = viewModel::setPlaybackSpeed,
                                onSkipBackSecondsChange = viewModel::setSkipBackSeconds,
                                onSkipForwardSecondsChange = viewModel::setSkipForwardSeconds,
                                onAutoPlayNextChange = viewModel::setAutoPlayNextEpisode,
                                onKeepScreenAwakeChange = viewModel::setKeepScreenAwake,
                                onThemeModeChange = viewModel::setThemeMode,
                                onUseTrueBlackInDarkModeChange = viewModel::setUseTrueBlackInDarkMode,
                                onUseDynamicColorChange = viewModel::setUseDynamicColor,
                                onSaveNavTabOrder = viewModel::setNavTabOrder,
                                onSetNavTabVisible = viewModel::setNavTabVisible,
                                onResetNavTabs = viewModel::resetNavTabs,
                                onOpenNavTab = { tab -> navigateToTopLevel(tab.route) },
                                onResetListeningTime = viewModel::resetListenedSeconds,
                                onImportOpmlClick = ::launchOpmlImport,
                                onExportOpmlClick = ::launchOpmlExport,
                                onAutoFolderSortOrderChange = viewModel::setAutoFolderSortOrder,
                                onSaveFolderOrder = viewModel::setFolderOrder,
                            )
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = useNavRail && miniPlayerVisible,
                        enter = slideInVertically(
                            initialOffsetY = { it / 2 },
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow,
                            ),
                        ) + fadeIn(tween(220)),
                        exit = slideOutVertically(
                            targetOffsetY = { it / 2 },
                            animationSpec = tween(180, easing = FastOutSlowInEasing),
                        ) + fadeOut(tween(150)),
                        modifier = Modifier.align(Alignment.BottomCenter),
                    ) {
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
                }
            }
        }
    }

    // ---------- Dialogs & Sheets ----------

    if (showCreateFolderDialog) {
        FolderEditorDialog(
            onDismiss = { showCreateFolderDialog = false },
            onSave = { name, iconKey, colorKey, autoDl ->
                viewModel.createFolder(name, iconKey, colorKey, autoDl)
                showCreateFolderDialog = false
            },
        )
    }

    editingFolder?.let { folder ->
        FolderEditorDialog(
            initialFolder = folder,
            onDismiss = { editingFolder = null },
            onSave = { name, iconKey, colorKey, autoDl ->
                viewModel.updateFolder(
                    folder.copy(
                        name = name,
                        iconKey = iconKey,
                        colorKey = colorKey,
                        autoDownloadEnabled = autoDl,
                    ),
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
            skipBackSeconds = preferences.skipBackSeconds,
            skipForwardSeconds = preferences.skipForwardSeconds,
            getCastSelector = viewModel::getCastSelector,
            onSelectCastRoute = viewModel::connectCastRoute,
            onDisconnectCast = viewModel::disconnectCast,
            onDismiss = { showFullPlayer = false },
            onPlayPause = viewModel::togglePlayPause,
            onSeekBack = viewModel::seekBack,
            onSeekForward = viewModel::seekForward,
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
