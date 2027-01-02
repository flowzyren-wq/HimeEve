package com.himeeve.app

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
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
        composeRule.onNodeWithText("Pengaturan Aplikasi").performScrollTo().assertIsDisplayed()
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
        composeRule.onAllNodesWithText("Anime").onFirst().assertIsDisplayed()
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
        val ratingBounds = composeRule.onNodeWithText("★ 0,0 HimeEve ✎").assertIsDisplayed().getBoundsInRoot()
        val metaChildren = composeRule.onNodeWithTag("details_meta_row").fetchSemanticsNode().children
        assertTrue("Expected at least 2 metadata pills (★ 0,0 HimeEve + MetaPillBadge)", metaChildren.size >= 2)
        val badgeRect = metaChildren[1].boundsInRoot
        val ratingCenterY = (ratingBounds.top.value + ratingBounds.bottom.value) / 2f
        val animeCenterY = (badgeRect.top + badgeRect.bottom) / 2f / composeRule.density.density
        assertTrue(
            "★ 0,0 HimeEve pill must align vertically with MetaPillBadge (ratingCenterY=$ratingCenterY, animeCenterY=$animeCenterY)",
            kotlin.math.abs(ratingCenterY - animeCenterY) <= 2.5f
        )
        val ratingH = ratingBounds.bottom.value - ratingBounds.top.value
        val animeH = (badgeRect.bottom - badgeRect.top) / composeRule.density.density
        assertTrue(
            "★ 0,0 HimeEve pill height must match MetaPillBadge height (ratingH=$ratingH, animeH=$animeH)",
            kotlin.math.abs(ratingH - animeH) <= 4f
        )
        assertTrue(
            "Wide Tonton Sekarang button must be removed from DetailsScreen",
            composeRule.onAllNodesWithText("Tonton Sekarang").fetchSemanticsNodes().isEmpty()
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

    @Test
    @Config(qualifiers = "w360dp-h780dp-xhdpi")
    fun detailsScreenRatingGenreAndSinopsisShareSameCenterlineAt360dp() {
        val vm = MovieViewModel()
        val sample = com.himeeve.app.models.Movie(
            id = 27_868_601,
            type = "serie",
            title = "86 Eighty-Six Part 1",
            description = "Skuadron Spearhead bertarung di garis depan Republik San Magnolia.",
            year = 0,
            imdb = 0.0,
            image = "https://backapi.oploverz.ac/uploads/posters/86.jpg",
            cover = "https://backapi.oploverz.ac/uploads/posters/86.jpg",
            genres = listOf(
                com.himeeve.app.models.Genre(101, "Anime"),
                com.himeeve.app.models.Genre(201, "Action"),
                com.himeeve.app.models.Genre(202, "Drama")
            ),
            status = "Completed"
        )
        vm.setDetailsMovie(sample)
        composeRule.setContent {
            HimeEveTheme {
                val nav = rememberNavController()
                NavHost(navController = nav, startDestination = "Details screen/serie/27868601") {
                    composable("Details screen/serie/27868601") {
                        DetailsScreen(
                            navController = nav,
                            type = "serie",
                            id = 27_868_601,
                            movieViewModel = vm,
                            fallbackTitle = sample.title
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
        val ratingBounds = composeRule.onNodeWithText("★ 0,0 HimeEve ✎").assertIsDisplayed().getBoundsInRoot()
        val sinopsisBounds = composeRule.onNodeWithText("Sinopsis").assertIsDisplayed().getBoundsInRoot()
        val metaChildren = composeRule.onNodeWithTag("details_meta_row").fetchSemanticsNode().children
        assertTrue("Expected at least 2 metadata pills (Nilai HimeEve + Genre)", metaChildren.size >= 2)
        val genreChipRect = metaChildren[1].boundsInRoot

        val ratingCenter = (ratingBounds.top.value + ratingBounds.bottom.value) / 2f
        val genreCenter = (genreChipRect.top + genreChipRect.bottom) / 2f / composeRule.density.density
        val sinopsisCenter = (sinopsisBounds.top.value + sinopsisBounds.bottom.value) / 2f

        val diffRatingGenre = kotlin.math.abs(ratingCenter - genreCenter)
        val diffRatingSinopsis = kotlin.math.abs(ratingCenter - sinopsisCenter)
        assertTrue(
            "Nilai HimeEve and Genre chip must align on same centerline (diff=$diffRatingGenre dp)",
            diffRatingGenre <= 2.5f
        )
        assertTrue(
            "Nilai HimeEve and Sinopsis must align on same centerline (diff=$diffRatingSinopsis dp)",
            diffRatingSinopsis <= 2.5f
        )
    }

    @Test
    fun filterAndEnrichValidMediaRejectsEmptyPostersJunkAndDeadStreams() = kotlinx.coroutines.runBlocking {
        val good = com.himeeve.app.models.Movie(
            id = 18_100_001,
            type = "movie",
            title = "Troy",
            image = "https://images.metahub.space/poster/medium/tt0332452/img",
            sources = listOf(com.himeeve.app.models.Source(1, "HD", "m3u8", "https://cdn.example.com/troy.m3u8")),
            hasPlayableStream = true
        )
        val emptyPoster = com.himeeve.app.models.Movie(
            id = 18_100_002,
            type = "movie",
            title = "Unknown Unlisted Film XYZ 9981",
            image = "",
            cover = "",
            sources = listOf(com.himeeve.app.models.Source(1, "HD", "mp4", "https://cdn.example.com/x.mp4")),
            hasPlayableStream = true
        )
        val dmSpam1 = com.himeeve.app.models.Movie(
            id = 23_100_001,
            type = "movie",
            title = "Eighty thousand 1 to 10",
            image = "https://s2.dmcdn.net/v/VChOK1e8nK4iYTEUX/x720",
            sources = listOf(com.himeeve.app.models.Source(1, "HD", "m3u8", "https://vod.dmcdn.net/1.m3u8")),
            hasPlayableStream = true
        )
        val dmSpam2 = com.himeeve.app.models.Movie(
            id = 23_100_002,
            type = "movie",
            title = "The Eighties Hustle Complete",
            image = "https://s2.dmcdn.net/v/i2NFE1hB7daqjeNv6/x720",
            sources = listOf(com.himeeve.app.models.Source(1, "HD", "m3u8", "https://vod.dmcdn.net/2.m3u8")),
            hasPlayableStream = true
        )
        val deadStream = com.himeeve.app.models.Movie(
            id = 18_100_003,
            type = "movie",
            title = "Dead Stream Film",
            image = "https://cdn.example.com/dead.jpg",
            sources = emptyList(),
            hasPlayableStream = false
        )

        val gated = com.himeeve.app.repository.MovieRepository.filterAndEnrichValidMedia(
            listOf(good, emptyPoster, dmSpam1, dmSpam2, deadStream),
            resolveMissingPosters = false
        )
        assertEquals(1, gated.size)
        assertEquals("Troy", gated.first().title)
        assertTrue(gated.all { it.image.startsWith("http") && it.hasPlayableStream })
    }

    @Test
    @Config(qualifiers = "w360dp-h780dp-xhdpi")
    fun brokenPosterIdsHidesFailedCardsAndNeverShowsEditorialFallbackInSearch() {
        val vm = MovieViewModel()
        vm.markPosterBroken("movie", 18_100_999)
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
        assertTrue(
            "brokenPosterIds must contain marked item",
            "movie_18100999" in vm.state.brokenPosterIds
        )
        assertTrue(
            "EditorialPosterFallback must never render in SearchScreen",
            composeRule.onAllNodesWithText("FILM · 2026").fetchSemanticsNodes().isEmpty()
        )
    }

    @Test
    @Config(qualifiers = "w360dp-h780dp-xhdpi")
    fun detailsScreenRekomendasiSerupaNeverRendersEmptyPosterOrVietsubSpam() {
        val vm = MovieViewModel()
        val mainMovie = com.himeeve.app.models.Movie(
            id = 27_100_001,
            type = "movie",
            title = "Kimi no Na wa.",
            image = "https://image.tmdb.org/t/p/w500/q719jXXEzOoYaps6babgKnONONX.jpg",
            cover = "https://image.tmdb.org/t/p/w500/q719jXXEzOoYaps6babgKnONONX.jpg",
            genres = listOf(com.himeeve.app.models.Genre(103, "Film")),
            hasPlayableStream = true
        )
        val emptyPosterRec = com.himeeve.app.models.Movie(
            id = 27_100_002,
            type = "movie",
            title = "Poster Kosong Movie",
            image = "",
            cover = "",
            genres = listOf(com.himeeve.app.models.Genre(103, "Film")),
            hasPlayableStream = true
        )
        val vietsubSpamRec = com.himeeve.app.models.Movie(
            id = 27_100_003,
            type = "movie",
            title = "Kamen Rider Drive [Tập 48-48 - VIETSUB] - Tokuvn.Com",
            image = "https://image.tmdb.org/t/p/w500/dummy.jpg",
            cover = "https://image.tmdb.org/t/p/w500/dummy.jpg",
            genres = listOf(com.himeeve.app.models.Genre(102, "Tokusatsu")),
            hasPlayableStream = true
        )
        val dupKamenRec = com.himeeve.app.models.Movie(
            id = 27_100_004,
            type = "movie",
            title = "Kamen Rider  Kamen Rider   Power Rangers",
            image = "https://image.tmdb.org/t/p/w500/dummy2.jpg",
            cover = "https://image.tmdb.org/t/p/w500/dummy2.jpg",
            genres = listOf(com.himeeve.app.models.Genre(102, "Tokusatsu")),
            hasPlayableStream = true
        )
        val validRec = com.himeeve.app.models.Movie(
            id = 27_100_005,
            type = "movie",
            title = "Godzilla vs. Kong (2021)",
            image = "https://image.tmdb.org/t/p/w500/pgqgaUx1cJb5oZQQ5v0tNARCeBp.jpg",
            cover = "https://image.tmdb.org/t/p/w500/pgqgaUx1cJb5oZQQ5v0tNARCeBp.jpg",
            genres = listOf(com.himeeve.app.models.Genre(103, "Film")),
            hasPlayableStream = true
        )
        val appContext = org.robolectric.RuntimeEnvironment.getApplication()
        val testBmp = android.graphics.Bitmap.createBitmap(16, 16, android.graphics.Bitmap.Config.ARGB_8888)
        val memCache = coil.Coil.imageLoader(appContext).memoryCache
        listOf(mainMovie.image, validRec.image).forEach { u ->
            listOf(false, true).forEach { backdrop ->
                memCache?.set(
                    coil.memory.MemoryCache.Key(com.himeeve.app.utils.PosterPreloader.memoryCacheKey(u, backdrop)),
                    coil.memory.MemoryCache.Value(testBmp)
                )
            }
        }
        vm.setDetailsMovie(mainMovie)
        vm.setMoviesForTest(listOf(mainMovie, emptyPosterRec, vietsubSpamRec, dupKamenRec, validRec))
        composeRule.setContent {
            HimeEveTheme {
                val nav = rememberNavController()
                NavHost(navController = nav, startDestination = "Details screen/movie/27100001") {
                    composable("Details screen/movie/27100001") {
                        DetailsScreen(
                            navController = nav,
                            type = "movie",
                            id = 27_100_001,
                            movieViewModel = vm,
                            fallbackTitle = mainMovie.title
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
        assertTrue(
            "Empty poster recommendation must never render",
            composeRule.onAllNodesWithText("Poster Kosong Movie").fetchSemanticsNodes().isEmpty()
        )
        assertTrue(
            "VIETSUB / Tokuvn.Com spam must never render",
            composeRule.onAllNodesWithText("Kamen Rider Drive [Tập 48-48 - VIETSUB] - Tokuvn.Com").fetchSemanticsNodes().isEmpty()
        )
        assertTrue(
            "Duplicate Kamen Rider spam must never render",
            composeRule.onAllNodesWithText("Kamen Rider  Kamen Rider   Power Rangers").fetchSemanticsNodes().isEmpty()
        )
        composeRule.onNodeWithTag("details_lazy_column").performScrollToNode(hasText("Rekomendasi Serupa"))
        composeRule.onNodeWithText("Rekomendasi Serupa").assertIsDisplayed()
        composeRule.onNodeWithTag("details_lazy_column").performScrollToNode(hasText("Godzilla vs. Kong (2021)"))
        composeRule.onNodeWithText("Godzilla vs. Kong (2021)").assertExists()
    }

    @Test
    @Config(qualifiers = "w360dp-h780dp-xhdpi")
    fun profileScreenDoesNotDuplicateKoleksiSaya() {
        val vm = MovieViewModel()
        composeRule.setContent {
            HimeEveTheme {
                val nav = rememberNavController()
                NavHost(navController = nav, startDestination = "Profile screen") {
                    composable("Profile screen") {
                        ProfileScreen(navController = nav, movieViewModel = vm)
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Koleksi Saya").assertDoesNotExist()
        composeRule.onNodeWithText("Member HimeEve").assertDoesNotExist()
        composeRule.onNodeWithText("Admin").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Edit Profil").assertDoesNotExist()
        composeRule.onNodeWithTag("profile_banner_header").assertIsDisplayed()
        composeRule.onNodeWithText("0 Judul Ditonton • 0 Koleksi").assertIsDisplayed()
        composeRule.onNodeWithText("Masuk / Daftar").assertIsDisplayed()
        composeRule.onNodeWithText("Ditonton").assertIsDisplayed()
        composeRule.onNodeWithText("Koleksi").assertIsDisplayed()
        composeRule.onNodeWithText("Unduhan").assertIsDisplayed()
        composeRule.onNodeWithText("Riwayat Tontonan").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Unduhan Saya").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Notifikasi & Rilisan").assertDoesNotExist()
        composeRule.onNodeWithText("Preferensi Player").assertDoesNotExist()
        composeRule.onNodeWithText("Bersihkan Cache").assertDoesNotExist()
        composeRule.onNodeWithText("Toko Border").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Jadwal Rilis").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Statistik Nonton").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Pengaturan Aplikasi").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Pengingat Episode").performScrollTo().assertIsDisplayed()

        // Verify Toko Border full Shop UI (LokLok x Discord Shop + Crystal ND)
        composeRule.onNodeWithText("Toko Border").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shop_crystal_balance_pill").assertIsDisplayed()
        composeRule.onNodeWithText("Sakura Spirit").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Crimson Phoenix").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Legend").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Crimson Phoenix").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w360dp-h780dp-xhdpi")
    fun profileScreenEditProfileSavesNameBioAndPresetAvatarToDataStore() {
        val vm = MovieViewModel()
        val appContext = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        composeRule.setContent {
            HimeEveTheme {
                val nav = rememberNavController()
                NavHost(navController = nav, startDestination = "Profile screen") {
                    composable("Profile screen") {
                        ProfileScreen(navController = nav, movieViewModel = vm)
                    }
                }
            }
        }
        composeRule.waitForIdle()

        // Open Edit Profile ModalBottomSheet by tapping the avatar
        composeRule.onNodeWithTag("profile_avatar_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Edit Profil").assertIsDisplayed()
        composeRule.onNodeWithText("Ubah Banner").assertIsDisplayed()
        composeRule.onNodeWithText("Pilih dari Galeri").assertIsDisplayed()
        composeRule.onNodeWithText("Avatar Karakter").assertIsDisplayed()

        // Select built-in preset avatar, update display name and bio, then save
        composeRule.onNodeWithTag("preset_avatar_kitsune")
            .performScrollTo()
            .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        composeRule.onNodeWithTag("edit_profile_name_input").performScrollTo().performTextReplacement("Sakura Chan")
        composeRule.onNodeWithTag("edit_profile_bio_input").performScrollTo().performTextReplacement("Pecinta anime fantasy & mecha")
        composeRule.onNodeWithTag("edit_profile_save_button")
            .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        composeRule.waitUntil(timeoutMillis = 8_000L) {
            Thread.sleep(50)
            composeRule.onAllNodesWithText("Edit Profil").fetchSemanticsNodes().isEmpty()
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Sakura Chan").assertIsDisplayed()
        composeRule.onNodeWithText("Pecinta anime fantasy & mecha").assertIsDisplayed()

        val snapshot = com.himeeve.app.utils.HimeEvePreferences.getSnapshotBlocking(appContext)
        assertEquals("Sakura Chan", snapshot.profileDisplayName)
        assertEquals("Pecinta anime fantasy & mecha", snapshot.profileBio)
        assertEquals("preset", snapshot.profileAvatarType)
        assertEquals("kitsune", snapshot.profileAvatarValue)
    }

    @Test
    fun profileAvatarStorageCopiesUriToPermanentFile() = kotlinx.coroutines.runBlocking {
        val appContext = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val sourceFile = java.io.File(appContext.cacheDir, "picked_sample.jpg").apply {
            writeBytes(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 1, 2, 3, 4))
        }
        val uri = android.net.Uri.fromFile(sourceFile)
        val result = com.himeeve.app.utils.ProfileAvatarStorage.saveAvatarFromUri(appContext, uri)
        assertTrue("Expected saveAvatarFromUri to succeed", result.isSuccess)
        val savedFile = com.himeeve.app.utils.ProfileAvatarStorage.getAvatarFile(appContext)
        assertTrue("Permanent avatar file must exist", savedFile.exists())
        assertTrue("Permanent avatar path must end with avatars/profile_avatar.jpg", savedFile.absolutePath.endsWith("avatars/profile_avatar.jpg"))
        assertEquals(8L, savedFile.length())

        val bannerResult = com.himeeve.app.utils.ProfileAvatarStorage.saveBanner(appContext, uri)
        assertTrue("Expected saveBanner to succeed", bannerResult.isSuccess)
        val savedBanner = com.himeeve.app.utils.ProfileAvatarStorage.getBannerFile(appContext)
        assertTrue("Permanent banner file must exist", savedBanner.exists())
        assertTrue("Permanent banner path must end with avatars/profile_banner.jpg", savedBanner.absolutePath.endsWith("avatars/profile_banner.jpg"))
        assertEquals(8L, savedBanner.length())
    }

    @Test
    fun homeScreenNavbarCategoryTabsActuallyFilterContent() {
        val vm = MovieViewModel()
        val animeTitle = "Frieren Beyond Journey Test"
        val donghuaTitle = "Soul Land Donghua Test"
        val filmTitle = "Interstellar Cinema Test"
        val tokuTitle = "Kamen Rider Gavv Test"

        val animeMovie = com.himeeve.app.models.Movie(
            id = 910_001,
            type = "serie",
            title = animeTitle,
            description = "Anime fantasy test entry",
            year = 2026,
            imdb = 9.1,
            image = "https://cdn.example.com/frieren.jpg",
            genres = listOf(com.himeeve.app.models.Genre(101, "Anime")),
            sources = listOf(com.himeeve.app.models.Source(1, "1080p", "hls", "https://cdn.example.com/frieren.m3u8")),
            episodeCount = 12,
            hasPlayableStream = true
        )
        val donghuaMovie = com.himeeve.app.models.Movie(
            id = 910_004,
            type = "serie",
            title = donghuaTitle,
            description = "Donghua 3D fantasy test entry",
            year = 2026,
            imdb = 8.9,
            image = "https://cdn.example.com/soulland.jpg",
            genres = listOf(com.himeeve.app.models.Genre(104, "Donghua")),
            sources = listOf(com.himeeve.app.models.Source(4, "1080p", "hls", "https://cdn.example.com/soulland.m3u8")),
            episodeCount = 24,
            hasPlayableStream = true
        )
        val filmMovie = com.himeeve.app.models.Movie(
            id = 910_002,
            type = "movie",
            title = filmTitle,
            description = "Feature film test entry",
            year = 2025,
            imdb = 8.7,
            image = "https://cdn.example.com/interstellar.jpg",
            genres = listOf(com.himeeve.app.models.Genre(103, "Film")),
            sources = listOf(com.himeeve.app.models.Source(2, "1080p", "mp4", "https://cdn.example.com/interstellar.mp4")),
            hasPlayableStream = true
        )
        val tokuMovie = com.himeeve.app.models.Movie(
            id = 910_003,
            type = "serie",
            title = tokuTitle,
            description = "Tokusatsu hero test entry",
            year = 2026,
            imdb = 8.5,
            image = "https://cdn.example.com/gavv.jpg",
            genres = listOf(com.himeeve.app.models.Genre(102, "Tokusatsu")),
            sources = listOf(com.himeeve.app.models.Source(3, "720p", "hls", "https://cdn.example.com/gavv.m3u8")),
            episodeCount = 8,
            hasPlayableStream = true
        )

        val appContext = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val testBmp = android.graphics.Bitmap.createBitmap(16, 16, android.graphics.Bitmap.Config.ARGB_8888)
        val memCache = coil.Coil.imageLoader(appContext).memoryCache
        listOf(animeMovie, donghuaMovie, filmMovie, tokuMovie).forEach { m ->
            val u = m.image
            listOf(false, true).forEach { backdrop ->
                memCache?.set(
                    coil.memory.MemoryCache.Key(com.himeeve.app.utils.PosterPreloader.memoryCacheKey(u, backdrop)),
                    coil.memory.MemoryCache.Value(testBmp)
                )
            }
        }

        vm.seedCatalogForTesting(
            movies = listOf(animeMovie, donghuaMovie, filmMovie, tokuMovie),
            latestReleases = listOf(animeMovie, donghuaMovie, filmMovie, tokuMovie)
        )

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

        // 1. Default: Semua (category 0) contains all 4 items in StateFlow
        assertEquals(0, vm.selectedCategory.value)
        assertEquals(setOf(animeTitle, donghuaTitle, filmTitle, tokuTitle), vm.homeUiState.value.movies.map { it.title }.toSet())

        // 2. Click Anime chip -> StateFlow & rendered HomeScreen MUST only contain Anime
        composeRule.onNodeWithTag("home_cat_101").performClick()
        composeRule.waitForIdle()
        assertEquals(101, vm.selectedCategory.value)
        assertEquals(listOf(animeTitle), vm.homeUiState.value.movies.map { it.title })
        assertTrue(
            "Anime title must be rendered when Anime tab is selected",
            composeRule.onAllNodesWithText(animeTitle).fetchSemanticsNodes().isNotEmpty()
        )
        assertTrue(
            "Donghua title must NOT be rendered when Anime tab is selected",
            composeRule.onAllNodesWithText(donghuaTitle).fetchSemanticsNodes().isEmpty()
        )
        assertTrue(
            "Film title must NOT be rendered when Anime tab is selected",
            composeRule.onAllNodesWithText(filmTitle).fetchSemanticsNodes().isEmpty()
        )
        assertTrue(
            "Tokusatsu title must NOT be rendered when Anime tab is selected",
            composeRule.onAllNodesWithText(tokuTitle).fetchSemanticsNodes().isEmpty()
        )

        // 2b. Click Donghua chip -> StateFlow & rendered HomeScreen MUST only contain Donghua
        composeRule.onNodeWithTag("home_cat_104").performClick()
        composeRule.waitForIdle()
        assertEquals(104, vm.selectedCategory.value)
        assertEquals(listOf(donghuaTitle), vm.homeUiState.value.movies.map { it.title })
        assertTrue(
            "Donghua title must be rendered when Donghua tab is selected",
            composeRule.onAllNodesWithText(donghuaTitle).fetchSemanticsNodes().isNotEmpty()
        )
        assertTrue(
            "Anime title must NOT be rendered when Donghua tab is selected",
            composeRule.onAllNodesWithText(animeTitle).fetchSemanticsNodes().isEmpty()
        )

        // 3. Click Film chip -> StateFlow & rendered HomeScreen MUST only contain Film
        composeRule.onNodeWithTag("home_cat_103").performClick()
        composeRule.waitForIdle()
        assertEquals(103, vm.selectedCategory.value)
        assertEquals(listOf(filmTitle), vm.homeUiState.value.movies.map { it.title })
        assertTrue(
            "Film title must be rendered when Film tab is selected",
            composeRule.onAllNodesWithText(filmTitle).fetchSemanticsNodes().isNotEmpty()
        )
        assertTrue(
            "Anime title must NOT be rendered when Film tab is selected",
            composeRule.onAllNodesWithText(animeTitle).fetchSemanticsNodes().isEmpty()
        )
        assertTrue(
            "Tokusatsu title must NOT be rendered when Film tab is selected",
            composeRule.onAllNodesWithText(tokuTitle).fetchSemanticsNodes().isEmpty()
        )

        // 4. Click Tokusatsu chip -> StateFlow & rendered HomeScreen MUST only contain Tokusatsu
        composeRule.onNodeWithTag("home_cat_102").performClick()
        composeRule.waitForIdle()
        assertEquals(102, vm.selectedCategory.value)
        assertEquals(listOf(tokuTitle), vm.homeUiState.value.movies.map { it.title })
        assertTrue(
            "Tokusatsu title must be rendered when Tokusatsu tab is selected",
            composeRule.onAllNodesWithText(tokuTitle).fetchSemanticsNodes().isNotEmpty()
        )
        assertTrue(
            "Anime title must NOT be rendered when Tokusatsu tab is selected",
            composeRule.onAllNodesWithText(animeTitle).fetchSemanticsNodes().isEmpty()
        )
        assertTrue(
            "Film title must NOT be rendered when Tokusatsu tab is selected",
            composeRule.onAllNodesWithText(filmTitle).fetchSemanticsNodes().isEmpty()
        )

        // 5. Return to Semua & toggle Serial -> updates selectedType StateFlow and excludes non-episodic movie
        composeRule.onNodeWithTag("home_cat_0").performClick()
        composeRule.waitForIdle()
        assertEquals(0, vm.selectedCategory.value)
        assertEquals(4, vm.homeUiState.value.movies.size)

        composeRule.onNodeWithTag("home_type_SERIES").performClick()
        composeRule.waitForIdle()
        assertEquals(com.himeeve.app.models.ContentType.SERIES, vm.selectedType.value)
        assertTrue(
            "Serial toggle must exclude standalone non-episodic Film title",
            vm.homeUiState.value.movies.none { it.title == filmTitle }
        )
        assertTrue(
            "Serial toggle must retain episodic Anime, Donghua, & Tokusatsu titles",
            vm.homeUiState.value.movies.map { it.title }.containsAll(listOf(animeTitle, donghuaTitle, tokuTitle))
        )
    }
}
