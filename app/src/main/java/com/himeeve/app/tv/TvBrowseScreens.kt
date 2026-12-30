package com.himeeve.app.tv

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.DownloadService
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.himeeve.app.downloads.HimeEveDownloadManager
import com.himeeve.app.downloads.HimeEveDownloadService
import com.himeeve.app.models.ContentType
import com.himeeve.app.models.DownloadItem
import com.himeeve.app.models.DownloadStatus
import com.himeeve.app.models.FilterType
import com.himeeve.app.models.Movie
import com.himeeve.app.models.isAllowedCatalogueItem
import com.himeeve.app.utils.CustomCollection
import com.himeeve.app.utils.CustomCollectionManager
import com.himeeve.app.utils.RecommendationEngine
import com.himeeve.app.viewModel.MovieViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun TvHomeScreen(movieViewModel: MovieViewModel, navController: NavHostController) {
    val state = movieViewModel.state
    val context = LocalContext.current
    val listState = rememberLazyListState()

    val catalogue = remember(state.movies) {
        state.movies.filter { it.isAllowedCatalogueItem() }.distinctBy { "${it.type}_${it.id}" }
    }
    val featured = remember(catalogue) {
        catalogue.sortedWith(compareByDescending<Movie> { it.imdb in 0.1..9.9 }.thenByDescending { it.imdb }).take(6)
    }
    val hero = featured.firstOrNull()
    val recommendations = remember(state.lastWatchedMovie, state.recommendationPool, catalogue, state.watchlistMovies) {
        RecommendationEngine.recommend(
            lastWatched = state.lastWatchedMovie,
            candidates = (state.recommendationPool + catalogue + state.watchlistMovies).distinctBy { "${it.type}_${it.id}" },
            limit = 18
        )
    }
    val topRated = remember(catalogue) {
        catalogue.filter { it.imdb in 7.0..9.9 }.sortedByDescending { it.imdb }.take(18)
    }
    val recent = remember(catalogue) { catalogue.take(20) }

    LaunchedEffect(Unit) {
        movieViewModel.loadWatchlist(context)
        movieViewModel.loadLastWatched(context)
    }

    LaunchedEffect(listState, state.movies.size, state.isLoading, state.isEndReached) {
        val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
        if (lastVisible >= (listState.layoutInfo.totalItemsCount - 3).coerceAtLeast(0) &&
            state.movies.isNotEmpty() && !state.isLoading && !state.isEndReached
        ) {
            movieViewModel.loadNextItems()
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 38.dp, end = 36.dp, top = 28.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(30.dp)
    ) {
        item(key = "tv_hero") {
            if (hero != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(345.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF202734))
                ) {
                    AsyncImage(
                        model = hero.cover.ifBlank { hero.image },
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.horizontalGradient(
                                0f to Color(0xF50A0D16),
                                0.48f to Color(0xB00A0D16),
                                1f to Color(0x120A0D16)
                            )
                        )
                    )
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.verticalGradient(listOf(Color.Transparent, Color(0xAA0A0D16)))
                        )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .width(560.dp)
                            .padding(start = 38.dp, end = 28.dp, top = 25.dp, bottom = 25.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TextTvEyebrow(if (hero.type == "serie") "FEATURED SERIES" else "FEATURED MOVIE")
                        androidx.compose.material3.Text(
                            hero.title,
                            color = Color.White,
                            fontSize = 34.sp,
                            lineHeight = 40.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (hero.year > 0) Text(hero.year.toString(), color = Color.White.copy(alpha = 0.82f), fontSize = 14.sp)
                            if (hero.imdb > 0) Text("IMDb  ${String.format("%.1f", hero.imdb)}", color = Color(0xFFFFD27A), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(if (hero.type == "serie") "TV Series" else "Movie", color = Color.White.copy(alpha = 0.82f), fontSize = 14.sp)
                        }
                        Text(
                            hero.description,
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 14.sp,
                            lineHeight = 21.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            TvActionButton("Lihat Detail", onClick = { navController.openTvDetailsScreen(hero) }, primary = true)
                            TvActionButton(
                                "Putar",
                                onClick = {
                                    val source = hero.sources.firstOrNull { it.url.startsWith("http", true) }
                                    if (source != null) {
                                        movieViewModel.recordLastWatched(context, hero)
                                        navController.openTvPlayer(hero.title, source.url, sourcesToJson(hero.sources))
                                    }
                                },
                                enabled = hero.sources.any { it.url.startsWith("http", true) }
                            )
                        }
                    }
                }
            } else if (state.isLoading) {
                LoadingPanel("Memuat katalog…")
            } else if (state.error != null) {
                EmptyPanel("Gagal memuat katalog", state.error ?: "Periksa koneksi internetmu dan coba lagi.", "Coba lagi") {
                    movieViewModel.retryCatalog()
                }
            }
        }

        item(key = "tv_browse_controls") {
            Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextTvSection("Jelajahi")
                    Spacer(Modifier.weight(1f))
                    TvChoice("Film", state.contentType == ContentType.MOVIES) { movieViewModel.onContentTypeChanged(ContentType.MOVIES) }
                    TvChoice("Serial", state.contentType == ContentType.SERIES) { movieViewModel.onContentTypeChanged(ContentType.SERIES) }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("Urutkan", color = TvMuted, fontSize = 13.sp)
                    TvChoice("Terbaru", state.filterType == FilterType.DEFAULT) { movieViewModel.onFilterTypeSelected(FilterType.DEFAULT) }
                    TvChoice("IMDb", state.filterType == FilterType.BY_IMDB) { movieViewModel.onFilterTypeSelected(FilterType.BY_IMDB) }
                    TvChoice("Tahun", state.filterType == FilterType.BY_YEAR) { movieViewModel.onFilterTypeSelected(FilterType.BY_YEAR) }
                }
                if (state.genres.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(vertical = 6.dp)) {
                        item { TvChoice("Semua Genre", state.selectedGenreId == 0) { movieViewModel.onGenreSelected(0) } }
                        items(state.genres, key = { it.id }) { genre ->
                            TvChoice(genre.title, state.selectedGenreId == genre.id) { movieViewModel.onGenreSelected(genre.id) }
                        }
                    }
                }
            }
        }

        if (recommendations.isNotEmpty()) {
            item(key = "tv_recommendations") {
                TvMovieRow(
                    title = "Direkomendasikan untukmu",
                    subtitle = state.lastWatchedMovie?.let { "Karena kamu menonton ${it.title}" } ?: "Dipilih berdasarkan minat tontonanmu",
                    movies = recommendations,
                    onOpen = navController::openTvDetailsScreen
                )
            }
        }
        item(key = "tv_latest") {
            TvMovieRow(
                title = if (state.contentType == ContentType.MOVIES) "Baru ditambahkan" else "Serial terbaru",
                subtitle = "Koleksi terbaru di HimeEve",
                movies = recent,
                onOpen = navController::openTvDetailsScreen
            )
        }
        if (topRated.isNotEmpty()) {
            item(key = "tv_top_rated") {
                TvMovieRow("Rating tertinggi", "Pilihan terbaik berdasarkan rating", topRated, navController::openTvDetailsScreen)
            }
        }
        item(key = "tv_more") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                when {
                    state.isLoading -> LoadingPanel("Memuat lebih banyak…", Modifier.width(380.dp))
                    !state.isEndReached -> TvActionButton("Muat lebih banyak", onClick = movieViewModel::loadNextItems)
                    state.error != null -> TvActionButton("Coba lagi", onClick = movieViewModel::retryCatalog)
                }
            }
        }
    }
}

@Composable
private fun TextTvEyebrow(text: String) {
    androidx.compose.material3.Text(text, color = TvAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
}

@Composable
private fun TextTvSection(text: String) {
    androidx.compose.material3.Text(text, color = TvInk, fontSize = 22.sp, fontWeight = FontWeight.Bold)
}

@Composable
internal fun TvChoice(label: String, selected: Boolean, onClick: () -> Unit) {
    androidx.compose.material3.Surface(onClick = onClick, color = Color.Transparent) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (selected) Color(0xFFFFF0E3) else TvPanelSoft)
                .border(1.dp, if (selected) TvAccent.copy(alpha = 0.85f) else Color(0xFFD5DAE2), RoundedCornerShape(50))
                .padding(horizontal = 15.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.material3.Text(
                label,
                color = if (selected) TvAccent else TvInk,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Composable
fun TvSearchScreen(movieViewModel: MovieViewModel, navController: NavHostController) {
    val state = movieViewModel.state
    val context = LocalContext.current
    var selectedType by rememberSaveable { mutableStateOf("Semua") }
    val fieldRequester = remember { FocusRequester() }
    var searchFieldFocused by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val results = remember(state.searchResults, selectedType) {
        state.searchResults.filter { poster ->
            when (selectedType) {
                "Film" -> poster.type == "movie"
                "Serial" -> poster.type == "serie"
                else -> true
            }
        }.map { it.toMovie() }
    }
    LaunchedEffect(Unit) {
        movieViewModel.loadWatchlist(context)
        withFrameNanos { }
        runCatching { fieldRequester.requestFocus() }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(start = 42.dp, end = 40.dp, top = 38.dp, bottom = 30.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        TvPageHeader("Cari", "Temukan film, anime, dan tokusatsu")
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(62.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(TvPanel)
                    .border(
                        width = if (searchFieldFocused) 2.dp else 1.dp,
                        color = if (searchFieldFocused) TvAccent else Color(0xFFD5DAE2),
                        shape = RoundedCornerShape(15.dp)
                    )
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = TvMuted, modifier = Modifier.size(24.dp))
                    Box(Modifier.weight(1f)) {
                        if (state.searchQuery.isBlank()) {
                            androidx.compose.material3.Text("Cari film, anime, atau serial…", color = TvMuted, fontSize = 17.sp)
                        }
                        BasicTextField(
                            value = state.searchQuery,
                            onValueChange = movieViewModel::onSearchQueryChanged,
                            modifier = Modifier.fillMaxWidth().focusRequester(fieldRequester).onFocusChanged { searchFieldFocused = it.isFocused },
                            singleLine = true,
                            textStyle = TextStyle(color = TvInk, fontSize = 18.sp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = {
                                movieViewModel.submitSearch(state.searchQuery)
                                keyboard?.hide()
                            })
                        )
                    }
                }
            }
            TvActionButton("Cari", onClick = {
                movieViewModel.submitSearch(state.searchQuery)
                keyboard?.hide()
            }, primary = true)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Tampilkan", color = TvMuted, fontSize = 13.sp)
            TvChoice("Semua", selectedType == "Semua") { selectedType = "Semua" }
            TvChoice("Film", selectedType == "Film") { selectedType = "Film" }
            TvChoice("Serial", selectedType == "Serial") { selectedType = "Serial" }
            Spacer(Modifier.weight(1f))
            androidx.compose.material3.Text(
                when {
                    state.isSearchLoading && results.isEmpty() -> "Mencari…"
                    state.isSearchLoading -> "${results.size} hasil (memuat sumber lain…)"
                    state.searchQuery.isBlank() -> "Ketik judul untuk mulai mencari"
                    else -> "${results.size} hasil"
                },
                color = TvMuted,
                fontSize = 13.sp
            )
        }
        when {
            state.isSearchLoading && results.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { androidx.compose.material3.Text("Mencari di seluruh sumber…", color = TvMuted) }
            state.searchError != null -> EmptyPanel("Pencarian gagal", state.searchError ?: "Silakan coba lagi.", "Coba lagi") { movieViewModel.submitSearch(state.searchQuery) }
            state.searchQuery.isBlank() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = TvAccent, modifier = Modifier.size(42.dp))
                    androidx.compose.material3.Text("Temukan tontonan favoritmu", color = TvInk, fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
                    androidx.compose.material3.Text("Pilih kolom pencarian untuk membuka keyboard TV.", color = TvMuted, fontSize = 14.sp)
                }
            }
            results.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                androidx.compose.material3.Text("Tidak ada hasil untuk “${state.searchQuery}”", color = TvMuted, fontSize = 18.sp)
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 25.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                items(results.chunked(5), key = { row -> row.firstOrNull()?.let { "row_${it.type}_${it.id}" } ?: "empty" }) { row ->
                    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(15.dp)) {
                        items(row, key = { "${it.type}_${it.id}" }) { movie ->
                            TvPosterCard(movie, onOpen = { navController.openTvDetailsScreen(movie) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TvLibraryScreen(movieViewModel: MovieViewModel, navController: NavHostController) {
    val context = LocalContext.current
    val state = movieViewModel.state
    var selectedTab by rememberSaveable { mutableStateOf("Watchlist") }
    var collections by remember { mutableStateOf(CustomCollectionManager.getCollections(context)) }
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }
    var newCollectionName by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(Unit) { movieViewModel.loadWatchlist(context); collections = CustomCollectionManager.getCollections(context) }

    Column(Modifier.fillMaxSize().padding(start = 42.dp, end = 40.dp, top = 38.dp, bottom = 30.dp)) {
        TvPageHeader("Koleksi Anda", "Simpan film dan daftar putar khusus dalam satu tempat")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            TvChoice("Daftar Tonton", selectedTab == "Watchlist") { selectedTab = "Watchlist" }
            TvChoice("Koleksi", selectedTab == "Collections") { selectedTab = "Collections" }
            Spacer(Modifier.weight(1f))
            if (selectedTab == "Collections") TvActionButton("Koleksi Baru", onClick = { newCollectionName = ""; showCreateDialog = true }, primary = true)
        }
        if (selectedTab == "Watchlist") {
            val movies = state.watchlistMovies.filter { it.type == "movie" }
            val series = state.watchlistMovies.filter { it.type == "serie" }
            if (state.watchlistMovies.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyPanel("Daftar tontonan masih kosong", "Buka judul lalu pilih Tambah ke Daftar Tonton untuk menyimpannya di sini.", "Cari Judul") {
                        navController.navigate("tv/search") { launchSingleTop = true }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 20.dp, bottom = 35.dp),
                    verticalArrangement = Arrangement.spacedBy(27.dp)
                ) {
                    item { TvMovieRow("Film", movies = movies, onOpen = navController::openTvDetailsScreen) }
                    item { TvMovieRow("Serial & Anime", movies = series, onOpen = navController::openTvDetailsScreen) }
                }
            }
        } else {
            if (collections.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyPanel("Buat koleksi pertamamu", "Kelompokkan judul untuk malam minggu, anime favorit, atau daftar tonton.", "Buat Koleksi") {
                        newCollectionName = ""
                        showCreateDialog = true
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 20.dp, bottom = 35.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(collections, key = { it.id }) { collection ->
                        CollectionListItem(collection) { navController.openTvCollection(collection.id) }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        Dialog(onDismissRequest = { showCreateDialog = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Column(
                modifier = Modifier.width(520.dp).clip(RoundedCornerShape(22.dp)).background(TvPanel).padding(28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                androidx.compose.material3.Text("Koleksi Baru", color = TvInk, style = androidx.compose.material3.MaterialTheme.typography.headlineSmall)
                BasicTextField(
                    value = newCollectionName,
                    onValueChange = { newCollectionName = it.take(36) },
                    modifier = Modifier.fillMaxWidth().background(TvPanelSoft, RoundedCornerShape(11.dp)).padding(16.dp),
                    singleLine = true,
                    textStyle = TextStyle(color = TvInk, fontSize = 17.sp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TvActionButton("Batal", onClick = { showCreateDialog = false })
                    TvActionButton("Buat", primary = true, onClick = {
                        val created = CustomCollectionManager.createCollection(context, newCollectionName)
                        if (created != null) {
                            collections = CustomCollectionManager.getCollections(context)
                            showCreateDialog = false
                        } else {
                            Toast.makeText(context, "Nama kosong atau sudah dipakai.", Toast.LENGTH_SHORT).show()
                        }
                    }, enabled = newCollectionName.isNotBlank())
                }
            }
        }
    }
}

@Composable
fun TvCollectionScreen(collectionId: String, navController: NavHostController) {
    val context = LocalContext.current
    val backFocus = remember(collectionId) { FocusRequester() }
    var collection by remember(collectionId) { mutableStateOf(CustomCollectionManager.getCollection(context, collectionId)) }
    LaunchedEffect(collectionId) {
        collection = CustomCollectionManager.getCollection(context, collectionId)
        withFrameNanos { }
        runCatching { backFocus.requestFocus() }
    }
    Column(Modifier.fillMaxSize().padding(start = 42.dp, end = 40.dp, top = 38.dp, bottom = 30.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                TvPageHeader(collection?.name ?: "Koleksi", "${collection?.movies?.size ?: 0} judul tersimpan")
            }
            TvActionButton("Kembali ke Koleksi", onClick = { navController.popBackStack() }, modifier = Modifier.focusRequester(backFocus))
        }
        val movies = collection?.movies.orEmpty()
        if (movies.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyPanel("Belum ada judul di koleksi ini", "Buka film atau serial lalu tambahkan ke koleksi ini.", "Jelajahi") {
                    navController.navigate("tv/search") { launchSingleTop = true }
                }
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 30.dp)) {
                item { TvMovieRow("Judul Tersimpan", movies = movies, onOpen = navController::openTvDetailsScreen) }
            }
        }
    }
}

@Composable
private fun CollectionListItem(collection: CustomCollection, onClick: () -> Unit) {
    androidx.compose.material3.Surface(onClick = onClick, modifier = Modifier.fillMaxWidth(), color = Color.Transparent) {
        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(TvPanel).padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(15.dp)
        ) {
            Icon(Icons.Rounded.CollectionsBookmark, contentDescription = null, tint = TvAccent, modifier = Modifier.size(26.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                androidx.compose.material3.Text(collection.name, color = TvInk, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                androidx.compose.material3.Text("${collection.movies.size} judul", color = TvMuted, fontSize = 13.sp)
            }
            androidx.compose.material3.Text("Buka  ›", color = TvAccent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun TvDownloadsScreen(navController: NavHostController) {
    val context = LocalContext.current
    val managerResult = remember(context) { runCatching { HimeEveDownloadManager.getDownloadManager(context) } }
    var downloads by remember { mutableStateOf<List<DownloadItem>>(emptyList()) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var refresh by remember { mutableIntStateOf(0) }

    LaunchedEffect(refresh, managerResult) {
        if (managerResult.isFailure) {
            loadError = managerResult.exceptionOrNull()?.message ?: "Unduhan belum dapat diinisialisasi"
            loading = false
            return@LaunchedEffect
        }
        var foregroundRequested = false
        while (true) {
            val result = withContext(Dispatchers.IO) { runCatching { HimeEveDownloadManager.getDownloads(context) } }
            result.onSuccess { list ->
                downloads = list
                loadError = null
                val pending = list.any { it.status in setOf(DownloadStatus.QUEUED, DownloadStatus.DOWNLOADING, DownloadStatus.RESTARTING) }
                if (!pending) foregroundRequested = false
                else if (!foregroundRequested) {
                    foregroundRequested = true
                    runCatching { DownloadService.startForeground(context, HimeEveDownloadService::class.java) }
                }
            }.onFailure { loadError = it.message ?: "Gagal memuat daftar unduhan" }
            loading = false
            delay(1800)
        }
    }

    Column(Modifier.fillMaxSize().padding(start = 42.dp, end = 40.dp, top = 38.dp, bottom = 30.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { TvPageHeader("Unduhan", "Tontonan offline Anda · ${downloads.size} item") }
            TvActionButton("Muat ulang", onClick = { loading = true; refresh++ })
        }
        when {
            loading && downloads.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingPanel("Membaca daftar unduhan…") }
            loadError != null && downloads.isEmpty() -> EmptyPanel("Unduhan tidak tersedia", loadError ?: "Silakan coba lagi.", "Coba lagi") { loading = true; refresh++ }
            downloads.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyPanel("Belum ada unduhan", "Buka judul, pilih sumber video, lalu tekan Unduh untuk menonton offline.", "Cari Judul") {
                    navController.navigate("tv/search") { launchSingleTop = true }
                }
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 35.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(downloads, key = { it.id }) { item ->
                    TvDownloadRow(
                        item = item,
                        onPlay = {
                            navController.openTvPlayer(
                                title = item.title,
                                url = item.url,
                                sourcesJson = sourcesToJson(listOf(com.himeeve.app.models.Source(0, item.quality, item.type, item.url))),
                                offline = true
                            )
                        },
                        onPause = { action { HimeEveDownloadManager.pause(context, item.id) }; refresh++ },
                        onResume = { action { HimeEveDownloadManager.resume(context, item.id) }; refresh++ },
                        onRetry = { action { HimeEveDownloadManager.retry(context, item) }; refresh++ },
                        onRemove = { action { HimeEveDownloadManager.remove(context, item.id) }; refresh++ }
                    )
                }
            }
        }
    }
}

@Composable
private fun TvDownloadRow(
    item: DownloadItem,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRetry: () -> Unit,
    onRemove: () -> Unit
) {
    androidx.compose.material3.Surface(modifier = Modifier.fillMaxWidth(), color = Color.Transparent) {
        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(TvPanel).padding(15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            AsyncImage(model = item.posterUrl, contentDescription = null, modifier = Modifier.width(76.dp).aspectRatio(0.68f).clip(RoundedCornerShape(8.dp)).background(TvPanelSoft), contentScale = ContentScale.Crop)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                androidx.compose.material3.Text(item.title, color = TvInk, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                androidx.compose.material3.Text("${item.quality}  ·  ${item.status.name.lowercase().replace('_', ' ')}", color = TvMuted, fontSize = 13.sp)
                if (item.status == DownloadStatus.DOWNLOADING || item.status == DownloadStatus.QUEUED) {
                    TvProgressBar(
                        progress = item.percentDownloaded / 100f,
                        modifier = Modifier.width(240.dp),
                        barHeight = 5.dp
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (item.status == DownloadStatus.COMPLETED) TvActionButton("Putar", onPlay, primary = true)
                if (item.status == DownloadStatus.DOWNLOADING || item.status == DownloadStatus.QUEUED) TvActionButton("Jeda", onPause)
                if (item.status == DownloadStatus.PAUSED) TvActionButton("Lanjutkan", onResume)
                if (item.status == DownloadStatus.FAILED) TvActionButton("Coba lagi", onRetry)
                TvActionButton("Hapus", onRemove)
            }
        }
    }
}

@Composable
internal fun LoadingPanel(message: String, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth().padding(25.dp), contentAlignment = Alignment.Center) {
        androidx.compose.material3.Text(message, color = TvMuted, fontSize = 15.sp)
    }
}

@Composable
internal fun EmptyPanel(title: String, description: String, action: String, onAction: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(13.dp), modifier = Modifier.width(520.dp).padding(24.dp)) {
        androidx.compose.material3.Text(title, color = TvInk, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        androidx.compose.material3.Text(description, color = TvMuted, fontSize = 15.sp, lineHeight = 22.sp)
        TvActionButton(action, onAction, primary = true)
    }
}

private fun action(block: () -> Unit) {
    runCatching(block).onFailure { error ->
        // Download errors are surfaced through the next refreshed state and Android's UI.
        error.printStackTrace()
    }
}

fun sourcesToJson(sources: List<com.himeeve.app.models.Source>): String =
    org.json.JSONArray().apply {
        sources.filter { it.url.startsWith("http://", true) || it.url.startsWith("https://", true) }.forEach { source ->
            put(org.json.JSONObject().apply {
                put("id", source.id)
                put("quality", source.quality)
                put("type", source.type)
                put("url", source.url)
            })
        }
    }.toString()
