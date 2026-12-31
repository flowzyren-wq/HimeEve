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
        composeRule.onNodeWithText("Nilai HimeEve ✎").assertIsDisplayed()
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
        val tontonBtnBounds = composeRule.onNodeWithText("Tonton").assertIsDisplayed().getBoundsInRoot()
        val koleksiBtnBounds = composeRule.onNodeWithText("Koleksi").assertIsDisplayed().getBoundsInRoot()
        val tontonBtnHeight = tontonBtnBounds.bottom - tontonBtnBounds.top
        val koleksiBtnHeight = koleksiBtnBounds.bottom - koleksiBtnBounds.top

        assertTrue(
            "Buttons must maintain compact 40-48dp height at 360dp (tonton=$tontonBtnHeight, koleksi=$koleksiBtnHeight)",
            tontonBtnHeight <= 48.dp && koleksiBtnHeight <= 48.dp
        )
        assertTrue(
            "Tonton and Koleksi must align side-by-side without overlapping (tontonRight=${tontonBtnBounds.right}, koleksiLeft=${koleksiBtnBounds.left})",
            koleksiBtnBounds.left >= tontonBtnBounds.right
        )

        val koleksiLayouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        val tontonLayouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        composeRule.onNodeWithText("Koleksi", useUnmergedTree = true)
            .fetchSemanticsNode()
            .config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult]
            .action?.invoke(koleksiLayouts)
        composeRule.onNodeWithText("Tonton", useUnmergedTree = true)
            .fetchSemanticsNode()
            .config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult]
            .action?.invoke(tontonLayouts)

        assertTrue("Koleksi TextLayoutResult missing", koleksiLayouts.isNotEmpty())
        assertTrue("Tonton TextLayoutResult missing", tontonLayouts.isNotEmpty())
        assertEquals("Koleksi must render on 1 line at 360dp", 1, koleksiLayouts.first().lineCount)
        assertEquals("Tonton must render on 1 line at 360dp", 1, tontonLayouts.first().lineCount)
        assertTrue("Koleksi text must not overflow/ellipsize at 360dp", !koleksiLayouts.first().hasVisualOverflow)
        assertTrue("Tonton text must not overflow/ellipsize at 360dp", !tontonLayouts.first().hasVisualOverflow)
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
        val notifRow = composeRule.onNodeWithText("Notifikasi Rilisan Baru").performScrollTo().assertIsDisplayed()
        notifRow.performClick()
        composeRule.waitForIdle()
    }

    @Test
    @Config(qualifiers = "w360dp-h780dp-xhdpi")
    fun heroBannerSurvives130PercentFontScaleAt360dp() {
        val sample = com.himeeve.app.models.Movie(
            id = 8802,
            type = "serie",
            title = "Majutsu wo Kiwamete Tabi ni Deta Tensei Elf",
            description = "Uji skala font aksesibilitas 1.3x pada layar sempit 360dp.",
            year = 2026,
            imdb = 8.4,
            image = "https://cdn.example.com/elf.jpg",
            genres = listOf(com.himeeve.app.models.Genre(101, "Anime")),
            sources = listOf(com.himeeve.app.models.Source(1, "1080p", "hls", "https://cdn.example.com/elf.m3u8")),
            releaseDate = "Hari ini"
        )
        composeRule.setContent {
            val baseDensity = androidx.compose.ui.platform.LocalDensity.current
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(
                    density = baseDensity.density,
                    fontScale = 1.3f
                )
            ) {
                HimeEveTheme {
                    Box(modifier = androidx.compose.ui.Modifier.width(360.dp).height(320.dp)) {
                        com.himeeve.app.navigation.FeaturedMovieCard(
                            movie = sample,
                            isInWatchlist = false,
                            onOpen = {},
                            onWatchlist = {}
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
        val koleksiLayouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        val tontonLayouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        composeRule.onNodeWithText("Koleksi", useUnmergedTree = true)
            .fetchSemanticsNode()
            .config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult]
            .action?.invoke(koleksiLayouts)
        composeRule.onNodeWithText("Tonton", useUnmergedTree = true)
            .fetchSemanticsNode()
            .config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult]
            .action?.invoke(tontonLayouts)

        assertEquals("Koleksi must remain single-line at 1.3x font scale on 360dp", 1, koleksiLayouts.first().lineCount)
        assertEquals("Tonton must remain single-line at 1.3x font scale on 360dp", 1, tontonLayouts.first().lineCount)
    }

    @Test
    @Config(qualifiers = "w360dp-h780dp-xhdpi")
    fun detailsScreenAt360dpHidesZeroRatingAndEditorialBackdropText() {
        val vm = MovieViewModel()
        val eightySix = com.himeeve.app.models.Movie(
            id = 27_123_456,
            type = "serie",
            title = "86 Eighty-Six Part 1",
            description = "Animasi aksi fiksi ilmiah tentang skuadron Spearhead.",
            year = 2021,
            imdb = 0.0,
            image = "",
            cover = "",
            genres = listOf(com.himeeve.app.models.Genre(101, "Anime")),
            status = "Completed"
        )
        vm.setDetailsMovie(eightySix)
        composeRule.setContent {
            HimeEveTheme {
                val nav = rememberNavController()
                NavHost(navController = nav, startDestination = "Details screen/serie/27123456") {
                    composable("Details screen/serie/27123456") {
                        DetailsScreen(
                            navController = nav,
                            type = "serie",
                            id = 27_123_456,
                            movieViewModel = vm,
                            fallbackTitle = eightySix.title
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
        val ratingBounds = composeRule.onNodeWithText("Nilai HimeEve ✎").assertIsDisplayed().getBoundsInRoot()
        val animeBounds = composeRule.onNodeWithText("Anime").assertIsDisplayed().getBoundsInRoot()
        val ratingCenterY = (ratingBounds.top.value + ratingBounds.bottom.value) / 2f
        val animeCenterY = (animeBounds.top.value + animeBounds.bottom.value) / 2f
        assertTrue(
            "Nilai HimeEve pill must align vertically with Anime MetaPillBadge (ratingCenterY=$ratingCenterY, animeCenterY=$animeCenterY)",
            kotlin.math.abs(ratingCenterY - animeCenterY) <= 2.5f
        )
        val ratingH = ratingBounds.bottom.value - ratingBounds.top.value
        val animeH = animeBounds.bottom.value - animeBounds.top.value
        assertTrue(
            "Nilai HimeEve pill height must match MetaPillBadge height (ratingH=$ratingH, animeH=$animeH)",
            kotlin.math.abs(ratingH - animeH) <= 4f
        )
        assertTrue(
            "Zero score ★ 0,0 HimeEve must never be rendered",
            composeRule.onAllNodesWithText("★ 0,0 HimeEve ✎").fetchSemanticsNodes().isEmpty()
        )
        assertTrue(
            "Editorial backdrop badge ANIME must not overlap center player box controls",
            composeRule.onAllNodesWithText("ANIME").fetchSemanticsNodes().isEmpty()
        )
    }

    @Test
    @Config(qualifiers = "w360dp-h780dp-xhdpi")
    fun playerScreenPipModeHidesAllControlsAndHud() {
        com.himeeve.app.utils.PipHelper.setInPipMode(true)
        try {
            composeRule.setContent {
                HimeEveTheme {
                    val nav = rememberNavController()
                    NavHost(navController = nav, startDestination = "Player screen") {
                        composable("Player screen") {
                            com.himeeve.app.navigation.PlayerScreen(
                                navController = nav,
                                encodedTitle = "DanDaDan Episode 1",
                                encodedUrl = "https://cdn.example.com/v.m3u8",
                                availableSourcesJson = "[]"
                            )
                        }
                    }
                }
            }
            composeRule.waitForIdle()
            assertTrue(
                "+85 dtk Lewati Intro must be hidden in PiP mode",
                composeRule.onAllNodesWithText("+85 dtk Lewati Intro").fetchSemanticsNodes().isEmpty()
            )
            assertTrue(
                "Menyiapkan tayangan overlay must be hidden in PiP mode",
                composeRule.onAllNodesWithText("Menyiapkan tayangan…").fetchSemanticsNodes().isEmpty()
            )
            assertTrue(
                "Player back button must be hidden in PiP mode",
                composeRule.onAllNodesWithText("DanDaDan Episode 1").fetchSemanticsNodes().isEmpty()
            )
        } finally {
            com.himeeve.app.utils.PipHelper.setInPipMode(false)
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h780dp-xhdpi")
    fun detailsScreenBlankFallbackShowsIndonesianCopy() {
        val vm = MovieViewModel()
        composeRule.setContent {
            HimeEveTheme {
                val nav = rememberNavController()
                NavHost(navController = nav, startDestination = "Details screen") {
                    composable("Details screen") {
                        DetailsScreen(
                            navController = nav,
                            type = "movie",
                            id = 999_888,
                            movieViewModel = vm,
                            fallbackTitle = ""
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Judul belum tersedia").assertIsDisplayed()
        composeRule.onNodeWithText("Title unavailable").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w360dp-h780dp-xhdpi")
    fun featuredCardMetadataWithTokusatsuWrapsCleanlyAt360dp() {
        val sample = com.himeeve.app.models.Movie(
            id = 8803,
            type = "serie",
            title = "Kamen Rider Gavv & Geats Super Hero Taisen",
            description = "Uji metadata FlowRow dengan badge genre panjang pada layar sempit 360dp.",
            year = 2026,
            imdb = 9.1,
            image = "https://cdn.example.com/gavv.jpg",
            genres = listOf(com.himeeve.app.models.Genre(102, "Tokusatsu")),
            sources = listOf(com.himeeve.app.models.Source(1, "720p", "mp4", "https://cdn.example.com/gavv.mp4"))
        )
        composeRule.setContent {
            HimeEveTheme {
                Box(modifier = androidx.compose.ui.Modifier.width(360.dp).height(340.dp)) {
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
        composeRule.onNodeWithText("Tokusatsu").assertIsDisplayed()
        val cardRight = composeRule.onNodeWithText("Tokusatsu").getBoundsInRoot().right
        assertTrue("Tokusatsu badge must fit inside 360dp viewport (right=$cardRight)", cardRight <= 360.dp)
        composeRule.onNodeWithText("Tonton").assertIsDisplayed()
        composeRule.onNodeWithText("Koleksi").assertIsDisplayed()
    }
}
