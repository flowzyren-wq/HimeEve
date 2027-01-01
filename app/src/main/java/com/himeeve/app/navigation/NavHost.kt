package com.himeeve.app.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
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
import com.himeeve.app.ui.components.AppText as Text
import com.himeeve.app.ui.components.LocalNavAnimatedVisibilityScope
import com.himeeve.app.ui.components.LocalSharedTransitionScope
import com.himeeve.app.ui.components.himeEveBouncySpring
import com.himeeve.app.ui.components.performExpressiveTick
import com.himeeve.app.ui.theme.HimeEveAccent
import com.himeeve.app.ui.theme.HimeEveAccentSoft
import com.himeeve.app.ui.theme.HimeEveBackground
import com.himeeve.app.ui.theme.HimeEveInk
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

@OptIn(ExperimentalSharedTransitionApi::class)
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isPlayerRoute) Color.Black else HimeEveBackground)
    ) {
        SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                NavHost(
                    navController = navController,
                    startDestination = "Home screen",
                    enterTransition = {
                        slideIntoContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Start,
                            animationSpec = tween(240, easing = FastOutSlowInEasing),
                            initialOffset = { (it * 0.06f).toInt() }
                        ) + fadeIn(animationSpec = tween(220))
                    },
                    exitTransition = {
                        slideOutOfContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Start,
                            animationSpec = tween(220, easing = FastOutSlowInEasing),
                            targetOffset = { (it * 0.04f).toInt() }
                        ) + fadeOut(animationSpec = tween(180))
                    },
                    popEnterTransition = {
                        slideIntoContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.End,
                            animationSpec = tween(240, easing = FastOutSlowInEasing),
                            initialOffset = { (it * 0.04f).toInt() }
                        ) + fadeIn(animationSpec = tween(220))
                    },
                    popExitTransition = {
                        slideOutOfContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.End,
                            animationSpec = tween(220, easing = FastOutSlowInEasing),
                            targetOffset = { (it * 0.06f).toInt() }
                        ) + fadeOut(animationSpec = tween(180))
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (isPlayerRoute) Modifier else Modifier.statusBarsPadding())
                ) {
                    composable("Splash") {
                        CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                            SplashScreen(navController = navController)
                        }
                    }
                    composable("Banner Screen") {
                        CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                            bannerscreen(navController = navController)
                        }
                    }
                    composable("Home screen") {
                        CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                            homescreen(
                                navController = navController,
                                movieViewModel = movieViewModel
                            )
                        }
                    }
                    composable("Search screen") {
                        CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                            SearchScreen(navController = navController, movieViewModel = movieViewModel)
                        }
                    }
                    composable("Watchlist screen") {
                        CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                            WatchlistScreen(navController = navController, movieViewModel = movieViewModel)
                        }
                    }
                    composable("Downloads screen") {
                        CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                            DownloadsScreen(navController = navController)
                        }
                    }
                    composable("Profile screen") {
                        CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                            ProfileScreen(navController = navController, movieViewModel = movieViewModel)
                        }
                    }
                    composable("Inbox screen") {
                        CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                            InboxScreen(navController = navController, movieViewModel = movieViewModel)
                        }
                    }
                    composable("Reminders screen") {
                        CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                            RemindersScreen(navController = navController)
                        }
                    }
                    composable("Settings screen") {
                        CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                            SettingsScreen(navController = navController, movieViewModel = movieViewModel)
                        }
                    }
                    composable("Login screen") {
                        CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                            LoginScreen(navController = navController)
                        }
                    }
                    composable(
                        route = "Catalog screen/{categoryKey}?title={title}",
                        arguments = listOf(
                            navArgument("categoryKey") { type = NavType.StringType; defaultValue = "trending" },
                            navArgument("title") { type = NavType.StringType; defaultValue = "Katalog" }
                        )
                    ) { entry ->
                        CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                            CatalogScreen(
                                categoryKey = entry.arguments?.getString("categoryKey").orEmpty(),
                                title = entry.arguments?.getString("title").orEmpty(),
                                navController = navController,
                                movieViewModel = movieViewModel
                            )
                        }
                    }
                    composable(
                        route = "Collection screen/{collectionId}",
                        arguments = listOf(navArgument("collectionId") { type = NavType.StringType })
                    ) { entry ->
                        CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                            CollectionDetailScreen(
                                navController = navController,
                                collectionId = entry.arguments?.getString("collectionId").orEmpty()
                            )
                        }
                    }
                    composable(
                        route = "Details screen/{type}/{id}?title={title}&poster={poster}&autoPlay={autoPlay}",
                        arguments = listOf(
                            navArgument("type") { type = NavType.StringType; defaultValue = "movie" },
                            navArgument("id") { type = NavType.IntType },
                            navArgument("title") { type = NavType.StringType; defaultValue = "" },
                            navArgument("poster") { type = NavType.StringType; defaultValue = "" },
                            navArgument("autoPlay") { type = NavType.BoolType; defaultValue = false }
                        ),
                        deepLinks = listOf(
                            navDeepLink { uriPattern = "himeeve://details/{type}/{id}?title={title}&poster={poster}" }
                        )
                    ) { entry ->
                        CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                            DetailsScreen(
                                navController = navController,
                                type = entry.arguments?.getString("type") ?: "movie",
                                id = entry.arguments?.getInt("id") ?: 0,
                                movieViewModel = movieViewModel,
                                fallbackTitle = entry.arguments?.getString("title").orEmpty(),
                                fallbackPoster = entry.arguments?.getString("poster").orEmpty(),
                                autoPlay = entry.arguments?.getBoolean("autoPlay") == true
                            )
                        }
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

        if (showBottomBar) {
            FloatingBottomNavigation(
                destinations = destinations,
                selectedRoute = currentRoute,
                onSelect = { route ->
                    if (route != currentRoute) {
                        navController.navigate(route) {
                            popUpTo("Home screen") { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@Composable
private fun FloatingBottomNavigation(
    destinations: List<MainDestination>,
    selectedRoute: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val selectedIndex = destinations.indexOfFirst { it.route == selectedRoute }.coerceAtLeast(0)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Transparent)
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(50),
            color = HimeEveSurface.copy(alpha = 0.90f),
            contentColor = HimeEveInk,
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
            border = BorderStroke(1.dp, Color(0xFFE6E8EC))
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                val tabWidth = maxWidth / destinations.size.coerceAtLeast(1)
                val indicatorOffset by animateDpAsState(
                    targetValue = tabWidth * selectedIndex,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "floating-nav-sliding-pill"
                )

                // Sliding tactile pill indicator behind active tab
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(tabWidth)
                        .fillMaxHeight()
                        .padding(horizontal = 2.dp)
                        .clip(RoundedCornerShape(50))
                        .background(HimeEveAccentSoft)
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    destinations.forEach { destination ->
                        val selected = destination.route == selectedRoute
                        val interactionSource = remember { MutableInteractionSource() }
                        val pressed by interactionSource.collectIsPressedAsState()
                        val tabScale by animateFloatAsState(
                            targetValue = when {
                                pressed -> 0.93f
                                selected -> 1.04f
                                else -> 1f
                            },
                            animationSpec = himeEveBouncySpring(),
                            label = "navigation-scale"
                        )
                        val labelColor by animateColorAsState(
                            targetValue = if (selected) HimeEveAccent else HimeEveMuted,
                            animationSpec = tween(180),
                            label = "navigation-label-color"
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .graphicsLayer {
                                    scaleX = tabScale
                                    scaleY = tabScale
                                }
                                .clip(RoundedCornerShape(50))
                                .clickable(interactionSource = interactionSource, indication = null) {
                                    haptic.performExpressiveTick()
                                    onSelect(destination.route)
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            val vector = if (selected) destination.selectedVector else destination.normalVector
                            val iconRes = if (selected) destination.selectedIcon else destination.normalIcon
                            when {
                                vector != null -> Icon(
                                    imageVector = vector,
                                    contentDescription = destination.label,
                                    tint = if (selected) HimeEveAccent else HimeEveMuted,
                                    modifier = Modifier.size(22.dp)
                                )
                                iconRes != null -> Image(
                                    painter = painterResource(iconRes),
                                    contentDescription = destination.label,
                                    modifier = Modifier.size(22.dp),
                                    contentScale = ContentScale.Fit
                                )
                            }
                            Text(
                                text = destination.label,
                                color = labelColor,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                lineHeight = 12.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}
