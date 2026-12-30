package com.himeeve.app.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Star
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.himeeve.app.models.Movie

val TvBackground = Color(0xFFF5F6F8)
val TvPanel = Color(0xFFFFFFFF)
val TvPanelSoft = Color(0xFFEAEDF2)
val TvInk = Color(0xFF15171A)
val TvMuted = Color(0xFF717782)
val TvAccent = Color(0xFFFE6F01)

@Composable
fun TvNavigationRail(selected: String, navController: NavHostController) {
    val homeFocus = remember { FocusRequester() }
    val searchFocus = remember { FocusRequester() }
    val libraryFocus = remember { FocusRequester() }
    val downloadsFocus = remember { FocusRequester() }

    // Restore focus to the active destination whenever the TV navigation shell is recreated.
    LaunchedEffect(selected) {
        val target = when (selected) {
            "search" -> searchFocus
            "library" -> libraryFocus
            "downloads" -> downloadsFocus
            else -> homeFocus
        }
        withFrameNanos { }
        runCatching { target.requestFocus() }
    }

    Column(
        modifier = Modifier
            .width(184.dp)
            .fillMaxHeight()
            .background(Color(0xFFEAECEF))
            .padding(start = 18.dp, end = 12.dp, top = 28.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.padding(start = 8.dp, bottom = 28.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            AsyncImage(
                model = com.himeeve.app.R.drawable.himeeve_logo,
                contentDescription = "HimeEve",
                modifier = Modifier.size(40.dp),
                contentScale = ContentScale.Fit
            )
            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                Text("HIMEEVE", color = TvInk, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                Text("TV STREAM", color = TvMuted, fontWeight = FontWeight.Bold, fontSize = 10.sp, letterSpacing = 1.8.sp)
            }
        }
        RailItem("home", "Beranda", Icons.Rounded.Home, selected == "home", Modifier.focusRequester(homeFocus)) {
            navController.navigate("tv/home") { launchSingleTop = true }
        }
        RailItem("search", "Cari", Icons.Rounded.Search, selected == "search", Modifier.focusRequester(searchFocus)) {
            navController.navigate("tv/search") { launchSingleTop = true }
        }
        RailItem("library", "Koleksi", Icons.Rounded.VideoLibrary, selected == "library", Modifier.focusRequester(libraryFocus)) {
            navController.navigate("tv/library") { launchSingleTop = true }
        }
        RailItem("downloads", "Unduhan", Icons.Rounded.Download, selected == "downloads", Modifier.focusRequester(downloadsFocus)) {
            navController.navigate("tv/downloads") { launchSingleTop = true }
        }
        Spacer(Modifier.weight(1f))
        Text("HIMEEVE  ·  TV", color = TvMuted, fontSize = 10.sp, modifier = Modifier.padding(start = 9.dp))
    }
}

@Composable
private fun RailItem(
    route: String,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(onClick = onClick, modifier = modifier.fillMaxWidth(), color = Color.Transparent) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(13.dp))
                .background(if (selected) Color(0xFFFFF0E3) else Color.Transparent)
                .padding(horizontal = 13.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = if (selected) TvAccent else TvMuted, modifier = Modifier.size(22.dp))
            Text(label, color = if (selected) TvAccent else TvInk, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, fontSize = 14.sp)
        }
    }
}

@Composable
fun TvPageHeader(title: String, subtitle: String? = null) {
    Column(modifier = Modifier.padding(bottom = 22.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(title, style = MaterialTheme.typography.headlineLarge, color = TvInk, fontWeight = FontWeight.Bold)
        if (!subtitle.isNullOrBlank()) {
            Text(subtitle, style = MaterialTheme.typography.bodyLarge, color = TvMuted)
        }
    }
}

@Composable
fun TvActionButton(
    label: String,
    onClick: () -> Unit,
    primary: Boolean = false,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (primary) {
        Button(onClick = onClick, enabled = enabled, modifier = modifier) {
            Text(label)
        }
    } else {
        OutlinedButton(onClick = onClick, enabled = enabled, modifier = modifier) {
            Text(label)
        }
    }
}

@Composable
fun TvPosterCard(movie: Movie, onOpen: () -> Unit, width: Int = 174) {
    Surface(onClick = onOpen, modifier = Modifier.width(width.dp), color = Color.Transparent) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(15.dp))
                .background(TvPanel)
                .padding(7.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.68f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(TvPanelSoft)
            ) {
                AsyncImage(
                    model = movie.image.ifBlank { movie.cover },
                    contentDescription = movie.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                if (movie.type == "serie") {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color.Black.copy(alpha = 0.76f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("SERIAL", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
                    }
                }
            }
            Text(movie.title, color = TvInk, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                if (movie.imdb > 0.0) {
                    Icon(Icons.Rounded.Star, contentDescription = "Rating IMDb", tint = Color(0xFFF2B544), modifier = Modifier.size(14.dp))
                    Text(String.format("%.1f", movie.imdb), color = TvMuted, fontSize = 12.sp)
                }
                if (movie.year > 0) Text(movie.year.toString(), color = TvMuted, fontSize = 12.sp)
                movie.duration?.takeIf { it.isNotBlank() }?.let { Text(it, color = TvMuted, fontSize = 11.sp, maxLines = 1) }
            }
        }
    }
}

@Composable
fun TvMovieRow(title: String, subtitle: String? = null, movies: List<Movie>, onOpen: (Movie) -> Unit) {
    if (movies.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(start = 4.dp)) {
            Text(title, color = TvInk, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
            if (!subtitle.isNullOrBlank()) Text(subtitle, color = TvMuted, style = MaterialTheme.typography.bodyMedium)
        }
        androidx.compose.foundation.lazy.LazyRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 10.dp)
        ) {
            items(movies.size, key = { index -> "${title}_${movies[index].type}_${movies[index].id}" }) { index ->
                val movie = movies[index]
                TvPosterCard(movie = movie, onOpen = { onOpen(movie) })
            }
        }
    }
}


@Composable
fun TvProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    barHeight: Dp = 5.dp
) {
    val safeProgress = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .height(barHeight)
            .clip(RoundedCornerShape(barHeight / 2))
            .background(TvInk.copy(alpha = 0.14f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(safeProgress)
                .fillMaxHeight()
                .background(TvAccent)
        )
    }
}
