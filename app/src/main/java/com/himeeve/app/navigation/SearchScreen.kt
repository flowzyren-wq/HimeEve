package com.himeeve.app.navigation

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.himeeve.app.models.Poster
import com.himeeve.app.ui.components.AnimatedCounterText
import com.himeeve.app.ui.components.AppText as Text
import com.himeeve.app.ui.components.ExpressiveFilterPill
import com.himeeve.app.ui.components.PersianScriptVisualTransformation
import com.himeeve.app.ui.components.ShimmerPosterRow
import com.himeeve.app.ui.components.bounceClick
import com.himeeve.app.ui.components.himeEveSharedPoster
import com.himeeve.app.ui.theme.HimeEveAccent
import com.himeeve.app.ui.theme.HimeEveAccentSoft
import com.himeeve.app.ui.theme.HimeEveBackground
import com.himeeve.app.ui.theme.HimeEveInk
import com.himeeve.app.ui.theme.HimeEveLine
import com.himeeve.app.ui.theme.HimeEveMuted
import com.himeeve.app.ui.theme.HimeEveRating
import com.himeeve.app.ui.theme.HimeEveSurface
import com.himeeve.app.ui.theme.HimeEveSurfaceSoft
import com.himeeve.app.utils.PosterPreloader
import com.himeeve.app.utils.StreamingContentFilter
import com.himeeve.app.viewModel.MovieViewModel
import org.json.JSONArray

private const val SEARCH_HISTORY_PREFS = "himeeve_search_history"
private const val SEARCH_HISTORY_KEY = "recent_queries"

private fun loadRecentSearchQueries(context: Context): List<String> = runCatching {
    val raw = context.applicationContext
        .getSharedPreferences(SEARCH_HISTORY_PREFS, Context.MODE_PRIVATE)
        .getString(SEARCH_HISTORY_KEY, null)
        ?: return@runCatching emptyList()
    val arr = JSONArray(raw)
    List(arr.length()) { idx -> arr.optString(idx).trim() }.filter { it.isNotBlank() }
}.getOrDefault(emptyList())

private fun saveRecentSearchQuery(context: Context, query: String): List<String> {
    val clean = query.trim()
    if (clean.length < 2) return loadRecentSearchQueries(context)
    val updated = (listOf(clean) + loadRecentSearchQueries(context)
        .filterNot { it.equals(clean, ignoreCase = true) })
        .take(8)
    val arr = JSONArray().apply { updated.forEach { put(it) } }
    context.applicationContext
        .getSharedPreferences(SEARCH_HISTORY_PREFS, Context.MODE_PRIVATE)
        .edit()
        .putString(SEARCH_HISTORY_KEY, arr.toString())
        .apply()
    return updated
}

private fun clearRecentSearchQueries(context: Context): List<String> {
    context.applicationContext
        .getSharedPreferences(SEARCH_HISTORY_PREFS, Context.MODE_PRIVATE)
        .edit()
        .remove(SEARCH_HISTORY_KEY)
        .apply()
    return emptyList()
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(navController: NavController, movieViewModel: MovieViewModel) {
    val state = movieViewModel.state
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var showFilters by remember { mutableStateOf(false) }
    var selectedType by remember { mutableStateOf("Semua") }
    var selectedGenreId by remember { mutableStateOf(0) }
    var recentQueries by remember { mutableStateOf(loadRecentSearchQueries(context)) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        movieViewModel.loadWatchlist(context)
        recentQueries = loadRecentSearchQueries(context)
    }

    val filteredResults = remember(state.searchResults, state.brokenPosterIds, selectedType, selectedGenreId, state.genres) {
        val selectedGenreTitle = state.genres.firstOrNull { it.id == selectedGenreId }?.title.orEmpty().lowercase()
        state.searchResults
            .filter {
                it.hasPlayableStream &&
                    "${it.type}_${it.id}" !in state.brokenPosterIds &&
                    StreamingContentFilter.isValidStreamingEntry(it.title, it.description) &&
                    PosterPreloader.isValidPosterUrl(it.image.ifBlank { it.cover })
            }
            .filter { poster ->
                val matchesType = when (selectedType) {
                    "Film" -> poster.isMovie()
                    "Serial" -> poster.isSeries()
                    else -> true
                }
                val isDonghua = poster.genres.any { it.id == 104 || it.title.equals("Donghua", true) } ||
                    StreamingContentFilter.isDonghuaTitle(poster.title)
                val isToku = poster.genres.any { it.id == 102 || it.title.equals("Tokusatsu", true) || it.title.contains("kaiju", true) } ||
                    StreamingContentFilter.isTokusatsuTitle(poster.title)
                val matchesGenre = when (selectedGenreId) {
                    0 -> true
                    104 -> isDonghua
                    102 -> isToku
                    101 -> !isDonghua && !isToku && poster.genres.any {
                        it.id == 101 || it.title.equals("Anime", true) || it.title.equals("Animasi", true)
                    }
                    103 -> !isDonghua && !isToku && poster.genres.any {
                        it.id == 103 || it.title.equals("Film", true)
                    }
                    else -> poster.genres.any { g ->
                        g.id == selectedGenreId ||
                            (selectedGenreTitle.isNotBlank() && g.title.lowercase().contains(selectedGenreTitle))
                    }
                }
                matchesType && matchesGenre
            }
    }
    val activeFilterCount = (if (selectedType == "Semua") 0 else 1) + (if (selectedGenreId == 0) 0 else 1)

    val triggerSearch = { rawQuery: String ->
        val trimmed = rawQuery.trim()
        if (trimmed.isNotBlank()) {
            recentQueries = saveRecentSearchQuery(context, trimmed)
        }
        movieViewModel.onSearchQueryChanged(rawQuery)
        movieViewModel.submitSearch(rawQuery)
    }

    Scaffold(
        containerColor = HimeEveBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 9.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { navController.popBackStack() }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = HimeEveInk)
                }
                Column(modifier = Modifier.weight(1f).padding(start = 7.dp)) {
                    Text("Cari & Temukan", style = MaterialTheme.typography.headlineMedium, color = HimeEveInk)
                    Text("Anime, donghua, film, dan tokusatsu siap putar", style = MaterialTheme.typography.bodySmall, color = HimeEveMuted)
                }
            }

            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = movieViewModel::onSearchQueryChanged,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge,
                visualTransformation = PersianScriptVisualTransformation,
                placeholder = { Text("Cari anime, donghua, film, atau tokusatsu…", color = HimeEveMuted, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = HimeEveMuted) },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { movieViewModel.onSearchQueryChanged("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Hapus pencarian", tint = HimeEveMuted)
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    keyboardController?.hide()
                    if (state.searchQuery.isNotBlank()) {
                        recentQueries = saveRecentSearchQuery(context, state.searchQuery)
                    }
                    movieViewModel.submitSearch(state.searchQuery)
                }),
                shape = RoundedCornerShape(17.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = HimeEveAccent,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedContainerColor = HimeEveSurface,
                    unfocusedContainerColor = HimeEveSurface,
                    focusedTextColor = HimeEveInk,
                    unfocusedTextColor = HimeEveInk,
                    cursorColor = HimeEveAccent
                )
            )

            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val quickCats = listOf(0 to "Semua", 101 to "Anime", 104 to "Donghua", 103 to "Film", 102 to "Tokusatsu")
                items(quickCats, key = { it.first }) { (gid, label) ->
                    ExpressiveFilterPill(
                        label = label,
                        selected = selectedGenreId == gid,
                        onClick = { selectedGenreId = gid }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    when {
                        state.searchQuery.isBlank() ->
                            Text("Jelajahi", style = MaterialTheme.typography.titleMedium, color = HimeEveInk, maxLines = 1)
                        state.isSearchLoading && filteredResults.isEmpty() ->
                            Text("Mencari stream...", style = MaterialTheme.typography.titleMedium, color = HimeEveInk, maxLines = 1)
                        else -> {
                            Text("Hasil", style = MaterialTheme.typography.titleMedium, color = HimeEveInk, maxLines = 1)
                            AnimatedCounterText(
                                count = filteredResults.size,
                                style = MaterialTheme.typography.titleMedium,
                                color = HimeEveAccent,
                                fontWeight = FontWeight.Bold
                            )
                            if (state.isSearchLoading) {
                                Text("· sumber lain…", style = MaterialTheme.typography.bodySmall, color = HimeEveMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                Surface(
                    color = HimeEveSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.5.dp, HimeEveLine),
                    modifier = Modifier.bounceClick(pressedScale = 0.94f) { showFilters = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(Icons.Rounded.FilterList, contentDescription = null, tint = HimeEveInk, modifier = Modifier.size(17.dp))
                        Text(
                            if (activeFilterCount > 0) "Filter ($activeFilterCount)" else "Filter",
                            style = MaterialTheme.typography.labelLarge,
                            color = HimeEveInk,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            if (state.isSearchLoading && filteredResults.isNotEmpty()) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).height(2.5.dp),
                    color = HimeEveAccent,
                    trackColor = HimeEveAccentSoft
                )
            }

            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    state.searchQuery.isBlank() -> {
                        Column(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .padding(top = 12.dp, bottom = 104.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            if (recentQueries.isNotEmpty()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Rounded.History, contentDescription = null, tint = HimeEveMuted, modifier = Modifier.size(16.dp))
                                            Text("Riwayat Pencarian", style = MaterialTheme.typography.labelLarge, color = HimeEveInk)
                                        }
                                        TextButton(
                                            onClick = { recentQueries = clearRecentSearchQueries(context) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                        ) {
                                            Text("Hapus", color = HimeEveAccent, fontSize = 12.sp)
                                        }
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        recentQueries.forEach { past ->
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = HimeEveSurface,
                                                border = BorderStroke(0.5.dp, HimeEveLine),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .bounceClick(pressedScale = 0.94f) {
                                                        keyboardController?.hide()
                                                        triggerSearch(past)
                                                    }
                                            ) {
                                                Text(
                                                    past,
                                                    color = HimeEveInk,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(8.dp))
                            Surface(color = HimeEveAccentSoft, shape = CircleShape, modifier = Modifier.size(68.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Search, contentDescription = null, tint = HimeEveAccent, modifier = Modifier.size(30.dp))
                                }
                            }
                            Text("Mau nonton apa hari ini?", style = MaterialTheme.typography.titleLarge, color = HimeEveInk)
                            Text(
                                "Cari anime, donghua, film, atau tokusatsu, lalu pakai filter untuk hasil lebih akurat.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = HimeEveMuted,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Text("Pencarian Populer", style = MaterialTheme.typography.labelLarge, color = HimeEveInk)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("One Piece", "Soul Land", "Kamen Rider", "Ultraman", "Kimi no Na wa", "Godzilla").forEach { suggestion ->
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = HimeEveSurface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .bounceClick(pressedScale = 0.94f) {
                                                keyboardController?.hide()
                                                triggerSearch(suggestion)
                                            }
                                    ) {
                                        Text(
                                            suggestion,
                                            color = HimeEveInk,
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    state.isSearchLoading && filteredResults.isEmpty() -> {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            ShimmerPosterRow(count = 3)
                            ShimmerPosterRow(count = 3)
                        }
                    }
                    filteredResults.isEmpty() -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center).padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            androidx.compose.foundation.Image(
                                painter = androidx.compose.ui.res.painterResource(id = com.himeeve.app.R.drawable.mascot_hime_splash),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(116.dp)
                            )
                            Text(
                                if (state.searchError != null) "Gagal mencari judul" else "Judul tidak ditemukan",
                                style = MaterialTheme.typography.titleLarge,
                                color = HimeEveInk
                            )
                            Text(
                                state.searchError ?: if (state.searchResults.isEmpty()) "Coba kata kunci atau ejaan lain." else "Coba hapus salah satu filter aktif.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = HimeEveMuted,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (activeFilterCount > 0) {
                                    TextButton(onClick = { selectedType = "Semua"; selectedGenreId = 0 }) {
                                        Text("Hapus filter", color = HimeEveAccent)
                                    }
                                }
                                Button(
                                    onClick = { movieViewModel.submitSearch(state.searchQuery) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = HimeEveAccent, contentColor = Color.White)
                                ) {
                                    Text("Coba lagi", fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                    else -> {
                        AnimatedSearchResults {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(top = 5.dp, bottom = 104.dp),
                                horizontalArrangement = Arrangement.spacedBy(13.dp),
                                verticalArrangement = Arrangement.spacedBy(17.dp)
                            ) {
                                items(filteredResults, key = { "${it.type}_${it.id}" }) { poster ->
                                    SearchPosterCard(
                                        poster = poster,
                                        isInWatchlist = movieViewModel.isInWatchlist(poster.id, poster.type),
                                        onClick = {
                                            openDetails(
                                                navController = navController,
                                                type = poster.type,
                                                id = poster.id,
                                                title = poster.title,
                                                poster = poster.image.ifBlank { poster.cover }
                                            )
                                        },
                                        onWatchlist = { movieViewModel.toggleWatchlist(context, poster.toMovie()) },
                                        onPosterFailed = { movieViewModel.markPosterBroken(poster.type, poster.id) },
                                        modifier = Modifier.animateItem()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFilters) {
        ModalBottomSheet(
            onDismissRequest = { showFilters = false },
            sheetState = sheetState,
            containerColor = HimeEveSurface
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(17.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Filter hasil", style = MaterialTheme.typography.headlineSmall, color = HimeEveInk)
                        Text("Sesuaikan jenis tayangan dan kategori", style = MaterialTheme.typography.bodySmall, color = HimeEveMuted)
                    }
                    TextButton(onClick = { selectedType = "Semua"; selectedGenreId = 0 }) {
                        Text("Atur Ulang", color = HimeEveAccent)
                    }
                }
                Text("Jenis konten", style = MaterialTheme.typography.titleMedium, color = HimeEveInk)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Semua", "Film", "Serial").forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = { Text(type) },
                            colors = searchFilterChipColors()
                        )
                    }
                }
                Text("Kategori", style = MaterialTheme.typography.titleMedium, color = HimeEveInk)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedGenreId == 0,
                        onClick = { selectedGenreId = 0 },
                        label = { Text("Semua") },
                        colors = searchFilterChipColors()
                    )
                    state.genres.forEach { genre ->
                        FilterChip(
                            selected = selectedGenreId == genre.id,
                            onClick = { selectedGenreId = genre.id },
                            label = { Text(genre.title) },
                            colors = searchFilterChipColors()
                        )
                    }
                }
                Button(
                    onClick = { showFilters = false },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = HimeEveAccent, contentColor = MaterialTheme.colorScheme.onPrimary)
                ) {
                    Text("Tampilkan ${filteredResults.size} hasil", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun SearchPosterCard(
    poster: Poster,
    isInWatchlist: Boolean,
    onClick: () -> Unit,
    onWatchlist: () -> Unit,
    onPosterFailed: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.bounceClick(pressedScale = 0.94f, onClick = onClick)
    ) {
        Surface(
            shape = RoundedCornerShape(17.dp),
            color = HimeEveSurface,
            shadowElevation = 0.dp,
            border = BorderStroke(0.5.dp, HimeEveLine.copy(alpha = 0.85f)),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .himeEveSharedPoster("poster_${poster.type}_${poster.id}")
        ) {
            Box(
                modifier = Modifier.fillMaxSize().background(HimeEveSurfaceSoft)
            ) {
                com.himeeve.app.ui.components.HimeEvePoster(
                    title = poster.title,
                    posterUrl = poster.image,
                    year = poster.year,
                    category = poster.genres.firstOrNull()?.title.orEmpty(),
                    type = poster.type,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    showFallbackArtwork = false,
                    onPermanentFailure = onPosterFailed
                )
                Surface(
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                    shape = RoundedCornerShape(7.dp),
                    color = HimeEveAccent
                ) {
                    Text(
                        "SIAP TONTON",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
                IconButton(
                    onClick = onWatchlist,
                    modifier = Modifier.align(Alignment.TopEnd).padding(7.dp).size(36.dp)
                        .clip(CircleShape).background(Color.Black.copy(alpha = 0.48f))
                ) {
                    Icon(
                        if (isInWatchlist) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = if (isInWatchlist) "Remove from Watchlist" else "Add to Watchlist",
                        tint = if (isInWatchlist) HimeEveAccent else Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
        Text(
            poster.title,
            style = MaterialTheme.typography.titleSmall,
            color = HimeEveInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 9.dp, start = 2.dp)
        )
        Row(
            modifier = Modifier.padding(top = 4.dp, start = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (poster.imdb > 0.0) {
                Icon(Icons.Rounded.Star, contentDescription = "IMDb rating", tint = HimeEveRating, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
                Text(String.format(java.util.Locale.US, "%.1f", poster.imdb), color = HimeEveMuted, style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.width(8.dp))
            }
            if (poster.year > 0) Text(poster.year.toString(), color = HimeEveMuted, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun AnimatedSearchResults(content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = true,
        enter = fadeIn() + slideInVertically { it / 14 }
    ) {
        content()
    }
}

@Composable
private fun searchFilterChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = HimeEveAccent,
    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
    containerColor = HimeEveSurfaceSoft,
    labelColor = HimeEveMuted,
    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
)
