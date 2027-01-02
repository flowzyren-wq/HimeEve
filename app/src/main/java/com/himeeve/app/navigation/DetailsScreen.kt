package com.himeeve.app.navigation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import com.himeeve.app.ui.components.AppText as Text
import com.himeeve.app.ui.components.HimeEvePoster
import com.himeeve.app.ui.components.HimeEveReactionBar
import com.himeeve.app.ui.components.ShimmerEpisodeRow
import com.himeeve.app.ui.components.ShimmerListCard
import com.himeeve.app.ui.components.bounceClick
import com.himeeve.app.ui.components.himeEveSharedPoster
import com.himeeve.app.utils.StreamingContentFilter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.util.UnstableApi
import androidx.navigation.NavController
import com.himeeve.app.auth.FirebaseAuthRepository
import com.himeeve.app.data.CommentItem
import com.himeeve.app.data.SocialRepository
import com.himeeve.app.downloads.HimeEveDownloadManager
import com.himeeve.app.models.Episode
import com.himeeve.app.models.Movie
import com.himeeve.app.models.Season
import com.himeeve.app.models.Source
import com.himeeve.app.providers.ProviderManager
import com.himeeve.app.repository.SeasonsRepository
import com.himeeve.app.ui.theme.HimeEveAccent
import com.himeeve.app.ui.theme.HimeEveAccentSoft
import com.himeeve.app.ui.theme.HimeEveBackground
import com.himeeve.app.ui.theme.HimeEveInk
import com.himeeve.app.ui.theme.HimeEveLine
import com.himeeve.app.ui.theme.HimeEveMuted
import com.himeeve.app.ui.theme.HimeEveRating
import com.himeeve.app.ui.theme.HimeEveSurface
import com.himeeve.app.ui.theme.HimeEveSurfaceSoft
import com.himeeve.app.utils.CustomCollection
import com.himeeve.app.utils.CustomCollectionManager
import com.himeeve.app.utils.EpisodeProgress
import com.himeeve.app.utils.EpisodeReminderManager
import com.himeeve.app.utils.EpisodeTrackerManager
import com.himeeve.app.utils.EpisodeTrackerRules
import com.himeeve.app.utils.EpisodeTrackingLaunch
import com.himeeve.app.viewModel.MovieViewModel
import kotlinx.coroutines.launch

private data class PendingDownloadSelection(
    val title: String,
    val source: Source,
    val posterUrl: String
)

private data class LocatedEpisode(
    val seasonIndex: Int,
    val episodeIndex: Int,
    val season: Season,
    val episode: Episode
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun DetailsScreen(
    navController: NavController,
    type: String,
    id: Int,
    movieViewModel: MovieViewModel,
    fallbackTitle: String = "",
    fallbackPoster: String = "",
    autoPlay: Boolean = false
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state = movieViewModel.state
    val isSeries = type == "serie"

    val currentMovie = remember(
        state.selectedMovie, state.movies, state.latestReleases, state.catalogItems, state.resolvedMovies, state.watchlistMovies, state.searchResults, state.recommendationPool, id, type, fallbackTitle, fallbackPoster
    ) {
        state.selectedMovie?.takeIf { it.id == id && it.type == type }
            ?: state.movies.firstOrNull { it.id == id && it.type == type }
            ?: state.latestReleases.firstOrNull { it.id == id && it.type == type }
            ?: state.catalogItems.firstOrNull { it.id == id && it.type == type }
            ?: state.resolvedMovies.firstOrNull { it.id == id && it.type == type }
            ?: state.watchlistMovies.firstOrNull { it.id == id && it.type == type }
            ?: state.searchResults.firstOrNull { it.id == id && it.type == type }?.toMovie()
            ?: state.recommendationPool.firstOrNull { it.id == id && it.type == type }
            ?: Movie(
                id = id,
                title = fallbackTitle.ifBlank { "Judul belum tersedia" },
                type = type,
                image = fallbackPoster,
                cover = fallbackPoster
            )
    }

    // VidPrime catalog pages are vetted lazily; make sure the details screen can still
    // find this id when the process was restarted (deep link / recents).
    LaunchedEffect(id) {
        if (ProviderManager.ownsId(id) && currentMovie.sources.isEmpty()) {
            val known = com.himeeve.app.providers.VidPrimeAdapter.getMovie(id)
            if (known == null) {
                movieViewModel.rememberVidPrime(currentMovie)
            }
        }
    }

    val officialCategory = remember(currentMovie.genres, currentMovie.title) {
        when {
            currentMovie.genres.any { it.id == 104 || it.title.contains("donghua", ignoreCase = true) } ||
                StreamingContentFilter.isDonghuaTitle(currentMovie.title) -> "donghua"
            currentMovie.genres.any { it.id == 102 || it.title.contains("tokusatsu", ignoreCase = true) } ||
                StreamingContentFilter.isTokusatsuTitle(currentMovie.title) -> "tokusatsu"
            currentMovie.genres.any { it.id == 101 || it.title.contains("anime", ignoreCase = true) || it.title.contains("animasi", ignoreCase = true) } -> "anime"
            else -> "film"
        }
    }

    val isInWatchlist = movieViewModel.isInWatchlist(id, type)
    var ratingSummary by remember(id, type) {
        mutableStateOf(com.himeeve.app.utils.HimeEveRatingManager.getRatingSummary(context, type, id))
    }
    var showRatingDialog by remember { mutableStateOf(false) }
    var ratingDraft by remember(id, type) {
        mutableIntStateOf(ratingSummary.userRating.takeIf { it > 0 } ?: 8)
    }
    var retryEpoch by remember(id) { mutableIntStateOf(0) }
    var resolvedSources by remember(id) { mutableStateOf<List<Source>>(emptyList()) }
    val resolvedSourceIds = remember(resolvedSources) { resolvedSources.mapTo(mutableSetOf()) { it.id } }
    val needsResolve = remember(id, isSeries, currentMovie.sources) {
        !isSeries && currentMovie.sources.isEmpty() && ProviderManager.ownsId(id)
    }
    var isResolvingStreams by remember(id) { mutableStateOf(needsResolve) }

    LaunchedEffect(id, needsResolve, retryEpoch) {
        if (!needsResolve) {
            isResolvingStreams = false
            return@LaunchedEffect
        }
        isResolvingStreams = true
        val recoverTitle = currentMovie.title.takeUnless { it == "Judul belum tersedia" }.orEmpty()
        resolvedSources = ProviderManager.resolveSources(id, recoverTitle)
        isResolvingStreams = false
    }

    val movieSources = remember(currentMovie.sources, resolvedSources) {
        (resolvedSources + currentMovie.sources)
            .distinctBy { it.url }
            // Adapter-resolved sources are trusted even when the CDN URL is a signed HLS
            // playlist (no .m3u8 extension), which the strict regex would reject.
            .filter { SeasonsRepository.isDirectPlayableVideoUrl(it.url) || resolvedSources.contains(it) }
    }

    // A source is usable when it passes the strict direct-video regex OR it came from an
    // adapter that resolved it (signed HLS playlists without .m3u8 in the path).
    val isUsableSource: (Source) -> Boolean = { source ->
        SeasonsRepository.isDirectPlayableVideoUrl(source.url) || resolvedSourceIds.contains(source.id)
    }

    val primaryEpisodeLocation = remember(
        id, isSeries, currentMovie.title, currentMovie.cover, currentMovie.image, state.seasons, state.episodeProgress
    ) {
        if (!isSeries) null
        else {
            val locations = state.seasons.flatMapIndexed { seasonIndex, season ->
                season.episodes.mapIndexed { episodeIndex, episode ->
                    LocatedEpisode(seasonIndex, episodeIndex, season, episode)
                }
            }
            fun trackingFor(location: LocatedEpisode): EpisodeTrackingLaunch = EpisodeTrackerManager.trackingFor(
                seriesId = id,
                seriesTitle = currentMovie.title,
                seriesPoster = currentMovie.cover.ifBlank { currentMovie.image },
                season = location.season,
                seasonNumber = location.seasonIndex + 1,
                episode = location.episode,
                episodeNumber = location.episodeIndex + 1
            )
            val selectedIndex = EpisodeTrackerRules.chooseNextEpisodeIndex(
                playable = locations.map { loc ->
                    loc.episode.sources.any { isUsableSource(it) } ||
                        (loc.episode.sources.isEmpty() && ProviderManager.ownsId(loc.episode.id))
                },
                watched = locations.map { loc -> state.episodeProgress[trackingFor(loc).progressKey]?.watched == true },
                positionsMs = locations.map { loc -> state.episodeProgress[trackingFor(loc).progressKey]?.positionMs ?: 0L },
                updatedAtMs = locations.map { loc -> state.episodeProgress[trackingFor(loc).progressKey]?.updatedAt ?: 0L },
                allowReplay = true
            )
            selectedIndex?.let(locations::getOrNull)
        }
    }

    val firstPlayableEpisode = primaryEpisodeLocation?.episode
    val primaryEpisodeTracking = remember(id, currentMovie.title, currentMovie.cover, currentMovie.image, primaryEpisodeLocation) {
        primaryEpisodeLocation?.let { located ->
            EpisodeTrackerManager.trackingFor(
                seriesId = id,
                seriesTitle = currentMovie.title,
                seriesPoster = currentMovie.cover.ifBlank { currentMovie.image },
                season = located.season,
                seasonNumber = located.seasonIndex + 1,
                episode = located.episode,
                episodeNumber = located.episodeIndex + 1
            )
        }
    }

    // Episode sources are resolved on demand (same pattern as Samehadaku/Anoboy): resolve
    // the primary playable episode first, then quietly prefetch the next 2 upcoming episodes
    // in the background so "Next Episode" playback starts instantaneously.
    LaunchedEffect(firstPlayableEpisode?.id, retryEpoch, state.seasons) {
        val ep = firstPlayableEpisode ?: return@LaunchedEffect
        if (ep.sources.isEmpty() && ProviderManager.ownsId(ep.id)) {
            val seriesTitle = currentMovie.title.takeUnless { it == "Judul belum tersedia" }.orEmpty()
            val epNum = (primaryEpisodeLocation?.episodeIndex ?: 0) + 1
            val resolved = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    ProviderManager.resolveEpisodeWithFallback(ep.id, seriesTitle, epNum)
                }.getOrDefault(emptyList())
            }
            if (resolved.isNotEmpty()) {
                movieViewModel.updateEpisodeSources(ep.id, resolved)
            }
        }
        val flattened = state.seasons.flatMap { it.episodes }
        val currentIdx = flattened.indexOfFirst { it.id == ep.id }
        if (currentIdx >= 0) {
            val upcoming = flattened.drop(currentIdx + 1)
                .filter { it.sources.isEmpty() && ProviderManager.ownsId(it.id) }
                .take(2)
            for (nextEp in upcoming) {
                val prefetched = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching { ProviderManager.resolveSources(nextEp.id) }.getOrDefault(emptyList())
                }
                if (prefetched.isNotEmpty()) {
                    movieViewModel.updateEpisodeSources(nextEp.id, prefetched)
                }
            }
        }
    }

    val primarySources = if (isSeries) {
        val ep = firstPlayableEpisode
        if (ep == null) emptyList()
        else ep.sources.filter { src ->
            isUsableSource(src) ||
                (ProviderManager.ownsId(ep.id) &&
                    (src.url.startsWith("http://", ignoreCase = true) || src.url.startsWith("https://", ignoreCase = true)))
        }
    } else movieSources
    val primaryPlayTitle = if (isSeries) firstPlayableEpisode?.title ?: currentMovie.title else currentMovie.title

    // UI states
    val profilePrefs by com.himeeve.app.utils.HimeEvePreferences
        .observeSettings(context)
        .collectAsState(initial = com.himeeve.app.utils.HimeEveSettingsSnapshot())
    var selectedTab by rememberSaveable(id, type, "loklok-detail-tab") { mutableIntStateOf(0) } // 0 = Video, 1 = Komentar
    var selectedSeasonIndex by remember(state.seasons, primaryEpisodeLocation?.seasonIndex) {
        mutableIntStateOf((primaryEpisodeLocation?.seasonIndex ?: 0).coerceIn(0, (state.seasons.size - 1).coerceAtLeast(0)))
    }
    var resolvingEpisodeId by remember(id) { mutableStateOf<Int?>(null) }
    var showSeasonDropdown by remember { mutableStateOf(false) }
    var showSynopsisSheet by remember { mutableStateOf(false) }
    var showAllEpisodesSheet by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var reportReason by remember { mutableStateOf("") }
    var reportTargetComment by remember { mutableStateOf<CommentItem?>(null) }

    var showQualityDialog by remember { mutableStateOf(false) }
    var pendingSources by remember { mutableStateOf<List<Source>>(emptyList()) }
    var pendingTitle by remember { mutableStateOf("") }
    var pendingEpisodeTracking by remember { mutableStateOf<EpisodeTrackingLaunch?>(null) }

    var showDownloadQualityDialog by remember { mutableStateOf(false) }
    var downloadPendingSources by remember { mutableStateOf<List<Source>>(emptyList()) }
    var downloadPendingTitle by remember { mutableStateOf("") }
    var downloadPendingPoster by remember { mutableStateOf("") }
    var pendingDownloadPermission by remember { mutableStateOf<PendingDownloadSelection?>(null) }

    var showCollectionDialog by remember { mutableStateOf(false) }
    var showShareCardDialog by remember { mutableStateOf(false) }
    var showCreateCollectionDialog by remember { mutableStateOf(false) }
    var collectionName by remember { mutableStateOf("") }
    var collectionNameError by remember { mutableStateOf<String?>(null) }
    var collections by remember(id, type) { mutableStateOf(emptyList<CustomCollection>()) }

    var episodeRemindersEnabled by rememberSaveable(id, type) {
        mutableStateOf(EpisodeReminderManager.isFollowing(context, id))
    }

    // Comments state
    var comments by remember(id, type) { mutableStateOf<List<CommentItem>>(emptyList()) }
    var commentsLoading by remember(id, type) { mutableStateOf(true) }
    var commentDraft by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<CommentItem?>(null) }
    var isPostingComment by remember { mutableStateOf(false) }

    fun refreshCollections() {
        collections = CustomCollectionManager.getCollections(context)
    }

    fun reloadComments() {
        scope.launch {
            commentsLoading = true
            comments = SocialRepository.fetchComments(context, type, id)
            commentsLoading = false
        }
    }

    LaunchedEffect(id, type) {
        episodeRemindersEnabled = EpisodeReminderManager.isFollowing(context, id)
        movieViewModel.loadWatchlist(context)
        movieViewModel.loadMovieDetails(
            id = id,
            isSeries = isSeries,
            fallbackTitle = currentMovie.title.takeUnless { it == "Judul belum tersedia" }.orEmpty()
        )
        refreshCollections()
        reloadComments()
    }

    LaunchedEffect(id, isSeries, state.seasons) {
        if (isSeries && state.seasons.isNotEmpty()) {
            movieViewModel.refreshEpisodeProgress(context, id)
        }
    }

    val startDownloadNow: (PendingDownloadSelection) -> Unit = { selection ->
        runCatching {
            HimeEveDownloadManager.startDownload(
                context = context,
                title = selection.title,
                source = selection.source,
                posterUrl = selection.posterUrl
            )
        }.onSuccess {
            Toast.makeText(context, "Unduhan ditambahkan", Toast.LENGTH_SHORT).show()
        }.onFailure { err ->
            Toast.makeText(context, err.message ?: "Gagal memulai unduhan", Toast.LENGTH_LONG).show()
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val selection = pendingDownloadPermission
        pendingDownloadPermission = null
        if (!granted) {
            Toast.makeText(context, "Izin notifikasi mati; unduhan tetap berjalan di latar.", Toast.LENGTH_SHORT).show()
        }
        selection?.let(startDownloadNow)
    }

    val episodeReminderPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            episodeRemindersEnabled = EpisodeReminderManager.follow(
                context, id, currentMovie.title, currentMovie.cover.ifBlank { currentMovie.image }, state.seasons
            )
        } else {
            Toast.makeText(context, "Izin notifikasi diperlukan untuk pengingat episode.", Toast.LENGTH_SHORT).show()
        }
    }

    fun toggleEpisodeReminders() {
        if (!isSeries) {
            Toast.makeText(context, "Pengingat episode tersedia khusus konten serial.", Toast.LENGTH_SHORT).show()
            return
        }
        if (episodeRemindersEnabled) {
            EpisodeReminderManager.unfollow(context, id)
            episodeRemindersEnabled = false
            Toast.makeText(context, "Pengingat dimatikan", Toast.LENGTH_SHORT).show()
            return
        }
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            episodeReminderPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            episodeRemindersEnabled = EpisodeReminderManager.follow(
                context, id, currentMovie.title, currentMovie.cover.ifBlank { currentMovie.image }, state.seasons
            )
            if (episodeRemindersEnabled) Toast.makeText(context, "Pengingat episode diaktifkan", Toast.LENGTH_SHORT).show()
        }
    }

    fun requestDownload(selection: PendingDownloadSelection) {
        val needsNotificationPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needsNotificationPermission) {
            pendingDownloadPermission = selection
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            startDownloadNow(selection)
        }
    }

    fun launchPlayback(
        valid: List<Source>,
        title: String,
        episodeTracking: EpisodeTrackingLaunch? = null,
        preferAutoSelect: Boolean = false
    ) {
        val candidates = valid.filter { it.url.trim().startsWith("http", ignoreCase = true) }
        if (candidates.isEmpty()) {
            Toast.makeText(context, "Sumber video belum tersedia.", Toast.LENGTH_SHORT).show()
            return
        }
        val prefQuality = AppSettingsManager.getPreferredQuality(context)
        val matchedPreferred = if (!prefQuality.equals("Auto", ignoreCase = true) && !prefQuality.equals("Otomatis", ignoreCase = true)) {
            candidates.firstOrNull { it.quality.contains(prefQuality, ignoreCase = true) }
        } else null
        val singleOrPreferred = when {
            candidates.size == 1 -> candidates.first()
            matchedPreferred != null -> matchedPreferred
            preferAutoSelect -> candidates.first()
            else -> null
        }
        if (singleOrPreferred != null) {
            movieViewModel.recordLastWatched(
                context = context,
                movie = currentMovie,
                seasonNumber = episodeTracking?.seasonNumber ?: 0,
                episodeNumber = episodeTracking?.episodeNumber ?: 0,
                episodeTitle = episodeTracking?.episodeTitle.orEmpty()
            )
            navigateToPlayer(
                navController = navController,
                title = title,
                source = singleOrPreferred,
                sources = candidates,
                episodeTracking = episodeTracking,
                movie = currentMovie,
                officialCategory = officialCategory
            )
        } else {
            pendingTitle = title
            pendingSources = candidates
            pendingEpisodeTracking = episodeTracking
            showQualityDialog = true
        }
    }

    fun playSources(
        title: String,
        sources: List<Source>,
        episodeTracking: EpisodeTrackingLaunch? = null,
        preferAutoSelect: Boolean = false
    ) {
        val valid = sources.filter {
            val url = it.url.trim()
            url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)
        }
        if (valid.isEmpty() && episodeTracking != null) {
            // On-demand episode resolution (Samehadaku/Anoboy/Donghua): fetch the stream
            // for the tapped episode right now, store it, then continue playback.
            scope.launch {
                val epId = episodeTracking.episodeId
                resolvingEpisodeId = epId
                try {
                    val resolved = runCatching { ProviderManager.resolveSources(epId) }.getOrDefault(emptyList())
                    if (resolved.isNotEmpty()) {
                        movieViewModel.updateEpisodeSources(epId, resolved)
                        val prepared = resolved.filter { it.url.startsWith("http", ignoreCase = true) }
                        if (prepared.isNotEmpty()) launchPlayback(prepared, title, episodeTracking, preferAutoSelect = preferAutoSelect)
                    } else {
                        Toast.makeText(context, "Sumber video belum tersedia.", Toast.LENGTH_SHORT).show()
                    }
                } finally {
                    if (resolvingEpisodeId == epId) resolvingEpisodeId = null
                }
            }
            return
        }
        launchPlayback(valid, title, episodeTracking, preferAutoSelect = preferAutoSelect)
    }

    var autoPlayTriggered by rememberSaveable(id, type, "autoplay-triggered") { mutableStateOf(false) }
    LaunchedEffect(autoPlay, isResolvingStreams, isSeries, state.isDetailsLoading, primarySources.isNotEmpty()) {
        val loadingNow = isResolvingStreams || (isSeries && state.isDetailsLoading)
        if (autoPlay && !autoPlayTriggered && !loadingNow && primarySources.isNotEmpty()) {
            autoPlayTriggered = true
            playSources(primaryPlayTitle, primarySources, primaryEpisodeTracking, preferAutoSelect = true)
        }
    }

    fun downloadSources(title: String, sources: List<Source>, posterUrl: String = currentMovie.image) {
        val valid = sources.filter { source ->
            val url = source.url.trim()
            url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)
        }.distinctBy { it.url.trim() }
        if (valid.isNotEmpty()) {
            downloadPendingTitle = title
            downloadPendingSources = valid
            downloadPendingPoster = posterUrl
            showDownloadQualityDialog = true
        } else {
            Toast.makeText(context, "Sumber unduhan belum tersedia.", Toast.LENGTH_SHORT).show()
        }
    }

    val suggestedMovies = remember(state.movies, state.brokenPosterIds, currentMovie.id, currentMovie.type, currentMovie.genres) {
        val sameType = state.movies.filter { movie ->
            val poster = movie.cover.ifBlank { movie.image }.trim()
            val hasValidPoster = poster.startsWith("http://", ignoreCase = true) || poster.startsWith("https://", ignoreCase = true)
            movie.id != currentMovie.id &&
                movie.type == currentMovie.type &&
                movie.hasPlayableStream &&
                hasValidPoster &&
                "${movie.type}_${movie.id}" !in state.brokenPosterIds &&
                com.himeeve.app.utils.StreamingContentFilter.isValidStreamingMovie(movie)
        }
        val genreIds = currentMovie.genres.mapTo(mutableSetOf()) { it.id }
        val matching = if (genreIds.isEmpty()) emptyList() else sameType.filter { movie ->
            movie.genres.any { it.id in genreIds }
        }
        com.himeeve.app.utils.ContentDeduplicator.deduplicate(matching + sameType.filterNot { it in matching })
            .distinctBy { it.id }
            .take(12)
    }

    val isLoadingTopPlayer = isResolvingStreams || (isSeries && state.isDetailsLoading)

    Scaffold(
        containerColor = HimeEveBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding).testTag("details_lazy_column"),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // 1. Top Video / Player Box (Black Canvas, Back left, Controls right, NO VIP)
            item(key = "loklok_top_player") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                        .background(Color(0xFF13161E))
                        .himeEveSharedPoster("poster_${type}_${id}")
                        .clickable(enabled = !isLoadingTopPlayer && primarySources.isNotEmpty()) {
                            playSources(primaryPlayTitle, primarySources, primaryEpisodeTracking)
                        }
                ) {
                    HimeEvePoster(
                        title = currentMovie.title,
                        posterUrl = currentMovie.cover.ifBlank { currentMovie.image },
                        year = currentMovie.year,
                        category = officialCategory,
                        type = currentMovie.type,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        isBackdrop = true,
                        showFallbackArtwork = false
                    )
                    Box(
                        modifier = Modifier.fillMaxSize().background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.56f),
                                0.65f to Color.Black.copy(alpha = 0.36f),
                                0.90f to Color.Black.copy(alpha = 0.72f),
                                1f to HimeEveBackground.copy(alpha = 0.92f)
                            )
                        )
                    )

                    // Top overlay controls (Back left, Quality/Play right)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kembali", tint = Color.White)
                        }
                        if (primarySources.isNotEmpty()) {
                            IconButton(onClick = {
                                pendingTitle = primaryPlayTitle
                                pendingSources = primarySources
                                pendingEpisodeTracking = primaryEpisodeTracking
                                showQualityDialog = true
                            }) {
                                Icon(Icons.Rounded.Tune, contentDescription = "Pilih Kualitas", tint = Color.White)
                            }
                        }
                    }

                    // Center status: Loading / Play CTA
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (isLoadingTopPlayer) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.Black.copy(alpha = 0.62f),
                                border = BorderStroke(1.dp, HimeEveAccent.copy(alpha = 0.6f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(HimeEveAccent)
                                    )
                                    Text(
                                        "Memuat stream…",
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        } else if (primarySources.isNotEmpty()) {
                            Surface(
                                shape = CircleShape,
                                color = HimeEveAccent.copy(alpha = 0.94f),
                                modifier = Modifier
                                    .size(56.dp)
                                    .bounceClick(pressedScale = 0.90f) {
                                        playSources(primaryPlayTitle, primarySources, primaryEpisodeTracking)
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Putar Video", tint = Color.White, modifier = Modifier.size(32.dp))
                                }
                            }
                            Text(
                                if (isSeries && firstPlayableEpisode != null) "Putar ${firstPlayableEpisode.title}" else "Putar Sekarang",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Text("Stream sedang tidak tersedia", color = Color.White.copy(alpha = 0.88f), fontSize = 13.sp)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = HimeEveAccent.copy(alpha = 0.9f),
                                modifier = Modifier.clickable {
                                    ProviderManager.clearCachedSources(id)
                                    firstPlayableEpisode?.id?.let(ProviderManager::clearCachedSources)
                                    retryEpoch++
                                    if (isSeries) {
                                        movieViewModel.loadMovieDetails(
                                            id = id,
                                            isSeries = true,
                                            fallbackTitle = currentMovie.title.takeUnless { it == "Judul belum tersedia" }.orEmpty()
                                        )
                                    }
                                }
                            ) {
                                Text(
                                    "Muat ulang stream",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Tab Bar: Video | Komentar <count> + Bell icon right
            item(key = "loklok_tab_bar") {
                Column(modifier = Modifier.fillMaxWidth().background(HimeEveBackground)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LokLokDetailTab(
                            title = "Video",
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 }
                        )
                        Spacer(Modifier.width(24.dp))
                        Row(
                            modifier = Modifier.clickable { selectedTab = 1 },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            LokLokDetailTab(
                                title = "Komentar",
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 }
                            )
                            Text(
                                text = comments.size.toString(),
                                color = HimeEveAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = ::toggleEpisodeReminders) {
                            Icon(
                                if (episodeRemindersEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                                contentDescription = "Pengingat rilis",
                                tint = if (episodeRemindersEnabled) HimeEveAccent else HimeEveMuted
                            )
                        }
                    }
                    HorizontalDivider(color = HimeEveLine.copy(alpha = 0.6f))
                }
            }

            if (selectedTab == 0) {
                // 3. Title & Compact Metadata Pills + Sinopsis > + Sumber / Laporkan
                item(key = "loklok_title_meta") {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = currentMovie.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = HimeEveInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth().basicMarquee()
                        )

                        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LazyRow(
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("details_meta_row"),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    item(key = "himeeve_rating_pill") {
                                        val haptic = LocalHapticFeedback.current
                                        val ratingLabel = if (ratingSummary.average > 0.0) {
                                            val formatted = com.himeeve.app.utils.HimeEveRatingManager
                                                .formatIndonesianScore(ratingSummary.average)
                                            "★ $formatted HimeEve ✎"
                                        } else {
                                            "★ 0,0 HimeEve ✎"
                                        }
                                        Box(
                                            modifier = Modifier
                                                .height(28.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(HimeEveAccentSoft)
                                                .border(1.dp, HimeEveAccent.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                                .clickable {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    ratingDraft = ratingSummary.userRating.takeIf { it > 0 } ?: 8
                                                    showRatingDialog = true
                                                }
                                                .padding(horizontal = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = ratingLabel,
                                                color = HimeEveAccent,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    if (currentMovie.imdb > 0.0 && currentMovie.imdb < 10.0) {
                                        item {
                                            MetaPillBadge(
                                                text = "★ ${String.format(java.util.Locale.US, "%.1f", currentMovie.imdb)}",
                                                textColor = HimeEveRating,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    if (currentMovie.year > 0) {
                                        item { MetaPillBadge(text = currentMovie.year.toString()) }
                                    }
                                    item {
                                        MetaPillBadge(
                                            text = when (officialCategory) {
                                                "donghua" -> "Donghua"
                                                "tokusatsu" -> "Tokusatsu"
                                                "anime" -> "Anime"
                                                else -> "Film"
                                            }
                                        )
                                    }
                                    items(currentMovie.genres.filter { it.id !in setOf(101, 102, 103, 104) }.take(2), key = { it.id }) { g ->
                                        MetaPillBadge(text = g.title)
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Row(
                                    modifier = Modifier
                                        .height(28.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { showSynopsisSheet = true }
                                        .padding(horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Sinopsis", color = HimeEveInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = HimeEveMuted, modifier = Modifier.size(16.dp))
                                }
                            }
                        }

                        // Rich info chips (Ongoing/Tamat, X Ep, year, HD)
                        val lowerStatus = currentMovie.status.lowercase()
                        val epTotal = state.seasons.sumOf { it.episodes.size }.takeIf { it > 0 } ?: currentMovie.episodeCount
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val statusChipText = when {
                                lowerStatus.contains("ongoing") -> "Ongoing"
                                lowerStatus.contains("tamat") || lowerStatus.contains("completed") || lowerStatus.contains("selesai") -> "Tamat"
                                isSeries -> "Serial"
                                else -> "Film"
                            }
                            val statusChipColor = when (statusChipText) {
                                "Ongoing" -> HimeEveAccent
                                "Tamat" -> Color(0xFF10B981)
                                else -> HimeEveInk
                            }
                            Surface(
                                color = statusChipColor.copy(alpha = 0.11f),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(0.5.dp, statusChipColor.copy(alpha = 0.30f))
                            ) {
                                Text(
                                    text = statusChipText,
                                    color = statusChipColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                            if (isSeries && epTotal > 0) {
                                Surface(
                                    color = HimeEveSurfaceSoft,
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(0.5.dp, HimeEveLine)
                                ) {
                                    Text(
                                        text = "$epTotal Ep",
                                        color = HimeEveInk,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            if (currentMovie.year > 0) {
                                Surface(
                                    color = HimeEveSurfaceSoft,
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(0.5.dp, HimeEveLine)
                                ) {
                                    Text(
                                        text = currentMovie.year.toString(),
                                        color = HimeEveMuted,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Surface(
                                color = Color(0xFF13161E),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "HD",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        var selectedReaction by remember(id, type) { mutableStateOf<String?>(null) }
                        HimeEveReactionBar(
                            selectedReactionId = selectedReaction,
                            onSelectReaction = { selectedReaction = it },
                            modifier = Modifier.padding(top = 2.dp)
                        )

                        // Creator / Source + Laporkan
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val sourceLabel = currentMovie.status.ifBlank {
                                if (isSeries) "Serial Terverifikasi" else "Stream HD Terverifikasi"
                            }
                            Surface(shape = CircleShape, color = HimeEveAccentSoft, modifier = Modifier.size(22.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(sourceLabel.take(1).uppercase(), color = HimeEveAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Text(
                                sourceLabel,
                                color = HimeEveInk,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        reportTargetComment = null
                                        reportReason = ""
                                        showReportDialog = true
                                    }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Flag, contentDescription = null, tint = HimeEveMuted, modifier = Modifier.size(14.dp))
                                Text("Laporkan", color = HimeEveMuted, fontSize = 12.sp)
                            }
                        }
                    }
                }

                // 4. 3-Column Action Row: Unduh · Koleksi Saya · Bagikan
                item(key = "loklok_action_row") {
                    val haptic = LocalHapticFeedback.current
                    var koleksiPulse by remember { mutableStateOf(false) }
                    val koleksiScale by animateFloatAsState(
                        targetValue = if (koleksiPulse) 1.22f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                        finishedListener = { koleksiPulse = false },
                        label = "detail-koleksi-bounce"
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LokLokActionButton(
                                icon = Icons.Rounded.Download,
                                label = "Unduh",
                                enabled = primarySources.isNotEmpty(),
                                onClick = { downloadSources(primaryPlayTitle, primarySources, currentMovie.cover.ifBlank { currentMovie.image }) },
                                modifier = Modifier.weight(1f)
                            )
                            LokLokActionButton(
                                icon = if (isInWatchlist) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                label = if (isInWatchlist) "Tersimpan" else "Koleksi Saya",
                                tint = if (isInWatchlist) HimeEveAccent else HimeEveInk,
                                onClick = {
                                    koleksiPulse = true
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    movieViewModel.toggleWatchlist(context, currentMovie)
                                    refreshCollections()
                                    showCollectionDialog = true
                                },
                                modifier = Modifier.weight(1f).graphicsLayer { scaleX = koleksiScale; scaleY = koleksiScale }
                            )
                            LokLokActionButton(
                                icon = Icons.Rounded.Share,
                                label = "Bagikan",
                                onClick = { showShareCardDialog = true },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 5. Series-Only Season Dropdown + Horizontal Episode Squares (NEVER shown for films)
                if (isSeries) {
                    item(key = "loklok_episodes_selector") {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val seasons = state.seasons
                            val currentSeason = seasons.getOrNull(selectedSeasonIndex)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable(enabled = seasons.isNotEmpty()) { showSeasonDropdown = true }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            currentSeason?.title?.ifBlank { "Musim ${selectedSeasonIndex + 1}" } ?: "Musim 1",
                                            color = HimeEveInk,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp
                                        )
                                        if (seasons.size > 1) {
                                            Spacer(Modifier.width(4.dp))
                                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = HimeEveInk, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    DropdownMenu(expanded = showSeasonDropdown, onDismissRequest = { showSeasonDropdown = false }) {
                                        seasons.forEachIndexed { idx, s ->
                                            DropdownMenuItem(
                                                text = { Text(s.title.ifBlank { "Musim ${idx + 1}" }) },
                                                onClick = { selectedSeasonIndex = idx; showSeasonDropdown = false }
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.weight(1f))
                                if (currentSeason != null && currentSeason.episodes.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { showAllEpisodesSheet = true }
                                            .padding(horizontal = 4.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val statusLabel = currentMovie.status.ifBlank { "${currentSeason.episodes.size} Ep" }
                                        Text(statusLabel, color = HimeEveMuted, fontSize = 13.sp)
                                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Lihat semua episode", tint = HimeEveMuted, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }

                            when {
                                state.isDetailsLoading -> {
                                    ShimmerEpisodeRow(count = 6, modifier = Modifier.padding(vertical = 4.dp))
                                }
                                currentSeason != null && currentSeason.episodes.isNotEmpty() -> {
                                    val totalEps = currentSeason.episodes.size
                                    val pageSize = 24
                                    val rangeCount = (totalEps + pageSize - 1) / pageSize
                                    val targetDefaultRange = if (
                                        primaryEpisodeLocation?.seasonIndex == selectedSeasonIndex
                                    ) {
                                        ((primaryEpisodeLocation.episodeIndex) / pageSize).coerceIn(0, (rangeCount - 1).coerceAtLeast(0))
                                    } else 0
                                    var selectedRangeIndex by remember(currentSeason.id, totalEps, targetDefaultRange) {
                                        mutableIntStateOf(targetDefaultRange)
                                    }
                                    val safeRangeIndex = selectedRangeIndex.coerceIn(0, (rangeCount - 1).coerceAtLeast(0))
                                    val rangeStart = safeRangeIndex * pageSize
                                    val visibleEpisodes = currentSeason.episodes.drop(rangeStart).take(pageSize)

                                    if (rangeCount > 1) {
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = 18.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            items(rangeCount, key = { "ep_range_$it" }) { rIdx ->
                                                val startNum = rIdx * pageSize + 1
                                                val endNum = ((rIdx + 1) * pageSize).coerceAtMost(totalEps)
                                                val active = rIdx == safeRangeIndex
                                                Surface(
                                                    onClick = { selectedRangeIndex = rIdx },
                                                    shape = RoundedCornerShape(50),
                                                    color = if (active) HimeEveAccent else HimeEveSurface,
                                                    border = BorderStroke(1.dp, if (active) HimeEveAccent else HimeEveLine)
                                                ) {
                                                    Text(
                                                        "$startNum–$endNum",
                                                        color = if (active) Color.White else HimeEveMuted,
                                                        fontSize = 12.sp,
                                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 18.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        itemsIndexed(visibleEpisodes, key = { idx, ep -> "${ep.id}_${rangeStart + idx}" }) { localIndex, ep ->
                                            val index = rangeStart + localIndex
                                            val tracking = EpisodeTrackerManager.trackingFor(
                                                seriesId = id,
                                                seriesTitle = currentMovie.title,
                                                seriesPoster = currentMovie.cover.ifBlank { currentMovie.image },
                                                season = currentSeason,
                                                seasonNumber = selectedSeasonIndex + 1,
                                                episode = ep,
                                                episodeNumber = index + 1
                                            )
                                            val progress = state.episodeProgress[tracking.progressKey]
                                            val isCurrentNext = primaryEpisodeTracking?.progressKey == tracking.progressKey
                                            val isWatched = progress?.watched == true
                                            val isResolvingThis = resolvingEpisodeId == ep.id
                                            val playable = ep.sources.any { SeasonsRepository.isDirectPlayableVideoUrl(it.url) } ||
                                                ProviderManager.ownsId(ep.id)

                                            Surface(
                                                modifier = Modifier
                                                    .size(52.dp)
                                                    .bounceClick(
                                                        pressedScale = 0.90f,
                                                        enabled = playable && resolvingEpisodeId == null
                                                    ) {
                                                        playSources("${currentMovie.title} · ${ep.title}", ep.sources, tracking)
                                                    },
                                                shape = RoundedCornerShape(10.dp),
                                                color = when {
                                                    isResolvingThis -> HimeEveAccent
                                                    isCurrentNext -> HimeEveAccentSoft
                                                    else -> HimeEveSurface
                                                },
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isCurrentNext || isResolvingThis) HimeEveAccent else HimeEveLine.copy(alpha = 0.7f)
                                                )
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = if (isResolvingThis) "…" else (index + 1).toString(),
                                                        color = when {
                                                            isResolvingThis -> Color.White
                                                            !playable -> HimeEveMuted.copy(alpha = 0.45f)
                                                            isCurrentNext -> HimeEveAccent
                                                            isWatched -> HimeEveMuted
                                                            else -> HimeEveInk
                                                        },
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 15.sp
                                                    )
                                                    if (isWatched && !isResolvingThis) {
                                                        Box(
                                                            Modifier
                                                                .align(Alignment.TopEnd)
                                                                .padding(5.dp)
                                                                .size(6.dp)
                                                                .clip(CircleShape)
                                                                .background(HimeEveAccent)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                else -> {
                                    Text(
                                        "Daftar episode langsung sedang tidak tersedia.",
                                        color = HimeEveMuted,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 6. Rekomendasi Serupa (Vertical list of horizontal landscape cards per LokLok screenshot)
                val visibleSuggested = suggestedMovies.filter { rec ->
                    val poster = rec.cover.ifBlank { rec.image }.trim()
                    val hasValidPoster = poster.startsWith("http://", ignoreCase = true) || poster.startsWith("https://", ignoreCase = true)
                    hasValidPoster && "${rec.type}_${rec.id}" !in state.brokenPosterIds
                }
                if (visibleSuggested.isNotEmpty()) {
                    item(key = "loklok_reco_heading") {
                        Text(
                            "Rekomendasi Serupa",
                            style = MaterialTheme.typography.titleLarge,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = HimeEveInk,
                            modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 8.dp)
                        )
                    }
                    items(visibleSuggested, key = { "rec_${it.type}_${it.id}" }) { rec ->
                        LokLokRecommendationRow(
                            movie = rec,
                            onClick = { openDetails(navController, rec) },
                            onPosterFailed = { movieViewModel.markPosterBroken(rec.type, rec.id) }
                        )
                    }
                }
            } else {
                // Tab 1: Komentar & Sosial
                item(key = "comment_composer") {
                    CommentComposerCard(
                        draft = commentDraft,
                        replyTarget = replyTarget,
                        isPosting = isPostingComment,
                        isSignedIn = FirebaseAuthRepository.currentUser(context) != null,
                        onDraftChange = { commentDraft = it },
                        onCancelReply = { replyTarget = null },
                        onLoginClick = { navController.navigate("Login screen") },
                        onSend = {
                            if (isPostingComment) return@CommentComposerCard
                            scope.launch {
                                isPostingComment = true
                                val res = SocialRepository.postComment(
                                    context = context,
                                    mediaType = type,
                                    mediaId = id,
                                    mediaTitle = currentMovie.title,
                                    rawBody = commentDraft,
                                    parentComment = replyTarget
                                )
                                isPostingComment = false
                                res.onSuccess { created ->
                                    commentDraft = ""
                                    replyTarget = null
                                    comments = listOf(created) + comments
                                    val awarded = com.himeeve.app.utils.HimeEvePreferences.awardCommentCrystalNd(
                                        context = context,
                                        episodeKey = "${type}_${id}"
                                    )
                                    if (awarded) {
                                        Toast.makeText(context, "+5 Crystal ND dari komentar baru", Toast.LENGTH_SHORT).show()
                                    }
                                }.onFailure { err ->
                                    Toast.makeText(context, err.message ?: "Gagal mengirim komentar", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    )
                }

                when {
                    commentsLoading -> item(key = "comments_loading") {
                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                            ShimmerListCard(count = 3)
                        }
                    }
                    comments.isEmpty() -> item(key = "comments_empty") {
                        DetailEmptyState(
                            "Belum ada komentar",
                            "Jadilah yang pertama berkomentar atau gunakan @username untuk menyebut pengguna lain."
                        )
                    }
                    else -> {
                        val currentUid = FirebaseAuthRepository.currentUser(context)?.uid
                        items(comments, key = { it.id }) { comment ->
                            CommentRowCard(
                                comment = comment,
                                isOwn = currentUid != null && comment.authorUid == currentUid,
                                ownAvatarType = profilePrefs.profileAvatarType,
                                ownAvatarValue = profilePrefs.profileAvatarValue,
                                ownDisplayName = profilePrefs.profileDisplayName,
                                ownBorderId = profilePrefs.equippedAvatarBorderId,
                                onLike = {
                                    scope.launch {
                                        SocialRepository.toggleCommentLike(context, comment).onSuccess { updated ->
                                            comments = comments.map { if (it.id == updated.id) updated else it }
                                        }.onFailure { err ->
                                            Toast.makeText(context, err.message ?: "Gagal menyukai komentar", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                onReply = {
                                    replyTarget = comment
                                    if (!commentDraft.contains("@")) {
                                        val cleanHandle = comment.authorName.lowercase().replace(Regex("[^a-z0-9_]+"), "")
                                        if (cleanHandle.isNotBlank()) commentDraft = "@$cleanHandle "
                                    }
                                },
                                onFollowAuthor = {
                                    scope.launch {
                                        SocialRepository.toggleFollowUser(context, comment.authorUid, comment.authorName)
                                            .onSuccess { followed ->
                                                Toast.makeText(
                                                    context,
                                                    if (followed) "Mengikuti ${comment.authorName}" else "Berhenti mengikuti ${comment.authorName}",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                            .onFailure { err ->
                                                Toast.makeText(context, err.message ?: "Gagal mengikuti", Toast.LENGTH_SHORT).show()
                                            }
                                    }
                                },
                                onDelete = {
                                    scope.launch {
                                        SocialRepository.deleteComment(context, comment).onSuccess {
                                            comments = comments.filterNot { it.id == comment.id }
                                        }
                                    }
                                },
                                onReport = {
                                    reportTargetComment = comment
                                    reportReason = ""
                                    showReportDialog = true
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Synopsis Sheet
    if (showSynopsisSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSynopsisSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = HimeEveSurface
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(currentMovie.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = HimeEveInk)
                if (currentMovie.originalTitle.isNotBlank() && !currentMovie.originalTitle.equals(currentMovie.title, true)) {
                    Text(currentMovie.originalTitle, color = HimeEveMuted, fontSize = 13.sp)
                }
                if (currentMovie.genres.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        currentMovie.genres.forEach { g ->
                            MetaPillBadge(text = g.title)
                        }
                    }
                }
                Text(
                    currentMovie.description.ifBlank { "Sinopsis belum tersedia untuk judul ini." },
                    color = HimeEveInk,
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = 22.sp
                )
            }
        }
    }

    // Full Episodes Sheet (for series when user clicks `Semua / Status >`)
    if (showAllEpisodesSheet && isSeries) {
        val currentSeason = state.seasons.getOrNull(selectedSeasonIndex)
        ModalBottomSheet(
            onDismissRequest = { showAllEpisodesSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = HimeEveSurface
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    currentSeason?.title?.ifBlank { "Musim ${selectedSeasonIndex + 1}" } ?: "Daftar Episode",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = HimeEveInk
                )
                val activeSeason = currentSeason
                val eps = activeSeason?.episodes.orEmpty()
                if (activeSeason != null) {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 420.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(eps, key = { idx, e -> "sheet_${e.id}_$idx" }) { index, ep ->
                            val tracking = EpisodeTrackerManager.trackingFor(
                                seriesId = id,
                                seriesTitle = currentMovie.title,
                                seriesPoster = currentMovie.cover.ifBlank { currentMovie.image },
                                season = activeSeason,
                                seasonNumber = selectedSeasonIndex + 1,
                                episode = ep,
                                episodeNumber = index + 1
                            )
                        val progress = state.episodeProgress[tracking.progressKey]
                        val playable = ep.sources.any { SeasonsRepository.isDirectPlayableVideoUrl(it.url) } ||
                            ProviderManager.ownsId(ep.id)
                        EpisodeSheetRow(
                            episode = ep,
                            episodeNumber = index + 1,
                            progress = progress,
                            playable = playable,
                            onPlay = {
                                showAllEpisodesSheet = false
                                playSources("${currentMovie.title} · ${ep.title}", ep.sources, tracking)
                            },
                            onToggleWatched = {
                                movieViewModel.setEpisodeWatched(context, tracking, progress?.watched != true)
                            },
                            onDownload = {
                                downloadSources("${currentMovie.title} · ${ep.title}", ep.sources, ep.image.ifBlank { currentMovie.cover.ifBlank { currentMovie.image } })
                            }
                        )
                    }
                }
                }
            }
        }
    }

    if (showRatingDialog) {
        AlertDialog(
            onDismissRequest = { showRatingDialog = false },
            containerColor = HimeEveSurface,
            title = {
                Text(
                    "Beri Rating HimeEve",
                    color = HimeEveInk,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        currentMovie.title,
                        color = HimeEveMuted,
                        fontSize = 13.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Skor pilihanmu: ★ $ratingDraft / 10" +
                            if (ratingSummary.count > 0) {
                                " · Rata-rata saat ini ${com.himeeve.app.utils.HimeEveRatingManager.formatIndonesianScore(ratingSummary.average)} (${ratingSummary.count} suara)"
                            } else {
                                " · Belum ada suara"
                            },
                        color = HimeEveAccent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1..5, 6..10).forEach { range ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                range.forEach { score ->
                                    val selected = ratingDraft == score
                                    Surface(
                                        onClick = { ratingDraft = score },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) HimeEveAccent else HimeEveBackground,
                                        border = BorderStroke(1.dp, if (selected) HimeEveAccent else HimeEveLine),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(vertical = 10.dp)
                                        ) {
                                            Text(
                                                text = score.toString(),
                                                color = if (selected) Color.White else HimeEveInk,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        ratingSummary = com.himeeve.app.utils.HimeEveRatingManager.submitRating(
                            context = context,
                            type = type,
                            id = id,
                            score = ratingDraft
                        )
                        showRatingDialog = false
                        Toast.makeText(context, "Rating ★ $ratingDraft tersimpan", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HimeEveAccent)
                ) {
                    Text("Kirim", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRatingDialog = false }) {
                    Text("Batal", color = HimeEveMuted)
                }
            }
        )
    }

    // Report Dialog (Stream or Comment)
    if (showReportDialog) {
        val targetC = reportTargetComment
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text(if (targetC != null) "Laporkan Komentar" else "Laporkan Konten / Stream", color = HimeEveInk) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (targetC != null) "Komentar oleh ${targetC.authorName}" else "Jelaskan kendala stream atau metadata pada ${currentMovie.title}.",
                        color = HimeEveMuted,
                        fontSize = 12.sp
                    )
                    OutlinedTextField(
                        value = reportReason,
                        onValueChange = { reportReason = it.take(300) },
                        placeholder = { Text("mis. Video tidak bisa diputar / spam") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val reason = reportReason.ifBlank { "Kendala konten" }
                        scope.launch {
                            SocialRepository.submitReport(
                                context = context,
                                targetType = if (targetC != null) "comment" else "stream",
                                mediaType = type,
                                mediaId = id,
                                mediaTitle = currentMovie.title,
                                commentId = targetC?.id.orEmpty(),
                                reason = reason
                            ).onSuccess {
                                Toast.makeText(context, "Laporan dikirim. Terima kasih!", Toast.LENGTH_SHORT).show()
                            }.onFailure { err ->
                                Toast.makeText(context, err.message ?: "Gagal mengirim laporan", Toast.LENGTH_SHORT).show()
                            }
                        }
                        showReportDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HimeEveAccent, contentColor = Color.White)
                ) { Text("Kirim", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { showReportDialog = false }) { Text("Batal", color = HimeEveMuted) } },
            containerColor = HimeEveSurface
        )
    }

    if (showShareCardDialog) {
        ShareCardDialog(movie = currentMovie, onDismiss = { showShareCardDialog = false })
    }

    if (showQualityDialog) {
        AlertDialog(
            onDismissRequest = { showQualityDialog = false },
            title = { Text("Pilih Kualitas", color = HimeEveInk, style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    pendingSources.forEach { source ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable {
                                showQualityDialog = false
                                movieViewModel.recordLastWatched(
                                    context = context,
                                    movie = currentMovie,
                                    seasonNumber = pendingEpisodeTracking?.seasonNumber ?: 0,
                                    episodeNumber = pendingEpisodeTracking?.episodeNumber ?: 0,
                                    episodeTitle = pendingEpisodeTracking?.episodeTitle.orEmpty()
                                )
                                navigateToPlayer(
                                    navController = navController,
                                    title = "$pendingTitle (${source.quality.ifBlank { "HD" }})",
                                    source = source,
                                    sources = pendingSources,
                                    episodeTracking = pendingEpisodeTracking,
                                    movie = currentMovie,
                                    officialCategory = officialCategory
                                )
                                pendingEpisodeTracking = null
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = HimeEveSurfaceSoft
                        ) {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(source.quality.ifBlank { "Standard" }, color = HimeEveInk, style = MaterialTheme.typography.titleSmall)
                                    Text(source.type.uppercase(), color = HimeEveMuted, style = MaterialTheme.typography.labelSmall)
                                }
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = HimeEveAccent)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showQualityDialog = false }) { Text("Batal", color = HimeEveMuted) } },
            containerColor = HimeEveSurface
        )
    }

    if (showDownloadQualityDialog) {
        AlertDialog(
            onDismissRequest = { showDownloadQualityDialog = false },
            title = { Text("Kualitas Unduhan", color = HimeEveInk, style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pilih kualitas untuk disimpan ke tontonan offline.", color = HimeEveMuted, style = MaterialTheme.typography.bodySmall)
                    downloadPendingSources.forEach { source ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable {
                                showDownloadQualityDialog = false
                                requestDownload(
                                    PendingDownloadSelection(
                                        title = downloadPendingTitle,
                                        source = source,
                                        posterUrl = downloadPendingPoster
                                    )
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = HimeEveSurfaceSoft
                        ) {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(source.quality.ifBlank { "Auto" }, color = HimeEveInk, style = MaterialTheme.typography.titleSmall)
                                    Text(source.type.ifBlank { "VIDEO" }.uppercase(), color = HimeEveMuted, style = MaterialTheme.typography.labelSmall)
                                }
                                Icon(Icons.Rounded.Download, contentDescription = "Download", tint = HimeEveAccent)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showDownloadQualityDialog = false }) { Text("Batal", color = HimeEveMuted) } },
            containerColor = HimeEveSurface
        )
    }

    if (showCollectionDialog) {
        AlertDialog(
            onDismissRequest = { showCollectionDialog = false },
            title = { Text("Koleksi Saya", color = HimeEveInk, style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Text("Tambahkan ke daftar kustom milikmu (Watchlist sudah tersimpan).", color = HimeEveMuted, style = MaterialTheme.typography.bodySmall)
                    if (collections.isEmpty()) {
                        Text("Belum ada daftar kustom.", color = HimeEveMuted, style = MaterialTheme.typography.bodyMedium)
                    } else {
                        collections.forEach { collection ->
                            val containsMovie = collection.movies.any { it.id == currentMovie.id && it.type == currentMovie.type }
                            Surface(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    val nowAdded = CustomCollectionManager.toggleMovie(context, collection.id, currentMovie)
                                    refreshCollections()
                                    Toast.makeText(
                                        context,
                                        if (nowAdded) "Ditambahkan ke ${collection.name}" else "Dihapus dari ${collection.name}",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                shape = RoundedCornerShape(13.dp),
                                color = if (containsMovie) HimeEveAccentSoft else HimeEveSurfaceSoft
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(collection.name, color = HimeEveInk, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${collection.movies.size} judul", color = HimeEveMuted, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Icon(
                                        if (containsMovie) Icons.Rounded.CheckCircle else Icons.Rounded.CheckCircleOutline,
                                        contentDescription = null,
                                        tint = if (containsMovie) HimeEveAccent else HimeEveMuted
                                    )
                                }
                            }
                        }
                    }
                    TextButton(onClick = {
                        showCollectionDialog = false
                        collectionName = ""
                        collectionNameError = null
                        showCreateCollectionDialog = true
                    }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = HimeEveAccent, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Buat koleksi baru", color = HimeEveAccent)
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showCollectionDialog = false }) { Text("Selesai", color = HimeEveMuted) } },
            containerColor = HimeEveSurface
        )
    }

    if (showCreateCollectionDialog) {
        AlertDialog(
            onDismissRequest = { showCreateCollectionDialog = false },
            title = { Text("Koleksi Baru", color = HimeEveInk, style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    OutlinedTextField(
                        value = collectionName,
                        onValueChange = { collectionName = it.take(36); collectionNameError = null },
                        singleLine = true,
                        placeholder = { Text("mis. Anime Favorit", color = HimeEveMuted) },
                        isError = collectionNameError != null,
                        supportingText = { collectionNameError?.let { Text(it, color = MaterialTheme.colorScheme.error) } }
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val created = CustomCollectionManager.createCollection(context, collectionName)
                    if (created == null) {
                        collectionNameError = "Masukkan nama koleksi yang unik."
                    } else {
                        CustomCollectionManager.toggleMovie(context, created.id, currentMovie)
                        refreshCollections()
                        showCreateCollectionDialog = false
                        Toast.makeText(context, "Ditambahkan ke ${created.name}", Toast.LENGTH_SHORT).show()
                    }
                }, colors = ButtonDefaults.buttonColors(containerColor = HimeEveAccent, contentColor = Color.White)) {
                    Text("Buat", color = Color.White)
                }
            },
            dismissButton = { TextButton(onClick = { showCreateCollectionDialog = false }) { Text("Batal", color = HimeEveMuted) } },
            containerColor = HimeEveSurface
        )
    }
}

@Composable
private fun LokLokDetailTab(title: String, selected: Boolean, onClick: () -> Unit) {
    val indicatorWidth by animateDpAsState(
        targetValue = if (selected) 26.dp else 0.dp,
        animationSpec = tween(220),
        label = "detail-tab-indicator"
    )
    Column(
        modifier = Modifier.clickable(onClick = onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = title,
            color = if (selected) HimeEveInk else HimeEveMuted,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 15.sp
        )
        Box(
            modifier = Modifier
                .width(indicatorWidth)
                .height(3.dp)
                .clip(CircleShape)
                .background(if (selected) HimeEveAccent else Color.Transparent)
        )
    }
}

@Composable
private fun MetaPillBadge(
    text: String,
    textColor: Color = HimeEveMuted,
    fontWeight: FontWeight = FontWeight.Medium
) {
    Box(
        modifier = Modifier
            .height(28.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(HimeEveSurfaceSoft)
            .border(1.dp, HimeEveLine.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = fontWeight,
            maxLines = 1
        )
    }
}

@Composable
private fun LokLokActionButton(
    icon: ImageVector,
    label: String,
    tint: Color = HimeEveInk,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .bounceClick(pressedScale = 0.92f, enabled = enabled, onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (enabled) tint else HimeEveMuted.copy(alpha = 0.45f),
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            color = if (enabled) HimeEveInk else HimeEveMuted.copy(alpha = 0.5f),
            fontSize = 12.sp,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun LokLokRecommendationRow(
    movie: Movie,
    onClick: () -> Unit,
    onPosterFailed: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bounceClick(pressedScale = 0.97f, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .width(126.dp)
                .height(74.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(HimeEveSurfaceSoft)
        ) {
            val recPosterUrl = movie.cover
                .takeUnless { com.himeeve.app.utils.PosterArtworkResolver.isLowQualityVideoThumbnail(it) }
                ?.ifBlank { movie.image }
                ?: movie.image.ifBlank { movie.cover }
            HimeEvePoster(
                title = movie.title,
                posterUrl = recPosterUrl,
                year = movie.year,
                category = movie.genres.firstOrNull()?.title.orEmpty(),
                type = movie.type,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                showFallbackArtwork = false,
                onPermanentFailure = onPosterFailed
            )
            Surface(
                modifier = Modifier.align(Alignment.BottomStart).padding(5.dp),
                color = Color.Black.copy(alpha = 0.65f),
                shape = RoundedCornerShape(4.dp)
            ) {
                Text(
                    text = if (movie.type == "serie") "Serial" else "HD",
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                text = movie.title,
                color = HimeEveInk,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val dotMeta = buildList {
                movie.genres.take(3).forEach { add(it.title) }
                if (movie.year > 0) add(movie.year.toString())
            }.distinct().joinToString(" · ").ifBlank { "Siap Tonton" }
            Text(
                text = dotMeta,
                color = HimeEveMuted,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EpisodeSheetRow(
    episode: Episode,
    episodeNumber: Int,
    progress: EpisodeProgress?,
    playable: Boolean,
    onPlay: () -> Unit,
    onToggleWatched: () -> Unit,
    onDownload: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(HimeEveSurfaceSoft)
            .clickable(enabled = playable, onClick = onPlay)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("EPISODE $episodeNumber", color = HimeEveAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(episode.title, color = HimeEveInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (progress != null && progress.durationMs > 0L) {
                LinearProgressIndicator(
                    progress = { progress.progressFraction },
                    modifier = Modifier.fillMaxWidth().height(3.dp).clip(CircleShape),
                    color = HimeEveAccent,
                    trackColor = HimeEveLine
                )
            }
        }
        IconButton(onClick = onToggleWatched) {
            Icon(
                if (progress?.watched == true) Icons.Rounded.CheckCircle else Icons.Rounded.CheckCircleOutline,
                contentDescription = "Tandai ditonton",
                tint = if (progress?.watched == true) HimeEveAccent else HimeEveMuted
            )
        }
        if (playable) {
            IconButton(onClick = onDownload) {
                Icon(Icons.Rounded.Download, contentDescription = "Unduh episode", tint = HimeEveInk)
            }
        }
    }
}

@Composable
private fun CommentComposerCard(
    draft: String,
    replyTarget: CommentItem?,
    isPosting: Boolean,
    isSignedIn: Boolean,
    onDraftChange: (String) -> Unit,
    onCancelReply: () -> Unit,
    onLoginClick: () -> Unit,
    onSend: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        shape = RoundedCornerShape(16.dp),
        color = HimeEveSurface,
        border = BorderStroke(1.dp, HimeEveLine.copy(alpha = 0.7f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!isSignedIn) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Masuk untuk ikut berkomentar & berinteraksi.", color = HimeEveMuted, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = onLoginClick) { Text("Masuk", color = HimeEveAccent, fontWeight = FontWeight.Bold) }
                }
            } else {
                if (replyTarget != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(HimeEveAccentSoft).padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Membalas ${replyTarget.authorName}", color = HimeEveAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        IconButton(onClick = onCancelReply, modifier = Modifier.size(20.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Batal balas", tint = HimeEveAccent, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { onDraftChange(it.take(500)) },
                        placeholder = { Text("Tulis komentar... (gunakan @username)", fontSize = 13.sp) },
                        modifier = Modifier.weight(1f),
                        maxLines = 3
                    )
                    IconButton(
                        onClick = onSend,
                        enabled = !isPosting && draft.isNotBlank()
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Send,
                            contentDescription = if (isPosting) "Mengirim" else "Kirim",
                            tint = when {
                                isPosting -> HimeEveAccent.copy(alpha = 0.45f)
                                draft.isNotBlank() -> HimeEveAccent
                                else -> HimeEveMuted
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CommentRowCard(
    comment: CommentItem,
    isOwn: Boolean,
    ownAvatarType: String = "none",
    ownAvatarValue: String = "",
    ownDisplayName: String = "",
    ownBorderId: String = "",
    onLike: () -> Unit,
    onReply: () -> Unit,
    onFollowAuthor: () -> Unit,
    onDelete: () -> Unit,
    onReport: () -> Unit
) {
    val shownName = if (isOwn && ownDisplayName.isNotBlank()) ownDisplayName else comment.authorName
    val ownBorderSpec = remember(isOwn, ownBorderId) {
        if (isOwn) com.himeeve.app.ui.components.AvatarBorderCatalog.findById(ownBorderId) else null
    }
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp),
        shape = RoundedCornerShape(14.dp),
        color = HimeEveSurface,
        border = BorderStroke(1.dp, HimeEveLine.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                com.himeeve.app.ui.components.HimeEveUserAvatar(
                    displayName = shownName,
                    avatarType = if (isOwn) ownAvatarType else "none",
                    avatarValue = if (isOwn) ownAvatarValue else "",
                    size = if (ownBorderSpec != null) 42.dp else 32.dp,
                    showRing = isOwn && ownBorderSpec == null,
                    ringWidth = 1.5.dp,
                    borderSpec = ownBorderSpec
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(shownName, color = HimeEveInk, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text(formatRelativeTime(comment.createdAtMs), color = HimeEveMuted, fontSize = 11.sp)
                }
                if (!isOwn) {
                    IconButton(onClick = onFollowAuthor, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = "Ikuti", tint = HimeEveAccent, modifier = Modifier.size(17.dp))
                    }
                } else {
                    IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus", tint = HimeEveMuted, modifier = Modifier.size(17.dp))
                    }
                }
            }
            if (comment.replyToName.isNotBlank()) {
                Text("Membalas @${comment.replyToName}", color = HimeEveAccent, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            }
            Text(comment.body, color = HimeEveInk, fontSize = 13.sp, lineHeight = 19.sp)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    modifier = Modifier.clickable(onClick = onLike).padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        if (comment.likedByMe) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Like",
                        tint = if (comment.likedByMe) Color(0xFFEF4444) else HimeEveMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(comment.likeCount.toString(), color = HimeEveMuted, fontSize = 12.sp)
                }
                Row(
                    modifier = Modifier.clickable(onClick = onReply).padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = "Balas", tint = HimeEveMuted, modifier = Modifier.size(16.dp))
                    Text("Balas", color = HimeEveMuted, fontSize = 12.sp)
                }
                if (!isOwn) {
                    Row(
                        modifier = Modifier.clickable(onClick = onReport).padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Flag, contentDescription = "Laporkan", tint = HimeEveMuted, modifier = Modifier.size(14.dp))
                        Text("Laporkan", color = HimeEveMuted, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailEmptyState(title: String, message: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 34.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text(title, color = HimeEveInk, style = MaterialTheme.typography.titleMedium)
        Text(message, color = HimeEveMuted, style = MaterialTheme.typography.bodySmall)
    }
}

private fun navigateToPlayer(
    navController: NavController,
    title: String,
    source: Source,
    sources: List<Source> = listOf(source),
    episodeTracking: EpisodeTrackingLaunch? = null,
    movie: Movie? = null,
    officialCategory: String = "film"
) {
    val streamUrl = source.url.trim()
    if (!streamUrl.startsWith("http://", ignoreCase = true) && !streamUrl.startsWith("https://", ignoreCase = true)) return
    val validSources = sources.filter {
        it.url.startsWith("http://", ignoreCase = true) || it.url.startsWith("https://", ignoreCase = true)
    }
    val sourcesJson = org.json.JSONArray().apply {
        validSources.forEach { item ->
            put(org.json.JSONObject().apply {
                put("id", item.id)
                put("quality", item.quality)
                put("type", item.type)
                put("url", item.url)
            })
        }
    }.toString()
    val historyJson = movie?.let { m ->
        org.json.JSONObject().apply {
            put("id", m.id)
            put("type", m.type)
            put("title", m.title)
            put("poster", m.image)
            put("cover", m.cover)
            put("category", officialCategory)
            put("seasonNumber", episodeTracking?.seasonNumber ?: 0)
            put("episodeNumber", episodeTracking?.episodeNumber ?: 0)
        }.toString()
    }
    navController.currentBackStackEntry?.savedStateHandle?.apply {
        set("himeeve_player_title", title)
        set("himeeve_player_url", streamUrl)
        set("himeeve_player_sources", sourcesJson)
        set("himeeve_player_offline", false)
        if (episodeTracking == null) remove<String>("himeeve_episode_tracking")
        else set("himeeve_episode_tracking", episodeTracking.toJson())
        if (historyJson == null) remove<String>("himeeve_history_movie_json")
        else set("himeeve_history_movie_json", historyJson)
    }
    navController.navigate("Player screen")
}
