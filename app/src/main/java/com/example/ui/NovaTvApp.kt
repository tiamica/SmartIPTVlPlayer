package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.SettingsInputAntenna
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.SettingsInputAntenna
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.local.MediaKind
import com.example.ui.player.IptvPlayerScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.LiveTvScreen
import com.example.ui.screens.MovieDetailSheet
import com.example.ui.screens.PortalLoginScreen
import com.example.ui.screens.ProvidersAndSettingsScreen
import com.example.ui.screens.SeriesDetailSheet
import com.example.ui.screens.VodCatalogScreen
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.tv.LocalIsTvDevice
import com.example.ui.tv.isTelevisionDevice
import com.example.ui.viewmodel.NovaTvViewModel
import com.example.ui.viewmodel.SyncUiState
import okhttp3.OkHttpClient

const val ROUTE_PORTAL_ADD = "portal_add"
const val ROUTE_LIVE = "live_tv"
const val ROUTE_MOVIES = "movies"
const val ROUTE_SERIES = "series"
const val ROUTE_LIBRARY = "library"
const val ROUTE_PROVIDERS = "providers"

private data class TopDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val TOP_DESTINATIONS = listOf(
    TopDestination(ROUTE_LIVE, R.string.nav_live_tv, Icons.Filled.LiveTv, Icons.Outlined.LiveTv),
    TopDestination(ROUTE_MOVIES, R.string.nav_movies, Icons.Filled.Movie, Icons.Outlined.Movie),
    TopDestination(ROUTE_SERIES, R.string.nav_series, Icons.Filled.Tv, Icons.Outlined.Tv),
    TopDestination(ROUTE_LIBRARY, R.string.nav_library, Icons.Filled.Bookmarks, Icons.Outlined.Bookmarks),
    TopDestination(ROUTE_PROVIDERS, R.string.nav_providers, Icons.Filled.SettingsInputAntenna, Icons.Outlined.SettingsInputAntenna)
)

@Composable
fun NovaTvApp(
    viewModel: NovaTvViewModel,
    httpClient: OkHttpClient
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val isTv = remember(context) { isTelevisionDevice(context) }

    val providers by viewModel.providers.collectAsStateWithLifecycle()
    val activeProvider by viewModel.activeProvider.collectAsStateWithLifecycle()
    val playerPrefs by viewModel.playerPreferences.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()

    val liveCategories by viewModel.liveCategories.collectAsStateWithLifecycle()
    val liveSelectedCat by viewModel.liveSelectedCategory.collectAsStateWithLifecycle()
    val liveSearch by viewModel.liveSearchQuery.collectAsStateWithLifecycle()
    val liveChannels by viewModel.liveChannels.collectAsStateWithLifecycle()
    val epgByChannel by viewModel.epgByChannelId.collectAsStateWithLifecycle()

    val movieCategories by viewModel.movieCategories.collectAsStateWithLifecycle()
    val movieSelectedCat by viewModel.movieSelectedCategory.collectAsStateWithLifecycle()
    val movieSearch by viewModel.movieSearchQuery.collectAsStateWithLifecycle()
    val movies by viewModel.movies.collectAsStateWithLifecycle()

    val seriesCategories by viewModel.seriesCategories.collectAsStateWithLifecycle()
    val seriesSelectedCat by viewModel.seriesSelectedCategory.collectAsStateWithLifecycle()
    val seriesSearch by viewModel.seriesSearchQuery.collectAsStateWithLifecycle()
    val seriesList by viewModel.seriesList.collectAsStateWithLifecycle()

    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val watchHistory by viewModel.watchHistory.collectAsStateWithLifecycle()

    val selectedMovie by viewModel.selectedMovie.collectAsStateWithLifecycle()
    val vodDetailState by viewModel.vodDetailState.collectAsStateWithLifecycle()
    val selectedSeries by viewModel.selectedSeries.collectAsStateWithLifecycle()
    val seriesDetailState by viewModel.seriesDetailState.collectAsStateWithLifecycle()

    val currentPlayback by viewModel.currentPlayback.collectAsStateWithLifecycle()
    val playerChannelQueue by viewModel.playerChannelQueue.collectAsStateWithLifecycle()
    val activeChannelEpg by viewModel.activeChannelEpg.collectAsStateWithLifecycle()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_LIVE

    LaunchedEffect(syncState) {
        when (val s = syncState) {
            is SyncUiState.Success -> {
                snackbarHostState.showSnackbar(s.message)
                viewModel.clearSyncMessage()
            }

            is SyncUiState.Error -> {
                if (currentRoute != ROUTE_PORTAL_ADD) {
                    snackbarHostState.showSnackbar(s.message)
                }
            }

            else -> Unit
        }
    }

    // Wait for first Room emission to avoid onboarding flash on cold launch
    val providerList = providers
    val showOnboardingDirectly = providerList != null && providerList.isEmpty() && currentRoute == ROUTE_LIVE

    CompositionLocalProvider(LocalIsTvDevice provides isTv) {
    Box(modifier = Modifier.fillMaxSize()) {
        if (currentPlayback != null) {
            IptvPlayerScreen(
                playbackItem = currentPlayback!!,
                channelQueue = playerChannelQueue,
                epgPrograms = activeChannelEpg,
                preferences = playerPrefs,
                httpClient = httpClient,
                onBack = viewModel::closePlayer,
                onToggleFavorite = viewModel::toggleCurrentPlaybackFavorite,
                onZapChannel = viewModel::zapChannel,
                onSelectChannel = viewModel::switchToQueuedChannel,
                onSaveProgress = viewModel::saveWatchProgress
            )
        } else if (providerList == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianVoid)
            )
        } else if (showOnboardingDirectly) {
            PortalLoginScreen(
                syncState = syncState,
                canNavigateBack = false,
                onBack = {},
                onConnectXtream = { name, url, user, pass, ua ->
                    viewModel.connectXtreamProvider(name, url, user, pass, ua)
                },
                onConnectM3u = { name, url, epg, user, pass, ua ->
                    viewModel.connectM3uProvider(name, url, epg, user, pass, ua)
                },
                onPlayDirectStream = { url, title, ua, onErr ->
                    viewModel.playDirectStreamUrl(url, title, ua, onErr)
                }
            )
        } else {
            val showNavChrome = currentRoute != ROUTE_PORTAL_ADD
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = isTv || maxWidth >= 600.dp

                Scaffold(
                    containerColor = ObsidianVoid,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        if (showNavChrome && !useNavRail) {
                            NavigationBar(
                                containerColor = ObsidianSurface,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                TOP_DESTINATIONS.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            navController.navigate(dest.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = stringResource(dest.labelRes)
                                            )
                                        },
                                        label = { Text(stringResource(dest.labelRes), maxLines = 1) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = ElectricCyan,
                                            selectedTextColor = ElectricCyan,
                                            indicatorColor = CyanContainer,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag("nav_${dest.route}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (showNavChrome && useNavRail) {
                            NavigationRail(
                                containerColor = ObsidianSurface
                            ) {
                                TOP_DESTINATIONS.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = {
                                            navController.navigate(dest.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = stringResource(dest.labelRes)
                                            )
                                        },
                                        label = { Text(stringResource(dest.labelRes)) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = ElectricCyan,
                                            selectedTextColor = ElectricCyan,
                                            indicatorColor = CyanContainer
                                        )
                                    )
                                }
                            }
                        }

                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_LIVE,
                            modifier = Modifier.weight(1f)
                        ) {
                            composable(ROUTE_LIVE) {
                                LiveTvScreen(
                                    activeProvider = activeProvider,
                                    categories = liveCategories,
                                    selectedCategoryId = liveSelectedCat,
                                    searchQuery = liveSearch,
                                    channels = liveChannels,
                                    epgByChannelId = epgByChannel,
                                    isGridLayout = playerPrefs.liveGridLayout,
                                    syncState = syncState,
                                    onSelectCategory = viewModel::setLiveCategory,
                                    onSearchChange = viewModel::setLiveSearch,
                                    onToggleLayout = viewModel::setLiveGridLayout,
                                    onSyncProvider = viewModel::syncActiveProvider,
                                    onAddProviderClick = { navController.navigate(ROUTE_PORTAL_ADD) },
                                    onPlayChannel = { ch -> viewModel.playItem(ch, liveChannels) },
                                    onToggleFavorite = viewModel::toggleFavorite
                                )
                            }

                            composable(ROUTE_MOVIES) {
                                VodCatalogScreen(
                                    mediaKind = MediaKind.MOVIE,
                                    activeProvider = activeProvider,
                                    categories = movieCategories,
                                    selectedCategoryId = movieSelectedCat,
                                    searchQuery = movieSearch,
                                    items = movies,
                                    onSelectCategory = viewModel::setMovieCategory,
                                    onSearchChange = viewModel::setMovieSearch,
                                    onAddProviderClick = { navController.navigate(ROUTE_PORTAL_ADD) },
                                    onItemClick = viewModel::openMovieDetails,
                                    onToggleFavorite = viewModel::toggleFavorite
                                )
                            }

                            composable(ROUTE_SERIES) {
                                VodCatalogScreen(
                                    mediaKind = MediaKind.SERIES,
                                    activeProvider = activeProvider,
                                    categories = seriesCategories,
                                    selectedCategoryId = seriesSelectedCat,
                                    searchQuery = seriesSearch,
                                    items = seriesList,
                                    onSelectCategory = viewModel::setSeriesCategory,
                                    onSearchChange = viewModel::setSeriesSearch,
                                    onAddProviderClick = { navController.navigate(ROUTE_PORTAL_ADD) },
                                    onItemClick = viewModel::openSeriesDetails,
                                    onToggleFavorite = viewModel::toggleFavorite
                                )
                            }

                            composable(ROUTE_LIBRARY) {
                                LibraryScreen(
                                    favorites = favorites,
                                    history = watchHistory,
                                    onPlayFavorite = { item ->
                                        when (item.mediaKind) {
                                            MediaKind.SERIES -> viewModel.openSeriesDetails(item)
                                            MediaKind.MOVIE -> viewModel.openMovieDetails(item)
                                            else -> viewModel.playItem(item)
                                        }
                                    },
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onPlayHistory = viewModel::playFromHistory,
                                    onClearHistory = viewModel::clearWatchHistory,
                                    onPlayDirectUrl = { url, title, onErr ->
                                        viewModel.playDirectStreamUrl(url, title, "", onErr)
                                    }
                                )
                            }

                            composable(ROUTE_PROVIDERS) {
                                ProvidersAndSettingsScreen(
                                    providers = providerList,
                                    preferences = playerPrefs,
                                    syncState = syncState,
                                    onAddProvider = {
                                        viewModel.clearSyncMessage()
                                        navController.navigate(ROUTE_PORTAL_ADD)
                                    },
                                    onSwitchProvider = viewModel::switchProvider,
                                    onSyncProvider = viewModel::syncProvider,
                                    onDeleteProvider = viewModel::deleteProvider,
                                    onLiveFormatChange = viewModel::setLiveStreamFormat,
                                    onAutoFallbackChange = viewModel::setAutoFallback,
                                    onHardwareDecoderChange = viewModel::setPreferHardwareDecoder,
                                    onDefaultUserAgentSave = viewModel::setDefaultUserAgent
                                )
                            }

                            composable(ROUTE_PORTAL_ADD) {
                                PortalLoginScreen(
                                    syncState = syncState,
                                    canNavigateBack = true,
                                    onBack = {
                                        viewModel.clearSyncMessage()
                                        navController.popBackStack()
                                    },
                                    onConnectXtream = { name, url, user, pass, ua ->
                                        viewModel.connectXtreamProvider(name, url, user, pass, ua) {
                                            navController.navigate(ROUTE_LIVE) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    inclusive = false
                                                }
                                                launchSingleTop = true
                                            }
                                        }
                                    },
                                    onConnectM3u = { name, url, epg, user, pass, ua ->
                                        viewModel.connectM3uProvider(name, url, epg, user, pass, ua) {
                                            navController.navigate(ROUTE_LIVE) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    inclusive = false
                                                }
                                                launchSingleTop = true
                                            }
                                        }
                                    },
                                    onPlayDirectStream = { url, title, ua, onErr ->
                                        viewModel.playDirectStreamUrl(url, title, ua, onErr)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Movie Detail Sheet
        selectedMovie?.let { movie ->
            MovieDetailSheet(
                movie = movie,
                detailState = vodDetailState,
                onPlay = { viewModel.playItem(movie) },
                onToggleFavorite = { viewModel.toggleFavorite(movie) },
                onDismiss = viewModel::dismissMovieDetails
            )
        }

        // Series Detail Sheet
        selectedSeries?.let { series ->
            SeriesDetailSheet(
                series = series,
                detailState = seriesDetailState,
                onPlayEpisode = { episode -> viewModel.playSeriesEpisode(series, episode) },
                onToggleFavorite = { viewModel.toggleFavorite(series) },
                onDismiss = viewModel::dismissSeriesDetails
            )
        }
    }
    }
}
