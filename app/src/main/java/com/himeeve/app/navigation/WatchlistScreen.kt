package com.himeeve.app.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import com.himeeve.app.ui.components.AppText as Text
import com.himeeve.app.ui.components.HimeEvePoster
import com.himeeve.app.ui.components.bounceClick
import com.himeeve.app.ui.components.himeEveSharedPoster
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import coil.compose.AsyncImage
import com.himeeve.app.models.Movie
import com.himeeve.app.ui.theme.HimeEveAccent
import com.himeeve.app.ui.theme.HimeEveAccentSoft
import com.himeeve.app.ui.theme.HimeEveBackground
import com.himeeve.app.ui.theme.HimeEveInk
import com.himeeve.app.ui.theme.HimeEveLine
import com.himeeve.app.ui.theme.HimeEveMuted
import com.himeeve.app.ui.theme.HimeEveSurface
import com.himeeve.app.ui.theme.HimeEveSurfaceSoft
import com.himeeve.app.utils.CustomCollection
import com.himeeve.app.utils.CustomCollectionManager
import com.himeeve.app.viewModel.MovieViewModel

private enum class LibraryTab(val label: String) {
    WATCHLIST("Daftar Tonton"), COLLECTIONS("Koleksi")
}

@Composable
fun WatchlistScreen(navController: NavController, movieViewModel: MovieViewModel) {
    val context = LocalContext.current
    val backStackEntry by navController.currentBackStackEntryAsState()
    val saved = movieViewModel.state.watchlistMovies
    val brokenIds = movieViewModel.state.brokenPosterIds
    val movies = remember(saved, brokenIds) { saved.filter { it.type == "movie" && "${it.type}_${it.id}" !in brokenIds } }
    val series = remember(saved, brokenIds) { saved.filter { it.type == "serie" && "${it.type}_${it.id}" !in brokenIds } }
    var selectedTab by rememberSaveable { mutableStateOf(LibraryTab.WATCHLIST.name) }
    var collections by remember { mutableStateOf(CustomCollectionManager.getCollections(context)) }
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }
    var collectionName by rememberSaveable { mutableStateOf("") }
    var nameError by remember { mutableStateOf<String?>(null) }

    fun refreshCollections() {
        collections = CustomCollectionManager.getCollections(context)
    }

    LaunchedEffect(Unit) { movieViewModel.loadWatchlist(context) }
    // Refresh when returning from a collection or title detail screen.
    LaunchedEffect(backStackEntry) { refreshCollections() }

    Scaffold(
        containerColor = HimeEveBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 18.dp, top = 18.dp, bottom = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Koleksi Anda", color = HimeEveInk, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("Semua tontonan yang kamu simpan dalam satu tempat.", color = HimeEveMuted, style = MaterialTheme.typography.bodySmall)
                }
                Surface(
                    shape = CircleShape,
                    color = HimeEveSurface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, HimeEveLine.copy(alpha = 0.72f)),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.CollectionsBookmark, contentDescription = "Koleksi Anda", tint = HimeEveAccent, modifier = Modifier.size(20.dp))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).clip(RoundedCornerShape(15.dp)).background(HimeEveSurfaceSoft).padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LibraryTab.entries.forEach { tab ->
                    val selected = selectedTab == tab.name
                    val tabColor by animateColorAsState(
                        targetValue = if (selected) HimeEveAccent else Color.Transparent,
                        label = "library-tab-color"
                    )
                    Surface(
                        modifier = Modifier.weight(1f).height(43.dp).clip(RoundedCornerShape(12.dp)).clickable { selectedTab = tab.name },
                        color = tabColor,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                tab.label,
                                color = if (selected) Color.White else HimeEveMuted,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = selectedTab,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "library-content"
            ) { target ->
                if (target == LibraryTab.WATCHLIST.name) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 22.dp, bottom = 104.dp),
                        verticalArrangement = Arrangement.spacedBy(27.dp)
                    ) {
                        item(key = "watchlist_movies") {
                            WatchlistSection(
                                title = "Film",
                                subtitle = "Daftar film untuk ditonton nanti",
                                icon = { Icon(Icons.Rounded.Movie, contentDescription = null, tint = HimeEveAccent, modifier = Modifier.size(19.dp)) },
                                movies = movies,
                                emptyMessage = "Film yang kamu simpan akan muncul di sini",
                                onOpen = { movie -> openDetails(navController, movie) },
                                onRemove = { movieViewModel.toggleWatchlist(context, it) }
                            )
                        }
                        item(key = "watchlist_series") {
                            WatchlistSection(
                                title = "Serial & Anime",
                                subtitle = "Serial yang siap kamu lanjutkan",
                                icon = { Icon(Icons.Rounded.Tv, contentDescription = null, tint = HimeEveAccent, modifier = Modifier.size(19.dp)) },
                                movies = series,
                                emptyMessage = "Serial yang kamu simpan akan muncul di sini",
                                onOpen = { movie -> openDetails(navController, movie) },
                                onRemove = { movieViewModel.toggleWatchlist(context, it) }
                            )
                        }
                        if (movies.isEmpty() && series.isEmpty()) {
                            item(key = "watchlist_empty_cta") {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    androidx.compose.foundation.Image(
                                        painter = androidx.compose.ui.res.painterResource(id = com.himeeve.app.R.drawable.mascot_fox_sleeping),
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(110.dp)
                                    )
                                    Button(
                                        onClick = { navController.navigate("Home screen") { launchSingleTop = true } },
                                        shape = RoundedCornerShape(13.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = HimeEveAccent, contentColor = Color.White)
                                    ) {
                                        Text("Jelajahi Katalog", color = Color.White, maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 21.dp, bottom = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Daftar Buatanmu", color = HimeEveInk, style = MaterialTheme.typography.titleLarge)
                                Text("Kelompokkan judul sesuai seleramu.", color = HimeEveMuted, style = MaterialTheme.typography.bodySmall)
                            }
                            Button(
                                onClick = { collectionName = ""; nameError = null; showCreateDialog = true },
                                shape = RoundedCornerShape(13.dp),
                                contentPadding = PaddingValues(horizontal = 13.dp, vertical = 10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = HimeEveAccent, contentColor = Color.White)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Daftar Baru", style = MaterialTheme.typography.labelLarge, color = Color.White, maxLines = 1, softWrap = false)
                            }
                        }

                        if (collections.isEmpty()) {
                            CollectionEmptyState(onCreate = { showCreateDialog = true })
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 104.dp),
                                horizontalArrangement = Arrangement.spacedBy(13.dp),
                                verticalArrangement = Arrangement.spacedBy(15.dp)
                            ) {
                                items(collections, key = { it.id }) { collection ->
                                    CollectionCard(
                                        collection = collection,
                                        modifier = Modifier.animateItem(),
                                        onClick = { navController.navigate("Collection screen/${collection.id}") }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Buat Koleksi Baru", color = HimeEveInk, style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Beri nama yang mudah kamu kenali.", color = HimeEveMuted, style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = collectionName,
                        onValueChange = { collectionName = it.take(36); nameError = null },
                        singleLine = true,
                        placeholder = { Text("mis. Film akhir pekan", color = HimeEveMuted) },
                        isError = nameError != null,
                        supportingText = { nameError?.let { Text(it, color = MaterialTheme.colorScheme.error) } }
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val created = CustomCollectionManager.createCollection(context, collectionName)
                    if (created == null) {
                        nameError = "Masukkan nama koleksi yang unik."
                    } else {
                        refreshCollections()
                        showCreateDialog = false
                        selectedTab = LibraryTab.COLLECTIONS.name
                        collectionName = ""
                    }
                }, colors = ButtonDefaults.buttonColors(containerColor = HimeEveAccent, contentColor = Color.White)) {
                    Text("Buat", color = Color.White)
                }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("Batal", color = HimeEveMuted) } },
            containerColor = HimeEveSurface
        )
    }
}

@Composable
private fun WatchlistSection(
    title: String,
    subtitle: String,
    icon: @Composable () -> Unit,
    movies: List<Movie>,
    emptyMessage: String,
    onOpen: (Movie) -> Unit,
    onRemove: (Movie) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(color = HimeEveAccentSoft, shape = RoundedCornerShape(11.dp), modifier = Modifier.size(39.dp)) {
                Box(contentAlignment = Alignment.Center) { icon() }
            }
            Column(modifier = Modifier.weight(1f).padding(start = 11.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = HimeEveInk, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = HimeEveMuted)
            }
            Surface(
                color = HimeEveSurface,
                shape = RoundedCornerShape(50),
                border = androidx.compose.foundation.BorderStroke(1.dp, HimeEveLine.copy(alpha = 0.8f))
            ) {
                Text(
                    movies.size.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = HimeEveAccent,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        if (movies.isEmpty()) {
            Surface(
                color = HimeEveSurface,
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, HimeEveLine.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 19.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    Icon(Icons.Rounded.BookmarkBorder, contentDescription = null, tint = HimeEveMuted, modifier = Modifier.size(20.dp))
                    Text(emptyMessage, style = MaterialTheme.typography.bodyMedium, color = HimeEveMuted)
                }
            }
        } else {
            androidx.compose.foundation.lazy.LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                items(movies, key = { "${it.type}_${it.id}" }) { movie ->
                    WatchlistPoster(movie = movie, onOpen = { onOpen(movie) }, onRemove = { onRemove(movie) })
                }
            }
        }
    }
}

@Composable
private fun WatchlistPoster(movie: Movie, onOpen: () -> Unit, onRemove: () -> Unit) {
    Column(
        modifier = Modifier
            .width(132.dp)
            .bounceClick(pressedScale = 0.94f, onClick = onOpen),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .himeEveSharedPoster("poster_${movie.type}_${movie.id}")
                .clip(RoundedCornerShape(16.dp))
                .background(HimeEveSurfaceSoft)
        ) {
            HimeEvePoster(
                title = movie.title,
                posterUrl = movie.image.ifBlank { movie.cover },
                year = movie.year,
                category = movie.genres.firstOrNull()?.title.orEmpty(),
                type = movie.type,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            com.himeeve.app.ui.components.HimeEveRichPosterOverlay(
                title = movie.title,
                type = movie.type,
                rating = movie.imdb,
                year = movie.year,
                status = movie.status,
                episodeCount = movie.episodeCount,
                category = movie.genres.firstOrNull()?.title.orEmpty(),
                isNewRelease = false,
                hasPlayableStream = movie.hasPlayableStream,
                isInWatchlist = true,
                onWatchlistToggle = onRemove
            )
        }
        Text(movie.title, color = HimeEveInk, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            listOfNotNull(movie.year.takeIf { it > 0 }?.toString(), if (movie.type == "serie") "Serial" else "Film").joinToString(" · "),
            color = HimeEveMuted,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@Composable
private fun CollectionCard(
    collection: CustomCollection,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(HimeEveSurface)
            .bounceClick(pressedScale = 0.95f, onClick = onClick)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(142.dp).clip(RoundedCornerShape(13.dp)).background(HimeEveSurfaceSoft)) {
            val covers = collection.movies.take(4)
            when (covers.size) {
                0 -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.CollectionsBookmark, contentDescription = null, tint = HimeEveAccent, modifier = Modifier.size(32.dp))
                }
                1 -> covers.first().let { m ->
                    HimeEvePoster(
                        title = m.title,
                        posterUrl = m.image.ifBlank { m.cover },
                        year = m.year,
                        type = m.type,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
                2 -> Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    covers.forEach { m ->
                        HimeEvePoster(
                            title = m.title,
                            posterUrl = m.image.ifBlank { m.cover },
                            year = m.year,
                            type = m.type,
                            modifier = Modifier.weight(1f).fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
                else -> Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Column(Modifier.weight(1f).fillMaxSize(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        covers.take(2).forEach { m ->
                            HimeEvePoster(
                                title = m.title,
                                posterUrl = m.image.ifBlank { m.cover },
                                year = m.year,
                                type = m.type,
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                    Column(Modifier.weight(1f).fillMaxSize(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        covers.drop(2).forEach { m ->
                            HimeEvePoster(
                                title = m.title,
                                posterUrl = m.image.ifBlank { m.cover },
                                year = m.year,
                                type = m.type,
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                }
            }
            Surface(
                modifier = Modifier.align(Alignment.BottomEnd).padding(7.dp),
                color = Color.Black.copy(alpha = 0.68f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("${collection.movies.size}", color = Color.White, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(collection.name, color = HimeEveInk, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${collection.movies.size} judul", color = HimeEveMuted, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun CollectionEmptyState(onCreate: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 34.dp, vertical = 58.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(id = com.himeeve.app.R.drawable.mascot_fox_sleeping),
            contentDescription = null,
            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
            modifier = Modifier.size(128.dp)
        )
        Text("Mulai dengan Koleksi", color = HimeEveInk, style = MaterialTheme.typography.titleLarge)
        Text("Buat daftar khusus untuk maraton anime, film favorit, atau tontonan akhir pekan.", color = HimeEveMuted, style = MaterialTheme.typography.bodyMedium)
        Button(onClick = onCreate, shape = RoundedCornerShape(13.dp), colors = ButtonDefaults.buttonColors(containerColor = HimeEveAccent, contentColor = Color.White)) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(7.dp))
            Text("Buat Koleksi", color = Color.White)
        }
    }
}
