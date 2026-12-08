package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.model.MediaType
import com.example.data.repository.CatalogRepository
import com.example.data.repository.UserLibraryRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.screens.DetailsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MyListScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.theme.CinemaObsidian
import com.example.ui.theme.CinemaSurface
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.tv.rememberIsTelevision
import com.example.ui.tv.tvFocusHighlight
import com.example.ui.viewmodel.FlixStreamViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

private const val ROUTE_HOME = "home"
private const val ROUTE_SEARCH = "search"
private const val ROUTE_MY_LIST = "my_list"
private const val ROUTE_DETAILS = "details/{mediaType}/{tmdbId}"
private const val ROUTE_PLAYER = "player/{mediaType}/{tmdbId}/{season}/{episode}/{title}"

private data class TopTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val topTabs = listOf(
    TopTab(ROUTE_HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
    TopTab(ROUTE_SEARCH, R.string.nav_search, Icons.Rounded.Search, Icons.Outlined.Search),
    TopTab(ROUTE_MY_LIST, R.string.nav_my_list, Icons.Rounded.Bookmark, Icons.Outlined.BookmarkBorder)
)

@Composable
fun FlixStreamApp(auth: FirebaseAuth = Firebase.auth) {
    var currentUser by remember { mutableStateOf<FirebaseUser?>(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = auth.currentUser })
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedFlixStreamShell(
                currentUserId = uid,
                userEmail = user.email,
                userDisplayName = user.displayName
            )
        }
    }
}

@Composable
private fun AuthenticatedFlixStreamShell(
    currentUserId: String,
    userEmail: String?,
    userDisplayName: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val isTv = rememberIsTelevision()

    val viewModel: FlixStreamViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                FlixStreamViewModel(
                    catalogRepository = CatalogRepository(),
                    libraryRepository = UserLibraryRepository(db),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val showChrome = currentRoute in setOf(ROUTE_HOME, ROUTE_SEARCH, ROUTE_MY_LIST)
    val useSideRail = isTv || LocalConfiguration.current.screenWidthDp >= 720
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val homeState by viewModel.homeState.collectAsStateWithLifecycle()
    val watchlistState by viewModel.watchlistState.collectAsStateWithLifecycle()
    val watchHistoryState by viewModel.watchHistoryState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchFilter by viewModel.searchTypeFilter.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val detailsState by viewModel.detailsState.collectAsStateWithLifecycle()
    val selectedSeason by viewModel.selectedSeason.collectAsStateWithLifecycle()
    val episodesState by viewModel.episodesState.collectAsStateWithLifecycle()

    fun navigateToDetails(mediaType: MediaType, tmdbId: Int) {
        viewModel.openDetails(tmdbId, mediaType)
        navController.navigate("details/${mediaType.apiValue}/$tmdbId")
    }

    fun navigateToPlayer(
        mediaType: MediaType,
        tmdbId: Int,
        season: Int,
        episode: Int,
        title: String
    ) {
        val encoded = URLEncoder.encode(title.ifBlank { "Stream" }, StandardCharsets.UTF_8.name())
        navController.navigate("player/${mediaType.apiValue}/$tmdbId/$season/$episode/$encoded")
    }

    Scaffold(
        containerColor = CinemaObsidian,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showChrome && !useSideRail) {
                NavigationBar(
                    containerColor = CinemaSurface
                ) {
                    topTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(ROUTE_HOME) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = stringResource(id = tab.labelRes)
                                )
                            },
                            label = { Text(stringResource(id = tab.labelRes)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color.White,
                                selectedTextColor = Color.White,
                                indicatorColor = CrimsonPrimary.copy(alpha = 0.25f),
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            )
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
            if (showChrome && useSideRail) {
                NavigationRail(
                    containerColor = CinemaSurface
                ) {
                    topTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(ROUTE_HOME) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = stringResource(id = tab.labelRes)
                                )
                            },
                            label = { Text(stringResource(id = tab.labelRes)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = Color.White,
                                selectedTextColor = Color.White,
                                indicatorColor = CrimsonPrimary.copy(alpha = 0.25f),
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            ),
                            modifier = Modifier.tvFocusHighlight(
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                                focusedScale = 1.04f
                            )
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                NavHost(
                    navController = navController,
                    startDestination = ROUTE_HOME
                ) {
                    composable(ROUTE_HOME) {
                        HomeScreen(
                            homeState = homeState,
                            watchlistState = watchlistState,
                            watchHistoryState = watchHistoryState,
                            isTv = isTv,
                            onRetry = viewModel::loadHome,
                            onOpenSearch = {
                                navController.navigate(ROUTE_SEARCH) {
                                    popUpTo(ROUTE_HOME) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onOpenDetails = { item -> navigateToDetails(item.mediaType, item.tmdbId) },
                            onToggleWatchlist = viewModel::toggleWatchlist,
                            onSelectGenre = viewModel::selectGenre,
                            onSelectMediaType = viewModel::selectMediaTypeFilter,
                            onRemoveHistory = viewModel::removeFromContinueWatching
                        )
                    }

                    composable(ROUTE_SEARCH) {
                        SearchScreen(
                            query = searchQuery,
                            mediaTypeFilter = searchFilter,
                            searchResults = searchResults,
                            isTv = isTv,
                            onQueryChange = viewModel::updateSearchQuery,
                            onFilterChange = viewModel::updateSearchFilter,
                            onOpenDetails = { item -> navigateToDetails(item.mediaType, item.tmdbId) }
                        )
                    }

                    composable(ROUTE_MY_LIST) {
                        MyListScreen(
                            userEmail = userEmail,
                            userDisplayName = userDisplayName,
                            watchlistState = watchlistState,
                            watchHistoryState = watchHistoryState,
                            isTv = isTv,
                            onOpenDetails = { item -> navigateToDetails(item.mediaType, item.tmdbId) },
                            onRemoveHistory = viewModel::removeFromContinueWatching,
                            onSignOut = {
                                signOut(credentialManager = credentialManager, scope = scope)
                            }
                        )
                    }

                    composable(
                        route = ROUTE_DETAILS,
                        arguments = listOf(
                            navArgument("mediaType") { type = NavType.StringType },
                            navArgument("tmdbId") { type = NavType.IntType }
                        )
                    ) { entry ->
                        val mediaType = MediaType.fromApi(entry.arguments?.getString("mediaType"))
                        val tmdbId = entry.arguments?.getInt("tmdbId") ?: 0
                        val mediaKey = "${mediaType.apiValue}_$tmdbId"

                        val savedKeys = (watchlistState as? UiState.Success)?.data
                            ?.map { it.id }?.toSet() ?: emptySet()
                        val resumeEntry = (watchHistoryState as? UiState.Success)?.data
                            ?.firstOrNull { it.id == mediaKey }

                        DetailsScreen(
                            detailsState = detailsState,
                            selectedSeason = selectedSeason,
                            episodesState = episodesState,
                            isInWatchlist = mediaKey in savedKeys,
                            resumeEntry = resumeEntry,
                            isTv = isTv,
                            onBack = { navController.popBackStack() },
                            onPlayMovieOrResume = { detail, season, episode, episodeTitle ->
                                viewModel.recordPlayback(
                                    item = detail.item,
                                    seasonNumber = season,
                                    episodeNumber = episode,
                                    episodeTitle = episodeTitle,
                                    progressPercent = 18
                                )
                                navigateToPlayer(
                                    mediaType = detail.item.mediaType,
                                    tmdbId = detail.item.tmdbId,
                                    season = season,
                                    episode = episode,
                                    title = detail.item.title
                                )
                            },
                            onToggleWatchlist = viewModel::toggleWatchlist,
                            onSelectSeason = viewModel::selectSeason,
                            onPlayEpisode = { detail, ep ->
                                viewModel.recordPlayback(
                                    item = detail.item,
                                    seasonNumber = ep.seasonNumber,
                                    episodeNumber = ep.episodeNumber,
                                    episodeTitle = ep.name,
                                    progressPercent = 12
                                )
                                navigateToPlayer(
                                    mediaType = detail.item.mediaType,
                                    tmdbId = detail.item.tmdbId,
                                    season = ep.seasonNumber,
                                    episode = ep.episodeNumber,
                                    title = detail.item.title
                                )
                            },
                            onOpenRecommendation = { rec ->
                                navigateToDetails(rec.mediaType, rec.tmdbId)
                            }
                        )
                    }

                    composable(
                        route = ROUTE_PLAYER,
                        arguments = listOf(
                            navArgument("mediaType") { type = NavType.StringType },
                            navArgument("tmdbId") { type = NavType.IntType },
                            navArgument("season") { type = NavType.IntType },
                            navArgument("episode") { type = NavType.IntType },
                            navArgument("title") { type = NavType.StringType }
                        )
                    ) { entry ->
                        val mediaType = MediaType.fromApi(entry.arguments?.getString("mediaType"))
                        val tmdbId = entry.arguments?.getInt("tmdbId") ?: 0
                        val season = entry.arguments?.getInt("season") ?: 1
                        val episode = entry.arguments?.getInt("episode") ?: 1
                        val encodedTitle = entry.arguments?.getString("title").orEmpty()
                        val decodedTitle = try {
                            URLDecoder.decode(encodedTitle, StandardCharsets.UTF_8.name())
                        } catch (_: Exception) {
                            encodedTitle
                        }

                        val episodes = (episodesState as? UiState.Success)?.data.orEmpty()
                        val currentDetailItem = (detailsState as? UiState.Success)?.data?.item

                        PlayerScreen(
                            tmdbId = tmdbId,
                            mediaType = mediaType,
                            title = decodedTitle,
                            initialSeason = season,
                            initialEpisode = episode,
                            episodes = episodes,
                            isTv = isTv,
                            onEpisodeChanged = { newSeason, newEp, newEpTitle ->
                                if (currentDetailItem != null) {
                                    viewModel.recordPlayback(
                                        item = currentDetailItem,
                                        seasonNumber = newSeason,
                                        episodeNumber = newEp,
                                        episodeTitle = newEpTitle,
                                        progressPercent = 12
                                    )
                                }
                            },
                            onClose = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
