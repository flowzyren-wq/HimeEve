package com.himeeve.app.tv

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.himeeve.app.TvMainActivity
import com.himeeve.app.models.Movie
import com.himeeve.app.utils.EpisodeTrackingLaunch
import com.himeeve.app.viewModel.MovieViewModel
import com.google.gson.Gson

private const val ROUTE_HOME = "tv/home"
private const val ROUTE_SEARCH = "tv/search"
private const val ROUTE_LIBRARY = "tv/library"
private const val ROUTE_DOWNLOADS = "tv/downloads"
private const val ROUTE_COLLECTION = "tv/collection/{collectionId}"
private const val ROUTE_DETAILS = "tv/details"
private const val ROUTE_PLAYER = "tv/player"

@Composable
fun HimeEveTvApp(activity: TvMainActivity) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val movieViewModel: MovieViewModel = viewModel()

    LaunchedEffect(Unit) {
        movieViewModel.loadWatchlist(context)
        movieViewModel.loadLastWatched(context)
    }

    NavHost(navController = navController, startDestination = ROUTE_HOME) {
        composable(ROUTE_HOME) {
            TvMainShell("home", navController) {
                TvHomeScreen(movieViewModel, navController)
            }
        }
        composable(ROUTE_SEARCH) {
            TvMainShell("search", navController) {
                TvSearchScreen(movieViewModel, navController)
            }
        }
        composable(ROUTE_LIBRARY) {
            TvMainShell("library", navController) {
                TvLibraryScreen(movieViewModel, navController)
            }
        }
        composable(ROUTE_DOWNLOADS) {
            TvMainShell("downloads", navController) {
                TvDownloadsScreen(navController)
            }
        }
        composable(
            route = ROUTE_COLLECTION,
            arguments = listOf(navArgument("collectionId") { type = NavType.StringType })
        ) { entry ->
            TvMainShell("library", navController) {
                TvCollectionScreen(
                    collectionId = Uri.decode(entry.arguments?.getString("collectionId").orEmpty()),
                    navController = navController
                )
            }
        }
        composable(ROUTE_DETAILS) {
            val movieJson = navController.previousBackStackEntry
                ?.savedStateHandle?.get<String>(KEY_SELECTED_MOVIE).orEmpty()
            TvDetailsScreen(
                movie = runCatching { Gson().fromJson(movieJson, Movie::class.java) }.getOrNull(),
                movieViewModel = movieViewModel,
                navController = navController
            )
        }
        composable(ROUTE_PLAYER) {
            val handle = navController.previousBackStackEntry?.savedStateHandle
            val title = handle?.get<String>(KEY_PLAYER_TITLE).orEmpty()
            val url = handle?.get<String>(KEY_PLAYER_URL).orEmpty()
            val sourcesJson = handle?.get<String>(KEY_PLAYER_SOURCES).orEmpty()
            val offline = handle?.get<Boolean>(KEY_PLAYER_OFFLINE) == true
            val tracking = EpisodeTrackingLaunch.fromJson(handle?.get<String>(KEY_PLAYER_TRACKING))
            TvPlayerScreen(
                activity = activity,
                title = title,
                url = url,
                sourcesJson = sourcesJson,
                offline = offline,
                tracking = tracking,
                movieViewModel = movieViewModel,
                onBack = { navController.popBackStack() }
            )
        }
    }
}

@Composable
private fun TvMainShell(
    selected: String,
    navController: NavHostController,
    content: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(TvBackground)
    ) {
        TvNavigationRail(selected = selected, navController = navController)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxSize()
        ) {
            content()
        }
    }
}

fun NavHostController.openTvPlayer(
    title: String,
    url: String,
    sourcesJson: String,
    offline: Boolean = false,
    tracking: EpisodeTrackingLaunch? = null
) {
    currentBackStackEntry?.savedStateHandle?.apply {
        set(KEY_PLAYER_TITLE, title)
        set(KEY_PLAYER_URL, url)
        set(KEY_PLAYER_SOURCES, sourcesJson)
        set(KEY_PLAYER_OFFLINE, offline)
        set(KEY_PLAYER_TRACKING, tracking?.toJson().orEmpty())
    }
    navigate(ROUTE_PLAYER)
}

fun NavHostController.openTvDetailsScreen(movie: Movie) {
    currentBackStackEntry?.savedStateHandle?.set(KEY_SELECTED_MOVIE, Gson().toJson(movie))
    navigate(ROUTE_DETAILS)
}

fun NavHostController.openTvCollection(collectionId: String) {
    navigate("tv/collection/${Uri.encode(collectionId)}")
}

private const val KEY_SELECTED_MOVIE = "tv_selected_movie"
private const val KEY_PLAYER_TITLE = "tv_player_title"
private const val KEY_PLAYER_URL = "tv_player_url"
private const val KEY_PLAYER_SOURCES = "tv_player_sources"
private const val KEY_PLAYER_OFFLINE = "tv_player_offline"
private const val KEY_PLAYER_TRACKING = "tv_player_tracking"
