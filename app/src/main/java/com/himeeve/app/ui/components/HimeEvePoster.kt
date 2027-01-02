package com.himeeve.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.himeeve.app.R
import com.himeeve.app.utils.PosterArtworkResolver
import com.himeeve.app.utils.PosterPreloader
import com.himeeve.app.ui.components.AppText as Text

/**
 * Unified poster artwork component used across Home, Search, Details, Watchlist,
 * Collections, and Downloads.
 *
 * - Uses canonical [PosterPreloader] MemoryCache + DiskCache keys & normalized dimensions so
 *   pre-warmed posters display instantaneously on frame 0 without flashing shimmer.
 * - Eliminates SubcomposeAsyncImage / BoxWithConstraints overhead during fast scrolling.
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
    isBackdrop: Boolean = false,
    showFallbackArtwork: Boolean = false,
    showLoadingShimmer: Boolean = true,
    onBitmapLoaded: ((android.graphics.Bitmap) -> Unit)? = null,
    onPermanentFailure: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val cleanInitial = remember(posterUrl) {
        posterUrl?.takeIf { !PosterArtworkResolver.isLowQualityVideoThumbnail(it) }.orEmpty()
    }
    var resolvedUrl by remember(title, year, cleanInitial) {
        mutableStateOf(
            cleanInitial.ifBlank {
                PosterArtworkResolver.getCached(title, year)?.posterUrl.orEmpty()
            }
        )
    }
    val initiallyInMemory = remember(resolvedUrl, isBackdrop) {
        PosterPreloader.isCachedInMemory(context, resolvedUrl, isBackdrop = isBackdrop)
    }
    var loadFailed by remember(resolvedUrl) { mutableStateOf(false) }
    var imageLoaded by remember(resolvedUrl, initiallyInMemory) { mutableStateOf(initiallyInMemory) }
    var remoteFallbackTried by remember(title, year, cleanInitial) { mutableStateOf(false) }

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
                imageLoaded = PosterPreloader.isCachedInMemory(context, found.posterUrl, isBackdrop = isBackdrop)
            } else if (resolvedUrl.isBlank() &&
                !posterUrl.isNullOrBlank() &&
                (posterUrl.startsWith("https://", ignoreCase = true) || posterUrl.startsWith("http://", ignoreCase = true)) &&
                !posterUrl.contains("animegg-logo", ignoreCase = true)
            ) {
                resolvedUrl = posterUrl.trim()
                loadFailed = false
            } else if (resolvedUrl.isBlank() || loadFailed) {
                onPermanentFailure?.invoke()
            }
        } else if (!resolveRemoteIfMissing && (resolvedUrl.isBlank() || loadFailed)) {
            onPermanentFailure?.invoke()
        }
    }

    Box(modifier = modifier) {
        if (resolvedUrl.isNotBlank() && !imageLoaded && !loadFailed && (showLoadingShimmer || showFallbackArtwork)) {
            val shimmerBrush = rememberHimeEveShimmerBrush()
            Box(modifier = Modifier.fillMaxSize().background(shimmerBrush))
        } else if ((resolvedUrl.isBlank() || loadFailed) && showFallbackArtwork) {
            EditorialPosterFallback(
                title = title,
                year = year,
                category = category,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (resolvedUrl.isNotBlank()) {
            val imageRequest = remember(resolvedUrl, isBackdrop, initiallyInMemory) {
                PosterPreloader.buildPosterRequest(
                    context = context,
                    url = resolvedUrl,
                    isBackdrop = isBackdrop,
                    allowCrossfade = !initiallyInMemory
                )
            }
            AsyncImage(
                model = imageRequest,
                contentDescription = title,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize(),
                onSuccess = { success ->
                    imageLoaded = true
                    loadFailed = false
                    if (onBitmapLoaded != null) {
                        val bmp = (success.result.drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
                        if (bmp != null) onBitmapLoaded(bmp)
                    }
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

/**
 * LokLok-inspired rich poster overlay shared across Home, Catalog, Search, and Watchlist.
 *
 * - Top-left: NEW (#F02D2C), Ongoing/Tamat status pill, or frosted dark HD pill.
 * - Top-right: Star rating pill (★ 8.5, #FEB800) when rating > 0 + spring-animated bookmark toggle.
 * - Bottom: Smooth gradient scrim + episode badge (Ep X / Ep X/Y) or Film / Toku / Anime / Donghua tag.
 */
@Composable
fun HimeEveRichPosterOverlay(
    title: String,
    type: String,
    rating: Double,
    year: Int = 0,
    status: String = "",
    episodeCount: Int = 0,
    category: String = "",
    isNewRelease: Boolean = false,
    hasPlayableStream: Boolean = true,
    isInWatchlist: Boolean = false,
    onWatchlistToggle: (() -> Unit)? = null,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    var bookmarkPulse by remember { mutableStateOf(false) }
    val bookmarkScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (bookmarkPulse) 1.24f else 1f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessMedium
        ),
        finishedListener = { bookmarkPulse = false },
        label = "poster-overlay-bookmark-bounce"
    )

    val pad = if (compact) 5.dp else 6.dp
    val fontSize = if (compact) 9.sp else 10.sp

    Box(modifier = modifier.fillMaxSize()) {
        // Bottom smooth gradient scrim
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(if (compact) 48.dp else 58.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.28f),
                            Color.Black.copy(alpha = 0.72f)
                        )
                    )
                )
        )

        // Top-left: NEW (#F02D2C), Ongoing/Tamat status pill, or frosted dark HD pill
        val lowerStatus = status.lowercase()
        val (topLeftLabel, topLeftBg, topLeftBorder) = when {
            isNewRelease -> Triple("NEW", Color(0xFFF02D2C), null)
            lowerStatus.contains("ongoing") -> Triple("Ongoing", Color(0xFFFE6F01), null)
            lowerStatus.contains("tamat") || lowerStatus.contains("completed") || lowerStatus.contains("selesai") ->
                Triple("Tamat", Color(0xFF10B981), null)
            hasPlayableStream -> Triple("HD", Color(0xB312151C), Color.White.copy(alpha = 0.22f))
            else -> Triple("INFO", Color(0xB3334155), Color.White.copy(alpha = 0.18f))
        }
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(pad),
            color = topLeftBg,
            shape = RoundedCornerShape(6.dp),
            border = topLeftBorder?.let { androidx.compose.foundation.BorderStroke(0.5.dp, it) }
        ) {
            Text(
                text = topLeftLabel,
                color = Color.White,
                fontSize = fontSize,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = if (compact) 5.dp else 6.dp, vertical = 2.dp)
            )
        }

        // Top-right: Star rating pill (★ 8.5, #FEB800) when rating > 0 + bookmark toggle
        androidx.compose.foundation.layout.Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(pad),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (rating > 0.0 && rating < 10.0) {
                Surface(
                    color = Color(0xB312151C),
                    shape = RoundedCornerShape(6.dp),
                    border = androidx.compose.foundation.BorderStroke(0.5.dp, Color.White.copy(alpha = 0.18f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = Color(0xFFFEB800),
                            modifier = Modifier.size(10.dp)
                        )
                        Text(
                            text = String.format(java.util.Locale.US, "%.1f", rating),
                            color = Color(0xFFFEB800),
                            fontSize = fontSize,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
            if (onWatchlistToggle != null) {
                val btnSize = if (compact) 26.dp else 30.dp
                Box(
                    modifier = Modifier
                        .size(btnSize)
                        .graphicsLayer {
                            scaleX = bookmarkScale
                            scaleY = bookmarkScale
                        }
                        .clip(CircleShape)
                        .background(Color(0xB312151C))
                        .clickable {
                            bookmarkPulse = true
                            haptic.performExpressiveTick()
                            onWatchlistToggle()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isInWatchlist) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = if (isInWatchlist) "Hapus dari Koleksi" else "Simpan ke Koleksi",
                        tint = if (isInWatchlist) Color(0xFFFE6F01) else Color.White,
                        modifier = Modifier.size(if (compact) 14.dp else 16.dp)
                    )
                }
            }
        }

        // Bottom-left: Episode badge (Ep X / Ep X/Y) or Film / Toku / Anime / Donghua tag
        val lowerCat = category.lowercase()
        val lowerTitle = title.lowercase()
        val bottomTag = when {
            type == "serie" -> {
                val epMatch = Regex("""(\d+)\s*/\s*(\d+)""").find(status)
                when {
                    epMatch != null -> "Ep ${epMatch.groupValues[1]}/${epMatch.groupValues[2]}"
                    episodeCount > 0 -> "Ep $episodeCount"
                    else -> "Serial"
                }
            }
            lowerCat.contains("tokusatsu") || lowerCat.contains("kaiju") ||
                lowerTitle.contains("kamen rider") || lowerTitle.contains("ultraman") || lowerTitle.contains("sentai") -> "Toku"
            lowerCat.contains("donghua") -> "Donghua"
            lowerCat.contains("anime") || lowerCat.contains("animasi") -> "Anime"
            else -> if (year > 0) "Film · $year" else "Film"
        }
        Surface(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(pad),
            color = Color(0xB312151C),
            shape = RoundedCornerShape(6.dp),
            border = androidx.compose.foundation.BorderStroke(0.5.dp, Color.White.copy(alpha = 0.16f))
        ) {
            Text(
                text = bottomTag,
                color = Color.White,
                fontSize = fontSize,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = if (compact) 5.dp else 6.dp, vertical = 2.dp)
            )
        }
    }
}

