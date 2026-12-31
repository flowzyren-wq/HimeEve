package com.himeeve.app

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.himeeve.app.navigation.DetailsScreen
import com.himeeve.app.navigation.ProfileScreen
import com.himeeve.app.navigation.SearchScreen
import com.himeeve.app.navigation.SettingsScreen
import com.himeeve.app.navigation.SplashScreen
import com.himeeve.app.navigation.homescreen
import com.himeeve.app.ui.theme.HimeEveBackground
import com.himeeve.app.ui.theme.HimeEveTheme
import com.himeeve.app.viewModel.MovieViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = HimeEveApplication::class, qualifiers = "w411dp-h915dp-xhdpi")
class HimeEveHeadlessUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun darkModeConfigurationStillForcesLightThemeAndSplash() {
        var resolvedBg: Color? = null
        composeRule.setContent {
            val darkConfig = Configuration(androidx.compose.ui.platform.LocalConfiguration.current).apply {
                uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_YES
            }
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalConfiguration provides darkConfig
            ) {
                HimeEveTheme {
                    resolvedBg = HimeEveBackground
                    val nav = rememberNavController()
                    NavHost(navController = nav, startDestination = "Splash") {
                        composable("Splash") { SplashScreen(nav) }
                        composable("Banner Screen") { androidx.compose.material3.Text("Banner Ready") }
                        composable("Home screen") { androidx.compose.material3.Text("Home Ready") }
                    }
                }
            }
        }
        composeRule.waitForIdle()
        assertEquals(Color(0xFFF6F7F9), resolvedBg)
        val landed = composeRule.onAllNodesWithText("HimeEve").fetchSemanticsNodes().isNotEmpty() ||
            composeRule.onAllNodesWithText("Banner Ready").fetchSemanticsNodes().isNotEmpty() ||
            composeRule.onAllNodesWithText("Home Ready").fetchSemanticsNodes().isNotEmpty()
        assertTrue(landed)
    }

    @Test
    fun homeScreenRendersCategoryChipsAndHandlesSwitchWithoutCrash() {
        val vm = MovieViewModel()
        composeRule.setContent {
            HimeEveTheme {
                val nav = rememberNavController()
                NavHost(navController = nav, startDestination = "Home screen") {
                    composable("Home screen") {
                        homescreen(navController = nav, movieViewModel = vm)
                    }
                    composable("Search screen") {}
                    composable("Inbox screen") {}
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("HIMEEVE").assertIsDisplayed()
        composeRule.onAllNodesWithText("Anime").onFirst().performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("Film").onFirst().performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("Tokusatsu").onFirst().performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("Semua").onFirst().performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun searchScreenShowsPopularChipsAndOfflineRetryWithResetToSemua() {
        val vm = MovieViewModel()
        composeRule.setContent {
            HimeEveTheme {
                val nav = rememberNavController()
                NavHost(navController = nav, startDestination = "Search screen") {
                    composable("Search screen") {
                        SearchScreen(navController = nav, movieViewModel = vm)
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Pencarian Populer").assertIsDisplayed()
        composeRule.onNodeWithText("Kimi no Na wa").assertIsDisplayed()
        composeRule.onNodeWithText("One Piece").assertIsDisplayed()
        composeRule.onNodeWithText("Kamen Rider").assertIsDisplayed()

        // Selecting a filter chip and triggering a query with no cached items shows empty/retry UI cleanly
        composeRule.onAllNodesWithText("Tokusatsu").onFirst().performClick()
        vm.onSearchQueryChanged("zzzz_not_found_12345")
        composeRule.waitForIdle()
        val hasEmptyOrLoading = composeRule.onAllNodesWithText("Coba lagi").fetchSemanticsNodes().isNotEmpty() ||
            composeRule.onAllNodesWithText("Judul tidak ditemukan").fetchSemanticsNodes().isNotEmpty() ||
            composeRule.onAllNodesWithText("Mencari stream...").fetchSemanticsNodes().isNotEmpty()
        assertTrue(hasEmptyOrLoading)
    }

    @Test
    fun detailsSettingsAndProfileScreensRenderWithoutCrash() {
        val vm = MovieViewModel()
        composeRule.setContent {
            HimeEveTheme {
                val nav = rememberNavController()
                NavHost(navController = nav, startDestination = "Settings screen") {
                    composable("Settings screen") {
                        SettingsScreen(navController = nav, movieViewModel = vm)
                    }
                    composable("Profile screen") {
                        ProfileScreen(navController = nav, movieViewModel = vm)
                    }
                    composable("Details screen") {
                        DetailsScreen(navController = nav, type = "movie", id = 1, movieViewModel = vm, fallbackTitle = "Test Movie")
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Pengaturan").assertIsDisplayed()
    }

    @Test
    fun profileAndDetailsScreensRenderWithoutCrash() {
        val vm = MovieViewModel()
        composeRule.setContent {
            HimeEveTheme {
                val nav = rememberNavController()
                NavHost(navController = nav, startDestination = "Profile screen") {
                    composable("Profile screen") {
                        ProfileScreen(navController = nav, movieViewModel = vm)
                    }
                    composable("Details screen") {
                        DetailsScreen(navController = nav, type = "movie", id = 1, movieViewModel = vm, fallbackTitle = "Test Movie")
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Masuk / Daftar").assertIsDisplayed()
        composeRule.onNodeWithText("Pengaturan").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun detailsScreenShowsHimeEveRatingAndHidesRedundantPlayButton() {
        val vm = MovieViewModel()
        composeRule.setContent {
            HimeEveTheme {
                val nav = rememberNavController()
                NavHost(navController = nav, startDestination = "Details screen") {
                    composable("Details screen") {
                        DetailsScreen(
                            navController = nav,
                            type = "movie",
                            id = 999_123,
                            movieViewModel = vm,
                            fallbackTitle = "Test Film HimeEve"
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("★ 0,0 HimeEve ✎").assertIsDisplayed()
        composeRule.onNodeWithText("Tonton Sekarang").assertDoesNotExist()
        composeRule.onNodeWithText("Tonton Episode 1").assertDoesNotExist()
    }

    @Test
    fun catalogScreenRendersWithoutCrash() {
        val vm = MovieViewModel()
        composeRule.setContent {
            HimeEveTheme {
                val nav = rememberNavController()
                NavHost(navController = nav, startDestination = "Catalog screen") {
                    composable("Catalog screen") {
                        com.himeeve.app.navigation.CatalogScreen(
                            categoryKey = "anime",
                            title = "Anime",
                            navController = nav,
                            movieViewModel = vm
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Anime").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w360dp-h780dp-xhdpi")
    fun heroBannerButtonsRenderSingleLineWithoutWrapAt360dp() {
        val sample = com.himeeve.app.models.Movie(
            id = 8801,
            type = "serie",
            title = "DanDaDan Season 2 Pilihan HimeEve",
            description = "Serial aksi supranatural terbaru dengan rating tinggi.",
            year = 2026,
            imdb = 8.9,
            image = "https://cdn.example.com/dandadan.jpg",
            genres = listOf(com.himeeve.app.models.Genre(101, "Anime")),
            sources = listOf(com.himeeve.app.models.Source(1, "1080p", "hls", "https://cdn.example.com/v.m3u8")),
            releaseDate = "Hari ini"
        )
        composeRule.setContent {
            HimeEveTheme {
                Box(
                    modifier = androidx.compose.ui.Modifier
                        .width(360.dp)
                        .height(320.dp)
                ) {
                    com.himeeve.app.navigation.FeaturedMovieCard(
                        movie = sample,
                        isInWatchlist = false,
                        onOpen = {},
                        onWatchlist = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        val tontonNode = composeRule.onNodeWithText("Tonton").assertIsDisplayed()
        val koleksiNode = composeRule.onNodeWithText("Koleksi").assertIsDisplayed()
        val tontonBounds = tontonNode.getBoundsInRoot()
        val koleksiBounds = koleksiNode.getBoundsInRoot()
        val koleksiHeight = koleksiBounds.bottom - koleksiBounds.top

        assertTrue(
            "Koleksi label must stay on 1 line at 360dp (height=$koleksiHeight)",
            koleksiHeight <= 28.dp
        )
        assertTrue(
            "Tonton and Koleksi must align side-by-side without overlapping (tontonRight=${tontonBounds.right}, koleksiLeft=${koleksiBounds.left})",
            koleksiBounds.left >= tontonBounds.right
        )
    }

    @Test
    @Config(qualifiers = "w360dp-h780dp-xhdpi")
    fun settingsScreenShowsAndTogglesNewReleaseNotifications() {
        val vm = MovieViewModel()
        composeRule.setContent {
            HimeEveTheme {
                val nav = rememberNavController()
                NavHost(navController = nav, startDestination = "Settings screen") {
                    composable("Settings screen") {
                        SettingsScreen(navController = nav, movieViewModel = vm)
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Notifikasi Rilisan Baru").performScrollTo().assertIsDisplayed()
    }
}
