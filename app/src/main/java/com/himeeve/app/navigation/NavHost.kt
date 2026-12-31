package com.himeeve.app.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Surface
import com.himeeve.app.ui.components.AppText as Text
import com.himeeve.app.ui.components.himeEveGlass
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import com.himeeve.app.R
import com.himeeve.app.ui.theme.HimeEveAccent
import com.himeeve.app.ui.theme.HimeEveBackground
import com.himeeve.app.ui.theme.HimeEveInk
import com.himeeve.app.ui.theme.HimeEveLine
import com.himeeve.app.ui.theme.HimeEveMuted
import com.himeeve.app.ui.theme.HimeEveSurface
import com.himeeve.app.viewModel.MovieViewModel

private data class MainDestination(
    val route: String,
    val label: String,
    val normalIcon: Int? = null,
    val selectedIcon: Int? = null,
    val normalVector: ImageVector? = null,
    val selectedVector: ImageVector? = null
)

@Composable
fun navigation(
    manifestSyncEpoch: Int = 0,
    warmDeepLinkIntent: android.content.Intent? = null
) {
    val navController = rememberNavController()
    val movieViewModel: MovieViewModel = viewModel()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    androidx.compose.runtime.LaunchedEffect(warmDeepLinkIntent) {
        if (warmDeepLinkIntent?.data != null) {
            runCatching { navController.handleDeepLink(warmDeepLinkIntent) }
        }
    }

    androidx.compose.runtime.LaunchedEffect(manifestSyncEpoch) {
        if (manifestSyncEpoch > 0) {
            movieViewModel.refreshAfterManifestSync()
        }
    }

    // Opsi B: 4-tab balanced navbar (Beranda, Cari, Koleksi, Saya)
    // Unduhan, Riwayat Tontonan, Pengingat, and Pengaturan live inside Saya.
    val destinations = listOf(
        MainDestination("Home screen", "Beranda", R.drawable.ic_nav_home_normal, R.drawable.ic_nav_home_selected),
        MainDestination("Search screen", "Cari", R.drawable.ic_nav_search_normal, R.drawable.ic_nav_search_selected),
        MainDestination("Watchlist screen", "Koleksi", R.drawable.ic_nav_watchlist_normal, R.drawable.ic_nav_watchlist_selected),
        MainDestination("Profile screen", "Saya", normalVector = Icons.Outlined.Person, selectedVector = Icons.Rounded.Person)
    )
    val showBottomBar = destinations.any { it.route == currentRoute }
    val isPlayerRoute = currentRoute == "Player screen"

    val context = androidx.compose.ui.platform.LocalContext.current
    androidx.compose.runtime.LaunchedEffect(context) {
        movieViewModel.attachContext(context)
    }

    val navHazeState = remember { HazeState() }

    Scaffold(
        containerColor = HimeEveBackground,
        contentWindowInsets = if (isPlayerRoute) {
            WindowInsets(0, 0, 0, 0)
        } else {
            ScaffoldDefaults.contentWindowInsets
        },
        bottomBar = {
            if (showBottomBar) {
                FloatingBottomNavigation(
                    destinations = destinations,
                    selectedRoute = currentRoute,
                    hazeState = navHazeState,
                    onSelect = { route ->
                        if (route != currentRoute) {
                            navController.navigate(route) {
                                popUpTo("Home screen") { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "Home screen",
            enterTransition = {
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = tween(220, easing = FastOutSlowInEasing),
                    initialOffset = { (it * 0.07f).toInt() }
                ) + fadeIn(animationSpec = tween(200))
            },
            exitTransition = {
                slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = tween(220, easing = FastOutSlowInEasing),
                    targetOffset = { (it * 0.05f).toInt() }
                ) + fadeOut(animationSpec = tween(180))
            },
            popEnterTransition = {
                slideIntoContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = tween(220, easing = FastOutSlowInEasing),
                    initialOffset = { (it * 0.05f).toInt() }
                ) + fadeIn(animationSpec = tween(200))
            },
            popExitTransition = {
                slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = tween(220, easing = FastOutSlowInEasing),
                    targetOffset = { (it * 0.07f).toInt() }
                ) + fadeOut(animationSpec = tween(180))
            },
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = navHazeState)
                .then(
                    if (isPlayerRoute) Modifier
                    else Modifier
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                )
        ) {
            composable("Splash") {
                SplashScreen(navController = navController)
            }
            composable("Banner Screen") {
                bannerscreen(navController = navController)
            }
            composable("Home screen") {
                homescreen(
                    navController = navController,
                    movieViewModel = movieViewModel
                )
            }
            composable("Search screen") {
                SearchScreen(navController = navController, movieViewModel = movieViewModel)
            }
            composable("Watchlist screen") {
                WatchlistScreen(navController = navController, movieViewModel = movieViewModel)
            }
            composable("Downloads screen") {
                DownloadsScreen(navController = navController)
            }
            composable("Profile screen") {
                ProfileScreen(navController = navController, movieViewModel = movieViewModel)
            }
            composable("Inbox screen") {
                InboxScreen(navController = navController, movieViewModel = movieViewModel)
            }
            composable("Reminders screen") {
                RemindersScreen(navController = navController)
            }
            composable("Settings screen") {
                SettingsScreen(navController = navController, movieViewModel = movieViewModel)
            }
            composable("Login screen") {
                LoginScreen(navController = navController)
            }
            composable(
                route = "Catalog screen/{categoryKey}?title={title}",
                arguments = listOf(
                    navArgument("categoryKey") { type = NavType.StringType; defaultValue = "trending" },
                    navArgument("title") { type = NavType.StringType; defaultValue = "Katalog" }
                )
            ) { entry ->
                CatalogScreen(
                    categoryKey = entry.arguments?.getString("categoryKey").orEmpty(),
                    title = entry.arguments?.getString("title").orEmpty(),
                    navController = navController,
                    movieViewModel = movieViewModel
                )
            }
            composable(
                route = "Collection screen/{collectionId}",
                arguments = listOf(navArgument("collectionId") { type = NavType.StringType })
            ) { entry ->
                CollectionDetailScreen(
                    navController = navController,
                    collectionId = entry.arguments?.getString("collectionId").orEmpty()
                )
            }
            composable(
                route = "Details screen/{type}/{id}?title={title}&poster={poster}",
                arguments = listOf(
                    navArgument("type") { type = NavType.StringType; defaultValue = "movie" },
                    navArgument("id") { type = NavType.IntType },
                    navArgument("title") { type = NavType.StringType; defaultValue = "" },
                    navArgument("poster") { type = NavType.StringType; defaultValue = "" }
                ),
                deepLinks = listOf(
                    navDeepLink { uriPattern = "himeeve://details/{type}/{id}?title={title}&poster={poster}" }
                )
            ) { entry ->
                DetailsScreen(
                    navController = navController,
                    type = entry.arguments?.getString("type") ?: "movie",
                    id = entry.arguments?.getInt("id") ?: 0,
                    movieViewModel = movieViewModel,
                    fallbackTitle = entry.arguments?.getString("title").orEmpty(),
                    fallbackPoster = entry.arguments?.getString("poster").orEmpty()
                )
            }
            composable("Player screen") {
                val sourceEntry = navController.previousBackStackEntry
                PlayerScreen(
                    navController = navController,
                    encodedTitle = sourceEntry?.savedStateHandle?.get<String>("himeeve_player_title").orEmpty(),
                    encodedUrl = sourceEntry?.savedStateHandle?.get<String>("himeeve_player_url").orEmpty(),
                    availableSourcesJson = sourceEntry?.savedStateHandle?.get<String>("himeeve_player_sources").orEmpty(),
                    isOfflinePlayback = sourceEntry?.savedStateHandle?.get<Boolean>("himeeve_player_offline") == true,
                    episodeTrackingJson = sourceEntry?.savedStateHandle?.get<String>("himeeve_episode_tracking").orEmpty(),
                    historyMetadataJson = sourceEntry?.savedStateHandle?.get<String>("himeeve_history_movie_json").orEmpty(),
                    movieViewModel = movieViewModel
                )
            }
        }
    }
}

@Composable
private fun FloatingBottomNavigation(
    destinations: List<MainDestination>,
    selectedRoute: String?,
    hazeState: dev.chrisbanes.haze.HazeState? = null,
    onSelect: (String) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 22.dp)
            .padding(top = 7.dp, bottom = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .himeEveGlass(
                    hazeState = hazeState,
                    shape = RoundedCornerShape(50),
                    tintColor = HimeEveSurface.copy(alpha = 0.84f),
                    borderColor = Color.White.copy(alpha = 0.65f)
                ),
            shape = RoundedCornerShape(50),
            color = Color.Transparent,
            contentColor = HimeEveInk,
            shadowElevation = 12.dp,
            tonalElevation = 0.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                destinations.forEach { destination ->
                    val selected = destination.route == selectedRoute
                    val indicatorColor by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        animationSpec = com.himeeve.app.ui.components.himeEveBouncySpring(),
                        label = "navigation-indicator"
                    )
                    val tabScale by androidx.compose.animation.core.animateFloatAsState(
                        targetValue = if (selected) 1.05f else 1f,
                        animationSpec = com.himeeve.app.ui.components.himeEveBouncySpring(),
                        label = "navigation-scale"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer {
                                scaleX = tabScale
                                scaleY = tabScale
                            }
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                onSelect(destination.route)
                            }
                            .padding(vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            color = indicatorColor,
                            shape = CircleShape
                        ) {
                            Box(
                                modifier = Modifier.size(width = 58.dp, height = 34.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                val vector = if (selected) destination.selectedVector else destination.normalVector
                                val iconRes = if (selected) destination.selectedIcon else destination.normalIcon
                                when {
                                    vector != null -> Icon(
                                        imageVector = vector,
                                        contentDescription = destination.label,
                                        tint = if (selected) HimeEveAccent else HimeEveMuted,
                                        modifier = Modifier.size(23.dp)
                                    )
                                    iconRes != null -> Image(
                                        painter = painterResource(iconRes),
                                        contentDescription = destination.label,
                                        modifier = Modifier.size(24.dp),
                                        contentScale = ContentScale.Fit
                                    )
                                }
                            }
                        }
                        Text(
                            text = destination.label,
                            color = if (selected) HimeEveInk else HimeEveMuted,
                            fontSize = 10.sp,
                            lineHeight = 12.sp
                        )
                    }
                }
            }
        }
    }
}
