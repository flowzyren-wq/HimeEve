package com.himeeve.app.navigation

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.himeeve.app.models.Movie
import com.himeeve.app.models.effectiveReleaseTimestampMs
import com.himeeve.app.models.isAllowedCatalogueItem
import com.himeeve.app.models.isEligibleForRilisBaru
import com.himeeve.app.models.isStrictNewRelease
import com.himeeve.app.ui.components.AnimatedCounterText
import com.himeeve.app.ui.components.AppText as Text
import com.himeeve.app.ui.components.ExpressiveFilterPill
import com.himeeve.app.ui.components.HimeEvePoster
import com.himeeve.app.ui.components.ShimmerPosterGrid
import com.himeeve.app.ui.components.ShimmerPosterRow
import com.himeeve.app.ui.components.bounceClick
import com.himeeve.app.ui.components.himeEveSharedPoster
import com.himeeve.app.ui.theme.HimeEveAccent
import com.himeeve.app.ui.theme.HimeEveBackground
import com.himeeve.app.ui.theme.HimeEveInk
import com.himeeve.app.ui.theme.HimeEveLine
import com.himeeve.app.ui.theme.HimeEveMuted
import com.himeeve.app.ui.theme.HimeEveRating
import com.himeeve.app.ui.theme.HimeEveSurface
import com.himeeve.app.utils.StreamingContentFilter
import com.himeeve.app.viewModel.MovieViewModel

private enum class CatalogSortOption(val label: String) {
    DEFAULT("Rekomendasi"),
    NEWEST("Rilis Terbaru"),
    RATING("Rating Tertinggi"),
    TITLE_AZ("A – Z")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(
    categoryKey: String,
    title: String,
    navController: NavController,
    movieViewModel: MovieViewModel
) {
    val state = movieViewModel.state
    val context = LocalContext.current
    val gridState = rememberLazyGridState()
    val brokenPosterKeys = remember { mutableStateMapOf<String, Boolean>() }
    var isPullRefreshing by remember { mutableStateOf(false) }

    var sortOption by remember(categoryKey) {
        mutableStateOf(
            when (categoryKey.lowercase()) {
                "trending" -> CatalogSortOption.RATING
                "new" -> CatalogSortOption.NEWEST
                else -> CatalogSortOption.DEFAULT
            }
        )
    }

    LaunchedEffect(categoryKey) {
        movieViewModel.loadDedicatedCatalog(categoryKey)
    }

    LaunchedEffect(state.isCatalogLoading) {
        if (!state.isCatalogLoading) isPullRefreshing = false
    }

    val filteredItems = remember(
        state.catalogItems,
        state.movies,
        state.latestReleases,
        state.brokenPosterIds,
        categoryKey,
        sortOption,
        brokenPosterKeys.size
    ) {
        val nowMs = System.currentTimeMillis()
        val pool = when {
            categoryKey.equals("new", ignoreCase = true) ->
                state.catalogItems + state.latestReleases + state.movies
            state.catalogItems.isNotEmpty() ->
                state.catalogItems
            else -> state.movies
        }
        val base = pool
            .filter {
                val key = "${it.type}_${it.id}"
                it.isAllowedCatalogueItem() &&
                    (it.image.isNotBlank() || it.cover.isNotBlank()) &&
                    brokenPosterKeys[key] != true &&
                    key !in state.brokenPosterIds
            }
            .distinctBy { "${it.type}_${it.id}" }

        val catFiltered = when (categoryKey.lowercase()) {
            "anime" -> base.filter { m ->
                val isDonghua = m.genres.any { it.id == 104 || it.title.equals("Donghua", true) } ||
                    StreamingContentFilter.isDonghuaTitle(m.title)
                val isToku = m.genres.any { it.id == 102 || it.title.equals("Tokusatsu", true) } ||
                    StreamingContentFilter.isTokusatsuTitle(m.title)
                !isDonghua && !isToku && m.genres.any {
                    it.id == 101 || it.title.equals("Anime", true) || it.title.equals("Animasi", true)
                }
            }
            "donghua" -> base.filter { m ->
                m.genres.any { it.id == 104 || it.title.equals("Donghua", true) } ||
                    StreamingContentFilter.isDonghuaTitle(m.title)
            }
            "tokusatsu" -> base.filter { m ->
                val isAnime = m.genres.any { it.id == 101 || it.title.equals("Anime", true) }
                !isAnime && (
                    m.genres.any { it.id == 102 || it.title.equals("Tokusatsu", true) } ||
                        StreamingContentFilter.isTokusatsuTitle(m.title)
                    )
            }
            "film" -> base.filter { m ->
                val isAnime = m.genres.any { it.id == 101 || it.title.equals("Anime", true) }
                val isDonghua = m.genres.any { it.id == 104 || it.title.equals("Donghua", true) } ||
                    StreamingContentFilter.isDonghuaTitle(m.title)
                val isToku = m.genres.any { it.id == 102 || it.title.equals("Tokusatsu", true) } ||
                    StreamingContentFilter.isTokusatsuTitle(m.title)
                !isAnime && !isDonghua && !isToku &&
                    (m.genres.any { it.id == 103 || it.title.equals("Film", true) } || m.type == "movie")
            }
            "new" -> base.filter { it.isEligibleForRilisBaru(nowMs) }
            else -> base
        }

        when (sortOption) {
            CatalogSortOption.NEWEST -> catFiltered.sortedWith(
                compareByDescending<Movie> { it.effectiveReleaseTimestampMs(nowMs) }
                    .thenByDescending { it.year }
            )
            CatalogSortOption.RATING -> catFiltered.sortedWith(
                compareByDescending<Movie> { it.imdb }
                    .thenByDescending { it.year }
            )
            CatalogSortOption.TITLE_AZ -> catFiltered.sortedBy { it.title.lowercase() }
            CatalogSortOption.DEFAULT -> catFiltered
        }
    }

    val shouldLoadMore by remember {
        derivedStateOf {
            val total = gridState.layoutInfo.totalItemsCount
            val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - 6
        }
    }

    LaunchedEffect(shouldLoadMore, state.isCatalogLoading) {
        if (shouldLoadMore && !state.isCatalogLoading) {
            movieViewModel.loadMoreDedicatedCatalog()
        }
    }

    Scaffold(
        containerColor = HimeEveBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(HimeEveSurface.copy(alpha = 0.96f))
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Kembali",
                            tint = HimeEveInk
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title.ifBlank { "Katalog" },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = HimeEveInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (state.isCatalogLoading && filteredItems.isEmpty()) {
                            Text(
                                text = "Memuat katalog terbaik…",
                                style = MaterialTheme.typography.bodySmall,
                                color = HimeEveMuted
                            )
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AnimatedCounterText(
                                    count = filteredItems.size,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = HimeEveAccent,
                                    fontWeight = FontWeight.Bold,
                                    suffix = " judul"
                                )
                                Text(
                                    text = "siap tonton",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = HimeEveMuted
                                )
                            }
                        }
                    }
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(CatalogSortOption.entries, key = { it.name }) { opt ->
                        ExpressiveFilterPill(
                            label = opt.label,
                            selected = sortOption == opt,
                            onClick = { sortOption = opt }
                        )
                    }
                }
                HorizontalDivider(thickness = 0.5.dp, color = HimeEveLine.copy(alpha = 0.7f))
            }
        }
    ) { innerPadding ->
        val pullRefreshState = rememberPullToRefreshState()
        PullToRefreshBox(
            isRefreshing = isPullRefreshing,
            onRefresh = {
                isPullRefreshing = true
                movieViewModel.loadDedicatedCatalog(categoryKey, forceRefresh = true)
            },
            state = pullRefreshState,
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = pullRefreshState,
                    isRefreshing = isPullRefreshing,
                    containerColor = Color.White,
                    color = HimeEveAccent,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
        ) {
            if (state.isCatalogLoading && filteredItems.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    ShimmerPosterGrid(columns = 3, rows = 3)
                }
            } else if (filteredItems.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        androidx.compose.foundation.Image(
                            painter = androidx.compose.ui.res.painterResource(id = com.himeeve.app.R.drawable.mascot_hime_splash),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(110.dp)
                        )
                        Text(
                            "Belum ada judul di kategori ini",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = HimeEveInk
                        )
                        Text(
                            "Pastikan koneksi internet aktif lalu muat ulang katalog.",
                            style = MaterialTheme.typography.bodySmall,
                            color = HimeEveMuted,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Button(
                            onClick = { movieViewModel.loadDedicatedCatalog(categoryKey, forceRefresh = true) },
                            colors = ButtonDefaults.buttonColors(containerColor = HimeEveAccent, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Coba Lagi", color = Color.White, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    state = gridState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 104.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(
                        items = filteredItems,
                        key = { "${it.type}_${it.id}" }
                    ) { movie ->
                        CatalogGridPosterCard(
                            movie = movie,
                            isInWatchlist = movieViewModel.isInWatchlist(movie.id, movie.type),
                            onOpen = {
                                val t = Uri.encode(movie.title)
                                val p = Uri.encode(movie.image.ifBlank { movie.cover })
                                navController.navigate("Details screen/${movie.type}/${movie.id}?title=$t&poster=$p")
                            },
                            onWatchlist = { movieViewModel.toggleWatchlist(context, movie) },
                            onPosterFailed = {
                                brokenPosterKeys["${movie.type}_${movie.id}"] = true
                                movieViewModel.markPosterBroken(movie.type, movie.id)
                            },
                            modifier = Modifier.animateItem()
                        )
                    }

                    if (state.isCatalogLoading && filteredItems.isNotEmpty()) {
                        item(span = { GridItemSpan(3) }) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                            ) {
                                ShimmerPosterRow(count = 3)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CatalogGridPosterCard(
    movie: Movie,
    isInWatchlist: Boolean,
    onOpen: () -> Unit,
    onWatchlist: () -> Unit,
    onPosterFailed: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .bounceClick(pressedScale = 0.94f, onClick = onOpen),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = HimeEveSurface,
            shadowElevation = 0.dp,
            border = BorderStroke(0.5.dp, HimeEveLine.copy(alpha = 0.85f)),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .himeEveSharedPoster("poster_${movie.type}_${movie.id}")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                HimeEvePoster(
                    title = movie.title,
                    posterUrl = movie.image.ifBlank { movie.cover },
                    year = movie.year,
                    category = movie.genres.firstOrNull()?.title.orEmpty(),
                    type = movie.type,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    onPermanentFailure = onPosterFailed
                )
                val isNew = movie.isStrictNewRelease()
                val badgeText = when {
                    isNew -> "NEW"
                    movie.imdb in 8.0..9.9 -> "★ ${String.format(java.util.Locale.US, "%.1f", movie.imdb)}"
                    else -> "HD"
                }
                Surface(
                    modifier = Modifier.align(Alignment.TopStart).padding(5.dp),
                    color = if (isNew) Color(0xFFF02D2C) else HimeEveAccent,
                    shape = RoundedCornerShape(5.dp)
                ) {
                    Text(
                        text = badgeText,
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clickable(onClick = onWatchlist)
                        .padding(6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.44f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (isInWatchlist) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = if (isInWatchlist) "Hapus dari Koleksi" else "Simpan ke Koleksi",
                            tint = if (isInWatchlist) HimeEveAccent else Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                if (movie.type == "serie" && movie.episodeCount > 0) {
                    Surface(
                        modifier = Modifier.align(Alignment.BottomStart).padding(5.dp),
                        color = Color.Black.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(5.dp)
                    ) {
                        Text(
                            text = "Ep ${movie.episodeCount}",
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
        Text(
            text = movie.title,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = HimeEveInk,
            maxLines = 2,
            lineHeight = 15.sp,
            overflow = TextOverflow.Ellipsis
        )
        if (movie.imdb > 0.0 && movie.imdb < 10.0) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Icon(Icons.Rounded.Star, contentDescription = null, tint = HimeEveRating, modifier = Modifier.size(11.dp))
                Text(
                    text = String.format(java.util.Locale.US, "%.1f", movie.imdb),
                    fontSize = 10.sp,
                    color = HimeEveMuted
                )
            }
        }
    }
}
