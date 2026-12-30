package com.himeeve.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import coil.size.Scale
import com.himeeve.app.R
import com.himeeve.app.utils.PosterArtworkResolver
import com.himeeve.app.ui.components.AppText as Text

/**
 * Unified poster artwork component used across Home, Search, Details, Watchlist,
 * Collections, and Downloads.
 *
 * - Downsamples remote posters strictly to the card's pixel dimensions via Coil [ImageRequest].
 * - Uses RAM + Disk caching and eliminates SubcomposeAsyncImage overhead during fast scrolling.
 * - Rejects raw video-frame thumbnails and asynchronously upgrades them via [PosterArtworkResolver].
 */
@Composable
fun HimeEvePoster(
    title: String,
    posterUrl: String?,
    modifier: Modifier = Modifier,
    year: Int = 0,
    category: String = "",
    type: String = "movie",
    contentScale: ContentScale = ContentScale.Crop,
    resolveRemoteIfMissing: Boolean = true,
    onPermanentFailure: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val cleanInitial = remember(posterUrl) {
        posterUrl?.takeIf { !PosterArtworkResolver.isLowQualityVideoThumbnail(it) }.orEmpty()
    }
    var loadFailed by remember(cleanInitial) { mutableStateOf(false) }
    var imageLoaded by remember(cleanInitial) { mutableStateOf(false) }
    var remoteFallbackTried by remember(title, year, cleanInitial) { mutableStateOf(false) }
    var resolvedUrl by remember(title, year, cleanInitial) {
        mutableStateOf(
            cleanInitial.ifBlank {
                PosterArtworkResolver.getCached(title, year)?.posterUrl.orEmpty()
            }
        )
    }

    LaunchedEffect(title, year, category, type, cleanInitial, loadFailed, resolveRemoteIfMissing) {
        val needsRemote = resolveRemoteIfMissing && (cleanInitial.isBlank() && resolvedUrl.isBlank() || loadFailed)
        if (needsRemote) {
            if (remoteFallbackTried && loadFailed) {
                onPermanentFailure?.invoke()
                return@LaunchedEffect
            }
            remoteFallbackTried = true
            val found = PosterArtworkResolver.resolveOfficialPoster(
                title = title,
                year = year,
                category = category,
                type = type
            )
            if (found != null && found.posterUrl.isNotBlank() && found.posterUrl != resolvedUrl) {
                resolvedUrl = found.posterUrl
                loadFailed = false
                imageLoaded = false
            } else if (resolvedUrl.isBlank() || loadFailed) {
                onPermanentFailure?.invoke()
            }
        } else if (!resolveRemoteIfMissing && (resolvedUrl.isBlank() || loadFailed)) {
            onPermanentFailure?.invoke()
        }
    }

    BoxWithConstraints(modifier = modifier) {
        val targetWidthPx = if (constraints.hasBoundedWidth && constraints.maxWidth > 0) {
            constraints.maxWidth.coerceAtMost(960)
        } else 420
        val targetHeightPx = if (constraints.hasBoundedHeight && constraints.maxHeight > 0) {
            constraints.maxHeight.coerceAtMost(1280)
        } else 630

        val shimmerBrush = rememberHimeEveShimmerBrush()

        if (resolvedUrl.isNotBlank() && !imageLoaded && !loadFailed) {
            Box(modifier = Modifier.fillMaxSize().background(shimmerBrush))
        } else if (resolvedUrl.isBlank() || loadFailed) {
            EditorialPosterFallback(
                title = title,
                year = year,
                category = category,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (resolvedUrl.isNotBlank()) {
            val imageRequest = remember(resolvedUrl, targetWidthPx, targetHeightPx) {
                ImageRequest.Builder(context)
                    .data(resolvedUrl)
                    .size(targetWidthPx, targetHeightPx)
                    .precision(Precision.INEXACT)
                    .scale(Scale.FILL)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .allowRgb565(true)
                    .crossfade(180)
                    .build()
            }
            AsyncImage(
                model = imageRequest,
                contentDescription = title,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize(),
                onSuccess = {
                    imageLoaded = true
                    loadFailed = false
                },
                onError = {
                    imageLoaded = false
                    loadFailed = true
                }
            )
        }
    }
}

@Composable
fun EditorialPosterFallback(
    title: String,
    year: Int = 0,
    category: String = "",
    modifier: Modifier = Modifier
) {
    val lower = category.lowercase()
    val (bgTop, bgBottom, accent) = when {
        lower.contains("anime") || lower.contains("animasi") -> Triple(
            Color(0xFFFFF5EE), Color(0xFFFFE5D2), Color(0xFFFE6F01)
        )
        lower.contains("tokusatsu") || lower.contains("kaiju") -> Triple(
            Color(0xFFF3F6FF), Color(0xFFDDE6FF), Color(0xFF2D5BE3)
        )
        else -> Triple(
            Color(0xFFF6F5F3), Color(0xFFE7E4DF), Color(0xFF1F242C)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(bgTop, bgBottom)))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .background(accent)
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.himeeve_logo),
                contentDescription = null,
                modifier = Modifier.size(34.dp),
                contentScale = ContentScale.Fit,
                alpha = 0.88f
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = title.ifBlank { "HimeEve" },
                color = Color(0xFF1C2026),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    lineHeight = 16.sp
                ),
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(8.dp))
            Surface(
                color = accent.copy(alpha = 0.12f),
                shape = RoundedCornerShape(6.dp)
            ) {
                val badge = buildString {
                    append(category.ifBlank { "Film" }.uppercase())
                    if (year > 0) append(" · $year")
                }
                Text(
                    text = badge,
                    color = accent,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                )
            }
        }
    }
}
