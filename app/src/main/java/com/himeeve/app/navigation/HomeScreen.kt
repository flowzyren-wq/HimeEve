package com.himeeve.app.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlin.math.abs
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import com.himeeve.app.ui.components.AppText as Text
import com.himeeve.app.ui.components.AnimatedCounterText
import com.himeeve.app.ui.components.ShimmerPosterRow
import com.himeeve.app.ui.components.bounceClick
import com.himeeve.app.ui.components.himeEveSharedPoster
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.himeeve.app.ui.components.ExpressiveFilterPill
import com.himeeve.app.ui.components.himeEveBouncySpring
import com.himeeve.app.ui.components.performExpressiveTick
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.palette.graphics.Palette
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.himeeve.app.R
import com.himeeve.app.models.ContentType
import com.himeeve.app.models.FilterType
import com.himeeve.app.models.Genre
import com.himeeve.app.models.Movie
import androidx.compose.ui.platform.testTag
import com.himeeve.app.models.effectiveReleaseTimestampMs
import com.himeeve.app.models.isAllowedCatalogueItem
import com.himeeve.app.models.isEligibleForRilisBaru
import com.himeeve.app.models.isStrictNewRelease
import com.himeeve.app.ui.theme.HimeEveAccent
import com.himeeve.app.ui.theme.HimeEveAccentSoft
import com.himeeve.app.ui.theme.HimeEveBackground
import com.himeeve.app.ui.theme.HimeEveInk
import com.himeeve.app.ui.theme.HimeEveLine
import com.himeeve.app.ui.theme.HimeEveMuted
import com.himeeve.app.ui.theme.HimeEveRating
import com.himeeve.app.ui.theme.HimeEveSurface
import com.himeeve.app.ui.theme.HimeEveSurfaceSoft
import com.himeeve.app.viewModel.MovieViewModel
import com.himeeve.app.utils.RecommendationEngine

@OptIn(ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun homescreen(
    navController: NavController,
    movieViewModel: MovieViewModel
) {
    val context = LocalContext.current
    val uiState by movieViewModel.homeUiState.collectAsState()
    val activeCategory by movieViewModel.selectedCategory.collectAsState()
    val activeType by movieViewModel.selectedType.collectAsState()
    val state = uiState
    val effectiveTypeFilter: ContentType? = if (activeCategory == 0 && activeType == ContentType.MOVIES) null else activeType
    var showFilters by remember { mutableStateOf(false) }
    var showScheduleSheet by remember { mutableStateOf(false) }
    var pendingFilterType by remember(state.filterType) { mutableStateOf(state.filterType) }
    var pendingGenreId by remember(activeCategory) { mutableIntStateOf(activeCategory) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        movieViewModel.loadWatchlist(context)
        movieViewModel.loadLastWatched(context)
        movieViewModel.refreshInboxUnreadCount(context)
    }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    var visibleGridCount by remember(activeType, activeCategory, state.filterType) {
        mutableIntStateOf(16)
    }

    val brokenPosterKeys = remember { androidx.compose.runtime.mutableStateMapOf<String, Boolean>() }
    val distinctMovies = remember(state.movies, state.brokenPosterIds, brokenPosterKeys.size, activeCategory, activeType) {
        val seenKeys = mutableSetOf<String>()
        val seenTitles = mutableSetOf<String>()
        state.movies.filter {
            val key = "${it.type}_${it.id}"
            it.isAllowedCatalogueItem() &&
                MovieViewModel.matchesCategory(it, activeCategory, effectiveTypeFilter) &&
                (it.image.isNotBlank() || it.cover.isNotBlank()) &&
                brokenPosterKeys[key] != true &&
                key !in state.brokenPosterIds
        }.filter { item ->
            val key = "${item.type}_${item.id}"
            val normTitle = item.title.trim().lowercase()
            seenKeys.add(key) && (normTitle.isBlank() || seenTitles.add(normTitle))
        }
    }
    val freshMovies = remember(state.latestReleases, distinctMovies, state.brokenPosterIds, brokenPosterKeys.size, activeCategory, activeType) {
        val nowMs = System.currentTimeMillis()
        val combined = (state.latestReleases + distinctMovies)
            .filter {
                val key = "${it.type}_${it.id}"
                it.isAllowedCatalogueItem() &&
                    MovieViewModel.matchesCategory(it, activeCategory, effectiveTypeFilter) &&
                    (it.image.isNotBlank() || it.cover.isNotBlank()) &&
                    brokenPosterKeys[key] != true &&
                    key !in state.brokenPosterIds &&
                    it.isEligibleForRilisBaru(nowMs)
            }
            .distinctBy { "${it.type}_${it.id}" }
        combined
            .sortedByDescending { it.effectiveReleaseTimestampMs(nowMs) }
            .take(12)
    }
    val featuredPicks = remember(distinctMovies) {
        val withOfficialPoster = distinctMovies.filter {
            !com.himeeve.app.utils.PosterArtworkResolver.isLowQualityVideoThumbnail(it.image.ifBlank { it.cover })
        }
        val playable = distinctMovies.filter {
            it.sources.isNotEmpty() || it.id in 900_000..999_999 || it.id >= 5_000_000
        }
        (withOfficialPoster + playable + distinctMovies)
            .distinctBy { "${it.type}_${it.id}" }
            .take(6)
    }
    val pagerState = rememberPagerState(pageCount = { featuredPicks.size.coerceAtLeast(1) })
    LaunchedEffect(pagerState, featuredPicks.size) {
        if (featuredPicks.size > 1) {
            while (true) {
                kotlinx.coroutines.delay(5_000L)
                if (!pagerState.isScrollInProgress) {
                    val nextPage = (pagerState.currentPage + 1) % featuredPicks.size
                    runCatching { pagerState.animateScrollToPage(nextPage) }
                }
            }
        }
    }

    val top10Ranking = remember(distinctMovies) {
        distinctMovies
            .sortedWith(
                compareByDescending<Movie> { it.imdb }
                    .thenByDescending { it.year }
            )
            .take(10)
    }

    val recommendationCandidates = remember(
        state.recommendationPool,
        distinctMovies,
        state.watchlistMovies,
        state.searchResults,
        activeCategory,
        activeType
    ) {
        (state.recommendationPool + distinctMovies + state.watchlistMovies + state.searchResults.map { it.toMovie() })
            .filter {
                it.isAllowedCatalogueItem() &&
                    MovieViewModel.matchesCategory(it, activeCategory, effectiveTypeFilter)
            }
            .distinctBy { "${it.type}_${it.id}" }
    }
    val recommendedMovies = remember(state.lastWatchedMovie, recommendationCandidates) {
        RecommendationEngine.recommend(
            lastWatched = state.lastWatchedMovie,
            candidates = recommendationCandidates,
            limit = 12
        )
    }

    val heroPaletteColors = remember { mutableStateMapOf<String, Color>() }

    val animeSection = remember(distinctMovies, activeCategory) {
        if (activeCategory != 0 && activeCategory != 101) emptyList()
        else distinctMovies.filter { MovieViewModel.matchesCategory(it, 101) }.take(12)
    }
    val donghuaSection = remember(distinctMovies, activeCategory) {
        if (activeCategory != 0 && activeCategory != 104) emptyList()
        else distinctMovies.filter { MovieViewModel.matchesCategory(it, 104) }.take(12)
    }
    val filmSection = remember(distinctMovies, activeCategory) {
        if (activeCategory != 0 && activeCategory != 103) emptyList()
        else distinctMovies.filter { MovieViewModel.matchesCategory(it, 103) }.take(12)
    }
    val tokusatsuSection = remember(distinctMovies, activeCategory) {
        if (activeCategory != 0 && activeCategory != 102) emptyList()
        else distinctMovies.filter { MovieViewModel.matchesCategory(it, 102) }.take(12)
    }

    val topRated = remember(distinctMovies) {
        distinctMovies.filter { it.imdb in 7.0..9.9 }
            .sortedByDescending { it.imdb }
            .take(12)
    }
    val primaryCategoryIds = remember { setOf(101, 102, 103, 104) }
    val genreRows = remember(distinctMovies, state.genres, activeCategory) {
        if (activeCategory != 0) emptyList()
        else state.genres
            .filter { it.id !in primaryCategoryIds }
            .mapNotNull { genre ->
                val matching = distinctMovies.filter { item -> item.genres.any { it.id == genre.id } }
                if (matching.size >= 3) genre to matching.take(12) else null
            }
            .take(3)
    }

    var lastBackPressedAtMs by remember { mutableStateOf(0L) }
    var isPullRefreshing by remember { mutableStateOf(false) }
    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) isPullRefreshing = false
    }

    androidx.activity.compose.BackHandler(enabled = true) {
        if (state.selectedGenreId != 0 || state.filterType != FilterType.DEFAULT || state.contentType != ContentType.MOVIES) {
            movieViewModel.onCatalogFiltersChanged(FilterType.DEFAULT, 0)
            movieViewModel.onContentTypeChanged(ContentType.MOVIES)
        } else {
            val now = android.os.SystemClock.elapsedRealtime()
            if (now - lastBackPressedAtMs < 2_000L) {
                (context as? android.app.Activity)?.finish()
            } else {
                lastBackPressedAtMs = now
                android.widget.Toast.makeText(
                    context,
                    "Tekan sekali lagi untuk keluar",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    var isHeaderScrolled by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = HimeEveBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            HomeHeader(
                inboxUnreadCount = state.inboxUnreadCount,
                isScrolled = isHeaderScrolled,
                onOpenInbox = { navController.navigate("Inbox screen") },
                onOpenSearch = { navController.navigate("Search screen") }
            )
        }
    ) { innerPadding ->
        val pullRefreshState = androidx.compose.material3.pulltorefresh.rememberPullToRefreshState()
        androidx.compose.material3.pulltorefresh.PullToRefreshBox(
            isRefreshing = isPullRefreshing,
            onRefresh = {
                isPullRefreshing = true
                movieViewModel.retryCatalog()
            },
            state = pullRefreshState,
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            indicator = {
                androidx.compose.material3.pulltorefresh.PullToRefreshDefaults.Indicator(
                    state = pullRefreshState,
                    isRefreshing = isPullRefreshing,
                    containerColor = Color.White,
                    color = HimeEveAccent,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
        ) {
        AnimatedContent(
            targetState = Triple(activeType, activeCategory, state.filterType),
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
            label = "home-category-crossfade",
            modifier = Modifier.fillMaxSize()
        ) { (_, panelCategory, _) ->
            val isCategoryGridMode = panelCategory in setOf(101, 102, 103, 104)
            val tabListState = rememberLazyListState()
            val scrolledNow by remember {
                derivedStateOf { tabListState.firstVisibleItemIndex > 0 || tabListState.firstVisibleItemScrollOffset > 20 }
            }
            LaunchedEffect(scrolledNow) { isHeaderScrolled = scrolledNow }
            LazyColumn(
                state = tabListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 6.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
            item(key = "top_controls_strip") {
                val quickCats = remember { listOf(0 to "Semua", 101 to "Anime", 104 to "Donghua", 103 to "Film", 102 to "Tokusatsu") }
                val navHaptic = LocalHapticFeedback.current
                val density = LocalDensity.current
                val catItemMetrics = remember { mutableStateMapOf<Int, Pair<Float, Float>>() }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item(key = "compact_type_pill") {
                        Surface(
                            color = HimeEveSurface,
                            shape = RoundedCornerShape(50),
                            border = androidx.compose.foundation.BorderStroke(1.dp, HimeEveLine.copy(alpha = 0.72f))
                        ) {
                            Row(
                                modifier = Modifier.padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                listOf(ContentType.MOVIES to "Film", ContentType.SERIES to "Serial").forEach { (type, label) ->
                                    val selected = activeType == type
                                    val pillScale by animateFloatAsState(
                                        targetValue = if (selected) 1.03f else 1f,
                                        animationSpec = himeEveBouncySpring(),
                                        label = "type-pill-scale"
                                    )
                                    val pillBg by animateColorAsState(
                                        targetValue = if (selected) HimeEveAccent else Color.Transparent,
                                        animationSpec = himeEveBouncySpring(),
                                        label = "type-pill-bg"
                                    )
                                    Surface(
                                        onClick = {
                                            navHaptic.performExpressiveTick()
                                            movieViewModel.onContentTypeChanged(type)
                                        },
                                        shape = RoundedCornerShape(50),
                                        color = pillBg,
                                        modifier = Modifier
                                            .testTag("home_type_${type.name}")
                                            .graphicsLayer { scaleX = pillScale; scaleY = pillScale }
                                    ) {
                                        Text(
                                            label,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else HimeEveMuted,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "quick_cats_sliding_track") {
                        val activeMetric = if (state.filterType != FilterType.BY_IMDB) catItemMetrics[activeCategory] else null
                        val targetOffsetDp = activeMetric?.let { with(density) { it.first.toDp() } } ?: 0.dp
                        val targetWidthDp = activeMetric?.let { with(density) { it.second.toDp() } } ?: 0.dp
                        val pillOffset by animateDpAsState(
                            targetValue = targetOffsetDp,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
                            label = "home-cat-sliding-x"
                        )
                        val pillWidth by animateDpAsState(
                            targetValue = targetWidthDp,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
                            label = "home-cat-sliding-w"
                        )
                        Surface(
                            color = HimeEveSurface,
                            shape = RoundedCornerShape(50),
                            border = androidx.compose.foundation.BorderStroke(1.dp, HimeEveLine.copy(alpha = 0.72f))
                        ) {
                            Box(modifier = Modifier.padding(3.dp)) {
                                if (activeMetric != null && pillWidth > 0.dp) {
                                    Box(
                                        modifier = Modifier
                                            .offset(x = pillOffset)
                                            .width(pillWidth)
                                            .height(34.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(HimeEveAccent)
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    quickCats.forEach { (gid, label) ->
                                        val isSelected = activeCategory == gid && state.filterType != FilterType.BY_IMDB
                                        val labelColor by animateColorAsState(
                                            targetValue = if (isSelected) Color.White else HimeEveMuted,
                                            animationSpec = tween(180),
                                            label = "cat-label-$gid"
                                        )
                                        Box(
                                            modifier = Modifier
                                                .testTag("home_cat_$gid")
                                                .heightIn(min = 34.dp)
                                                .onGloballyPositioned { coords ->
                                                    catItemMetrics[gid] = coords.positionInParent().x to coords.size.width.toFloat()
                                                }
                                                .clip(RoundedCornerShape(50))
                                                .background(if (isSelected && pillWidth == 0.dp) HimeEveAccent else Color.Transparent)
                                                .bounceClick(pressedScale = 0.94f) {
                                                    movieViewModel.onCatalogFiltersChanged(FilterType.DEFAULT, gid)
                                                }
                                                .padding(horizontal = 13.dp, vertical = 7.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                color = labelColor,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "popular_chip") {
                        val popSelected = state.filterType == FilterType.BY_IMDB
                        ExpressiveFilterPill(
                            label = "Populer",
                            selected = popSelected,
                            onClick = {
                                movieViewModel.onCatalogFiltersChanged(
                                    if (popSelected) FilterType.DEFAULT else FilterType.BY_IMDB,
                                    activeCategory
                                )
                            },
                            modifier = Modifier.testTag("home_cat_popular")
                        )
                    }

                    item(key = "weekly_schedule_chip") {
                        FilterChip(
                            selected = false,
                            onClick = { showScheduleSheet = true },
                            leadingIcon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp), tint = HimeEveAccent) },
                            label = { Text("Jadwal Rilis", fontWeight = FontWeight.Medium) },
                            colors = himeEveFilterChipColors()
                        )
                    }

                    item(key = "filter_sheet_chip") {
                        FilterChip(
                            selected = state.filterType != FilterType.DEFAULT || activeCategory !in setOf(0, 101, 102, 103, 104),
                            onClick = {
                                pendingFilterType = state.filterType
                                pendingGenreId = activeCategory
                                showFilters = true
                            },
                            leadingIcon = { Icon(Icons.Rounded.FilterList, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Filter") },
                            colors = himeEveFilterChipColors()
                        )
                    }
                }
            }

            if (distinctMovies.isEmpty() && state.isLoading) {
                item(key = "initial_loading") {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        ShimmerPosterRow(count = 3)
                        ShimmerPosterRow(count = 3)
                        ShimmerPosterRow(count = 3)
                    }
                }
            } else if (distinctMovies.isEmpty()) {
                item(key = "empty_catalog") {
                    EmptyCatalog(
                        title = if (state.error != null) "Gagal memuat katalog" else "Belum ada judul",
                        description = state.error ?: "Coba ubah filter atau periksa koneksi internetmu.",
                        actionLabel = "Coba lagi",
                        onAction = movieViewModel::retryCatalog
                    )
                }
            } else if (isCategoryGridMode) {
                val (catTitle, catSlug) = when (activeCategory) {
                    101 -> "Anime" to "anime"
                    104 -> "Donghua" to "donghua"
                    103 -> "Film" to "film"
                    else -> "Tokusatsu" to "tokusatsu"
                }
                item(key = "category_grid_header_$activeCategory") {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Katalog $catTitle", style = MaterialTheme.typography.headlineSmall, color = HimeEveInk)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AnimatedCounterText(
                                    count = distinctMovies.size,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = HimeEveAccent,
                                    fontWeight = FontWeight.Bold,
                                    suffix = " judul"
                                )
                                Text("siap ditonton", style = MaterialTheme.typography.bodySmall, color = HimeEveMuted)
                            }
                        }
                        Surface(
                            color = HimeEveAccentSoft,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.bounceClick(pressedScale = 0.94f) {
                                navController.navigate("Catalog screen/$catSlug?title=${android.net.Uri.encode(catTitle)}")
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    "Semua",
                                    color = HimeEveAccent,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = HimeEveAccent, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                val catGridRows = distinctMovies.take(visibleGridCount.coerceAtLeast(30)).chunked(3)
                itemsIndexed(
                    items = catGridRows,
                    key = { idx, row -> "catgrid_${activeCategory}_${idx}_${row.firstOrNull()?.type}_${row.firstOrNull()?.id ?: 0}" }
                ) { _, row ->
                    Row(
                        modifier = Modifier
                            .animateItem()
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        row.forEach { movie ->
                            MoviePosterCard(
                                movie = movie,
                                isInWatchlist = movieViewModel.isInWatchlist(movie.id, movie.type),
                                onOpen = { openDetails(navController, movie) },
                                onWatchlist = { movieViewModel.toggleWatchlist(context, movie) },
                                onPosterFailed = { brokenPosterKeys["${movie.type}_${movie.id}"] = true },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }

                val hasMoreLocalCat = visibleGridCount.coerceAtLeast(30) < distinctMovies.size
                val canLoadMoreCat = !state.isEndReached
                if (state.isLoading) {
                    item(key = "cat_pagination_loading") {
                        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                            ShimmerPosterRow(count = 3)
                        }
                    }
                } else if (hasMoreLocalCat || canLoadMoreCat) {
                    item(key = "cat_load_more") {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            OutlinedButton(
                                onClick = {
                                    visibleGridCount = visibleGridCount.coerceAtLeast(30) + 18
                                    if (!hasMoreLocalCat && canLoadMoreCat) {
                                        movieViewModel.loadNextItems()
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, HimeEveLine),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("Muat lebih banyak $catTitle", color = HimeEveInk, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                item(key = "home_end_footer_cat") {
                    HomeEndFooter(
                        totalShown = distinctMovies.take(visibleGridCount.coerceAtLeast(30)).size,
                        onScrollToTop = { coroutineScope.launch { tabListState.animateScrollToItem(0) } },
                        onOpenSearch = { navController.navigate("Search screen") }
                    )
                }
            } else {
                if (featuredPicks.isNotEmpty()) {
                    item(key = "himeeve_picks") {
                        val currentHero = featuredPicks.getOrNull(pagerState.currentPage)
                        val targetGlowColor = currentHero?.let { heroPaletteColors["${it.type}_${it.id}"] } ?: HimeEveAccent
                        val animatedGlowColor by animateColorAsState(
                            targetValue = targetGlowColor,
                            animationSpec = tween(500),
                            label = "hero-palette-ambient-glow"
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 21.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("PILIHAN HIMEEVE", style = MaterialTheme.typography.labelLarge, color = HimeEveAccent, letterSpacing = 1.2.sp)
                                    Text("Rekomendasi terbaik untuk ditonton sekarang", style = MaterialTheme.typography.bodySmall, color = HimeEveMuted)
                                }
                                if (featuredPicks.size > 1) {
                                    Text("${pagerState.currentPage + 1} / ${featuredPicks.size}", style = MaterialTheme.typography.labelMedium, color = HimeEveMuted)
                                }
                            }
                            Box(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .background(
                                            Brush.radialGradient(
                                                colors = listOf(
                                                    animatedGlowColor.copy(alpha = 0.22f),
                                                    animatedGlowColor.copy(alpha = 0.08f),
                                                    Color.Transparent
                                                ),
                                                radius = 580f
                                            )
                                        )
                                )
                                HorizontalPager(
                                    state = pagerState,
                                    modifier = Modifier.fillMaxWidth().height(370.dp),
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    pageSpacing = 12.dp,
                                    key = { page -> featuredPicks.getOrNull(page)?.let { "${it.type}_${it.id}" } ?: page }
                                ) { page ->
                                    val signedOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                                    val pageOffset = abs(signedOffset).coerceIn(0f, 1f)
                                    val scale = 1f - 0.08f * pageOffset
                                    val cardAlpha = 1f - 0.18f * pageOffset
                                    featuredPicks.getOrNull(page)?.let { movie ->
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .graphicsLayer {
                                                    scaleX = scale
                                                    scaleY = scale
                                                    alpha = cardAlpha
                                                    translationX = signedOffset * 20f
                                                }
                                        ) {
                                            FeaturedMovieCard(
                                                movie = movie,
                                                isInWatchlist = movieViewModel.isInWatchlist(movie.id, movie.type),
                                                onOpen = { openDetails(navController, movie) },
                                                onWatchlist = { movieViewModel.toggleWatchlist(context, movie) },
                                                onAccentExtracted = { extracted ->
                                                    heroPaletteColors["${movie.type}_${movie.id}"] = extracted
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            if (featuredPicks.size > 1) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    repeat(featuredPicks.size) { index ->
                                        val selected = pagerState.currentPage == index
                                        val dotWidth by animateDpAsState(
                                            targetValue = if (selected) 20.dp else 6.dp,
                                            animationSpec = tween(220),
                                            label = "hero-dot-width"
                                        )
                                        Box(
                                            Modifier
                                                .padding(horizontal = 3.dp)
                                                .size(width = dotWidth, height = 6.dp)
                                                .clip(CircleShape)
                                                .background(if (selected) HimeEveAccent else HimeEveLine)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "quick_access_strip") {
                    QuickAccessStrip(
                        onSelectTrending = { navController.navigate("Catalog screen/trending?title=${android.net.Uri.encode("Trending")}") },
                        onSelectNew = { navController.navigate("Catalog screen/new?title=${android.net.Uri.encode("Rilis Baru")}") },
                        onSelectAnime = { navController.navigate("Catalog screen/anime?title=${android.net.Uri.encode("Anime")}") },
                        onSelectDonghua = { navController.navigate("Catalog screen/donghua?title=${android.net.Uri.encode("Donghua")}") },
                        onSelectTokusatsu = { navController.navigate("Catalog screen/tokusatsu?title=${android.net.Uri.encode("Tokusatsu")}") },
                        onSelectFilm = { navController.navigate("Catalog screen/film?title=${android.net.Uri.encode("Film")}") }
                    )
                }

                if (top10Ranking.isNotEmpty()) {
                    item(key = "top_10_ranking") {
                        Top10RankingSection(
                            movies = top10Ranking,
                            navController = navController,
                            movieViewModel = movieViewModel,
                            onPosterFailed = { m -> brokenPosterKeys["${m.type}_${m.id}"] = true }
                        )
                    }
                }

                if (state.watchHistory.isNotEmpty()) {
                    item(key = "watch_history_home") {
                        Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("Lanjutkan Menonton", style = MaterialTheme.typography.headlineSmall, color = HimeEveInk)
                                    Text("Otomatis lanjut dari posisi terakhirmu", style = MaterialTheme.typography.bodySmall, color = HimeEveMuted)
                                }
                            }
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 18.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(state.watchHistory.take(12), key = { "home_hist_${it.key}" }) { entry ->
                                    WatchHistoryThumbnailCard(
                                        entry = entry,
                                        onClick = {
                                            openDetails(
                                                navController = navController,
                                                type = entry.type,
                                                id = entry.id,
                                                title = entry.title,
                                                poster = entry.posterUrl.ifBlank { entry.coverUrl }
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "fresh_section") {
                    MovieSection(
                        title = "Baru ditambahkan",
                        subtitle = "Rilis terbaru 21 hari terakhir & episode ongoing",
                        movies = freshMovies,
                        navController = navController,
                        movieViewModel = movieViewModel,
                        onPosterFailed = { m -> brokenPosterKeys["${m.type}_${m.id}"] = true }
                    )
                }

                item(key = "recommended_for_you") {
                    RecommendedForYouSection(
                        lastWatched = state.lastWatchedMovie,
                        recommendations = recommendedMovies,
                        isLoading = state.isRecommendationLoading,
                        navController = navController,
                        movieViewModel = movieViewModel,
                        onPosterFailed = { m -> brokenPosterKeys["${m.type}_${m.id}"] = true }
                    )
                }

                if (animeSection.isNotEmpty()) {
                    item(key = "anime_section") {
                        MovieSection(
                            title = "Anime Trending & Pilihan",
                            subtitle = "Anime airing populer dan koleksi siap tonton",
                            movies = animeSection,
                            navController = navController,
                            movieViewModel = movieViewModel,
                            onPosterFailed = { m -> brokenPosterKeys["${m.type}_${m.id}"] = true }
                        )
                    }
                }

                if (donghuaSection.isNotEmpty()) {
                    item(key = "donghua_section") {
                        MovieSection(
                            title = "Donghua 3D & Fantasi",
                            subtitle = "Animasi Tiongkok terpopuler sub Indo",
                            movies = donghuaSection,
                            navController = navController,
                            movieViewModel = movieViewModel,
                            onPosterFailed = { m -> brokenPosterKeys["${m.type}_${m.id}"] = true }
                        )
                    }
                }

                if (filmSection.isNotEmpty()) {
                    item(key = "film_section") {
                        MovieSection(
                            title = "Film Populer & Bioskop",
                            subtitle = "Film trending, klasik, dokumenter, dan pilihan layar lebar",
                            movies = filmSection,
                            navController = navController,
                            movieViewModel = movieViewModel,
                            onPosterFailed = { m -> brokenPosterKeys["${m.type}_${m.id}"] = true }
                        )
                    }
                }

                if (tokusatsuSection.isNotEmpty()) {
                    item(key = "tokusatsu_section") {
                        MovieSection(
                            title = "Tokusatsu Populer & Kaiju",
                            subtitle = "Kamen Rider, Super Sentai, Ultraman, Garo, dan Kaiju",
                            movies = tokusatsuSection,
                            navController = navController,
                            movieViewModel = movieViewModel,
                            onPosterFailed = { m -> brokenPosterKeys["${m.type}_${m.id}"] = true }
                        )
                    }
                }

                if (topRated.size >= 3) {
                    item(key = "top_rated_section") {
                        MovieSection(
                            title = "Rating tertinggi",
                            subtitle = "Pilihan berating tinggi lintas kategori",
                            movies = topRated,
                            navController = navController,
                            movieViewModel = movieViewModel,
                            onPosterFailed = { m -> brokenPosterKeys["${m.type}_${m.id}"] = true }
                        )
                    }
                }

                genreRows.forEach { (genre, movies) ->
                    item(key = "genre_${genre.id}") {
                        MovieSection(
                            title = genre.title,
                            subtitle = "Jelajahi koleksi ${genre.title.lowercase()}",
                            movies = movies,
                            navController = navController,
                            movieViewModel = movieViewModel,
                            onPosterFailed = { m -> brokenPosterKeys["${m.type}_${m.id}"] = true }
                        )
                    }
                }

                val maxHomeGridItems = 30
                val cappedGridItems = distinctMovies.take(visibleGridCount.coerceAtMost(maxHomeGridItems))
                val hasMoreLocalItems = visibleGridCount < distinctMovies.size && visibleGridCount < maxHomeGridItems
                val canLoadMoreFromApi = !state.isEndReached && distinctMovies.size < maxHomeGridItems

                item(key = "catalog_heading") {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Jelajahi Pilihan", style = MaterialTheme.typography.headlineSmall, color = HimeEveInk)
                            Text(
                                "Menampilkan ${cappedGridItems.size} dari ${distinctMovies.size.coerceAtMost(maxHomeGridItems)} judul beranda.",
                                style = MaterialTheme.typography.bodySmall,
                                color = HimeEveMuted
                            )
                        }
                    }
                }

                val gridRows = cappedGridItems.chunked(3)
                itemsIndexed(
                    items = gridRows,
                    key = { idx, row -> "catalog_${idx}_${row.firstOrNull()?.type}_${row.firstOrNull()?.id ?: 0}" }
                ) { _, row ->
                    Row(
                        modifier = Modifier
                            .animateItem()
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        row.forEach { movie ->
                            MoviePosterCard(
                                movie = movie,
                                isInWatchlist = movieViewModel.isInWatchlist(movie.id, movie.type),
                                onOpen = { openDetails(navController, movie) },
                                onWatchlist = { movieViewModel.toggleWatchlist(context, movie) },
                                onPosterFailed = { brokenPosterKeys["${movie.type}_${movie.id}"] = true },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }

                if (state.isLoading) {
                    item(key = "pagination_loading") {
                        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                            ShimmerPosterRow(count = 3)
                        }
                    }
                } else if (hasMoreLocalItems || canLoadMoreFromApi) {
                    item(key = "load_more_control") {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (hasMoreLocalItems) {
                                        visibleGridCount = (visibleGridCount + 15).coerceAtMost(maxHomeGridItems)
                                    } else if (canLoadMoreFromApi) {
                                        visibleGridCount = (visibleGridCount + 15).coerceAtMost(maxHomeGridItems)
                                        movieViewModel.loadNextItems()
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, HimeEveLine),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Text("Muat lebih banyak", color = HimeEveInk, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                state.error?.let {
                    item(key = "pagination_error") {
                        TextButton(onClick = movieViewModel::loadNextItems, modifier = Modifier.fillMaxWidth()) {
                            Text("Gagal memuat · Ketuk untuk coba lagi", color = HimeEveAccent)
                        }
                    }
                }

                item(key = "home_end_footer") {
                    HomeEndFooter(
                        totalShown = cappedGridItems.size,
                        onScrollToTop = {
                            coroutineScope.launch { tabListState.animateScrollToItem(0) }
                        },
                        onOpenSearch = {
                            navController.navigate("Search screen")
                        }
                    )
                }
            }
            }
        }
        }
    }

    if (showFilters) {
        ModalBottomSheet(onDismissRequest = { showFilters = false }, sheetState = sheetState, containerColor = HimeEveSurface) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 30.dp),
                verticalArrangement = Arrangement.spacedBy(17.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Atur katalog", style = MaterialTheme.typography.headlineSmall, color = HimeEveInk)
                        Text("Pilih kategori dan urutan tontonan", style = MaterialTheme.typography.bodySmall, color = HimeEveMuted)
                    }
                    TextButton(onClick = {
                        pendingFilterType = FilterType.DEFAULT
                        pendingGenreId = 0
                    }) { Text("Atur Ulang", color = HimeEveAccent) }
                }
                Text("Urutkan", style = MaterialTheme.typography.titleMedium, color = HimeEveInk)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(pendingFilterType == FilterType.DEFAULT, { pendingFilterType = FilterType.DEFAULT }, label = { Text("Terbaru") }, colors = himeEveFilterChipColors())
                    FilterChip(pendingFilterType == FilterType.BY_IMDB, { pendingFilterType = FilterType.BY_IMDB }, label = { Text("Rating IMDb") }, colors = himeEveFilterChipColors())
                    FilterChip(pendingFilterType == FilterType.BY_YEAR, { pendingFilterType = FilterType.BY_YEAR }, label = { Text("Tahun rilis") }, colors = himeEveFilterChipColors())
                }
                Text("Kategori", style = MaterialTheme.typography.titleMedium, color = HimeEveInk)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(pendingGenreId == 0, { pendingGenreId = 0 }, label = { Text("Semua") }, colors = himeEveFilterChipColors())
                    state.genres.forEach { genre ->
                        FilterChip(pendingGenreId == genre.id, { pendingGenreId = genre.id }, label = { Text(genre.title) }, colors = himeEveFilterChipColors())
                    }
                }
                Button(
                    onClick = {
                        movieViewModel.onCatalogFiltersChanged(pendingFilterType, pendingGenreId)
                        showFilters = false
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(15.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = HimeEveAccent, contentColor = MaterialTheme.colorScheme.onPrimary)
                ) {
                    Text("Terapkan", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (showScheduleSheet) {
        WeeklyScheduleSheet(
            onDismiss = { showScheduleSheet = false },
            onSelectTitle = { movie ->
                showScheduleSheet = false
                movieViewModel.submitSearch(movie.title)
                navController.navigate("Search screen")
            }
        )
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun WeeklyScheduleSheet(
    onDismiss: () -> Unit,
    onSelectTitle: (Movie) -> Unit
) {
    val days = remember {
        listOf(
            "monday" to "Senin",
            "tuesday" to "Selasa",
            "wednesday" to "Rabu",
            "thursday" to "Kamis",
            "friday" to "Jumat",
            "saturday" to "Sabtu",
            "sunday" to "Minggu"
        )
    }
    val defaultDay = remember {
        when (java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK)) {
            java.util.Calendar.TUESDAY -> "tuesday"
            java.util.Calendar.WEDNESDAY -> "wednesday"
            java.util.Calendar.THURSDAY -> "thursday"
            java.util.Calendar.FRIDAY -> "friday"
            java.util.Calendar.SATURDAY -> "saturday"
            java.util.Calendar.SUNDAY -> "sunday"
            else -> "monday"
        }
    }
    var selectedDay by remember { mutableStateOf(defaultDay) }
    var scheduleItems by remember { mutableStateOf<List<Movie>>(emptyList()) }
    var isLoadingSchedule by remember { mutableStateOf(true) }

    LaunchedEffect(selectedDay) {
        isLoadingSchedule = true
        scheduleItems = runCatching {
            com.himeeve.app.providers.JikanAnimeAdapter.fetchWeeklySchedule(selectedDay)
        }.getOrDefault(emptyList())
        isLoadingSchedule = false
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = HimeEveSurface) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Jadwal Rilis Mingguan", style = MaterialTheme.typography.headlineSmall, color = HimeEveInk)
                Text("Ketuk judul untuk langsung mencari sumber tontonannya", style = MaterialTheme.typography.bodySmall, color = HimeEveMuted)
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(days, key = { it.first }) { (dayKey, dayLabel) ->
                    FilterChip(
                        selected = selectedDay == dayKey,
                        onClick = { selectedDay = dayKey },
                        label = { Text(dayLabel, fontWeight = if (selectedDay == dayKey) FontWeight.SemiBold else FontWeight.Normal) },
                        colors = himeEveFilterChipColors()
                    )
                }
            }
            when {
                isLoadingSchedule -> Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
                    com.himeeve.app.ui.components.ShimmerPosterRow(count = 3)
                }
                scheduleItems.isEmpty() -> Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                    Text("Jadwal tayang hari ini belum tersedia", color = HimeEveMuted, style = MaterialTheme.typography.bodyMedium)
                }
                else -> LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(340.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(scheduleItems, key = { "sched_${selectedDay}_${it.id}" }) { item ->
                        Surface(
                            onClick = { onSelectTitle(item) },
                            shape = RoundedCornerShape(14.dp),
                            color = HimeEveSurfaceSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                com.himeeve.app.ui.components.HimeEvePoster(
                                    title = item.title,
                                    posterUrl = item.image,
                                    year = item.year,
                                    category = "Anime",
                                    type = item.type,
                                    modifier = Modifier.width(52.dp).height(74.dp).clip(RoundedCornerShape(9.dp)),
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(item.title, color = HimeEveInk, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        if (item.imdb > 0.0) {
                                            Text("★ ${String.format(java.util.Locale.US, "%.1f", item.imdb)}", color = HimeEveAccent, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        }
                                        if (item.episodeCount > 0) {
                                            Text("${item.episodeCount} ep", color = HimeEveMuted, style = MaterialTheme.typography.labelSmall)
                                        }
                                        item.status?.takeIf { it.isNotBlank() }?.let { st ->
                                            Text(st, color = HimeEveMuted, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                                Icon(Icons.Rounded.Search, contentDescription = "Cari sumber", tint = HimeEveAccent, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(
    inboxUnreadCount: Int = 0,
    isScrolled: Boolean = false,
    onOpenInbox: () -> Unit = {},
    onOpenSearch: () -> Unit = {}
) {
    val headerBg by animateColorAsState(
        targetValue = if (isScrolled) Color.White.copy(alpha = 0.92f) else HimeEveBackground,
        animationSpec = tween(220),
        label = "home-header-bg"
    )
    val dividerAlpha by animateFloatAsState(
        targetValue = if (isScrolled) 1f else 0f,
        animationSpec = tween(220),
        label = "home-header-divider"
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(headerBg)
            .statusBarsPadding()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 16.dp, top = 8.dp, bottom = 8.dp)
        ) {
            val compact = maxWidth < 380.dp
            val logoSize = if (compact) 32.dp else 36.dp
            val actionSize = 44.dp

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(actionSize)
                        .clip(CircleShape)
                        .bounceClick(pressedScale = 0.90f, onClick = onOpenInbox),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.material3.BadgedBox(
                        badge = {
                            if (inboxUnreadCount > 0) {
                                androidx.compose.material3.Badge(
                                    containerColor = HimeEveAccent,
                                    contentColor = Color.White
                                ) {
                                    Text(
                                        if (inboxUnreadCount > 99) "99+" else inboxUnreadCount.toString(),
                                        color = Color.White,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    ) {
                        Icon(
                            Icons.Rounded.MailOutline,
                            contentDescription = "Inbox",
                            tint = HimeEveInk,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                AsyncImage(
                    model = R.drawable.himeeve_logo,
                    contentDescription = "HimeEve logo",
                    modifier = Modifier.size(logoSize),
                    contentScale = androidx.compose.ui.layout.ContentScale.Fit
                )
                if (!compact) {
                    Text(
                        "HIMEEVE",
                        style = MaterialTheme.typography.titleMedium,
                        color = HimeEveInk,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp,
                        maxLines = 1,
                        softWrap = false,
                        letterSpacing = 0.2.sp
                    )
                }
                Surface(
                    onClick = onOpenSearch,
                    modifier = Modifier.weight(1f).height(40.dp),
                    shape = RoundedCornerShape(50),
                    color = HimeEveSurface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, HimeEveLine.copy(alpha = 0.78f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = "Cari Judul",
                            tint = HimeEveMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            if (compact) "Cari judul…" else "Cari anime, film, toku…",
                            color = HimeEveMuted,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        HorizontalDivider(
            thickness = 0.5.dp,
            color = Color(0xFFE6E8EC).copy(alpha = dividerAlpha)
        )
    }
}

@Composable
private fun HeaderAction(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    size: androidx.compose.ui.unit.Dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = description,
            tint = HimeEveInk,
            modifier = Modifier.size(21.dp)
        )
    }
}

@Composable
private fun ContentTypeSwitcher(selected: ContentType, onSelect: (ContentType) -> Unit, modifier: Modifier = Modifier) {
    Surface(modifier = modifier.fillMaxWidth(), color = HimeEveSurface, shape = RoundedCornerShape(18.dp), border = androidx.compose.foundation.BorderStroke(1.dp, HimeEveLine.copy(alpha = 0.65f))) {
        Row(modifier = Modifier.padding(5.dp)) {
            ContentTypeOption("Film", Icons.Rounded.Movie, selected == ContentType.MOVIES, { onSelect(ContentType.MOVIES) }, Modifier.weight(1f))
            ContentTypeOption("Serial", Icons.Rounded.Tv, selected == ContentType.SERIES, { onSelect(ContentType.SERIES) }, Modifier.weight(1f))
        }
    }
}

@Composable
private fun ContentTypeOption(text: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val background by animateColorAsState(if (selected) HimeEveAccent else Color.Transparent, label = "content-type-background")
    val foreground by animateColorAsState(if (selected) MaterialTheme.colorScheme.onPrimary else HimeEveMuted, label = "content-type-foreground")
    Row(
        modifier = modifier.clip(RoundedCornerShape(14.dp)).background(background).clickable(onClick = onClick).padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = foreground, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, color = foreground, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
internal fun FeaturedMovieCard(
    movie: Movie,
    isInWatchlist: Boolean,
    onOpen: () -> Unit,
    onWatchlist: () -> Unit,
    onAccentExtracted: (Color) -> Unit = {}
) {
    Card(
        modifier = Modifier.fillMaxSize().bounceClick(pressedScale = 0.97f, onClick = onOpen),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFEAECEF)),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(Modifier.fillMaxSize().background(Color(0xFF171A20))) {
            // Soft full-bleed backdrop (always apply backdrop-safe scaling & blurring)
            com.himeeve.app.ui.components.HimeEvePoster(
                title = movie.title,
                posterUrl = movie.cover.ifEmpty { movie.image },
                year = movie.year,
                category = movie.genres.firstOrNull()?.title.orEmpty(),
                type = movie.type,
                modifier = Modifier.fillMaxSize(),
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                isBackdrop = true,
                onBitmapLoaded = { bitmap ->
                    Palette.from(bitmap).maximumColorCount(12).generate { palette ->
                        val extractedInt = palette?.getVibrantColor(0)?.takeIf { it != 0 }
                            ?: palette?.getDominantColor(0)?.takeIf { it != 0 }
                        if (extractedInt != null) {
                            onAccentExtracted(Color(extractedInt))
                        }
                    }
                }
            )
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.45f to Color.Black.copy(alpha = 0.45f),
                        1f to Color.Black.copy(alpha = 0.85f)
                    )
                )
            )
            Box(
                Modifier.fillMaxSize().background(
                    Brush.horizontalGradient(
                        0f to Color(0xFF111318).copy(alpha = 0.88f),
                        0.55f to Color(0xFF111318).copy(alpha = 0.50f),
                        1f to Color.Transparent
                    )
                )
            )
            val haptic = LocalHapticFeedback.current
            var bookmarkPulse by remember { mutableStateOf(false) }
            val bookmarkScale by animateFloatAsState(
                targetValue = if (bookmarkPulse) 1.22f else 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                finishedListener = { bookmarkPulse = false },
                label = "hero-bookmark-bounce"
            )
            Surface(
                modifier = Modifier.align(Alignment.TopStart).padding(15.dp),
                color = HimeEveAccent,
                shape = RoundedCornerShape(8.dp)
            ) {
                val badge = if (movie.status.contains("Sub Indo", ignoreCase = true)) "SUB INDO · HD" else "HIMEEVE PICK · HD"
                Text(badge, color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp))
            }
            IconButton(
                onClick = {
                    bookmarkPulse = true
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onWatchlist()
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .graphicsLayer { scaleX = bookmarkScale; scaleY = bookmarkScale }
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.40f))
            ) {
                Icon(if (isInWatchlist) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder, contentDescription = if (isInWatchlist) "Hapus dari Koleksi" else "Simpan ke Koleksi", tint = if (isInWatchlist) HimeEveAccent else Color.White)
            }
            Column(
                modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(end = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            if (movie.type == "serie") "SERIAL" else "FILM PILIHAN",
                            color = Color.White.copy(alpha = 0.80f),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                        movie.genres.firstOrNull()?.title?.takeIf { it.isNotBlank() }?.let { gName ->
                            Surface(color = Color.White.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    gName,
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (movie.imdb > 0.0) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = HimeEveRating, modifier = Modifier.size(13.dp))
                                Text(String.format(java.util.Locale.US, "%.1f", movie.imdb), color = Color.White, style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                            }
                        }
                        if (movie.year > 0) {
                            Text("· ${movie.year}", color = Color.White.copy(alpha = 0.82f), style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                        }
                    }
                    Text(movie.title, color = Color.White, style = MaterialTheme.typography.headlineSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(movie.description.ifBlank { "Tontonan pilihan terverifikasi di HimeEve." }, color = Color.White.copy(alpha = 0.84f), style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onOpen,
                        colors = ButtonDefaults.buttonColors(containerColor = HimeEveAccent, contentColor = Color.White),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier.weight(1f).height(40.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Tonton", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = {
                            bookmarkPulse = true
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onWatchlist()
                        },
                        shape = RoundedCornerShape(50),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.White.copy(alpha = 0.22f),
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier.weight(1f).height(40.dp)
                    ) {
                        Icon(
                            if (isInWatchlist) Icons.Rounded.Check else Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            if (isInWatchlist) "Tersimpan" else "Koleksi",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecommendedForYouSection(
    lastWatched: Movie?,
    recommendations: List<Movie>,
    isLoading: Boolean,
    navController: NavController,
    movieViewModel: MovieViewModel,
    onPosterFailed: (Movie) -> Unit = {}
) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text("Direkomendasikan untukmu", style = MaterialTheme.typography.headlineSmall, color = HimeEveInk)
            Text(
                lastWatched?.let { "Karena kamu menonton ${it.title}" }
                    ?: "Daftar khusus berdasarkan genre yang sering kamu tonton",
                style = MaterialTheme.typography.bodySmall,
                color = HimeEveMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (recommendations.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                shape = RoundedCornerShape(16.dp),
                color = HimeEveSurfaceSoft,
                border = androidx.compose.foundation.BorderStroke(1.dp, HimeEveLine.copy(alpha = 0.7f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(color = HimeEveAccentSoft, shape = CircleShape, modifier = Modifier.size(40.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = HimeEveAccent, modifier = Modifier.size(22.dp))
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                        Text(
                            when {
                                lastWatched == null -> "Mulai menonton untuk personalisasi"
                                isLoading -> "Mencari judul yang cocok"
                                lastWatched.genres.isEmpty() -> "Informasi genre belum tersedia"
                                else -> "Belum ada judul serupa"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = HimeEveInk
                        )
                        Text(
                            when {
                                lastWatched == null -> "Putar film atau episode dan kami akan merekomendasikan judul dengan genre serupa."
                                isLoading -> "Menelusuri film dan serial dengan genre yang mirip."
                                lastWatched.genres.isEmpty() -> "Judul ini belum memiliki tag genre untuk dicocokkan."
                                else -> "Coba lagi nanti setelah katalog memiliki lebih banyak judul di genre ini."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = HimeEveMuted
                        )
                    }
                }
            }
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(recommendations, key = { "recommended_${it.type}_${it.id}" }) { movie ->
                    MoviePosterCard(
                        movie = movie,
                        isInWatchlist = movieViewModel.isInWatchlist(movie.id, movie.type),
                        onOpen = { openDetails(navController, movie) },
                        onWatchlist = { movieViewModel.toggleWatchlist(context, movie) },
                        onPosterFailed = { onPosterFailed(movie) },
                        modifier = Modifier.width(145.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MovieSection(
    title: String,
    subtitle: String,
    movies: List<Movie>,
    navController: NavController,
    movieViewModel: MovieViewModel,
    onPosterFailed: (Movie) -> Unit = {}
) {
    if (movies.isEmpty()) return
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
        Column(modifier = Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.headlineSmall, color = HimeEveInk)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = HimeEveMuted)
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(movies, key = { "${title}_${it.type}_${it.id}" }) { movie ->
                MoviePosterCard(
                    movie = movie,
                    isInWatchlist = movieViewModel.isInWatchlist(movie.id, movie.type),
                    onOpen = { openDetails(navController, movie) },
                    onWatchlist = { movieViewModel.toggleWatchlist(context, movie) },
                    onPosterFailed = { onPosterFailed(movie) },
                    modifier = Modifier.width(145.dp)
                )
            }
        }
    }
}

@Composable
private fun MoviePosterCard(
    movie: Movie,
    isInWatchlist: Boolean,
    onOpen: () -> Unit,
    onWatchlist: () -> Unit,
    modifier: Modifier = Modifier,
    onPosterFailed: () -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    var bookmarkPulse by remember { mutableStateOf(false) }
    val bookmarkScale by animateFloatAsState(
        targetValue = if (bookmarkPulse) 1.24f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        finishedListener = { bookmarkPulse = false },
        label = "card-bookmark-bounce"
    )
    Column(
        modifier = modifier.bounceClick(pressedScale = 0.94f, onClick = onOpen)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .himeEveSharedPoster("poster_${movie.type}_${movie.id}"),
            shape = RoundedCornerShape(14.dp),
            color = HimeEveSurfaceSoft,
            shadowElevation = 0.dp,
            border = androidx.compose.foundation.BorderStroke(0.5.dp, HimeEveLine.copy(alpha = 0.9f))
        ) {
            Box(Modifier.fillMaxSize()) {
                com.himeeve.app.ui.components.HimeEvePoster(
                    title = movie.title,
                    posterUrl = movie.image.ifEmpty { movie.cover },
                    year = movie.year,
                    category = movie.genres.firstOrNull()?.title.orEmpty(),
                    type = movie.type,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    onPermanentFailure = onPosterFailed
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(54.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.52f))
                            )
                        )
                )
                IconButton(
                    onClick = {
                        bookmarkPulse = true
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onWatchlist()
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(32.dp)
                        .graphicsLayer { scaleX = bookmarkScale; scaleY = bookmarkScale }
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.44f))
                ) {
                    Icon(if (isInWatchlist) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder, contentDescription = if (isInWatchlist) "Hapus dari Watchlist" else "Simpan ke Watchlist", tint = if (isInWatchlist) HimeEveAccent else Color.White, modifier = Modifier.size(16.dp))
                }
                val isNewRelease = movie.isStrictNewRelease()
                val badgeLabel = when {
                    isNewRelease -> "NEW"
                    movie.status.contains("Sub Indo", ignoreCase = true) -> "Sub Indo"
                    movie.imdb in 8.0..9.9 -> "★ ${String.format(java.util.Locale.US, "%.1f", movie.imdb)}"
                    movie.hasPlayableStream -> "HD"
                    else -> "INFO"
                }
                val badgeColor = when {
                    isNewRelease -> Color(0xFFF02D2C)
                    movie.hasPlayableStream -> HimeEveAccent
                    else -> Color(0xFF334155).copy(alpha = 0.88f)
                }
                Surface(
                    modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
                    color = badgeColor,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        badgeLabel,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                if (movie.type == "serie") {
                    Surface(modifier = Modifier.align(Alignment.BottomStart).padding(6.dp), color = Color.Black.copy(alpha = 0.65f), shape = RoundedCornerShape(6.dp)) {
                        Text(
                            if (movie.episodeCount > 0) "Ep ${movie.episodeCount}" else "SERIAL",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
        Text(
            movie.title,
            style = MaterialTheme.typography.titleSmall,
            color = HimeEveInk,
            maxLines = 2,
            lineHeight = 17.sp,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 7.dp, start = 2.dp, end = 2.dp)
        )
        Row(
            modifier = Modifier.padding(top = 3.dp, start = 2.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (movie.imdb > 0.0) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Star, contentDescription = "IMDb rating", tint = HimeEveRating, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(2.dp))
                    Text(String.format(java.util.Locale.US, "%.1f", movie.imdb), style = MaterialTheme.typography.labelSmall, color = HimeEveMuted)
                }
            }
            if (movie.year > 0) {
                Text(movie.year.toString(), style = MaterialTheme.typography.labelSmall, color = HimeEveMuted)
            }
            movie.genres.firstOrNull()?.title?.takeIf { it.isNotBlank() }?.let { g ->
                Text(g, style = MaterialTheme.typography.labelSmall, color = HimeEveMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun EmptyCatalog(title: String, description: String, actionLabel: String, onAction: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 34.dp, vertical = 52.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(id = com.himeeve.app.R.drawable.mascot_hime_splash),
            contentDescription = null,
            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
            modifier = Modifier.size(118.dp)
        )
        Text(title, style = MaterialTheme.typography.titleLarge, color = HimeEveInk)
        Text(description, style = MaterialTheme.typography.bodyMedium, color = HimeEveMuted)
        Button(onClick = onAction, colors = ButtonDefaults.buttonColors(containerColor = HimeEveAccent, contentColor = MaterialTheme.colorScheme.onPrimary), shape = RoundedCornerShape(13.dp)) {
            Text(actionLabel, color = MaterialTheme.colorScheme.onPrimary)
        }
    }
}

@Composable
fun ItemUi(movie: Movie, navController: NavController, movieViewModel: MovieViewModel) {
    val context = LocalContext.current
    MoviePosterCard(
        movie = movie,
        isInWatchlist = movieViewModel.isInWatchlist(movie.id, movie.type),
        onOpen = { openDetails(navController, movie) },
        onWatchlist = { movieViewModel.toggleWatchlist(context, movie) },
        modifier = Modifier.padding(horizontal = 5.dp, vertical = 8.dp)
    )
}

@Composable
fun HomeTopBar() {
    HomeHeader()
}

@Composable
private fun himeEveFilterChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = HimeEveAccent,
    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
    containerColor = HimeEveSurfaceSoft,
    labelColor = HimeEveMuted,
    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
)

@Composable
private fun HomeEndFooter(
    totalShown: Int,
    onScrollToTop: () -> Unit,
    onOpenSearch: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HorizontalDivider(color = HimeEveLine.copy(alpha = 0.65f))
        Surface(
            color = HimeEveSurfaceSoft,
            shape = RoundedCornerShape(18.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, HimeEveLine.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = HimeEveAccent,
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    "Sudah sampai di akhir Beranda",
                    style = MaterialTheme.typography.titleMedium,
                    color = HimeEveInk,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "Menampilkan $totalShown pilihan terkurasi dari Anime, Donghua, Film, dan Tokusatsu.",
                    style = MaterialTheme.typography.bodySmall,
                    color = HimeEveMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onScrollToTop,
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, HimeEveLine),
                        modifier = Modifier.weight(1f).height(44.dp)
                    ) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = null, tint = HimeEveInk, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Ke atas", color = HimeEveInk, style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = onOpenSearch,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = HimeEveAccent, contentColor = MaterialTheme.colorScheme.onPrimary),
                        modifier = Modifier.weight(1f).height(44.dp)
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Cari Judul", style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

fun openDetails(
    navController: NavController,
    type: String,
    id: Int,
    title: String = "",
    poster: String = ""
) {
    val cleanTitle = title.trim()
    val cleanPoster = poster.trim()
    if (cleanTitle.isBlank() && cleanPoster.isBlank()) {
        navController.navigate("Details screen/$type/$id")
    } else {
        val t = android.net.Uri.encode(cleanTitle)
        val p = android.net.Uri.encode(cleanPoster)
        navController.navigate("Details screen/$type/$id?title=$t&poster=$p")
    }
}

fun openDetails(navController: NavController, movie: Movie) {
    openDetails(
        navController = navController,
        type = movie.type,
        id = movie.id,
        title = movie.title,
        poster = movie.image.ifBlank { movie.cover }
    )
}

private data class QuickAccessItem(
    val label: String,
    val icon: ImageVector,
    val tint: Color,
    val bg: Color,
    val onClick: () -> Unit
)

@Composable
private fun QuickAccessStrip(
    onSelectTrending: () -> Unit,
    onSelectNew: () -> Unit,
    onSelectAnime: () -> Unit,
    onSelectDonghua: () -> Unit,
    onSelectTokusatsu: () -> Unit,
    onSelectFilm: () -> Unit
) {
    val items = listOf(
        QuickAccessItem("Trending", Icons.Rounded.LocalFireDepartment, Color(0xFFFE6F01), Color(0xFFFFF0E3), onSelectTrending),
        QuickAccessItem("Rilis Baru", Icons.Rounded.NewReleases, Color(0xFF2563EB), Color(0xFFEFF6FF), onSelectNew),
        QuickAccessItem("Anime", Icons.Rounded.AutoAwesome, Color(0xFFDB2777), Color(0xFFFDF2F8), onSelectAnime),
        QuickAccessItem("Donghua", Icons.Rounded.Whatshot, Color(0xFFEA580C), Color(0xFFFFF7ED), onSelectDonghua),
        QuickAccessItem("Tokusatsu", Icons.Rounded.Bolt, Color(0xFF7C3AED), Color(0xFFF5F3FF), onSelectTokusatsu),
        QuickAccessItem("Film", Icons.Rounded.Movie, Color(0xFF059669), Color(0xFFECFDF5), onSelectFilm)
    )
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(items, key = { it.label }) { item ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = HimeEveSurface,
                shadowElevation = 0.dp,
                border = androidx.compose.foundation.BorderStroke(0.5.dp, HimeEveLine),
                modifier = Modifier
                    .testTag("quick_access_${item.label}")
                    .clip(RoundedCornerShape(14.dp))
                    .bounceClick(pressedScale = 0.94f, onClick = item.onClick)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = item.bg,
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(item.icon, contentDescription = null, tint = item.tint, modifier = Modifier.size(17.dp))
                        }
                    }
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = HimeEveInk,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun Top10RankingSection(
    movies: List<Movie>,
    navController: NavController,
    movieViewModel: MovieViewModel,
    onPosterFailed: (Movie) -> Unit = {}
) {
    if (movies.isEmpty()) return
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Top 10 Hari Ini", style = MaterialTheme.typography.headlineSmall, color = HimeEveInk)
                Text("Paling banyak diminati lintas Anime, Donghua, Film, dan Tokusatsu", style = MaterialTheme.typography.bodySmall, color = HimeEveMuted)
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            itemsIndexed(movies.take(10), key = { idx, it -> "top10_${idx}_${it.type}_${it.id}" }) { index, movie ->
                Box(
                    modifier = Modifier.width(170.dp)
                ) {
                    MoviePosterCard(
                        movie = movie,
                        isInWatchlist = movieViewModel.isInWatchlist(movie.id, movie.type),
                        onOpen = { openDetails(navController, movie) },
                        onWatchlist = { movieViewModel.toggleWatchlist(context, movie) },
                        onPosterFailed = { onPosterFailed(movie) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp)
                    )
                    Text(
                        text = "${index + 1}",
                        fontSize = 44.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (index < 3) com.himeeve.app.ui.theme.HimeEveAmber else Color.White,
                        style = MaterialTheme.typography.displaySmall.copy(
                            shadow = androidx.compose.ui.graphics.Shadow(
                                color = Color.Black.copy(alpha = 0.72f),
                                offset = androidx.compose.ui.geometry.Offset(2f, 3f),
                                blurRadius = 8f
                            )
                        ),
                        lineHeight = 44.sp,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(bottom = 36.dp)
                    )
                }
            }
        }
    }
}
