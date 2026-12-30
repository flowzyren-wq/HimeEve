package com.himeeve.app.tv

import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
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
import com.himeeve.app.models.Episode
import com.himeeve.app.models.Movie
import com.himeeve.app.models.Season
import com.himeeve.app.models.Source
import com.himeeve.app.providers.ProviderManager
import com.himeeve.app.utils.CustomCollectionManager
import com.himeeve.app.utils.EpisodeProgress
import com.himeeve.app.utils.EpisodeTrackerManager
import com.himeeve.app.utils.EpisodeTrackingLaunch
import com.himeeve.app.viewModel.MovieViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun TvDetailsScreen(
    movie: Movie?,
    movieViewModel: MovieViewModel,
    navController: NavHostController
) {
    val context = LocalContext.current
    if (movie == null || movie.id <= 0) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            EmptyPanel("Title unavailable", "The title information could not be restored. Go back and open it again.", "Go back") {
                navController.popBackStack()
            }
        }
        return
    }

    val state = movieViewModel.state
    val isSeries = movie.type == "serie"
    var selectedSeasonIndex by rememberSaveable(movie.id) { mutableIntStateOf(0) }
    var showCollectionDialog by rememberSaveable(movie.id) { mutableStateOf(false) }
    var collections by remember(movie.id) { mutableStateOf(CustomCollectionManager.getCollections(context)) }
    val firstActionFocus = remember(movie.id) { FocusRequester() }

    val scope = rememberCoroutineScope()
    var resolvedMovieSources by remember(movie.id) { mutableStateOf<List<Source>>(emptyList()) }
    var isResolvingEpisodeId by remember(movie.id) { mutableStateOf<Int?>(null) }

    LaunchedEffect(movie.id) {
        withFrameNanos { }
        runCatching { firstActionFocus.requestFocus() }
    }

    LaunchedEffect(movie.id, isSeries) {
        movieViewModel.loadWatchlist(context)
        movieViewModel.loadMovieDetails(movie.id, isSeries)
        if (isSeries) {
            movieViewModel.refreshEpisodeProgress(context, movie.id)
        } else if (validSources(movie.sources).isEmpty() && ProviderManager.ownsId(movie.id)) {
            resolvedMovieSources = withContext(Dispatchers.IO) {
                runCatching { ProviderManager.resolveSources(movie.id) }.getOrDefault(emptyList())
            }
        }
    }

    val selectedSeason = state.seasons.getOrNull(selectedSeasonIndex)
    val watchlisted = movieViewModel.isInWatchlist(movie.id, movie.type)
    val posterUrl = movie.cover.ifBlank { movie.image }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 42.dp, end = 42.dp, top = 28.dp, bottom = 50.dp),
        verticalArrangement = Arrangement.spacedBy(26.dp)
    ) {
        item(key = "tv_detail_hero") {
            Box(
                modifier = Modifier.fillMaxWidth().height(370.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xFFEAECEF))
            ) {
                AsyncImage(
                    model = movie.cover.ifBlank { movie.image },
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.horizontalGradient(listOf(Color(0xF50A0D16), Color(0xD90A0D16), Color(0x400A0D16)))
                    )
                )
                Row(
                    modifier = Modifier.fillMaxSize().padding(30.dp),
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = movie.image.ifBlank { movie.cover },
                        contentDescription = movie.title,
                        modifier = Modifier.width(220.dp).aspectRatio(0.68f).clip(RoundedCornerShape(13.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        androidx.compose.material3.Text(if (isSeries) "DETAIL SERIAL" else "DETAIL FILM", color = TvAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                        androidx.compose.material3.Text(
                            movie.title,
                            color = Color.White,
                            fontSize = 33.sp,
                            lineHeight = 39.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(13.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (movie.year > 0) androidx.compose.material3.Text(movie.year.toString(), color = TvMuted, fontSize = 14.sp)
                            if (movie.imdb > 0) {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = Color(0xFFF2B544), modifier = Modifier.size(16.dp))
                                androidx.compose.material3.Text("${String.format("%.1f", movie.imdb)} IMDb", color = Color(0xFFFFD27A), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            }
                            androidx.compose.material3.Text(if (isSeries) "Serial TV" else "Film", color = TvMuted, fontSize = 14.sp)
                        }
                        if (movie.genres.isNotEmpty()) {
                            androidx.compose.material3.Text(movie.genres.joinToString("  ·  ") { it.title }, color = Color.White.copy(alpha = 0.78f), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        androidx.compose.material3.Text(
                            movie.description.ifBlank { "Deskripsi untuk judul ini belum tersedia." },
                            color = Color.White.copy(alpha = 0.76f),
                            fontSize = 14.sp,
                            lineHeight = 21.sp,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TvActionButton(
                                if (watchlisted) "Hapus dari Daftar Tonton" else "Tambah ke Daftar Tonton",
                                onClick = { movieViewModel.toggleWatchlist(context, movie) },
                                primary = true,
                                modifier = Modifier.focusRequester(firstActionFocus)
                            )
                            TvActionButton("Tambah ke Koleksi", onClick = {
                                collections = CustomCollectionManager.getCollections(context)
                                showCollectionDialog = true
                            })
                        }
                    }
                }
            }
        }

        if (!isSeries) {
            item(key = "tv_movie_sources") {
                val displaySources = remember(movie.sources, resolvedMovieSources) {
                    (validSources(movie.sources) + validSources(resolvedMovieSources)).distinctBy { it.url }
                }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    TvSectionTitle("Sumber Video Tersedia", "Pilih kualitas untuk diputar atau diunduh")
                    if (displaySources.isEmpty()) {
                        EmptyInline("Belum ada sumber video yang dapat diputar untuk judul ini.")
                    } else {
                        displaySources.forEach { source ->
                            TvSourceRow(
                                source = source,
                                title = movie.title,
                                posterUrl = posterUrl,
                                onPlay = {
                                    movieViewModel.recordLastWatched(context, movie)
                                    navController.openTvPlayer(movie.title, source.url, sourcesToJson(displaySources))
                                },
                                onDownload = { startDownload(context, movie.title, source, posterUrl) }
                            )
                        }
                    }
                }
            }
        } else {
            item(key = "tv_series_header") {
                TvSectionTitle("Daftar Episode", "Pilih season lalu pilih episode untuk diputar")
            }
            if (state.isDetailsLoading) {
                item(key = "tv_series_loading") { LoadingPanel("Memuat season dan episode…") }
            } else if (state.seasons.isEmpty()) {
                item(key = "tv_series_empty") {
                    EmptyInline(state.detailsError ?: "Belum ada episode tersedia untuk serial ini.")
                }
            } else {
                item(key = "tv_season_selector") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        state.seasons.forEachIndexed { index, season ->
                            TvChoice(season.title.ifBlank { "Season ${index + 1}" }, selectedSeasonIndex == index) {
                                selectedSeasonIndex = index
                            }
                        }
                    }
                }
                if (selectedSeason != null) {
                    itemsIndexed(selectedSeason.episodes, key = { index, episode -> "${movie.id}_${selectedSeason.id}_${episode.id}_$index" }) { index, episode ->
                        val tracking = EpisodeTrackerManager.trackingFor(
                            seriesId = movie.id,
                            seriesTitle = movie.title,
                            seriesPoster = posterUrl,
                            season = selectedSeason,
                            seasonNumber = selectedSeasonIndex + 1,
                            episode = episode,
                            episodeNumber = index + 1
                        )
                        val progress = state.episodeProgress[tracking.progressKey]
                        TvEpisodeRow(
                            episode = episode,
                            episodeNumber = index + 1,
                            progress = progress,
                            isResolving = isResolvingEpisodeId == episode.id,
                            onPlay = { preResolved ->
                                if (preResolved != null) {
                                    movieViewModel.recordLastWatched(context, movie)
                                    navController.openTvPlayer(
                                        title = "${movie.title} · ${episode.title}",
                                        url = preResolved.url,
                                        sourcesJson = sourcesToJson(episode.sources),
                                        tracking = tracking
                                    )
                                } else if (isResolvingEpisodeId == null && ProviderManager.ownsId(episode.id)) {
                                    scope.launch {
                                        isResolvingEpisodeId = episode.id
                                        val resolved = withContext(Dispatchers.IO) {
                                            runCatching { ProviderManager.resolveSources(episode.id) }.getOrDefault(emptyList())
                                        }
                                        isResolvingEpisodeId = null
                                        val usable = validSources(resolved)
                                        if (usable.isNotEmpty()) {
                                            movieViewModel.updateEpisodeSources(episode.id, resolved)
                                            movieViewModel.recordLastWatched(context, movie)
                                            navController.openTvPlayer(
                                                title = "${movie.title} · ${episode.title}",
                                                url = usable.first().url,
                                                sourcesJson = sourcesToJson(usable),
                                                tracking = tracking
                                            )
                                        } else {
                                            Toast.makeText(context, "No playable stream available yet.", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            },
                            onDownload = { source -> startDownload(context, episode.title, source, episode.image.ifBlank { posterUrl }) },
                            onToggleWatched = { movieViewModel.setEpisodeWatched(context, tracking, progress?.watched != true) }
                        )
                    }
                }
            }
        }
    }

    if (showCollectionDialog) {
        Dialog(onDismissRequest = { showCollectionDialog = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Column(
                modifier = Modifier.width(560.dp).clip(RoundedCornerShape(22.dp)).background(TvPanel).padding(28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                androidx.compose.material3.Text("Tambah ke Koleksi", color = TvInk, style = androidx.compose.material3.MaterialTheme.typography.headlineSmall)
                if (collections.isEmpty()) {
                    androidx.compose.material3.Text("Belum ada koleksi. Buka tab Koleksi untuk membuat daftar baru.", color = TvMuted, fontSize = 14.sp)
                } else {
                    collections.forEach { collection ->
                        val alreadyAdded = collection.movies.any { it.id == movie.id && it.type == movie.type }
                        androidx.compose.material3.Surface(onClick = {
                            CustomCollectionManager.toggleMovie(context, collection.id, movie)
                            collections = CustomCollectionManager.getCollections(context)
                        }, modifier = Modifier.fillMaxWidth(), color = Color.Transparent) {
                            Row(
                                modifier = Modifier.fillMaxWidth().background(TvPanelSoft, RoundedCornerShape(12.dp)).padding(horizontal = 15.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.CollectionsBookmark, contentDescription = null, tint = TvAccent)
                                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                    androidx.compose.material3.Text(collection.name, color = TvInk, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                    androidx.compose.material3.Text("${collection.movies.size} judul", color = TvMuted, fontSize = 12.sp)
                                }
                                androidx.compose.material3.Text(if (alreadyAdded) "Tersimpan · Hapus" else "Tambah", color = TvAccent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    TvActionButton("Selesai", onClick = { showCollectionDialog = false }, primary = true)
                }
            }
        }
    }
}

@Composable
private fun TvSectionTitle(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        androidx.compose.material3.Text(title, color = TvInk, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        androidx.compose.material3.Text(subtitle, color = TvMuted, fontSize = 14.sp)
    }
}

@Composable
private fun EmptyInline(message: String) {
    Box(Modifier.fillMaxWidth().background(TvPanel, RoundedCornerShape(14.dp)).padding(20.dp)) {
        androidx.compose.material3.Text(message, color = TvMuted, fontSize = 14.sp)
    }
}

@Composable
private fun TvSourceRow(source: Source, title: String, posterUrl: String, onPlay: () -> Unit, onDownload: () -> Unit) {
    androidx.compose.material3.Surface(modifier = Modifier.fillMaxWidth(), color = Color.Transparent) {
        Row(
            modifier = Modifier.fillMaxWidth().background(TvPanel, RoundedCornerShape(14.dp)).padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                androidx.compose.material3.Text(source.quality.ifBlank { "Otomatis" }, color = TvInk, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                androidx.compose.material3.Text(source.type.ifBlank { "Sumber streaming" }, color = TvMuted, fontSize = 12.sp)
            }
            TvActionButton("Putar", onPlay, primary = true)
            TvActionButton("Unduh", onDownload)
        }
    }
}

@Composable
private fun TvEpisodeRow(
    episode: Episode,
    episodeNumber: Int,
    progress: EpisodeProgress?,
    isResolving: Boolean = false,
    onPlay: (Source?) -> Unit,
    onDownload: (Source) -> Unit,
    onToggleWatched: () -> Unit
) {
    val playable = validSources(episode.sources)
    val canResolveOnDemand = playable.isEmpty() && ProviderManager.ownsId(episode.id)
    androidx.compose.material3.Surface(modifier = Modifier.fillMaxWidth(), color = Color.Transparent) {
        Row(
            modifier = Modifier.fillMaxWidth().background(TvPanel, RoundedCornerShape(15.dp)).padding(15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            AsyncImage(
                model = episode.image,
                contentDescription = null,
                modifier = Modifier.width(130.dp).aspectRatio(1.65f).clip(RoundedCornerShape(9.dp)).background(TvPanelSoft),
                contentScale = ContentScale.Crop
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                androidx.compose.material3.Text("EPISODE $episodeNumber", color = TvAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
                androidx.compose.material3.Text(episode.title, color = TvInk, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                androidx.compose.material3.Text(episode.description.ifBlank { episode.duration ?: "Episode" }, color = TvMuted, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (progress != null && progress.durationMs > 0) {
                    androidx.compose.material3.Text(
                        if (progress.watched) "Sudah ditonton" else "${(progress.progressFraction * 100).toInt()}% ditonton",
                        color = TvAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(7.dp), horizontalAlignment = Alignment.End) {
                TvActionButton(if (progress?.watched == true) "Tandai belum ditonton" else "Tandai ditonton", onToggleWatched)
                if (playable.isNotEmpty()) {
                    TvActionButton("Putar ${playable.first().quality}", onClick = { onPlay(playable.first()) }, primary = true)
                    if (playable.size > 1) TvActionButton("Unduh ${playable.first().quality}", onClick = { onDownload(playable.first()) })
                } else if (canResolveOnDemand) {
                    TvActionButton(if (isResolving) "Menyiapkan..." else "Putar", onClick = { if (!isResolving) onPlay(null) }, primary = true)
                }
            }
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
private fun startDownload(context: android.content.Context, title: String, source: Source, poster: String) {
    runCatching {
        HimeEveDownloadManager.startDownload(context, title, source, poster)
        DownloadService.startForeground(context, HimeEveDownloadService::class.java)
    }.onSuccess {
        Toast.makeText(context, "Download added to your queue.", Toast.LENGTH_SHORT).show()
    }.onFailure { error ->
        Toast.makeText(context, error.message ?: "Could not start download.", Toast.LENGTH_LONG).show()
    }
}

private fun validSources(sources: List<Source>): List<Source> = sources.filter {
    it.url.startsWith("http://", true) || it.url.startsWith("https://", true)
}
