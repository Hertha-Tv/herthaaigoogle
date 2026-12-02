package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.local.ChannelEntity
import com.example.ui.navigation.HerthaRoute
import com.example.ui.screens.HerthaMatchcenterScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LiveTvScreen
import com.example.ui.screens.MediaLibraryScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.ProfilePickerOverlay
import com.example.ui.screens.RecordingsMultiviewScreen
import com.example.ui.screens.SettingsUpdatesScreen
import com.example.ui.screens.SetupWizardOverlay
import com.example.ui.screens.YouTubePlayerScreen
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import com.example.ui.components.HomeTvSplashOverlay
import com.example.ui.theme.HerthaAbyss
import com.example.ui.theme.HerthaBorderSubtle
import com.example.ui.theme.HerthaElectricBlue
import com.example.ui.theme.HerthaFocusGlow
import com.example.ui.theme.HerthaNavy
import com.example.ui.theme.HerthaRoyalBlue
import com.example.ui.theme.HerthaSkyAccent
import com.example.ui.theme.HerthaSurface
import com.example.ui.theme.HerthaTextMuted
import com.example.ui.theme.HerthaWhite
import com.example.ui.theme.HomeTvTheme
import com.example.ui.viewmodel.HerthaOneViewModel
import kotlinx.coroutines.delay

private data class NavTab(
    val label: String,
    val icon: ImageVector,
    val route: HerthaRoute,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HomeTvTheme {
                HerthaOneApp()
            }
        }
    }
}

@Composable
fun HerthaOneApp(viewModel: HerthaOneViewModel = viewModel()) {
    val navController = rememberNavController()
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
    val adGuardStatus by viewModel.adGuardStatus.collectAsStateWithLifecycle()
    val berlinWeather by viewModel.berlinWeather.collectAsStateWithLifecycle()
    val herthaData by viewModel.herthaData.collectAsStateWithLifecycle()
    val isLoadingHertha by viewModel.isLoadingHertha.collectAsStateWithLifecycle()
    val youTubeQuery by viewModel.youTubeQuery.collectAsStateWithLifecycle()
    val youTubeCategory by viewModel.youTubeCategory.collectAsStateWithLifecycle()
    val youTubeVideos by viewModel.youTubeVideos.collectAsStateWithLifecycle()
    val isLoadingYouTube by viewModel.isLoadingYouTube.collectAsStateWithLifecycle()
    val releaseInfo by viewModel.releaseInfo.collectAsStateWithLifecycle()
    val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsStateWithLifecycle()
    val updateStatusMessage by viewModel.updateStatusMessage.collectAsStateWithLifecycle()
    val downloadState by viewModel.downloadState.collectAsStateWithLifecycle()
    val multiviewChannels by viewModel.multiviewChannels.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()

    var showSplash by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(1450L)
        showSplash = false
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissBanner()
        }
    }

    val isFullScreenPlayer = currentDest?.hasRoute<HerthaRoute.Player>() == true ||
        currentDest?.hasRoute<HerthaRoute.YouTubePlayer>() == true

    val navTabs = remember {
        listOf(
            NavTab("Home", Icons.Default.Home, HerthaRoute.Home, "nav_home"),
            NavTab("Live-TV", Icons.Default.LiveTv, HerthaRoute.LiveTv, "nav_live_tv"),
            NavTab("Hertha", Icons.Default.SportsSoccer, HerthaRoute.HerthaMatchcenter, "nav_hertha"),
            NavTab("Medien", Icons.Default.Movie, HerthaRoute.MediaLibrary, "nav_media"),
            NavTab("Multiview", Icons.Default.GridView, HerthaRoute.RecordingsMultiview, "nav_multiview"),
            NavTab("Einstellungen", Icons.Default.Settings, HerthaRoute.Settings, "nav_settings")
        )
    }

    val navigateTab: (HerthaRoute) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(HerthaRoute.Home) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val playChannel: (ChannelEntity) -> Unit = { ch ->
        navController.navigate(
            HerthaRoute.Player(
                channelId = ch.id,
                directUrl = ch.streamUrl,
                title = ch.name
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HerthaAbyss)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideScreen = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = HerthaAbyss,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!isFullScreenPlayer && !isWideScreen) {
                        NavigationBar(
                            containerColor = HerthaNavy,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            navTabs.forEach { tab ->
                                val selected = currentDest?.hasRoute(tab.route::class) == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTab(tab.route) },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = HerthaWhite,
                                        selectedTextColor = HerthaSkyAccent,
                                        indicatorColor = HerthaRoyalBlue,
                                        unselectedIconColor = HerthaTextMuted,
                                        unselectedTextColor = HerthaTextMuted
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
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
                    if (!isFullScreenPlayer && isWideScreen) {
                        NavigationRail(
                            containerColor = HerthaNavy,
                            header = {
                                val profileColor = activeProfile?.avatarColorHex?.let { Color(it) } ?: HerthaRoyalBlue
                                androidx.compose.material3.Surface(
                                    onClick = viewModel::openProfilePicker,
                                    color = HerthaSurface.copy(alpha = 0.9f),
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, HerthaBorderSubtle),
                                    modifier = Modifier
                                        .padding(horizontal = 6.dp, vertical = 10.dp)
                                        .width(76.dp)
                                        .testTag("rail_profile_picker_button")
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.linearGradient(listOf(profileColor, HerthaFocusGlow.copy(alpha = 0.7f)))
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Person,
                                                contentDescription = "Profil wechseln",
                                                tint = HerthaWhite,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(5.dp))
                                        Text(
                                            text = activeProfile?.name ?: "Profil",
                                            color = HerthaWhite,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Profile",
                                            color = HerthaSkyAccent,
                                            fontSize = 9.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxHeight()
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
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = HerthaWhite,
                                        selectedTextColor = HerthaSkyAccent,
                                        indicatorColor = HerthaRoyalBlue,
                                        unselectedIconColor = HerthaTextMuted,
                                        unselectedTextColor = HerthaTextMuted
                                    ),
                                    modifier = Modifier
                                        .padding(vertical = 2.dp)
                                        .testTag(tab.testTag)
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = HerthaRoute.Home,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        composable<HerthaRoute.Home> {
                            HomeScreen(
                                activeProfile = activeProfile,
                                adGuardStatus = adGuardStatus,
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
                                isLoadingYouTube = isLoadingYouTube,
                                onPlayChannel = playChannel,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onOpenLiveTv = { navigateTab(HerthaRoute.LiveTv) },
                                onOpenHerthaMatchcenter = { navigateTab(HerthaRoute.HerthaMatchcenter) },
                                onOpenMediaLibrary = { navigateTab(HerthaRoute.MediaLibrary) },
                                onOpenSettings = { navigateTab(HerthaRoute.Settings) },
                                onSwitchProfile = viewModel::openProfilePicker,
                                onLaunchAdGuard = viewModel::launchAdGuard,
                                onYouTubeQueryChange = viewModel::updateYouTubeQuery,
                                onYouTubeSearch = { q, cat -> viewModel.searchYouTube(q, cat) },
                                onPlayYouTubeVideo = { video ->
                                    navController.navigate(
                                        HerthaRoute.YouTubePlayer(
                                            videoId = video.videoId,
                                            title = video.title,
                                            channelName = video.channelName
                                        )
                                    )
                                }
                            )
                        }

                        composable<HerthaRoute.LiveTv> {
                            LiveTvScreen(
                                channels = liveChannels,
                                categories = liveCategories,
                                upcomingEpg = upcomingEpg,
                                isWideScreen = isWideScreen,
                                onPlayChannel = playChannel,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onStartRecording = { ch -> viewModel.startRecording(ch) },
                                onAddToMultiview = viewModel::addToMultiview
                            )
                        }

                        composable<HerthaRoute.HerthaMatchcenter> {
                            HerthaMatchcenterScreen(
                                data = herthaData,
                                isLoading = isLoadingHertha,
                                matchingChannels = viewModel.findMatchingLiveChannelsForHertha(),
                                onRefresh = viewModel::refreshHerthaMatchcenter,
                                onPlayChannel = playChannel
                            )
                        }

                        composable<HerthaRoute.MediaLibrary> {
                            MediaLibraryScreen(
                                movies = movies,
                                seriesEpisodes = seriesEpisodes,
                                favorites = favorites,
                                onPlayItem = playChannel,
                                onOpenSettings = { navigateTab(HerthaRoute.Settings) }
                            )
                        }

                        composable<HerthaRoute.RecordingsMultiview> {
                            RecordingsMultiviewScreen(
                                liveChannels = liveChannels,
                                multiviewChannels = multiviewChannels,
                                recordings = recordings,
                                useTextureView = settings.useTextureView,
                                onEnsureMultiviewSeeded = viewModel::ensureMultiviewSeeded,
                                onSetMultiviewSlot = viewModel::setMultiviewSlot,
                                onRemoveFromMultiview = viewModel::removeFromMultiview,
                                onPlayFullscreen = playChannel,
                                onStartRecording = { ch -> viewModel.startRecording(ch) },
                                onStopRecording = viewModel::stopRecording,
                                onPlayRecordingFile = { url, title ->
                                    navController.navigate(
                                        HerthaRoute.Player(
                                            channelId = -1L,
                                            directUrl = url,
                                            title = title
                                        )
                                    )
                                },
                                onDeleteRecording = viewModel::deleteRecording
                            )
                        }

                        composable<HerthaRoute.Settings> {
                            SettingsUpdatesScreen(
                                settings = settings,
                                providers = providers,
                                adGuardStatus = adGuardStatus,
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
                                onSaveAdGuardSettings = viewModel::saveAdGuardSettings,
                                onLaunchAdGuard = viewModel::launchAdGuard,
                                onOpenVpnSettings = viewModel::openVpnSettings,
                                onSaveProfileSettings = viewModel::saveProfileSettings,
                                onSaveAutoStartOnBoot = viewModel::saveAutoStartOnBoot,
                                onOpenProfilePicker = viewModel::openProfilePicker,
                                onOpenSetupWizard = viewModel::openSetupWizard
                            )
                        }

                        composable<HerthaRoute.Player> { backStack ->
                            val args = backStack.toRoute<HerthaRoute.Player>()
                            val loadedChannel by produceState<ChannelEntity?>(
                                initialValue = liveChannels.firstOrNull { it.id == args.channelId },
                                key1 = args.channelId
                            ) {
                                if (args.channelId > 0) {
                                    value = viewModel.getChannelById(args.channelId)
                                }
                            }
                            PlayerScreen(
                                initialChannel = loadedChannel,
                                directUrl = args.directUrl,
                                directTitle = args.title,
                                allLiveChannels = liveChannels,
                                recordings = recordings,
                                settings = settings,
                                onProgressSaved = viewModel::markChannelWatched,
                                onStartRecording = { ch -> viewModel.startRecording(ch) },
                                onStopRecording = viewModel::stopRecording,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable<HerthaRoute.YouTubePlayer> { backStack ->
                            val args = backStack.toRoute<HerthaRoute.YouTubePlayer>()
                            YouTubePlayerScreen(
                                videoId = args.videoId,
                                title = args.title,
                                channelName = args.channelName,
                                onBackToHome = {
                                    navController.popBackStack(HerthaRoute.Home, inclusive = false)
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
                onDismiss = viewModel::closeProfilePicker
            )
        }

        if (showSetupWizard) {
            SetupWizardOverlay(
                settings = settings,
                profiles = profiles,
                providers = providers,
                adGuardStatus = adGuardStatus,
                onCreateProfile = viewModel::createProfile,
                onImportM3uUrl = viewModel::importM3uUrl,
                onImportM3uFile = viewModel::importM3uFile,
                onImportXtream = viewModel::importXtream,
                onImportStalker = viewModel::importStalker,
                onSaveAdGuardSettings = viewModel::saveAdGuardSettings,
                onSaveAutoStartOnBoot = viewModel::saveAutoStartOnBoot,
                onLaunchAdGuard = viewModel::launchAdGuard,
                onFinish = { viewModel.closeSetupWizard(markCompleted = true) }
            )
        }

        AnimatedVisibility(
            visible = showSplash,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            HomeTvSplashOverlay(onDismiss = { showSplash = false })
        }
    }
}
