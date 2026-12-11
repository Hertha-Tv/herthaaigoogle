package tv.own.owntv

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import kotlinx.coroutines.launch
import tv.own.owntv.core.model.ChannelEntity
import tv.own.owntv.core.nav.OwnRoute
import tv.own.owntv.core.settings.LocalReduceAnimations
import tv.own.owntv.core.theme.German4KTheme
import tv.own.owntv.core.theme.OwnAbyss
import tv.own.owntv.core.theme.OwnFocusGlow
import tv.own.owntv.core.theme.OwnNavy
import tv.own.owntv.core.theme.OwnRoyalBlue
import tv.own.owntv.core.theme.OwnSkyAccent
import tv.own.owntv.core.theme.OwnTextMuted
import tv.own.owntv.core.theme.OwnLiveRed
import tv.own.owntv.core.theme.OwnSurface
import tv.own.owntv.core.theme.OwnWhite
import tv.own.owntv.features.home.HomeScreen
import tv.own.owntv.features.live.LiveTvScreen
import tv.own.owntv.features.media.GlobalSearchScreen
import tv.own.owntv.features.media.MediaLibraryScreen
import tv.own.owntv.features.media.YouTubePlayerScreen
import tv.own.owntv.features.recordings.RecordingsMultiviewScreen
import tv.own.owntv.features.settings.SettingsUpdatesScreen
import tv.own.owntv.features.setup.SetupWizardOverlay
import tv.own.owntv.features.shell.AppViewModel
import tv.own.owntv.features.shell.ProfilePickerOverlay
import tv.own.owntv.features.sport.HerthaMatchcenterScreen
import tv.own.owntv.player.MpvPlayerScreen
import tv.own.owntv.player.PlayerScreen
import tv.own.owntv.ui.components.ProfileAvatarBadge
import tv.own.owntv.ui.components.TvActionButton
import tv.own.owntv.ui.components.TvFilterChip
import tv.own.owntv.ui.components.TvPinPad

private data class NavTab(
    val label: String,
    val icon: ImageVector,
    val route: OwnRoute,
    val testTag: String
)

fun returnToFireTvMenu(context: Context) {
    val pm = context.packageManager
    val packages = listOf(
        "com.amazon.tv.launcher",
        "com.amazon.firehomelauncher",
        "com.amazon.tv.settings.v2",
        "com.amazon.device.settings"
    )
    for (pkg in packages) {
        val launchIntent = pm.getLaunchIntentForPackage(pkg)
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            return
        }
    }
    try {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val resolveInfos = pm.queryIntentActivities(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        val otherLauncher = resolveInfos.firstOrNull { it.activityInfo.packageName != context.packageName }
        if (otherLauncher != null) {
            val explicitIntent = Intent().apply {
                component = ComponentName(otherLauncher.activityInfo.packageName, otherLauncher.activityInfo.name)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(explicitIntent)
            return
        }
    } catch (_: Exception) {
    }

    try {
        val settingsIntent = Intent(Settings.ACTION_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(settingsIntent)
    } catch (_: Exception) {
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            German4KTheme {
                val appViewModel: AppViewModel = viewModel()
                val appSettings by appViewModel.settings.collectAsStateWithLifecycle()
                CompositionLocalProvider(LocalReduceAnimations provides appSettings.reduceAnimations) {
                    German4KApp()
                }
            }
        }
    }
}

@Composable
fun German4KApp(viewModel: AppViewModel = viewModel()) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val activeProfile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val showProfilePicker by viewModel.showProfilePicker.collectAsStateWithLifecycle()
    val showSetupWizard by viewModel.showSetupWizard.collectAsStateWithLifecycle()
    val providers by viewModel.providers.collectAsStateWithLifecycle()
    val allChannels by viewModel.allChannels.collectAsStateWithLifecycle()
    val linkedStreamingPlatforms by viewModel.linkedStreamingPlatforms.collectAsStateWithLifecycle()
    val liveChannels by viewModel.liveChannels.collectAsStateWithLifecycle()
    val liveCategories by viewModel.liveCategories.collectAsStateWithLifecycle()
    val movies by viewModel.movies.collectAsStateWithLifecycle()
    val seriesEpisodes by viewModel.seriesEpisodes.collectAsStateWithLifecycle()
    val newestMovies by viewModel.newestMovies.collectAsStateWithLifecycle()
    val newestSeries by viewModel.newestSeries.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val recentlyWatchedMedia by viewModel.recentlyWatchedMedia.collectAsStateWithLifecycle()
    val upcomingEpg by viewModel.upcomingEpg.collectAsStateWithLifecycle()
    val recordings by viewModel.recordings.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val berlinWeather by viewModel.berlinWeather.collectAsStateWithLifecycle()
    val herthaData by viewModel.herthaData.collectAsStateWithLifecycle()
    val isLoadingHertha by viewModel.isLoadingHertha.collectAsStateWithLifecycle()
    val youTubeQuery by viewModel.youTubeQuery.collectAsStateWithLifecycle()
    val youTubeCategory by viewModel.youTubeCategory.collectAsStateWithLifecycle()
    val youTubeVideos by viewModel.youTubeVideos.collectAsStateWithLifecycle()
    val youTubeHistory by viewModel.youTubeHistory.collectAsStateWithLifecycle()
    val youTubeHistoryRecommendations by viewModel.youTubeHistoryRecommendations.collectAsStateWithLifecycle()
    val isLoadingYouTube by viewModel.isLoadingYouTube.collectAsStateWithLifecycle()
    val releaseInfo by viewModel.releaseInfo.collectAsStateWithLifecycle()
    val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsStateWithLifecycle()
    val updateStatusMessage by viewModel.updateStatusMessage.collectAsStateWithLifecycle()
    val downloadState by viewModel.downloadState.collectAsStateWithLifecycle()
    val multiviewChannels by viewModel.multiviewChannels.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()
    val offlineDownloads by viewModel.offlineDownloads.collectAsStateWithLifecycle()
    val downloadProgress by viewModel.downloadProgress.collectAsStateWithLifecycle()
    val hiddenCategories by viewModel.hiddenCategories.collectAsStateWithLifecycle()
    val categoryRenames by viewModel.categoryRenames.collectAsStateWithLifecycle()
    val allCategories by viewModel.allCategories.collectAsStateWithLifecycle()
    val localSetupUrl by viewModel.localSetupUrl.collectAsStateWithLifecycle()
    val seriesRecordTitles by viewModel.seriesRecordTitles.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissBanner()
        }
    }

    var pendingAdultChannel by remember { mutableStateOf<ChannelEntity?>(null) }
    var adultPinInput by remember { mutableStateOf("") }
    var adultPinError by remember { mutableStateOf(false) }
    var forceExoPlayer by remember { mutableStateOf(false) }

    LaunchedEffect(currentDest?.hasRoute<OwnRoute.Player>()) {
        if (currentDest?.hasRoute<OwnRoute.Player>() == true) {
            forceExoPlayer = false
        }
    }

    val isFullScreenPlayer = currentDest?.hasRoute<OwnRoute.Player>() == true ||
        currentDest?.hasRoute<OwnRoute.YouTubePlayer>() == true

    val navTabs = remember {
        listOf(
            NavTab("Start", Icons.Default.Home, OwnRoute.Home, "nav_home"),
            NavTab("Suche", Icons.Default.Search, OwnRoute.Search, "nav_search"),
            NavTab("Live-TV", Icons.Default.LiveTv, OwnRoute.LiveTv, "nav_live_tv"),
            NavTab("Filme", Icons.Default.Movie, OwnRoute.Movies, "nav_movies"),
            NavTab("Serien", Icons.Default.Tv, OwnRoute.Series, "nav_series"),
            NavTab("Multiview", Icons.Default.GridView, OwnRoute.RecordingsMultiview, "nav_multiview"),
            NavTab("Hertha", Icons.Default.SportsSoccer, OwnRoute.HerthaMatchcenter, "nav_hertha"),
            NavTab("Einstellungen", Icons.Default.Settings, OwnRoute.Settings, "nav_settings")
        )
    }

    val navigateTab: (OwnRoute) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(OwnRoute.Home) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val openSettings: () -> Unit = { navigateTab(OwnRoute.Settings) }

    val playChannel: (ChannelEntity) -> Unit = { ch ->
        if (ch.isAdultLocked && settings.parentalPin.isNotBlank()) {
            pendingAdultChannel = ch
            adultPinInput = ""
            adultPinError = false
        } else {
            navController.navigate(
                OwnRoute.Player(
                    channelId = ch.id,
                    directUrl = ch.streamUrl,
                    title = ch.name
                )
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OwnAbyss)
    ) {
        Scaffold(
            containerColor = OwnAbyss,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    SnackbarHostStateSnackbar(data)
                }
            },
            bottomBar = {
                if (!isFullScreenPlayer) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(OwnNavy)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            navTabs.forEach { tab ->
                                val selected = currentDest?.hasRoute(tab.route::class) == true
                                TvFilterChip(
                                    label = tab.label,
                                    icon = tab.icon,
                                    selected = selected,
                                    onClick = { navigateTab(tab.route) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                            TvFilterChip(
                                label = "Fire TV",
                                icon = Icons.AutoMirrored.Filled.ExitToApp,
                                selected = false,
                                onClick = { returnToFireTvMenu(context) },
                                modifier = Modifier.testTag("nav_bottom_return_firetv")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (isFullScreenPlayer) {
                            Modifier
                        } else {
                            Modifier
                                .padding(innerPadding)
                                .windowInsetsPadding(WindowInsets.safeDrawing)
                        }
                    )
            ) {
                if (!isFullScreenPlayer) {
                    NavigationRail(
                        containerColor = OwnNavy,
                        header = {
                            ProfileAvatarBadge(
                                avatarKey = activeProfile?.avatarKey,
                                onClick = viewModel::openProfilePicker,
                                size = 38.dp,
                                modifier = Modifier.padding(vertical = 8.dp),
                                testTag = "rail_profile_picker_button"
                            )
                        },
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            navTabs.forEach { tab ->
                                val selected = currentDest?.hasRoute(tab.route::class) == true
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTab(tab.route) },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = OwnWhite,
                                        selectedTextColor = OwnFocusGlow,
                                        indicatorColor = OwnRoyalBlue,
                                        unselectedIconColor = OwnTextMuted,
                                        unselectedTextColor = OwnTextMuted
                                    ),
                                    modifier = Modifier
                                        .padding(vertical = 2.dp)
                                        .testTag(tab.testTag)
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            NavigationRailItem(
                                selected = false,
                                onClick = { returnToFireTvMenu(context) },
                                icon = { Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Fire TV") },
                                label = {
                                    Text(
                                        text = "Fire TV",
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = OwnWhite,
                                    unselectedIconColor = OwnTextMuted,
                                    unselectedTextColor = OwnTextMuted
                                ),
                                modifier = Modifier
                                    .padding(vertical = 2.dp)
                                    .testTag("nav_return_firetv")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = OwnRoute.Home,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    composable<OwnRoute.Home> {
                        HomeScreen(
                            activeProfile = activeProfile,
                            berlinWeather = berlinWeather,
                            linkedStreamingPlatforms = linkedStreamingPlatforms,
                            allIptvItems = allChannels,
                            liveChannels = liveChannels,
                            favorites = favorites,
                            recentlyWatchedMedia = recentlyWatchedMedia,
                            newestMovies = newestMovies,
                            newestSeries = newestSeries,
                            upcomingEpg = upcomingEpg,
                            herthaData = herthaData,
                            matchingHerthaChannels = viewModel.findMatchingLiveChannelsForHertha(),
                            youTubeQuery = youTubeQuery,
                            youTubeCategory = youTubeCategory,
                            youTubeRecentSearches = settings.youTubeRecentSearches,
                            youTubeVideos = youTubeVideos,
                            youTubeHistory = youTubeHistory,
                            youTubeHistoryRecommendations = youTubeHistoryRecommendations,
                            isLoadingYouTube = isLoadingYouTube,
                            onPlayChannel = playChannel,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onOpenLiveTv = { navigateTab(OwnRoute.LiveTv) },
                            onOpenHerthaMatchcenter = { navigateTab(OwnRoute.HerthaMatchcenter) },
                            onOpenMediaLibrary = { navigateTab(OwnRoute.MediaLibrary) },
                            onOpenMovies = { navigateTab(OwnRoute.Movies) },
                            onOpenSeries = { navigateTab(OwnRoute.Series) },
                            onReturnToFireTv = { returnToFireTvMenu(context) },
                            onOpenSettings = openSettings,
                            onSwitchProfile = viewModel::openProfilePicker,
                            onYouTubeQueryChange = viewModel::updateYouTubeQuery,
                            onYouTubeSearch = { q, cat -> viewModel.searchYouTube(q, cat) },
                            onPlayYouTubeVideo = { video ->
                                viewModel.recordYouTubeWatch(video)
                                navController.navigate(
                                    OwnRoute.YouTubePlayer(
                                        videoId = video.videoId,
                                        title = video.title,
                                        channelName = video.channelName
                                    )
                                )
                            }
                        )
                    }

                    composable<OwnRoute.LiveTv> {
                        val isWide = true
                        LiveTvScreen(
                            channels = liveChannels,
                            categories = liveCategories,
                            upcomingEpg = upcomingEpg,
                            isWideScreen = isWide,
                            onPlayChannel = playChannel,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onStartRecording = { ch -> viewModel.startRecording(ch) },
                            onAddToMultiview = viewModel::addToMultiview,
                            onScheduleReminder = viewModel::scheduleProgramReminder,
                            onScheduleRecording = viewModel::scheduleTimedRecording
                        )
                    }

                    composable<OwnRoute.HerthaMatchcenter> {
                        HerthaMatchcenterScreen(
                            data = herthaData,
                            isLoading = isLoadingHertha,
                            matchingChannels = viewModel.findMatchingLiveChannelsForHertha(),
                            onRefresh = viewModel::refreshHerthaMatchcenter,
                            onPlayChannel = playChannel
                        )
                    }

                    composable<OwnRoute.Movies> {
                        MediaLibraryScreen(
                            movies = movies,
                            seriesEpisodes = seriesEpisodes,
                            favorites = favorites,
                            onPlayItem = playChannel,
                            onOpenSettings = openSettings,
                            mediaMode = "MOVIES",
                            defaultLanguage = activeProfile?.defaultLanguage ?: "Alle",
                            seriesRecordTitles = seriesRecordTitles,
                            onToggleSeriesRecording = viewModel::toggleSeriesRecording,
                            hiddenCategories = hiddenCategories,
                            categoryRenames = categoryRenames,
                            offlineDownloads = offlineDownloads,
                            downloadProgress = downloadProgress,
                            onDownloadOffline = viewModel::downloadForOffline,
                            onDeleteOffline = viewModel::deleteOfflineDownload,
                            onPlayTrailer = { item ->
                                scope.launch {
                                    val video = viewModel.findTrailer(item)
                                    if (video != null) {
                                        viewModel.recordYouTubeWatch(video)
                                        navController.navigate(OwnRoute.YouTubePlayer(video.videoId, video.title, video.channelName))
                                    }
                                }
                            }
                        )
                    }

                    composable<OwnRoute.Series> {
                        MediaLibraryScreen(
                            movies = movies,
                            seriesEpisodes = seriesEpisodes,
                            favorites = favorites,
                            onPlayItem = playChannel,
                            onOpenSettings = openSettings,
                            mediaMode = "SERIES",
                            defaultLanguage = activeProfile?.defaultLanguage ?: "Alle",
                            seriesRecordTitles = seriesRecordTitles,
                            onToggleSeriesRecording = viewModel::toggleSeriesRecording,
                            hiddenCategories = hiddenCategories,
                            categoryRenames = categoryRenames,
                            offlineDownloads = offlineDownloads,
                            downloadProgress = downloadProgress,
                            onDownloadOffline = viewModel::downloadForOffline,
                            onDeleteOffline = viewModel::deleteOfflineDownload,
                            onPlayTrailer = { item ->
                                scope.launch {
                                    val video = viewModel.findTrailer(item)
                                    if (video != null) {
                                        viewModel.recordYouTubeWatch(video)
                                        navController.navigate(OwnRoute.YouTubePlayer(video.videoId, video.title, video.channelName))
                                    }
                                }
                            }
                        )
                    }

                    composable<OwnRoute.MediaLibrary> {
                        MediaLibraryScreen(
                            movies = movies,
                            seriesEpisodes = seriesEpisodes,
                            favorites = favorites,
                            onPlayItem = playChannel,
                            onOpenSettings = openSettings,
                            mediaMode = "ALL",
                            defaultLanguage = activeProfile?.defaultLanguage ?: "Alle",
                            seriesRecordTitles = seriesRecordTitles,
                            onToggleSeriesRecording = viewModel::toggleSeriesRecording,
                            hiddenCategories = hiddenCategories,
                            categoryRenames = categoryRenames,
                            offlineDownloads = offlineDownloads,
                            downloadProgress = downloadProgress,
                            onDownloadOffline = viewModel::downloadForOffline,
                            onDeleteOffline = viewModel::deleteOfflineDownload,
                            onPlayTrailer = { item ->
                                scope.launch {
                                    val video = viewModel.findTrailer(item)
                                    if (video != null) {
                                        viewModel.recordYouTubeWatch(video)
                                        navController.navigate(OwnRoute.YouTubePlayer(video.videoId, video.title, video.channelName))
                                    }
                                }
                            }
                        )
                    }

                    composable<OwnRoute.Search> {
                        GlobalSearchScreen(
                            liveChannels = liveChannels,
                            movies = movies,
                            seriesEpisodes = seriesEpisodes,
                            favorites = favorites,
                            defaultLanguage = activeProfile?.defaultLanguage ?: "Alle",
                            onPlayItem = playChannel
                        )
                    }

                    composable<OwnRoute.RecordingsMultiview> {
                        RecordingsMultiviewScreen(
                            liveChannels = liveChannels,
                            multiviewChannels = multiviewChannels,
                            recordings = recordings,
                            offlineDownloads = offlineDownloads,
                            useTextureView = settings.useTextureView,
                            onEnsureMultiviewSeeded = viewModel::ensureMultiviewSeeded,
                            onSetMultiviewSlot = viewModel::setMultiviewSlot,
                            onRemoveFromMultiview = viewModel::removeFromMultiview,
                            onPlayFullscreen = playChannel,
                            onStartRecording = { ch -> viewModel.startRecording(ch) },
                            onStopRecording = viewModel::stopRecording,
                            onPlayRecordingFile = { url, title ->
                                navController.navigate(
                                    OwnRoute.Player(
                                        channelId = -1L,
                                        directUrl = url,
                                        title = title
                                    )
                                )
                            },
                            onDeleteRecording = viewModel::deleteRecording,
                            onDeleteOffline = viewModel::deleteOfflineDownload,
                            onPlayOffline = { dl ->
                                navController.navigate(
                                    OwnRoute.Player(
                                        channelId = -1L,
                                        directUrl = "file://${dl.file.absolutePath}",
                                        title = dl.name
                                    )
                                )
                            }
                        )
                    }

                    composable<OwnRoute.Settings> {
                        SettingsUpdatesScreen(
                            settings = settings,
                            activeProfile = activeProfile,
                            providers = providers,
                            releaseInfo = releaseInfo,
                            isCheckingUpdate = isCheckingUpdate,
                            updateStatusMessage = updateStatusMessage,
                            downloadState = downloadState,
                            onCheckUpdates = { viewModel.checkForUpdates(silent = false) },
                            onDownloadUpdate = viewModel::downloadLatestUpdate,
                            onInstallUpdate = viewModel::installDownloadedUpdate,
                            onSaveUpdateChannel = viewModel::saveUpdateChannelSettings,
                            onImportM3uUrl = viewModel::importM3uUrl,
                            onImportM3uFile = viewModel::importM3uFile,
                            onImportXtream = viewModel::importXtream,
                            onImportStalker = viewModel::importStalker,
                            onImportEpgUrl = viewModel::importEpgUrl,
                            onRefreshProvider = viewModel::refreshProvider,
                            onDeleteProvider = viewModel::deleteProvider,
                            onSavePlayerSettings = viewModel::savePlayerSettings,
                            onSaveProfileSettings = viewModel::saveProfileSettings,
                            onSelectProfileAvatar = viewModel::updateActiveProfileAvatar,
                            onSaveAutoStartOnBoot = viewModel::saveAutoStartOnBoot,
                            onSaveAutoRefreshPlaylists = viewModel::saveAutoRefreshPlaylists,
                            onSavePlayerEngine = viewModel::savePlayerEngine,
                            onSaveReduceAnimations = viewModel::saveReduceAnimations,
                            setupUrl = localSetupUrl,
                            onExportBackup = viewModel::exportBackup,
                            onImportBackup = viewModel::importBackup,
                            allCategories = allCategories,
                            hiddenCategories = hiddenCategories,
                            categoryRenames = categoryRenames,
                            onToggleCategoryHidden = viewModel::setCategoryHidden,
                            onRenameCategory = viewModel::renameCategory,
                            onOpenProfilePicker = viewModel::openProfilePicker,
                            onOpenSetupWizard = viewModel::openSetupWizard,
                            onReturnToFireTv = { returnToFireTvMenu(context) }
                        )
                    }

                    composable<OwnRoute.Player> { backStack ->
                        val args = backStack.toRoute<OwnRoute.Player>()
                        val loadedChannel by androidx.compose.runtime.produceState<ChannelEntity?>(
                            initialValue = liveChannels.firstOrNull { it.id == args.channelId },
                            key1 = args.channelId
                        ) {
                            if (args.channelId > 0) {
                                value = viewModel.getChannelForPlayer(args.channelId)
                            }
                        }
                        if (settings.playerEngine == "MPV" && !forceExoPlayer) {
                            MpvPlayerScreen(
                                initialChannel = loadedChannel,
                                directUrl = args.directUrl,
                                directTitle = args.title,
                                settings = settings,
                                preferredLanguage = activeProfile?.defaultLanguage ?: "Alle",
                                onProgressSaved = viewModel::markChannelWatched,
                                onBack = { navController.popBackStack() },
                                onFallbackToExo = { forceExoPlayer = true }
                            )
                        } else {
                            PlayerScreen(
                                initialChannel = loadedChannel,
                                directUrl = args.directUrl,
                                directTitle = args.title,
                                allLiveChannels = liveChannels,
                                recordings = recordings,
                                offlineDownloads = offlineDownloads,
                                settings = settings,
                                preferredLanguage = activeProfile?.defaultLanguage ?: "Alle",
                                onProgressSaved = viewModel::markChannelWatched,
                                onStartRecording = { ch -> viewModel.startRecording(ch) },
                                onStopRecording = viewModel::stopRecording,
                                onBack = { navController.popBackStack() },
                                onZoomModeChanged = viewModel::savePlayerZoomMode
                            )
                        }
                    }

                    composable<OwnRoute.YouTubePlayer> { backStack ->
                        val args = backStack.toRoute<OwnRoute.YouTubePlayer>()
                        YouTubePlayerScreen(
                            videoId = args.videoId,
                            title = args.title,
                            channelName = args.channelName,
                            onBackToHome = {
                                navController.popBackStack(OwnRoute.Home, inclusive = false)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showProfilePicker) {
        ProfilePickerOverlay(
            profiles = profiles,
            onSelectProfile = viewModel::selectProfile,
            onCreateProfile = viewModel::createProfile,
            onDeleteProfile = viewModel::deleteProfile,
            onDismiss = viewModel::closeProfilePicker
        )
    }

    if (showSetupWizard) {
        SetupWizardOverlay(
            settings = settings,
            profiles = profiles,
            providers = providers,
            onCreateProfile = { name, pin, tex, avatar ->
                viewModel.createProfile(name, pin, tex, avatar, "Alle")
            },
            onImportM3uUrl = viewModel::importM3uUrl,
            onImportM3uFile = viewModel::importM3uFile,
            onImportXtream = viewModel::importXtream,
            onImportStalker = viewModel::importStalker,
            onFinish = { viewModel.closeSetupWizard(markCompleted = true) }
        )
    }

    pendingAdultChannel?.let { adultChannel ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(OwnAbyss.copy(alpha = 0.96f)),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.material3.Surface(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
                color = OwnSurface,
                modifier = Modifier.width(460.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Jugendschutz",
                        style = MaterialTheme.typography.titleLarge,
                        color = OwnWhite,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "\u201E${adultChannel.name}\u201C ist als Erwachseneninhalt markiert. Bitte die Kindersicherungs-PIN eingeben.",
                        color = OwnTextMuted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    TvPinPad(
                        value = adultPinInput,
                        onValueChange = {
                            adultPinInput = it.filter(Char::isDigit).take(6)
                            adultPinError = false
                        },
                        onConfirm = {
                            if (adultPinInput == settings.parentalPin) {
                                pendingAdultChannel = null
                                adultPinInput = ""
                                navController.navigate(
                                    OwnRoute.Player(
                                        channelId = adultChannel.id,
                                        directUrl = adultChannel.streamUrl,
                                        title = adultChannel.name
                                    )
                                )
                            } else {
                                adultPinError = true
                            }
                        }
                    )
                    if (adultPinError) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Falsche PIN", color = OwnLiveRed, style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    TvActionButton(
                        label = "Abbrechen",
                        onClick = {
                            pendingAdultChannel = null
                            adultPinInput = ""
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SnackbarHostStateSnackbar(data: androidx.compose.material3.SnackbarData) {
    androidx.compose.material3.Snackbar(
        snackbarData = data,
        containerColor = OwnSurface,
        contentColor = OwnWhite
    )
}
