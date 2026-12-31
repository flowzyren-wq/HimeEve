package com.himeeve.app.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import com.himeeve.app.ui.components.AppText as Text
import com.himeeve.app.ui.components.PersianScriptVisualTransformation
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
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
import coil.compose.AsyncImage
import com.himeeve.app.models.Poster
import com.himeeve.app.ui.theme.HimeEveAccent
import com.himeeve.app.ui.theme.HimeEveAccentSoft
import com.himeeve.app.ui.theme.HimeEveBackground
import com.himeeve.app.ui.theme.HimeEveInk
import com.himeeve.app.ui.theme.HimeEveMuted
import com.himeeve.app.ui.theme.HimeEveRating
import com.himeeve.app.ui.theme.HimeEveSurface
import com.himeeve.app.ui.theme.HimeEveSurfaceSoft
import com.himeeve.app.viewModel.MovieViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(navController: NavController, movieViewModel: MovieViewModel) {
    val state = movieViewModel.state
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var showFilters by remember { mutableStateOf(false) }
    var selectedType by remember { mutableStateOf("Semua") }
    var selectedGenreId by remember { mutableStateOf(0) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    androidx.compose.runtime.LaunchedEffect(Unit) { movieViewModel.loadWatchlist(context) }

    val filteredResults = remember(state.searchResults, state.brokenPosterIds, selectedType, selectedGenreId, state.genres) {
        val selectedGenreTitle = state.genres.firstOrNull { it.id == selectedGenreId }?.title.orEmpty().lowercase()
        state.searchResults
            .filter {
                it.hasPlayableStream &&
                    "${it.type}_${it.id}" !in state.brokenPosterIds &&
                    com.himeeve.app.utils.StreamingContentFilter.isValidStreamingEntry(it.title, it.description) &&
                    com.himeeve.app.utils.PosterPreloader.isValidPosterUrl(it.image.ifBlank { it.cover })
            }
            .filter { poster ->
                val matchesType = when (selectedType) {
                    "Film" -> poster.isMovie()
                    "Serial" -> poster.isSeries()
                    else -> true
                }
                val matchesGenre = selectedGenreId == 0 || poster.genres.any { g ->
                    g.id == selectedGenreId ||
                        (selectedGenreTitle.isNotBlank() && g.title.lowercase().contains(selectedGenreTitle)) ||
                        (selectedGenreId == 101 && g.title.equals("Animasi", ignoreCase = true)) ||
                        (selectedGenreId == 102 && (g.title.contains("kaiju", true) || poster.title.contains("kamen rider", true) || poster.title.contains("ultraman", true) || poster.title.contains("sentai", true) || poster.title.contains("garo", true) || poster.title.contains("godzilla", true)))
                }
                matchesType && matchesGenre
            }
    }
    val activeFilterCount = (if (selectedType == "Semua") 0 else 1) + (if (selectedGenreId == 0) 0 else 1)

    Scaffold(containerColor = HimeEveBackground) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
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
                    Text("Menampilkan hasil tercepat langsung dari seluruh sumber", style = MaterialTheme.typography.bodySmall, color = HimeEveMuted)
                }
            }

            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = movieViewModel::onSearchQueryChanged,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge,
                visualTransformation = PersianScriptVisualTransformation,
                placeholder = { Text("Cari anime, film, atau tokusatsu...", color = HimeEveMuted) },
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

            androidx.compose.foundation.lazy.LazyRow(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val quickCats = listOf(0 to "Semua", 101 to "Anime", 103 to "Film", 102 to "Tokusatsu")
                items(quickCats.size, key = { quickCats[it].first }) { idx ->
                    val (gid, label) = quickCats[idx]
                    FilterChip(
                        selected = selectedGenreId == gid,
                        onClick = { selectedGenreId = gid },
                        label = { Text(label) },
                        colors = searchFilterChipColors()
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        state.searchQuery.isBlank() -> "Jelajahi"
                        state.isSearchLoading && filteredResults.isNotEmpty() -> "Hasil (${filteredResults.size}) · mencari sumber lain..."
                        state.isSearchLoading -> "Mencari stream..."
                        else -> "Hasil (${filteredResults.size})"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = HimeEveInk,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                Surface(
                    color = HimeEveSurface,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.clickable { showFilters = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(Icons.Rounded.FilterList, contentDescription = null, tint = HimeEveInk, modifier = Modifier.size(17.dp))
                        Text(if (activeFilterCount > 0) "Filter ($activeFilterCount)" else "Filter", style = MaterialTheme.typography.labelLarge, color = HimeEveInk)
                    }
                }
            }

            if (state.isSearchLoading && filteredResults.isNotEmpty()) {
                androidx.compose.material3.LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).height(2.5.dp),
                    color = HimeEveAccent,
                    trackColor = HimeEveAccentSoft
                )
            }

            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    state.searchQuery.isBlank() -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center).padding(horizontal = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(color = HimeEveAccentSoft, shape = CircleShape, modifier = Modifier.size(72.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Search, contentDescription = null, tint = HimeEveAccent, modifier = Modifier.size(32.dp))
                                }
                            }
                            Text("Mau nonton apa hari ini?", style = MaterialTheme.typography.titleLarge, color = HimeEveInk)
                            Text(
                                "Cari anime, film, atau tokusatsu, lalu pakai filter untuk hasil lebih akurat.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = HimeEveMuted
                            )
                            Spacer(Modifier.height(4.dp))
                            Text("Pencarian Populer", style = MaterialTheme.typography.labelLarge, color = HimeEveInk)
                            androidx.compose.foundation.layout.FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("Kimi no Na wa", "One Piece", "Kamen Rider", "Ultraman", "Naruto", "Godzilla").forEach { suggestion ->
                                    Surface(
                                        onClick = {
                                            movieViewModel.onSearchQueryChanged(suggestion)
                                            movieViewModel.submitSearch(suggestion)
                                        },
                                        shape = RoundedCornerShape(50),
                                        color = HimeEveSurface,
                                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                    ) {
                                        Text(
                                            suggestion,
                                            color = HimeEveInk,
                                            style = MaterialTheme.typography.labelMedium,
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
                            com.himeeve.app.ui.components.ShimmerPosterRow(count = 3)
                            com.himeeve.app.ui.components.ShimmerPosterRow(count = 3)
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
                                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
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
                                color = HimeEveMuted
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
                                    Text("Coba lagi", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                    else -> {
                        AnimatedSearchResults {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(top = 5.dp, bottom = 26.dp),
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
                                        onPosterFailed = { movieViewModel.markPosterBroken(poster.type, poster.id) }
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
                        Text("Sesuaikan jenis tayangan dan genre", style = MaterialTheme.typography.bodySmall, color = HimeEveMuted)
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
                Text("Genre", style = MaterialTheme.typography.titleMedium, color = HimeEveInk)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedGenreId == 0,
                        onClick = { selectedGenreId = 0 },
                        label = { Text("Semua genre") },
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
    onPosterFailed: () -> Unit = {}
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val cardScale by animateFloatAsState(
        targetValue = if (isPressed) 0.975f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "searchPosterPressScale"
    )
    Column(
        modifier = Modifier
            .graphicsLayer { scaleX = cardScale; scaleY = cardScale }
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
    ) {
        Card(
            shape = RoundedCornerShape(17.dp),
            colors = CardDefaults.cardColors(containerColor = HimeEveSurface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f).background(HimeEveSurfaceSoft)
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
